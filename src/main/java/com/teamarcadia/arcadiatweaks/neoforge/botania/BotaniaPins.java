package com.teamarcadia.arcadiatweaks.neoforge.botania;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins;
import com.teamarcadia.arcadiatweaks.neoforge.sparework.SpareWorkPins.Pin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Bytecode of Botania Revived 3.0.11, and of Curios 9.5.1 for the worn items, each Botania patch is proven against.
 * Any difference turns that patch off.
 *
 * <p>Regenerate with {@code BotaniaPinsTest} after reading the new code again.
 *
 * @author vyrriox
 */
public final class BotaniaPins {

    static final String SPREADER = "velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity";
    static final String BURST = "velrondevs.botania.common.entity.ManaBurstEntity";
    static final String CURIOS = "velrondevs.botania.integration.curios.CurioIntegration";
    static final String CORPOREA = "velrondevs.botania.common.entity.CorporeaSparkEntity";
    static final String BUBBELL = "velrondevs.botania.common.block.flower.functional.BubbellBlockEntity";
    static final String EXOFLAME = "velrondevs.botania.common.block.flower.functional.ExoflameBlockEntity";
    static final String MUNCHDEW = "velrondevs.botania.common.block.flower.generating.MunchdewBlockEntity";
    private static final String CURIO_INVENTORY = "top.theillusivec4.curios.common.capability.CurioInventoryCapability";
    private static final String SPARK = "velrondevs.botania.common.entity.SparkBaseEntity";
    private static final String LENS = "velrondevs.botania.common.item.lens.Lens";
    private static final String LENS_ITEM = "velrondevs.botania.common.item.lens.LensItem";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String MANA_BURST = "Lvelrondevs/botania/api/internal/ManaBurst;";
    private static final String HIT = "Lnet/minecraft/world/phys/HitResult;";

    /** What fires a test burst, moves it and stops it. */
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

    /** How Curios names and uses a cache entry: the key handed to it must be the one it would have built. */
    public static final List<Pin> CURIO_KEYS = List.of(
            new Pin(CURIOS, "findItem", "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;", "f192a6a243e4f2e6401fa144be0e9318a575381129f84c1b3a5fac47bac6ad61"),
            new Pin(CURIOS, "lambda$findItem$2", "(Lnet/minecraft/world/item/Item;Ltop/theillusivec4/curios/api/type/capability/ICuriosItemHandler;)Lnet/minecraft/world/item/ItemStack;", "0a679bc00b7083f211ccc9aaecd5e025b9eaffbad204e53c2e2c4223e494e98b"),
            new Pin(CURIO_INVENTORY, "findFirstCurio", "(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;", "579fa09016189eabcfb8c5c04b3bfb682c4a2edb328368594b1485287e52ce4e"),
            new Pin(CURIO_INVENTORY, "lambda$findFirstCurio$0", "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;)Z", "c298552112ba819470c7cb03c148ba2eec995bbca09527b7af2f6d7a44f99a3d"),
            new Pin(CURIO_INVENTORY, "findFirstCurio", "(Ljava/util/function/Predicate;Ljava/lang/String;)Ljava/util/Optional;", "6424ec54171f38b89565c8cb9a4bdefd884787cf73fb06f2100744e850df97aa"),
            new Pin(CURIO_INVENTORY, "findFirstCurio", "(Ljava/util/function/Predicate;ZLjava/lang/String;)Ljava/util/Optional;", "63e622ab1114193b7d6d3eaaf8d759dc2a2d1daaaff9ebd6253875b95a49da6b"),
            new Pin("top.theillusivec4.curios.Curios", "itemCacheKey", "(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;", "6e7c71be4248b3d38c0160a2ec329d81c9cb6549848e739c0b7df24944ce5f55")
    );

    /** Everything that reads or writes the master, the connections and the relatives of a spark. */
    public static final List<Pin> CORPOREA_WALKS = List.of(
            new Pin(CORPOREA, "tick", "()V", "dd53f3bf25d9468da6005d1c12ddeb8a56a81e518ec62dae29575a9a58db1b2c"),
            new Pin(CORPOREA, "remove", "(Lnet/minecraft/world/entity/Entity$RemovalReason;)V", "289b5bdf5374038133bf73643187571bea484c95d51ca027919192f03a111563"),
            new Pin(CORPOREA, "introduceNearbyTo", "(Ljava/util/Set;Lvelrondevs/botania/api/corporea/CorporeaSpark;)V", "55f4d686dcde418add4d1d43fcefd611c108ffbeffc1e9e14073004a9fd3f5b1"),
            new Pin(CORPOREA, "getNearbySparks", "()Ljava/util/List;", "047c72f9fc3f5b74bea0f9ff4297970f30d291a906612bf7ffa580f0387e15b6"),
            new Pin(CORPOREA, "restartNetwork", "()V", "a1274e8e631f5d85a4fb2f5341250925cd80edf2e5925ca1f9636548b47211bd"),
            new Pin(CORPOREA, "findNetwork", "()V", "c04e48517c79c15102ca18e09cd306cb86545777fa28652b43cb4229710a3b6c"),
            new Pin(CORPOREA, "getConnections", "()Ljava/util/Set;", "de34c74a7b7831fbed1a7d9682eea9fbd266905ca8cfd3da99a62d51f6d4c0ce"),
            new Pin(CORPOREA, "getMaster", "()Lvelrondevs/botania/api/corporea/CorporeaSpark;", "7eda1a984cacd1082ec9a7e810f1c9e7cf9a51216bc74425fe324269787225a5"),
            new Pin(CORPOREA, "setMaster", "(Z)V", "65ab7ca7ad9f047a2e644fedefe271070b7f5543ba32b15a85062f812187d9b6"),
            new Pin(CORPOREA, "isMaster", "()Z", "672ce305027c23475a4298f118746507d5b7c835dfde5481e493f1ad266126fb"),
            new Pin(CORPOREA, "setNetwork", "(Lnet/minecraft/world/item/DyeColor;)V", "0ae35fab02ce35d52b5271468077239a789b8f568757da10c9460cf9f07e00ec"),
            new Pin(SPARK, "setNetwork", "(Lnet/minecraft/world/item/DyeColor;)V", "2547884fe6fcf6ab7b256a898b179049aa3ccfd0518f970ba29628d60bdac53f"),
            new Pin(SPARK, "getNetwork", "()Lnet/minecraft/world/item/DyeColor;", "2740a935b8fe8e9c6a0f2060f0c8c6bdd71c0fa9df024a4a5f3c3404030d4fe0")
    );

    /** What each flower does with a block, which is what makes the other blocks useless to it. */
    public static final List<Pin> FLOWER_SCANS = List.of(
            new Pin(BUBBELL, "tickFlower", "()V", "bd7261ab5a281beed684f7b7c8f2060eaa7ba892bfc21c26e1fffe8c4ad6a4a7"),
            new Pin(EXOFLAME, "tickFlower", "()V", "f5a465fec3be45042d7283e4cedcce494f4e1c1909596ae9b0e920b9d5a9a2fc"),
            new Pin(MUNCHDEW, "tickFlower", "()V", "666c4561b7df41be0b9b5fe1920dee41238adc623a5ba1a30242e5cd436e8c88"),
            new Pin("velrondevs.botania.api.block_entity.SpecialFlowerBlockEntity", "getEffectivePos", "()Lnet/minecraft/core/BlockPos;", "151785bdca70dd1babfc308cacfdc9071b2f03dd14fe188b9a37f07c92417b16")
    );

    /** Lenses trusted to leave a burst alone once it is fired: they override nothing but {@code apply}. */
    private static final List<String> FIRING_LENSES = List.of("VelocityLens", "PotencyLens", "ResistanceLens", "EfficiencyLens",
            "GravityLens", "MessengerLens");

    private BotaniaPins() {}

    public static List<String> burstSimulationMismatches() {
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
