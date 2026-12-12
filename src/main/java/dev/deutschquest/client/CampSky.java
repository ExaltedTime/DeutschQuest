package dev.deutschquest.client;

import dev.deutschquest.DeutschQuest;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The camp is always a bright day: the overworld's weather would otherwise show through (a datapack dimension shares the world's weather). This
 * is the overworld's look with the rain and snow drawn and heard nowhere; clouds, sky and light are untouched.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CampSky {
    private CampSky() {
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent e) {
        e.register(new ResourceLocation(DeutschQuest.MOD_ID, "camp"), new DimensionSpecialEffects.OverworldEffects() {
            @Override
            public boolean renderSnowAndRain(ClientLevel level, int ticks, float partial, LightTexture light, double x, double y, double z) {
                return true; // drawn by nobody
            }

            @Override
            public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
                return true; // no splashes and no rain sound
            }
        });
    }
}
