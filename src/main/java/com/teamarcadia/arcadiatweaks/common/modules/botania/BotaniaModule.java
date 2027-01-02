package com.teamarcadia.arcadiatweaks.common.modules.botania;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPatchAudit;
import com.teamarcadia.arcadiatweaks.neoforge.botania.CurioItemKeys;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Botania Revived: work done again with the same result is skipped, in the mana spreaders, the search for a worn
 * tiara, the Corporea networks and the flowers that scan blocks.
 *
 * @author vyrriox
 */
public final class BotaniaModule implements ArcadiaModule {

    @Override
    public String id() {
        return "botania";
    }

    @Override
    public List<ModulePatch> patches() {
        return List.of(ModulePatch.BOTANIA, ModulePatch.BOTANIA_TIARA, ModulePatch.BOTANIA_CORPOREA, ModulePatch.BOTANIA_FLOWERS);
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasBotania() && ArcadiaConfig.MODULE_BOTANIA_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        check(ModulePatch.BOTANIA, BotaniaPatchAudit::burstSimulationApplied);
        check(ModulePatch.BOTANIA_TIARA, BotaniaPatchAudit::curioKeysApplied);
        check(ModulePatch.BOTANIA_CORPOREA, BotaniaPatchAudit::corporeaWalksApplied);
        check(ModulePatch.BOTANIA_FLOWERS, BotaniaPatchAudit::flowerScansApplied);
        ArcadiaTweaks.LOGGER.info("[botania] Active strategies: reuse_burst_simulation={}, reuse_curio_keys={}, skip_repeated_corporea_walks={}, "
                        + "skip_useless_flower_scans={}",
                BotaniaTweaks.reuseBurstSimulation(), BotaniaTweaks.reuseCurioKeys(), BotaniaTweaks.skipRepeatedCorporeaWalks(),
                BotaniaTweaks.skipUselessFlowerScans());
    }

    /** Reads the running class: another mod's Mixin can make ours miss its target. */
    private static void check(ModulePatch patch, BooleanSupplier applied) {
        if (patch.inPlace() && !applied.getAsBoolean()) {
            patch.unrecognized(List.of("its Mixins did not apply"));
        }
    }

    @Override
    public void onDataReloaded() {
        forgetCurioKeys();
    }

    @Override
    public void onServerStopped() {
        forgetCurioKeys();
        ArcadiaTweaks.LOGGER.info("[botania] {} burst simulations answered from the last one, {} worn item searches with a known key, "
                        + "{} Corporea walks skipped, {} shorter flower scans",
                BotaniaTweaks.simulationsReused, BotaniaTweaks.curioSearches, BotaniaTweaks.corporeaWalksSkipped, BotaniaTweaks.flowerScans);
    }

    /** {@link CurioItemKeys} needs Curios, which the other patches do without. */
    private static void forgetCurioKeys() {
        if (ModulePatch.BOTANIA_TIARA.inPlace()) {
            CurioItemKeys.clear();
        }
    }
}
