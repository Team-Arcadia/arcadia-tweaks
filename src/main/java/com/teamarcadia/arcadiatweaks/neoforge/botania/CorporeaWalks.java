package com.teamarcadia.arcadiatweaks.neoforge.botania;

import net.minecraft.world.item.DyeColor;

/**
 * What can make the next walk of a Corporea network differ from the last one: a spark that appears, disappears,
 * moves or changes, and another walk of the same colour, which can take sparks over from it. Server thread only.
 *
 * @author vyrriox
 */
public final class CorporeaWalks {

    private static final long[] WALKS = new long[DyeColor.values().length];
    private static long changes;

    private CorporeaWalks() {}

    public static void sparkChanged() {
        changes++;
    }

    public static long changes() {
        return changes;
    }

    /** Number of this walk among those of its colour. */
    public static long walked(DyeColor network) {
        return ++WALKS[network.ordinal()];
    }

    public static long lastWalk(DyeColor network) {
        return WALKS[network.ordinal()];
    }
}
