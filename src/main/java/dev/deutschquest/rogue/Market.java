package dev.deutschquest.rogue;

import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The market on the east side of the camp (from camp tier 2). It is a paved street with room for several stands, all looking west to the plaza; today only the
 * first one is built: the Händler's stand. More stands go into the other slots later ({@link #SLOTS}): the pads are already paved and marked with posts.
 */
final class Market {
    /** The middle line of the stands (x) and the middle of each slot (z). */
    static final int X = 25;
    static final int[] SLOTS = {-8, -17, -26};

    private Market() {}

    /** How many stands the camp has at this tier. */
    static int stands(int tier) {
        return tier >= 2 ? 1 : 0;
    }

    /** The street's box (also used for the path to it). */
    static BoundingBox box() {
        return new BoundingBox(X - 6, Camp.GROUND, SLOTS[SLOTS.length - 1] - 4, X + 6, Camp.GROUND + 6, SLOTS[0] + 4);
    }

    static BoundingBox build(ServerLevel l, RogueData d) {
        int z0 = SLOTS[SLOTS.length - 1] - 4;
        int z1 = SLOTS[0] + 4;
        // clear and pave the street: a lane of cobble, gravel and path blocks, edged in stone bricks
        Random rnd = new Random(11);
        for (int x = X - 6; x <= X + 6; x++) {
            for (int z = z0; z <= z1; z++) {
                Camp.clear(l, x, z, Camp.GROUND + 1, Camp.GROUND + 14);
                boolean edge = x == X - 6 || x == X + 6 || z == z0 || z == z1;
                int roll = rnd.nextInt(10);
                Block b = edge ? Blocks.STONE_BRICKS : roll < 4 ? Blocks.DIRT_PATH : roll < 7 ? Blocks.GRAVEL : roll < 9 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT;
                Camp.set(l, x, Camp.GROUND, z, b);
            }
        }
        for (int i = 0; i < SLOTS.length; i++) {
            if (i < stands(Math.max(2, d.tier))) {
                stand(l, d, i);
            } else {
                emptyPlot(l, SLOTS[i]);
            }
        }
        // lamp posts at the street's two ends and between the plots
        for (int z : new int[] {z0 + 1, (SLOTS[0] + SLOTS[1]) / 2, (SLOTS[1] + SLOTS[2]) / 2, z1 - 1}) {
            for (int x : new int[] {X - 5, X + 5}) {
                Camp.fill(l, x, Camp.GROUND + 1, z, x, Camp.GROUND + 3, z, Blocks.SPRUCE_FENCE);
                Camp.set(l, x, Camp.GROUND + 4, z, Blocks.LANTERN);
            }
        }
        Labels.add(d, "house:market", new BlockPos(X - 7, Camp.GROUND + 1, SLOTS[0]), 3.3, "Marktplatz", "Händler: Beute gegen Münzen", 1.25f);
        d.setDirty();
        return new BoundingBox(X - 6, Camp.GROUND, z0, X + 6, Camp.GROUND + 6, z1);
    }

    /** A further stand is opened on a waiting plot (slot 1 or 2), when the camp has built it. */
    static void addStall(ServerLevel l, RogueData d, int slot) {
        stand(l, d, slot);
    }

    /** Where the keeper of a stall stands, looking west. */
    static BlockPos keeperAt(int slot) {
        return new BlockPos(X, Camp.GROUND + 1, SLOTS[slot]);
    }

    /** A plot that is waiting for a stand: a paved square of polished stone with a post and a lantern at each corner. */
    private static void emptyPlot(ServerLevel l, int cz) {
        for (int x = X - 3; x <= X + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                Camp.set(l, x, Camp.GROUND, z, Blocks.POLISHED_ANDESITE);
            }
        }
        for (int sx : new int[] {-3, 3}) {
            for (int sz : new int[] {-3, 3}) {
                Camp.fill(l, X + sx, Camp.GROUND + 1, cz + sz, X + sx, Camp.GROUND + 2, cz + sz, Blocks.SPRUCE_FENCE);
                Camp.set(l, X + sx, Camp.GROUND + 3, cz + sz, Blocks.LANTERN);
            }
        }
    }

    /**
     * One stand, looking west: a counter on the west side, a back wall with goods on the east side, four posts and a striped awning. The Händler stands behind the
     * counter. (Slot 0 is the Händler's; further slots get their own keeper and station later.)
     */
    private static void stand(ServerLevel l, RogueData d, int slot) {
        int cz = SLOTS[slot];
        int g = Camp.GROUND;
        for (int x = X - 3; x <= X + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                Camp.set(l, x, g, z, Blocks.SPRUCE_PLANKS);
            }
        }
        for (int z = cz - 3; z <= cz + 3; z++) {
            Camp.set(l, X - 2, g + 1, z, Blocks.SPRUCE_PLANKS); // the counter
            Camp.set(l, X + 3, g + 1, z, Blocks.SPRUCE_PLANKS); // the back wall
            Camp.set(l, X + 3, g + 2, z, Blocks.SPRUCE_PLANKS);
            Camp.set(l, X + 3, g + 3, z, Blocks.SPRUCE_PLANKS);
            for (int x = X - 3; x <= X + 3; x++) { // the awning in red and white stripes
                Camp.set(l, x, g + 4, z, (z - cz) % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
            }
        }
        for (int x = X - 1; x <= X + 2; x++) { // rails on both sides keep the keeper's space closed
            Camp.set(l, x, g + 1, cz - 3, Blocks.SPRUCE_FENCE);
            Camp.set(l, x, g + 1, cz + 3, Blocks.SPRUCE_FENCE);
        }
        for (int sx : new int[] {-3, 3}) {
            for (int sz : new int[] {-3, 3}) {
                Camp.fill(l, X + sx, g + 1, cz + sz, X + sx, g + 3, cz + sz, Blocks.SPRUCE_LOG);
            }
        }
        // the goods: hay, melons and pumpkins on the counter's ends and in front of the back wall
        Camp.set(l, X - 2, g + 2, cz - 2, Blocks.MELON);
        Camp.set(l, X - 2, g + 2, cz + 2, Blocks.PUMPKIN);
        Camp.set(l, X + 2, g + 1, cz - 2, Blocks.HAY_BLOCK);
        Camp.set(l, X + 2, g + 1, cz + 2, Blocks.HAY_BLOCK);
        Camp.set(l, X + 2, g + 1, cz, Blocks.COMPOSTER);
        Camp.set(l, X + 2, g + 2, cz - 2, Blocks.MELON);
        Camp.set(l, X, g + 3, cz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        if (slot == 0) {
            d.shopNpc = new BlockPos(X, g + 1, cz);
            d.shopYaw = Direction.WEST.toYRot();
        }
    }
}
