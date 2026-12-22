package dev.deutschquest.client;

import java.lang.reflect.Field;

import dev.deutschquest.DeutschQuest;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Every loading screen of the game, drawn in the mod's own look (see {@link LoadingLook}): loading a world, loading terrain after joining or changing dimension, the
 * progress screen, and the plain "Saving / Joining" screens. Only the drawing is replaced; the screens keep doing their work, so nothing about when they close changes.
 * No other mod is needed for this.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class LoadingOverride {
    private static final long T0 = System.currentTimeMillis();
    private static long shownSince;
    private static Screen last;

    private LoadingOverride() {}

    private static boolean ours(Screen s) {
        return s instanceof LevelLoadingScreen || s instanceof ReceivingLevelScreen || s instanceof ProgressScreen || s instanceof GenericDirtMessageScreen;
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Pre e) {
        Screen s = e.getScreen();
        if (!ours(s) || !dev.deutschquest.Settings.customLoading) {
            return;
        }
        if (s != last) {
            last = s;
            shownSince = System.currentTimeMillis();
        }
        e.setCanceled(true);
        float percent = -1f;
        if (s instanceof LevelLoadingScreen) {
            percent = worldPercent(s);
        } else if (s instanceof ProgressScreen) {
            percent = intField(s, "progress");
        }
        String text = s.getTitle().getString();
        if (text.isBlank()) {
            text = s instanceof LevelLoadingScreen ? "Welt wird geladen" : "Gelände wird geladen";
        }
        LoadingLook.draw(e.getGuiGraphics(), s.getMinecraft().font, s.width, s.height, text, percent, System.currentTimeMillis() - shownSince);
    }

    /** How far the world's start-up chunks are (the screen holds a progress listener; found by its type, not its name, so no name map is needed). */
    private static float worldPercent(Screen s) {
        try {
            for (Field f : LevelLoadingScreen.class.getDeclaredFields()) {
                if (net.minecraft.server.level.progress.StoringChunkProgressListener.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return ((net.minecraft.server.level.progress.StoringChunkProgressListener) f.get(s)).getProgress();
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            // no number: the bar moves by itself
        }
        return -1f;
    }

    private static float intField(Screen s, String hint) {
        try {
            for (Field f : s.getClass().getDeclaredFields()) {
                if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    int v = f.getInt(s);
                    if (v >= 0 && v <= 100) {
                        return v;
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            // unknown
        }
        return -1f;
    }
}
