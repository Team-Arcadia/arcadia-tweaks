package com.teamarcadia.arcadiatweaks.neoforge.refinedstorage;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cache rules of S3 and S5 with a fake disk and a counting encoder (no running game, no RS).
 *
 * @author vyrriox
 */
final class ArcadiaStorageSaveCacheTest {

    private static final DynamicOps<JsonElement> OPS = JsonOps.INSTANCE;

    /** Fake disk: the version moves on every write, like PlatformStorageMixin. */
    private static final class FakeDisk implements ArcadiaVersionedStorage {
        long version;
        long encodedVersion = -1;
        Object encoding;
        String content = "a";
        boolean failCacheRead;
        final int verifySlot = ArcadiaStorageSaveCache.takeVerifySlot();

        void write(String newContent) {
            version++;
            content = newContent;
        }

        @Override
        public long arcadia$getContentVersion() {
            return version;
        }

        @Override
        public Object arcadia$getCachedEncoding(long contentVersion) {
            if (failCacheRead) {
                throw new IllegalStateException("broken");
            }
            return encodedVersion == contentVersion ? encoding : null;
        }

        @Override
        public void arcadia$setCachedEncoding(long contentVersion, Object encoding) {
            this.encodedVersion = contentVersion;
            this.encoding = encoding;
        }

        @Override
        public int arcadia$getVerifySlot() {
            return verifySlot;
        }
    }

    private static final class CountingEncoder implements Encoder<FakeDisk> {
        int calls;
        boolean fail;

        @Override
        public <T> DataResult<T> encode(FakeDisk input, DynamicOps<T> ops, T prefix) {
            calls++;
            if (fail) {
                return DataResult.error(() -> "cannot encode");
            }
            return DataResult.success(ops.createString(input.content));
        }
    }

    private CountingEncoder encoder;
    private FakeDisk disk;

    @BeforeEach
    void setUp() {
        ArcadiaStorageSaveCache.resetForTests();
        encoder = new CountingEncoder();
        disk = new FakeDisk();
    }

    @AfterEach
    void tearDown() {
        ArcadiaStorageSaveCache.resetForTests();
    }

    private DataResult<JsonElement> save(boolean enabled) {
        ArcadiaStorageSaveCache.onSaveStart(0);
        return ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), enabled, true);
    }

    @Test
    void unchangedDiskReusesTheCachedResult() {
        final DataResult<JsonElement> first = save(true);
        final DataResult<JsonElement> second = save(true);
        assertSame(first, second);
        assertEquals(1, encoder.calls);
        assertEquals(1, ArcadiaStorageSaveCache.hits());
    }

    @Test
    void writeInvalidatesTheCache() {
        save(true);
        disk.write("b");
        final DataResult<JsonElement> afterWrite = save(true);
        assertEquals(new JsonPrimitive("b"), afterWrite.getOrThrow());
        assertEquals(2, encoder.calls);
    }

    @Test
    void disabledOrUncacheableContextAlwaysEncodes() {
        save(false);
        save(false);
        assertEquals(2, encoder.calls);

        ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), true, false);
        ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), true, false);
        assertEquals(4, encoder.calls);
    }

    @Test
    void valuesWithoutVersionAreNeverCached() {
        final Encoder<String> plain = new Encoder<>() {
            int calls;

            @Override
            public <T> DataResult<T> encode(String input, DynamicOps<T> ops, T prefix) {
                calls++;
                return DataResult.success(ops.createInt(calls));
            }
        };
        final DataResult<JsonElement> a = ArcadiaStorageSaveCache.encode(plain, "addon storage", OPS, OPS.empty(), true, true);
        final DataResult<JsonElement> b = ArcadiaStorageSaveCache.encode(plain, "addon storage", OPS, OPS.empty(), true, true);
        assertNotSame(a, b);
    }

    @Test
    void errorsAreNotCached() {
        encoder.fail = true;
        assertTrue(save(true).isError());
        assertTrue(save(true).isError());
        assertEquals(2, encoder.calls);
        encoder.fail = false;
        assertTrue(save(true).isSuccess());
        assertEquals(3, encoder.calls);
    }

    @Test
    void verifySaveEncodesAgainAndKeepsTheCacheWhenEqual() {
        save(true);
        ArcadiaStorageSaveCache.onSaveStart(1);
        final DataResult<JsonElement> verified = ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), true, true);
        assertEquals(2, encoder.calls);
        assertEquals(new JsonPrimitive("a"), verified.getOrThrow());
        assertEquals(1, ArcadiaStorageSaveCache.verifications());
        assertFalse(ArcadiaStorageSaveCache.isDisabledForSession());
    }

    @Test
    void verifyMismatchWritesFreshDataAndTurnsTheCacheOff() {
        save(true);
        // Content changed behind the version tracking: the cache is now stale.
        disk.content = "changed without a version bump";
        assertEquals(new JsonPrimitive("a"), save(true).getOrThrow(), "stale hit before verification");

        ArcadiaStorageSaveCache.onSaveStart(1);
        final DataResult<JsonElement> verified = ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), true, true);
        assertEquals(new JsonPrimitive("changed without a version bump"), verified.getOrThrow());
        assertTrue(ArcadiaStorageSaveCache.isDisabledForSession());

        final int calls = encoder.calls;
        save(true);
        assertEquals(calls + 1, encoder.calls, "cache off: every save encodes");
    }

    @Test
    void exceptionInCacheCodeFallsBackToPlainEncoding() {
        disk.failCacheRead = true;
        final DataResult<JsonElement> result = save(true);
        assertEquals(new JsonPrimitive("a"), result.getOrThrow());
        assertTrue(ArcadiaStorageSaveCache.isDisabledForSession());
    }

    /** The encoder of a mod that puts its own live tag in the saved data, which NeoForge's copy is there for. */
    private static final class LiveTagEncoder implements Encoder<FakeDisk> {
        final CompoundTag live = new CompoundTag();

        @Override
        @SuppressWarnings("unchecked")
        public <T> DataResult<T> encode(FakeDisk input, DynamicOps<T> ops, T prefix) {
            return DataResult.success((T) live);
        }
    }

    /** One file save: what the IO worker is given, as {@code SavedData.save(File, Provider)} builds it. */
    private static CompoundTag fileSave(Encoder<FakeDisk> encoder, FakeDisk disk, int verifyInterval) {
        ArcadiaStorageSaveCache.onFileSaveStart(true);
        final CompoundTag root = new CompoundTag();
        root.put("data", directSave(encoder, disk, verifyInterval));
        ArcadiaStorageSaveCache.onFileSaveEnd();
        root.putInt("DataVersion", 3955);
        return ArcadiaStorageSaveCache.copyForWriter(root);
    }

    private static CompoundTag directSave(Encoder<FakeDisk> encoder, FakeDisk disk, int verifyInterval) {
        ArcadiaStorageSaveCache.onSaveStart(verifyInterval);
        final Tag encoded = ArcadiaStorageSaveCache.encode(encoder, disk, NbtOps.INSTANCE, NbtOps.INSTANCE.empty(), true, true).getOrThrow();
        final CompoundTag disks = new CompoundTag();
        disks.put("disk", encoded);
        return disks;
    }

    private static CompoundTag writtenDisk(CompoundTag root) {
        return root.getCompound("data").getCompound("disk");
    }

    @Test
    void aLiveTagChangedAfterTheSaveDoesNotReachTheWriter() {
        final LiveTagEncoder live = new LiveTagEncoder();
        live.live.putInt("count", 1);
        final CompoundTag pending = fileSave(live, disk, 0);
        live.live.putInt("count", 2);
        assertEquals(1, writtenDisk(pending).getInt("count"));
        assertEquals(3955, pending.getInt("DataVersion"));
    }

    @Test
    void anUnchangedDiskIsWrittenAgainWithoutACopy() {
        final LiveTagEncoder live = new LiveTagEncoder();
        final CompoundTag first = fileSave(live, disk, 0);
        assertSame(writtenDisk(first), writtenDisk(fileSave(live, disk, 0)));
        assertSame(writtenDisk(first), writtenDisk(fileSave(live, disk, 1)), "verified and equal");
        assertEquals(3, ArcadiaStorageSaveCache.sharedDisks());
        disk.write("b");
        assertNotSame(writtenDisk(first), writtenDisk(fileSave(live, disk, 0)));
    }

    @Test
    void aSaveAskedByAnotherModCannotReachTheTagBeingWritten() {
        final LiveTagEncoder live = new LiveTagEncoder();
        live.live.putInt("count", 1);
        final CompoundTag pending = fileSave(live, disk, 0);
        directSave(live, disk, 0).getCompound("disk").putInt("count", 9);
        assertEquals(1, writtenDisk(pending).getInt("count"));
        assertEquals(1, writtenDisk(fileSave(live, disk, 0)).getInt("count"));
    }

    @Test
    void aTagGivenToAnotherModIsNeverWritten() {
        final Encoder<FakeDisk> encoder = new Encoder<>() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> DataResult<T> encode(FakeDisk input, DynamicOps<T> ops, T prefix) {
                final CompoundTag tag = new CompoundTag();
                tag.putString("content", input.content);
                return DataResult.success((T) tag);
            }
        };
        directSave(encoder, disk, 0).getCompound("disk").putString("content", "changed by the other mod");
        assertEquals("a", writtenDisk(fileSave(encoder, disk, 0)).getString("content"));
        directSave(encoder, disk, 1).getCompound("disk").putString("content", "changed again");
        assertEquals("a", writtenDisk(fileSave(encoder, disk, 0)).getString("content"));
        assertFalse(ArcadiaStorageSaveCache.isDisabledForSession());
    }

    @Test
    void whatTheCacheDidNotMakeIsStillCopied() {
        final CompoundTag foreign = new CompoundTag();
        final CompoundTag root = new CompoundTag();
        final CompoundTag disks = new CompoundTag();
        disks.put("addon", foreign);
        root.put("data", disks);
        root.put("other", foreign);
        final CompoundTag copy = ArcadiaStorageSaveCache.copyForWriter(root);
        assertEquals(root, copy);
        assertNotSame(foreign, copy.getCompound("data").getCompound("addon"));
        assertNotSame(foreign, copy.getCompound("other"));
    }

    @Test
    void verifyIntervalCountsSaves() {
        save(true);
        for (int i = 1; i <= 6; i++) {
            ArcadiaStorageSaveCache.onSaveStart(3);
            ArcadiaStorageSaveCache.encode(encoder, disk, OPS, OPS.empty(), true, true);
        }
        // Saves 1..6 of this loop are global saves 2..7: saves 3 and 6 verify.
        assertEquals(2, ArcadiaStorageSaveCache.verifications());
        assertEquals(1 + 2, encoder.calls);
    }

    @Test
    void verificationIsSpreadAndReachesEveryDiskOnce() {
        final int interval = 20;
        final FakeDisk[] disks = new FakeDisk[200];
        Arrays.setAll(disks, i -> new FakeDisk());
        ArcadiaStorageSaveCache.onSaveStart(interval);
        for (FakeDisk each : disks) {
            ArcadiaStorageSaveCache.encode(encoder, each, OPS, OPS.empty(), true, true);
        }
        final int[] checked = new int[disks.length];
        for (int save = 0; save < interval; save++) {
            ArcadiaStorageSaveCache.onSaveStart(interval);
            final int before = encoder.calls;
            for (int i = 0; i < disks.length; i++) {
                final int calls = encoder.calls;
                ArcadiaStorageSaveCache.encode(encoder, disks[i], OPS, OPS.empty(), true, true);
                checked[i] += encoder.calls - calls;
            }
            assertEquals(disks.length / interval, encoder.calls - before, "no save pays for all the disks");
        }
        for (int count : checked) {
            assertEquals(1, count);
        }
    }
}
