package dev.deutschquest;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * A jigsaw structure that is only placed on dry land. The ordinary jigsaw type projects its start onto the world surface, which includes the water surface,
 * so a ruin could stand on a lake or river. This wrapper samples the ground around the start (a 3 x 3 grid, {@code check_radius} blocks apart) and gives up
 * if the water surface and the ground differ anywhere: any water within the footprint means no structure here.
 *
 * <p>JSON: {@code {"type": "deutschquest:dry_jigsaw", "check_radius": 14, "jigsaw": { ...the usual minecraft:jigsaw fields, without "type"... }}}.
 */
public final class DryStructure extends Structure {
    public static final Codec<DryStructure> CODEC = RecordCodecBuilder.<DryStructure>mapCodec(i -> i.group(
            JigsawStructure.CODEC.fieldOf("jigsaw").forGetter(s -> s.inner),
            Codec.intRange(0, 64).optionalFieldOf("check_radius", 14).forGetter(s -> s.radius)).apply(i, DryStructure::new)).codec();

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DeutschQuest.MOD_ID);
    public static final RegistryObject<StructureType<DryStructure>> TYPE = TYPES.register("dry_jigsaw", () -> () -> CODEC);

    private final JigsawStructure inner;
    private final int radius;

    public DryStructure(JigsawStructure inner, int radius) {
        super(new Structure.StructureSettings(inner.biomes(), inner.spawnOverrides(), inner.step(), inner.terrainAdaptation()));
        this.inner = inner;
        this.radius = radius;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int cx = ctx.chunkPos().getMiddleBlockX();
        int cz = ctx.chunkPos().getMiddleBlockZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx * radius;
                int z = cz + dz * radius;
                int surface = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                int ground = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                if (surface != ground) {
                    DeutschQuest.LOGGER.debug("[dry] refused at {} {}: surface {} ground {}", cx, cz, surface, ground);
                    return Optional.empty(); // water over the ground here
                }
            }
        }
        DeutschQuest.LOGGER.debug("[dry] accepted at {} {}", cx, cz);
        return inner.findGenerationPoint(ctx);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}
