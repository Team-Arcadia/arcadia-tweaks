package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import net.minecraft.core.HolderLookup;

import java.io.File;
import java.lang.reflect.Method;

/**
 * Startup check of the spare work patches: loads each target class (which is when Mixin patches it, so a
 * broken patch shows at startup instead of in the middle of a game) and looks for the handler the patch added.
 * False for a mod that is not installed.
 *
 * @author vyrriox
 */
public final class SpareWorkPatchAudit {

    private SpareWorkPatchAudit() {}

    public static boolean fastSuiteApplied() {
        return hasMethodNamed("dev.shadowsoffire.fastsuite.CachedRecipeList", "arcadia$skipEmptyParallelLookup")
                && hasMethodNamed("dev.shadowsoffire.fastsuite.CachedRecipeList", "arcadia$skipEmptyParallelList");
    }

    public static boolean simplySwordsApplied() {
        return hasMethodNamed("net.sweenus.simplyswords.loot.PityLootContext", "arcadia$reusableStack");
    }

    public static boolean structuresApplied() {
        return hasMethodNamed("net.minecraft.world.level.StructureManager", "arcadia$useLoadedChunk");
    }

    public static boolean crabbersDelightApplied() {
        return hasMethodNamed("alabaster.crabbersdelight.common.utils.TackleBoxProximity", "arcadia$skipEmptySearch");
    }

    public static boolean veinSaveApplied() {
        try {
            final Class<?> saveData = Class.forName("blusunrize.immersiveengineering.common.IESaveData", false, SpareWorkPatchAudit.class.getClassLoader());
            saveData.getDeclaredMethod("save", File.class, HolderLookup.Provider.class);
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError e) {
            return false;
        }
    }

    public static boolean veinIndexApplied() {
        final String handler = "blusunrize.immersiveengineering.api.excavator.ExcavatorHandler";
        return hasMethodNamed(handler, "arcadia$veinsAroundColumn") && hasMethodNamed(handler, "arcadia$veinsAroundNewVein");
    }

    /** All or nothing: a write in the background is only safe when every reader waits for it. */
    public static boolean ftbQuestsApplied() {
        return FtbQuests.APPLIED;
    }

    /** Checked once: the answer is asked for each team file, and patched classes never change. */
    private static final class FtbQuests {
        private static final String FILE = "dev.ftb.mods.ftbquests.quest.ServerQuestFile";
        static final boolean APPLIED = hasMethodNamed("dev.ftb.mods.ftbquests.quest.TeamData", "arcadia$writeInBackground")
                && hasMethodNamed(FILE, "arcadia$waitBeforeReload")
                && hasMethodNamed(FILE, "arcadia$saveRefusedFilesAgain")
                && hasMethodNamed(FILE, "arcadia$finishBeforeUnload")
                && hasMethodNamed("dev.ftb.mods.ftblibrary.snbt.SNBT", "arcadia$waitBeforeOrderChange");
    }

    private static boolean hasMethodNamed(String className, String part) {
        try {
            final Class<?> c = Class.forName(className, false, SpareWorkPatchAudit.class.getClassLoader());
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().contains(part)) {
                    return true;
                }
            }
            return false;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
