package com.teamarcadia.arcadiatweaks.neoforge.botania;

import com.teamarcadia.arcadiatweaks.common.modules.botania.BotaniaTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * The blocks around a flower in the order of {@link BlockPos#betweenClosed}, without those the flower would look at
 * and leave alone. A section whose palette holds no wanted block is passed over at once.
 *
 * <p>Each block is read when the loop gets to it, so it sees what the flower changed on the way. Every chunk the
 * flower would read is still asked for: that is what keeps it loaded.
 *
 * @author vyrriox
 */
public final class FlowerScan implements Iterable<BlockPos> {

    private final Level level;
    private final BlockPos from;
    private final BlockPos to;
    private final Predicate<BlockState> wanted;
    private final boolean sphere;

    private FlowerScan(Level level, BlockPos from, BlockPos to, Predicate<BlockState> wanted, boolean sphere) {
        this.level = level;
        this.from = from;
        this.to = to;
        this.wanted = wanted;
        this.sphere = sphere;
    }

    public static Iterable<BlockPos> box(Level level, BlockPos from, BlockPos to, Predicate<BlockState> wanted) {
        BotaniaTweaks.flowerScans++;
        return new FlowerScan(level, from, to, wanted, false);
    }

    /** Only the blocks closer to the centre of this cube than half its width. */
    public static Iterable<BlockPos> sphere(Level level, BlockPos from, BlockPos to, Predicate<BlockState> wanted) {
        BotaniaTweaks.flowerScans++;
        return new FlowerScan(level, from, to, wanted, true);
    }

    @Override
    public Iterator<BlockPos> iterator() {
        return new Scan();
    }

    private final class Scan implements Iterator<BlockPos> {

        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private int x;
        private int y = from.getY();
        private int z = from.getZ();
        private int rowEnd;
        private boolean found;

        Scan() {
            startRow();
        }

        @Override
        public boolean hasNext() {
            while (!found && z <= to.getZ()) {
                if (x > rowEnd) {
                    nextRow();
                } else {
                    searchSection();
                }
            }
            return found;
        }

        @Override
        public BlockPos next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            found = false;
            return pos.set(x++, y, z);
        }

        /** Moves x to the next wanted block of the row in this section, or past the section. */
        private void searchSection() {
            final LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
            final LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
            final int end = Math.min(rowEnd, x | 15);
            if (section.hasOnlyAir() || !section.maybeHas(wanted)) {
                x = end + 1;
                return;
            }
            while (x <= end) {
                if (wanted.test(section.getBlockState(x & 15, y & 15, z & 15))) {
                    found = true;
                    return;
                }
                x++;
            }
        }

        private void nextRow() {
            if (++y > to.getY()) {
                y = from.getY();
                z++;
            }
            startRow();
        }

        private void startRow() {
            x = from.getX();
            rowEnd = level.isOutsideBuildHeight(y) ? x - 1 : to.getX();
            if (sphere) {
                final int radius = (to.getX() - from.getX()) / 2;
                final int dy = y - from.getY() - radius;
                final int dz = z - from.getZ() - radius;
                final int reach = halfWidth(radius * radius - dy * dy - dz * dz);
                x += radius - reach;
                rowEnd = Math.min(rowEnd, x + 2 * reach);
            }
        }

        /** Largest n with n * n < limit, or -1. */
        private static int halfWidth(int limit) {
            return limit <= 0 ? -1 : Mth.ceil(Math.sqrt(limit)) - 1;
        }
    }
}
