package com.teamarcadia.arcadiatweaks.neoforge.jei;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Answers that cannot change while JEI starts, kept for that time only and for its thread only.
 *
 * @author THEFricadelle
 */
public final class ArcadiaJeiStart {

    private static volatile Thread startingThread;
    private static final Map<ItemAbility, List<ItemStack>> STACKS_BY_ABILITY = new HashMap<>();

    private ArcadiaJeiStart() {}

    public static void begin() {
        startingThread = Thread.currentThread();
    }

    public static void end() {
        startingThread = null;
        STACKS_BY_ABILITY.clear();
    }

    /** True inside the start of JEI, on the thread that runs it. */
    public static boolean isRunningHere() {
        return Thread.currentThread() == startingThread;
    }

    /** One stack of every item with the ability, in registry order. The caller owns the stacks. */
    public static Stream<ItemStack> stacksWith(ItemAbility ability) {
        return STACKS_BY_ABILITY.computeIfAbsent(ability, wanted -> BuiltInRegistries.ITEM.stream()
                        .map(ItemStack::new)
                        .filter(stack -> stack.canPerformAction(wanted))
                        .toList())
                .stream().map(ItemStack::copy);
    }
}
