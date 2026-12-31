package com.teamarcadia.arcadiatweaks.neoforge.refinedstorage;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * S3 - reuse of the encoded form of unchanged RS2 disks when the storage repository is saved.
 *
 * Every rule here falls back to the plain encoder:
 * <ul>
 *   <li>only values carrying {@link ArcadiaVersionedStorage} (RS {@code PlatformStorage} and
 *       {@code LimitedPlatformStorage}) and only the NBT save context are cached;</li>
 *   <li>a cached result is reused only when the disk content version is the one it was made
 *       at, and only successful results are stored;</li>
 *   <li>every save encodes one cached disk out of {@code verifyInterval} again, so each disk is
 *       compared once every {@code verifyInterval} saves without a save that pays for all of them:
 *       any difference logs one error, writes the fresh result and turns the cache off for the
 *       rest of the session;</li>
 *   <li>any exception thrown by the cache code is logged once, turns the cache off and the
 *       plain encoder result is used.</li>
 * </ul>
 * Single-threaded by contract: RS saves and mutates disks on the server thread.
 *
 * S5 - in a save to the file, a disk is copied when it is encoded instead of at every save. Only this
 * cache holds that copy: it is never changed, so NeoForge's IO worker can write it while the next save
 * reuses it. {@link #copyForWriter} still copies everything it did not make itself, and a save asked
 * by another mod gets its own copies.
 *
 * @author vyrriox
 */
public final class ArcadiaStorageSaveCache {

    /** A cached encoding whose tags nothing else can reach. */
    private record Detached(DataResult<?> result) {}

    private static volatile boolean disabledForSession;
    private static boolean saving;
    private static boolean sharing;
    private static final Set<Tag> shared = Collections.newSetFromMap(new IdentityHashMap<>());
    private static long sharedDisks;
    private static long saveCount;
    private static int verifyInterval;
    private static int nextVerifySlot;
    private static long hits;
    private static long misses;
    private static long verifications;

    private ArcadiaStorageSaveCache() {}

    /** Called at the start of every repository save. */
    public static void onSaveStart(int interval) {
        saving = true;
        saveCount++;
        verifyInterval = interval;
    }

    /** Called when a repository save returns. */
    public static void onSaveEnd() {
        saving = false;
    }

    /** Between the two calls above. Meaningful on the server thread only. */
    public static boolean isSaving() {
        return saving;
    }

    /**
     * Called around the encoding of the repository for its file.
     *
     * @param skipCopy config switch (module and S5)
     */
    public static void onFileSaveStart(boolean skipCopy) {
        shared.clear();
        sharing = skipCopy;
    }

    public static void onFileSaveEnd() {
        sharing = false;
    }

    /** True when the last file save handed out disks that {@link #copyForWriter} does not have to copy. */
    public static boolean hasSharedDisks() {
        return !shared.isEmpty();
    }

    /** The copy NeoForge makes of the root tag before the IO worker writes it, without the disks that are copies already. */
    public static CompoundTag copyForWriter(CompoundTag root) {
        final CompoundTag copy = new CompoundTag();
        for (String key : root.getAllKeys()) {
            final Tag tag = root.get(key);
            copy.put(key, "data".equals(key) && tag instanceof CompoundTag disks ? copyDisks(disks) : tag.copy());
        }
        shared.clear();
        return copy;
    }

    private static CompoundTag copyDisks(CompoundTag disks) {
        final CompoundTag copy = new CompoundTag(disks.size());
        for (String id : disks.getAllKeys()) {
            final Tag disk = disks.get(id);
            if (shared.contains(disk)) {
                sharedDisks++;
                copy.put(id, disk);
            } else {
                copy.put(id, disk.copy());
            }
        }
        return copy;
    }

    /** Spreads the disks over the verification interval, in the order they are created or loaded. */
    public static int takeVerifySlot() {
        return nextVerifySlot++ & Integer.MAX_VALUE;
    }

    private static boolean verifyInThisSave(ArcadiaVersionedStorage storage) {
        return verifyInterval > 0 && (saveCount + storage.arcadia$getVerifySlot()) % verifyInterval == 0;
    }

    /**
     * Encodes {@code input} with {@code delegate}, or returns the cached result of an unchanged
     * disk.
     *
     * @param enabled          config switch (module and S3)
     * @param cacheableContext true for the NBT save context: registry ops over NBT and an empty
     *                         prefix, which is how RS's map codec encodes every disk
     */
    @SuppressWarnings("unchecked")
    public static <V, T> DataResult<T> encode(
            Encoder<V> delegate,
            V input,
            DynamicOps<T> ops,
            T prefix,
            boolean enabled,
            boolean cacheableContext
    ) {
        if (!enabled || disabledForSession || !cacheableContext || !(input instanceof ArcadiaVersionedStorage storage)) {
            return delegate.encode(input, ops, prefix);
        }

        long version = 0L;
        DataResult<T> cached = null;
        boolean detached = false;
        boolean usable;
        boolean verify = false;
        try {
            version = storage.arcadia$getContentVersion();
            final Object kept = storage.arcadia$getCachedEncoding(version);
            detached = kept instanceof Detached;
            if (kept instanceof Detached own) {
                cached = (DataResult<T>) own.result();
            } else if (!sharing) {
                // A file save encodes such a disk again: another mod may have this tag, and may have changed it.
                cached = (DataResult<T>) kept;
            }
            verify = verifyInThisSave(storage);
            usable = true;
        } catch (RuntimeException e) {
            fail(e);
            usable = false;
        }

        if (usable && cached != null && !verify) {
            hits++;
            if (!detached) {
                return cached;
            }
            return sharing ? share(cached) : copyOf(cached);
        }

        final DataResult<T> fresh = delegate.encode(input, ops, prefix);
        if (!usable) {
            return fresh;
        }
        try {
            if (cached != null) {
                verifications++;
                if (!sameResult(cached, fresh)) {
                    mismatch(storage);
                    return fresh;
                }
            } else {
                misses++;
            }
            if (isCleanSuccess(fresh)) {
                if (detached) {
                    return sharing ? share(cached) : fresh;
                }
                if (sharing) {
                    final DataResult<T> own = copyOf(fresh);
                    storage.arcadia$setCachedEncoding(version, new Detached(own));
                    return share(own);
                }
                storage.arcadia$setCachedEncoding(version, fresh);
            }
        } catch (RuntimeException e) {
            fail(e);
        }
        return fresh;
    }

    private static <T> DataResult<T> share(DataResult<T> own) {
        shared.add((Tag) own.getOrThrow());
        return own;
    }

    @SuppressWarnings("unchecked")
    private static <T> DataResult<T> copyOf(DataResult<T> result) {
        return result.map(tag -> (T) ((Tag) tag).copy());
    }

    private static boolean isCleanSuccess(DataResult<?> result) {
        return result.isSuccess() && result.result().isPresent();
    }

    private static boolean sameResult(DataResult<?> cached, DataResult<?> fresh) {
        final Optional<?> cachedValue = cached.result();
        final Optional<?> freshValue = fresh.result();
        return fresh.isSuccess() && cachedValue.isPresent() && freshValue.isPresent()
                && Objects.equals(cachedValue.get(), freshValue.get());
    }

    private static void mismatch(Object storage) {
        if (!disabledForSession) {
            disabledForSession = true;
            ArcadiaTweaks.LOGGER.error(
                    "[refinedstorage] Storage save cache: the cached encoding of a {} differs from a fresh encoding."
                            + " The fresh data was written and the cache is off until the next restart."
                            + " Please report this with the Refined Storage version and its addons.",
                    storage.getClass().getSimpleName());
        }
    }

    private static void fail(RuntimeException e) {
        if (!disabledForSession) {
            disabledForSession = true;
            ArcadiaTweaks.LOGGER.error(
                    "[refinedstorage] Storage save cache failed; plain RS encoding is used until the next restart.", e);
        }
    }

    public static boolean isDisabledForSession() {
        return disabledForSession;
    }

    /** Turns the cache off for the session, with a reason in the log. Used by the runtime self-check. */
    public static void disableForSession(String reason) {
        if (!disabledForSession) {
            disabledForSession = true;
            ArcadiaTweaks.LOGGER.error("[refinedstorage] Storage save cache turned off: {}", reason);
        }
    }

    public static long hits() {
        return hits;
    }

    public static long misses() {
        return misses;
    }

    public static long verifications() {
        return verifications;
    }

    /** Disks given to the IO worker without another copy. */
    public static long sharedDisks() {
        return sharedDisks;
    }

    /** Test support: clears the session state and the counters. */
    public static void resetForTests() {
        disabledForSession = false;
        saving = false;
        sharing = false;
        shared.clear();
        sharedDisks = 0L;
        saveCount = 0L;
        verifyInterval = 0;
        nextVerifySlot = 0;
        hits = 0L;
        misses = 0L;
        verifications = 0L;
    }
}
