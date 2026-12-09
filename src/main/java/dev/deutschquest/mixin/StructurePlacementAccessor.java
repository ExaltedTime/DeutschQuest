package dev.deutschquest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

@Mixin(StructurePlacement.class)
public interface StructurePlacementAccessor {
    @Accessor("frequency")
    float dq$frequency();
}
