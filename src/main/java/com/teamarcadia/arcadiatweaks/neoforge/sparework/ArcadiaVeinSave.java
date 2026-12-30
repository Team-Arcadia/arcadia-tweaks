package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.shader.ShaderRegistry;
import blusunrize.immersiveengineering.common.IESaveData;
import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.modules.sparework.SpareWorkFlags;
import net.neoforged.neoforge.common.IOUtilities;

import java.io.File;

/**
 * Saves Immersive Engineering's world data with only a copy of the state on the server thread. The encoding
 * joins the compression and the write on NeoForge's IO worker, which a stopping server waits for.
 *
 * @author vyrriox
 */
public final class ArcadiaVeinSave {

    private static volatile boolean failed;

    private ArcadiaVeinSave() {}

    /** @return false when the original save must run, with the data still marked as changed */
    public static boolean save(IESaveData data, File file) {
        if (failed || !SpareWorkFlags.immersiveEngineeringBackgroundVeinSave() || !data.isDirty()) {
            return false;
        }
        final long start = System.nanoTime();
        final ArcadiaVeinSnapshot snapshot;
        try {
            synchronized (ExcavatorHandler.getMineralVeinList()) {
                // Before the copy and under the lock: a vein added right after it marks the data again.
                data.setDirty(false);
                snapshot = ArcadiaVeinSnapshot.capture(ExcavatorHandler.getMineralVeinList(), ShaderRegistry.receivedShaders);
            }
        } catch (RuntimeException | LinkageError e) {
            data.setDirty(true);
            giveUp("copied", e);
            return false;
        }
        if (snapshot == null) {
            data.setDirty(true);
            return false;
        }
        IOUtilities.withIOWorker(() -> write(data, snapshot, file));
        SpareWorkCounters.veinSaves++;
        SpareWorkCounters.veinSaveServerNanos = Math.max(SpareWorkCounters.veinSaveServerNanos, System.nanoTime() - start);
        return true;
    }

    private static void write(IESaveData data, ArcadiaVeinSnapshot snapshot, File file) {
        try {
            IOUtilities.atomicWrite(file.toPath(), snapshot::writeCompressed);
        } catch (Throwable t) {
            // Everything is caught: an exception would also cancel every later save of the IO worker.
            data.setDirty(true);
            giveUp("written", t);
        }
    }

    private static void giveUp(String step, Throwable cause) {
        failed = true;
        ArcadiaTweaks.LOGGER.error("[sparework] Immersive Engineering data could not be {} in the background. The previous file is "
                + "untouched; the next save, and all of them until the restart, use the original code", step, cause);
    }

    public static boolean hasFailed() {
        return failed;
    }
}
