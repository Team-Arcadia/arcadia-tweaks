package com.teamarcadia.arcadiatweaks.common.modules.refinedstorage;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Config switches read on very hot Refined Storage paths (component lookup on every node work
 * cycle, log call sites in tickers), copied into plain fields once per server tick.
 *
 * Reading a {@code ModConfigSpec} value costs several checks and an unboxing, which is about as
 * much as the hash lookup S2 saves. The admin menu sets config values directly without a reload
 * event, so the copy is refreshed at the start of every server tick: a toggle applies from the
 * next tick. Until the config is loaded every switch reads false, which is the plain RS path.
 *
 * @author vyrriox
 */
public final class RefinedStorageRuntimeFlags {

    private static volatile boolean singleComponentLookup;
    private static volatile boolean quietHotDebugLogs;
    private static volatile boolean autocraftingLiveView;
    private static volatile boolean storageSaveSkipCopy;
    private static volatile Thread serverThread;
    private static volatile boolean importerIdleBackoff;
    private static volatile boolean exporterIdleBackoff;
    private static volatile boolean autocraftingSinkBackoff;
    private static volatile int idleBackoffMaxTicks;
    private static long serverTicks;

    static {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> {
            serverThread = Thread.currentThread();
            serverTicks++;
            refresh();
        });
        // The thread object holds on to the whole server.
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> serverThread = null);
        refresh();
    }

    private RefinedStorageRuntimeFlags() {}

    public static boolean singleComponentLookup() {
        return singleComponentLookup;
    }

    public static boolean quietHotDebugLogs() {
        return quietHotDebugLogs;
    }

    public static boolean autocraftingLiveView() {
        return autocraftingLiveView;
    }

    public static boolean storageSaveSkipCopy() {
        return storageSaveSkipCopy;
    }

    public static boolean importerIdleBackoff() {
        return importerIdleBackoff;
    }

    public static boolean exporterIdleBackoff() {
        return exporterIdleBackoff;
    }

    public static boolean autocraftingSinkBackoff() {
        return autocraftingSinkBackoff;
    }

    public static int idleBackoffMaxTicks() {
        return idleBackoffMaxTicks;
    }

    /** Server ticks counted since the mod loaded (server thread). */
    public static long serverTicks() {
        return serverTicks;
    }

    /** True on the thread that runs the server ticks, known from the first tick on. */
    public static boolean onServerThread() {
        return Thread.currentThread() == serverThread;
    }

    /** Copies the current config values. Safe to call before the config is loaded. */
    public static void refresh() {
        try {
            final boolean module = ModulePatch.REFINED_STORAGE.enabled();
            singleComponentLookup = module && ArcadiaConfig.REFINED_STORAGE.singleComponentLookup.get();
            quietHotDebugLogs = module && ArcadiaConfig.REFINED_STORAGE.quietHotDebugLogs.get();
            autocraftingLiveView = module && ArcadiaConfig.REFINED_STORAGE.autocraftingLiveView.get();
            storageSaveSkipCopy = module && ModulePatch.REFINED_STORAGE_SKIP_COPY.enabled();
            importerIdleBackoff = module && ArcadiaConfig.REFINED_STORAGE.importerIdleBackoff.get();
            exporterIdleBackoff = module && ArcadiaConfig.REFINED_STORAGE.exporterIdleBackoff.get();
            autocraftingSinkBackoff = module && ArcadiaConfig.REFINED_STORAGE.autocraftingSinkBackoff.get();
            idleBackoffMaxTicks = ArcadiaConfig.REFINED_STORAGE.idleBackoffMaxTicks.get();
        } catch (IllegalStateException | NullPointerException configNotLoaded) {
            singleComponentLookup = false;
            quietHotDebugLogs = false;
            autocraftingLiveView = false;
            storageSaveSkipCopy = false;
            importerIdleBackoff = false;
            exporterIdleBackoff = false;
            autocraftingSinkBackoff = false;
        }
    }
}
