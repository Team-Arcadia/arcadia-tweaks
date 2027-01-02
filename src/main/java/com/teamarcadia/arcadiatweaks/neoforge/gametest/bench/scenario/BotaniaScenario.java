package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchScenario;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.common.block.flower.generating.EndoflameBlockEntity;
import velrondevs.botania.registry.BotaniaBlocks;
import velrondevs.botania.registry.BotaniaFlowerBlocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mana farm: rows of Endoflames that burn coal blocks and fill a spreader aimed at a pool eight blocks away. Each
 * flower pours its mana every other tick, and each pour used to fly a whole test burst.
 *
 * @author vyrriox
 */
public final class BotaniaScenario implements BenchScenario {

    private static final int COLS = 4;
    private static final int ROWS = 20;
    private static final int COL_WIDTH = 12;
    private static final int ROW_WIDTH = 3;
    private static final int RANGE = 8;

    private final List<BlockPos> placed = new ArrayList<>();
    private int flowers;

    @Override
    public String id() {
        return "botania";
    }

    @Override
    public String description() {
        return "Botania mana farm: " + COLS * ROWS + " mana spreaders, each fed by two burning Endoflames and aimed at a mana pool "
                + RANGE + " blocks away.";
    }

    @Override
    public List<BenchSwitches.Switch> switches() {
        return List.of(
                BenchSwitches.Switch.of("modules.botania", ArcadiaConfig.MODULE_BOTANIA_ENABLED),
                BenchSwitches.Switch.of("botania.reuse_burst_simulation", ArcadiaConfig.BOTANIA.reuseBurstSimulation)
        );
    }

    @Override
    public int footprint() {
        return Math.max(COLS * COL_WIDTH, ROWS * ROW_WIDTH) + 2;
    }

    @Override
    public void build(ServerLevel level, BlockPos origin) {
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                final BlockPos pool = origin.offset(c * COL_WIDTH - COLS * COL_WIDTH / 2, 1, r * ROW_WIDTH - ROWS * ROW_WIDTH / 2);
                final BlockPos spreader = pool.east(RANGE);
                set(level, pool, BotaniaBlocks.manaPool);
                set(level, spreader, BotaniaBlocks.manaSpreader);
                for (BlockPos flower : List.of(spreader.east(), spreader.east(2))) {
                    set(level, flower.below(), Blocks.GRASS_BLOCK);
                    set(level, flower, BotaniaFlowerBlocks.endoflame);
                    if (level.getBlockEntity(flower) instanceof EndoflameBlockEntity endoflame) {
                        endoflame.setBindingPos(spreader);
                        flowers++;
                    }
                }
                final Vec3 fuel = spreader.east(2).getBottomCenter();
                final ItemEntity coal = new ItemEntity(level, fuel.x, fuel.y, fuel.z, new ItemStack(Items.COAL_BLOCK, 16), 0, 0, 0);
                // A block burns longer than the five minutes an item stays on the ground.
                coal.lifespan = Integer.MAX_VALUE;
                level.addFreshEntity(coal);
            }
        }
    }

    private void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
        placed.add(pos);
    }

    @Override
    public Map<String, Object> size() {
        final Map<String, Object> m = new LinkedHashMap<>();
        m.put("spreaders", COLS * ROWS);
        m.put("endoflames", flowers);
        m.put("pools", COLS * ROWS);
        return m;
    }

    @Override
    public void teardown(ServerLevel level) {
        for (BlockPos pos : placed) {
            level.getEntitiesOfClass(ItemEntity.class, new AABB(pos)).forEach(ItemEntity::discard);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        placed.clear();
    }
}
