package dev.deutschquest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import dev.deutschquest.client.ImageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;

/** Client only: lets the mod put the player's own picture on the start-up overlay the moment the game sets it (see {@link ImageEvents}). */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @ModifyVariable(method = "setOverlay", at = @At("HEAD"), argsOnly = true)
    private Overlay dq$overlay(Overlay overlay) {
        return ImageEvents.wrap(overlay);
    }
}
