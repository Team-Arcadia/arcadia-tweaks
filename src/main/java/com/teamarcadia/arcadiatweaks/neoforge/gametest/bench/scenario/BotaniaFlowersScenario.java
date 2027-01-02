package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchScenario;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import velrondevs.botania.api.block_entity.BindableSpecialFlowerBlockEntity;
import velrondevs.botania.api.block_entity.GeneratingFlowerBlockEntity;
import velrondevs.botania.api.block_entity.SpecialFlowerBlockEntity;
import velrondevs.botania.xplat.XplatAbstractions;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One flower of each kind, far from the others, kept in the state where it works: full of mana, or empty when it makes
 * mana. The Bubbell stands in water. After each phase the tick of every flower is timed on its own, in microseconds.
 *
 * @author vyrriox
 */
public final class BotaniaFlowersScenario implements BenchScenario {

    private static final int SIDE = 9;
    private static final int SPACING = 20;
    private static final int TICKS = 400;
    /** One more than the reach of a Bubbell. */
    private static final int FLOOD = 13;

    private final Map<String, BlockPos> flowers = new LinkedHashMap<>();
    private final List<BlockPos> placed = new ArrayList<>();

    @Override
    public String id() {
        return "botania_flowers";
    }

    @Override
    public String description() {
        return "Botania flowers, one of each kind kept at work, each one timed on its own.";
    }

    @Override
    public List<BenchSwitches.Switch> switches() {
        return List.of(
                BenchSwitches.Switch.of("modules.botania", ArcadiaConfig.MODULE_BOTANIA_ENABLED),
                BenchSwitches.Switch.of("botania.skip_useless_flower_scans", ArcadiaConfig.BOTANIA.skipUselessFlowerScans)
        );
    }

    @Override
    public int footprint() {
        return SIDE * SPACING / 2 + 2;
    }

    @Override
    public void build(ServerLevel level, BlockPos origin) {
        for (Block block : BuiltInRegistries.BLOCK) {
            final var id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals("botania") || id.getPath().startsWith("floating_")) continue;
            final int index = flowers.size();
            final BlockPos pos = origin.offset((index % SIDE - SIDE / 2) * SPACING, 2, (index / SIDE - SIDE / 2) * SPACING);
            level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(pos) instanceof SpecialFlowerBlockEntity) {
                if (id.getPath().equals("bubbell")) flood(level, pos);
                flowers.put(id.getPath(), pos);
                placed.add(pos);
                placed.add(pos.below());
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void flood(ServerLevel level, BlockPos flower) {
        for (BlockPos pos : BlockPos.betweenClosed(flower.offset(-FLOOD, -FLOOD, -FLOOD), flower.offset(FLOOD, FLOOD, FLOOD))) {
            if (level.isEmptyBlock(pos)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed.add(pos.immutable());
            }
        }
    }

    private static void keepAtWork(SpecialFlowerBlockEntity flower) {
        if (flower instanceof BindableSpecialFlowerBlockEntity<?> bindable) {
            bindable.addMana(flower instanceof GeneratingFlowerBlockEntity ? -bindable.getMana() : bindable.getMaxMana());
        }
    }

    @Override
    public void tick(ServerLevel level) {
        for (BlockPos pos : flowers.values()) {
            if (level.getBlockEntity(pos) instanceof SpecialFlowerBlockEntity flower) keepAtWork(flower);
        }
    }

    @Override
    public Map<String, Double> afterPhase(ServerLevel level, boolean patchesOn) {
        final Map<String, Double> out = new LinkedHashMap<>();
        flowers.forEach((name, pos) -> {
            if (level.getBlockEntity(pos) instanceof SpecialFlowerBlockEntity flower) {
                long total = 0;
                for (int i = 0; i < TICKS; i++) {
                    keepAtWork(flower);
                    final long start = System.nanoTime();
                    SpecialFlowerBlockEntity.commonTick(level, pos, flower.getBlockState(), flower);
                    total += System.nanoTime() - start;
                }
                out.put(name, total / 1e3 / TICKS);
            }
        });
        final Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        long loonium = 0;
        final long start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            if (XplatAbstractions.INSTANCE.looniumComponent(zombie).isSlowDespawn()) loonium++;
        }
        out.put("looniumComponent", (System.nanoTime() - start) / 1e3 / 100_000 + loonium);
        return out;
    }

    @Override
    public Map<String, Object> size() {
        return Map.of("flowers", flowers.size());
    }

    @Override
    public void teardown(ServerLevel level) {
        placed.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        placed.clear();
        flowers.clear();
    }
}
