package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchScenario;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.spark.SparkUpgradeType;
import velrondevs.botania.common.entity.ManaSparkEntity;
import velrondevs.botania.registry.BotaniaBlocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Large base: a field of mana pools that all carry a spark of the same colour. One pool in 16 pulls mana in
 * (dominant) and one in 16 hands it out (recessive). The bench drains the first and refills the others on every tick,
 * so mana keeps moving and no pool stays full.
 *
 * @author vyrriox
 */
public final class BotaniaSparksScenario implements BenchScenario {

    private static final int SIDE = 16;
    private static final int SPACING = 3;

    private final List<BlockPos> pools = new ArrayList<>();
    private final List<ManaSparkEntity> sparks = new ArrayList<>();

    @Override
    public String id() {
        return "botania_sparks";
    }

    @Override
    public String description() {
        return "Botania mana sparks: " + SIDE * SIDE + " pools " + SPACING + " blocks apart, each with a spark, one in 16 dominant and one in 16 recessive.";
    }

    @Override
    public List<BenchSwitches.Switch> switches() {
        return List.of();
    }

    @Override
    public int footprint() {
        return SIDE * SPACING / 2 + 2;
    }

    @Override
    public void build(ServerLevel level, BlockPos origin) {
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                final BlockPos pos = origin.offset((x - SIDE / 2) * SPACING, 1, (z - SIDE / 2) * SPACING);
                level.setBlock(pos, BotaniaBlocks.manaPool.defaultBlockState(), Block.UPDATE_ALL);
                pools.add(pos);
                final ManaSparkEntity spark = new ManaSparkEntity(level);
                spark.setPos(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
                level.addFreshEntity(spark);
                if (x % 4 == 1 && z % 4 == 1) {
                    spark.setUpgrade(SparkUpgradeType.DOMINANT);
                } else if (x % 4 == 3 && z % 4 == 3) {
                    spark.setUpgrade(SparkUpgradeType.RECESSIVE);
                }
                sparks.add(spark);
            }
        }
    }

    @Override
    public void tick(ServerLevel level) {
        for (ManaSparkEntity spark : sparks) {
            if (spark.getAttachedManaReceiver() instanceof ManaPool pool) {
                final int wanted = spark.getUpgrade() == SparkUpgradeType.DOMINANT ? 0 : pool.getMaxMana() / 2;
                pool.receiveMana(wanted - pool.getCurrentMana());
            }
        }
    }

    /** Saves, unloads and loads every spark again, as when the chunks of the base come back. */
    @Override
    public Map<String, Double> afterPhase(ServerLevel level, boolean patchesOn) {
        final List<CompoundTag> saved = new ArrayList<>();
        for (ManaSparkEntity spark : sparks) {
            final CompoundTag tag = new CompoundTag();
            spark.save(tag);
            saved.add(tag);
            spark.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        }
        sparks.clear();
        final long start = System.nanoTime();
        for (CompoundTag tag : saved) {
            final ManaSparkEntity spark = (ManaSparkEntity) EntityType.loadEntityRecursive(tag, level, entity -> entity);
            level.addWithUUID(spark);
            sparks.add(spark);
        }
        final long loaded = System.nanoTime();
        sparks.forEach(ManaSparkEntity::tick);
        final long ticked = System.nanoTime();
        return Map.of("loadAllMs", (loaded - start) / 1e6, "firstTickAfterLoadMs", (ticked - loaded) / 1e6,
                "sparksAlive", (double) sparks.stream().filter(Entity::isAlive).count());
    }

    @Override
    public Map<String, Object> size() {
        final Map<String, Object> m = new LinkedHashMap<>();
        m.put("pools", pools.size());
        m.put("dominant", sparks.stream().filter(spark -> spark.getUpgrade() == SparkUpgradeType.DOMINANT).count());
        m.put("recessive", sparks.stream().filter(spark -> spark.getUpgrade() == SparkUpgradeType.RECESSIVE).count());
        return m;
    }

    @Override
    public void teardown(ServerLevel level) {
        sparks.forEach(Entity::discard);
        sparks.clear();
        pools.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        pools.clear();
    }
}
