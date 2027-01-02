package com.teamarcadia.arcadiatweaks.common.modules.botania;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;

/**
 * Runtime switches of the Botania module. Holds no Botania type, so it is safe to load in every jar variant
 * and without Botania installed.
 *
 * @author vyrriox
 */
public final class BotaniaTweaks {

    /** Simulations answered from the last one. Read by the GameTests and by the log line of a stopping server. */
    public static long simulationsReused;

    private BotaniaTweaks() {}

    public static boolean reuseBurstSimulation() {
        return ModulePatch.BOTANIA.enabled() && ArcadiaConfig.BOTANIA.reuseBurstSimulation.get();
    }
}
