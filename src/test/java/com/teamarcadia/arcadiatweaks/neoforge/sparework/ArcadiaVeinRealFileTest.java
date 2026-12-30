package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opt-in check and measure on the save of a real world, never part of the repository:
 * {@code ARCADIA_VEIN_FILE=<copy of ImmersiveEngineering-SaveData.dat> ./gradlew test --tests *RealFile*}.
 *
 * @author vyrriox
 */
@EnabledIfEnvironmentVariable(named = "ARCADIA_VEIN_FILE", matches = ".+")
final class ArcadiaVeinRealFileTest {

    private static final int REACH = 43;

    @Test
    void sameFileAndSameSearchesOnARealWorld() throws IOException {
        SharedConstants.tryDetectVersion();
        final Path source = Path.of(System.getenv("ARCADIA_VEIN_FILE"));
        final Multimap<ResourceKey<Level>, MineralVein> veins = ArrayListMultimap.create();
        final Multimap<UUID, ResourceLocation> shaders = ArrayListMultimap.create();
        final CompoundTag loaded = NbtIo.readCompressed(source, NbtAccounter.unlimitedHeap()).getCompound("data");
        for (Tag dimension : loaded.getList("mineralVeins", Tag.TAG_COMPOUND)) {
            final CompoundTag tag = (CompoundTag) dimension;
            tag.getList("veins", Tag.TAG_COMPOUND).forEach(vein -> veins.put(
                    ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension"))), MineralVein.readFromNBT((CompoundTag) vein)));
        }
        for (Tag player : loaded.getList("receivedShaderList", Tag.TAG_COMPOUND)) {
            final CompoundTag tag = (CompoundTag) player;
            tag.getList("received", Tag.TAG_STRING).forEach(shader -> shaders.put(tag.getUUID("player"), ResourceLocation.parse(shader.getAsString())));
        }

        final Path ours = Files.createTempFile("veins-ours", ".dat");
        final Path original = Files.createTempFile("veins-original", ".dat");
        try {
            for (int round = 0; round < 4; round++) {
                final long a = System.nanoTime();
                final ArcadiaVeinSnapshot snapshot = ArcadiaVeinSnapshot.capture(veins, shaders);
                final long b = System.nanoTime();
                try (OutputStream out = Files.newOutputStream(ours)) {
                    snapshot.writeCompressed(out);
                }
                final long c = System.nanoTime();
                final CompoundTag tag = originalTag(veins, loaded.getList("receivedShaderList", Tag.TAG_COMPOUND));
                final long d = System.nanoTime();
                final CompoundTag copied = tag.copy();
                final long e = System.nanoTime();
                NbtIo.writeCompressed(copied, original);
                final long f = System.nanoTime();
                System.out.printf("MEASURE %d veins. Server thread: original encode %d ms + copy %d ms, now copy %.1f ms. Worker: original %d ms, now %d ms%n",
                        snapshot.veinCount(), (d - c) / 1_000_000, (e - d) / 1_000_000, (b - a) / 1e6, (f - e) / 1_000_000, (c - b) / 1_000_000);
            }
            try (var left = new GZIPInputStream(Files.newInputStream(ours), 1 << 16); var right = new GZIPInputStream(Files.newInputStream(original), 1 << 16)) {
                byte[] block;
                long offset = 0;
                do {
                    block = left.readNBytes(1 << 20);
                    assertEquals(-1, java.util.Arrays.mismatch(block, right.readNBytes(1 << 20)), "after byte " + offset);
                    offset += block.length;
                } while (block.length > 0);
                System.out.println("MEASURE identical bytes: " + offset + ", file " + Files.size(ours) + " against " + Files.size(original));
            }
        } finally {
            Files.delete(ours);
            Files.delete(original);
        }
        for (ResourceKey<Level> dimension : veins.keySet()) {
            compareSearches(dimension, (List<MineralVein>) veins.get(dimension));
        }
    }

    private static void compareSearches(ResourceKey<Level> dimension, List<MineralVein> veins) {
        final ArcadiaVeinIndex index = new ArcadiaVeinIndex();
        final long start = System.nanoTime();
        index.follow(veins);
        System.out.printf("MEASURE %s: index of %d veins built in %d ms%n", dimension.location(), veins.size(), (System.nanoTime() - start) / 1_000_000);
        final Random random = new Random(5);
        final List<ColumnPos> positions = new ArrayList<>();
        for (int i = 0; i < 150; i++) {
            final ColumnPos near = veins.get(random.nextInt(veins.size())).getPos();
            positions.add(new ColumnPos(near.x() + random.nextInt(200) - 100, near.z() + random.nextInt(200) - 100));
            positions.add(new ColumnPos(random.nextInt(250_000) - 125_000, random.nextInt(250_000) - 125_000));
        }
        long scan = 0;
        long search = 0;
        int candidates = 0;
        for (ColumnPos position : positions) {
            final long a = System.nanoTime();
            final List<MineralVein> expected = matches(veins, position);
            final long b = System.nanoTime();
            index.follow(veins);
            final List<MineralVein> found = index.search(veins, position);
            final List<MineralVein> actual = matches(found, position);
            final long c = System.nanoTime();
            assertEquals(expected, actual);
            assertTrue(ArcadiaVeinIndex.holdsEveryMatch(found, veins, position, REACH));
            scan += b - a;
            search += c - b;
            candidates = Math.max(candidates, found.size());
        }
        System.out.printf("MEASURE %s: %d searches identical, full list %.2f ms each, index %.4f ms each, at most %d veins read%n",
                dimension.location(), positions.size(), scan / 1e6 / positions.size(), search / 1e6 / positions.size(), candidates);
    }

    private static List<MineralVein> matches(List<MineralVein> from, ColumnPos position) {
        return from.stream().filter(vein -> {
            final long dX = vein.getPos().x() - position.x();
            final long dZ = vein.getPos().z() - position.z();
            final long dSq = dX * dX + dZ * dZ;
            return dSq < vein.getRadius() * vein.getRadius() || dSq < REACH * REACH;
        }).toList();
    }

    private static CompoundTag originalTag(Multimap<ResourceKey<Level>, MineralVein> veins, ListTag players) {
        final ListTag dimensions = new ListTag();
        for (ResourceKey<Level> dimension : veins.keySet()) {
            final CompoundTag dimensionTag = new CompoundTag();
            dimensionTag.putString("dimension", dimension.location().toString());
            final ListTag list = new ListTag();
            for (MineralVein vein : veins.get(dimension)) {
                list.add(vein.writeToNBT());
            }
            dimensionTag.put("veins", list);
            dimensions.add(dimensionTag);
        }
        final CompoundTag data = new CompoundTag();
        data.put("mineralVeins", dimensions);
        data.put("receivedShaderList", players);
        final CompoundTag root = new CompoundTag();
        root.put("data", data);
        return NbtUtils.addCurrentDataVersion(root);
    }
}
