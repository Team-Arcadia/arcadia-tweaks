package com.teamarcadia.arcadiatweaks.neoforge.mixin.accessories;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.accessories.AccessoriesContainsSurgery;
import com.teamarcadia.arcadiatweaks.neoforge.accessories.AccessoriesFingerprints;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies the Accessories optimizations only on the exact Accessories build they were proven
 * against (1.1.0-beta.54).
 *
 * @author vyrriox
 */
public final class AccessoriesMixinPlugin extends ArcadiaMixinPlugin {

    static final String EVENT_HANDLER = "io.wispforest.accessories.impl.AccessoriesEventHandler";
    static final String HOLDER = "io.wispforest.accessories.impl.AccessoriesHolderImpl";
    static final String CAPABILITY_IMPL = "io.wispforest.accessories.impl.AccessoriesCapabilityImpl";
    static final String CONTAINER_IMPL = "io.wispforest.accessories.impl.AccessoriesContainerImpl";
    private static final String ANCHOR = "AccessoriesInventoryAnchorMixin";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return ModulePatch.ACCESSORIES;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        final List<String> problems = containsMismatches();
        problems.addAll(tickMismatches());
        return problems.stream().distinct().toList();
    }

    /** C1: the pinned bytecode, and no override of the default {@code isEquipped} chain. */
    public static List<String> containsMismatches() {
        final List<String> mismatches = new ArrayList<>(AccessoriesFingerprints.mismatches(AccessoriesFingerprints.CONTAINS));
        for (String desc : List.of(
                "(Ljava/util/function/Predicate;)Z",
                "(Ljava/util/function/Predicate;Lio/wispforest/accessories/api/EquipmentChecking;)Z",
                "(Lio/wispforest/accessories/api/caching/ItemStackBasedPredicate;Lio/wispforest/accessories/api/EquipmentChecking;)Z")) {
            if (ArcadiaMixinTargetInspector.hasMethod(CAPABILITY_IMPL, "isEquipped", desc)) {
                mismatches.add(CAPABILITY_IMPL + ".isEquipped" + desc + " (overridden)");
            }
        }
        if (ArcadiaMixinTargetInspector.hasMethod(CONTAINER_IMPL, "createReference", "(I)Lio/wispforest/accessories/api/slot/SlotReference;")) {
            mismatches.add(CONTAINER_IMPL + ".createReference (overridden)");
        }
        return mismatches;
    }

    /** T-A: the pinned tick, the members the copy uses, and no {@code createReference} override. */
    public static List<String> tickMismatches() {
        final List<String> mismatches = new ArrayList<>(AccessoriesFingerprints.mismatches(AccessoriesFingerprints.TICK));
        if (ArcadiaMixinTargetInspector.hasMethod(CONTAINER_IMPL, "createReference", "(I)Lio/wispforest/accessories/api/slot/SlotReference;")) {
            mismatches.add(CONTAINER_IMPL + ".createReference (overridden)");
        }
        if (!ArcadiaMixinTargetInspector.hasField(HOLDER, "loadedFromTag", "Z")) {
            mismatches.add(HOLDER + ".loadedFromTag (missing)");
        }
        if (!ArcadiaMixinTargetInspector.hasField(HOLDER, "invalidStacks", "Ljava/util/List;")) {
            mismatches.add(HOLDER + ".invalidStacks (missing)");
        }
        if (!ArcadiaMixinTargetInspector.hasMethod(HOLDER, "getAllSlotContainers", "()Ljava/util/Map;")) {
            mismatches.add(HOLDER + ".getAllSlotContainers (missing)");
        }
        if (!ArcadiaMixinTargetInspector.hasMethod(EVENT_HANDLER, "recursiveStackChange",
                "(Lio/wispforest/accessories/api/slot/SlotReference;"
                        + "Lio/wispforest/accessories/api/components/AccessoryNestContainerContents;"
                        + "Lio/wispforest/accessories/api/components/AccessoryNestContainerContents;)V")) {
            mismatches.add(EVENT_HANDLER + ".recursiveStackChange (missing)");
        }
        return mismatches;
    }

    /** The handler to edit only exists once Accessories' own mixin is merged, too late for {@link #problems}. */
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!mixinClassName.endsWith("." + ANCHOR)) {
            return;
        }
        final AccessoriesContainsSurgery.Result result = AccessoriesContainsSurgery.apply(targetClass);
        if (result != AccessoriesContainsSurgery.Result.APPLIED && result != AccessoriesContainsSurgery.Result.ALREADY_APPLIED) {
            ModulePatch.ACCESSORIES.unrecognized(List.of("contains handler merged in " + targetClassName + ": " + result));
        }
    }
}
