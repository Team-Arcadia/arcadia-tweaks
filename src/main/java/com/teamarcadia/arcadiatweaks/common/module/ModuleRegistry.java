package com.teamarcadia.arcadiatweaks.common.module;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.modules.accessories.AccessoriesModule;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaModule;
import com.teamarcadia.arcadiatweaks.common.modules.botany.BotanyModule;
import com.teamarcadia.arcadiatweaks.common.modules.cosmetic.CosmeticModule;
import com.teamarcadia.arcadiatweaks.common.modules.mekanism.MekanismModule;
import com.teamarcadia.arcadiatweaks.common.modules.refinedstorage.RefinedStorageModule;
import com.teamarcadia.arcadiatweaks.common.modules.sparework.SpareWorkModule;
import com.teamarcadia.arcadiatweaks.common.modules.waystones.WaystonesModule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ModuleRegistry {

    private static final List<ArcadiaModule> ALL = new ArrayList<>();
    private static boolean bootstrapped = false;

    private ModuleRegistry() {}

    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        bootstrapped = true;

        ALL.add(new BotanyModule());
        ALL.add(new RefinedStorageModule());
        ALL.add(new MekanismModule());
        ALL.add(new WaystonesModule());
        ALL.add(new CosmeticModule());
        ALL.add(new AccessoriesModule());
        ALL.add(new SpareWorkModule());
        ALL.add(new BotaniaModule());
    }

    public static void onServerStarting() {
        for (ArcadiaModule m : inPlace()) {
            m.onServerStarting();
        }
    }

    public static void onDataReloaded() {
        for (ArcadiaModule m : inPlace()) {
            m.onDataReloaded();
        }
    }

    public static void onServerStopped() {
        for (ArcadiaModule m : inPlace()) {
            m.onServerStopped();
        }
    }

    private static List<ArcadiaModule> inPlace() {
        return ALL.stream().filter(m -> m.patches().stream().anyMatch(ModulePatch::inPlace)).toList();
    }

    /** One line with the patches this side can use, grouped by state. */
    public static void logStates() {
        final Map<PatchState, String> ids = Arrays.stream(ModulePatch.values())
                .collect(Collectors.groupingBy(ModulePatch::state, () -> new EnumMap<>(PatchState.class),
                        Collectors.mapping(ModulePatch::id, Collectors.joining(", "))));
        ids.remove(PatchState.UNUSED);
        ArcadiaTweaks.LOGGER.info("Optimizations: {}", ids.entrySet().stream()
                .map(state -> state.getKey().logText() + " (" + state.getValue() + ")")
                .collect(Collectors.joining(", ")));
    }

    public static List<ArcadiaModule> all() {
        return Collections.unmodifiableList(ALL);
    }
}
