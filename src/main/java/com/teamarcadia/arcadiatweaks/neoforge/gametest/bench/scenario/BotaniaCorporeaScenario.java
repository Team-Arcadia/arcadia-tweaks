package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchScenario;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import velrondevs.botania.common.block.block_entity.corporea.CorporeaCrystalCubeBlockEntity;
import velrondevs.botania.common.entity.CorporeaSparkEntity;
import velrondevs.botania.registry.BotaniaBlocks;
import velrondevs.botania.registry.BotaniaEntities;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Corporea storage room: barrels full of items with a spark on each, one master spark and a few crystal cubes that
 * count an item every second. After each phase the sparks are saved, unloaded and loaded again, and their first tick
 * is timed.
 *
 * @author vyrriox
 */
public final class BotaniaCorporeaScenario implements BenchScenario {

    private static final int SIDE = 10;
    private static final int LAYERS = 4;
    private static final int SPACING = 2;
    private static final int CUBES = 8;
    private static final Item[] STORED = {
            Items.STONE, Items.DIRT, Items.COBBLESTONE, Items.OAK_LOG, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND,
            Items.REDSTONE, Items.COAL, Items.SAND, Items.GRAVEL, Items.WHEAT
    };

    private final List<BlockPos> placed = new ArrayList<>();
    private final List<CorporeaSparkEntity> sparks = new ArrayList<>();

    @Override
    public String id() {
        return "botania_corporea";
    }

    @Override
    public String description() {
        return "Botania Corporea: " + SIDE * SIDE * LAYERS + " full barrels with a spark each and " + CUBES + " crystal cubes.";
    }

    @Override
    public List<BenchSwitches.Switch> switches() {
        return List.of(
                BenchSwitches.Switch.of("modules.botania", ArcadiaConfig.MODULE_BOTANIA_ENABLED),
                BenchSwitches.Switch.of("botania.skip_repeated_corporea_walks", ArcadiaConfig.BOTANIA.skipRepeatedCorporeaWalks)
        );
    }

    @Override
    public int footprint() {
        return SIDE * SPACING / 2 + 2;
    }

    @Override
    public void build(ServerLevel level, BlockPos origin) {
        for (int y = 0; y < LAYERS; y++) {
            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    final BlockPos pos = origin.offset((x - SIDE / 2) * SPACING, 1 + y * SPACING, (z - SIDE / 2) * SPACING);
                    final int index = placed.size();
                    if (index % (SIDE * SIDE * LAYERS / CUBES) == 1) {
                        level.setBlock(pos, BotaniaBlocks.corporeaCrystalCube.defaultBlockState(), Block.UPDATE_ALL);
                        ((CorporeaCrystalCubeBlockEntity) level.getBlockEntity(pos)).setRequestTarget(new ItemStack(Items.DIAMOND));
                    } else {
                        level.setBlock(pos, Blocks.BARREL.defaultBlockState(), Block.UPDATE_ALL);
                        final Container barrel = (Container) level.getBlockEntity(pos);
                        for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
                            barrel.setItem(slot, new ItemStack(STORED[(index + slot) % STORED.length], 64));
                        }
                    }
                    placed.add(pos);
                    final CorporeaSparkEntity spark = new CorporeaSparkEntity(BotaniaEntities.CORPOREA_SPARK, level);
                    spark.setPos(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
                    spark.setMaster(index == 0);
                    level.addFreshEntity(spark);
                    sparks.add(spark);
                }
            }
        }
    }

    @Override
    public Map<String, Double> afterPhase(ServerLevel level, boolean patchesOn) {
        final Map<String, Double> out = new LinkedHashMap<>();
        out.put("networkBeforeReload", (double) sparks.getFirst().getConnections().size());
        final List<CompoundTag> saved = new ArrayList<>();
        for (CorporeaSparkEntity spark : sparks) {
            final CompoundTag tag = new CompoundTag();
            spark.save(tag);
            saved.add(tag);
            spark.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        }
        sparks.clear();
        for (CompoundTag tag : saved) {
            final CorporeaSparkEntity spark = (CorporeaSparkEntity) EntityType.loadEntityRecursive(tag, level, entity -> entity);
            level.addWithUUID(spark);
            sparks.add(spark);
        }
        final long start = System.nanoTime();
        sparks.forEach(CorporeaSparkEntity::tick);
        out.put("firstTickAfterLoadMs", (System.nanoTime() - start) / 1e6);
        out.put("networkAfterReload", (double) sparks.getFirst().getConnections().size());
        return out;
    }

    @Override
    public Map<String, Object> size() {
        final Map<String, Object> m = new LinkedHashMap<>();
        m.put("inventories", placed.size() - CUBES);
        m.put("crystalCubes", CUBES);
        m.put("sparks", sparks.size());
        return m;
    }

    @Override
    public void teardown(ServerLevel level) {
        sparks.forEach(spark -> spark.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK));
        sparks.clear();
        for (BlockPos pos : placed) {
            if (level.getBlockEntity(pos) instanceof Container container) {
                container.clearContent();
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        placed.clear();
    }
}
