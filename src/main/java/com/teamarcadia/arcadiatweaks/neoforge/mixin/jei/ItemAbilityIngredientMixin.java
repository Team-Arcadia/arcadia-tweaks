package com.teamarcadia.arcadiatweaks.neoforge.mixin.jei;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.jei.JeiModule;
import com.teamarcadia.arcadiatweaks.neoforge.jei.ArcadiaJeiStart;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.stream.Stream;

/**
 * Farmer's Delight: each recipe has its own tool ingredient, and each one makes a stack of every item of the
 * game to ask it whether it can cut, dig or strip. While JEI starts, the answer is shared by ability.
 *
 * @author THEFricadelle
 */
@Mixin(targets = "vectorwing.farmersdelight.common.crafting.ingredient.ItemAbilityIngredient", remap = false)
public abstract class ItemAbilityIngredientMixin {

    @Shadow
    @Final
    protected ItemAbility itemAbility;

    @Shadow
    protected Stream<ItemStack> itemStacks;

    @Inject(method = "dissolve", at = @At("HEAD"), cancellable = true)
    private void arcadia$lookUpOnce(CallbackInfo ci) {
        if (this.itemStacks == null && ArcadiaJeiStart.isRunningHere() && JeiModule.isOn(ArcadiaConfig.JEI.itemAbilityLookupOnce)) {
            this.itemStacks = ArcadiaJeiStart.stacksWith(this.itemAbility);
            ci.cancel();
        }
    }
}
