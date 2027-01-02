package com.teamarcadia.arcadiatweaks.neoforge.mixin.simplyswords;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;
import java.util.Set;

/**
 * Applies the Runic Forge mixins and the Gloam purge only on the Simply Swords internals they target. The two fixes
 * are checked apart: a change in one must not turn the other off.
 *
 * @author vyrriox
 */
public final class SimplySwordsMixinPlugin extends ArcadiaMixinPlugin {

    private static final String HANDLER = "net.sweenus.simplyswords.screen.RunicForgeScreenHandler";
    private static final String TABLET_SLOT = HANDLER + "$TabletSlot";
    private static final String GLOAM_STAINS = "net.sweenus.simplyswords.world.GloamStainManager";
    private static final String AWAKENING_API = "net.sweenus.simplyswords.api.AwakeningApi";
    private static final String FORM_REGISTRY = "net.sweenus.simplyswords.api.AwakeningFormRegistry";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return switch (mixin) {
            case "RunicForgeScreenHandlerMixin", "RunicForgeTabletSlotMixin" -> ModulePatch.RUNIC_FORGE;
            case "GloamStainPurgeMixin" -> ModulePatch.GLOAM_PURGE;
            default -> null;
        };
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        if (patch == ModulePatch.GLOAM_PURGE) {
            return ArcadiaMixinTargetInspector.hasMethod(GLOAM_STAINS, "purgeOrphans",
                    "(Lnet/minecraft/server/level/ServerLevel;Ljava/util/Set;)V")
                    ? List.of() : List.of("GloamStainManager.purgeOrphans");
        }
        return handlerCompatible() && ArcadiaMixinTargetInspector.hasMethod(TABLET_SLOT, "mayPlace", "(Lnet/minecraft/world/item/ItemStack;)Z")
                ? List.of() : List.of("RunicForgeScreenHandler");
    }

    private static boolean handlerCompatible() {
        return ArcadiaMixinTargetInspector.hasField(HANDLER, "originalStack", "Lnet/minecraft/world/item/ItemStack;")
                && ArcadiaMixinTargetInspector.hasMethod(HANDLER, "extractWeaponContents", "(Lnet/minecraft/world/item/ItemStack;)V")
                && ArcadiaMixinTargetInspector.hasMethod(HANDLER, "buildConfiguredPreview",
                "(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;")
                && ArcadiaMixinTargetInspector.hasMethodCall(HANDLER, "extractWeaponContents", "(Lnet/minecraft/world/item/ItemStack;)V",
                AWAKENING_API, "getLevel", "(Lnet/minecraft/world/item/ItemStack;)I")
                && ArcadiaMixinTargetInspector.hasMethodCall(HANDLER, "extractWeaponContents", "(Lnet/minecraft/world/item/ItemStack;)V",
                AWAKENING_API, "setLevel", "(Lnet/minecraft/world/item/ItemStack;I)V")
                && ArcadiaMixinTargetInspector.hasMethodCall(HANDLER, "buildConfiguredPreview",
                "(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
                AWAKENING_API, "setLevel", "(Lnet/minecraft/world/item/ItemStack;I)V")
                && ArcadiaMixinTargetInspector.hasMethodCall(HANDLER, "buildConfiguredPreview",
                "(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
                FORM_REGISTRY, "resolvePreview",
                "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/item/ItemStack;");
    }
}
