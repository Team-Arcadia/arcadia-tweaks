package com.teamarcadia.arcadiatweaks.neoforge.mixin.ironsspells;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The guard is pinned to the Iron's Spells jar of the production pack, in libs/.
 *
 * @author vyrriox
 */
final class IronsSpellsMixinPluginTest {

    private static final String MIXIN = "com.teamarcadia.arcadiatweaks.neoforge.mixin.ironsspells.AlchemistCauldronBlankScrollMixin";

    @Test
    void pinnedFingerprintMatchesTheProductionJar() {
        assertEquals(IronsSpellsMixinPlugin.INK_FROM_SCROLL_FINGERPRINT, ArcadiaMixinTargetInspector.methodFingerprint(
                IronsSpellsMixinPlugin.CAULDRON, IronsSpellsMixinPlugin.INK_FROM_SCROLL, IronsSpellsMixinPlugin.INK_FROM_SCROLL_DESC));
    }

    @Test
    void pluginAppliesTheGuardOnTheProductionJar() {
        assertTrue(new IronsSpellsMixinPlugin().shouldApplyMixin(IronsSpellsMixinPlugin.CAULDRON, MIXIN));
    }

    @Test
    void pluginSkipsAModThatIsNotInstalled() {
        assertFalse(new IronsSpellsMixinPlugin().shouldApplyMixin("not.installed.AlchemistCauldronTile", MIXIN));
    }
}
