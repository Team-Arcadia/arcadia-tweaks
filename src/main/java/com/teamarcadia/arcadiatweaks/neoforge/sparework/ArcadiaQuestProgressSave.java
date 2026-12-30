package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.modules.sparework.SpareWorkFlags;
import dev.ftb.mods.ftblibrary.snbt.SNBT;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.IOUtilities;

import java.nio.file.Path;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Writes the FTB Quests progress files of the teams one after the other on an IO thread. The tag is built on
 * the server thread by FTB Quests and shares nothing with the team, so only text and disk work moves.
 *
 * <p>Whoever reads the files, changes how they are written, or stops the server waits for the queue first.</p>
 *
 * @author vyrriox
 */
public final class ArcadiaQuestProgressSave {

    private static final Queue<TeamData> NOT_WRITTEN = new ConcurrentLinkedQueue<>();
    private static volatile CompletableFuture<Void> lastWrite = CompletableFuture.completedFuture(null);
    private static volatile boolean failed;

    private ArcadiaQuestProgressSave() {}

    /** @return false when the original write must run now */
    public static boolean queue(TeamData team, Path path, CompoundTag progress) {
        if (failed || !SpareWorkFlags.ftbQuestsBackgroundProgressSave() || !SpareWorkFlags.onServerThread()
                || SNBT.shouldSortKeysOnWrite() || !SpareWorkPatchAudit.ftbQuestsApplied()) {
            // The original write must not be overtaken by an older one still in the queue.
            waitForWrites();
            return false;
        }
        lastWrite = lastWrite.thenRunAsync(() -> write(team, path, progress), Util.ioPool());
        // "save-all flush" and a stopping server wait for NeoForge's worker: they now wait for this file too.
        IOUtilities.withIOWorker(lastWrite::join);
        SpareWorkCounters.questFilesQueued++;
        return true;
    }

    private static void write(TeamData team, Path path, CompoundTag progress) {
        Throwable cause = null;
        try {
            if (SNBT.write(path, progress)) {
                return;
            }
        } catch (Throwable t) {
            cause = t;
        }
        NOT_WRITTEN.add(team);
        failed = true;
        ArcadiaTweaks.LOGGER.error("[sparework] FTB Quests progress {} could not be written in the background. It will be saved again, "
                + "and every save until the restart uses the original code", path.getFileName(), cause);
    }

    /** Server thread. Returns at once when nothing is waiting. */
    public static void waitForWrites() {
        lastWrite.join();
    }

    /** Teams whose file was refused are marked as changed again, for the save that is about to run. */
    public static void markFailedTeams() {
        for (TeamData team = NOT_WRITTEN.poll(); team != null; team = NOT_WRITTEN.poll()) {
            team.markDirty();
        }
    }

    /** Last chance before the quest file or the server goes away: the files that failed are written here and now. */
    public static void finish() {
        waitForWrites();
        for (TeamData team = NOT_WRITTEN.poll(); team != null; team = NOT_WRITTEN.poll()) {
            team.markDirty();
            team.saveIfChanged();
        }
    }

    public static boolean hasFailed() {
        return failed;
    }
}
