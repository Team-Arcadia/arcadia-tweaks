package com.teamarcadia.arcadiatweaks.common.modules.sparework;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Config switches of the spare work patches, read on hot paths, copied into plain fields once per server
 * tick (same reasoning as {@code RefinedStorageRuntimeFlags}). The copy only changes at the start of a tick,
 * so no pair of calls inside a tick can see two different values. Until the config is loaded every switch
 * reads false, which is the original path.
 *
 * @author vyrriox
 */
public final class SpareWorkFlags {

    private static volatile boolean fastSuiteSkipEmptyParallelLookup;
    private static volatile boolean simplySwordsReusePityStack;
    private static volatile boolean structureLookupUsesLoadedChunk;
    private static volatile boolean crabbersDelightSkipEmptyTackleBoxSearch;
    private static volatile boolean immersiveEngineeringBackgroundVeinSave;
    private static volatile boolean immersiveEngineeringVeinIndex;
    private static volatile boolean ftbQuestsBackgroundProgressSave;
    private static volatile Thread serverThread;

    static {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> {
            serverThread = Thread.currentThread();
            refresh();
        });
        // The thread object holds on to the whole server.
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> serverThread = null);
        refresh();
    }

    private SpareWorkFlags() {}

    public static boolean fastSuiteSkipEmptyParallelLookup() {
        return fastSuiteSkipEmptyParallelLookup;
    }

    public static boolean simplySwordsReusePityStack() {
        return simplySwordsReusePityStack;
    }

    public static boolean structureLookupUsesLoadedChunk() {
        return structureLookupUsesLoadedChunk;
    }

    // These four can fail. The flags follow once per tick, and the last saves come after the last tick.

    public static boolean crabbersDelightSkipEmptyTackleBoxSearch() {
        return crabbersDelightSkipEmptyTackleBoxSearch && !ModulePatch.CRABBERS_DELIGHT.failed();
    }

    public static boolean immersiveEngineeringBackgroundVeinSave() {
        return immersiveEngineeringBackgroundVeinSave && !ModulePatch.IMMERSIVE_ENGINEERING.failed();
    }

    public static boolean immersiveEngineeringVeinIndex() {
        return immersiveEngineeringVeinIndex && !ModulePatch.IMMERSIVE_ENGINEERING.failed();
    }

    public static boolean ftbQuestsBackgroundProgressSave() {
        return ftbQuestsBackgroundProgressSave && !ModulePatch.FTB_QUESTS.failed();
    }

    /** True on the thread that runs the server ticks, known from the first tick on. */
    public static boolean onServerThread() {
        return Thread.currentThread() == serverThread;
    }

    /** Copies the current config values. Safe to call before the config is loaded. */
    public static void refresh() {
        try {
            fastSuiteSkipEmptyParallelLookup = ModulePatch.FAST_SUITE.enabled();
            simplySwordsReusePityStack = ModulePatch.PITY_LOOT.enabled();
            structureLookupUsesLoadedChunk = ModulePatch.STRUCTURES.enabled();
            crabbersDelightSkipEmptyTackleBoxSearch = ModulePatch.CRABBERS_DELIGHT.enabled();
            immersiveEngineeringBackgroundVeinSave = ModulePatch.IMMERSIVE_ENGINEERING.enabled() && ArcadiaConfig.SPARE_WORK.immersiveEngineeringBackgroundVeinSave.get();
            immersiveEngineeringVeinIndex = ModulePatch.IMMERSIVE_ENGINEERING.enabled() && ArcadiaConfig.SPARE_WORK.immersiveEngineeringVeinIndex.get();
            ftbQuestsBackgroundProgressSave = ModulePatch.FTB_QUESTS.enabled();
        } catch (IllegalStateException | NullPointerException configNotLoaded) {
            fastSuiteSkipEmptyParallelLookup = false;
            simplySwordsReusePityStack = false;
            structureLookupUsesLoadedChunk = false;
            crabbersDelightSkipEmptyTackleBoxSearch = false;
            immersiveEngineeringBackgroundVeinSave = false;
            immersiveEngineeringVeinIndex = false;
            ftbQuestsBackgroundProgressSave = false;
        }
    }
}
