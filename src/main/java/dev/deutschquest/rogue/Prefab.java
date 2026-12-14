package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Places a ready-made building from another mod's structure files (adorabuild and the like) into the camp, turned so that its front looks where we want it to.
 * Those buildings are made by people who can build; ours would not look as good. The mods stay user-installed: nothing of theirs is shipped, a missing file simply
 * means the caller builds its own fallback.
 *
 * A template's lowest layer (y 0) is the ground, so it is placed with that layer on the camp's surface block.
 */
final class Prefab {
    private Prefab() {}

    /** A building that was placed: its box, how it was turned and where it stands. */
    record Placed(String id, BoundingBox box, StructurePlaceSettings settings, BlockPos origin, Direction front) {
        /** The world position of a position given in the template's own coordinates. */
        BlockPos world(BlockPos local) {
            return StructureTemplate.calculateRelativePosition(settings, local).offset(origin);
        }

        List<BlockPos> find(ServerLevel l, Predicate<BlockState> what, int maxAboveGround, int max) {
            List<BlockPos> out = new ArrayList<>();
            int top = Math.min(box.maxY(), Camp.GROUND + maxAboveGround);
            for (int y = Camp.GROUND; y <= top && out.size() < max; y++) {
                for (int x = box.minX(); x <= box.maxX() && out.size() < max; x++) {
                    for (int z = box.minZ(); z <= box.maxZ() && out.size() < max; z++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (what.test(l.getBlockState(p))) {
                            out.add(p);
                        }
                    }
                }
            }
            return out;
        }

        /** The middle of the outer edge at the front, one block outside the box, at standing height. */
        BlockPos frontPoint(int out) {
            int cx = (box.minX() + box.maxX()) / 2;
            int cz = (box.minZ() + box.maxZ()) / 2;
            return switch (front) {
                case SOUTH -> new BlockPos(cx, Camp.GROUND + 1, box.maxZ() + out);
                case NORTH -> new BlockPos(cx, Camp.GROUND + 1, box.minZ() - out);
                case EAST -> new BlockPos(box.maxX() + out, Camp.GROUND + 1, cz);
                default -> new BlockPos(box.minX() - out, Camp.GROUND + 1, cz);
            };
        }
    }

    static boolean has(ServerLevel l, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && l.getStructureManager().get(rl).isPresent();
    }

    /** Where the template would stand (nothing is built): its box, rotation and origin. Null if the file is not there. */
    static Placed at(ServerLevel l, String id, int cx, int cz, Direction front, Direction localFront) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Optional<StructureTemplate> t = rl == null ? Optional.empty() : l.getStructureManager().get(rl);
        if (t.isEmpty()) {
            return null;
        }
        Rotation rot = Rotation.NONE;
        for (Rotation r : Rotation.values()) {
            if (r.rotate(localFront) == front) {
                rot = r;
                break;
            }
        }
        StructurePlaceSettings s = new StructurePlaceSettings().setRotation(rot).setIgnoreEntities(true);
        BoundingBox rel = t.get().getBoundingBox(s, BlockPos.ZERO);
        BlockPos origin = new BlockPos(cx - (rel.minX() + rel.maxX()) / 2, Camp.GROUND, cz - (rel.minZ() + rel.maxZ()) / 2);
        return new Placed(id, t.get().getBoundingBox(s, origin), s, origin, front);
    }

    /**
     * Places the template with its centre at (cx, cz). {@code localFront} is the side its door is on in the file, {@code front} the way it must look in the camp.
     * Returns null if the file is not there (the other mod is not installed).
     */
    static Placed place(ServerLevel l, String id, int cx, int cz, Direction front, Direction localFront) {
        Placed pl = at(l, id, cx, cz, front, localFront);
        if (pl == null) {
            return null;
        }
        Optional<StructureTemplate> t = l.getStructureManager().get(ResourceLocation.tryParse(id));
        StructurePlaceSettings s = pl.settings();
        BlockPos origin = pl.origin();
        BoundingBox box = pl.box();
        // clear the ground for it and a block around it
        for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) {
            for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) {
                l.setBlock(new BlockPos(x, Camp.GROUND, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = Camp.GROUND + 1; y <= box.maxY() + 3; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!l.getBlockState(p).isAir()) {
                        l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        boolean ok = t.get().placeInWorld(l, origin, origin, s, l.getRandom(), 2);
        if (!ok) {
            DeutschQuest.LOGGER.warn("[rogue] the building {} could not be placed", id);
            return null;
        }
        Skin.apply(l, box); // one wood for the whole camp
        // tidy: no loot and no stray items from the file, grass on the top layer
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                BlockPos g = new BlockPos(x, Camp.GROUND, z);
                if (l.getBlockState(g).is(Blocks.DIRT)) {
                    l.setBlock(g, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                }
                for (int y = Camp.GROUND + 1; y <= box.maxY(); y++) {
                    BlockEntity be = l.getBlockEntity(new BlockPos(x, y, z));
                    if (be instanceof RandomizableContainerBlockEntity rc) {
                        rc.setLootTable(null, 0L);
                        rc.clearContent();
                    } else if (be instanceof net.minecraft.world.level.block.entity.LecternBlockEntity lectern && lectern.hasBook()) {
                        lectern.clearContent(); // the file's book: it would be thrown out when the lectern is replaced or broken
                    }
                }
            }
        }
        DeutschQuest.LOGGER.info("[rogue] camp building {} placed at {} (front {})", id, box, front);
        return new Placed(id, box, s, origin, front);
    }
}
