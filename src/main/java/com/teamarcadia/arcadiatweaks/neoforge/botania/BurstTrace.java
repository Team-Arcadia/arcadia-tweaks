package com.teamarcadia.arcadiatweaks.neoforge.botania;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import velrondevs.botania.api.mana.ManaCollisionGhost;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;
import velrondevs.botania.common.item.lens.EfficiencyLens;
import velrondevs.botania.common.item.lens.GravityLens;
import velrondevs.botania.common.item.lens.Lens;
import velrondevs.botania.common.item.lens.LensItem;
import velrondevs.botania.common.item.lens.MessengerLens;
import velrondevs.botania.common.item.lens.PotencyLens;
import velrondevs.botania.common.item.lens.ResistanceLens;
import velrondevs.botania.common.item.lens.VelocityLens;
import velrondevs.botania.xplat.BotaniaConfig;
import velrondevs.botania.xplat.XplatAbstractions;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Everything the last test burst of a mana spreader depended on: how it was fired, each block it flew past and
 * the block it hit. While all of it is the same, another test burst finds the same receiver.
 *
 * <p>A path this cannot vouch for (fluid, portal, a block whose shape or behaviour is not in its state, an entity
 * in the way, a lens that acts in flight) gives no trace, and Botania simulates every time. Holds positions and
 * block states only, never a level or a receiver.
 *
 * @author vyrriox
 */
public final class BurstTrace {

    /** Bounds what the trace cannot see, such as another mod cancelling the impact event. */
    private static final int MAX_AGE_TICKS = 20;
    /** Entity collision code looks up to 0.001 outside the bounding box. */
    private static final double BLOCK_MARGIN = 0.01;
    /** Vanilla hits an entity 0.3 away from the path. */
    private static final double ENTITY_MARGIN = 0.3 + BLOCK_MARGIN;
    /** The lenses that only change how the burst is fired. */
    private static final Set<Class<? extends Lens>> FIRING_LENSES = Set.of(Lens.class, VelocityLens.class, PotencyLens.class,
            ResistanceLens.class, EfficiencyLens.class, GravityLens.class, MessengerLens.class);

    private final long gameTime;
    private final BlockState spreaderState;
    private final ItemStack lens;
    private final float rotationX;
    private final float rotationY;
    private final DyeColor padding;
    private final double boost;
    private final int maxSteps;

    private final LongOpenHashSet flownCells = new LongOpenHashSet();
    private final List<Vec3> path = new ArrayList<>();
    private AABB step;
    private AABB bounds;
    private boolean straight = true;
    private long[] cells;
    private BlockState[] states;
    private BlockPos hitPos;
    private Direction hitFace;

    private BurstTrace(ManaSpreaderBlockEntity spreader) {
        gameTime = spreader.getLevel().getGameTime();
        spreaderState = spreader.getBlockState();
        lens = spreader.getItemHandler().getItem(0).copy();
        rotationX = spreader.rotationX;
        rotationY = spreader.rotationY;
        padding = spreader.paddingColor;
        boost = spreader.getNodeBoostMultiplier();
        maxSteps = BotaniaConfig.common().spreaderTraceTime();
    }

    /** Null when the lens can change the burst in flight. */
    @Nullable
    public static BurstTrace start(ManaSpreaderBlockEntity spreader) {
        try {
            return onlyChangesFiring(spreader.getItemHandler().getItem(0)) ? new BurstTrace(spreader) : null;
        } catch (RuntimeException | LinkageError e) {
            return failed(e);
        }
    }

    private static boolean onlyChangesFiring(ItemStack stack) {
        return stack.isEmpty() || stack.getItem().getClass() == LensItem.class
                && FIRING_LENSES.contains(LensItem.getLens(stack).getClass())
                && onlyChangesFiring(((LensItem) stack.getItem()).getCompositeLens(stack));
    }

    public void beforeStep(Entity burst) {
        final Vec3 from = burst.position();
        final Vec3 move = burst.getDeltaMovement();
        path.add(from);
        step = burst.getBoundingBox().expandTowards(move).inflate(BLOCK_MARGIN);
        bounds = bounds == null ? step : bounds.minmax(step);
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(step.minX, step.minY, step.minZ), BlockPos.containing(step.maxX, step.maxY, step.maxZ))) {
            flownCells.add(pos.asLong());
        }
    }

    /** A burst that was pushed, turned or teleported during its step flew past blocks nobody recorded. */
    public void afterStep(Entity burst) {
        straight &= step.contains(burst.position());
    }

    public void hit(BlockPos pos, Direction face) {
        hitPos = pos.immutable();
        hitFace = face;
    }

    /** Closes the trace, or returns null when the same burst could end elsewhere without any of it changing. */
    @Nullable
    public BurstTrace finish(Entity burst, ManaSpreaderBlockEntity spreader, @Nullable ManaReceiver receiver) {
        try {
            path.add(burst.position());
            cells = flownCells.toLongArray();
            states = new BlockState[cells.length];
            final Level level = spreader.getLevel();
            return straight && bounds != null && readBlocks(level, spreader.getBlockPos(), receiver != null)
                    && isReceiver(level, receiver) && !entityInTheWay(level) ? this : null;
        } catch (RuntimeException | LinkageError e) {
            return failed(e);
        }
    }

    private boolean readBlocks(Level level, BlockPos spreaderPos, boolean hitReceiver) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < cells.length; i++) {
            pos.set(cells[i]);
            if (!level.hasChunkAt(pos)) {
                return false;
            }
            states[i] = level.getBlockState(pos);
            if (!pos.equals(spreaderPos) && !stateTellsAll(level, pos, states[i], hitReceiver && pos.equals(hitPos))) {
                return false;
            }
        }
        return true;
    }

    private static boolean stateTellsAll(Level level, BlockPos pos, BlockState state, boolean receiver) {
        return state.getFluidState().isEmpty()
                && !state.getBlock().hasDynamicShape()
                && !(state.getBlock() instanceof Portal)
                && (receiver || !state.hasBlockEntity())
                && XplatAbstractions.INSTANCE.findManaGhost(level, pos, state, null) == null
                && XplatAbstractions.INSTANCE.findManaTrigger(level, pos, state, null) == null;
    }

    public boolean stillHolds(ManaSpreaderBlockEntity spreader, @Nullable ManaReceiver receiver) {
        try {
            final Level level = spreader.getLevel();
            final long age = level.getGameTime() - gameTime;
            return age >= 0 && age < MAX_AGE_TICKS
                    && firedTheSame(spreader)
                    && sameBlocks(level)
                    && isReceiver(level, receiver)
                    && !entityInTheWay(level);
        } catch (RuntimeException | LinkageError e) {
            failed(e);
            return false;
        }
    }

    private boolean firedTheSame(ManaSpreaderBlockEntity spreader) {
        return spreader.getBlockState() == spreaderState
                && spreader.rotationX == rotationX
                && spreader.rotationY == rotationY
                && spreader.paddingColor == padding
                && spreader.getNodeBoostMultiplier() == boost
                && BotaniaConfig.common().spreaderTraceTime() == maxSteps
                && ItemStack.matches(spreader.getItemHandler().getItem(0), lens);
    }

    private boolean sameBlocks(Level level) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < cells.length; i++) {
            pos.set(cells[i]);
            if (!level.hasChunkAt(pos) || level.getBlockState(pos) != states[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean isReceiver(Level level, @Nullable ManaReceiver receiver) {
        if (hitPos == null) {
            return receiver == null;
        }
        return XplatAbstractions.INSTANCE.findManaReceiver(level, hitPos, hitFace) == receiver
                && (receiver == null || receiver.getManaReceiverLevel().hasChunkAt(receiver.getManaReceiverPos()));
    }

    private boolean entityInTheWay(Level level) {
        return !level.getEntities((Entity) null, bounds.inflate(ENTITY_MARGIN), this::stopsBurst).isEmpty();
    }

    private boolean stopsBurst(Entity entity) {
        if (!entity.canBeHitByProjectile()
                && !(entity instanceof ManaCollisionGhost ghost && ghost.getGhostBehaviour() == ManaCollisionGhost.Behaviour.RUN_ALL)) {
            return false;
        }
        final AABB box = entity.getBoundingBox().inflate(ENTITY_MARGIN);
        for (int i = 1; i < path.size(); i++) {
            if (box.contains(path.get(i - 1)) || box.clip(path.get(i - 1), path.get(i)).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static BurstTrace failed(Throwable cause) {
        ModulePatch.BOTANIA.fail("checking the path of a mana spreader", cause);
        return null;
    }
}
