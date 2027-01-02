package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;
import velrondevs.botania.common.block.flower.generating.EndoflameBlockEntity;
import velrondevs.botania.common.entity.ManaBurstEntity;
import velrondevs.botania.common.item.lens.LensItem;
import velrondevs.botania.registry.BotaniaBlocks;
import velrondevs.botania.registry.BotaniaFlowerBlocks;
import velrondevs.botania.registry.BotaniaItems;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Mana spreaders with and without the reuse of their burst simulation: the same scene is played twice, and the
 * mana, the block aimed at and the bursts in flight must be the same on every tick.
 *
 * <p>The switch is global, so each test has its own batch.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BotaniaSpreaderGameTests {

    private static final String AREA = "rs_area";
    private static final String BATCH = ArcadiaTweaks.MOD_ID + "_botania_";

    /** The spreader shoots west, at a pool with four free blocks in between. */
    private static final BlockPos SPREADER = new BlockPos(5, 2, 3);
    private static final BlockPos POOL = new BlockPos(0, 2, 3);
    private static final BlockPos ON_PATH = new BlockPos(3, 2, 3);
    private static final BlockPos BEHIND = SPREADER.east();
    /** One burst of a plain spreader every 16 ticks. */
    private static final int MANA_PER_TICK = 10;

    private BotaniaSpreaderGameTests() {}

    private record Step(int tick, Consumer<Scene> change) {}

    /** One spreader, its receiver and what happened to them on each tick. */
    private static final class Scene {
        final ServerLevel level;
        final BlockPos spreaderPos;
        final BlockPos poolPos;
        final List<String> timeline = new ArrayList<>();
        int manaPerTick = MANA_PER_TICK;
        /** Looking at a block loads its chunk. */
        boolean watched = true;

        Scene(ServerLevel level, BlockPos spreaderPos, BlockPos poolPos) {
            this.level = level;
            this.spreaderPos = spreaderPos;
            this.poolPos = poolPos;
        }

        ManaSpreaderBlockEntity spreader() {
            return (ManaSpreaderBlockEntity) level.getBlockEntity(spreaderPos);
        }

        /** Position next to the spreader or on its path, from the relative ones of the local scene. */
        BlockPos at(BlockPos relative) {
            return spreaderPos.offset(relative.subtract(SPREADER));
        }

        void set(BlockPos relative, Block block) {
            set(relative, block.defaultBlockState());
        }

        void set(BlockPos relative, BlockState state) {
            level.setBlockAndUpdate(at(relative), state);
        }

        void lens(ItemStack lens) {
            spreader().getItemHandler().setItem(0, lens);
        }

        AABB bounds() {
            return AABB.encapsulatingFullBlocks(spreaderPos, poolPos).inflate(3);
        }

        void clear() {
            level.getEntities((Entity) null, bounds(), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
            BlockPos.betweenClosedStream(AABB.encapsulatingFullBlocks(spreaderPos, poolPos).inflate(1))
                    .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        }

        void tick() {
            if (!watched) {
                timeline.add("not watched");
            } else if (level.getBlockEntity(spreaderPos) instanceof ManaSpreaderBlockEntity spreader) {
                if (manaPerTick > 0) {
                    spreader.receiveMana(manaPerTick);
                }
                timeline.add("mana " + spreader.getCurrentMana() + ", aims at " + relative(spreader.getBinding())
                        + ", receiver " + (level.getBlockEntity(poolPos) instanceof ManaReceiver r ? r.getCurrentMana() : "none")
                        + ", bursts " + level.getEntitiesOfClass(ManaBurstEntity.class, bounds()).size());
            } else {
                timeline.add("no spreader");
            }
        }

        private String relative(BlockPos pos) {
            return pos == null ? "nothing" : pos.subtract(spreaderPos).toShortString();
        }

        long aims() {
            return timeline.stream().map(line -> line.replaceAll(".*aims at ([^r]*), receiver.*", "$1")).distinct().count();
        }
    }

    @GameTest(template = AREA, batch = BATCH + "flow", timeoutTicks = 1700)
    public static void endoflamesFillThePoolAtTheSamePace(GameTestHelper helper) {
        compare(helper, 800, 1, 300, scene -> {
            place(scene, BotaniaBlocks.manaSpreader);
            scene.manaPerTick = 0;
            for (BlockPos pos : List.of(new BlockPos(5, 2, 2), new BlockPos(5, 2, 4), new BlockPos(6, 2, 2), new BlockPos(6, 2, 3))) {
                final BlockPos flower = scene.at(pos);
                scene.level.setBlockAndUpdate(flower.below(), Blocks.GRASS_BLOCK.defaultBlockState());
                scene.level.setBlockAndUpdate(flower, BotaniaFlowerBlocks.endoflame.defaultBlockState());
                ((EndoflameBlockEntity) scene.level.getBlockEntity(flower)).setBindingPos(scene.spreaderPos);
            }
            final Vec3 fuel = scene.at(new BlockPos(6, 2, 4)).getBottomCenter();
            scene.level.setBlockAndUpdate(scene.at(new BlockPos(6, 1, 4)), Blocks.STONE.defaultBlockState());
            scene.level.addFreshEntity(new ItemEntity(scene.level, fuel.x, fuel.y, fuel.z, new ItemStack(Items.COAL, 64), 0, 0, 0));
        });
    }

    @GameTest(template = AREA, batch = BATCH + "blocks", timeoutTicks = 1000)
    public static void aBlockOnThePathCountsAtOnce(GameTestHelper helper) {
        compare(helper, 450, 2, 150, scene -> place(scene, BotaniaBlocks.manaSpreader),
                new Step(50, s -> s.set(ON_PATH, Blocks.STONE)),
                new Step(90, s -> s.set(ON_PATH, Blocks.AIR)),
                new Step(130, s -> s.set(ON_PATH, Blocks.OAK_LEAVES)),
                new Step(160, s -> s.set(ON_PATH, Blocks.WATER)),
                new Step(190, s -> s.set(ON_PATH, Blocks.STONE_SLAB)),
                new Step(220, s -> s.set(ON_PATH, Blocks.OAK_FENCE_GATE)),
                new Step(250, s -> s.set(ON_PATH, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true))),
                new Step(280, s -> s.set(ON_PATH, Blocks.CHEST)),
                new Step(310, s -> s.set(ON_PATH, BotaniaBlocks.manaDetector)),
                new Step(340, s -> s.set(ON_PATH, BotaniaBlocks.manaPool)),
                new Step(380, s -> s.set(ON_PATH, Blocks.AIR)),
                new Step(400, s -> s.level.setBlock(s.at(ON_PATH), Blocks.STONE.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE)));
    }

    @GameTest(template = AREA, batch = BATCH + "lenses", timeoutTicks = 2400)
    public static void everyLensBehavesTheSame(GameTestHelper helper) {
        final List<Item> lenses = List.of(BotaniaItems.lensNormal, BotaniaItems.lensSpeed, BotaniaItems.lensPower, BotaniaItems.lensTime,
                BotaniaItems.lensEfficiency, BotaniaItems.lensGravity, BotaniaItems.lensMessenger, BotaniaItems.lensBounce,
                BotaniaItems.lensMagnet, BotaniaItems.lensPhantom, BotaniaItems.lensInfluence, BotaniaItems.lensRedirect,
                BotaniaItems.lensTripwire, BotaniaItems.lensPaint, BotaniaItems.lensWarp);
        final List<Step> steps = new ArrayList<>();
        int tick = 30;
        for (Item lens : lenses) {
            steps.add(new Step(tick, s -> s.lens(new ItemStack(lens))));
            tick += 50;
        }
        for (Item second : List.of(BotaniaItems.lensGravity, BotaniaItems.lensPhantom)) {
            steps.add(new Step(tick, s -> {
                final ItemStack lens = new ItemStack(BotaniaItems.lensSpeed);
                s.lens(((LensItem) lens.getItem()).setCompositeLens(lens, new ItemStack(second)));
            }));
            tick += 50;
        }
        steps.add(new Step(tick, s -> s.lens(ItemStack.EMPTY)));
        compare(helper, tick + 50, 1, 250, scene -> place(scene, BotaniaBlocks.manaSpreader), steps.toArray(Step[]::new));
    }

    @GameTest(template = AREA, batch = BATCH + "aim", timeoutTicks = 1000)
    public static void aTurnedSpreaderAimsElsewhereAtOnce(GameTestHelper helper) {
        compare(helper, 400, 2, 100, scene -> {
                    place(scene, BotaniaBlocks.manaSpreader);
                    scene.set(new BlockPos(5, 2, 0), BotaniaBlocks.manaPool);
                },
                new Step(50, s -> useWand(s, Direction.NORTH)),
                new Step(100, s -> useWand(s, Direction.WEST)),
                new Step(150, s -> s.spreader().setRotationX(100)),
                new Step(200, s -> s.spreader().setRotationX(0)),
                new Step(230, s -> s.spreader().paddingColor = DyeColor.RED),
                new Step(260, s -> s.set(SPREADER.below(), BotaniaBlocks.turntable)),
                new Step(360, s -> s.set(SPREADER.below(), Blocks.AIR)));
    }

    @GameTest(template = AREA, batch = BATCH + "redstone", timeoutTicks = 1000)
    public static void redstoneStopsAndPulsesTheSame(GameTestHelper helper) {
        compare(helper, 400, 1, 200, scene -> place(scene, BotaniaBlocks.manaSpreader),
                new Step(50, s -> s.set(BEHIND, Blocks.REDSTONE_BLOCK)),
                new Step(120, s -> s.set(BEHIND, Blocks.AIR)),
                new Step(180, s -> place(s, BotaniaBlocks.redstoneSpreader)),
                new Step(230, s -> s.set(BEHIND, Blocks.REDSTONE_BLOCK)),
                new Step(260, s -> s.set(BEHIND, Blocks.AIR)),
                new Step(290, s -> s.set(BEHIND, Blocks.REDSTONE_BLOCK)));
    }

    @GameTest(template = AREA, batch = BATCH + "receiver", timeoutTicks = 1000)
    public static void aReceiverThatGoesAwayIsForgottenAtOnce(GameTestHelper helper) {
        compare(helper, 350, 2, 150, scene -> place(scene, BotaniaBlocks.manaSpreader),
                new Step(50, s -> s.set(POOL, Blocks.AIR)),
                new Step(100, s -> s.set(POOL, BotaniaBlocks.manaPool)),
                new Step(150, s -> s.set(POOL, BotaniaBlocks.dilutedPool)),
                // Same block, another block entity.
                new Step(200, s -> {
                    s.level.removeBlockEntity(s.poolPos);
                    s.level.getBlockEntity(s.poolPos);
                }),
                new Step(250, s -> s.set(POOL, Blocks.STONE)),
                new Step(300, s -> s.set(POOL, BotaniaBlocks.manaPool)));
    }

    @GameTest(template = AREA, batch = BATCH + "entities", timeoutTicks = 1000)
    public static void anEntityInTheWayChangesNothingMore(GameTestHelper helper) {
        compare(helper, 350, 1, 100, scene -> place(scene, BotaniaBlocks.manaSpreader),
                new Step(50, s -> spawnCow(s, 0.9)),
                new Step(100, BotaniaSpreaderGameTests::removeCows),
                new Step(150, s -> spawnCow(s, 2.5)),
                new Step(200, BotaniaSpreaderGameTests::removeCows),
                new Step(240, s -> spawnCow(s, 1.4)),
                new Step(300, BotaniaSpreaderGameTests::removeCows));
    }

    @GameTest(template = AREA, batch = BATCH + "restart", timeoutTicks = 700)
    public static void aSpreaderLoadedFromDiskGoesOnTheSame(GameTestHelper helper) {
        compare(helper, 250, 1, 150, scene -> place(scene, BotaniaBlocks.manaSpreader),
                new Step(90, s -> reload(s, s.spreaderPos)),
                new Step(150, s -> reload(s, s.poolPos)));
    }

    /**
     * A spreader that ticks reads its path every tick, and that alone keeps the chunk of its receiver loaded: both
     * only unload together. Redstone empties the sky first, as entities come back from disk at their own pace.
     */
    @GameTest(template = AREA, batch = BATCH + "chunk", timeoutTicks = 1600)
    public static void aFarReceiverComesBackWithItsChunk(GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos spreader = new BlockPos((helper.absolutePos(SPREADER).getX() & ~15) + 2052, 100, 8);
        final BlockPos pool = spreader.west(40);
        force(level, spreader, pool, true);
        compare(helper, new Scene(level, spreader, pool), new Scene(level, spreader, pool), 750, 1, 300, scene -> {
                    place(scene, BotaniaBlocks.gaiaSpreader);
                    scene.manaPerTick = 0;
                },
                new Step(50, s -> s.manaPerTick = 40),
                new Step(200, s -> s.set(BEHIND, Blocks.REDSTONE_BLOCK)),
                new Step(300, s -> {
                    s.watched = false;
                    force(level, spreader, pool, false);
                }),
                new Step(400, s -> {
                    if (level.hasChunkAt(spreader) || level.hasChunkAt(pool)) {
                        throw new IllegalStateException("The chunks of the spreader and the pool should be unloaded");
                    }
                    force(level, spreader, pool, true);
                }),
                new Step(450, s -> {
                    s.watched = true;
                    s.set(BEHIND, Blocks.AIR);
                }));
        helper.runAtTickTime(1502, () -> force(level, spreader, pool, false));
    }

    /** An armor stand no projectile can hit, and that throws once the trace is made: only our own check can be asking. */
    @GameTest(template = AREA, batch = BATCH + "failure", timeoutTicks = 200)
    public static void anErrorOfOursGivesBotaniaItsOwnCodeBack(GameTestHelper helper) {
        final Scene scene = scene(helper);
        final boolean[] armed = {false};
        place(scene, BotaniaBlocks.manaSpreader);
        final Vec3 onPath = scene.at(ON_PATH).getBottomCenter();
        final ArmorStand stand = new ArmorStand(scene.level, onPath.x, onPath.y, onPath.z) {
            @Override
            public boolean canBeHitByProjectile() {
                if (armed[0]) {
                    armed[0] = false;
                    throw new IllegalStateException("caused by a test");
                }
                return false;
            }
        };
        stand.setNoGravity(true);
        scene.level.addFreshEntity(stand);
        helper.runAtTickTime(10, () -> {
            try {
                scene.spreader().receiveMana(1);
                final long reused = BotaniaTweaks.simulationsReused;
                scene.spreader().receiveMana(1);
                helper.assertValueEqual(BotaniaTweaks.simulationsReused, reused + 1, "simulations reused before the error");
                armed[0] = true;
                scene.spreader().receiveMana(1);
                helper.assertTrue(ModulePatch.BOTANIA.failed(), "The patch should be off");
                helper.assertTrue(!BotaniaTweaks.reuseBurstSimulation(), "The patch should be off");
                scene.spreader().receiveMana(200);
                helper.assertValueEqual(BotaniaTweaks.simulationsReused, reused + 1, "simulations reused after the error");
                helper.assertValueEqual(scene.spreader().getBinding(), scene.poolPos, "block aimed at");
            } finally {
                ModulePatch.BOTANIA.resetFailure();
                stand.discard();
            }
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(((ManaReceiver) scene.level.getBlockEntity(scene.poolPos)).getCurrentMana() > 0, "The pool should have mana");
            scene.clear();
            helper.succeed();
        });
    }

    private static Scene scene(GameTestHelper helper) {
        return new Scene(helper.getLevel(), helper.absolutePos(SPREADER), helper.absolutePos(POOL));
    }

    private static void compare(GameTestHelper helper, int length, int minAims, int minReused, Consumer<Scene> build, Step... steps) {
        compare(helper, scene(helper), scene(helper), length, minAims, minReused, build, steps);
    }

    /** Plays the scene with the switch off, then on, and compares every tick. */
    private static void compare(GameTestHelper helper, Scene off, Scene on, int length, int minAims, int minReused,
                                Consumer<Scene> build, Step... steps) {
        play(helper, off, false, 1, length, build, steps);
        final int second = length + 2;
        play(helper, on, true, second, length, build, steps);
        final long[] reused = new long[2];
        helper.runAtTickTime(1, () -> reused[0] = BotaniaTweaks.simulationsReused);
        helper.runAtTickTime(second - 1, () -> reused[1] = BotaniaTweaks.simulationsReused);
        helper.runAtTickTime(second + length, () -> {
            helper.assertValueEqual(reused[1], reused[0], "simulations reused with the switch off");
            for (int i = 0; i < length; i++) {
                if (!off.timeline.get(i).equals(on.timeline.get(i))) {
                    helper.fail("Tick " + i + " differs\n  off: " + off.timeline.get(i) + "\n  on:  " + on.timeline.get(i));
                }
            }
            final long skipped = BotaniaTweaks.simulationsReused - reused[1];
            ArcadiaTweaks.LOGGER.info("[botania] {}: {} ticks the same, {} blocks aimed at, {} simulations reused, ends with {}",
                    helper.testInfo.getTestName(), length, on.aims(), skipped, on.timeline.getLast());
            helper.assertTrue(on.aims() >= minAims, "The scene aimed at " + on.aims() + " different blocks only");
            helper.assertTrue(skipped >= minReused, "Only " + skipped + " simulations reused");
            helper.succeed();
        });
    }

    private static void play(GameTestHelper helper, Scene scene, boolean reuse, int start, int length, Consumer<Scene> build, Step... steps) {
        for (int i = 0; i < length; i++) {
            final int tick = i;
            helper.runAtTickTime(start + i, () -> {
                if (tick == 0) {
                    ArcadiaConfig.BOTANIA.reuseBurstSimulation.set(reuse);
                    scene.clear();
                    build.accept(scene);
                }
                for (Step step : steps) {
                    if (step.tick() == tick) {
                        step.change().accept(scene);
                    }
                }
                scene.tick();
                if (tick == length - 1) {
                    scene.clear();
                    ArcadiaConfig.BOTANIA.reuseBurstSimulation.set(true);
                }
            });
        }
    }

    private static void place(Scene scene, Block spreader) {
        scene.level.setBlockAndUpdate(scene.spreaderPos, spreader.defaultBlockState());
        scene.level.setBlockAndUpdate(scene.poolPos, BotaniaBlocks.manaPool.defaultBlockState());
    }

    /** Sneak and click the middle of one side with the Wand of the Forest: the spreader turns that way. */
    private static void useWand(Scene scene, Direction side) {
        final ServerPlayer player = FakePlayerFactory.get(scene.level, new GameProfile(UUID.randomUUID(), "wand"));
        final Vec3 centre = scene.spreaderPos.getCenter();
        final Vec3 eyes = centre.add(Vec3.atLowerCornerOf(side.getNormal()).scale(2));
        player.setPos(eyes.x, eyes.y - player.getEyeHeight(), eyes.z);
        player.setYRot(side.getOpposite().toYRot());
        player.setXRot(0);
        player.setShiftKeyDown(true);
        final float before = scene.spreader().rotationX;
        scene.spreader().onUsedByWand(player, new ItemStack(BotaniaItems.twigWand), side);
        if (scene.spreader().rotationX == before) {
            throw new IllegalStateException("The wand did not turn the spreader");
        }
    }

    private static void spawnCow(Scene scene, double blocksBeforePool) {
        final Cow cow = new Cow(EntityType.COW, scene.level);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        cow.setPos(scene.poolPos.getBottomCenter().add(blocksBeforePool, 0, 0));
        scene.level.addFreshEntity(cow);
    }

    private static void removeCows(Scene scene) {
        scene.level.getEntitiesOfClass(Cow.class, scene.bounds()).forEach(Entity::discard);
    }

    private static void reload(Scene scene, BlockPos pos) {
        final BlockState state = scene.level.getBlockState(pos);
        final CompoundTag saved = scene.level.getBlockEntity(pos).saveWithFullMetadata(scene.level.registryAccess());
        scene.level.removeBlockEntity(pos);
        scene.level.getBlockEntity(pos).loadWithComponents(saved, scene.level.registryAccess());
        scene.level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }

    /** A chunk only ticks with its neighbours around it: they are loaded here so that it starts within a few ticks. */
    private static void force(ServerLevel level, BlockPos from, BlockPos to, boolean forced) {
        ChunkPos.rangeClosed(new ChunkPos(from), new ChunkPos(to)).forEach(chunk -> {
            level.setChunkForced(chunk.x, chunk.z, forced);
            if (forced) {
                ChunkPos.rangeClosed(chunk, 2).forEach(near -> level.getChunk(near.x, near.z));
            }
        });
    }
}
