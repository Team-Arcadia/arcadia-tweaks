package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import dev.ftb.mods.ftblibrary.snbt.SNBT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The order of the keys is one static switch for every file being written: a progress file in the queue is
 * finished before it changes. Only happens when quests or translations were edited.
 *
 * @author vyrriox
 */
@Mixin(SNBT.class)
public abstract class SnbtKeyOrderWaitsForSavesMixin {

    @Inject(method = "setShouldSortKeysOnWrite", at = @At("HEAD"), require = 0)
    private static void arcadia$waitBeforeOrderChange(boolean sorted, CallbackInfoReturnable<Boolean> cir) {
        ArcadiaQuestProgressSave.waitForWrites();
    }
}
