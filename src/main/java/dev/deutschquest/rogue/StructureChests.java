package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Control over the containers that a structure was generated with: find them inside a box, choose one by a rule (highest, lowest, farthest from the entrance, nearest to a
 * point) and hide an item in it. The chest is the structure's own, so what the player finds sits where the builders of the place put things (the ship of an end city, the
 * deepest room of a mine), not in a chest of ours. Data files write the rule after the objective: {@code recover:records:2@high}.
 */
final class StructureChests {
    private StructureChests() {}

    /**
     * Whether a container belongs to the structure: inside its box across, and below it down to {@link #DEPTH} blocks. The recorded box of some structures leaves out their
     * cellars (the desert pyramid's four chests lie 7 blocks under the box it reports), and a structure's chests are never far above its roof either.
     */
    static boolean inside(BoundingBox box, BlockPos p) {
        return p.getX() >= box.minX() && p.getX() <= box.maxX() && p.getZ() >= box.minZ() && p.getZ() <= box.maxZ() && p.getY() >= box.minY() - DEPTH && p.getY() <= box.maxY() + 8;
    }

    private static final int DEPTH = 24;

    /** Every chest or barrel that belongs to the structure (see {@link #inside}); the chunks are generated first. */
    static List<BlockPos> find(ServerLevel level, BoundingBox box) {
        List<BlockPos> out = new ArrayList<>();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    if ((be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) && inside(box, be.getBlockPos())) {
                        out.add(be.getBlockPos().immutable());
                    }
                }
            }
        }
        return out;
    }

    /** The comparator that puts the best container for a rule first; {@code from} is where the walk in begins (the landing, or the objective's own spot). */
    static Comparator<BlockPos> rule(String where, BlockPos from) {
        return switch (where) {
            case "high" -> Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed();
            case "low" -> Comparator.comparingInt(BlockPos::getY);
            case "far" -> Comparator.<BlockPos>comparingDouble(p -> p.distSqr(from)).reversed();
            case "near" -> Comparator.comparingDouble(p -> p.distSqr(from));
            default -> Comparator.comparingInt(p -> 0);
        };
    }

    /**
     * The chest to use: the best by the rule among the structure's chests that no other job uses, with a small random choice among the best three so that the same
     * structure does not always hide the item in the same place. Null if the structure holds no free container.
     */
    static BlockPos pick(ServerLevel level, BoundingBox box, String where, BlockPos from, List<BlockPos> taken, Random rnd) {
        List<BlockPos> all = find(level, box);
        all.removeAll(taken);
        if (all.isEmpty()) {
            return null;
        }
        all.sort(rule(where, from));
        return all.get(rnd.nextInt(Math.min(3, all.size())));
    }

    /** Lays a stack on the floor where no container can be used: it never despawns, cannot be destroyed and glows, so it can be found. */
    static void lay(ServerLevel level, BlockPos at, ItemStack stack) {
        level.getChunk(at.getX() >> 4, at.getZ() >> 4);
        net.minecraft.world.entity.item.ItemEntity e = new net.minecraft.world.entity.item.ItemEntity(level, at.getX() + 0.5, at.getY() + 0.25, at.getZ() + 0.5, stack);
        e.setDeltaMovement(0, 0, 0);
        e.setUnlimitedLifetime();
        e.setInvulnerable(true);
        e.setGlowingTag(true);
        level.addFreshEntity(e);
    }

    /** Puts the stacks into free slots of the chest at {@code at}, or over the least useful stack if it is full. False if it is not a container. */
    static boolean hide(ServerLevel level, BlockPos at, List<ItemStack> stacks, Random rnd) {
        if (!(level.getBlockEntity(at) instanceof Container c)) {
            return false;
        }
        for (ItemStack s : stacks) {
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < c.getContainerSize(); i++) {
                if (c.getItem(i).isEmpty()) {
                    free.add(i);
                }
            }
            c.setItem(free.isEmpty() ? rnd.nextInt(c.getContainerSize()) : free.get(rnd.nextInt(free.size())), s);
        }
        c.setChanged();
        return true;
    }
}
