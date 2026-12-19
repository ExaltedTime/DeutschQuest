package dev.deutschquest.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.deutschquest.mixin.StructurePlacementAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * How rare each kind of structure is in one dimension, worked out from how it is placed: the area (in chunks squared) that one placement point of its set
 * stands for, {@code spacing² / frequency}.
 * <ul>
 *   <li>tier 0 (common): fewer than {@link #COMMON_AREA} chunks² per placement: ruins, shrines, cabins. They give way to everything else.</li>
 *   <li>tier 1: in between.</li>
 *   <li>tier 2 (landmark): at least the configured area (default 900 = one per 30 x 30 chunks), strongholds, and everything listed in the settings:
 *       villages, ancient cities, mansions, DeutschQuest's own sites. Never cancelled for overlapping a more common structure, and common ones keep away
 *       from the places where one of them is about to appear.</li>
 * </ul>
 */
public final class Tiers {
    public static final double COMMON_AREA = 150;

    /** A set of landmark structures: where its next placement points are, and which biomes it needs. */
    public record Landmark(int index, StructureSet set, StructurePlacement placement, List<HolderSet<Biome>> biomes) {}

    /** The pieces a landmark would get at one placement point (an empty array: nothing is generated there). */
    private static final int MAX_PREDICTED = 4096;
    /** Least recently used first; bounded so that a long journey does not keep every landmark ever predicted. */
    private final Map<Long, BoundingBox[][]> predicted = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, BoundingBox[][]> eldest) {
            return size() > MAX_PREDICTED;
        }
    });
    private static final BoundingBox[][] NOTHING = new BoundingBox[0][];

    /** Everything needed to work out a structure start ahead of time, as the game itself would later. */
    public record World(RegistryAccess registries, ChunkGeneratorStructureState state, ChunkGenerator generator, StructureTemplateManager templates, LevelHeightAccessor height) {}

    private final Map<Structure, Integer> tiers = new HashMap<>();
    private final List<Landmark> landmarks = new ArrayList<>();

    public static double areaOf(int spacing, float frequency) {
        return (double) spacing * spacing / Math.max(0.001f, Math.min(1f, frequency));
    }

    /** Maps an area to a tier: below {@link #COMMON_AREA} common (0), at least landmarkArea a landmark (2), else 1. */
    public static int tierForArea(double area, double landmarkArea) {
        return area < COMMON_AREA ? 0 : area >= landmarkArea ? 2 : 1;
    }

    public static Tiers build(ChunkGeneratorStructureState state, Registry<Structure> structures, double landmarkArea, List<String> landmarkIds, List<String> commonIds) {
        Tiers t = new Tiers();
        for (Holder<StructureSet> holder : state.possibleStructureSets()) {
            StructureSet set = holder.value();
            StructurePlacement pl = set.placement();
            int base;
            if (pl instanceof ConcentricRingsStructurePlacement) {
                base = 2;
            } else if (pl instanceof RandomSpreadStructurePlacement rs) {
                base = tierForArea(areaOf(rs.spacing(), ((StructurePlacementAccessor) pl).dq$frequency()), landmarkArea);
            } else {
                base = 1;
            }
            Set<Structure> members = new HashSet<>();
            List<HolderSet<Biome>> biomes = new ArrayList<>();
            int top = 0;
            for (StructureSet.StructureSelectionEntry e : set.structures()) {
                Structure s = e.structure().value();
                ResourceLocation id = structures.getKey(s);
                int tier = base;
                if (id != null) {
                    String name = id.toString();
                    if (matches(landmarkIds, name)) {
                        tier = 2;
                    } else if (matches(commonIds, name)) {
                        tier = 0;
                    }
                }
                t.tiers.merge(s, tier, Math::max);
                members.add(s);
                biomes.add(s.biomes());
                top = Math.max(top, t.tiers.get(s));
            }
            if (top == 2) {
                t.landmarks.add(new Landmark(t.landmarks.size(), set, pl, biomes));
            }
        }
        return t;
    }

    public int tierOf(Structure s) {
        return tiers.getOrDefault(s, 1);
    }

    public List<Landmark> landmarks() {
        return landmarks;
    }

    /**
     * True when a landmark that is about to be placed within {@code reach} blocks would really touch the given pieces. Where the placement points are comes
     * from the placement itself (so any placement type works); what would stand there is worked out by running the structure's own generator ahead of time,
     * exactly as the game will do when it reaches that chunk (the result is remembered, so every point is worked out once).
     */
    public boolean touchesLandmark(World w, BoundingBox[] pieces, BoundingBox box, int reach, int margin) {
        int x0 = (box.minX() - reach) >> 4;
        int x1 = (box.maxX() + reach) >> 4;
        int z0 = (box.minZ() - reach) >> 4;
        int z1 = (box.maxZ() + reach) >> 4;
        long seed = w.state().getLevelSeed();
        for (Landmark lm : landmarks) {
            StructurePlacement pl = lm.placement();
            List<ChunkPos> points = new ArrayList<>();
            if (pl instanceof RandomSpreadStructurePlacement rs) {
                int sp = rs.spacing();
                for (int cx = Math.floorDiv(x0, sp); cx <= Math.floorDiv(x1, sp); cx++) {
                    for (int cz = Math.floorDiv(z0, sp); cz <= Math.floorDiv(z1, sp); cz++) {
                        ChunkPos c = rs.getPotentialStructureChunk(seed, cx * sp, cz * sp);
                        if (c.x >= x0 && c.x <= x1 && c.z >= z0 && c.z <= z1) {
                            points.add(c);
                        }
                    }
                }
            } else if (pl instanceof ConcentricRingsStructurePlacement ring) {
                for (ChunkPos c : w.state().getRingPositionsFor(ring)) {
                    if (c.x >= x0 && c.x <= x1 && c.z >= z0 && c.z <= z1) {
                        points.add(c);
                    }
                }
            } else if ((long) (x1 - x0 + 1) * (z1 - z0 + 1) <= 400) {
                for (int cx = x0; cx <= x1; cx++) {
                    for (int cz = z0; cz <= z1; cz++) {
                        points.add(new ChunkPos(cx, cz));
                    }
                }
            }
            for (ChunkPos c : points) {
                if (!pl.isStructureChunk(w.state(), c.x, c.z) || !biomeFits(w.state(), w.generator().getBiomeSource(), lm, c)) {
                    continue;
                }
                for (BoundingBox[] other : predict(w, lm, c)) {
                    BoundingBox ob = Ledger.union(other);
                    if (!box.intersects(ob.inflatedBy(margin))) {
                        continue;
                    }
                    for (BoundingBox mine : pieces) {
                        for (BoundingBox theirs : other) {
                            if (mine.inflatedBy(margin).intersects(theirs)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /** What the game will build at this placement point of the set (nothing, or one structure), worked out the way ChunkGenerator.createStructures does it. */
    private BoundingBox[][] predict(World w, Landmark lm, ChunkPos c) {
        long key = ((long) lm.index() << 52) ^ ((long) c.x << 26) ^ (c.z & 0x3ffffffL);
        BoundingBox[][] known = predicted.get(key);
        if (known != null) {
            return known;
        }
        BoundingBox[][] result = NOTHING;
        try {
            List<StructureSet.StructureSelectionEntry> list = lm.set().structures();
            long seed = w.state().getLevelSeed();
            StructureStart start = null;
            if (list.size() == 1) {
                start = startOf(w, list.get(0).structure().value(), c);
            } else {
                List<StructureSet.StructureSelectionEntry> rest = new ArrayList<>(list);
                WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
                random.setLargeFeatureSeed(seed, c.x, c.z);
                int total = 0;
                for (StructureSet.StructureSelectionEntry e : rest) {
                    total += e.weight();
                }
                while (!rest.isEmpty()) {
                    int j = random.nextInt(total);
                    int k = 0;
                    for (StructureSet.StructureSelectionEntry e : rest) {
                        j -= e.weight();
                        if (j < 0) {
                            break;
                        }
                        k++;
                    }
                    StructureSet.StructureSelectionEntry pick = rest.get(k);
                    start = startOf(w, pick.structure().value(), c);
                    if (start != null) {
                        break;
                    }
                    rest.remove(k);
                    total -= pick.weight();
                }
            }
            if (start != null) {
                List<StructurePiece> ps = start.getPieces();
                BoundingBox[] boxes = new BoundingBox[ps.size()];
                for (int i = 0; i < boxes.length; i++) {
                    boxes[i] = ps.get(i).getBoundingBox();
                }
                result = new BoundingBox[][] {boxes};
            }
        } catch (RuntimeException e) {
            result = NOTHING;
        }
        predicted.put(key, result);
        return result;
    }

    private static StructureStart startOf(World w, Structure s, ChunkPos c) {
        StructureStart st = s.generate(w.registries(), w.generator(), w.generator().getBiomeSource(), w.state().randomState(), w.templates(),
                w.state().getLevelSeed(), c, 0, w.height(), s.biomes()::contains);
        return st.isValid() ? st : null;
    }

    /** The biome at the middle of the chunk, near the surface and underground, is one that some structure of the set may use. */
    private static boolean biomeFits(ChunkGeneratorStructureState state, BiomeSource source, Landmark lm, ChunkPos c) {
        int x = QuartPos.fromBlock((c.x << 4) + 8);
        int z = QuartPos.fromBlock((c.z << 4) + 8);
        for (int y : new int[] {64, -16}) {
            Holder<Biome> b = source.getNoiseBiome(x, QuartPos.fromBlock(y), z, state.randomState().sampler());
            for (HolderSet<Biome> set : lm.biomes()) {
                if (set.contains(b)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True if the id equals a pattern or fits one with {@code *} wildcards (for example {@code somemod:*} or {@code somemod:*_minion}). */
    static boolean matches(Iterable<String> patterns, String id) {
        for (String pat : patterns) {
            if (pat.equals(id)) {
                return true;
            }
            if (pat.indexOf('*') >= 0) {
                String regex = java.util.Arrays.stream(pat.split("\\*", -1)).map(java.util.regex.Pattern::quote).collect(java.util.stream.Collectors.joining(".*"));
                if (id.matches(regex)) {
                    return true;
                }
            }
        }
        return false;
    }
}
