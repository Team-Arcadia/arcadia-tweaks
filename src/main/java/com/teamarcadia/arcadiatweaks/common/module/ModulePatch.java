package com.teamarcadia.arcadiatweaks.common.module;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The mixins that stand or fall together because they rely on the code of the same mod. The Mixin plugins fill
 * this in while the game starts, before any config is read; the modules and the admin menu read it.
 *
 * <p>{@link #fail} is the circuit breaker. It costs nothing where nothing breaks: the modules fold
 * {@link #enabled()} into the flags they already refresh once per tick, and only code that can throw and can
 * hand the call back to the original mod calls {@code fail}.
 *
 * @author vyrriox
 */
public enum ModulePatch {
    ENTITY_MOVE_GUARD("moveguard", "Minecraft", () -> ArcadiaConfig.ENTITY_MOVE_GUARD_ENABLED.get()),
    CLIENT_CHUNK_GUARD("chunkguard", "Minecraft", () -> ArcadiaConfig.CLIENT_BLOCK_ENTITY_THREAD_GUARD.get()),
    BOTANY("botany", "Botany Pots", () -> ArcadiaConfig.MODULE_BOTANY_ENABLED.get(), "botanypots"),
    REFINED_STORAGE("refinedstorage", "Refined Storage", () -> ArcadiaConfig.MODULE_REFINED_STORAGE_ENABLED.get(), "refinedstorage"),
    MEKANISM("mekanism", "Mekanism", () -> ArcadiaConfig.MODULE_MEKANISM_ENABLED.get(), "mekanism"),
    MEKANISM_CLIENT("mekanism-client", "Mekanism", () -> ArcadiaConfig.MODULE_MEKANISM_ENABLED.get(), "mekanism"),
    WAYSTONES("waystones", "Waystones", () -> ArcadiaConfig.MODULE_WAYSTONES_ENABLED.get(), "waystones", "ftbteams"),
    COSMETIC("cosmetic", "CosmeticWeapons / CosmeticArmours", () -> ArcadiaConfig.MODULE_COSMETIC_ENABLED.get()),
    ACCESSORIES("accessories", "Accessories", () -> ArcadiaConfig.MODULE_ACCESSORIES_ENABLED.get(), "accessories"),
    RUNIC_FORGE("runicforge", "Simply Swords", () -> ArcadiaConfig.RUNIC_FORGE_LOCK_ENABLED.get(), "simplyswords"),
    GLOAM_PURGE("gloampurge", "Simply Swords", () -> ArcadiaConfig.GLOAM_PURGE_DEFERRED_DISCARD.get(), "simplyswords"),
    COPYCATS("copycats", "Copycats+", () -> ArcadiaConfig.COPYCATS_KEEP_MATERIALS_ON_REMOVE.get(), "copycats"),
    MACAWS_DOORS("macawsdoors", "Macaw's Doors", () -> ArcadiaConfig.MACAWS_GARAGE_DOOR_GUARD.get(), "mcwdoors"),
    IRONS_SPELLS("ironsspells", "Iron's Spells", () -> ArcadiaConfig.IRONS_SPELLS_BLANK_SCROLL_GUARD.get(), "irons_spellbooks"),
    BOTANIA("botania", "Botania Revived", () -> ArcadiaConfig.MODULE_BOTANIA_ENABLED.get(), "botania"),
    BOTANIA_TIARA("botania-tiara", "Botania Revived or Curios", () -> ArcadiaConfig.MODULE_BOTANIA_ENABLED.get(), "botania", "curios"),
    BOTANIA_CORPOREA("botania-corporea", "Botania Revived", () -> ArcadiaConfig.MODULE_BOTANIA_ENABLED.get(), "botania"),
    BOTANIA_FLOWERS("botania-flowers", "Botania Revived", () -> ArcadiaConfig.MODULE_BOTANIA_ENABLED.get(), "botania"),
    FAST_SUITE("fastsuite", "FastSuite", () -> spareWork(ArcadiaConfig.SPARE_WORK.fastSuiteSkipEmptyParallelLookup), "fastsuite"),
    PITY_LOOT("pityloot", "Simply Swords", () -> spareWork(ArcadiaConfig.SPARE_WORK.simplySwordsReusePityStack), "simplyswords"),
    STRUCTURES("structures", "Minecraft", () -> spareWork(ArcadiaConfig.SPARE_WORK.structureLookupUsesLoadedChunk)),
    CRABBERS_DELIGHT("crabbersdelight", "Crabber's Delight", () -> spareWork(ArcadiaConfig.SPARE_WORK.crabbersDelightSkipEmptyTackleBoxSearch), "crabbersdelight"),
    IMMERSIVE_ENGINEERING("immersiveengineering", "Immersive Engineering", () -> spareWork(ArcadiaConfig.SPARE_WORK.immersiveEngineeringBackgroundVeinSave)
            || spareWork(ArcadiaConfig.SPARE_WORK.immersiveEngineeringVeinIndex), "immersiveengineering"),
    FTB_QUESTS("ftbquests", "FTB Quests", () -> spareWork(ArcadiaConfig.SPARE_WORK.ftbQuestsBackgroundProgressSave), "ftbquests");

    private final String id;
    private final String target;
    /** Only ever a lambda: naming a config value directly would load the config while Mixin starts. */
    private final BooleanSupplier config;
    private final List<String> modIds;

    /** Null until the plugin has checked the mod, and for good when its mixins are for the other side or not in this jar. */
    private volatile PatchState checked;
    private volatile boolean failed;

    /** @param modIds mods that must all be installed; none when the patch is on the game itself */
    ModulePatch(String id, String target, BooleanSupplier config, String... modIds) {
        this.id = id;
        this.target = target;
        this.config = config;
        this.modIds = List.of(modIds);
    }

    public String id() {
        return id;
    }

    public List<String> modIds() {
        return modIds;
    }

    public void modAbsent() {
        checked = PatchState.MOD_ABSENT;
    }

    public void recognized() {
        checked = PatchState.ACTIVE;
    }

    /** The code of the mod is not the one this patch was written for. Says so once, whatever the number of mixins. */
    public synchronized void unrecognized(List<String> problems) {
        if (checked == PatchState.UNRECOGNIZED) {
            return;
        }
        checked = PatchState.UNRECOGNIZED;
        ArcadiaTweaks.LOGGER.warn("[{}] Turned off: the code of {} is not the one this patch was written for, it runs unchanged. Different: {}",
                id, target, String.join(", ", problems));
    }

    /** Turns the patch off until the next start and says so once, with the cause. */
    public synchronized void fail(String step, Throwable cause) {
        if (failed) {
            return;
        }
        failed = true;
        ArcadiaTweaks.LOGGER.error("[{}] Turned off until the next restart: {} failed, {} runs its own code again.",
                id, step, target, cause);
    }

    public boolean failed() {
        return failed;
    }

    /** True when the mixins are in the running classes, even if the config or an error keeps them idle. */
    public boolean inPlace() {
        return checked == PatchState.ACTIVE;
    }

    /** In place, nothing has failed, and the config wants it. Throws like any config read before the config is loaded. */
    public boolean enabled() {
        return inPlace() && !failed && config.getAsBoolean();
    }

    public PatchState state() {
        if (failed) {
            return PatchState.FAILED;
        }
        if (checked == null) {
            return PatchState.UNUSED;
        }
        return checked == PatchState.ACTIVE && !config.getAsBoolean() ? PatchState.DISABLED : checked;
    }

    /** Test support: forgets a failure a test caused on purpose. */
    public void resetFailure() {
        failed = false;
    }

    private static boolean spareWork(ModConfigSpec.BooleanValue strategy) {
        return ArcadiaConfig.MODULE_SPARE_WORK_ENABLED.get() && strategy.get();
    }
}
