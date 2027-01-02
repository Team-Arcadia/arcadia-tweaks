package com.teamarcadia.arcadiatweaks.common.modules.botany;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;

import java.util.List;

public final class BotanyModule implements ArcadiaModule {

    @Override
    public String id() {
        return "botany";
    }

    @Override
    public List<ModulePatch> patches() {
        return List.of(ModulePatch.BOTANY);
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasBotany() && ArcadiaConfig.MODULE_BOTANY_ENABLED.get();
    }

    @Override
    public void onServerStarting() {
        ArcadiaTweaks.LOGGER.info(
                "[botany] Active strategies: S1={} S2={}(N={}) S3={} A1={} A2={}",
                ArcadiaConfig.BOTANY.s1MatchesCache.get(),
                ArcadiaConfig.BOTANY.s2TickCoalescing.get(),
                ArcadiaConfig.BOTANY.s2CoalesceN.get(),
                ArcadiaConfig.BOTANY.s3HopperBackoff.get(),
                ArcadiaConfig.BOTANY.a1RequiredGrowthTicksCache.get(),
                ArcadiaConfig.BOTANY.a2LightFlagDowngrade.get()
        );
    }
}
