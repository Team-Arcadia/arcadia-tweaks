package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.FlowerScan;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.common.block.flower.generating.MunchdewBlockEntity;

/**
 * A Munchdew looks for leaves in 4 913 blocks, five times per second as long as it is hungry.
 *
 * @author vyrriox
 */
@Mixin(value = MunchdewBlockEntity.class, remap = false)
public abstract class MunchdewLeafScanMixin {

    @WrapOperation(
            method = "tickFlower",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"),
            require = 0
    )
    private Iterable<BlockPos> arcadia$onlyLeaves(BlockPos from, BlockPos to, Operation<Iterable<BlockPos>> original) {
        if (!BotaniaTweaks.skipUselessFlowerScans()) {
            return original.call(from, to);
        }
        return FlowerScan.box(((MunchdewBlockEntity) (Object) this).getLevel(), from, to, state -> state.is(BlockTags.LEAVES));
    }
}
