package com.teamarcadia.arcadiatweaks.common.module;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.modules.accessories.AccessoriesModule;
import com.teamarcadia.arcadiatweaks.common.modules.botany.BotanyModule;
import com.teamarcadia.arcadiatweaks.common.modules.cosmetic.CosmeticModule;
import com.teamarcadia.arcadiatweaks.common.modules.jei.JeiModule;
import com.teamarcadia.arcadiatweaks.common.modules.mekanism.MekanismModule;
import com.teamarcadia.arcadiatweaks.common.modules.refinedstorage.RefinedStorageModule;
import com.teamarcadia.arcadiatweaks.common.modules.sparework.SpareWorkModule;
import com.teamarcadia.arcadiatweaks.common.modules.waystones.WaystonesModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleRegistry {

    private static final List<ArcadiaModule> ALL = new ArrayList<>();
    private static final List<ArcadiaModule> ACTIVE = new ArrayList<>();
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
        ALL.add(new JeiModule());

        for (ArcadiaModule m : ALL) {
            if (m.enabledByConfig()) {
                ACTIVE.add(m);
                m.onRegister();
                ArcadiaTweaks.LOGGER.info("Module enabled: {}", m.id());
            } else {
                ArcadiaTweaks.LOGGER.info("Module disabled by config: {}", m.id());
            }
        }
    }

    public static List<ArcadiaModule> active() {
        return Collections.unmodifiableList(ACTIVE);
    }

    public static List<ArcadiaModule> all() {
        return Collections.unmodifiableList(ALL);
    }
}
