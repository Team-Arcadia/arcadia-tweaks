package com.teamarcadia.arcadiatweaks.common.modules.sparework;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinIndex;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinSave;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkCounters;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPatchAudit;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Spare work module. The classes it starts are only shipped in jars that carry its Mixin config, which
 * {@link ArcadiaPatchVariant#hasSpareWork()} checks first.
 *
 * @author vyrriox
 */
public final class SpareWorkModule implements ArcadiaModule {

    private record Strategy(String id, String modId, boolean enabled, boolean applied) {

        boolean missing() {
            return enabled && !applied && ModList.get().isLoaded(modId);
        }
    }

    @Override
    public String id() {
        return "sparework";
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasSpareWork() && ArcadiaConfig.MODULE_SPARE_WORK_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        SpareWorkFlags.refresh();
        final SpareWorkConfig config = ArcadiaConfig.SPARE_WORK;
        final List<Strategy> strategies = List.of(
                new Strategy("fastsuite", "fastsuite", config.fastSuiteSkipEmptyParallelLookup.get(), SpareWorkPatchAudit.fastSuiteApplied()),
                new Strategy("simplyswords", "simplyswords", config.simplySwordsReusePityStack.get(), SpareWorkPatchAudit.simplySwordsApplied()),
                new Strategy("structures", "minecraft", config.structureLookupUsesLoadedChunk.get(), SpareWorkPatchAudit.structuresApplied()),
                new Strategy("crabbersdelight", "crabbersdelight", config.crabbersDelightSkipEmptyTackleBoxSearch.get(), SpareWorkPatchAudit.crabbersDelightApplied()),
                new Strategy("ie_vein_save", "immersiveengineering", config.immersiveEngineeringBackgroundVeinSave.get(), SpareWorkPatchAudit.veinSaveApplied()),
                new Strategy("ie_vein_index", "immersiveengineering", config.immersiveEngineeringVeinIndex.get(), SpareWorkPatchAudit.veinIndexApplied()),
                new Strategy("ftbquests_save", "ftbquests", config.ftbQuestsBackgroundProgressSave.get(), SpareWorkPatchAudit.ftbQuestsApplied())
        );
        ArcadiaTweaks.LOGGER.info("[sparework] Strategies enabled in the config: {}; patches applied: {}",
                strategies.stream().map(s -> s.id() + "=" + s.enabled()).collect(Collectors.joining(" ")),
                strategies.stream().map(s -> s.id() + "=" + s.applied()).collect(Collectors.joining(" ")));
        final String missing = strategies.stream().filter(Strategy::missing).map(Strategy::id).collect(Collectors.joining(", "));
        // These patches only exist on a dedicated server.
        if (!missing.isEmpty() && FMLEnvironment.dist.isDedicatedServer()) {
            ArcadiaTweaks.LOGGER.warn("[sparework] ENABLED BUT NOT APPLIED: {}. The installed version of the mod is not one these "
                    + "patches know, so its original code runs. Look for \"Skipping\" above for the reason", missing);
        }
    }

    @Override
    public void onServerStopped() {
        if (SpareWorkPatchAudit.ftbQuestsApplied()) {
            ArcadiaQuestProgressSave.finish();
        }
        if (SpareWorkPatchAudit.veinIndexApplied()) {
            ArcadiaVeinIndex.clear();
        }
        ArcadiaTweaks.LOGGER.info("[sparework] Immersive Engineering: {} saves in the background, at most {} ms on the server thread (failed: {}); "
                        + "{} vein searches through the index (failed: {}). FTB Quests: {} progress files in the background (failed: {})",
                SpareWorkCounters.veinSaves, SpareWorkCounters.veinSaveServerNanos / 1_000_000,
                SpareWorkPatchAudit.veinSaveApplied() && ArcadiaVeinSave.hasFailed(), SpareWorkCounters.veinSearchesIndexed,
                SpareWorkPatchAudit.veinIndexApplied() && ArcadiaVeinIndex.hasFailed(), SpareWorkCounters.questFilesQueued,
                SpareWorkPatchAudit.ftbQuestsApplied() && ArcadiaQuestProgressSave.hasFailed());
    }
}
