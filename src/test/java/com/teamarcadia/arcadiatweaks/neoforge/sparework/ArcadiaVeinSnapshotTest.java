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
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The background encoder gives, byte for byte, what Immersive Engineering's tags and {@code NbtIo} give.
 *
 * @author vyrriox
 */
final class ArcadiaVeinSnapshotTest {

    private static final ResourceKey<Level> OVERWORLD = dimension("minecraft:overworld");
    private static final ResourceKey<Level> NETHER = dimension("minecraft:the_nether");

    private final Multimap<ResourceKey<Level>, MineralVein> veins = ArrayListMultimap.create();
    private final Multimap<UUID, ResourceLocation> shaders = ArrayListMultimap.create();

    @BeforeAll
    static void gameVersion() {
        SharedConstants.tryDetectVersion();
    }

    @Test
    void sameBytesAsTheOriginal() throws IOException {
        fill(OVERWORLD, 5000, 1);
        fill(NETHER, 300, 2);
        for (int i = 0; i < 40; i++) {
            final UUID player = new UUID(i * 31L, -i);
            shaders.put(player, ResourceLocation.fromNamespaceAndPath("immersiveengineering", "shader_" + i));
            shaders.put(player, null);
            shaders.put(player, ResourceLocation.fromNamespaceAndPath("addon", "autre"));
        }
        assertSameAsOriginal();
    }

    @Test
    void sameBytesForAnEmptyWorld() throws IOException {
        assertSameAsOriginal();
        shaders.put(new UUID(1, 2), null);
        assertSameAsOriginal();
    }

    @Test
    void sameBytesForExtremeValues() throws IOException {
        for (int value : new int[] {0, -1, 1, Integer.MIN_VALUE, Integer.MAX_VALUE, -30_000_000, 255, 256}) {
            final MineralVein vein = new MineralVein(new ColumnPos(value, ~value), ResourceLocation.parse("addon:deep/path_" + (value & 7)), value);
            vein.setDepletion(value);
            veins.put(OVERWORLD, vein);
        }
        assertSameAsOriginal();
    }

    @Test
    void keepsTheDepletionOfTheMomentOfTheCopy() throws IOException {
        fill(OVERWORLD, 50, 3);
        final byte[] before = original();
        final ArcadiaVeinSnapshot snapshot = ArcadiaVeinSnapshot.capture(veins, shaders);
        veins.get(OVERWORLD).forEach(vein -> vein.setDepletion(vein.getDepletion() + 7));
        fill(OVERWORLD, 10, 4);
        fill(NETHER, 10, 5);
        assertArrayEquals(before, encoded(snapshot));
        assertSameAsOriginal();
    }

    @Test
    void leavesAnUnreadableVeinToTheOriginal() {
        fill(OVERWORLD, 3, 6);
        veins.put(OVERWORLD, null);
        assertNull(ArcadiaVeinSnapshot.capture(veins, shaders));
    }

    private void fill(ResourceKey<Level> dimension, int count, long seed) {
        final Random random = new Random(seed);
        for (int i = 0; i < count; i++) {
            final MineralVein vein = new MineralVein(new ColumnPos(random.nextInt(60_000_000) - 30_000_000, random.nextInt(60_000_000) - 30_000_000),
                    ResourceLocation.parse("immersiveengineering:mineral/vein_" + random.nextInt(25)), 12 + random.nextInt(32));
            vein.setDepletion(random.nextInt(4) == 0 ? random.nextInt(38400) : 0);
            veins.put(dimension, vein);
        }
    }

    private void assertSameAsOriginal() throws IOException {
        final ArcadiaVeinSnapshot snapshot = ArcadiaVeinSnapshot.capture(veins, shaders);
        assertEquals(veins.size(), snapshot.veinCount());
        final byte[] ours = encoded(snapshot);
        assertArrayEquals(original(), ours);
        assertEquals(tag(), NbtIo.read(new java.io.DataInputStream(new ByteArrayInputStream(ours)), NbtAccounter.unlimitedHeap()));
    }

    private static byte[] encoded(ArcadiaVeinSnapshot snapshot) throws IOException {
        final ByteArrayOutputStream file = new ByteArrayOutputStream();
        snapshot.writeCompressed(file);
        return unzipped(file);
    }

    private byte[] original() throws IOException {
        final ByteArrayOutputStream file = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag().copy(), file);
        return unzipped(file);
    }

    private static byte[] unzipped(ByteArrayOutputStream file) throws IOException {
        return new GZIPInputStream(new ByteArrayInputStream(file.toByteArray())).readAllBytes();
    }

    /** {@code IESaveData.save} and {@code SavedData.save}, on this test's data. */
    private CompoundTag tag() {
        final ListTag dimensions = new ListTag();
        for (ResourceKey<Level> dimension : veins.keySet()) {
            final CompoundTag dimensionTag = new CompoundTag();
            dimensionTag.putString("dimension", dimension.location().toString());
            final ListTag list = new ListTag();
            veins.get(dimension).forEach(vein -> list.add(vein.writeToNBT()));
            dimensionTag.put("veins", list);
            dimensions.add(dimensionTag);
        }
        final CompoundTag data = new CompoundTag();
        data.put("mineralVeins", dimensions);
        final ListTag players = new ListTag();
        for (UUID player : shaders.keySet()) {
            final CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("player", player);
            final ListTag received = new ListTag();
            shaders.get(player).stream().filter(shader -> shader != null).forEach(shader -> received.add(StringTag.valueOf(shader.toString())));
            playerTag.put("received", received);
            players.add(playerTag);
        }
        data.put("receivedShaderList", players);
        final CompoundTag root = new CompoundTag();
        root.put("data", data);
        return NbtUtils.addCurrentDataVersion(root);
    }

    private static ResourceKey<Level> dimension(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id));
    }
}
