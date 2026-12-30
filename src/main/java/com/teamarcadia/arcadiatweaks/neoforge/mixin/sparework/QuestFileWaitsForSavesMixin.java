package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaQuestProgressSave;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A reload reads the progress files back and a stop is their last save: both wait for the files in the queue.
 *
 * @author vyrriox
 */
@Mixin(ServerQuestFile.class)
public abstract class QuestFileWaitsForSavesMixin {

    @Inject(method = "load(ZZ)V", at = @At("HEAD"), require = 0)
    private void arcadia$waitBeforeReload(boolean quests, boolean progression, CallbackInfo ci) {
        ArcadiaQuestProgressSave.waitForWrites();
    }

    @Inject(method = "saveNow", at = @At("HEAD"), require = 0)
    private void arcadia$saveRefusedFilesAgain(CallbackInfo ci) {
        ArcadiaQuestProgressSave.markFailedTeams();
    }

    @Inject(
            method = "unload",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbquests/quest/ServerQuestFile;saveNow()V", shift = At.Shift.AFTER),
            require = 0
    )
    private void arcadia$finishBeforeUnload(CallbackInfo ci) {
        ArcadiaQuestProgressSave.finish();
    }
}
