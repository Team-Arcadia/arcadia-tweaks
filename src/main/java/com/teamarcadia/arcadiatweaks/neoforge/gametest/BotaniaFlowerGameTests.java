package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.FlowerScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import velrondevs.botania.api.block_entity.BindableSpecialFlowerBlockEntity;
import velrondevs.botania.api.block_entity.SpecialFlowerBlockEntity;
import velrondevs.botania.registry.BotaniaFlowerBlocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Bubbell, Exoflame and Munchdew with and without the scans that skip sections: the same blocks change, in the same
 * order, for the same mana.
 *
 * <p>The switch is global, so each test has its own batch.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BotaniaFlowerGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID + "_botania_flowers_";
    private static final int ABOVE_THE_TESTS = 40;

    private BotaniaFlowerGameTests() {}

    /** Blocks placed for a test, put back as they were at the end of the same tick. */
    private static final class Scene {
        final ServerLevel level;
        private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

        Scene(ServerLevel level) {
            this.level = level;
        }

        void set(BlockPos pos, BlockState state) {
            if (level.isOutsideBuildHeight(pos) || level.getBlockEntity(pos) != null) return;
            before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }

        void scatter(Random random, BlockPos centre, int reach, int count, Block block) {
            for (int i = 0; i < count; i++) {
                set(centre.offset(random.nextInt(2 * reach + 1) - reach, random.nextInt(2 * reach + 1) - reach,
                        random.nextInt(2 * reach + 1) - reach), block.defaultBlockState());
            }
        }

        BindableSpecialFlowerBlockEntity<?> plant(BlockPos pos, Block flower) {
            set(pos, flower.defaultBlockState());
            return (BindableSpecialFlowerBlockEntity<?>) level.getBlockEntity(pos);
        }

        void tick(BindableSpecialFlowerBlockEntity<?> flower) {
            SpecialFlowerBlockEntity.commonTick(level, flower.getBlockPos(), flower.getBlockState(), flower);
        }

        String blocks() {
            final StringBuilder out = new StringBuilder();
            before.keySet().forEach(pos -> out.append(level.getBlockState(pos)).append(' '));
            return out.toString();
        }

        void clear() {
            before.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            before.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        }
    }

    private interface Play {
        /** Runs the flower and records what it did. */
        void run(Scene scene, List<String> record);
    }

    private static List<String> compare(GameTestHelper helper, String flower, Play play) {
        final List<List<String>> records = new ArrayList<>();
        for (boolean skip : new boolean[] {false, true}) {
            ArcadiaConfig.BOTANIA.skipUselessFlowerScans.set(skip);
            final long before = BotaniaTweaks.flowerScans;
            final Scene scene = new Scene(helper.getLevel());
            final List<String> record = new ArrayList<>();
            play.run(scene, record);
            scene.clear();
            records.add(record);
            helper.assertValueEqual(BotaniaTweaks.flowerScans > before, skip, "short scans of the " + flower + ", switch " + skip);
        }
        final List<String> off = records.get(0);
        final List<String> on = records.get(1);
        helper.assertValueEqual(on.size(), off.size(), "recorded states of the " + flower);
        for (int i = 0; i < off.size(); i++) {
            if (!off.get(i).equals(on.get(i))) {
                helper.fail(flower + ", state " + i + " differs\noff: " + off.get(i) + "\non: " + on.get(i));
            }
        }
        return off;
    }

    /** In open air, against the build limit and in the bottom layers. */
    private static List<BlockPos> heights(GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos here = helper.absolutePos(BlockPos.ZERO);
        return List.of(here.above(ABOVE_THE_TESTS), here.atY(level.getMaxBuildHeight() - 3), here.atY(level.getMinBuildHeight() + 2));
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "scan")
    public static void aScanFindsTheSameBlocksInTheSameOrder(GameTestHelper helper) {
        final Random random = new Random(926);
        final Predicate<BlockState> water = state -> state.is(Blocks.WATER);
        final Predicate<BlockState> solid = state -> !state.isAir() && !state.is(Blocks.WATER);
        int found = 0;
        for (BlockPos centre : heights(helper)) {
            final Scene scene = new Scene(helper.getLevel());
            scene.scatter(random, centre, 12, 500, Blocks.WATER);
            scene.scatter(random, centre, 12, 100, Blocks.STONE);
            for (int reach = 0; reach <= 12; reach++) {
                final BlockPos from = centre.offset(-reach, -reach, -reach);
                final BlockPos to = centre.offset(reach, reach, reach);
                final int limit = reach * reach;
                for (Predicate<BlockState> wanted : List.of(water, solid)) {
                    final List<BlockPos> box = filter(scene.level, from, to, wanted);
                    final List<BlockPos> sphere = box.stream().filter(pos -> centre.distSqr(pos) < limit).toList();
                    helper.assertValueEqual(copy(FlowerScan.box(scene.level, from, to, wanted)), box, "box of " + reach + " around " + centre);
                    helper.assertValueEqual(copy(FlowerScan.sphere(scene.level, from, to, wanted)), sphere, "sphere of " + reach + " around " + centre);
                    found += sphere.size();
                }
            }
            scene.clear();
        }
        helper.assertTrue(found > 1000, "Only " + found + " blocks found");
        helper.succeed();
    }

    private static List<BlockPos> filter(ServerLevel level, BlockPos from, BlockPos to, Predicate<BlockState> wanted) {
        final List<BlockPos> out = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (wanted.test(level.getBlockState(pos))) out.add(pos.immutable());
        }
        return out;
    }

    private static List<BlockPos> copy(Iterable<BlockPos> scan) {
        final List<BlockPos> out = new ArrayList<>();
        scan.forEach(pos -> out.add(pos.immutable()));
        return out;
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "bubbell")
    public static void aBubbellDriesTheSameWater(GameTestHelper helper) {
        for (Block kind : List.of(BotaniaFlowerBlocks.bubbell, BotaniaFlowerBlocks.bubbellChibi)) {
            for (BlockPos pos : heights(helper)) {
                final List<String> states = compare(helper, kind + " at " + pos.getY(), (scene, record) -> {
                    final var bubbell = scene.plant(pos, kind);
                    scene.scatter(new Random(12), pos, 13, 600, Blocks.WATER);
                    bubbell.addMana(460);
                    for (int i = 0; i < 125; i++) {
                        scene.tick(bubbell);
                        record.add(bubbell.getMana() + " " + scene.blocks());
                    }
                });
                helper.assertTrue(states.getLast().contains("fake_air"), "No water was dried");
                helper.assertTrue(states.getLast().contains("minecraft:water"), "No water was left out of reach");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "exoflame")
    public static void anExoflameHeatsTheSameFurnaces(GameTestHelper helper) {
        final BlockPos pos = helper.absolutePos(BlockPos.ZERO).above(ABOVE_THE_TESTS);
        final List<BlockPos> furnaces = List.of(pos.offset(-5, -2, -5), pos.offset(5, 2, 5), pos.offset(4, 0, -5), pos.offset(-3, 1, 2),
                pos.offset(0, -1, 5), pos.offset(6, 0, 0));
        final List<String> states = compare(helper, "Exoflame", (scene, record) -> {
            scene.set(pos.offset(1, 0, 1), Blocks.CHEST.defaultBlockState());
            final List<AbstractFurnaceBlockEntity> lit = new ArrayList<>();
            for (BlockPos at : furnaces) {
                scene.set(at, Blocks.FURNACE.defaultBlockState());
                final var furnace = (AbstractFurnaceBlockEntity) scene.level.getBlockEntity(at);
                furnace.setItem(0, new ItemStack(Items.RAW_IRON, 3));
                lit.add(furnace);
            }
            final var exoflame = scene.plant(pos, BotaniaFlowerBlocks.exoflame);
            for (int i = 0; i < 600; i++) {
                exoflame.addMana(i == 0 ? exoflame.getMaxMana() : 7);
                scene.tick(exoflame);
                final StringBuilder state = new StringBuilder().append(exoflame.getMana());
                for (AbstractFurnaceBlockEntity furnace : lit) {
                    AbstractFurnaceBlockEntity.serverTick(scene.level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
                    state.append(' ').append(furnace.saveWithoutMetadata(scene.level.registryAccess()));
                }
                record.add(state.toString());
            }
            final int smelted = lit.stream().limit(5).mapToInt(furnace -> furnace.getItem(2).getCount()).sum();
            final boolean outOfReach = lit.getLast().getItem(2).isEmpty();
            lit.forEach(AbstractFurnaceBlockEntity::clearContent);
            helper.assertTrue(smelted > 0, "No furnace smelted anything");
            helper.assertTrue(outOfReach, "The furnace out of reach smelted something");
        });
        helper.assertTrue(states.stream().distinct().count() > 100, "The furnaces barely changed");
        helper.succeed();
    }

    /**
     * The Munchdew draws among the furthest leaves with a random share of 2 blocks. Leaves 3 steps apart leave it a
     * single choice.
     */
    @GameTest(template = TEMPLATE, batch = BATCH + "munchdew")
    public static void aMunchdewEatsTheSameLeaves(GameTestHelper helper) {
        final BlockPos pos = helper.absolutePos(BlockPos.ZERO).above(ABOVE_THE_TESTS);
        final List<BlockPos> leaves = List.of(pos.offset(8, 16, 8), pos.offset(-8, 0, -8), pos.offset(3, 5, -6));
        final BlockPos buried = pos.offset(-4, 6, 4);
        final BlockPos below = pos.offset(2, -1, 0);
        final BlockPos far = pos.offset(9, 2, 0);
        final List<String> states = compare(helper, "Munchdew", (scene, record) -> {
            for (int i = 0; i < leaves.size(); i++) {
                scene.set(leaves.get(i), leaf(7 - 3 * i));
            }
            for (BlockPos uneaten : List.of(buried, below, far)) {
                scene.set(uneaten, leaf(7));
            }
            for (Direction side : Direction.values()) {
                scene.set(buried.relative(side), Blocks.STONE.defaultBlockState());
            }
            final var munchdew = scene.plant(pos, BotaniaFlowerBlocks.munchdew);
            int mana = 0;
            for (int i = 0; i < 5000; i++) {
                scene.tick(munchdew);
                if (munchdew.getMana() != mana) {
                    mana = munchdew.getMana();
                    record.add("tick " + i + " mana " + mana + " " + scene.blocks());
                }
            }
            for (BlockPos uneaten : List.of(buried, below, far)) {
                helper.assertTrue(scene.level.getBlockState(uneaten).is(Blocks.OAK_LEAVES), "Ate a leaf out of reach");
            }
        });
        helper.assertValueEqual(states.size(), leaves.size(), "leaves eaten");
        helper.succeed();
    }

    private static BlockState leaf(int distance) {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, distance).setValue(LeavesBlock.PERSISTENT, true);
    }
}
