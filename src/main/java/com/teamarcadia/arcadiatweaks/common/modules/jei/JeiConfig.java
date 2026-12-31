package com.teamarcadia.arcadiatweaks.common.modules.jei;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client only: what JEI keeps and repeats each time it starts, which is on every connection and every reload.
 *
 * @author THEFricadelle
 */
public final class JeiConfig {

    public final ModConfigSpec.BooleanValue releaseStoppedRuntime;
    public final ModConfigSpec.BooleanValue anvilComputeOnce;
    public final ModConfigSpec.BooleanValue itemAbilityLookupOnce;

    public JeiConfig(ModConfigSpec.Builder b) {
        b.comment(
                "Just Enough Items. Client only, read from each player's own config. JEI starts again on every",
                "connection and every reload; each entry makes that start lighter with the same recipes."
        ).push("jei");

        releaseStoppedRuntime = b
                .comment(
                        "Several mods keep the JEI they were given and never drop it, so all the recipes and the search",
                        "of the previous connection stay in memory until the next start is over. With little memory, that",
                        "start then spends most of its time in garbage collections. The stopped JEI now lets go of them."
                )
                .define("release_stopped_runtime", true);

        anvilComputeOnce = b
                .comment(
                        "JEI fills an anvil for every item, enchantment and level, and each item placed in it computed",
                        "the same result twice. It is now computed once."
                )
                .define("anvil_compute_once", true);

        itemAbilityLookupOnce = b
                .comment(
                        "Farmer's Delight: every cutting board recipe went through all the items of the game to find the",
                        "tools it accepts. While JEI starts, the answer is now found once per kind of tool."
                )
                .define("item_ability_lookup_once", true);

        b.pop();
    }
}
