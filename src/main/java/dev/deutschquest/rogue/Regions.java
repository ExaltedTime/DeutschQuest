package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.mojang.datafixers.util.Pair;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.campaign.Family;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Exploration regions: a stretch of the land of one kind (forest, plains, coast, snow, desert), 384 to 512 blocks across, with two to four points of interest chosen
 * from the family's table (an abandoned camp, a village edge, a ruined portal, a wreck). They are real structures of the normal world generator, put down at chosen
 * places by the arena generator, so the rest of the region is plain land. One of them always carries the clue that makes the trip worth it.
 */
final class Regions {
    private Regions() {}

    private static Predicate<Holder<Biome>> home(String region) {
        return switch (region) {
            case "forest" -> b -> b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA);
            case "plains" -> b -> b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS) || b.is(BiomeTags.IS_SAVANNA) || b.is(Biomes.MEADOW);
            case "coast" -> b -> b.is(BiomeTags.IS_BEACH);
            case "snow" -> b -> b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.SNOWY_TAIGA) || b.is(Biomes.SNOWY_SLOPES) || b.is(Biomes.GROVE) || b.is(Biomes.ICE_SPIKES);
            case "desert" -> b -> b.is(Biomes.DESERT) || b.is(Biomes.BADLANDS) || b.is(Biomes.WOODED_BADLANDS) || b.is(Biomes.ERODED_BADLANDS);
            case "crimson" -> b -> b.is(Biomes.CRIMSON_FOREST) || b.is(Biomes.NETHER_WASTES);
            case "basalt" -> b -> b.is(Biomes.BASALT_DELTAS) || b.is(Biomes.NETHER_WASTES);
            case "soul" -> b -> b.is(Biomes.SOUL_SAND_VALLEY) || b.is(Biomes.NETHER_WASTES);
            default -> b -> true;
        };
    }

    /** The wild groups of a region: three to five groups of two to four, as the design asks. Nothing hostile appears there by itself. */
    static Threats.Plan wildPlan(String region) {
        List<Threats.Wild> w = new ArrayList<>();
        Threats.Guard zombie = new Threats.Guard("minecraft:zombie", 3, 1, 1, List.of());
        Threats.Guard skeleton = new Threats.Guard("minecraft:skeleton", 2, 1, 1, List.of());
        switch (region) {
            case "forest" -> {
                w.add(new Threats.Wild(zombie, 2, 60, 170));
                w.add(new Threats.Wild(skeleton, 1, 60, 170));
                w.add(new Threats.Wild(new Threats.Guard("minecraft:pillager", 2, 1, 1, List.of()).withAbilities(Threats.ab("alert", "radius", 24)), 1, 70, 170));
            }
            case "plains" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:pillager", 3, 1, 1, List.of()).withAbilities(Threats.ab("alert", "radius", 24)), 1, 70, 170));
                w.add(new Threats.Wild(zombie, 1, 60, 170));
                w.add(new Threats.Wild(skeleton, 1, 60, 170));
            }
            case "coast" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:drowned", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(zombie.withCount(2), 1, 60, 170));
            }
            case "snow" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:stray", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(zombie.withCount(2), 1, 60, 170));
            }
            case "desert" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:husk", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(skeleton, 1, 60, 170));
            }
            case "crimson" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:piglin", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(new Threats.Guard("minecraft:hoglin", 2, 1, 1, List.of()), 1, 60, 170));
            }
            case "basalt" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:zombified_piglin", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(new Threats.Guard("minecraft:magma_cube", 2, 1, 1, List.of()), 1, 60, 170));
            }
            case "soul" -> {
                w.add(new Threats.Wild(new Threats.Guard("minecraft:skeleton", 3, 1, 1, List.of()), 2, 60, 170));
                w.add(new Threats.Wild(new Threats.Guard("minecraft:wither_skeleton", 2, 1, 1, List.of()), 1, 60, 170));
            }
            default -> w.add(new Threats.Wild(zombie, 2, 60, 170));
        }
        return new Threats.Plan("", false, List.of(), w);
    }

    /** Sets the region up. Fills the run's sites, box, centre, border and landing; returns an error text or null. */
    static String prepare(ServerLevel arena, Family f, Random rnd, Missions.Run st) {
        ChunkGenerator gen = arena.getChunkSource().getGenerator();
        Predicate<Holder<Biome>> home = home(f.region());
        BlockPos center = null;
        for (int attempt = 0; attempt < 10 && center == null; attempt++) {
            BlockPos origin = new BlockPos((rnd.nextInt(400_000) - 200_000) & ~15, 64, (rnd.nextInt(400_000) - 200_000) & ~15);
            Pair<BlockPos, Holder<Biome>> found = arena.findClosestBiome3d(home, origin, attempt < 3 ? 1600 : 3200, 64, 64);
            if (found != null) {
                center = found.getFirst();
            }
        }
        if (center == null) {
            return "Für diese Erkundung wurde kein passendes Gelände gefunden. Versuche es noch einmal.";
        }
        double half = 192 + rnd.nextInt(65); // 384 to 512 blocks across
        int wanted = 2 + rnd.nextInt(3);
        List<Family.Poi> pool = new ArrayList<>(f.pois());
        List<Family.Poi> order = new ArrayList<>();
        // the clue first (a point of interest that holds the way on), then the rest by weight
        List<Family.Poi> clues = new ArrayList<>();
        for (Family.Poi p : pool) {
            if (p.role().equals("clue")) {
                clues.add(p);
            }
        }
        if (clues.isEmpty()) {
            return "Für diese Erkundung fehlt ein Hinweis (siehe Protokoll).";
        }
        order.add(weighted(clues, rnd));
        pool.remove(order.get(0));
        while (!pool.isEmpty()) {
            Family.Poi next = weighted(pool, rnd);
            order.add(next);
            pool.remove(next);
        }
        List<Missions.Place> places = new ArrayList<>();
        List<ArenaGenerator.Plan> plans = new ArrayList<>();
        List<Object[]> natives = new ArrayList<>();
        for (Family.Poi poi : order) {
            if (places.size() >= wanted) {
                break;
            }
            ResourceLocation rl = ResourceLocation.tryParse(poi.site());
            Structure structure = rl == null ? null : arena.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rl);
            if (structure == null) {
                DeutschQuest.LOGGER.warn("[campaign] point of interest {} does not exist in this world", poi.site());
                continue;
            }
            for (int tries = 0; tries < 10; tries++) {
                double rad = 30 + rnd.nextDouble() * Math.max(10, half - 120);
                double a = rnd.nextDouble() * Math.PI * 2;
                BlockPos origin = new BlockPos(center.getX() + (int) (Math.cos(a) * rad), 64, center.getZ() + (int) (Math.sin(a) * rad));
                ChunkPos cp;
                if (st.anyTerrain) { // a place that does not belong where it stands: no home biome is looked for
                    cp = new ChunkPos(origin);
                } else {
                    Pair<BlockPos, Holder<Biome>> found = arena.findClosestBiome3d(b -> structure.biomes().contains(b), origin, 120, 32, 64);
                    if (found == null) {
                        continue;
                    }
                    cp = new ChunkPos(found.getFirst());
                }
                BlockPos mid = new BlockPos(cp.getMiddleBlockX(), 64, cp.getMiddleBlockZ());
                if (Math.hypot(mid.getX() - center.getX(), mid.getZ() - center.getZ()) > half - 56 || apart(places, mid) < 64) {
                    continue;
                }
                StructureStart s = structure.generate(arena.registryAccess(), gen, gen.getBiomeSource(), arena.getChunkSource().randomState(), arena.getStructureManager(), arena.getSeed(), cp, 0, arena,
                        st.anyTerrain ? b -> true : b -> structure.biomes().contains(b));
                if (!s.isValid()) {
                    continue;
                }
                BoundingBox box = Missions.settledBox(arena, poi.site(), s.getBoundingBox());
                places.add(new Missions.Place(poi.site(), box, box.getCenter(), poi.role(), cp));
                plans.add(new ArenaGenerator.Plan(structure, s));
                natives.add(new Object[] {structure, box, poi.site()});
                break;
            }
        }
        boolean hasClue = places.stream().anyMatch(p -> p.role().equals("clue"));
        if (places.size() < 2 || !hasClue) {
            return "In dieser Gegend fanden sich nicht genug Orte. Versuche es noch einmal.";
        }
        ArenaGenerator.plans(gen, plans);
        Threats.beginAll(natives);
        st.sites.clear();
        st.sites.addAll(places);
        Missions.Place primary = places.stream().filter(p -> p.role().equals("clue")).findFirst().orElse(places.get(0));
        st.box = primary.box();
        st.center = primary.center();
        st.startChunk = primary.chunk();
        st.half = half;
        st.borderCenter = center;
        Dims.border(arena, center.getX() + 0.5, center.getZ() + 0.5, 2 * half);
        for (Missions.Place p : places) {
            arena.getChunk(p.center().getX() >> 4, p.center().getZ() >> 4);
        }
        if (!landing(arena, st, rnd)) {
            return "Kein sicherer Landeplatz gefunden. Versuche es noch einmal.";
        }
        return null;
    }

    private static Family.Poi weighted(List<Family.Poi> list, Random rnd) {
        int total = 0;
        for (Family.Poi p : list) {
            total += Math.max(1, p.weight());
        }
        int roll = rnd.nextInt(total);
        for (Family.Poi p : list) {
            roll -= Math.max(1, p.weight());
            if (roll < 0) {
                return p;
            }
        }
        return list.get(0);
    }

    private static double apart(List<Missions.Place> places, BlockPos at) {
        double min = Double.MAX_VALUE;
        for (Missions.Place p : places) {
            min = Math.min(min, Math.hypot(p.center().getX() - at.getX(), p.center().getZ() - at.getZ()));
        }
        return min;
    }

    /** The landing: on the ground, a safe margin (at least 24 blocks) from every point of interest and from the edge, with a view of the middle. */
    private static boolean landing(ServerLevel arena, Missions.Run st, Random rnd) {
        BlockPos c = st.borderCenter;
        for (double r = st.half - 20; r >= 40; r -= 16) {
            for (int i = 0; i < 24; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                int x = c.getX() + (int) (Math.cos(a) * r);
                int z = c.getZ() + (int) (Math.sin(a) * r);
                boolean near = false;
                for (Missions.Place p : st.sites) {
                    near |= p.box().inflatedBy(24).isInside(x, p.box().minY(), z);
                }
                if (near) {
                    continue;
                }
                BlockPos g = Ground.floor(arena, x, z, Ground.roofed(arena) ? 70 : arena.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 64, z)).getY());
                if (g == null || !arena.getBlockState(g.below()).getFluidState().isEmpty()) {
                    continue;
                }
                st.extract = g;
                st.facing = (float) Math.toDegrees(Math.atan2(-(c.getX() - x), c.getZ() - z));
                return true;
            }
        }
        return false;
    }
}
