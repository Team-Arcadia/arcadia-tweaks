package com.teamarcadia.arcadiatweaks.neoforge.mixin.jei;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The patches are checked against the JEI and Farmer's Delight jars of the production pack, in libs/.
 *
 * @author THEFricadelle
 */
final class JeiMixinPluginTest {

    private static final String MIXINS = "com.teamarcadia.arcadiatweaks.neoforge.mixin.jei.";

    @Test
    void pinnedFingerprintMatchesTheProductionJar() {
        assertEquals(JeiMixinPlugin.DISSOLVE_FINGERPRINT,
                ArcadiaMixinTargetInspector.methodFingerprint(JeiMixinPlugin.ITEM_ABILITY_INGREDIENT, "dissolve", "()V"));
    }

    @Test
    void pluginAppliesEveryPatchOnTheProductionJars() {
        final JeiMixinPlugin plugin = new JeiMixinPlugin();
        assertTrue(plugin.shouldApplyMixin("mezz.jei.library.startup.JeiStarter", MIXINS + "JeiStarterMixin"));
        assertTrue(plugin.shouldApplyMixin(JeiMixinPlugin.ANVIL_HELPER, MIXINS + "AnvilHelperMixin"));
        assertTrue(plugin.shouldApplyMixin(JeiMixinPlugin.ITEM_ABILITY_INGREDIENT, MIXINS + "ItemAbilityIngredientMixin"));
    }

    @Test
    void pluginSkipsMissingAndChangedTargets() {
        final JeiMixinPlugin plugin = new JeiMixinPlugin();
        assertFalse(plugin.shouldApplyMixin("not.installed.JeiStarter", MIXINS + "JeiStarterMixin"));
        assertFalse(plugin.shouldApplyMixin("mezz.jei.common.Internal", MIXINS + "JeiStarterMixin"));
        assertFalse(plugin.shouldApplyMixin("mezz.jei.common.Internal", MIXINS + "AnvilHelperMixin"));
        assertFalse(plugin.shouldApplyMixin("mezz.jei.common.Internal", MIXINS + "ItemAbilityIngredientMixin"));
    }

    /** The anvil patch replaces Slot.set by its first half: it must still be exactly these two steps. */
    @Test
    void slotSetIsStillAWriteThenANotification() {
        assertEquals(List.of(
                "net/minecraft/world/Container.setItem (ILnet/minecraft/world/item/ItemStack;)V",
                "net/minecraft/world/inventory/Slot.setChanged ()V"
        ), ArcadiaMixinTargetInspector.methodCallsInMethod("net.minecraft.world.inventory.Slot", "set", "(Lnet/minecraft/world/item/ItemStack;)V"));
    }
}
