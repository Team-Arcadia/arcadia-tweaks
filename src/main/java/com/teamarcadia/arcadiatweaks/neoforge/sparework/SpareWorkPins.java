package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.ArrayList;
import java.util.List;

/**
 * Bytecode the spare work patches are proven against: FastSuite 6.0.7, Simply Swords 1.70.2, Crabber's
 * Delight 1.3.1, Immersive Engineering 12.4.2-194, FTB Quests 2101.1.42 and FTB Library 2101.1.41. Any difference (an update, another build) turns the matching patch off.
 *
 * <p>Regenerate with {@code SpareWorkPinsTest} after re-verifying the proof on a new build.</p>
 *
 * @author vyrriox
 */
public final class SpareWorkPins {

    public record Pin(String className, String method, String descriptor, String sha256) {
        public String describe() {
            return className + "." + method + descriptor;
        }
    }

    private static final String CACHED_RECIPE_LIST = "dev.shadowsoffire.fastsuite.CachedRecipeList";
    private static final String PITY_CONTEXT = "net.sweenus.simplyswords.loot.PityLootContext";
    private static final String TACKLE_BOX_PROXIMITY = "alabaster.crabbersdelight.common.utils.TackleBoxProximity";
    private static final String RECIPE_INPUT = "Lnet/minecraft/world/item/crafting/RecipeInput;";
    private static final String LEVEL = "Lnet/minecraft/world/level/Level;";

    /** The constructor is the only writer of the list, and these lookups only read it. */
    public static final List<Pin> FASTSUITE = List.of(
            new Pin(CACHED_RECIPE_LIST, "<init>", "(Lnet/minecraft/world/item/crafting/RecipeType;Ljava/util/Collection;)V", "af8e267de36fefe35a2e4fed1fa99111b35e8793a0abb22b0d81efdca928af1b"),
            new Pin(CACHED_RECIPE_LIST, "getRecipeFor", "(" + RECIPE_INPUT + LEVEL + ")Ljava/util/Optional;", "8b90c1aa4093153bfaf4b509e79b2ad0a485f5346ed3f7886284cb1c2ca7b0b0"),
            new Pin(CACHED_RECIPE_LIST, "lambda$getRecipeFor$1", "(" + RECIPE_INPUT + LEVEL + ")Ljava/util/Optional;", "f83d1076bbb6159f1e86aa1bb501e6be089ea676a06ac136f80b9ae51d5d19a7"),
            new Pin(CACHED_RECIPE_LIST, "getRecipesFor", "(" + RECIPE_INPUT + LEVEL + ")Ljava/util/List;", "ba66531e1e94e2f1255fc6e655461b030366be412e2942a3e5caf7112d3c9033"),
            new Pin(CACHED_RECIPE_LIST, "lambda$getRecipesFor$5", "(Ljava/util/function/Predicate;)Ljava/util/List;", "275a62263cc32ff28f1f0e070bbebe282bb091e8f5dd57d9da3d8d475cd7d7ee")
    );

    /** The whole class: a stack in a thread local, removed only when empty. */
    public static final List<Pin> SIMPLY_SWORDS = List.of(
            new Pin(PITY_CONTEXT, "<clinit>", "()V", "27543da7405bd909c1eb298d3e9fa24108e171471dbca5a2c082e8bd70aeaae9"),
            new Pin(PITY_CONTEXT, "capture", "(Lnet/minecraft/resources/ResourceKey;)V", "922c0cdd1ac270e31225f87eb434a9950ae4c9c4152388b692f5bbd848c022ae"),
            new Pin(PITY_CONTEXT, "take", "()Lnet/minecraft/resources/ResourceKey;", "0fc8f45a9608825db5965cc2b8a144c4530301c42bf991aa8d9757ec5f0e2110")
    );

    /** The search: its cube, what it reads, and null when it finds nothing. */
    public static final List<Pin> CRABBERS_DELIGHT = List.of(
            new Pin(TACKLE_BOX_PROXIMITY, "findClosestPlaced",
                    "(Lnet/minecraft/world/entity/player/Player;)Lalabaster/crabbersdelight/common/utils/TackleBoxProximity$TackleBoxAccess;", "3d698b78391fa0004aad5bc4770d8a812b06b8708aaf9f00a070fb2426567e82")
    );

    private static final String VEIN = "blusunrize.immersiveengineering.api.excavator.MineralVein";
    private static final String VEIN_HANDLER = "blusunrize.immersiveengineering.api.excavator.ExcavatorHandler";
    private static final String VEIN_DATA = "blusunrize.immersiveengineering.common.IESaveData";
    private static final String TEAM_DATA = "dev.ftb.mods.ftbquests.quest.TeamData";
    private static final String QUEST_FILE = "dev.ftb.mods.ftbquests.quest.ServerQuestFile";
    private static final String SNBT = "dev.ftb.mods.ftblibrary.snbt.SNBT";
    private static final String TAG = "Lnet/minecraft/nbt/CompoundTag;";
    private static final String REGISTRIES = "Lnet/minecraft/core/HolderLookup$Provider;";
    private static final String COLUMN = "Lnet/minecraft/server/level/ColumnPos;";
    private static final String DIMENSION = "Lnet/minecraft/resources/ResourceKey;";

    /** What the original writes, and when a vein or its depletion marks the data as changed. */
    public static final List<Pin> VEIN_SAVE = List.of(
            new Pin(VEIN_DATA, "save", "(" + TAG + REGISTRIES + ")" + TAG, "74c39c595e0dcfa1edc8f083016b6f4fe926a2036ee032bfb2bd1b08e2a16294"),
            new Pin(VEIN, "writeToNBT", "()" + TAG, "36a6669ea942aab6e9602ad101de05559805d6a81359b78f7a1e096c1aa2f1fd"),
            new Pin(VEIN, "getDepletion", "()I", "bb154f4d189cc07f9e652a7bde65bf9dde032deec76903c465e739448d628a9e"),
            new Pin(VEIN, "deplete", "()V", "16bf6595b58996528ce165f509b521c686868974f8260a8b0663e9fd86c94537"),
            new Pin(VEIN_HANDLER, "getMineralVeinList", "()Lcom/google/common/collect/Multimap;", "9f173761871b9118c4e473354064b109fc529d92566a6fb3813e6e4c8b748766"),
            new Pin(VEIN_HANDLER, "addVein", "(" + DIMENSION + "L" + VEIN.replace('.', '/') + ";)V", "351a8eb4b8ba9c8ee92f0a59d0f6afc7699cfc0a8121c5edace86c22607c1a1d")
    );

    /** Both searches and their distances, and the only place that adds a vein. */
    public static final List<Pin> VEIN_SEARCH = List.of(
            new Pin(VEIN_HANDLER, "getMineralWorldInfo", "(" + LEVEL + COLUMN + ")Lblusunrize/immersiveengineering/api/excavator/MineralWorldInfo;", "fc5801d2dc73db1102027efee7e4f78cca021998367d668f1068cae0de2f27e5"),
            new Pin(VEIN_HANDLER, "generatePotentialVein",
                    "(" + LEVEL + "Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/util/RandomSource;)V", "f51c1119b864edef561c97d010d270db41f0ef8109676d5ad71835cb203da706"),
            new Pin(VEIN_HANDLER, "lambda$generatePotentialVein$5", "(" + COLUMN + "IL" + VEIN.replace('.', '/') + ";)Z", "38c7533bd1db8b032f67109b97920c0cf7dcc0518d847fb641655ba4ed719c56"),
            new Pin(VEIN_HANDLER, "addVein", "(" + DIMENSION + "L" + VEIN.replace('.', '/') + ";)V", "351a8eb4b8ba9c8ee92f0a59d0f6afc7699cfc0a8121c5edace86c22607c1a1d"),
            new Pin(VEIN, "getPos", "()" + COLUMN, "9f26e691671d2f9dfcfa8176e643e22034eededc74a12689667c96c559e92a7d"),
            new Pin(VEIN, "getRadius", "()I", "4e3eda8bcbac429657753699a053cf9b877f960ec633d2d9b4049acb652ead8c")
    );

    /** The save of a team, everything it puts in the tag, and every reader of the files. */
    public static final List<Pin> QUEST_PROGRESS = List.of(
            new Pin(TEAM_DATA, "saveIfChanged", "()V", "e026d60de782498620877cb025fff0f4ddec2d34e2ccba8f0c566471c689de7b"),
            new Pin(TEAM_DATA, "serializeNBT", "()Ldev/ftb/mods/ftblibrary/snbt/SNBTCompoundTag;", "7809d7f861494a1158e7811e23bc1cab6dec20744f18e3295792166a2871e93a"),
            new Pin(TEAM_DATA + "$PerPlayerData", "writeNBT", "()" + TAG, "56661ad9f7b79c01300984de3ce0b76696ef428e9e73995b14d11bd54981b4cb"),
            new Pin(QUEST_FILE, "load", "(ZZ)V", "dde27b588174a494c663a0377ba0178e8740b7a8496475f645700bfd67a89cb0"),
            new Pin(QUEST_FILE, "saveNow", "()V", "ec81e0566341123bed821b129f5e6fdac6a201fa1584efa8a568444e9897a10b"),
            new Pin(QUEST_FILE, "unload", "()V", "74af5ccb39a8c05ad55a8f744121da1e51c3b55b1a835cb4f98140b16fb4cd54"),
            new Pin(SNBT, "write", "(Ljava/nio/file/Path;" + TAG + ")Z", "7d71628db8aeee008fb7b37c239620e5b010bdf9f32bae238d7e2b093f721141"),
            new Pin(SNBT, "writeLines", "(" + TAG + ")Ljava/util/List;", "a1489d0bcd482f29f9d96873a24ffa064551f025fd31612df9da0a27a2b27aab"),
            new Pin(SNBT, "setShouldSortKeysOnWrite", "(Z)Z", "a3286640156aa92526b9d217d278accb4db5bc0507ace982019340aa48684638")
    );

    private SpareWorkPins() {}

    /** Pins whose method is missing or whose fingerprint differs from the expected value. */
    public static List<String> mismatches(List<Pin> pins) {
        final List<String> out = new ArrayList<>();
        for (Pin pin : pins) {
            final String actual = ArcadiaMixinTargetInspector.methodFingerprint(pin.className(), pin.method(), pin.descriptor());
            if (actual == null) {
                out.add(pin.describe() + " (missing)");
            } else if (!actual.equals(pin.sha256())) {
                out.add(pin.describe() + " (" + actual + ")");
            }
        }
        return out;
    }
}
