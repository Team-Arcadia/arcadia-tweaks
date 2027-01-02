package com.teamarcadia.arcadiatweaks.neoforge.mixin.simplyswords;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Simply Swords, bug #328: {@code GloamStainManager.purgeOrphans} walks {@code ServerLevel.getAllEntities()}
 * and discards orphan gloam stain visuals inside that walk. Discarding removes the entity from the level's
 * entity index, the {@code Int2ObjectLinkedOpenHashMap} the walk is reading; once enough entries go, the map
 * shrinks and the iterator reads past the new table ({@code ArrayIndexOutOfBoundsException}), which crashes
 * the server. Server1 crashed this way on a dungeon teleport: the player's chunks stayed loaded but stopped
 * ticking, so their stains were not removed by their own tick and the purge removed them all at once.
 *
 * <p>The discards are collected during the walk and applied once it is over. The same entities are removed,
 * in the same tick.</p>
 *
 * @author vyrriox
 */
@Mixin(targets = "net.sweenus.simplyswords.world.GloamStainManager")
public abstract class GloamStainPurgeMixin {

    @Redirect(method = "purgeOrphans",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;discard()V"))
    private static void arcadia$deferDiscard(Entity entity, @Share("pendingDiscards") LocalRef<List<Entity>> pending) {
        if (!ArcadiaConfig.GLOAM_PURGE_DEFERRED_DISCARD.get()) {
            entity.discard();
            return;
        }
        if (pending.get() == null) {
            pending.set(new ArrayList<>());
        }
        pending.get().add(entity);
    }

    @Inject(method = "purgeOrphans", at = @At("RETURN"))
    private static void arcadia$discardPending(ServerLevel level, Set<UUID> keep, CallbackInfo ci,
                                               @Share("pendingDiscards") LocalRef<List<Entity>> pending) {
        if (pending.get() != null) {
            pending.get().forEach(Entity::discard);
        }
    }
}
