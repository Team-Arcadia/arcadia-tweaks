package com.teamarcadia.arcadiatweaks.neoforge.botania;

import net.minecraft.world.item.Item;
import top.theillusivec4.curios.Curios;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The key Curios gives each item in its per-player search cache. Curios writes out every component of the item to
 * build it, which costs far more than the search. One entry per item searched for, at most the item registry.
 *
 * @author vyrriox
 */
public final class CurioItemKeys {

    private static final Map<Item, String> KEYS = new ConcurrentHashMap<>();

    private CurioItemKeys() {}

    public static String of(Item item) {
        final String known = KEYS.get(item);
        return known != null ? known : KEYS.computeIfAbsent(item, i -> Curios.itemCacheKey(i.getDefaultInstance()));
    }

    /** Components can hold registry entries and tags, which a data reload replaces. */
    public static void clear() {
        KEYS.clear();
    }

    public static int size() {
        return KEYS.size();
    }
}
