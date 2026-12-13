package dev.deutschquest.rogue;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What makes the camp look like one place: every building taken from another mod's structure files is re-skinned to the camp's wood (spruce, like the hall and
 * the palisade), and fences, panes, walls and stairs are given the shapes their neighbours call for.
 *
 * The second part is a fix for blocks that were set one by one: a block set with no update does not look at its neighbours (only they look at it), so a row of
 * fences placed in order is joined in one direction only and looks broken. Every pass over the camp ends with {@link #shapes}.
 */
final class Skin {
    private Skin() {}

    /** The wood families that are replaced by spruce, with every kind of block they come in. */
    private static final Pattern WOOD = Pattern.compile("^(stripped_)?(oak|birch|jungle|acacia|dark_oak|cherry|mangrove)_(planks|log|wood|slab|stairs|fence|fence_gate|door|trapdoor|button|pressure_plate)$");
    private static final Pattern LEAVES = Pattern.compile("^(oak|birch|jungle|acacia|dark_oak|cherry|mangrove|azalea|flowering_azalea)_leaves$");
    private static final Pattern BED = Pattern.compile("^(?!red_)[a-z_]+_bed$");

    private static final Map<Block, Block> CACHE = new HashMap<>();
    private static final Block NONE = Blocks.BEDROCK; // marks "nothing to replace" in the cache

    /** The block a template's block becomes (the same block if it already fits). */
    static Block map(Block b) {
        Block hit = CACHE.get(b);
        if (hit != null) {
            return hit == NONE ? b : hit;
        }
        Block out = compute(b);
        CACHE.put(b, out == b ? NONE : out);
        return out;
    }

    private static Block compute(Block b) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
        if (!"minecraft".equals(id.getNamespace())) {
            return b;
        }
        String p = id.getPath();
        Matcher m = WOOD.matcher(p);
        if (m.matches()) {
            String to = (m.group(1) == null ? "" : m.group(1)) + "spruce_" + m.group(3);
            return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation("minecraft", to)).orElse(b);
        }
        if (LEAVES.matcher(p).matches()) {
            return Blocks.SPRUCE_LEAVES;
        }
        if (BED.matcher(p).matches()) {
            return Blocks.RED_BED;
        }
        return switch (p) {
            case "black_stained_glass_pane", "red_stained_glass_pane" -> Blocks.GLASS_PANE;
            case "vine" -> Blocks.AIR; // the jungle house is overgrown; the camp is kept tidy
            default -> b;
        };
    }

    /** Re-skins everything in the box. Doors, beds and the like are replaced half by half with the same properties; no neighbour is asked, so nothing pops off. */
    static void apply(ServerLevel l, BoundingBox box) {
        int n = 0;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = l.getBlockState(p);
                    if (s.isAir()) {
                        continue;
                    }
                    Block to = map(s.getBlock());
                    if (to == s.getBlock()) {
                        continue;
                    }
                    l.setBlock(p, carry(s, to), 2 | 16);
                    n++;
                }
            }
        }
        if (n > 0) {
            dev.deutschquest.DeutschQuest.LOGGER.debug("[rogue] {} blocks re-skinned in {}", n, box);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState carry(BlockState from, Block to) {
        BlockState s = to.defaultBlockState();
        for (Property p : from.getProperties()) {
            Property q = to.getStateDefinition().getProperty(p.getName());
            if (q != null && q.getValueClass() == p.getValueClass()) {
                Comparable v = from.getValue(p);
                if (q.getPossibleValues().contains(v)) {
                    s = s.setValue(q, v);
                }
            }
        }
        if (to instanceof LeavesBlock) {
            s = s.setValue(LeavesBlock.PERSISTENT, true); // part of a building, not of a tree
        }
        return s;
    }

    /**
     * Gives fences, panes, bars, walls, gates and stairs in the box the shape their neighbours call for. Run once everything around them stands.
     */
    static int shapes(ServerLevel l, BoundingBox box) {
        int n = 0;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = l.getBlockState(p);
                    Block b = s.getBlock();
                    if (b instanceof CrossCollisionBlock || b instanceof WallBlock || b instanceof StairBlock || b instanceof FenceGateBlock) {
                        BlockState ns = Block.updateFromNeighbourShapes(s, l, p);
                        if (ns != s) {
                            l.setBlock(p, ns, 2 | 16);
                            n++;
                        }
                    }
                }
            }
        }
        return n;
    }
}
