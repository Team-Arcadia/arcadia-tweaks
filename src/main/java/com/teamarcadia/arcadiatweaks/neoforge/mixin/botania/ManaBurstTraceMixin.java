package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.neoforge.botania.ArcadiaTracedBurst;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BurstTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.entity.ManaBurstEntity;
import velrondevs.botania.xplat.XplatAbstractions;

/**
 * Writes down where the test burst of a spreader flies and what it hits. Only a burst given a trace does so:
 * the real ones are left alone.
 *
 * @author vyrriox
 */
@Mixin(value = ManaBurstEntity.class, remap = false)
public abstract class ManaBurstTraceMixin implements ArcadiaTracedBurst {

    @Unique private BurstTrace arcadia$trace;

    @Override
    public void arcadia$traceInto(BurstTrace trace) {
        arcadia$trace = trace;
    }

    @WrapOperation(
            method = "getCollidedTile",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/common/entity/ManaBurstEntity;tick()V"),
            require = 0
    )
    private void arcadia$recordStep(ManaBurstEntity self, Operation<Void> original) {
        if (arcadia$trace == null) {
            original.call(self);
            return;
        }
        arcadia$trace.beforeStep(self);
        original.call(self);
        arcadia$trace.afterStep(self);
    }

    @WrapOperation(
            method = "onHitBlock",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/xplat/XplatAbstractions;findManaReceiver(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/Direction;)Lvelrondevs/botania/api/mana/ManaReceiver;"),
            require = 0
    )
    private ManaReceiver arcadia$recordHit(XplatAbstractions xplat, Level level, BlockPos pos, BlockState state, BlockEntity blockEntity,
                                           Direction face, Operation<ManaReceiver> original) {
        if (arcadia$trace != null) {
            arcadia$trace.hit(pos, face);
        }
        return original.call(xplat, level, pos, state, blockEntity, face);
    }
}
