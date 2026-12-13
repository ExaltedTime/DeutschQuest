package dev.deutschquest.rogue;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where something can stand in an expedition dimension. In the Overworld and the End the ground is the top of the column (a height query finds it); in the Nether
 * the top of a column is the bedrock roof, so the column is searched from below the roof downwards for a floor with room above it, away from lava, and the
 * floor nearest to the height wanted is taken.
 */
final class Ground {
    private Ground() {}

    /** True in a dimension with a roof (the Nether): a height query would return the top of the roof there. */
    static boolean roofed(ServerLevel level) {
        return level.dimensionType().hasCeiling();
    }

    /**
     * The free block above the ground in the column x, z (a place for feet), or null if the column has none: no ground at all (the void between End islands),
     * lava underneath, or (under a roof) no floor with two free blocks above it and no lava next to it. {@code aroundY} is the height wanted; it only matters
     * under a roof, where a column has several floors.
     */
    static BlockPos floor(ServerLevel level, int x, int z, int aroundY) {
        level.getChunk(x >> 4, z >> 4);
        int min = level.getMinBuildHeight() + 2;
        if (!roofed(level)) {
            BlockPos g = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (g.getY() <= min || level.getBlockState(g.below()).getFluidState().is(FluidTags.LAVA)) {
                return null;
            }
            return g;
        }
        int top = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 6;
        BlockPos best = null;
        for (int y = top; y > level.getSeaLevel() + 1; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (standable(level, p) && (best == null || Math.abs(y - aroundY) < Math.abs(best.getY() - aroundY))) {
                best = p;
            }
        }
        return best;
    }

    /** A solid floor under p, two free blocks from p up, and no lava or fire in the block around it. */
    static boolean standable(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        if (below.getCollisionShape(level, p.below()).isEmpty() || !below.getFluidState().isEmpty() || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.CACTUS)) {
            return false;
        }
        if (!free(level, p) || !free(level, p.above())) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos q = p.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(q);
                    if (s.getFluidState().is(FluidTags.LAVA) || s.is(net.minecraft.tags.BlockTags.FIRE)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty();
    }
}
