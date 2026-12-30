package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.file.Path;

/** @author vyrriox */
@Mixin(TeamData.class)
public abstract class QuestProgressBackgroundSaveMixin {

    @WrapOperation(
            method = "saveIfChanged",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/snbt/SNBT;write(Ljava/nio/file/Path;Lnet/minecraft/nbt/CompoundTag;)Z"),
            require = 0
    )
    private boolean arcadia$writeInBackground(Path path, CompoundTag progress, Operation<Boolean> original) {
        return ArcadiaQuestProgressSave.queue((TeamData) (Object) this, path, progress) || original.call(path, progress);
    }
}
