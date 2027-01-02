package com.teamarcadia.arcadiatweaks.neoforge.mixin.ironsspells;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile;
import io.redspace.ironsspellbooks.item.InkItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron's Spells: {@code AlchemistCauldronTile.getInkFromScroll} reads the first spell of a scroll without checking
 * that the scroll has a {@code spell_container} component. A scroll handed out without one (a command, a quest, a
 * loot table) crashes the server with a {@code NullPointerException} when the cauldron melts it. The scroll is
 * still in the cauldron at the next start, which crashes in turn.
 *
 * <p>Such a scroll gives common ink. A scroll with the component, even an empty one, goes through the original
 * method.</p>
 *
 * @author vyrriox
 */
@Mixin(AlchemistCauldronTile.class)
public abstract class AlchemistCauldronBlankScrollMixin {

    @Inject(method = "getInkFromScroll", at = @At("HEAD"), cancellable = true)
    private static void arcadia$commonInkForABlankScroll(ItemStack scroll, CallbackInfoReturnable<InkItem> cir) {
        if (ISpellContainer.get(scroll) == null && ModulePatch.IRONS_SPELLS.enabled()) {
            cir.setReturnValue(InkItem.getInkForRarity(SpellRarity.COMMON));
        }
    }
}
