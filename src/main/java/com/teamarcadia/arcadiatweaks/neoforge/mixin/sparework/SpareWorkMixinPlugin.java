package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Applies a spare work patch only on the code it was proven against. Every patch skips work because of what
 * the original code does, so the mod patches are pinned to the exact bytecode ({@link SpareWorkPins}) and turn
 * themselves off, with one warning, on any other build. A mod that is not installed is skipped silently.
 *
 * @author vyrriox
 */
public final class SpareWorkMixinPlugin extends ArcadiaMixinPlugin {

    private static final String LEVEL_ACCESSOR = "net.minecraft.world.level.LevelAccessor";
    private static final String STRUCTURE_MANAGER = "net.minecraft.world.level.StructureManager";
    private static final String CHUNK_ACCESS = "net.minecraft.world.level.chunk.ChunkAccess";
    private static final String IMPOSTER = "net.minecraft.world.level.chunk.ImposterProtoChunk";
    private static final String LEVEL_CHUNK = "net.minecraft.world.level.chunk.LevelChunk";
    private static final String GET_CHUNK_DESC = "(IILnet/minecraft/world/level/chunk/status/ChunkStatus;)Lnet/minecraft/world/level/chunk/ChunkAccess;";
    private static final String STRUCTURE_DESC = "Lnet/minecraft/world/level/levelgen/structure/Structure;";
    private static final String LONG_SET_DESC = "Lit/unimi/dsi/fastutil/longs/LongSet;";

    private static final String SAVED_DATA = "net.minecraft.world.level.saveddata.SavedData";
    private static final String IE_SAVE_DATA = "blusunrize.immersiveengineering.common.IESaveData";
    private static final String SAVE_TO_FILE_DESC = "(Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return switch (mixin) {
            case "CachedRecipeListEmptyParallelMixin" -> ModulePatch.FAST_SUITE;
            case "PityLootContextReuseMixin" -> ModulePatch.PITY_LOOT;
            case "VeinDataBackgroundSaveMixin", "VeinSearchIndexMixin" -> ModulePatch.IMMERSIVE_ENGINEERING;
            case "QuestProgressBackgroundSaveMixin", "QuestFileWaitsForSavesMixin", "SnbtKeyOrderWaitsForSavesMixin" ->
                    ModulePatch.FTB_QUESTS;
            case "TackleBoxProximitySkipMixin", "ChunkAccessPendingAccessor" -> ModulePatch.CRABBERS_DELIGHT;
            case "StructureManagerLoadedChunkMixin" -> ModulePatch.STRUCTURES;
            default -> null;
        };
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return switch (patch.id()) {
            case "fastsuite" -> SpareWorkPins.mismatches(SpareWorkPins.FASTSUITE);
            case "pityloot" -> SpareWorkPins.mismatches(SpareWorkPins.SIMPLY_SWORDS);
            case "immersiveengineering" -> veinProblems();
            case "ftbquests" -> SpareWorkPins.mismatches(SpareWorkPins.QUEST_PROGRESS);
            case "crabbersdelight" -> pendingFieldPresent()
                    ? SpareWorkPins.mismatches(SpareWorkPins.CRABBERS_DELIGHT)
                    : List.of("ChunkAccess.pendingBlockEntities (missing)");
            case "structures" -> structureLookupsCompatible()
                    ? List.of()
                    : List.of("StructureManager or ImposterProtoChunk structure methods");
            default -> List.of("unknown spare work patch");
        };
    }

    private static List<String> veinProblems() {
        final List<String> problems = new ArrayList<>(SpareWorkPins.mismatches(SpareWorkPins.VEIN_SAVE));
        problems.addAll(SpareWorkPins.mismatches(SpareWorkPins.VEIN_SEARCH));
        if (!inheritedSaveUsesTheWorker()) {
            problems.add("SavedData.save does not write on NeoForge's IO worker, or IESaveData has its own save");
        }
        return problems;
    }

    /** The game is compared by shape, not by fingerprint: NeoForge builds do not compile it to the same bytes. */
    private static boolean inheritedSaveUsesTheWorker() {
        return ArcadiaMixinTargetInspector.hasMethodCall(SAVED_DATA, "save", SAVE_TO_FILE_DESC,
                "net.neoforged.neoforge.common.IOUtilities", "withIOWorker", "(Ljava/lang/Runnable;)V")
                && !ArcadiaMixinTargetInspector.hasMethod(IE_SAVE_DATA, "save", SAVE_TO_FILE_DESC);
    }

    private static boolean pendingFieldPresent() {
        return ArcadiaMixinTargetInspector.hasField(CHUNK_ACCESS, "pendingBlockEntities", "Ljava/util/Map;");
    }

    /**
     * Vanilla's five lookups go through the chunk call the patch wraps, and {@code ImposterProtoChunk} still
     * answers the structure methods they use from the chunk it wraps.
     */
    public static boolean structureLookupsCompatible() {
        return getsChunk("startsForStructure", "(Lnet/minecraft/world/level/ChunkPos;Ljava/util/function/Predicate;)Ljava/util/List;")
                && getsChunk("startsForStructure", "(Lnet/minecraft/core/SectionPos;" + STRUCTURE_DESC + ")Ljava/util/List;")
                && getsChunk("fillStartsForStructure", "(" + STRUCTURE_DESC + LONG_SET_DESC + "Ljava/util/function/Consumer;)V")
                && getsChunk("hasAnyStructureAt", "(Lnet/minecraft/core/BlockPos;)Z")
                && getsChunk("getAllStructuresAt", "(Lnet/minecraft/core/BlockPos;)Ljava/util/Map;")
                && imposterDelegates("getStartForStructure", "(" + STRUCTURE_DESC + ")Lnet/minecraft/world/level/levelgen/structure/StructureStart;")
                && imposterDelegates("getReferencesForStructure", "(" + STRUCTURE_DESC + ")" + LONG_SET_DESC)
                && imposterDelegates("getAllReferences", "()Ljava/util/Map;");
    }

    private static boolean getsChunk(String method, String descriptor) {
        return ArcadiaMixinTargetInspector.hasMethodCall(STRUCTURE_MANAGER, method, descriptor, LEVEL_ACCESSOR, "getChunk", GET_CHUNK_DESC);
    }

    private static boolean imposterDelegates(String method, String descriptor) {
        return ArcadiaMixinTargetInspector.hasMethodCall(IMPOSTER, method, descriptor, LEVEL_CHUNK, method, descriptor);
    }
}
