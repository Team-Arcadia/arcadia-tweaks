package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.FlowerScan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.common.block.flower.functional.BubbellBlockEntity;

/**
 * A Bubbell goes through its whole sphere on every tick, up to 15 625 blocks, and only ever acts on water.
 *
 * @author vyrriox
 */
@Mixin(value = BubbellBlockEntity.class, remap = false)
public abstract class BubbellWaterScanMixin {

    @WrapOperation(
            method = "tickFlower",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"),
            require = 0
    )
    private Iterable<BlockPos> arcadia$onlyWater(BlockPos from, BlockPos to, Operation<Iterable<BlockPos>> original) {
        if (!BotaniaTweaks.skipUselessFlowerScans()) {
            return original.call(from, to);
        }
        return FlowerScan.sphere(((BubbellBlockEntity) (Object) this).getLevel(), from, to, state -> state.is(Blocks.WATER));
    }
}
