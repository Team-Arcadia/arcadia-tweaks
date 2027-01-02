package com.teamarcadia.arcadiatweaks.neoforge.mixin.mekanism;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinPlugin;
import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;

import java.util.List;
import java.util.Map;

public final class MekanismMixinPlugin extends ArcadiaMixinPlugin {

    private static final Map<String, String> SERVER_TARGETS = Map.ofEntries(
            Map.entry("ChemicalNetworkMixin", "mekanism.common.content.network.ChemicalNetwork"),
            Map.entry("DynamicNetworkMixin", "mekanism.common.lib.transmitter.DynamicNetwork"),
            Map.entry("EnergyNetworkMixin", "mekanism.common.content.network.EnergyNetwork"),
            Map.entry("FluidNetworkMixin", "mekanism.common.content.network.FluidNetwork"),
            Map.entry("LogisticalTransporterBaseMixin", "mekanism.common.content.network.transmitter.LogisticalTransporterBase"),
            Map.entry("MechanicalPipeMixin", "mekanism.common.content.network.transmitter.MechanicalPipe"),
            Map.entry("PressurizedTubeMixin", "mekanism.common.content.network.transmitter.PressurizedTube"),
            Map.entry("TransporterStackMixin", "mekanism.common.content.transporter.TransporterStack"),
            Map.entry("UniversalCableMixin", "mekanism.common.content.network.transmitter.UniversalCable")
    );
    private static final Map<String, String> CLIENT_TARGETS = Map.ofEntries(
            Map.entry("TransmitterBakedModelMixin", "mekanism.client.render.obj.TransmitterBakedModel")
    );

    @Override
    protected ModulePatch patchOf(String mixin) {
        if (CLIENT_TARGETS.containsKey(mixin)) {
            return ModulePatch.MEKANISM_CLIENT;
        }
        return SERVER_TARGETS.containsKey(mixin) ? ModulePatch.MEKANISM : null;
    }

    @Override
    protected List<String> problems(ModulePatch patch) {
        return incompatible(patch == ModulePatch.MEKANISM_CLIENT ? CLIENT_TARGETS : SERVER_TARGETS, MekanismMixinPlugin::compatible);
    }

    private static boolean compatible(String mixin, String target) {
        return switch (mixin) {
            case "DynamicNetworkMixin" -> ArcadiaMixinTargetInspector.hasMethod(target, "acceptorChanged",
                    "(Lmekanism/common/content/network/transmitter/Transmitter;Lnet/minecraft/core/Direction;)V");
            case "EnergyNetworkMixin" -> ArcadiaMixinTargetInspector.hasField(target, "energyContainer",
                    "Lmekanism/common/capabilities/energy/VariableCapacityEnergyContainer;")
                    && ArcadiaMixinTargetInspector.hasField(target, "prevTransferAmount", "J")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onUpdate", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onContentsChanged", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "tickEmit", "(J)J");
            case "FluidNetworkMixin" -> ArcadiaMixinTargetInspector.hasField(target, "fluidTank",
                    "Lmekanism/common/capabilities/fluid/VariableCapacityFluidTank;")
                    && ArcadiaMixinTargetInspector.hasField(target, "prevTransferAmount", "I")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onUpdate", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onContentsChanged", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "tickEmit", "(Lnet/neoforged/neoforge/fluids/FluidStack;)I");
            case "ChemicalNetworkMixin" -> ArcadiaMixinTargetInspector.hasField(target, "chemicalTank",
                    "Lmekanism/api/chemical/IChemicalTank;")
                    && ArcadiaMixinTargetInspector.hasField(target, "prevTransferAmount", "J")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onUpdate", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onContentsChanged", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "tickEmit", "(Lmekanism/api/chemical/ChemicalStack;)J");
            case "LogisticalTransporterBaseMixin" -> ArcadiaMixinTargetInspector.hasField(target, "needsSync",
                    "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "onUpdateServer", "()V")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "recalculate",
                    "(ILmekanism/common/content/transporter/TransporterStack;J)Z")
                    && ArcadiaMixinTargetInspector.hasMethodCall(target, "onUpdateServer", "()V",
                    target, "recalculate", "(ILmekanism/common/content/transporter/TransporterStack;J)Z")
                    && ArcadiaMixinTargetInspector.hasMethod("mekanism.common.content.transporter.TransporterStack", "hasPath", "()Z")
                    && ArcadiaMixinTargetInspector.hasMethod("mekanism.common.content.transporter.TransporterStack", "getPathType",
                    "()Lmekanism/common/content/transporter/TransporterStack$Path;")
                    && ArcadiaMixinTargetInspector.hasMethod("mekanism.common.content.transporter.TransporterStack$Path", "noTarget", "()Z");
            case "TransporterStackMixin" -> ArcadiaMixinTargetInspector.hasField(target, "initiatedPath", "Z")
                    && ArcadiaMixinTargetInspector.hasField(target, "itemStack", "Lnet/minecraft/world/item/ItemStack;")
                    && ArcadiaMixinTargetInspector.hasField(target, "originalLocation", "J")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "hasPath", "()Z")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "getPathType",
                    "()Lmekanism/common/content/transporter/TransporterStack$Path;")
                    && ArcadiaMixinTargetInspector.hasMethod("mekanism.common.content.transporter.TransporterStack$Path", "noTarget", "()Z");
            case "UniversalCableMixin" -> ArcadiaMixinTargetInspector.hasField(target, "buffer",
                    "Lmekanism/common/capabilities/energy/BasicEnergyContainer;")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "pullFromAcceptors", "()V")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "hasTransmitterNetwork", "()Z")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "getTransmitterNetwork",
                    "()Lmekanism/common/lib/transmitter/DynamicNetwork;");
            case "MechanicalPipeMixin" -> ArcadiaMixinTargetInspector.hasField(target, "buffer",
                    "Lmekanism/common/capabilities/fluid/BasicFluidTank;")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "pullFromAcceptors", "()V")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "hasTransmitterNetwork", "()Z")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "getTransmitterNetwork",
                    "()Lmekanism/common/lib/transmitter/DynamicNetwork;");
            case "PressurizedTubeMixin" -> ArcadiaMixinTargetInspector.hasField(target, "chemicalTank",
                    "Lmekanism/api/chemical/IChemicalTank;")
                    && ArcadiaMixinTargetInspector.hasMethod(target, "pullFromAcceptors", "()V")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "hasTransmitterNetwork", "()Z")
                    && ArcadiaMixinTargetInspector.hasMethodInHierarchy(target, "getTransmitterNetwork",
                    "()Lmekanism/common/lib/transmitter/DynamicNetwork;");
            case "TransmitterBakedModelMixin" -> ArcadiaMixinTargetInspector.hasMethod(target, "getQuads",
                    "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;")
                    && ArcadiaMixinTargetInspector.hasClass("mekanism.client.model.data.TransmitterModelData")
                    && ArcadiaMixinTargetInspector.hasField("mekanism.common.tile.transmitter.TileEntityTransmitter",
                    "TRANSMITTER_PROPERTY", "Lnet/neoforged/neoforge/client/model/data/ModelProperty;");
            default -> false;
        };
    }
}
