package com.teamarcadia.arcadiatweaks.common.modules.sparework;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinIndex;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkCounters;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPatchAudit;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Spare work module. The classes it starts are only shipped in jars that carry its Mixin config, which
 * {@link ArcadiaPatchVariant#hasSpareWork()} checks first.
 *
 * @author vyrriox
 */
public final class SpareWorkModule implements ArcadiaModule {

    @Override
    public String id() {
        return "sparework";
    }

    @Override
    public List<ModulePatch> patches() {
        return List.of(ModulePatch.FAST_SUITE, ModulePatch.PITY_LOOT, ModulePatch.STRUCTURES, ModulePatch.CRABBERS_DELIGHT,
                ModulePatch.IMMERSIVE_ENGINEERING, ModulePatch.FTB_QUESTS);
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasSpareWork() && ArcadiaConfig.MODULE_SPARE_WORK_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        check(ModulePatch.FAST_SUITE, SpareWorkPatchAudit::fastSuiteApplied);
        check(ModulePatch.PITY_LOOT, SpareWorkPatchAudit::simplySwordsApplied);
        check(ModulePatch.STRUCTURES, SpareWorkPatchAudit::structuresApplied);
        check(ModulePatch.CRABBERS_DELIGHT, SpareWorkPatchAudit::crabbersDelightApplied);
        check(ModulePatch.IMMERSIVE_ENGINEERING, () -> SpareWorkPatchAudit.veinSaveApplied() && SpareWorkPatchAudit.veinIndexApplied());
        check(ModulePatch.FTB_QUESTS, SpareWorkPatchAudit::ftbQuestsApplied);
        SpareWorkFlags.refresh();
    }

    /** Reads the running class: another mod's Mixin can make ours miss its target. */
    private static void check(ModulePatch patch, BooleanSupplier applied) {
        if (patch.inPlace() && !applied.getAsBoolean()) {
            patch.unrecognized(List.of("its Mixins did not apply"));
        }
    }

    @Override
    public void onServerStopped() {
        if (ModulePatch.FTB_QUESTS.inPlace()) {
            ArcadiaQuestProgressSave.finish();
            ArcadiaTweaks.LOGGER.info("[sparework] FTB Quests: {} progress files written in the background", SpareWorkCounters.questFilesQueued);
        }
        if (ModulePatch.IMMERSIVE_ENGINEERING.inPlace()) {
            ArcadiaVeinIndex.clear();
            ArcadiaTweaks.LOGGER.info("[sparework] Immersive Engineering: {} saves in the background, at most {} ms on the server thread; "
                            + "{} vein searches through the index",
                    SpareWorkCounters.veinSaves, SpareWorkCounters.veinSaveServerNanos / 1_000_000, SpareWorkCounters.veinSearchesIndexed);
        }
    }
}
