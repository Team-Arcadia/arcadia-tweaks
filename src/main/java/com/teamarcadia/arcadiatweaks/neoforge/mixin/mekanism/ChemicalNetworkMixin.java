package com.teamarcadia.arcadiatweaks.neoforge.mixin.mekanism;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mekanism.ArcadiaMekanismBackoff;
import com.teamarcadia.arcadiatweaks.neoforge.mekanism.ArcadiaMekanismBackoffState;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.common.content.network.ChemicalNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChemicalNetwork.class)
public abstract class ChemicalNetworkMixin implements ArcadiaMekanismBackoffState {

    @Shadow public IChemicalTank chemicalTank;
    @Shadow private long prevTransferAmount;

    @Unique private int arcadia$emitCooldown;
    @Unique private int arcadia$nextEmitBackoff = 1;
    @Unique private boolean arcadia$skippedEmit;

    @WrapOperation(method = "onUpdate",
            at = @At(value = "INVOKE", target = "Lmekanism/common/content/network/ChemicalNetwork;tickEmit(Lmekanism/api/chemical/ChemicalStack;)J"))
    private long arcadia$backoffEmptyEmit(ChemicalNetwork network, ChemicalStack stack, Operation<Long> original) {
        if (!arcadia$enabled()) {
            arcadia$resetBackoff();
            return original.call(network, stack);
        }
        if (arcadia$emitCooldown > 0) {
            arcadia$emitCooldown--;
            arcadia$skippedEmit = true;
            return 0L;
        }
        return original.call(network, stack);
    }

    @Inject(method = "onUpdate", at = @At("RETURN"))
    private void arcadia$updateBackoff(CallbackInfo ci) {
        if (!arcadia$enabled() || chemicalTank.isEmpty() || prevTransferAmount > 0L) {
            arcadia$resetBackoff();
            return;
        }
        if (arcadia$skippedEmit) {
            arcadia$skippedEmit = false;
            return;
        }
        arcadia$scheduleBackoff();
    }

    @Inject(method = "onContentsChanged", at = @At("HEAD"))
    private void arcadia$resetBackoffOnContentsChanged(CallbackInfo ci) {
        arcadia$resetBackoff();
    }

    @Override
    public void arcadia$resetBackoff() {
        arcadia$emitCooldown = 0;
        arcadia$nextEmitBackoff = 1;
        arcadia$skippedEmit = false;
    }

    @Unique
    private void arcadia$scheduleBackoff() {
        final int maxTicks = ArcadiaConfig.MEKANISM.networkEmitBackoffMaxTicks.get();
        arcadia$emitCooldown = ArcadiaMekanismBackoff.nextDelay(arcadia$nextEmitBackoff, maxTicks);
        arcadia$nextEmitBackoff = ArcadiaMekanismBackoff.growDelay(arcadia$nextEmitBackoff, maxTicks);
    }

    @Unique
    private static boolean arcadia$enabled() {
        return ModulePatch.MEKANISM.enabled()
                && ArcadiaConfig.MEKANISM.networkEmitBackoff.get();
    }
}
