package com.teamarcadia.arcadiatweaks.neoforge.mixin;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;

import java.util.List;
import java.util.stream.Stream;

/**
 * The two guards on the game itself. They protect a server and a client, so they never stop one from starting:
 * when the game's methods change they are left out like any other patch.
 *
 * @author vyrriox
 */
public final class GuardMixinPlugin extends ArcadiaMixinPlugin {

    private static final String ENTITY = "net.minecraft.world.entity.Entity";
    private static final String LEVEL_CHUNK = "net.minecraft.world.level.chunk.LevelChunk";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return switch (mixin) {
            case "EntityMoveGuardMixin" -> ModulePatch.ENTITY_MOVE_GUARD;
            case "LevelChunkThreadGuardMixin" -> ModulePatch.CLIENT_CHUNK_GUARD;
            default -> null;
        };
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        if (patch == ModulePatch.ENTITY_MOVE_GUARD) {
            return missing(ENTITY, "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V");
        }
        return missing(LEVEL_CHUNK,
                "getBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/chunk/LevelChunk$EntityCreationType;)"
                        + "Lnet/minecraft/world/level/block/entity/BlockEntity;",
                "setBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
                "removeBlockEntity(Lnet/minecraft/core/BlockPos;)V");
    }

    private static List<String> missing(String owner, String... methods) {
        return Stream.of(methods)
                .filter(method -> !ArcadiaMixinTargetInspector.hasMethod(owner,
                        method.substring(0, method.indexOf('(')), method.substring(method.indexOf('('))))
                .toList();
    }
}
