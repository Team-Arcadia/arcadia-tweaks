package com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.scenario;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchScenario;
import com.teamarcadia.arcadiatweaks.neoforge.gametest.bench.BenchSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.common.item.equipment.bauble.FlugelTiaraItem;
import velrondevs.botania.registry.BotaniaItems;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The flight check Botania makes for every player on every tick, one player in four wearing a Flügel Tiara. Divide
 * the {@code driven} series by {@value #PLAYERS} for the cost of one player.
 *
 * @author vyrriox
 */
public final class BotaniaTiaraScenario implements BenchScenario {

    private static final int PLAYERS = 100;
    private static final int WEARER_EVERY = 4;

    private final List<ServerPlayer> players = new ArrayList<>();
    private int wearers;

    @Override
    public String id() {
        return "botania_tiara";
    }

    @Override
    public String description() {
        return "Botania flight check of " + PLAYERS + " players, one in " + WEARER_EVERY + " wearing a tiara in a Curios slot.";
    }

    @Override
    public List<BenchSwitches.Switch> switches() {
        return List.of(
                BenchSwitches.Switch.of("modules.botania", ArcadiaConfig.MODULE_BOTANIA_ENABLED),
                BenchSwitches.Switch.of("botania.reuse_curio_keys", ArcadiaConfig.BOTANIA.reuseCurioKeys)
        );
    }

    @Override
    public int footprint() {
        return 1;
    }

    @Override
    public void build(ServerLevel level, BlockPos origin) {
        for (int i = 0; i < PLAYERS; i++) {
            final ServerPlayer player = BenchPlayers.create(level, "bench_tiara_" + i, Vec3.atBottomCenterOf(origin));
            if (i % WEARER_EVERY == 0 && CosmeticScenario.putCurio(player, new ItemStack(BotaniaItems.flightTiara), 0)) {
                wearers++;
            }
            final ItemStack tablet = new ItemStack(BotaniaItems.manaTablet);
            ManaTabletItem.setStackCreative(tablet);
            player.getInventory().setItem(0, tablet);
            players.add(player);
        }
    }

    @Override
    public void tick(ServerLevel level) {
        for (ServerPlayer player : players) {
            FlugelTiaraItem.updatePlayerFlyStatus(player);
        }
    }

    @Override
    public Map<String, Double> afterPhase(ServerLevel level, boolean patchesOn) {
        return Map.of("canFly", (double) players.stream().filter(player -> player.getAbilities().mayfly).count());
    }

    @Override
    public Map<String, Object> size() {
        final Map<String, Object> m = new LinkedHashMap<>();
        m.put("players", players.size());
        m.put("tiaras", wearers);
        return m;
    }

    @Override
    public void teardown(ServerLevel level) {
        players.forEach(FlugelTiaraItem::playerLoggedOut);
        players.forEach(BenchPlayers::remove);
        players.clear();
    }
}
