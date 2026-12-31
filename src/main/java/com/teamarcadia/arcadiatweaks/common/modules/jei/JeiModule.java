package com.teamarcadia.arcadiatweaks.common.modules.jei;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaModule;
import com.teamarcadia.arcadiatweaks.common.module.ArcadiaPatchVariant;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * JEI module. Its patches only exist on a client.
 *
 * @author THEFricadelle
 */
public final class JeiModule implements ArcadiaModule {

    @Override
    public String id() {
        return "jei";
    }

    @Override
    public boolean enabledByConfig() {
        return ArcadiaPatchVariant.hasJei() && ArcadiaConfig.MODULE_JEI_ENABLED.get();
    }

    /** True when the module and the entry are on, and before the config is loaded. */
    public static boolean isOn(ModConfigSpec.BooleanValue entry) {
        try {
            return ArcadiaConfig.MODULE_JEI_ENABLED.get() && entry.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }
}
