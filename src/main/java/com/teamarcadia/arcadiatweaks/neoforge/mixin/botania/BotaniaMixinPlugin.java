package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPins;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins;

import java.util.List;

/**
 * Applies each Botania patch only on the Botania Revived and Curios builds it was written for.
 *
 * @author vyrriox
 */
public final class BotaniaMixinPlugin extends ArcadiaMixinPlugin {

    @Override
    protected ModulePatch patchOf(String mixin) {
        return switch (mixin) {
            case "ManaSpreaderSimulationMixin", "ManaBurstTraceMixin" -> ModulePatch.BOTANIA;
            case "CurioSearchKeyMixin" -> ModulePatch.BOTANIA_TIARA;
            case "CorporeaNetworkWalkMixin" -> ModulePatch.BOTANIA_CORPOREA;
            case "BubbellWaterScanMixin", "ExoflameFurnaceScanMixin", "MunchdewLeafScanMixin" -> ModulePatch.BOTANIA_FLOWERS;
            default -> null;
        };
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return switch (patch.id()) {
            case "botania" -> BotaniaPins.burstSimulationMismatches();
            case "botania-tiara" -> SpareWorkPins.mismatches(BotaniaPins.CURIO_KEYS);
            case "botania-corporea" -> SpareWorkPins.mismatches(BotaniaPins.CORPOREA_WALKS);
            case "botania-flowers" -> SpareWorkPins.mismatches(BotaniaPins.FLOWER_SCANS);
            default -> List.of("unknown Botania patch");
        };
    }
}
