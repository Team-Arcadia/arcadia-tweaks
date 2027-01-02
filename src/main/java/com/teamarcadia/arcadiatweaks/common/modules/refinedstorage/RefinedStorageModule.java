package com.teamarcadia.arcadiatweaks.common.modules.refinedstorage;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.refinedstorage.ArcadiaRefinedStoragePatchAudit;
import com.teamarcadia.arcadiatweaks.neoforge.refinedstorage.ArcadiaStorageSaveCache;

import java.util.ArrayList;
import java.util.List;

public final class RefinedStorageModule implements ArcadiaModule {

    private record Strategy(String id, boolean enabled, boolean applied) {}

    @Override
    public String id() {
        return "refinedstorage";
    }

    @Override
    public List<ModulePatch> patches() {
        return List.of(ModulePatch.REFINED_STORAGE, ModulePatch.REFINED_STORAGE_SKIP_COPY);
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasRefinedStorage() && ArcadiaConfig.MODULE_REFINED_STORAGE_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        RefinedStorageRuntimeFlags.refresh();
        final RefinedStorageConfig config = ArcadiaConfig.REFINED_STORAGE;
        final List<Strategy> strategies = List.of(
                new Strategy("S1", config.activenessCheckCoalescing.get(), ArcadiaRefinedStoragePatchAudit.activenessCoalescingApplied()),
                new Strategy("S2", config.singleComponentLookup.get(), ArcadiaRefinedStoragePatchAudit.componentLookupApplied()),
                new Strategy("S3", config.storageSaveCache.get(), ArcadiaRefinedStoragePatchAudit.storageSaveCacheApplied()),
                new Strategy("S4", config.quietHotDebugLogs.get(), ArcadiaRefinedStoragePatchAudit.quietDebugLogsApplied()),
                new Strategy("S5", config.storageSaveSkipCopy.get(), ArcadiaRefinedStoragePatchAudit.saveSkipCopyApplied()),
                new Strategy("A1", config.autocraftingLiveView.get(), ArcadiaRefinedStoragePatchAudit.liveViewApplied()),
                new Strategy("B1", config.importerIdleBackoff.get(), ArcadiaRefinedStoragePatchAudit.importerBackoffApplied()),
                new Strategy("B2", config.exporterIdleBackoff.get(), ArcadiaRefinedStoragePatchAudit.exporterBackoffApplied()),
                new Strategy("B3", config.autocraftingSinkBackoff.get(), ArcadiaRefinedStoragePatchAudit.sinkBackoffApplied())
        );
        final StringBuilder enabled = new StringBuilder();
        final StringBuilder applied = new StringBuilder();
        final List<String> missing = new ArrayList<>();
        for (Strategy strategy : strategies) {
            enabled.append(' ').append(strategy.id()).append('=').append(strategy.enabled());
            applied.append(' ').append(strategy.id()).append('=').append(strategy.applied());
            if (!strategy.applied()) {
                missing.add(strategy.id());
            }
        }
        ArcadiaTweaks.LOGGER.info(
                "[refinedstorage] Strategies enabled in the config:{} (S1 every {} ticks, S3 checks one disk in {} per save, idle max {} ticks); patches applied:{}",
                enabled, config.activenessCheckInterval.get(), config.storageSaveCacheVerifyInterval.get(),
                config.idleBackoffMaxTicks.get(), applied);
        // S5 is a patch of its own: without it the disks are only copied at each save, as NeoForge does.
        if (missing.remove("S5")) {
            ModulePatch.REFINED_STORAGE_SKIP_COPY.unrecognized(List.of("S5"));
        }
        if (!missing.isEmpty()) {
            ModulePatch.REFINED_STORAGE.unrecognized(missing);
        }
    }

    @Override
    public void onServerStopped() {
        if (ArcadiaStorageSaveCache.hits() + ArcadiaStorageSaveCache.misses() == 0) {
            return;
        }
        ArcadiaTweaks.LOGGER.info(
                "[refinedstorage] S3 disk save cache this session: {} disks reused, {} encoded, {} checked against a fresh encoding, {} written without another copy, {}.",
                ArcadiaStorageSaveCache.hits(), ArcadiaStorageSaveCache.misses(), ArcadiaStorageSaveCache.verifications(),
                ArcadiaStorageSaveCache.sharedDisks(),
                ArcadiaStorageSaveCache.isDisabledForSession() ? "TURNED OFF by an error above" : "no difference found");
    }
}
