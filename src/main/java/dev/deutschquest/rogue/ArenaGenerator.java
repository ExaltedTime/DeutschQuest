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
 * The terrain of the expedition dimension: exactly the overworld's (same noise settings, same biomes), but no structure ever generates by itself. The one structure of
 * a mission is created at a chosen place (see {@link Plan}), so around it there is plain land and nothing else that looks reachable but is not part of the job.
 */
public final class ArenaGenerator extends NoiseBasedChunkGenerator {
    public static final Codec<ArenaGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings))
            .apply(i, i.stable(ArenaGenerator::new)));

    /** The structure of the current mission and where its start lies: the one thing this generator creates. */
    public record Plan(Structure structure, StructureStart start) {}

    private static volatile Plan plan;

    public static void plan(Plan p) {
        plan = p;
    }

    public ArenaGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
        super(biomes, settings);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void createStructures(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager manager, ChunkAccess chunk, StructureTemplateManager templates) {
        Plan p = plan;
        if (p != null && chunk.getPos().equals(p.start().getChunkPos())) {
            chunk.setStartForStructure(p.structure(), p.start());
        }
    }
}
