package com.teamarcadia.arcadiatweaks.neoforge.mixin.sparework;

import blusunrize.immersiveengineering.common.IESaveData;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.ArcadiaVeinSave;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Mixin;

import java.io.File;

/**
 * Immersive Engineering does not override the save of its world data: this adds the override. The inherited
 * one builds a tag tree for every vein of the world on the server thread, then copies it.
 *
 * @author vyrriox
 */
@Mixin(IESaveData.class)
public abstract class VeinDataBackgroundSaveMixin extends SavedData {

    @Override
    public void save(File file, HolderLookup.Provider registries) {
        if (!ArcadiaVeinSave.save((IESaveData) (Object) this, file)) {
            super.save(file, registries);
        }
    }
}
