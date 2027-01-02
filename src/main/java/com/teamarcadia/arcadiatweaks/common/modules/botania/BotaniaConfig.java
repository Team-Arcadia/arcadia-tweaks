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
    public final ModConfigSpec.BooleanValue reuseCurioKeys;
    public final ModConfigSpec.BooleanValue skipRepeatedCorporeaWalks;
    public final ModConfigSpec.BooleanValue skipUselessFlowerScans;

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

        reuseCurioKeys = b
                .comment(
                        "Keep the key Curios uses to remember where an item is worn.",
                        "Botania looks for a Flugel Tiara on every player twice per tick, and Curios writes out every",
                        "component of the tiara each time just to name its cache entry. The search itself is the same,",
                        "in the same tick: flight is given and taken away exactly as before.",
                        "Server side only. Skipped automatically on any other build than Botania Revived 3.0.11 and",
                        "Curios 9.5.1."
                )
                .define("reuse_curio_keys", true);

        skipRepeatedCorporeaWalks = b
                .comment(
                        "Do not walk a Corporea network again in the tick it was just walked.",
                        "Every Corporea spark that loads makes its master walk the whole network, so a large storage",
                        "room froze the server when its chunks loaded. A walk is only skipped when no spark appeared,",
                        "left, moved or changed since the last one. Requests are not touched.",
                        "Server side only. Skipped automatically on any Botania Revived build but 3.0.11."
                )
                .define("skip_repeated_corporea_walks", true);

        skipUselessFlowerScans = b
                .comment(
                        "Let Bubbell, Exoflame and Munchdew pass over the blocks they have no use for.",
                        "These flowers go through hundreds to thousands of blocks around them, mostly air and stone.",
                        "When enabled, they only see water, block entities and leaves, in the same order.",
                        "Server side only. Skipped automatically on any Botania Revived build but 3.0.11."
                )
                .define("skip_useless_flower_scans", true);

        b.pop();
    }
}
