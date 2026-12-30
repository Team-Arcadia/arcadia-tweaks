package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinIndex;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

/**
 * The two searches that read the whole vein list only get the veins near the position. Their conditions,
 * their random draws and their sums stay in Immersive Engineering's code.
 *
 * @author vyrriox
 */
@Mixin(ExcavatorHandler.class)
public abstract class VeinSearchIndexMixin {

    /** The drawn radius is 12 to 43: a vein whose centre is farther than that and than its own radius cannot cross. */
    private static final int ARCADIA$LARGEST_DRAWN_RADIUS = 43;

    @SuppressWarnings("unchecked")
    @WrapOperation(
            method = "getMineralWorldInfo(Lnet/minecraft/world/level/Level;Lnet/minecraft/server/level/ColumnPos;)Lblusunrize/immersiveengineering/api/excavator/MineralWorldInfo;",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Multimap;get(Ljava/lang/Object;)Ljava/util/Collection;"),
            require = 0
    )
    private static Collection<MineralVein> arcadia$veinsAroundColumn(
            Multimap<?, ?> veins, Object dimension, Operation<Collection<MineralVein>> original, @Local(argsOnly = true) ColumnPos position
    ) {
        return ArcadiaVeinIndex.near((ResourceKey<Level>) dimension, original.call(veins, dimension), position, 0);
    }

    @SuppressWarnings("unchecked")
    @WrapOperation(
            method = "generatePotentialVein",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Multimap;get(Ljava/lang/Object;)Ljava/util/Collection;"),
            require = 0
    )
    private static Collection<MineralVein> arcadia$veinsAroundNewVein(
            Multimap<?, ?> veins, Object dimension, Operation<Collection<MineralVein>> original, @Local(ordinal = 0) ColumnPos position
    ) {
        return ArcadiaVeinIndex.near((ResourceKey<Level>) dimension, original.call(veins, dimension), position, ARCADIA$LARGEST_DRAWN_RADIUS);
    }
}
