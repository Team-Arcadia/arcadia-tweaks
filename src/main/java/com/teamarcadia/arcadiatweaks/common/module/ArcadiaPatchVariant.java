package com.teamarcadia.arcadiatweaks.common.module;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;

public final class ArcadiaPatchVariant {

    private static final String BOTANY_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".botany.mixins.json";
    private static final String REFINED_STORAGE_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".refinedstorage.mixins.json";
    private static final String MEKANISM_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".mekanism.mixins.json";
    private static final String WAYSTONES_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".waystones.mixins.json";
    private static final String COSMETIC_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".cosmetic.mixins.json";
    private static final String ACCESSORIES_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".accessories.mixins.json";
    private static final String SPARE_WORK_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".sparework.mixins.json";
    private static final String BOTANIA_MIXIN_CONFIG = ArcadiaTweaks.MOD_ID + ".botania.mixins.json";

    private static final boolean BOTANY_PRESENT = hasResource(BOTANY_MIXIN_CONFIG);
    private static final boolean REFINED_STORAGE_PRESENT = hasResource(REFINED_STORAGE_MIXIN_CONFIG);
    private static final boolean MEKANISM_PRESENT = hasResource(MEKANISM_MIXIN_CONFIG);
    private static final boolean WAYSTONES_PRESENT = hasResource(WAYSTONES_MIXIN_CONFIG);
    private static final boolean COSMETIC_PRESENT = hasResource(COSMETIC_MIXIN_CONFIG);
    private static final boolean ACCESSORIES_PRESENT = hasResource(ACCESSORIES_MIXIN_CONFIG);
    private static final boolean SPARE_WORK_PRESENT = hasResource(SPARE_WORK_MIXIN_CONFIG);
    private static final boolean BOTANIA_PRESENT = hasResource(BOTANIA_MIXIN_CONFIG);
    private static final int PATCH_COUNT = (BOTANY_PRESENT ? 1 : 0)
            + (REFINED_STORAGE_PRESENT ? 1 : 0)
            + (MEKANISM_PRESENT ? 1 : 0)
            + (WAYSTONES_PRESENT ? 1 : 0)
            + (ACCESSORIES_PRESENT ? 1 : 0);

    private ArcadiaPatchVariant() {}

    public static boolean hasBotany() {
        return BOTANY_PRESENT;
    }

    public static boolean hasRefinedStorage() {
        return REFINED_STORAGE_PRESENT;
    }

    public static boolean hasMekanism() {
        return MEKANISM_PRESENT;
    }

    public static boolean hasWaystones() {
        return WAYSTONES_PRESENT;
    }

    /** True when this jar ships the CosmeticWeapons / CosmeticArmours Mixin config (all-patches jar). */
    public static boolean hasCosmetic() {
        return COSMETIC_PRESENT;
    }

    /** The Accessories module only ships in the all-patches jar. */
    public static boolean hasAccessories() {
        return ACCESSORIES_PRESENT;
    }

    /** The spare work module only ships in the all-patches jar. */
    public static boolean hasSpareWork() {
        return SPARE_WORK_PRESENT;
    }

    /** The Botania module only ships in the all-patches jar. */
    public static boolean hasBotania() {
        return BOTANIA_PRESENT;
    }

    public static String commandRoot() {
        if (PATCH_COUNT == 1) {
            if (BOTANY_PRESENT) {
                return "botanypatch";
            }
            if (REFINED_STORAGE_PRESENT) {
                return "refinedstoragepatch";
            }
            if (MEKANISM_PRESENT) {
                return "mekanismpatch";
            }
            if (WAYSTONES_PRESENT) {
                return "waystonespatch";
            }
        }
        return ArcadiaTweaks.COMMAND_ROOT;
    }

    public static String menuTitle() {
        if (PATCH_COUNT == 1) {
            if (BOTANY_PRESENT) {
                return "BotanyPatch Admin";
            }
            if (REFINED_STORAGE_PRESENT) {
                return "RefinedStoragePatch Admin";
            }
            if (MEKANISM_PRESENT) {
                return "MekanismPatch Admin";
            }
            if (WAYSTONES_PRESENT) {
                return "WaystonesPatch Admin";
            }
        }
        return "ArcadiaTweaks Admin";
    }

    private static boolean hasResource(String name) {
        final ClassLoader loader = ArcadiaPatchVariant.class.getClassLoader();
        return loader.getResource(name) != null;
    }
}
