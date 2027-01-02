package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.botania.BotaniaPins;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;

import java.util.List;

/**
 * Applies the burst simulation patch only on the Botania Revived build it was written for.
 *
 * @author vyrriox
 */
public final class BotaniaMixinPlugin extends ArcadiaMixinPlugin {

    @Override
    protected ModulePatch patchOf(String mixin) {
        return switch (mixin) {
            case "ManaSpreaderSimulationMixin", "ManaBurstTraceMixin" -> ModulePatch.BOTANIA;
            default -> null;
        };
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return BotaniaPins.mismatches();
    }
}
