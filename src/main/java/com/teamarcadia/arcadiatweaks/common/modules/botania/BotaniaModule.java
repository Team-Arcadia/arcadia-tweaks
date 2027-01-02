package com.teamarcadia.arcadiatweaks.common.modules.botania;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPatchAudit;

import java.util.List;

/**
 * Botania Revived: mana spreaders keep the answer of their last burst simulation while nothing it depends on
 * has changed.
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
        return List.of(ModulePatch.BOTANIA);
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasBotania() && ArcadiaConfig.MODULE_BOTANIA_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        if (ModulePatch.BOTANIA.inPlace() && !BotaniaPatchAudit.applied()) {
            ModulePatch.BOTANIA.unrecognized(List.of("its Mixins did not apply"));
        }
        ArcadiaTweaks.LOGGER.info("[botania] Active strategies: reuse_burst_simulation={}", BotaniaTweaks.reuseBurstSimulation());
    }

    @Override
    public void onServerStopped() {
        ArcadiaTweaks.LOGGER.info("[botania] {} burst simulations answered from the last one", BotaniaTweaks.simulationsReused);
    }
}
