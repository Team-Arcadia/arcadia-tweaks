package com.teamarcadia.arcadiatweaks.neoforge.refinedstorage;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;

import java.util.Objects;
import java.util.Optional;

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
 * @author vyrriox
 */
public final class ArcadiaStorageSaveCache {

    private static boolean saving;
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
        if (!enabled || isDisabledForSession() || !cacheableContext || !(input instanceof ArcadiaVersionedStorage storage)) {
            return delegate.encode(input, ops, prefix);
        }

        long version = 0L;
        DataResult<T> cached = null;
        boolean usable;
        boolean verify = false;
        try {
            version = storage.arcadia$getContentVersion();
            cached = (DataResult<T>) storage.arcadia$getCachedEncoding(version);
            verify = verifyInThisSave(storage);
            usable = true;
        } catch (RuntimeException e) {
            fail(e);
            usable = false;
        }

        if (usable && cached != null && !verify) {
            hits++;
            return cached;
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
                storage.arcadia$setCachedEncoding(version, fresh);
            }
        } catch (RuntimeException e) {
            fail(e);
        }
        return fresh;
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
        disableForSession("the cached encoding of a " + storage.getClass().getSimpleName()
                + " differs from a fresh one (the fresh data was written)");
    }

    private static void fail(RuntimeException e) {
        ModulePatch.REFINED_STORAGE.fail("the disk save cache", e);
    }

    public static boolean isDisabledForSession() {
        return ModulePatch.REFINED_STORAGE.failed();
    }

    /** Turns the module off for the session, with a reason in the log. Used by the runtime self-check. */
    public static void disableForSession(String reason) {
        fail(new IllegalStateException(reason));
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

    /** Test support: clears the session state and the counters. */
    public static void resetForTests() {
        ModulePatch.REFINED_STORAGE.resetFailure();
        saving = false;
        saveCount = 0L;
        verifyInterval = 0;
        nextVerifySlot = 0;
        hits = 0L;
        misses = 0L;
        verifications = 0L;
    }
}
