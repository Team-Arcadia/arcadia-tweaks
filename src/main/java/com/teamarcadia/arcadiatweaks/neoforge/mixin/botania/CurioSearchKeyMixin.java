package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.CurioItemKeys;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;
import velrondevs.botania.integration.curios.CurioIntegration;

import java.util.Optional;

/**
 * Botania looks for a Flügel Tiara on every player twice per tick. Same search in Curios, with the same entry of
 * its cache, but the key is not built again each time.
 *
 * @author vyrriox
 */
@Mixin(value = CurioIntegration.class, remap = false)
public abstract class CurioSearchKeyMixin {

    @WrapOperation(
            method = "lambda$findItem$2",
            at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/api/type/capability/ICuriosItemHandler;findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"),
            require = 0
    )
    private static Optional<SlotResult> arcadia$searchWithKnownKey(ICuriosItemHandler curios, Item item, Operation<Optional<SlotResult>> original) {
        if (curios instanceof CurioInventoryCapability && BotaniaTweaks.reuseCurioKeys()) {
            BotaniaTweaks.curioSearches++;
            return curios.findFirstCurio(stack -> stack.getItem() == item, CurioItemKeys.of(item));
        }
        return original.call(curios, item);
    }
}
