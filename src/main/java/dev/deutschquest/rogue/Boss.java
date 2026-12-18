package dev.deutschquest.rogue;

import java.util.Random;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.campaign.Family;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The arenas of the two fights: a platform built for one boss. The Ender Dragon gets the vanilla layout (an island in the middle of the world, ten obsidian pillars
 * with healing crystals, three of them caged) because the dragon's flight path circles the world's origin; the Wither gets a wide stone platform in the Nether.
 * The creature itself is created by the objective (a hunt of the key {@code dragon} or {@code wither}); nothing here forces a summon in the camp.
 */
final class Boss {
    private Boss() {}

    static final int ISLAND = 50;
    static final int FLOOR = 64;

    /** Builds the platform, fills in the run's place, box, border and landing. Returns an error text or null. */
    static String prepare(ServerLevel arena, Family f, Random rnd, Missions.Run st) {
        boolean dragon = f.id().equals("dragon");
        int radius = dragon ? ISLAND : 34;
        BlockPos mid = new BlockPos(0, FLOOR, 0);
        // the chunks of the platform
        for (int cx = -(radius >> 4) - 1; cx <= (radius >> 4) + 1; cx++) {
            for (int cz = -(radius >> 4) - 1; cz <= (radius >> 4) + 1; cz++) {
                arena.getChunk(cx, cz);
            }
        }
        // clear the air above (the land of the arena may have an island of its own here), then lay the platform
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.hypot(x, z);
                if (d > radius) {
                    continue;
                }
                for (int y = FLOOR + 1; y <= (dragon ? 150 : 110); y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!arena.getBlockState(p).isAir()) {
                        arena.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                int depth = (int) Math.max(3, 8 - d / 8);
                for (int y = FLOOR - depth; y <= FLOOR; y++) {
                    arena.setBlock(new BlockPos(x, y, z), dragon ? Blocks.END_STONE.defaultBlockState() : (y == FLOOR ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState()), 2);
                }
            }
        }
        if (dragon) {
            pillars(arena, rnd);
        }
        int ez = radius - 6;
        BlockPos extract = new BlockPos(0, FLOOR + 1, ez);
        st.extract = extract;
        st.facing = 180f; // looking north, towards the middle
        BoundingBox box = new BoundingBox(-radius, FLOOR - 4, -radius, radius, FLOOR + 40, radius);
        st.box = box;
        st.center = mid;
        st.startChunk = new ChunkPos(0, 0);
        st.half = radius + 70;
        st.borderCenter = mid;
        st.sites.clear();
        st.sites.add(new Missions.Place("dq:boss", box, mid, "main", st.startChunk));
        Dims.border(arena, 0.5, 0.5, 2 * st.half);
        DeutschQuest.LOGGER.info("[campaign] boss arena for {} built, extraction at {}", f.id(), extract);
        return null;
    }

    /** Ten obsidian pillars of the vanilla heights, each with a crystal on a bedrock cap; the three tallest-but-one are caged. */
    private static void pillars(ServerLevel arena, Random rnd) {
        for (int i = 0; i < 10; i++) {
            double a = 2 * Math.PI * i / 10;
            int cx = (int) Math.round(42 * Math.cos(a));
            int cz = (int) Math.round(42 * Math.sin(a));
            int r = 2 + i / 3;
            int top = 76 + i * 3;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r + 1) {
                        for (int y = FLOOR + 1; y <= top; y++) {
                            arena.setBlock(new BlockPos(cx + x, y, cz + z), Blocks.OBSIDIAN.defaultBlockState(), 2);
                        }
                    }
                }
            }
            BlockPos cap = new BlockPos(cx, top + 1, cz);
            arena.setBlock(cap, Blocks.BEDROCK.defaultBlockState(), 2);
            arena.setBlock(cap.above(), Blocks.FIRE.defaultBlockState(), 2);
            if (i % 3 == 2) { // a cage of bars around the crystal
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                            for (int y = 1; y <= 3; y++) {
                                arena.setBlock(cap.offset(x, y, z), Blocks.IRON_BARS.defaultBlockState(), 2);
                            }
                        }
                    }
                }
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        arena.setBlock(cap.offset(x, 4, z), Blocks.IRON_BARS.defaultBlockState(), 2);
                    }
                }
            }
            EndCrystal crystal = EntityType.END_CRYSTAL.create(arena);
            if (crystal != null) {
                crystal.moveTo(cap.getX() + 0.5, cap.getY() + 1, cap.getZ() + 0.5, 0f, 0f);
                crystal.setShowBottom(false);
                crystal.addTag("dq_boss_part");
                arena.addFreshEntity(crystal);
            }
        }
    }

    /** The reward of the dragon fight that stays in the world: the egg, on a plinth in the middle. */
    static void trophy(ServerLevel arena) {
        arena.setBlock(new BlockPos(0, FLOOR + 1, 0), Blocks.BEDROCK.defaultBlockState(), 2);
        arena.setBlock(new BlockPos(0, FLOOR + 2, 0), Blocks.DRAGON_EGG.defaultBlockState(), 2);
    }
}
