package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import com.teamarcadia.arcadiatweaks.neoforge.botania.CurioItemKeys;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario.BenchPlayers;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario.CosmeticScenario;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import velrondevs.botania.common.helper.ItemNBTHelper;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.common.item.equipment.bauble.FlugelTiaraItem;
import velrondevs.botania.registry.BotaniaItems;

import java.util.List;
import java.util.function.Consumer;

/**
 * Flight from a Flügel Tiara with and without the known search key. Two players live the same events, one with the
 * switch off and one with it on, and both must gain and lose flight on the expected tick.
 *
 * <p>The switch is global, so each test has its own batch.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BotaniaTiaraGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID + "_botania_tiara_";

    private BotaniaTiaraGameTests() {}

    /** Something that happens to the player, and whether they can fly once it did. */
    private record Event(String name, boolean flies, Consumer<Wearer> change) {}

    private static final List<Event> LIFE = List.of(
            new Event("joins", false, w -> {}),
            new Event("equips the tiara", true, Wearer::equip),
            new Event("takes off", true, w -> w.player.getAbilities().flying = true),
            new Event("removes it in flight", false, w -> w.wear(ItemStack.EMPTY)),
            new Event("equips another item", false, w -> w.wear(new ItemStack(Items.DIAMOND))),
            new Event("swaps it for the tiara", true, Wearer::equip),
            new Event("goes to the Nether", true, w -> w.player.setServerLevel(w.level.getServer().getLevel(Level.NETHER))),
            new Event("loses it in the Nether", false, w -> w.wear(ItemStack.EMPTY)),
            new Event("equips it in the Nether", true, Wearer::equip),
            new Event("comes back", true, w -> w.player.setServerLevel(w.level)),
            new Event("dies and drops it", false, w -> w.respawn(false)),
            new Event("equips it again", true, Wearer::equip),
            new Event("dies and keeps it", true, w -> w.respawn(true)),
            new Event("logs out and back in", true, w -> w.relog(true)),
            new Event("comes back without it", false, w -> w.relog(false)),
            new Event("equips a tired tiara", false, w -> {
                final ItemStack tired = new ItemStack(BotaniaItems.flightTiara);
                ItemNBTHelper.setInt(tired, "timeLeft", 100);
                w.wear(tired);
            }),
            new Event("equips a rested one", true, Wearer::equip),
            new Event("runs out of mana", false, w -> w.player.getInventory().setItem(0, ItemStack.EMPTY)),
            new Event("finds mana", true, Wearer::takeTablet)
    );

    private static final class Wearer {
        final ServerLevel level;
        final boolean knownKeys;
        ServerPlayer player;

        Wearer(GameTestHelper helper, boolean knownKeys) {
            this.level = helper.getLevel();
            this.knownKeys = knownKeys;
            join();
        }

        void join() {
            player = BenchPlayers.create(level, "tiara_" + (knownKeys ? "on" : "off"), level.getSharedSpawnPos().getCenter());
            takeTablet();
        }

        void takeTablet() {
            final ItemStack tablet = new ItemStack(BotaniaItems.manaTablet);
            ManaTabletItem.setStackCreative(tablet);
            player.getInventory().setItem(0, tablet);
        }

        void equip() {
            wear(new ItemStack(BotaniaItems.flightTiara));
        }

        void wear(ItemStack stack) {
            if (!CosmeticScenario.putCurio(player, stack, 0)) {
                throw new IllegalStateException("The test player has no Curios slot");
            }
        }

        void respawn(boolean keepsTiara) {
            final ServerPlayer dead = player;
            if (!keepsTiara) {
                wear(ItemStack.EMPTY);
            }
            join();
            player.restoreFrom(dead, false);
            takeTablet();
            BenchPlayers.remove(dead);
        }

        void relog(boolean keepsTiara) {
            final CompoundTag saved = player.saveWithoutId(new CompoundTag());
            FlugelTiaraItem.playerLoggedOut(player);
            BenchPlayers.remove(player);
            join();
            player.load(saved);
            player.loadGameTypes(saved);
            wear(keepsTiara ? new ItemStack(BotaniaItems.flightTiara) : ItemStack.EMPTY);
        }

        String update() {
            ArcadiaConfig.BOTANIA.reuseCurioKeys.set(knownKeys);
            FlugelTiaraItem.updatePlayerFlyStatus(player);
            return "can fly " + player.getAbilities().mayfly + ", flies " + player.getAbilities().flying;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "flight", timeoutTicks = 200)
    public static void flightComesAndGoesOnTheSameTick(GameTestHelper helper) {
        final Wearer off = new Wearer(helper, false);
        final Wearer on = new Wearer(helper, true);
        for (int i = 0; i < LIFE.size(); i++) {
            final Event event = LIFE.get(i);
            // Curios keeps its answer until the end of the tick: a change after the search counts on the next one.
            helper.runAtTickTime(2 * i + 1, () -> {
                off.update();
                on.update();
                event.change().accept(off);
                event.change().accept(on);
                helper.assertValueEqual(on.update(), off.update(), "player who " + event.name() + ", same tick");
            });
            helper.runAtTickTime(2 * i + 2, () -> {
                final long before = BotaniaTweaks.curioSearches;
                final String without = off.update();
                helper.assertValueEqual(BotaniaTweaks.curioSearches, before, "searches with a known key, switch off");
                final String with = on.update();
                helper.assertTrue(BotaniaTweaks.curioSearches > before, "No search with a known key, switch on");
                helper.assertValueEqual(with, without, "player who " + event.name() + ", next tick");
                helper.assertValueEqual(on.player.getAbilities().mayfly, event.flies(), "flight of the player who " + event.name());
            });
        }
        helper.runAtTickTime(2 * LIFE.size() + 1, () -> {
            for (Wearer wearer : List.of(off, on)) {
                FlugelTiaraItem.playerLoggedOut(wearer.player);
                BenchPlayers.remove(wearer.player);
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH + "reload")
    public static void aDataReloadForgetsTheKeys(GameTestHelper helper) {
        final Wearer wearer = new Wearer(helper, true);
        wearer.equip();
        wearer.update();
        helper.assertTrue(CurioItemKeys.size() > 0, "No key was kept");
        NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), null));
        helper.assertValueEqual(CurioItemKeys.size(), 0, "keys kept after a data reload");
        FlugelTiaraItem.playerLoggedOut(wearer.player);
        BenchPlayers.remove(wearer.player);
        helper.succeed();
    }
}
