package com.teamarcadia.arcadiatweaks.neoforge.mixin.jei;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.jei.JeiModule;
import com.teamarcadia.arcadiatweaks.neoforge.jei.ArcadiaJeiRelease;
import com.teamarcadia.arcadiatweaks.neoforge.jei.ArcadiaJeiStart;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.common.Internal;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Knows when JEI starts, for {@link ArcadiaJeiStart}, and frees what it held once it has stopped, for
 * {@link ArcadiaJeiRelease}.
 *
 * @author THEFricadelle
 */
@Mixin(targets = "mezz.jei.library.startup.JeiStarter", remap = false)
public abstract class JeiStarterMixin {

    @WrapMethod(method = "start")
    private void arcadia$markStart(Operation<Void> original) {
        ArcadiaJeiStart.begin();
        try {
            original.call();
        } finally {
            ArcadiaJeiStart.end();
        }
    }

    @WrapMethod(method = "stop")
    private void arcadia$releaseStoppedRuntime(Operation<Void> original) {
        final IJeiRuntime runtime = Internal.getOptionalJeiRuntime().orElse(null);
        original.call();
        if (runtime != null && JeiModule.isOn(ArcadiaConfig.JEI.releaseStoppedRuntime)) {
            ArcadiaJeiRelease.release(runtime);
        }
    }
}
