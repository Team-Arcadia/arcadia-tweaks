package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.storage.StorageRepository;
import com.teamarcadia.arcadiatweaks.common.modules.refinedstorage.RefinedStorageRuntimeFlags;
import com.teamarcadia.arcadiatweaks.neoforge.refinedstorage.ArcadiaStorageSaveCache;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.IOUtilities;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Times saves of the Refined Storage saved data ({@code refinedstorage_storages}) the way
 * {@code SavedData.save(File, Provider)} runs them in NeoForge 21.1: on the server thread the data is
 * encoded ({@code save(CompoundTag, Provider)} plus the data version) and the tag is copied, as S5 does it when on; the
 * copy is then compressed and written on the IO pool. Here the compression is done in memory on the
 * server thread and timed apart; nothing is written to disk.
 *
 * <p>Keys ({@code prefix} + name), means over the timed saves unless stated:
 * {@code EncodeMs}, {@code CopyMs}, {@code CompressMs}, {@code ServerThreadMs} (encode + copy: what an
 * autosave costs the tick), {@code FileSaveMs} (the same through the real {@code save(File, Provider)}, one save to a
 * temporary file, the write itself left out), {@code ServerThreadMedianMs}, {@code ServerThreadMaxMs}, {@code TotalMs}
 * (encode + copy + compress), {@code Kb} (compressed size), {@code TagKb}
 * (the tag in memory, as Minecraft counts it: what the cache keeps), {@code Saves}, and the save cache counters
 * of these saves: {@code CacheHits}, {@code CacheMisses}, {@code CacheVerifications}.
 *
 * @author vyrriox
 */
final class RsSaveTimer {

    /** Something done before each timed save, e.g. changing a few disks. */
    interface BeforeSave {
        void run(int saveIndex);
    }

    private RsSaveTimer() {}

    static Map<String, Double> time(ServerLevel level, String prefix, int saves, BeforeSave before) {
        final Map<String, Double> out = new LinkedHashMap<>();
        final StorageRepository repo = RefinedStorageApi.INSTANCE.getStorageRepository(level);
        if (!(repo instanceof SavedData data)) {
            return out;
        }
        final double[] encode = new double[saves];
        final double[] copy = new double[saves];
        final double[] compress = new double[saves];
        final double[] serverThread = new double[saves];
        long bytes = 0;
        long tagBytes = 0;
        final long hits0 = ArcadiaStorageSaveCache.hits();
        final long misses0 = ArcadiaStorageSaveCache.misses();
        final long verify0 = ArcadiaStorageSaveCache.verifications();
        for (int s = 0; s < saves; s++) {
            before.run(s);
            final long t0 = System.nanoTime();
            final CompoundTag tag = new CompoundTag();
            ArcadiaStorageSaveCache.onFileSaveStart(RefinedStorageRuntimeFlags.storageSaveSkipCopy());
            tag.put("data", data.save(new CompoundTag(), level.registryAccess()));
            ArcadiaStorageSaveCache.onFileSaveEnd();
            NbtUtils.addCurrentDataVersion(tag);
            final long t1 = System.nanoTime();
            final CompoundTag copied = ArcadiaStorageSaveCache.hasSharedDisks() ? ArcadiaStorageSaveCache.copyForWriter(tag) : tag.copy();
            final long t2 = System.nanoTime();
            final ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try {
                NbtIo.writeCompressed(copied, bos);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            final long t3 = System.nanoTime();
            encode[s] = (t1 - t0) / 1e6;
            copy[s] = (t2 - t1) / 1e6;
            compress[s] = (t3 - t2) / 1e6;
            serverThread[s] = (t2 - t0) / 1e6;
            bytes = bos.size();
            tagBytes = tag.sizeInBytes();
        }
        out.put(prefix + "FileSaveMs", timeFileSave(level, data, () -> before.run(saves)));
        out.put(prefix + "EncodeMs", mean(encode));
        out.put(prefix + "CopyMs", mean(copy));
        out.put(prefix + "CompressMs", mean(compress));
        out.put(prefix + "ServerThreadMs", mean(serverThread));
        final double[] sorted = serverThread.clone();
        Arrays.sort(sorted);
        out.put(prefix + "ServerThreadMedianMs", sorted.length % 2 == 1 ? sorted[sorted.length / 2]
                : (sorted[sorted.length / 2 - 1] + sorted[sorted.length / 2]) / 2);
        out.put(prefix + "ServerThreadMaxMs", sorted[sorted.length - 1]);
        out.put(prefix + "TotalMs", mean(serverThread) + mean(compress));
        out.put(prefix + "Kb", bytes / 1024.0);
        out.put(prefix + "TagKb", tagBytes / 1024.0);
        out.put(prefix + "Saves", (double) saves);
        out.put(prefix + "CacheHits", (double) (ArcadiaStorageSaveCache.hits() - hits0));
        out.put(prefix + "CacheMisses", (double) (ArcadiaStorageSaveCache.misses() - misses0));
        out.put(prefix + "CacheVerifications", (double) (ArcadiaStorageSaveCache.verifications() - verify0));
        return out;
    }

    private static double timeFileSave(ServerLevel level, SavedData data, Runnable before) {
        try {
            final Path file = Files.createTempFile("arcadia-bench-rs", ".dat");
            before.run();
            data.setDirty();
            final long start = System.nanoTime();
            data.save(file.toFile(), level.registryAccess());
            final long end = System.nanoTime();
            IOUtilities.waitUntilIOWorkerComplete();
            Files.delete(file);
            return (end - start) / 1e6;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static double mean(double[] v) {
        double s = 0;
        for (double d : v) s += d;
        return v.length == 0 ? 0 : s / v.length;
    }
}
