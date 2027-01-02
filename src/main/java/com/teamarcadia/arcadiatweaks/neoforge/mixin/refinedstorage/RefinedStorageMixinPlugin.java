package com.teamarcadia.arcadiatweaks.neoforge.mixin.refinedstorage;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.objectweb.asm.Opcodes;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RefinedStorageMixinPlugin extends ArcadiaMixinPlugin {

    private static final Map<String, String> TARGETS = Map.ofEntries(
            Map.entry("AbstractBaseNetworkNodeContainerBlockEntityMixin", "com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity"),
            Map.entry("NetworkNodeBlockEntityTickerMixin", "com.refinedmods.refinedstorage.common.support.network.NetworkNodeBlockEntityTicker"),
            Map.entry("NetworkTransmitterBlockEntityTickerMixin", "com.refinedmods.refinedstorage.common.networking.NetworkTransmitterBlockEntityTicker"),
            Map.entry("ComponentMapMixin", "com.refinedmods.refinedstorage.api.core.component.ComponentMap"),
            Map.entry("PlatformStorageMixin", "com.refinedmods.refinedstorage.common.storage.PlatformStorage"),
            Map.entry("StorageRepositoryImplMixin", "com.refinedmods.refinedstorage.common.storage.StorageRepositoryImpl"),
            Map.entry("ExternalStorageDebugLogMixin", "com.refinedmods.refinedstorage.common.storage.externalstorage.AbstractExternalStorageBlockEntity"),
            Map.entry("NetworkTransmitterDebugLogMixin", "com.refinedmods.refinedstorage.common.networking.NetworkTransmitterBlockEntity"),
            Map.entry("CraftingStateLiveViewMixin", "com.refinedmods.refinedstorage.api.autocrafting.calculation.CraftingState"),
            Map.entry("ImporterIdleBackoffMixin", "com.refinedmods.refinedstorage.api.network.impl.node.importer.ImporterNetworkNode"),
            Map.entry("ExporterIdleBackoffMixin", "com.refinedmods.refinedstorage.api.network.impl.node.exporter.ExporterNetworkNode"),
            Map.entry("ExporterTaskActivityMixin", "com.refinedmods.refinedstorage.api.network.impl.node.exporter.ExporterNetworkNode$ExporterTask"),
            Map.entry("ExternalTaskPatternSinkBackoffMixin", "com.refinedmods.refinedstorage.api.autocrafting.task.ExternalTaskPattern")
    );

    /** On a class of the game: kept out of {@link #TARGETS} so that a NeoForge change there only turns S5 off. */
    private static final String SKIP_COPY_MIXIN = "SavedDataSkipCopyMixin";

    private static final String BASE_NODE = "com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity";
    private static final String TRANSMITTER = "com.refinedmods.refinedstorage.common.networking.NetworkTransmitterBlockEntity";
    private static final String EXTERNAL_STORAGE = "com.refinedmods.refinedstorage.common.storage.externalstorage.AbstractExternalStorageBlockEntity";
    private static final String COMPONENT_MAP = "com.refinedmods.refinedstorage.api.core.component.ComponentMap";
    private static final String PLATFORM_STORAGE = "com.refinedmods.refinedstorage.common.storage.PlatformStorage";
    private static final String LIMITED_PLATFORM_STORAGE = "com.refinedmods.refinedstorage.common.storage.LimitedPlatformStorage";
    private static final String PROXY_STORAGE = "com.refinedmods.refinedstorage.api.storage.AbstractProxyStorage";
    private static final String STORAGE_REPOSITORY = "com.refinedmods.refinedstorage.common.storage.StorageRepositoryImpl";
    private static final String SAME_TYPE_STORAGE_TYPE = "com.refinedmods.refinedstorage.common.storage.SameTypeStorageType";
    private static final String CRAFTING_STATE = "com.refinedmods.refinedstorage.api.autocrafting.calculation.CraftingState";
    private static final String CRAFTING_STATE_OF_DESC =
            "(Lcom/refinedmods/refinedstorage/api/storage/root/RootStorage;)Lcom/refinedmods/refinedstorage/api/autocrafting/calculation/CraftingState;";
    private static final String EXPORTER_NODE = "com.refinedmods.refinedstorage.api.network.impl.node.exporter.ExporterNetworkNode";
    private static final String EXPORTER_TASK = EXPORTER_NODE + "$ExporterTask";
    private static final String EXTERNAL_TASK_PATTERN = "com.refinedmods.refinedstorage.api.autocrafting.task.ExternalTaskPattern";
    private static final String EXTERNAL_TASK_PATTERN_STEP_DESC =
            "(Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceList;Lcom/refinedmods/refinedstorage/api/storage/root/RootStorage;Lcom/refinedmods/refinedstorage/api/autocrafting/task/ExternalPatternSinkProvider;Lcom/refinedmods/refinedstorage/api/autocrafting/task/TaskListener;)Lcom/refinedmods/refinedstorage/api/autocrafting/task/PatternStepResult;";
    private static final String ACCEPTS_ITERATION_INPUTS_DESC =
            "(Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceList;Lcom/refinedmods/refinedstorage/api/autocrafting/task/ExternalPatternSinkProvider;)Z";
    /** A1 relies on {@code CraftingState.of} being exactly: new list, copy of the network into it, lazy copy-on-write wrapper. */
    static final List<String> CRAFTING_STATE_OF_CALLS = List.of(
            "com/refinedmods/refinedstorage/api/resource/list/MutableResourceListImpl.create ()Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceListImpl;",
            "com/refinedmods/refinedstorage/api/storage/root/RootStorage.getAll ()Ljava/util/Collection;",
            "java/util/Objects.requireNonNull (Ljava/lang/Object;)Ljava/lang/Object;",
            "java/util/Collection.forEach (Ljava/util/function/Consumer;)V",
            "com/refinedmods/refinedstorage/api/resource/list/LazyCopyMutableResourceList.create (Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceList;)Lcom/refinedmods/refinedstorage/api/resource/list/LazyCopyMutableResourceList;",
            "com/refinedmods/refinedstorage/api/resource/list/MutableResourceListImpl.create ()Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceListImpl;",
            "com/refinedmods/refinedstorage/api/autocrafting/calculation/CraftingState.<init> (Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceList;Lcom/refinedmods/refinedstorage/api/resource/list/MutableResourceList;)V"
    );

    private static final String UPDATE_ACTIVENESS_DESC =
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/properties/BooleanProperty;)V";
    private static final String STORAGE_OP_DESC =
            "(Lcom/refinedmods/refinedstorage/api/resource/ResourceKey;JLcom/refinedmods/refinedstorage/api/core/Action;Lcom/refinedmods/refinedstorage/api/storage/Actor;)J";
    private static final String LOAD_DESC = "(Lcom/refinedmods/refinedstorage/common/storage/StorageCodecs$StorageResource;)V";
    private static final String DEBUG_ONE_ARG = "(Ljava/lang/String;Ljava/lang/Object;)V";
    private static final String DEBUG_TWO_ARGS = "(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V";

    /**
     * Methods of the disk classes up to RS 2.0.9. A disk's saved content must only change through
     * insert, extract and load; any method added or removed by a future RS version turns S3 off.
     */
    static final Set<String> PLATFORM_STORAGE_METHODS = Set.of(
            "<init> (Lcom/refinedmods/refinedstorage/api/storage/Storage;Lcom/refinedmods/refinedstorage/common/api/storage/StorageType;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;)V",
            "load " + LOAD_DESC,
            "extract " + STORAGE_OP_DESC,
            "insert " + STORAGE_OP_DESC,
            "getType ()Lcom/refinedmods/refinedstorage/common/api/storage/StorageType;",
            "findTrackedResourceByActorType (Lcom/refinedmods/refinedstorage/api/resource/ResourceKey;Ljava/lang/Class;)Ljava/util/Optional;",
            "lambda$load$0 (Lcom/refinedmods/refinedstorage/api/resource/ResourceKey;Lcom/refinedmods/refinedstorage/common/storage/StorageCodecs$StorageChangedByAt;)V"
    );
    private static final String COLLECT_TRACKED_DESC = "(Ljava/lang/Class;Ljava/util/Set;Ljava/util/function/BiConsumer;)V";
    /** Added to PlatformStorage by RS 2.0.10. Reads the "changed by" records, so S3 only accepts it as a plain delegation. */
    static final String COLLECT_TRACKED_METHOD = "collectTrackedResourcesByActorType " + COLLECT_TRACKED_DESC;
    private static final List<String> COLLECT_TRACKED_CALLS = List.of(
            "com/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository." + COLLECT_TRACKED_METHOD);
    static final Set<String> LIMITED_PLATFORM_STORAGE_METHODS = Set.of(
            "<init> (Lcom/refinedmods/refinedstorage/api/storage/limited/LimitedStorageImpl;Lcom/refinedmods/refinedstorage/common/api/storage/StorageType;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;)V",
            "getCapacity ()J"
    );
    static final Set<String> PROXY_STORAGE_METHODS = Set.of(
            "<init> (Lcom/refinedmods/refinedstorage/api/storage/Storage;)V",
            "extract " + STORAGE_OP_DESC,
            "insert " + STORAGE_OP_DESC,
            "getAll ()Ljava/util/Collection;",
            "getStored ()J"
    );
    static final List<String> COMPONENT_LOOKUP_CALLS = List.of(
            "java/util/Map.containsKey (Ljava/lang/Object;)Z",
            "java/lang/String.valueOf (Ljava/lang/Object;)Ljava/lang/String;",
            "java/lang/IllegalArgumentException.<init> (Ljava/lang/String;)V",
            "java/util/Map.get (Ljava/lang/Object;)Ljava/lang/Object;"
    );

    /**
     * How the disks reach their file, as {@code class method descriptor} to fingerprint. Same bytecode in NeoForge 21.1.221 and
     * 21.1.268, and in Refined Storage 2.0.9 and 2.0.15.
     */
    static final Map<String, String> FILE_SAVE = Map.of(
            "net.minecraft.world.level.saveddata.SavedData save (Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            "a5b8e13c1d2ee71cf930e6b6c16b504f9362a2f2aa99fd6222026ca864a5d9fd",
            "net.minecraft.world.level.saveddata.SavedData lambda$save$0 (Lnet/minecraft/nbt/CompoundTag;Ljava/io/File;)V",
            "dae562728258fc1ca2574350b92b48e04a306326652e3aa5c9c19b32342e349b",
            "com.refinedmods.refinedstorage.common.support.AbstractPlatformSavedData save (Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            "10fb29337ae29d2f072d6e290c9fcb6392bbe8259b7dfe38f760e6ed245b8634",
            "com.refinedmods.refinedstorage.common.support.AbstractPlatformSavedData lambda$save$0 (Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            "161014217599253ee8e329bbf05240bdd3735601e87d58fd914dc7cf0cf23622",
            "com.refinedmods.refinedstorage.neoforge.PlatformImpl saveSavedData (Lnet/minecraft/world/level/saveddata/SavedData;Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;Ljava/util/function/BiConsumer;)V",
            "28bf977faef6af5906a343af54059b9b5d17e4aeafe4a8234cbd4b88c4e5fa64"
    );

    private static Boolean storageSaveCacheCompatible;

    @Override
    protected ModulePatch patchOf(String mixin) {
        if (mixin.equals(SKIP_COPY_MIXIN)) {
            return ModulePatch.REFINED_STORAGE_SKIP_COPY;
        }
        return TARGETS.containsKey(mixin) ? ModulePatch.REFINED_STORAGE : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        if (patch == ModulePatch.REFINED_STORAGE_SKIP_COPY) {
            return storageSaveCacheCompatible() && fileSaveKnown(FILE_SAVE) ? List.of() : List.of(SKIP_COPY_MIXIN);
        }
        return incompatible(TARGETS, RefinedStorageMixinPlugin::compatible);
    }

    private static boolean compatible(String mixin, String target) {
        return switch (mixin) {
            case "AbstractBaseNetworkNodeContainerBlockEntityMixin" -> baseNodeCompatible();
            case "NetworkNodeBlockEntityTickerMixin" -> baseNodeCompatible()
                    && ArcadiaMixinTargetInspector.hasMethod(target, "tick",
                    "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/refinedmods/refinedstorage/common/support/network/AbstractBaseNetworkNodeContainerBlockEntity;)V");
            case "NetworkTransmitterBlockEntityTickerMixin" -> baseNodeCompatible()
                    && ArcadiaMixinTargetInspector.hasMethod(TRANSMITTER, "updateStateInLevel",
                    "(Lnet/minecraft/world/level/block/state/BlockState;)V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "tick",
                    "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/refinedmods/refinedstorage/common/networking/NetworkTransmitterBlockEntity;)V");
            case "ComponentMapMixin" -> componentMapCompatible(target);
            case "PlatformStorageMixin", "StorageRepositoryImplMixin" -> storageSaveCacheCompatible();
            case "ExternalStorageDebugLogMixin" -> ArcadiaMixinTargetInspector.hasMethodCall(
                    target, "doWork", "()V", "org.slf4j.Logger", "debug", DEBUG_ONE_ARG);
            case "CraftingStateLiveViewMixin" -> CRAFTING_STATE.equals(target)
                    && CRAFTING_STATE_OF_CALLS.equals(ArcadiaMixinTargetInspector.methodCallsInMethod(
                            CRAFTING_STATE, "of", CRAFTING_STATE_OF_DESC));
            case "ImporterIdleBackoffMixin" -> ArcadiaMixinTargetInspector.hasMethodCall(target, "doWork", "()V",
                    "com.refinedmods.refinedstorage.api.network.node.importer.ImporterTransferStrategy", "transfer",
                    "(Lcom/refinedmods/refinedstorage/api/resource/filter/Filter;Lcom/refinedmods/refinedstorage/api/storage/Actor;Lcom/refinedmods/refinedstorage/api/network/Network;)Z")
                    && ArcadiaMixinTargetInspector.hasMethodCall(target, "doWork", "()V",
                    "com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode", "doWork", "()V");
            case "ExporterIdleBackoffMixin", "ExporterTaskActivityMixin" -> exporterBackoffCompatible();
            case "ExternalTaskPatternSinkBackoffMixin" -> ArcadiaMixinTargetInspector.hasMethodCall(EXTERNAL_TASK_PATTERN, "step",
                    EXTERNAL_TASK_PATTERN_STEP_DESC, EXTERNAL_TASK_PATTERN, "acceptsIterationInputs", ACCEPTS_ITERATION_INPUTS_DESC);
            case "NetworkTransmitterDebugLogMixin" -> ArcadiaMixinTargetInspector.hasMethodCall(
                    target, "tryReconnectingWithReceiver", "()V", "org.slf4j.Logger", "debug", DEBUG_TWO_ARGS);
            default -> false;
        };
    }

    /**
     * B2 needs both halves: the exporter cycle calls its scheduling mode, and a filter keeps its result
     * in {@code lastResult} when it runs. Without the second, every cycle would look idle.
     */
    static boolean exporterBackoffCompatible() {
        return ArcadiaMixinTargetInspector.hasMethodCall(EXPORTER_NODE, "doWork", "()V",
                "com.refinedmods.refinedstorage.api.network.node.SchedulingMode", "execute", "(Ljava/util/List;)V")
                && ArcadiaMixinTargetInspector.hasField(EXPORTER_TASK, "lastResult",
                "Lcom/refinedmods/refinedstorage/api/network/node/exporter/ExporterTransferStrategy$Result;")
                && ArcadiaMixinTargetInspector.hasMethod(EXPORTER_TASK, "run", "()Z");
    }

    /**
     * S1 needs updateActiveness, its debounce counter field and the 20-tick debounce itself
     * ({@code bipush 20}, {@code irem}). S1 without a known debounce is not safe, so all three
     * S1 Mixins are skipped together when any of it changed.
     */
    static boolean baseNodeCompatible() {
        return ArcadiaMixinTargetInspector.hasMethod(BASE_NODE, "updateActiveness", UPDATE_ACTIVENESS_DESC)
                && ArcadiaMixinTargetInspector.hasField(BASE_NODE, "activenessChangeTicks", "I")
                && ArcadiaMixinTargetInspector.hasIntConstantInMethod(BASE_NODE, "updateActiveness", UPDATE_ACTIVENESS_DESC, 20)
                && ArcadiaMixinTargetInspector.hasOpcodeInMethod(BASE_NODE, "updateActiveness", UPDATE_ACTIVENESS_DESC, Opcodes.IREM);
    }

    /** S5 stands in for one call of a method it does not own: any change in it, or in how RS calls it, turns S5 off. */
    static boolean fileSaveKnown(Map<String, String> pins) {
        return pins.entrySet().stream().allMatch(pin -> {
            final String[] target = pin.getKey().split(" ");
            return pin.getValue().equals(ArcadiaMixinTargetInspector.methodFingerprint(target[0], target[1], target[2]));
        });
    }

    /** S2 replaces the body, so it must still be exactly containsKey, the exception path, then get. */
    static boolean componentMapCompatible(String targetClassName) {
        return COMPONENT_MAP.equals(targetClassName)
                && ArcadiaMixinTargetInspector.hasField(COMPONENT_MAP, "map", "Ljava/util/Map;")
                && COMPONENT_LOOKUP_CALLS.equals(ArcadiaMixinTargetInspector.methodCallsInMethod(
                        COMPONENT_MAP, "getComponent", "(Ljava/lang/Class;)Ljava/lang/Object;"));
    }

    /**
     * S3 is all or nothing: both Mixins are gated on this one result, computed once. A cache
     * without version tracking would save stale disks.
     */
    static synchronized boolean storageSaveCacheCompatible() {
        if (storageSaveCacheCompatible == null) {
            storageSaveCacheCompatible = computeStorageSaveCacheCompatible();
        }
        return storageSaveCacheCompatible;
    }

    /**
     * True for the exact methods of RS 2.0.9, or those plus the read-only method of RS 2.0.10 to 2.0.15.
     *
     * @param declared            methods of PlatformStorage, null when the class is absent
     * @param collectTrackedCalls calls made by the added method, null when it is absent
     */
    static boolean platformStorageMethodsKnown(Set<String> declared, List<String> collectTrackedCalls) {
        if (PLATFORM_STORAGE_METHODS.equals(declared)) {
            return true;
        }
        final Set<String> withCollectTracked = new HashSet<>(PLATFORM_STORAGE_METHODS);
        withCollectTracked.add(COLLECT_TRACKED_METHOD);
        return withCollectTracked.equals(declared) && COLLECT_TRACKED_CALLS.equals(collectTrackedCalls);
    }

    private static boolean computeStorageSaveCacheCompatible() {
        return platformStorageMethodsKnown(ArcadiaMixinTargetInspector.declaredMethods(PLATFORM_STORAGE),
                        ArcadiaMixinTargetInspector.methodCallsInMethod(
                                PLATFORM_STORAGE, "collectTrackedResourcesByActorType", COLLECT_TRACKED_DESC))
                && LIMITED_PLATFORM_STORAGE_METHODS.equals(ArcadiaMixinTargetInspector.declaredMethods(LIMITED_PLATFORM_STORAGE))
                && PROXY_STORAGE_METHODS.equals(ArcadiaMixinTargetInspector.declaredMethods(PROXY_STORAGE))
                && ArcadiaMixinTargetInspector.hasField(PROXY_STORAGE, "delegate", "Lcom/refinedmods/refinedstorage/api/storage/Storage;")
                && ArcadiaMixinTargetInspector.hasMethodCall(STORAGE_REPOSITORY, "createCodec",
                        "(Ljava/lang/Runnable;)Lcom/mojang/serialization/Codec;",
                        "com.refinedmods.refinedstorage.common.storage.ErrorHandlingMapCodec", "<init>",
                        "(Lcom/mojang/serialization/Codec;Lcom/mojang/serialization/Codec;)V")
                && ArcadiaMixinTargetInspector.hasMethod(STORAGE_REPOSITORY, "save",
                        "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;")
                && ArcadiaMixinTargetInspector.hasMethodCall(SAME_TYPE_STORAGE_TYPE, "lambda$createStorage$3",
                        "(Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageImpl;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;)Lcom/refinedmods/refinedstorage/common/storage/PlatformStorage;",
                        PLATFORM_STORAGE, "<init>",
                        "(Lcom/refinedmods/refinedstorage/api/storage/Storage;Lcom/refinedmods/refinedstorage/common/api/storage/StorageType;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;)V")
                && ArcadiaMixinTargetInspector.hasMethodCall(SAME_TYPE_STORAGE_TYPE, "lambda$createStorage$2",
                        "(Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageImpl;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;Ljava/lang/Long;)Lcom/refinedmods/refinedstorage/common/storage/PlatformStorage;",
                        LIMITED_PLATFORM_STORAGE, "<init>",
                        "(Lcom/refinedmods/refinedstorage/api/storage/limited/LimitedStorageImpl;Lcom/refinedmods/refinedstorage/common/api/storage/StorageType;Lcom/refinedmods/refinedstorage/api/storage/tracked/TrackedStorageRepository;Ljava/lang/Runnable;)V");
    }
}
