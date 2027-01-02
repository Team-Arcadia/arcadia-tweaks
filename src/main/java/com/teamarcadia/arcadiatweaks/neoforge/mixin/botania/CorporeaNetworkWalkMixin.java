package com.teamarcadia.arcadiatweaks.neoforge.mixin.botania;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.ArcadiaCorporeaMaster;
import com.teamarcadia.arcadiatweaks.neoforge.botania.CorporeaWalks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import velrondevs.botania.api.corporea.CorporeaSpark;
import velrondevs.botania.common.entity.CorporeaSparkEntity;
import velrondevs.botania.common.entity.SparkBaseEntity;

import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Every spark that loads makes its master walk the whole network again, so a storage room of n sparks is walked n
 * times in the tick it loads. A walk is skipped when the master already did it in this tick, it reached this spark,
 * and {@link CorporeaWalks} saw nothing since that could change its result.
 *
 * @author vyrriox
 */
@Mixin(value = CorporeaSparkEntity.class, remap = false)
public abstract class CorporeaNetworkWalkMixin extends SparkBaseEntity implements ArcadiaCorporeaMaster {

    @Shadow private CorporeaSpark master;
    @Shadow private Set<CorporeaSpark> connections;

    @Unique private long arcadia$walkTick = -1;
    @Unique private long arcadia$walkChanges;
    @Unique private long arcadia$walkNumber;

    private CorporeaNetworkWalkMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean arcadia$walkStillHolds() {
        // Sparks forget a removed master on their own tick, and one more walk from it reaches them again.
        return isAlive()
                && arcadia$walkTick == level().getGameTime()
                && arcadia$walkChanges == CorporeaWalks.changes()
                && arcadia$walkNumber == CorporeaWalks.lastWalk(getNetwork());
    }

    @Inject(method = "restartNetwork", at = @At("HEAD"), cancellable = true, require = 0)
    private void arcadia$skipRepeatedWalk(CallbackInfo ci) {
        if (master instanceof ArcadiaCorporeaMaster walker && level() instanceof ServerLevel && walker.arcadia$walkStillHolds()
                && master.getConnections() == connections && BotaniaTweaks.skipRepeatedCorporeaWalks()) {
            BotaniaTweaks.corporeaWalksSkipped++;
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "restartNetwork",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/api/corporea/CorporeaSpark;introduceNearbyTo(Ljava/util/Set;Lvelrondevs/botania/api/corporea/CorporeaSpark;)V"),
            require = 0
    )
    private void arcadia$recordWalk(CorporeaSpark root, Set<CorporeaSpark> network, CorporeaSpark newMaster, Operation<Void> original) {
        original.call(root, network, newMaster);
        if (root instanceof ArcadiaCorporeaMaster walker && level() instanceof ServerLevel) {
            walker.arcadia$walked(network);
        }
    }

    @Override
    public void arcadia$walked(Set<CorporeaSpark> network) {
        arcadia$walkNumber = CorporeaWalks.walked(getNetwork());
        arcadia$walkChanges = CorporeaWalks.changes();
        // A spark of an addon does not report its changes.
        arcadia$walkTick = network.stream().allMatch(ArcadiaCorporeaMaster.class::isInstance) ? level().getGameTime() : -1;
    }

    @Inject(method = {"setNetwork", "setMaster", "remove"}, at = @At("HEAD"), require = 0)
    private void arcadia$reportChange(CallbackInfo ci) {
        arcadia$sparkChanged();
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        arcadia$sparkChanged();
    }

    /** The level calls this when it starts or stops to find the spark, a chunk shown again included, and when it changes section. */
    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> listenerConsumer) {
        super.updateDynamicGameEventListener(listenerConsumer);
        arcadia$sparkChanged();
    }

    @Unique
    private void arcadia$sparkChanged() {
        if (level() instanceof ServerLevel) {
            CorporeaWalks.sparkChanged();
        }
    }
}
