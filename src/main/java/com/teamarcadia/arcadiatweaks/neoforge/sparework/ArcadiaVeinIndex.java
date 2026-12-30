package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.modules.sparework.SpareWorkFlags;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immersive Engineering reads every vein of the dimension for each new chunk and each prospected column. This
 * index hands the same code only the veins of the cells around the position, in the order of the list: every
 * vein that can matter is there, so the original conditions and sums give the same answer.
 *
 * <p>All calls hold the lock of the vein list. Veins are only ever appended, which the index follows; any other
 * change moves the last vein it knows, and rebuilds it.</p>
 *
 * @author vyrriox
 */
public final class ArcadiaVeinIndex {

    /** Above the largest radius the game draws (43), so a vein reaches at most the next cell. */
    static final int CELL_BITS = 7;
    private static final int MAX_REACH = 1 << CELL_BITS;
    /** One search out of this many is also done on the whole list. */
    private static final int VERIFY_INTERVAL = 4096;

    private static final Map<ResourceKey<Level>, ArcadiaVeinIndex> INDEXES = new HashMap<>();
    private static volatile boolean failed;

    /** Cell to the position in the list of its last vein; {@link #previous} links it to the others. */
    private final Long2IntOpenHashMap lastOfCell = new Long2IntOpenHashMap();
    private final IntArrayList previous = new IntArrayList();
    /** Veins that no cell can hold: too wide, or null. Always given to the original code. */
    private final IntArrayList everywhere = new IntArrayList();
    private MineralVein lastKnown;
    private int searches;

    ArcadiaVeinIndex() {
        lastOfCell.defaultReturnValue(-1);
    }

    /**
     * @param all   the veins of the dimension, as Immersive Engineering reads them
     * @param reach a vein whose centre is closer than this matters even when its own radius is smaller
     */
    public static Collection<MineralVein> near(ResourceKey<Level> dimension, Collection<MineralVein> all, ColumnPos position, int reach) {
        if (failed || !SpareWorkFlags.immersiveEngineeringVeinIndex() || !(all instanceof List<MineralVein> list) || reach > MAX_REACH) {
            return all;
        }
        try {
            final ArcadiaVeinIndex index = INDEXES.computeIfAbsent(dimension, d -> new ArcadiaVeinIndex());
            index.follow(list);
            final List<MineralVein> found = index.search(list, position);
            if (++index.searches % VERIFY_INTERVAL == 0 && !holdsEveryMatch(found, list, position, reach)) {
                giveUp(null);
                return all;
            }
            SpareWorkCounters.veinSearchesIndexed++;
            return found;
        } catch (RuntimeException e) {
            giveUp(e);
            return all;
        }
    }

    void follow(List<MineralVein> list) {
        final int known = previous.size();
        final int size = list.size();
        if (size < known || (known > 0 && list.get(known - 1) != lastKnown)) {
            lastOfCell.clear();
            previous.clear();
            everywhere.clear();
        }
        if (previous.size() == size) {
            return;
        }
        previous.ensureCapacity(size);
        for (int i = previous.size(); i < size; i++) {
            final MineralVein vein = list.get(i);
            if (vein == null || vein.getRadius() > MAX_REACH || vein.getRadius() < -MAX_REACH) {
                everywhere.add(i);
                previous.add(-1);
            } else {
                previous.add(lastOfCell.put(cell(vein.getPos().x() >> CELL_BITS, vein.getPos().z() >> CELL_BITS), i));
            }
        }
        lastKnown = list.get(size - 1);
    }

    List<MineralVein> search(List<MineralVein> list, ColumnPos position) {
        final IntArrayList positions = new IntArrayList(everywhere);
        final int cellX = position.x() >> CELL_BITS;
        final int cellZ = position.z() >> CELL_BITS;
        for (int x = cellX - 1; x <= cellX + 1; x++) {
            for (int z = cellZ - 1; z <= cellZ + 1; z++) {
                for (int i = lastOfCell.get(cell(x, z)); i >= 0; i = previous.getInt(i)) {
                    positions.add(i);
                }
            }
        }
        positions.sort(null);
        final List<MineralVein> veins = new ArrayList<>(positions.size());
        for (int i = 0; i < positions.size(); i++) {
            veins.add(list.get(positions.getInt(i)));
        }
        return veins;
    }

    static boolean holdsEveryMatch(List<MineralVein> found, List<MineralVein> all, ColumnPos position, int reach) {
        int next = 0;
        for (MineralVein vein : all) {
            final long dx = vein.getPos().x() - position.x();
            final long dz = vein.getPos().z() - position.z();
            final long distanceSq = dx * dx + dz * dz;
            if (distanceSq < vein.getRadius() * vein.getRadius() || distanceSq < (long) reach * reach) {
                while (next < found.size() && found.get(next) != vein) {
                    next++;
                }
                if (next++ >= found.size()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static long cell(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static void giveUp(RuntimeException cause) {
        failed = true;
        INDEXES.clear();
        ArcadiaTweaks.LOGGER.error("[sparework] The Immersive Engineering vein index does not match the vein list. "
                + "Searches read the whole list again until the restart", cause);
    }

    public static boolean hasFailed() {
        return failed;
    }

    /** After the last world save: the server of the next world starts with another list. */
    public static void clear() {
        INDEXES.clear();
    }
}
