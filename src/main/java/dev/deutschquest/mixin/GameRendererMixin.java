package dev.deutschquest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.deutschquest.client.BootOverlay;
import net.minecraft.client.renderer.GameRenderer;

/** Lets {@link BootOverlay} draw the mod's own start-up screen over the game's, right after the game's start-up overlay has drawn itself (an injection, not a redirect, so other mods can still hook the same call). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Overlay;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", shift = At.Shift.AFTER))
    private void dq$boot(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        BootOverlay.draw();
    }
}
