package com.teamarcadia.arcadiatweaks.common.modules.botania;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Kill switches of the Botania module. Server side only and pinned to the bytecode of Botania Revived 3.0.11:
 * on any other build the Mixin plugin skips it with one warning and Botania keeps its own behaviour.
 *
 * @author vyrriox
 */
public final class BotaniaConfig {

    public final ModConfigSpec.BooleanValue reuseBurstSimulation;

    public BotaniaConfig(ModConfigSpec.Builder b) {
        b.comment(
                "Botania optimizations. Each entry is a kill-switch - set false to disable",
                "the corresponding Mixin path while keeping the rest active."
        ).push("botania");

        reuseBurstSimulation = b
                .comment(
                        "Do not simulate a mana burst again when only the mana of a spreader changed.",
                        "Botania flies a whole test burst each time a spreader receives or spends mana, to find the",
                        "block it aims at. When enabled, the last answer is kept while the lens, the aim, the boost,",
                        "every block on the path, the receiver and the entities in the way are the same, and for one",
                        "second at most. Anything else simulates at once, as in Botania.",
                        "Server side only. Skipped automatically on any Botania Revived build but 3.0.11."
                )
                .define("reuse_burst_simulation", true);

        b.pop();
    }
}
