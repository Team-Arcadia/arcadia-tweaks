package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.api.shader.ShaderRegistry;
import blusunrize.immersiveengineering.common.IESaveData;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinIndex;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinSave;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkCounters;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPatchAudit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.neoforged.neoforge.common.IOUtilities;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

/**
 * The Immersive Engineering patches in a running server, against the original code on the same state. Every test
 * puts the vein list back as it was.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VeinDataGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID;
    private static final ModConfigSpec.BooleanValue SAVE = ArcadiaConfig.SPARE_WORK.immersiveEngineeringBackgroundVeinSave;
    private static final ModConfigSpec.BooleanValue INDEX = ArcadiaConfig.SPARE_WORK.immersiveEngineeringVeinIndex;

    private VeinDataGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 20)
    public static void veinPatchesAreAppliedAndOnByDefault(GameTestHelper helper) {
        helper.assertTrue(SpareWorkPatchAudit.veinSaveApplied(), "Vein save patch should be applied");
        helper.assertTrue(SpareWorkPatchAudit.veinIndexApplied(), "Vein index patch should be applied");
        helper.assertTrue(SAVE.get() && INDEX.get(), "Vein patches should default to on");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void veinFileIsTheSameAndImmersiveEngineeringReadsIt(GameTestHelper helper) {
        withVeins(helper.getLevel(), 4000, () -> {
            final ServerLevel level = helper.getLevel();
            final UUID player = new UUID(12, 34);
            ShaderRegistry.receivedShaders.put(player, ResourceLocation.parse("immersiveengineering:test"));
            final Path file = tempFile();
            try {
                final IESaveData data = new IESaveData();
                final byte[] original = SpareWorkGameTests.with(SAVE, false, () -> saved(data, level, file));
                final long before = SpareWorkCounters.veinSaves;
                final byte[] ours = SpareWorkGameTests.with(SAVE, true, () -> saved(data, level, file));
                helper.assertTrue(SpareWorkCounters.veinSaves == before + 1, "The background save should have run");
                helper.assertTrue(Arrays.equals(original, ours), "The file should be the same, byte for byte");
                helper.assertFalse(data.isDirty(), "Saved data is no longer marked as changed");

                final List<String> expected = describe();
                final CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompound("data");
                ExcavatorHandler.getMineralVeinList().clear();
                ShaderRegistry.receivedShaders.removeAll(player);
                new IESaveData(tag, level.registryAccess());
                helper.assertTrue(expected.equals(describe()), "Immersive Engineering should read the same veins back");
                helper.assertTrue(ShaderRegistry.receivedShaders.get(player).size() == 1, "Immersive Engineering should read the shaders back");
            } catch (IOException e) {
                throw new GameTestAssertException(e.toString());
            } finally {
                ShaderRegistry.receivedShaders.removeAll(player);
                delete(file);
            }
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void aChangeDuringTheWriteWaitsForTheNextSave(GameTestHelper helper) {
        withVeins(helper.getLevel(), 200, () -> {
            final ServerLevel level = helper.getLevel();
            final Path file = tempFile();
            final MineralVein vein = ExcavatorHandler.getMineralVeinList().get(level.dimension()).iterator().next();
            vein.setDepletion(10);
            final IESaveData data = new IESaveData();
            data.setDirty();
            data.save(file.toFile(), level.registryAccess());
            helper.assertFalse(data.isDirty(), "The copy is taken, nothing is left to save");
            vein.setDepletion(11);
            data.setDirty();
            IOUtilities.waitUntilIOWorkerComplete();
            helper.assertTrue(firstDepletion(file, level) == 10, "The file holds the state of the copy");
            helper.assertTrue(data.isDirty(), "The change made during the write is still to save");
            data.save(file.toFile(), level.registryAccess());
            IOUtilities.waitUntilIOWorkerComplete();
            helper.assertTrue(firstDepletion(file, level) == 11, "The next save holds the change");
            delete(file);
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void aRefusedVeinFileIsSavedAgainByTheOriginal(GameTestHelper helper) {
        withVeins(helper.getLevel(), 50, () -> {
            final ServerLevel level = helper.getLevel();
            final Path file = tempFile();
            final IESaveData data = new IESaveData();
            try {
                data.setDirty();
                data.save(file.resolveSibling("missing-folder").resolve("veins.dat").toFile(), level.registryAccess());
                IOUtilities.waitUntilIOWorkerComplete();
                helper.assertTrue(ArcadiaVeinSave.hasFailed(), "The failure should be known");
                helper.assertTrue(data.isDirty(), "Data that was not written is still to save");
                final long background = SpareWorkCounters.veinSaves;
                data.save(file.toFile(), level.registryAccess());
                IOUtilities.waitUntilIOWorkerComplete();
                helper.assertTrue(SpareWorkCounters.veinSaves == background, "After a failure the original save runs");
                helper.assertTrue(Files.size(file) > 0 && !data.isDirty(), "The original save should have written the file");
            } catch (IOException e) {
                throw new GameTestAssertException(e.toString());
            } finally {
                forgetFailure(ArcadiaVeinSave.class);
                delete(file);
            }
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void newChunksGetTheSameVeins(GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final ChunkPos centre = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        if (ExcavatorHandler.noiseGenerator == null) {
            // Immersive Engineering makes it with the first decorated chunk, which a flat test world never has.
            ExcavatorHandler.noiseGenerator = new PerlinSimplexNoise(RandomSource.create(level.getSeed()), List.of(0));
        }
        // Loads the chunks first: Immersive Engineering adds its own veins while they are generated.
        generate(level, centre, 1);
        withVeins(level, 0, () -> {
            int veins = 0;
            for (long seed = 1; seed <= 12; seed++) {
                final long current = seed;
                final List<String> original = SpareWorkGameTests.with(INDEX, false, () -> generated(level, centre, current));
                final long before = SpareWorkCounters.veinSearchesIndexed;
                final List<String> indexed = SpareWorkGameTests.with(INDEX, true, () -> generated(level, centre, current));
                helper.assertTrue(SpareWorkCounters.veinSearchesIndexed > before, "The index should have answered");
                helper.assertTrue(original.equals(indexed), "Same seed, same veins, same random draws: " + original + " / " + indexed);
                veins += original.size() - 1;
            }
            helper.assertTrue(veins > 12, "The test should create veins, got " + veins);
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void prospectingGivesTheSameVeinsAndWeights(GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        withVeins(level, 6000, () -> {
            final Random random = new Random(9);
            final List<ColumnPos> columns = new ArrayList<>();
            for (int i = 0; i < 4000; i++) {
                columns.add(new ColumnPos(random.nextInt(8000) - 4000, random.nextInt(8000) - 4000));
            }
            final List<String> original = SpareWorkGameTests.with(INDEX, false, () -> prospected(level, columns));
            final long before = SpareWorkCounters.veinSearchesIndexed;
            final List<String> indexed = SpareWorkGameTests.with(INDEX, true, () -> prospected(level, columns));
            helper.assertTrue(SpareWorkCounters.veinSearchesIndexed >= before + columns.size(), "The index should have answered");
            helper.assertTrue(original.equals(indexed), "Same veins, same order, same weights");
            helper.assertTrue(original.stream().filter(answer -> !answer.equals("[]")).count() > 500, "The columns should cross veins");
            helper.assertFalse(ArcadiaVeinIndex.hasFailed(), "The check against the whole list should agree");
        });
        helper.succeed();
    }

    // ---------------------------------------------------------------- Scenes

    /** Runs on scattered veins instead of the world's, under the lock, so no chunk being generated can join in. */
    private static void withVeins(ServerLevel level, int count, Runnable test) {
        final Multimap<ResourceKey<Level>, MineralVein> list = ExcavatorHandler.getMineralVeinList();
        synchronized (list) {
            final Multimap<ResourceKey<Level>, MineralVein> world = ArrayListMultimap.create(list);
            list.clear();
            try {
                final List<ResourceLocation> minerals = MineralMix.RECIPES.getRecipes(level).stream()
                        .map(RecipeHolder::id).sorted().toList();
                final Random random = new Random(count);
                for (int i = 0; i < count; i++) {
                    final MineralVein vein = new MineralVein(new ColumnPos(random.nextInt(8000) - 4000, random.nextInt(8000) - 4000),
                            minerals.get(random.nextInt(minerals.size())), 12 + random.nextInt(32));
                    vein.setDepletion(random.nextInt(100));
                    list.put(i % 5 == 0 ? Level.NETHER : level.dimension(), vein);
                }
                ExcavatorHandler.resetCache();
                test.run();
            } finally {
                list.clear();
                list.putAll(world);
                ExcavatorHandler.resetCache();
            }
        }
    }

    private static byte[] saved(IESaveData data, ServerLevel level, Path file) {
        data.setDirty();
        data.save(file.toFile(), level.registryAccess());
        IOUtilities.waitUntilIOWorkerComplete();
        try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(file))) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }

    private static int firstDepletion(Path file, ServerLevel level) {
        try {
            for (Tag dimension : NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompound("data").getList("mineralVeins", 10)) {
                if (((CompoundTag) dimension).getString("dimension").equals(level.dimension().location().toString())) {
                    return ((CompoundTag) dimension).getList("veins", 10).getCompound(0).getInt("depletion");
                }
            }
            throw new GameTestAssertException("no vein in the file");
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }

    private static List<String> generated(ServerLevel level, ChunkPos centre, long seed) {
        ExcavatorHandler.getMineralVeinList().clear();
        final RandomSource random = generate(level, centre, seed);
        final List<String> result = describe();
        result.add("next draw " + random.nextLong());
        return result;
    }

    private static RandomSource generate(ServerLevel level, ChunkPos centre, long seed) {
        final RandomSource random = RandomSource.create(seed);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                ExcavatorHandler.generatePotentialVein(level, level, new ChunkPos(centre.x + x, centre.z + z), random);
            }
        }
        return random;
    }

    private static List<String> prospected(ServerLevel level, List<ColumnPos> columns) {
        ExcavatorHandler.resetCache();
        return columns.stream().map(column -> ExcavatorHandler.getMineralWorldInfo(level, column).getAllVeins().stream()
                .map(pair -> describe(pair.getFirst()) + "=" + pair.getSecond()).toList().toString()).toList();
    }

    private static List<String> describe() {
        final List<String> result = new ArrayList<>();
        ExcavatorHandler.getMineralVeinList().forEach((dimension, vein) -> result.add(dimension.location() + " " + describe(vein)));
        return result;
    }

    private static String describe(MineralVein vein) {
        return vein.getPos() + " " + vein.getMineralName() + " " + vein.getRadius() + " " + vein.getDepletion();
    }

    private static Path tempFile() {
        try {
            return Files.createTempFile("arcadia-veins", ".dat");
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }

    /** A failure lasts until the restart of the server; the next tests need the patch again. */
    static void forgetFailure(Class<?> patch) {
        try {
            final var failed = patch.getDeclaredField("failed");
            failed.setAccessible(true);
            failed.setBoolean(null, false);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException(e.toString());
        }
    }
}
