package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPins;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The pinned fingerprints are those of the production jar in libs/, and the plugin follows them.
 *
 * @author vyrriox
 */
final class BotaniaPinsTest {

    private static final String PACKAGE = "com.teamarcadia.arcadiatweaks.neoforge.mixin.botania.";

    @Test
    void pinnedFingerprintsMatchTheProductionJar() {
        assertEquals(List.of(), BotaniaPins.burstSimulationMismatches());
        assertEquals(List.of(), SpareWorkPins.mismatches(BotaniaPins.CURIO_KEYS));
        assertEquals(List.of(), SpareWorkPins.mismatches(BotaniaPins.CORPOREA_WALKS));
        assertEquals(List.of(), SpareWorkPins.mismatches(BotaniaPins.FLOWER_SCANS));
    }

    @Test
    void pluginAppliesEveryMixinOnTheProductionJar() {
        final BotaniaMixinPlugin plugin = new BotaniaMixinPlugin();
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity", PACKAGE + "ManaSpreaderSimulationMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.entity.ManaBurstEntity", PACKAGE + "ManaBurstTraceMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.integration.curios.CurioIntegration", PACKAGE + "CurioSearchKeyMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.entity.CorporeaSparkEntity", PACKAGE + "CorporeaNetworkWalkMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.block.flower.functional.BubbellBlockEntity", PACKAGE + "BubbellWaterScanMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.block.flower.functional.ExoflameBlockEntity", PACKAGE + "ExoflameFurnaceScanMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.block.flower.generating.MunchdewBlockEntity", PACKAGE + "MunchdewLeafScanMixin"));
    }

    @Test
    void pluginSkipsBotaniaWhenItIsNotInstalled() {
        assertFalse(new BotaniaMixinPlugin().shouldApplyMixin("not.installed.Target", PACKAGE + "ManaBurstTraceMixin"));
    }
}
