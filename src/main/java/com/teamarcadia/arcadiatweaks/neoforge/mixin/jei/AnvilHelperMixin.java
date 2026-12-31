package com.teamarcadia.arcadiatweaks.neoforge.mixin.jei;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.jei.JeiModule;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@code Slot.set} puts the item in the container, which computes the anvil's result, then calls
 * {@code setChanged}, which computes it again from the same two items. JEI does this for every enchantable
 * item, enchantment and level (62602 recipes in Arcadia 2.0.41). The first computation is enough.
 *
 * @author THEFricadelle
 */
@Mixin(targets = "mezz.jei.library.plugins.vanilla.anvil.AnvilHelper", remap = false)
public abstract class AnvilHelperMixin {

    @WrapOperation(method = "setAnvilMenu",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;set(Lnet/minecraft/world/item/ItemStack;)V"))
    private static void arcadia$computeOnce(Slot slot, ItemStack stack, Operation<Void> original) {
        if (JeiModule.isOn(ArcadiaConfig.JEI.anvilComputeOnce)) {
            slot.container.setItem(slot.getContainerSlot(), stack);
        } else {
            original.call(slot, stack);
        }
    }
}
