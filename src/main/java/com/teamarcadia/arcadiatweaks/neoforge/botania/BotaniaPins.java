package com.teamarcadia.arcadiatweaks.neoforge.botania;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins.Pin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Bytecode of Botania Revived 3.0.11 the burst simulation patch is proven against: what fires a test burst, moves
 * it and stops it. Any difference turns the patch off.
 *
 * <p>Regenerate with {@code BotaniaPinsTest} after reading the new code again.
 *
 * @author vyrriox
 */
public final class BotaniaPins {

    static final String SPREADER = "velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity";
    static final String BURST = "velrondevs.botania.common.entity.ManaBurstEntity";
    private static final String LENS = "velrondevs.botania.common.item.lens.Lens";
    private static final String LENS_ITEM = "velrondevs.botania.common.item.lens.LensItem";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String MANA_BURST = "Lvelrondevs/botania/api/internal/ManaBurst;";
    private static final String HIT = "Lnet/minecraft/world/phys/HitResult;";

    public static final List<Pin> BURST_SIMULATION = List.of(
            new Pin(SPREADER, "receiveMana", "(I)V", "4e37228161b83cf22e02eb67de5df0a15bd6bddcdeda0040ebb9f3055557143d"),
            new Pin(SPREADER, "setChanged", "()V", "21897d3e055f231fca54dc110a4d9f4d009a9b4374f7428fcf6f9895c6e0202a"),
            new Pin(SPREADER, "checkForReceiver", "()V", "f9b1fa47d4670a35814b6f5b46dfd34a07253b43ad71888f74b3baecd1bb8b04"),
            new Pin(SPREADER, "getBurst", "(Z)Lvelrondevs/botania/common/entity/ManaBurstEntity;", "ed9b7c069408848dcae86091caf827f67d47b43ce2a274104155cd3756fe5cba"),
            new Pin(SPREADER, "getNodeBoostMultiplier", "()D", "141ff006dac3f53fe4f002ab2160195611eb69bfc9e31c5c8654b1183a994dd0"),
            new Pin(SPREADER, "needsNewBurstSimulation", "()Z", "ff9a5fd6627bbaa140a1be48cae97d9192bfaf045189123d455e0b80256f3643"),
            new Pin(SPREADER, "commonTick", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lvelrondevs/botania/common/block/block_entity/mana/ManaSpreaderBlockEntity;)V", "0b7bdc085394a73392db8f4eca11b829b7ab19e5c059bb333d9b629213ba23c0"),
            new Pin(BURST, "setScanBeam", "()V", "dd626009e85b675b2b8c80bd60c57944dfedd2804e3db39d778cf9cad461471d"),
            new Pin(BURST, "tick", "()V", "300da50b3d1be35b784ad04912b1e57c160cc3c24adcd2c67445c9273d2f1bdb"),
            new Pin(BURST, "getCollidedTile", "(Z)Lvelrondevs/botania/api/mana/ManaReceiver;", "d2afea0c07a05e0f8540c98c7dc2c66bb7ca95bce51e8a536ccf647d07b86772"),
            new Pin(BURST, "onHit", "(" + HIT + ")V", "ba0920ee7d14518a701fea03686acd5612a4e14f76d6f29d8de4c04a280c58d1"),
            new Pin(BURST, "onHitBlock", "(Lnet/minecraft/world/phys/BlockHitResult;)V", "30cb8b5e8d9ae33d06a24c064008fa6d3caa5c710b0db367e332003d06f53abc"),
            new Pin(BURST, "onHitEntity", "(Lnet/minecraft/world/phys/EntityHitResult;)V", "de825afa74522ca08b5811dbfb2c896545af2aa60e7e52ed1abf6b27e265758a"),
            new Pin(BURST, "onHitCommon", "(" + HIT + "Z)V", "ac0034b9437ed75f34b302f86ff7884d3cbbe54b4721a1c105f88e15aafb10f4"),
            new Pin(BURST, "canHitEntity", "(Lnet/minecraft/world/entity/Entity;)Z", "199744c963888fcfdba60edbf056172f8bcc4396f57a1ee0530039f7326f8754"),
            new Pin(LENS, "updateBurst", "(" + MANA_BURST + STACK + ")V", "e7a8b6dd24a039e9df717802271ddf7053d3aac12b0bad8f9902c1c5dc5d046d"),
            new Pin(LENS, "collideBurst", "(" + MANA_BURST + HIT + "ZZ" + STACK + ")Z", "2ecda992b18051878f1adee2cd5a36a518eb3476970933b93e964a6c680a6c18"),
            new Pin(LENS_ITEM, "apply", "(" + STACK + "Lvelrondevs/botania/api/mana/BurstProperties;Lnet/minecraft/world/level/Level;)V", "f02f9edfb39da6c1dc8dd63d6fc3f3c859e25412bd90d242f9e566cb0dbd7cfe"),
            new Pin(LENS_ITEM, "updateBurst", "(" + MANA_BURST + STACK + ")V", "4741a7cb8bf7e9952cedb2dbe08c57f3943dba1a60c53260c2a60c6d412153b2"),
            new Pin(LENS_ITEM, "collideBurst", "(" + MANA_BURST + HIT + "ZZ" + STACK + ")Z", "538a071f8534e344912dca2ed1aadb3a0763fc7e43ee9295e0af1c4c57052c22"),
            new Pin(LENS_ITEM, "getLens", "(" + STACK + ")Lvelrondevs/botania/common/item/lens/Lens;", "284baa0ee65bc32d1a4d9c7b645d6448ab58552dcc0a4e53ce40f7692e2330ca"),
            new Pin(LENS_ITEM, "getCompositeLens", "(" + STACK + ")" + STACK, "5674d9dff613a518ed019f3e93018b509122583465c0097fd5c5e87367d4b66b")
    );

    /** Lenses trusted to leave a burst alone once it is fired: they override nothing but {@code apply}. */
    private static final List<String> FIRING_LENSES = List.of("VelocityLens", "PotencyLens", "ResistanceLens", "EfficiencyLens",
            "GravityLens", "MessengerLens");

    private BotaniaPins() {}

    public static List<String> mismatches() {
        final List<String> out = new ArrayList<>(SpareWorkPins.mismatches(BURST_SIMULATION));
        for (String lens : FIRING_LENSES) {
            final Set<String> methods = ArcadiaMixinTargetInspector.declaredMethods("velrondevs.botania.common.item.lens." + lens);
            if (methods == null || !methods.stream().allMatch(m -> m.startsWith("<init> ") || m.startsWith("apply "))) {
                out.add(lens + " (acts on the burst in flight)");
            }
        }
        return out;
    }
}
