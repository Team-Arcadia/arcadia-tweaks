package com.teamarcadia.arcadiatweaks.neoforge.mixin.refinedstorage;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.refinedmods.refinedstorage.common.storage.StorageRepositoryImpl;
import com.teamarcadia.arcadiatweaks.common.modules.refinedstorage.RefinedStorageRuntimeFlags;
import com.teamarcadia.arcadiatweaks.neoforge.refinedstorage.ArcadiaStorageSaveCache;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * S5 - No full copy of the RS2 disks at every save.
 *
 * NeoForge copies the whole tag of a saved data before its IO worker writes it, in case a mod put a tag
 * it still changes in there. For the RS2 repository only, the disks that {@link ArcadiaStorageSaveCache}
 * copied when they were encoded are not copied again. The rest of the method is NeoForge's.
 *
 * Needs S3: without a cached disk the plain copy runs. Injection points another mod took over are left
 * alone (require 0), which also gives the plain copy.
 *
 * @author vyrriox
 */
@Mixin(SavedData.class)
public abstract class SavedDataSkipCopyMixin {

    @WrapOperation(method = "save(Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/saveddata/SavedData;save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;"),
            require = 0)
    private CompoundTag arcadia$encodeDisksForFile(
            SavedData savedData, CompoundTag tag, HolderLookup.Provider registries, Operation<CompoundTag> original) {
        if (!(savedData instanceof StorageRepositoryImpl)) {
            return original.call(savedData, tag, registries);
        }
        ArcadiaStorageSaveCache.onFileSaveStart(RefinedStorageRuntimeFlags.storageSaveSkipCopy());
        try {
            return original.call(savedData, tag, registries);
        } finally {
            ArcadiaStorageSaveCache.onFileSaveEnd();
        }
    }

    @WrapOperation(method = "save(Ljava/io/File;Lnet/minecraft/core/HolderLookup$Provider;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;copy()Lnet/minecraft/nbt/CompoundTag;"),
            require = 0)
    private CompoundTag arcadia$copyForWriter(CompoundTag root, Operation<CompoundTag> original) {
        return (Object) this instanceof StorageRepositoryImpl && ArcadiaStorageSaveCache.hasSharedDisks()
                ? ArcadiaStorageSaveCache.copyForWriter(root)
                : original.call(root);
    }
}
