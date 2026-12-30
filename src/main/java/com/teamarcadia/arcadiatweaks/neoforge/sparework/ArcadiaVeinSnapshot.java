package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.google.common.collect.Multimap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

/**
 * Content of {@code ImmersiveEngineering-SaveData.dat} at one moment, and its encoding to the bytes that
 * Immersive Engineering and {@code NbtIo.writeCompressed} would produce, without a tag tree for the veins.
 *
 * <p>Position, mineral and radius of a vein are final: only the depletion has to be copied to freeze it.
 * Everything that is not a vein goes through the game's own tags, which also give the order of the keys.</p>
 *
 * @author vyrriox
 */
public final class ArcadiaVeinSnapshot {

    private static final String VEINS_KEY = "mineralVeins";
    private static final Set<String> VEIN_KEYS = Set.of("x", "z", "mineral", "radius", "depletion");
    private static final int BUFFER_SIZE = 1 << 16;

    private record DimensionVeins(ResourceKey<Level> dimension, MineralVein[] veins, int[] depletions) {}

    private final List<DimensionVeins> dimensions;
    private final CompoundTag root;

    private ArcadiaVeinSnapshot(List<DimensionVeins> dimensions, CompoundTag root) {
        this.dimensions = dimensions;
        this.root = root;
    }

    /**
     * Copies the state. The caller holds the lock of the vein list.
     *
     * @return null when a vein is null (its mineral id could not be read), which the original must handle
     */
    public static ArcadiaVeinSnapshot capture(Multimap<ResourceKey<Level>, MineralVein> veins, Multimap<UUID, ResourceLocation> receivedShaders) {
        final List<DimensionVeins> dimensions = new ArrayList<>();
        final ListTag dimensionList = new ListTag();
        for (ResourceKey<Level> dimension : veins.keySet()) {
            final DimensionVeins copy = copyOf(dimension, veins.get(dimension));
            if (copy == null) {
                return null;
            }
            dimensions.add(copy);
            final CompoundTag dimensionTag = new CompoundTag();
            dimensionTag.putString("dimension", dimension.location().toString());
            dimensionTag.put("veins", new ListTag());
            dimensionList.add(dimensionTag);
        }
        final CompoundTag data = new CompoundTag();
        data.put(VEINS_KEY, dimensionList);
        data.put("receivedShaderList", shaderList(receivedShaders));
        final CompoundTag root = new CompoundTag();
        root.put("data", data);
        NbtUtils.addCurrentDataVersion(root);
        // SavedData writes a copy, whose maps are smaller than the originals and list their keys in another order.
        return new ArcadiaVeinSnapshot(dimensions, root.copy());
    }

    private static DimensionVeins copyOf(ResourceKey<Level> dimension, Collection<MineralVein> source) {
        final MineralVein[] veins = new MineralVein[source.size()];
        final int[] depletions = new int[veins.length];
        final int[] next = {0};
        // The spliterator is the one of the backing ArrayList; the iterator checks the multimap at each step.
        source.spliterator().forEachRemaining(vein -> {
            final int i = next[0]++;
            veins[i] = vein;
            depletions[i] = vein == null ? -1 : vein.getDepletion();
        });
        for (MineralVein vein : veins) {
            if (vein == null) {
                return null;
            }
        }
        return new DimensionVeins(dimension, veins, depletions);
    }

    private static ListTag shaderList(Multimap<UUID, ResourceLocation> receivedShaders) {
        final ListTag list = new ListTag();
        for (UUID player : receivedShaders.keySet()) {
            final CompoundTag tag = new CompoundTag();
            tag.putUUID("player", player);
            final ListTag received = new ListTag();
            for (ResourceLocation shader : receivedShaders.get(player)) {
                if (shader != null) {
                    received.add(StringTag.valueOf(shader.toString()));
                }
            }
            tag.put("received", received);
            list.add(tag);
        }
        return list;
    }

    public int veinCount() {
        return dimensions.stream().mapToInt(d -> d.veins.length).sum();
    }

    /** Writes the gzipped file. Does not close {@code target}'s channel when the caller shields it. */
    public void writeCompressed(OutputStream target) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(new BufferedOutputStream(target))))) {
            write(out);
        }
    }

    void write(DataOutputStream out) throws IOException {
        out.writeByte(Tag.TAG_COMPOUND);
        out.writeUTF("");
        for (String key : root.getAllKeys()) {
            if (key.equals("data")) {
                writeData(out, root.getCompound(key));
            } else {
                writeEntry(out, key, root.get(key));
            }
        }
        out.writeByte(Tag.TAG_END);
    }

    private void writeData(DataOutputStream out, CompoundTag data) throws IOException {
        out.writeByte(Tag.TAG_COMPOUND);
        out.writeUTF("data");
        for (String key : data.getAllKeys()) {
            if (key.equals(VEINS_KEY)) {
                writeDimensions(out, data.getList(key, Tag.TAG_COMPOUND));
            } else {
                writeEntry(out, key, data.get(key));
            }
        }
        out.writeByte(Tag.TAG_END);
    }

    private void writeDimensions(DataOutputStream out, ListTag dimensionList) throws IOException {
        out.writeByte(Tag.TAG_LIST);
        out.writeUTF(VEINS_KEY);
        out.writeByte(dimensions.isEmpty() ? Tag.TAG_END : Tag.TAG_COMPOUND);
        out.writeInt(dimensions.size());
        for (int i = 0; i < dimensions.size(); i++) {
            final CompoundTag dimensionTag = dimensionList.getCompound(i);
            for (String key : dimensionTag.getAllKeys()) {
                if (key.equals("veins")) {
                    writeVeins(out, dimensions.get(i));
                } else {
                    writeEntry(out, key, dimensionTag.get(key));
                }
            }
            out.writeByte(Tag.TAG_END);
        }
    }

    private static void writeEntry(DataOutputStream out, String key, Tag tag) throws IOException {
        out.writeByte(tag.getId());
        out.writeUTF(key);
        tag.write(out);
    }

    private static void writeVeins(DataOutputStream out, DimensionVeins source) throws IOException {
        final MineralVein[] veins = source.veins;
        out.writeByte(Tag.TAG_LIST);
        out.writeUTF("veins");
        out.writeByte(veins.length == 0 ? Tag.TAG_END : Tag.TAG_COMPOUND);
        out.writeInt(veins.length);
        if (veins.length == 0) {
            return;
        }
        final CompoundTag sample = veins[0].writeToNBT().copy();
        if (!sample.getAllKeys().equals(VEIN_KEYS)) {
            throw new IOException("unknown vein format: " + sample.getAllKeys());
        }
        final String[] keys = sample.getAllKeys().toArray(String[]::new);
        final byte[][] headers = new byte[keys.length][];
        for (int k = 0; k < keys.length; k++) {
            headers[k] = entryHeader(sample.get(keys[k]).getId(), keys[k]);
        }

        final Map<ResourceLocation, byte[]> minerals = new HashMap<>();
        final byte[] buffer = new byte[BUFFER_SIZE];
        int at = 0;
        for (int i = 0; i < veins.length; i++) {
            final MineralVein vein = veins[i];
            byte[] mineral = minerals.get(vein.getMineralName());
            if (mineral == null) {
                mineral = utf(vein.getMineralName().toString());
                minerals.put(vein.getMineralName(), mineral);
            }
            // 128 bytes hold the five headers, four ints and the end byte.
            if (at + mineral.length + 128 > buffer.length) {
                out.write(buffer, 0, at);
                at = 0;
                if (mineral.length + 128 > buffer.length) {
                    throw new IOException("mineral id too long: " + mineral.length);
                }
            }
            for (int k = 0; k < keys.length; k++) {
                at = put(buffer, at, headers[k]);
                at = switch (keys[k]) {
                    case "x" -> putInt(buffer, at, vein.getPos().x());
                    case "z" -> putInt(buffer, at, vein.getPos().z());
                    case "radius" -> putInt(buffer, at, vein.getRadius());
                    case "depletion" -> putInt(buffer, at, source.depletions[i]);
                    default -> put(buffer, at, mineral);
                };
            }
            buffer[at++] = Tag.TAG_END;
        }
        out.write(buffer, 0, at);
    }

    private static byte[] entryHeader(byte type, String key) throws IOException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(type);
            out.writeUTF(key);
        }
        return bytes.toByteArray();
    }

    private static byte[] utf(String text) throws IOException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF(text);
        }
        return bytes.toByteArray();
    }

    private static int put(byte[] buffer, int at, byte[] bytes) {
        System.arraycopy(bytes, 0, buffer, at, bytes.length);
        return at + bytes.length;
    }

    private static int putInt(byte[] buffer, int at, int value) {
        buffer[at] = (byte) (value >>> 24);
        buffer[at + 1] = (byte) (value >>> 16);
        buffer[at + 2] = (byte) (value >>> 8);
        buffer[at + 3] = (byte) value;
        return at + 4;
    }
}
