package dev.deutschquest.mixin;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.deutschquest.worldgen.StructureGuard;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Gives {@link StructureGuard} a look at every structure the game has just made, before it is stored in the chunk. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
    @Inject(method = "createStructures", at = @At("HEAD"))
    private void dq$enter(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager manager, ChunkAccess chunk,
            StructureTemplateManager templates, CallbackInfo ci) {
        StructureGuard.enter(registries, state, manager, (ChunkGenerator) (Object) this, templates, chunk);
    }

    @Inject(method = "createStructures", at = @At("RETURN"))
    private void dq$leave(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager manager, ChunkAccess chunk,
            StructureTemplateManager templates, CallbackInfo ci) {
        StructureGuard.leave();
    }

    @Redirect(method = "tryGenerateStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/Structure;generate(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGenerator;"
                    + "Lnet/minecraft/world/level/biome/BiomeSource;Lnet/minecraft/world/level/levelgen/RandomState;"
                    + "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;JLnet/minecraft/world/level/ChunkPos;I"
                    + "Lnet/minecraft/world/level/LevelHeightAccessor;Ljava/util/function/Predicate;)Lnet/minecraft/world/level/levelgen/structure/StructureStart;"))
    private StructureStart dq$generate(Structure structure, RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, RandomState random,
            StructureTemplateManager templates, long seed, ChunkPos pos, int references, LevelHeightAccessor height, Predicate<Holder<Biome>> validBiome) {
        StructureStart start = structure.generate(registries, generator, biomes, random, templates, seed, pos, references, height, validBiome);
        return StructureGuard.review(structure, start, pos);
    }
}
