package com.teamarcadia.arcadiatweaks.neoforge.mixin.ironsspells;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;

/**
 * Applies the blank scroll guard only where {@code AlchemistCauldronTile.getInkFromScroll} is the method of
 * Iron's Spells 3.16.5, which has the crash. Iron's Spells 4 checks the scroll itself.
 *
 * @author vyrriox
 */
public final class IronsSpellsMixinPlugin extends ArcadiaMixinPlugin {

    public static final String CAULDRON = "io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile";
    public static final String INK_FROM_SCROLL = "getInkFromScroll";
    public static final String INK_FROM_SCROLL_DESC = "(Lnet/minecraft/world/item/ItemStack;)Lio/redspace/ironsspellbooks/item/InkItem;";
    public static final String INK_FROM_SCROLL_FINGERPRINT = "389182ce756891bb75c0361ab2f57aed04db52c74a578a1b9a9819a61fe763dc";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return mixin.equals("AlchemistCauldronBlankScrollMixin") ? ModulePatch.IRONS_SPELLS : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return INK_FROM_SCROLL_FINGERPRINT.equals(
                ArcadiaMixinTargetInspector.methodFingerprint(CAULDRON, INK_FROM_SCROLL, INK_FROM_SCROLL_DESC))
                ? List.of() : List.of("AlchemistCauldronTile.getInkFromScroll");
    }
}
