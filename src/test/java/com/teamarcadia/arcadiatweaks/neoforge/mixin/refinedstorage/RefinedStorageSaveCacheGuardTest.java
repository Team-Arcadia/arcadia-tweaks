package com.teamarcadia.arcadiatweaks.neoforge.mixin.refinedstorage;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S3 accepts two known shapes of PlatformStorage and nothing else: an unknown method could change a disk
 * without moving its content version, and a stale disk would be saved.
 *
 * @author vyrriox
 */
final class RefinedStorageSaveCacheGuardTest {

    private static final List<String> DELEGATION = List.of(
            "com/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository."
                    + RefinedStorageMixinPlugin.COLLECT_TRACKED_METHOD);

    private static Set<String> with(String... added) {
        final Set<String> methods = new HashSet<>(RefinedStorageMixinPlugin.PLATFORM_STORAGE_METHODS);
        methods.addAll(List.of(added));
        return methods;
    }

    @Test
    void acceptsTheShapeOf209() {
        assertTrue(RefinedStorageMixinPlugin.platformStorageMethodsKnown(with(), null));
    }

    @Test
    void acceptsTheReadOnlyMethodOf2010To2015() {
        assertTrue(RefinedStorageMixinPlugin.platformStorageMethodsKnown(
                with(RefinedStorageMixinPlugin.COLLECT_TRACKED_METHOD), DELEGATION));
    }

    @Test
    void refusesThatMethodWhenItDoesMoreThanDelegate() {
        assertFalse(RefinedStorageMixinPlugin.platformStorageMethodsKnown(
                with(RefinedStorageMixinPlugin.COLLECT_TRACKED_METHOD),
                List.of(DELEGATION.getFirst(), "java/util/Map.clear ()V")));
    }

    @Test
    void s5KnowsHowThisNeoForgeAndRefinedStorageWriteTheFile() {
        assertTrue(RefinedStorageMixinPlugin.fileSaveKnown(RefinedStorageMixinPlugin.FILE_SAVE));
    }

    @Test
    void s5IsRefusedWhenAnyOfItsMethodsChanged() {
        for (String method : RefinedStorageMixinPlugin.FILE_SAVE.keySet()) {
            final Map<String, String> changed = new HashMap<>(RefinedStorageMixinPlugin.FILE_SAVE);
            changed.put(method, "another body");
            assertFalse(RefinedStorageMixinPlugin.fileSaveKnown(changed), method);
        }
        assertFalse(RefinedStorageMixinPlugin.fileSaveKnown(Map.of("not.installed.Target save ()V", "")));
    }

    @Test
    void refusesAnyOtherShape() {
        assertFalse(RefinedStorageMixinPlugin.platformStorageMethodsKnown(with("clear ()V"), null));
        assertFalse(RefinedStorageMixinPlugin.platformStorageMethodsKnown(
                with(RefinedStorageMixinPlugin.COLLECT_TRACKED_METHOD, "clear ()V"), DELEGATION));
        final Set<String> withoutLoad = with();
        withoutLoad.removeIf(method -> method.startsWith("load "));
        assertFalse(RefinedStorageMixinPlugin.platformStorageMethodsKnown(withoutLoad, null));
        assertFalse(RefinedStorageMixinPlugin.platformStorageMethodsKnown(null, null));
    }
}
