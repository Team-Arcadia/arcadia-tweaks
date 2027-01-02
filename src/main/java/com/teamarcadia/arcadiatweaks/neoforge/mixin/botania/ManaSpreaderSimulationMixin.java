package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.ArcadiaTracedBurst;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BurstTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;
import velrondevs.botania.common.entity.ManaBurstEntity;

/**
 * {@code setChanged} runs for each drop of mana and flies a whole test burst every time. It keeps the receiver it
 * knows while {@link BurstTrace} proves the burst would find it again. {@code commonTick} and the turntable
 * still simulate whenever they ask for it.
 *
 * @author vyrriox
 */
@Mixin(value = ManaSpreaderBlockEntity.class, remap = false)
public abstract class ManaSpreaderSimulationMixin {

    @Shadow private ManaReceiver receiver;
    /** Creative override of the burst: rare enough to always simulate. */
    @Shadow private boolean mapmakerOverride;

    @Unique private BurstTrace arcadia$trace;

    @WrapOperation(
            method = "setChanged",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/common/block/block_entity/mana/ManaSpreaderBlockEntity;checkForReceiver()V"),
            require = 0
    )
    private void arcadia$reuseSimulation(ManaSpreaderBlockEntity self, Operation<Void> original) {
        if (arcadia$trace != null && !mapmakerOverride && BotaniaTweaks.reuseBurstSimulation() && arcadia$trace.stillHolds(self, receiver)) {
            BotaniaTweaks.simulationsReused++;
            return;
        }
        original.call(self);
    }

    @WrapOperation(
            method = "checkForReceiver",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/common/entity/ManaBurstEntity;getCollidedTile(Z)Lvelrondevs/botania/api/mana/ManaReceiver;"),
            require = 0
    )
    private ManaReceiver arcadia$recordSimulation(ManaBurstEntity burst, boolean noParticles, Operation<ManaReceiver> original) {
        final ManaSpreaderBlockEntity self = (ManaSpreaderBlockEntity) (Object) this;
        arcadia$trace = null;
        final BurstTrace trace = self.getLevel().isClientSide || mapmakerOverride || !BotaniaTweaks.reuseBurstSimulation()
                ? null : BurstTrace.start(self);
        if (trace == null) {
            return original.call(burst, noParticles);
        }
        ((ArcadiaTracedBurst) burst).arcadia$traceInto(trace);
        final ManaReceiver found = original.call(burst, noParticles);
        arcadia$trace = trace.finish(burst, self, found);
        return found;
    }
}
