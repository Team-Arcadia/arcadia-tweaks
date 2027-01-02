package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkCounters;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPatchAudit;
import dev.ftb.mods.ftblibrary.snbt.SNBT;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.IOUtilities;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.UUID;

/**
 * The FTB Quests progress save in a running server: same file as the original, never read or left behind while a
 * write is waiting.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QuestProgressGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID;
    private static final ModConfigSpec.BooleanValue FLAG = ArcadiaConfig.SPARE_WORK.ftbQuestsBackgroundProgressSave;

    private QuestProgressGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 20)
    public static void questPatchIsAppliedAndOnByDefault(GameTestHelper helper) {
        helper.assertTrue(SpareWorkPatchAudit.ftbQuestsApplied(), "The five quest hooks should be applied");
        helper.assertTrue(FLAG.get(), "Quest progress save should default to on");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void progressFileIsTheSame(GameTestHelper helper) {
        final TeamData team = team(1);
        for (int quest = 1; quest <= 400; quest++) {
            team.setStarted(quest * 7919L, new Date(1_700_000_000_000L + quest));
            if (quest % 3 == 0) {
                team.setCompleted(quest * 7919L, new Date(1_700_000_500_000L + quest));
            }
        }
        team.setName("Équipe \"test\"\n1");
        final String original = SpareWorkGameTests.with(FLAG, false, () -> saved(team));
        delete(team);
        final long before = SpareWorkCounters.questFilesQueued;
        final String ours = SpareWorkGameTests.with(FLAG, true, () -> saved(team));
        helper.assertTrue(SpareWorkCounters.questFilesQueued == before + 1, "The file should have gone through the queue");
        helper.assertTrue(original.equals(ours) && original.length() > 10_000, "The file should be the same");
        delete(team);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void theLastOfTwoCloseSavesWins(GameTestHelper helper) {
        final TeamData team = team(2);
        for (int save = 1; save <= 30; save++) {
            team.setName("save " + save);
            team.saveIfChanged();
        }
        // What "save-all flush" and a stopping server wait for.
        IOUtilities.waitUntilIOWorkerComplete();
        helper.assertTrue(read(team).contains("save 30"), "The last save should be the one on disk");
        delete(team);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void aReloadReadsWhatWasJustSaved(GameTestHelper helper) {
        final TeamData team = team(3);
        for (int quest = 1; quest <= 3000; quest++) {
            team.setCompleted(quest, new Date(1_700_000_000_000L + quest));
        }
        team.saveIfChanged();
        ServerQuestFile.INSTANCE.load(false, true);
        final TeamData reloaded = ServerQuestFile.INSTANCE.getNullableTeamData(team.getTeamId());
        helper.assertTrue(reloaded != null && reloaded != team, "The reload should have read the team back");
        helper.assertTrue(reloaded.getCompletedTime(3000).isPresent(), "The reload should hold the last save");
        delete(team);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void theKeyOrderNeverChangesDuringAWrite(GameTestHelper helper) {
        final TeamData team = team(4);
        for (int quest = 1; quest <= 3000; quest++) {
            team.setStarted(quest, new Date(1_700_000_000_000L + quest));
        }
        final String original = SpareWorkGameTests.with(FLAG, false, () -> saved(team));
        team.markDirty();
        team.saveIfChanged();
        final boolean previous = SNBT.setShouldSortKeysOnWrite(true);
        try {
            helper.assertTrue(original.equals(read(team)), "The waiting file should be finished before the order changes");
        } finally {
            SNBT.setShouldSortKeysOnWrite(previous);
        }
        delete(team);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void aRefusedProgressFileIsSavedAgain(GameTestHelper helper) {
        final TeamData team = team(5);
        team.setName("before");
        saved(team);
        final Path blocker = file(team).resolveSibling(file(team).getFileName() + ".tmp");
        try {
            Files.createDirectories(blocker);
            team.setName("after");
            team.saveIfChanged();
            ArcadiaQuestProgressSave.waitForWrites();
            helper.assertTrue(ModulePatch.FTB_QUESTS.failed(), "The failure should be known");
            helper.assertTrue(read(team).contains("before"), "The previous file should be intact");
            Files.delete(blocker);
            final long queued = SpareWorkCounters.questFilesQueued;
            // What the unload of the quest file and the end of the server call.
            ArcadiaQuestProgressSave.finish();
            helper.assertTrue(read(team).contains("after"), "The refused file should be written before the server goes away");
            helper.assertTrue(SpareWorkCounters.questFilesQueued == queued, "After a failure the original write runs");
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        } finally {
            VeinDataGameTests.forgetFailure(ModulePatch.FTB_QUESTS);
            delete(team);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Scenes

    private static TeamData team(int number) {
        return new TeamData(new UUID(0xA2CAD1AL, number), ServerQuestFile.INSTANCE);
    }

    private static Path file(TeamData team) {
        return ServerQuestFile.INSTANCE.server.getWorldPath(ServerQuestFile.FTBQUESTS_DATA).resolve(team.getTeamId() + ".snbt");
    }

    private static String saved(TeamData team) {
        team.markDirty();
        team.saveIfChanged();
        ArcadiaQuestProgressSave.waitForWrites();
        return read(team);
    }

    private static String read(TeamData team) {
        try {
            return Files.readString(file(team));
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }

    private static void delete(TeamData team) {
        try {
            Files.deleteIfExists(file(team));
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
    }
}
