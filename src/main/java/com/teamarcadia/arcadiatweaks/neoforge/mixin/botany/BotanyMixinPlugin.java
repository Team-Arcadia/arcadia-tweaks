package com.teamarcadia.arcadiatweaks.neoforge.mixin.botany;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;
import java.util.Map;

public final class BotanyMixinPlugin extends ArcadiaMixinPlugin {

    private static final Map<String, String> TARGETS = Map.ofEntries(
            Map.entry("AbstractBotanyPotBlockEntityMixin", "net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity"),
            Map.entry("BotanyPotBlockEntityMixin", "net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity")
    );

    private static final String TICK_POT_DESCRIPTOR =
            "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/darkhax/botanypots/common/impl/block/entity/BotanyPotBlockEntity;)V";
    private static final String TICK_ACCUMULATOR = "net/darkhax/bookshelf/common/api/util/TickAccumulator";
    private static final String TICK_ACCUMULATOR_LEVEL_DESCRIPTOR = "(Lnet/minecraft/world/level/Level;)V";

    @Override
    protected ModulePatch patchOf(String mixin) {
        return TARGETS.containsKey(mixin) ? ModulePatch.BOTANY : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return incompatible(TARGETS, BotanyMixinPlugin::compatible);
    }

    private static boolean compatible(String mixin, String target) {
        return switch (mixin) {
            case "AbstractBotanyPotBlockEntityMixin" -> ArcadiaMixinTargetInspector.hasMethod(target, "markUpdated", "()V");
            case "BotanyPotBlockEntityMixin" -> isBotanyPotBlockEntityCompatible(target);
            default -> false;
        };
    }

    private static boolean isBotanyPotBlockEntityCompatible(String targetClassName) {
        return ArcadiaMixinTargetInspector.hasField(targetClassName, "soil",
                "Lnet/darkhax/bookshelf/common/api/function/ReloadableCache;")
                && ArcadiaMixinTargetInspector.hasField(targetClassName, "crop",
                "Lnet/darkhax/bookshelf/common/api/function/ReloadableCache;")
                && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "reset", "()V")
                && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "onToolChanged", "(Lnet/minecraft/world/item/ItemStack;)V")
                && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "getOrInvalidateSoil",
                "()Lnet/darkhax/botanypots/common/api/data/recipes/soil/Soil;")
                && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "getOrInvalidateCrop",
                "()Lnet/darkhax/botanypots/common/api/data/recipes/crop/Crop;")
                && ArcadiaMixinTargetInspector.hasMethod(targetClassName, "tickPot", TICK_POT_DESCRIPTOR)
                && ArcadiaMixinTargetInspector.hasMethodCall(
                targetClassName,
                "tickPot",
                TICK_POT_DESCRIPTOR,
                TICK_ACCUMULATOR,
                "tickDown",
                TICK_ACCUMULATOR_LEVEL_DESCRIPTOR
        ) && ArcadiaMixinTargetInspector.hasMethodCall(
                targetClassName,
                "tickPot",
                TICK_POT_DESCRIPTOR,
                TICK_ACCUMULATOR,
                "tickUp",
                TICK_ACCUMULATOR_LEVEL_DESCRIPTOR
        );
    }
}
