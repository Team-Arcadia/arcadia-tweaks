package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.FlowerScan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.common.block.flower.functional.ExoflameBlockEntity;

/**
 * An Exoflame asks 605 blocks for their block entity on every tick and leaves those without one alone.
 *
 * @author vyrriox
 */
@Mixin(value = ExoflameBlockEntity.class, remap = false)
public abstract class ExoflameFurnaceScanMixin {

    @WrapOperation(
            method = "tickFlower",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"),
            require = 0
    )
    private Iterable<BlockPos> arcadia$onlyBlockEntities(BlockPos from, BlockPos to, Operation<Iterable<BlockPos>> original) {
        if (!BotaniaTweaks.skipUselessFlowerScans()) {
            return original.call(from, to);
        }
        return FlowerScan.box(((ExoflameBlockEntity) (Object) this).getLevel(), from, to, BlockState::hasBlockEntity);
    }
}
