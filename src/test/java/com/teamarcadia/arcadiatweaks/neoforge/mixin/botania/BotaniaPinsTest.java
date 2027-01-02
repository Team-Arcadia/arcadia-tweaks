package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPins;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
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
        for (SpareWorkPins.Pin pin : BotaniaPins.BURST_SIMULATION) {
            System.out.println(pin.describe() + " = "
                    + ArcadiaMixinTargetInspector.methodFingerprint(pin.className(), pin.method(), pin.descriptor()));
        }
        assertEquals(List.of(), BotaniaPins.mismatches());
    }

    @Test
    void pluginAppliesBothMixinsOnTheProductionJar() {
        final BotaniaMixinPlugin plugin = new BotaniaMixinPlugin();
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity", PACKAGE + "ManaSpreaderSimulationMixin"));
        assertTrue(plugin.shouldApplyMixin("velrondevs.botania.common.entity.ManaBurstEntity", PACKAGE + "ManaBurstTraceMixin"));
    }

    @Test
    void pluginSkipsBotaniaWhenItIsNotInstalled() {
        assertFalse(new BotaniaMixinPlugin().shouldApplyMixin("not.installed.Target", PACKAGE + "ManaBurstTraceMixin"));
    }
}
