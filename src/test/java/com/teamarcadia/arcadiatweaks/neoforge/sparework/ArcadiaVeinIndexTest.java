package com.teamarcadia.arcadiatweaks.neoforge.sparework;

import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Immersive Engineering's own conditions, run on the veins the index hands out and on the whole list, pick the
 * same veins in the same order.
 *
 * @author vyrriox
 */
final class ArcadiaVeinIndexTest {

    private static final int REACH = 43;

    private final List<MineralVein> veins = new ArrayList<>();
    private final ArcadiaVeinIndex index = new ArcadiaVeinIndex();
    private final Random random = new Random(42);

    @Test
    void sameVeinsAsTheFullScan() {
        scatter(20_000, 6000);
        int matches = 0;
        for (int i = 0; i < 20_000; i++) {
            matches += assertSame(new ColumnPos(random.nextInt(12_400) - 6200, random.nextInt(12_400) - 6200));
        }
        assertTrue(matches > 5_000, "the positions must cross veins, got " + matches);
    }

    @Test
    void sameVeinsAroundEveryBorder() {
        for (int x : new int[] {-257, -256, -129, -128, -127, -1, 0, 1, 127, 128, 255, 256}) {
            for (int z : new int[] {-129, -128, -127, -1, 0, 127, 128}) {
                veins.add(vein(x, z, 43));
                veins.add(vein(x, z, 128));
            }
        }
        for (int x = -400; x <= 400; x += 3) {
            for (int z = -300; z <= 300; z += 7) {
                assertSame(new ColumnPos(x, z));
            }
        }
    }

    @Test
    void followsVeinsAddedBetweenSearches() {
        for (int round = 0; round < 300; round++) {
            scatter(random.nextInt(20), 2000);
            for (int i = 0; i < 50; i++) {
                assertSame(new ColumnPos(random.nextInt(4000) - 2000, random.nextInt(4000) - 2000));
            }
        }
    }

    @Test
    void rebuildsWhenVeinsAreRemovedOrReloaded() {
        scatter(2000, 1500);
        assertSame(new ColumnPos(0, 0));
        for (int round = 0; round < 60; round++) {
            veins.remove(random.nextInt(veins.size()));
            scatter(round % 3, 1500);
            for (int i = 0; i < 60; i++) {
                assertSame(new ColumnPos(random.nextInt(3000) - 1500, random.nextInt(3000) - 1500));
            }
        }
        veins.clear();
        assertSame(new ColumnPos(0, 0));
        scatter(2000, 1500);
        for (int i = 0; i < 500; i++) {
            assertSame(new ColumnPos(random.nextInt(3000) - 1500, random.nextInt(3000) - 1500));
        }
    }

    @Test
    void aVeinWiderThanACellIsAlwaysThere() {
        scatter(500, 3000);
        veins.add(vein(2000, 2000, 1900));
        veins.add(vein(-900, 100, -700));
        scatter(500, 3000);
        for (int i = 0; i < 3000; i++) {
            assertSame(new ColumnPos(random.nextInt(6000) - 3000, random.nextInt(6000) - 3000));
        }
    }

    @Test
    void theCheckSeesAMissingVein() {
        scatter(3000, 600);
        final ColumnPos position = new ColumnPos(10, 10);
        index.follow(veins);
        final List<MineralVein> found = index.search(veins, position);
        assertTrue(ArcadiaVeinIndex.holdsEveryMatch(found, veins, position, REACH));
        final List<MineralVein> crossing = matches(found, position, REACH);
        assertFalse(crossing.isEmpty());
        final List<MineralVein> incomplete = new ArrayList<>(found);
        incomplete.remove(crossing.getLast());
        assertFalse(ArcadiaVeinIndex.holdsEveryMatch(incomplete, veins, position, REACH));
        assertFalse(ArcadiaVeinIndex.holdsEveryMatch(found.reversed(), veins, position, REACH));
    }

    private int assertSame(ColumnPos position) {
        index.follow(veins);
        final List<MineralVein> found = index.search(veins, position);
        assertEquals(matches(veins, position, 0), matches(found, position, 0));
        assertEquals(matches(veins, position, REACH), matches(found, position, REACH));
        assertTrue(ArcadiaVeinIndex.holdsEveryMatch(found, veins, position, REACH));
        return matches(found, position, 0).size();
    }

    /** The conditions of {@code getMineralWorldInfo} (reach 0) and {@code generatePotentialVein}. */
    private static List<MineralVein> matches(List<MineralVein> from, ColumnPos position, int radius) {
        return from.stream().filter(vein -> {
            final long dX = vein.getPos().x() - position.x();
            final long dZ = vein.getPos().z() - position.z();
            final long dSq = dX * dX + dZ * dZ;
            return dSq < vein.getRadius() * vein.getRadius() || dSq < radius * radius;
        }).toList();
    }

    private void scatter(int count, int range) {
        for (int i = 0; i < count; i++) {
            veins.add(vein(random.nextInt(2 * range) - range, random.nextInt(2 * range) - range, 12 + random.nextInt(32)));
        }
    }

    private static MineralVein vein(int x, int z, int radius) {
        return new MineralVein(new ColumnPos(x, z), ResourceLocation.parse("immersiveengineering:mineral/test"), radius);
    }
}
