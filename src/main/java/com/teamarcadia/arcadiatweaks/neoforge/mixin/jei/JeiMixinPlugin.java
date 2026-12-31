package com.teamarcadia.arcadiatweaks.neoforge.mixin.jei;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies the JEI mixins only when the JEI and Farmer's Delight internals they target are the ones they know.
 *
 * @author THEFricadelle
 */
public final class JeiMixinPlugin implements IMixinConfigPlugin {

    static final String ANVIL_HELPER = "mezz.jei.library.plugins.vanilla.anvil.AnvilHelper";
    static final String SET_ANVIL_MENU_DESC = "(Lnet/minecraft/world/inventory/AnvilMenu;Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/inventory/AnvilMenu;";
    static final String ITEM_ABILITY_INGREDIENT = "vectorwing.farmersdelight.common.crafting.ingredient.ItemAbilityIngredient";
    static final String DISSOLVE_FINGERPRINT = "a3ef09d59424b0e12c981bb831d52a1146de8037ce13619f3a11e127b72d2895";

    private static final Set<String> LOGGED_SKIPS = new HashSet<>();

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        final String simpleMixinName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (!ArcadiaMixinTargetInspector.hasClass(targetClassName)) {
            // The mod is not installed: nothing to patch, nothing to report.
            return false;
        }
        final boolean compatible = switch (simpleMixinName) {
            case "JeiStarterMixin" -> ArcadiaMixinTargetInspector.hasMethod(targetClassName, "start", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "stop", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod("mezz.jei.common.Internal", "getOptionalJeiRuntime", "()Ljava/util/Optional;");
            case "AnvilHelperMixin" -> ArcadiaMixinTargetInspector.countMethodCalls(targetClassName, "setAnvilMenu", SET_ANVIL_MENU_DESC,
                    "net.minecraft.world.inventory.Slot", "set", "(Lnet/minecraft/world/item/ItemStack;)V") == 2;
            case "ItemAbilityIngredientMixin" -> DISSOLVE_FINGERPRINT.equals(
                    ArcadiaMixinTargetInspector.methodFingerprint(targetClassName, "dissolve", "()V"));
            default -> false;
        };
        if (!compatible && LOGGED_SKIPS.add(simpleMixinName)) {
            ArcadiaTweaks.LOGGER.warn("[jei] Skipping {}: target structure changed in {}.", simpleMixinName, targetClassName);
        }
        return compatible;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
