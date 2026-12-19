package dev.deutschquest.client;

import java.lang.reflect.Field;

import dev.deutschquest.DeutschQuest;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Puts the player's pictures (see {@link ImageSlots}) where the game draws its own backdrops: over the start-up screen, behind the menus outside a world and on the
 * screens that load or leave a world. The mod's own main menu draws its picture itself. Nothing here runs when no folder is set.
 */
public final class ImageEvents {
    private ImageEvents() {}

    /** Wraps the game's start-up overlay: the overlay keeps doing its work (and decides when it is finished), the picture is drawn over it and fades out with it. */
    static final class ImageOverlay extends Overlay {
        private final Overlay inner;

        ImageOverlay(Overlay inner) {
            this.inner = inner;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            inner.render(g, mx, my, pt);
            if (Minecraft.getInstance().getOverlay() != this) {
                return; // the overlay finished in this frame
            }
            try {
                ImageSlots.draw(g, ImageSlots.LOADING, fade(inner));
            } catch (RuntimeException e) {
                DeutschQuest.LOGGER.warn("[images] the start-up picture could not be drawn: {}", e.toString());
            }
        }

        @Override
        public boolean isPauseScreen() {
            return inner.isPauseScreen();
        }
    }

    /** The overlay the game is about to set, with the player's picture on it when there is one (null and overlays that are not the loading overlay pass through). */
    public static Overlay wrap(Overlay o) {
        try {
            if (o instanceof LoadingOverlay && !(o instanceof ImageOverlay) && ImageSlots.enabled() && ImageSlots.get(ImageSlots.LOADING) != null) {
                return new ImageOverlay(o);
            }
        } catch (RuntimeException | LinkageError e) {
            DeutschQuest.LOGGER.warn("[images] the start-up picture could not be set up: {}", e.toString());
        }
        return o;
    }

    /** 1 while the overlay is fully shown, then falling to 0 over the second in which it fades out (the same clock that the overlay itself uses). */
    static float fade(Overlay o) {
        long start = Math.max(read(o.getClass(), o), read(LoadingOverlay.class, o));
        if (start < 0) {
            return 1f;
        }
        return Math.max(0f, 1f - (Util.getMillis() - start) / 1000f);
    }

    private static long read(Class<?> c, Object o) {
        try {
            Field f;
            if (c == LoadingOverlay.class) {
                f = ObfuscationReflectionHelper.findField(LoadingOverlay.class, "fadeOutStart");
            } else {
                f = c.getDeclaredField("fadeOutStart");
                f.setAccessible(true);
            }
            return f.getLong(o);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return -1L;
        }
    }

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Hook {
        private Hook() {}

        @SubscribeEvent
        public static void wrapStartOverlay(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getInstance();
            Overlay o = mc.getOverlay();
            if (e.phase == TickEvent.Phase.START && o instanceof LoadingOverlay && !(o instanceof ImageOverlay) && ImageSlots.enabled()) {
                mc.setOverlay(o); // goes through the mixin, which wraps it (a safety net in case the overlay was set before the folder was known)
            }
        }

        @SubscribeEvent
        public static void backdrop(ScreenEvent.BackgroundRendered e) {
            if (!ImageSlots.enabled()) {
                return;
            }
            Screen s = e.getScreen();
            Minecraft mc = Minecraft.getInstance();
            String slot;
            if (s instanceof LevelLoadingScreen || s instanceof ReceivingLevelScreen || s instanceof ProgressScreen || s instanceof GenericDirtMessageScreen) {
                slot = ImageSlots.WORLD;
            } else if (mc.level == null && !(s instanceof DqTitleScreen) && !(s instanceof TitleScreen)) {
                slot = ImageSlots.MENU;
            } else {
                return;
            }
            if (!ImageSlots.draw(e.getGuiGraphics(), slot, 1f) && slot.equals(ImageSlots.WORLD)) {
                ImageSlots.draw(e.getGuiGraphics(), ImageSlots.MENU, 1f); // no world picture: the menu picture also serves there
            }
        }
    }
}
