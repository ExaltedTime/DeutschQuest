package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * Hangs paintings on the inside walls of a box (a camp building or a generated structure). A spot is a floor tile with two free blocks above it, a roof within a few
 * blocks (so the room is indoors) and a solid wall behind it. The game picks the largest picture that fits the wall ({@link Painting#create}). Paintings keep their
 * distance from each other, and the number per box is limited.
 */
final class Paintings {
    /** Blocks between two paintings. */
    private static final int SPACING = 3;
    /** Most chunks that are scanned for one structure (a very large one is hung only around its middle). */
    private static final int MAX_CHUNKS = 7;

    private Paintings() {}

    /** Takes the paintings in the box down (a camp that is built again does not get its pictures twice). */
    static void clear(ServerLevel l, BoundingBox box) {
        for (Painting p : l.getEntitiesOfClass(Painting.class, new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1))) {
            p.discard();
        }
    }

    /** Hangs up to {@code max} paintings inside the box and returns how many hang there now. */
    static int hang(ServerLevel l, BoundingBox box, int max, Random rnd) {
        BoundingBox scan = limit(box);
        List<Object[]> spots = new ArrayList<>();
        for (int x = scan.minX(); x <= scan.maxX(); x++) {
            for (int z = scan.minZ(); z <= scan.maxZ(); z++) {
                for (int y = scan.minY(); y <= scan.maxY(); y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (!l.getBlockState(at).isAir() || !l.getBlockState(at.above()).isAir() || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP) || !roofed(l, at)) {
                        continue;
                    }
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos wall = at.above().relative(dir.getOpposite());
                        BlockState ws = l.getBlockState(wall);
                        if (ws.isFaceSturdy(l, wall, dir) && ws.getFluidState().isEmpty()) {
                            spots.add(new Object[] {at.above(), dir});
                        }
                    }
                }
            }
        }
        Collections.shuffle(spots, rnd);
        int n = 0;
        List<BlockPos> hung = new ArrayList<>();
        for (Object[] s : spots) {
            if (n >= max) {
                break;
            }
            BlockPos at = (BlockPos) s[0];
            if (hung.stream().anyMatch(h -> h.distManhattan(at) < SPACING)) {
                continue;
            }
            var painting = Painting.create(l, at, (Direction) s[1]);
            if (painting.isPresent()) {
                l.addFreshEntity(painting.get());
                hung.add(at);
                n++;
            }
        }
        return n;
    }

    /** A roof within five blocks above the free tile: it is a room, not the open air. */
    private static boolean roofed(ServerLevel l, BlockPos at) {
        for (int i = 2; i <= 5; i++) {
            if (!l.getBlockState(at.above(i)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static BoundingBox limit(BoundingBox box) {
        int half = MAX_CHUNKS * 8;
        int cx = box.getCenter().getX();
        int cz = box.getCenter().getZ();
        return new BoundingBox(Math.max(box.minX(), cx - half), box.minY(), Math.max(box.minZ(), cz - half), Math.min(box.maxX(), cx + half), box.maxY(), Math.min(box.maxZ(), cz + half));
    }
}
