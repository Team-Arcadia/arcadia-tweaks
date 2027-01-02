package com.teamarcadia.arcadiatweaks.neoforge.mixin.waystones;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.ArrayList;
import java.util.List;

public final class WaystonesMixinPlugin extends ArcadiaMixinPlugin {

    private static final String INDEX_MANAGER = "net.blay09.mods.waystones.core.WaystoneIndexManager";
    private static final String WAYSTONE = "net.blay09.mods.waystones.api.Waystone";
    private static final String WAYSTONE_MANAGER = "net.blay09.mods.waystones.core.WaystoneManagerImpl";
    private static final String FTB_TEAMS_API = "dev.ftb.mods.ftbteams.api.FTBTeamsAPI";
    private static final String FTB_TEAMS_API_INSTANCE = "dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API";
    private static final String FTB_TEAM_MANAGER = "dev.ftb.mods.ftbteams.api.TeamManager";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return mixin.equals("WaystoneIndexManagerMixin") ? ModulePatch.WAYSTONES : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        final List<String> problems = new ArrayList<>();
        if (!ArcadiaMixinTargetInspector.hasMethod(INDEX_MANAGER, "getTeamTargets",
                "(Lnet/minecraft/server/level/ServerPlayer;)Ljava/util/Collection;")) {
            problems.add("WaystoneIndexManager.getTeamTargets");
        }
        if (!waystonesApiCompatible()) {
            problems.add("Waystones API");
        }
        if (!ftbTeamsApiCompatible()) {
            problems.add("FTB Teams API");
        }
        return problems;
    }

    private static boolean waystonesApiCompatible() {
        return ArcadiaMixinTargetInspector.hasMethod(WAYSTONE_MANAGER, "get",
                "(Lnet/minecraft/server/MinecraftServer;)Lnet/blay09/mods/waystones/core/WaystoneManagerImpl;")
                && ArcadiaMixinTargetInspector.hasMethod(WAYSTONE_MANAGER, "getWaystones", "()Ljava/util/stream/Stream;")
                && ArcadiaMixinTargetInspector.hasMethod(WAYSTONE, "getOwnerUid", "()Ljava/util/UUID;")
                && ArcadiaMixinTargetInspector.hasMethod(WAYSTONE, "getVisibility",
                "()Lnet/blay09/mods/waystones/api/WaystoneVisibility;");
    }

    private static boolean ftbTeamsApiCompatible() {
        return ArcadiaMixinTargetInspector.hasMethod(FTB_TEAMS_API, "api",
                "()Ldev/ftb/mods/ftbteams/api/FTBTeamsAPI$API;")
                && ArcadiaMixinTargetInspector.hasMethod(FTB_TEAMS_API_INSTANCE, "isManagerLoaded", "()Z")
                && ArcadiaMixinTargetInspector.hasMethod(FTB_TEAMS_API_INSTANCE, "getManager",
                "()Ldev/ftb/mods/ftbteams/api/TeamManager;")
                && ArcadiaMixinTargetInspector.hasMethod(FTB_TEAM_MANAGER, "arePlayersInSameTeam",
                "(Ljava/util/UUID;Ljava/util/UUID;)Z");
    }
}
