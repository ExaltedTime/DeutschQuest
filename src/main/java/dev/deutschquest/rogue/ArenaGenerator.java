package dev.deutschquest.rogue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The terrain of an expedition dimension: exactly that of the dimension it stands for (the Overworld's, the Nether's or the End's noise settings and biomes, as the data pack names them), but no structure ever generates by itself. The one structure of
 * a mission is created at a chosen place (see {@link Plan}), so around it there is plain land and nothing else that looks reachable but is not part of the job.
 */
public final class ArenaGenerator extends NoiseBasedChunkGenerator {
    public static final Codec<ArenaGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings))
            .apply(i, i.stable(ArenaGenerator::new)));

    /** The structure of the current mission and where its start lies: the one thing this generator creates. */
    public record Plan(Structure structure, StructureStart start) {}

    /** Every arena generator that exists (one per expedition dimension: the Overworld, the Nether and the End arena), so that all plans can be dropped at once. */
    private static final java.util.Set<ArenaGenerator> ALL = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    private volatile java.util.List<Plan> plans = java.util.List.of();

    /** Sets the plan of this arena's generator (null for none). Other generators are not touched: each dimension has its own. */
    public static void plan(ChunkGenerator generator, Plan p) {
        plans(generator, p == null ? java.util.List.of() : java.util.List.of(p));
    }

    /** Several structures at once (an exploration has up to four points of interest). */
    public static void plans(ChunkGenerator generator, java.util.List<Plan> list) {
        if (generator instanceof ArenaGenerator a) {
            a.plans = java.util.List.copyOf(list);
        }
    }

    /** Drops the plans of all arenas. */
    public static void clearAll() {
        synchronized (ALL) {
            ALL.forEach(a -> a.plans = java.util.List.of());
        }
    }

    public ArenaGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
        super(biomes, settings);
        ALL.add(this);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void createStructures(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager manager, ChunkAccess chunk, StructureTemplateManager templates) {
        for (Plan p : this.plans) {
            if (chunk.getPos().equals(p.start().getChunkPos())) {
                chunk.setStartForStructure(p.structure(), p.start());
            }
        }
    }
}
