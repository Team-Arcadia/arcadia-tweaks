package com.teamarcadia.arcadiatweaks.neoforge.mixin.macawsdoors;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;

/**
 * Applies the Macaw's Doors guard only on the build it was written for: the guard reads a local variable of
 * {@code GarageDoor.toggleDoor}, so that method is pinned to its bytecode (Macaw's Doors 1.1.5). Any other build
 * keeps its own behaviour, with one warning. Macaw's Doors not being installed is not worth a warning.
 *
 * @author vyrriox
 */
public final class MacawsDoorsMixinPlugin extends ArcadiaMixinPlugin {

    public static final String GARAGE_DOOR = "com.mcwdoors.kikoz.objects.GarageDoor";
    public static final String TOGGLE_DOOR = "toggleDoor";
    public static final String TOGGLE_DOOR_DESC = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ZLnet/minecraft/core/Direction;)V";
    public static final String TOGGLE_DOOR_FINGERPRINT = "65036a39722af24d7dec74ac3484a4f6c6343317f0e0a41d04a7b5375106d25e";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return mixin.equals("GarageDoorRefusedWriteMixin") ? ModulePatch.MACAWS_DOORS : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return TOGGLE_DOOR_FINGERPRINT.equals(
                ArcadiaMixinTargetInspector.methodFingerprint(GARAGE_DOOR, TOGGLE_DOOR, TOGGLE_DOOR_DESC))
                ? List.of() : List.of("GarageDoor.toggleDoor");
    }
}
