package dev.folderimages;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * The few things another mod may use (by reflection if it wants no hard dependency; DeutschQuest does): draw the picture of a place, and say which of its screens
 * draw their own picture so that Folder Images leaves them alone.
 */
public final class Images {
    public static final String LOADING = ImageSlots.LOADING;
    public static final String TITLE = ImageSlots.TITLE;
    public static final String MENU = ImageSlots.MENU;
    public static final String WORLD = ImageSlots.WORLD;

    private static final Set<Class<?>> SKIP = ConcurrentHashMap.newKeySet();

    private Images() {}

    /** Draws a picture over the whole screen for this place with the configured fit; false if there is none (no folder, no files). */
    public static boolean draw(GuiGraphics g, String slot, float alpha) {
        return ImageSlots.draw(g, slot, alpha);
    }

    /** Folder Images draws no menu picture behind screens of this class (they call {@link #draw} themselves). */
    public static void skip(Class<?> screen) {
        SKIP.add(screen);
    }

    static boolean skipped(Screen s) {
        for (Class<?> c : SKIP) {
            if (c.isInstance(s)) {
                return true;
            }
        }
        return false;
    }
}
