package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import velrondevs.botania.api.corporea.CorporeaHelper;
import velrondevs.botania.api.corporea.CorporeaResult;
import velrondevs.botania.api.corporea.CorporeaSpark;
import velrondevs.botania.common.entity.CorporeaSparkEntity;
import velrondevs.botania.registry.BotaniaEntities;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Corporea networks with and without the repeated walks: the same sparks must know the same master, the same
 * connections and the same neighbours, in the same order, and a request must take the same items.
 *
 * <p>The switch is global, so each test has its own batch.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BotaniaCorporeaGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID + "_botania_corporea_";

    private static final int ABOVE_THE_TESTS = 20;
    private static final int SIDE = 4;
    /** From the top layer a spark reaches the bottom one, 8 blocks below, but not the other way round. */
    private static final int LAYERS = 3;
    /** A spark reaches the next two barrels of a row, not the third. */
    private static final int SPACING = 4;
    private static final int TICKS = 80;
    private static final int CHANGES_PER_TICK = 8;
    private static final List<DyeColor> COLOURS = List.of(DyeColor.WHITE, DyeColor.RED);

    private BotaniaCorporeaGameTests() {}

    /** A room of barrels and the sparks on them, each known by a number that survives a reload. */
    private static final class Room {
        final ServerLevel level;
        final List<BlockPos> barrels = new ArrayList<>();
        final BlockPos bareSpot;
        final TreeMap<Integer, CorporeaSparkEntity> sparks = new TreeMap<>();
        final List<String> timeline = new ArrayList<>();
        final Random random;
        private int placed;

        Room(GameTestHelper helper, long seed) {
            level = helper.getLevel();
            random = new Random(seed);
            final BlockPos corner = helper.absolutePos(new BlockPos(0, ABOVE_THE_TESTS, 0));
            for (int i = 0; i < SIDE * SIDE * LAYERS; i++) {
                final BlockPos pos = corner.offset(i % SIDE * SPACING, i / (SIDE * SIDE) * SPACING, i / SIDE % SIDE * SPACING);
                level.setBlock(pos, Blocks.BARREL.defaultBlockState(), Block.UPDATE_ALL);
                ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(i % 2 == 0 ? Items.DIAMOND : Items.EMERALD, 40));
                barrels.add(pos);
            }
            bareSpot = corner.offset(1, 0, 1);
        }

        void place(BlockPos pos, DyeColor colour, boolean master) {
            final CorporeaSparkEntity spark = new CorporeaSparkEntity(BotaniaEntities.CORPOREA_SPARK, level);
            putOn(spark, pos);
            spark.setNetwork(colour);
            spark.setMaster(master);
            level.addFreshEntity(spark);
            sparks.put(placed++, spark);
        }

        static void putOn(CorporeaSparkEntity spark, BlockPos pos) {
            spark.setPos(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
        }

        /** As when every chunk of the room is unloaded and comes back. */
        void reload() {
            final TreeMap<Integer, CompoundTag> saved = new TreeMap<>();
            sparks.forEach((number, spark) -> {
                final CompoundTag tag = new CompoundTag();
                spark.save(tag);
                saved.put(number, tag);
                spark.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            });
            saved.forEach((number, tag) -> {
                final CorporeaSparkEntity spark = (CorporeaSparkEntity) EntityType.loadEntityRecursive(tag, level, entity -> entity);
                level.addWithUUID(spark);
                sparks.put(number, spark);
            });
        }

        void tickSparks() {
            sparks.values().forEach(CorporeaSparkEntity::tick);
            sparks.values().removeIf(Entity::isRemoved);
        }

        /** Leaves the others before their first tick, when they have not looked for their network yet. */
        void tickSomeSparks() {
            sparks.values().stream().filter(spark -> random.nextInt(3) == 0).forEach(CorporeaSparkEntity::tick);
            sparks.values().removeIf(Entity::isRemoved);
        }

        void changeSomething() {
            final int change = random.nextInt(20);
            final BlockPos pos = random.nextInt(25) == 0 ? bareSpot : pick(barrels);
            final DyeColor colour = pick(COLOURS);
            final boolean master = random.nextInt(5) == 0;
            if (sparks.size() < 12 || change < 6 && sparks.size() < 40) {
                place(pos, colour, master);
            } else if (change < 9) {
                sparks.remove(pick(sparks.keySet())).discard();
            } else if (change < 12) {
                pick(sparks.values()).setNetwork(colour);
            } else if (change < 15) {
                putOn(pick(sparks.values()), pos);
            } else if (change < 17) {
                pick(sparks.values()).setMaster(master);
            } else if (change < 18) {
                reload();
            } else if (change < 19) {
                sparks.remove(pick(sparks.keySet())).setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            }
            tickSomeSparks();
        }

        private <T> T pick(Collection<T> among) {
            return List.copyOf(among).get(random.nextInt(among.size()));
        }

        String request(CorporeaSpark from) {
            final CorporeaHelper corporea = CorporeaHelper.instance();
            final CorporeaResult result = corporea.requestItem(corporea.createMatcher(new ItemStack(Items.DIAMOND), false), 3, from, null, true);
            return result.matchedCount() + " found, " + result.extractedCount() + " taken, left " + barrels.stream()
                    .map(pos -> String.valueOf(((Container) level.getBlockEntity(pos)).getItem(0).getCount())).collect(Collectors.joining(" "));
        }

        /** Master, connections and relatives of each spark. */
        String networks() {
            final StringBuilder out = new StringBuilder();
            sparks.forEach((number, spark) -> out.append(number).append(": master ").append(numbers(spark.getMaster() == null ? List.of() : List.of(spark.getMaster())))
                    .append(" connections ").append(numbers(spark.getConnections()))
                    .append(" relatives ").append(numbers(spark.getRelatives())).append('\n'));
            return out.toString();
        }

        private List<Integer> numbers(Collection<CorporeaSpark> some) {
            return some.stream().map(spark -> sparks.entrySet().stream().filter(entry -> entry.getValue() == spark)
                    .findFirst().map(Map.Entry::getKey).orElse(-1)).toList();
        }

        void clear() {
            sparks.values().forEach(spark -> spark.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK));
            for (BlockPos pos : barrels) {
                ((Container) level.getBlockEntity(pos)).clearContent();
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            level.getEntitiesOfClass(ItemEntity.class, AABB.encapsulatingFullBlocks(barrels.getFirst(), barrels.getLast()).inflate(3))
                    .forEach(Entity::discard);
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "load")
    public static void aRoomThatLoadsIsWalkedOnce(GameTestHelper helper) {
        final String[] networks = new String[2];
        for (boolean skip : new boolean[] {false, true}) {
            ArcadiaConfig.BOTANIA.skipRepeatedCorporeaWalks.set(skip);
            final Room room = new Room(helper, 0);
            room.barrels.forEach(pos -> room.place(pos, DyeColor.WHITE, pos.equals(room.barrels.getFirst())));
            room.reload();
            final long before = BotaniaTweaks.corporeaWalksSkipped;
            room.tickSparks();
            final int others = room.barrels.size() - 1;
            helper.assertValueEqual(room.sparks.firstEntry().getValue().getConnections().size(), others, "sparks the master reaches");
            // The master walks first and reaches every other spark.
            helper.assertValueEqual(BotaniaTweaks.corporeaWalksSkipped - before, skip ? (long) others : 0L, "walks skipped, switch " + skip);
            networks[skip ? 1 : 0] = room.networks();
            room.clear();
        }
        helper.assertValueEqual(networks[1], networks[0], "networks after loading");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "two_masters")
    public static void aMasterTakesASparkBack(GameTestHelper helper) {
        compareOnce(helper, room -> {
            final int top = (LAYERS - 1) * SIDE * SIDE;
            room.place(room.barrels.get(top + 1), DyeColor.WHITE, true);
            room.place(room.barrels.get(SIDE), DyeColor.WHITE, true);
            room.place(room.barrels.get(top + 3), DyeColor.WHITE, false);
            room.place(room.barrels.get(0), DyeColor.WHITE, false);
            // Both masters reach the last spark, only the top one reaches the third, which makes it walk again.
            for (int number = 0; number < 3; number++) {
                room.sparks.get(number).tick();
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "out_of_reach")
    public static void aSparkTheWalkMissedGetsNoMaster(GameTestHelper helper) {
        compareOnce(helper, room -> {
            room.place(room.barrels.get(0), DyeColor.WHITE, true);
            // Never added to the level: it finds the master, whose walk does not find it.
            final CorporeaSparkEntity unseen = new CorporeaSparkEntity(BotaniaEntities.CORPOREA_SPARK, room.level);
            Room.putOn(unseen, room.barrels.get(1));
            unseen.setNetwork(DyeColor.WHITE);
            room.sparks.put(1, unseen);
            room.tickSparks();
        });
    }

    private static void compareOnce(GameTestHelper helper, Consumer<Room> scene) {
        final String[] networks = new String[2];
        for (boolean skip : new boolean[] {false, true}) {
            ArcadiaConfig.BOTANIA.skipRepeatedCorporeaWalks.set(skip);
            final Room room = new Room(helper, 0);
            scene.accept(room);
            networks[skip ? 1 : 0] = room.networks();
            room.clear();
        }
        helper.assertValueEqual(networks[1], networks[0], "networks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "changes_1", timeoutTicks = 400)
    public static void networksFollowEveryChange(GameTestHelper helper) {
        compare(helper, 926);
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "changes_2", timeoutTicks = 400)
    public static void networksFollowOtherChanges(GameTestHelper helper) {
        compare(helper, 3011);
    }

    /** Plays the same random changes with the switch off, then on. */
    private static void compare(GameTestHelper helper, long seed) {
        final Room[] rooms = new Room[2];
        final long[] skipped = new long[3];
        play(helper, rooms, 0, 1, seed);
        play(helper, rooms, 1, TICKS + 2, seed);
        helper.runAtTickTime(1, () -> skipped[0] = BotaniaTweaks.corporeaWalksSkipped);
        helper.runAtTickTime(TICKS + 1, () -> skipped[1] = BotaniaTweaks.corporeaWalksSkipped);
        helper.runAtTickTime(2 * TICKS + 2, () -> {
            final List<String> off = rooms[0].timeline;
            final List<String> on = rooms[1].timeline;
            helper.assertValueEqual(skipped[1], skipped[0], "walks skipped with the switch off");
            helper.assertValueEqual(on.size(), off.size(), "recorded states");
            for (int i = 0; i < off.size(); i++) {
                if (!off.get(i).equals(on.get(i))) {
                    helper.fail("State " + i + " differs\noff:\n" + off.get(i) + "\non:\n" + on.get(i));
                }
            }
            final long walks = BotaniaTweaks.corporeaWalksSkipped - skipped[1];
            final long distinct = off.stream().distinct().count();
            ArcadiaTweaks.LOGGER.info("[botania] corporea {}: {} states the same, {} different ones, {} walks skipped", seed, off.size(), distinct, walks);
            helper.assertTrue(distinct > TICKS, "Only " + distinct + " different states");
            helper.assertTrue(walks >= 100, "Only " + walks + " walks skipped");
            helper.succeed();
        });
    }

    private static void play(GameTestHelper helper, Room[] rooms, int index, int start, long seed) {
        for (int i = 0; i < TICKS; i++) {
            final int tick = i;
            helper.runAtTickTime(start + i, () -> {
                if (tick == 0) {
                    ArcadiaConfig.BOTANIA.skipRepeatedCorporeaWalks.set(index == 1);
                    rooms[index] = new Room(helper, seed);
                }
                final Room room = rooms[index];
                room.sparks.values().removeIf(Entity::isRemoved);
                for (int change = 0; change < CHANGES_PER_TICK; change++) {
                    room.changeSomething();
                    room.timeline.add(room.networks());
                }
                room.tickSparks();
                room.timeline.add(room.networks() + room.request(room.pick(room.sparks.values())));
                if (tick == TICKS - 1) {
                    room.clear();
                    ArcadiaConfig.BOTANIA.skipRepeatedCorporeaWalks.set(true);
                }
            });
        }
    }
}
