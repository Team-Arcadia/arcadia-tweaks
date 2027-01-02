package com.teamarcadia.arcadiatweaks.neoforge.mixin.copycats;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;

/**
 * Applies the Copycats+ mixins only when the Copycats+ internals they target are present.
 *
 * @author vyrriox
 */
public final class CopycatsMixinPlugin extends ArcadiaMixinPlugin {

    private static final String MULTI_STATE = "com.copycatsplus.copycats.foundation.copycat.multistate.MultiStateCopycatBlockEntity";
    private static final String STORAGE = "com.copycatsplus.copycats.foundation.copycat.multistate.MaterialItemStorage";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return mixin.equals("MultiStateCopycatKeepMaterialsMixin") ? ModulePatch.COPYCATS : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return ArcadiaMixinTargetInspector.hasMethodCall(MULTI_STATE, "invalidate", "()V", STORAGE, "clear", "()V")
                ? List.of() : List.of("MultiStateCopycatBlockEntity.invalidate");
    }
}
