package dev.deutschquest.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.fml.ModList;

/**
 * The bridge to the separate mod Folder Images (pictures from a folder on the title screen and loading screens). It is looked up by reflection, so DeutschQuest works
 * without it: when it is not installed every call says "no picture" and the screens draw their own background.
 */
final class Pictures {
    static final String LOADING = "loading";
    static final String TITLE = "title";

    private static boolean tried;
    private static MethodHandle draw;

    private Pictures() {}

    private static void find() {
        if (tried) {
            return;
        }
        tried = true;
        if (!ModList.get().isLoaded("folderimages")) {
            return;
        }
        try {
            Class<?> api = Class.forName("dev.folderimages.Images");
            draw = MethodHandles.publicLookup().findStatic(api, "draw", MethodType.methodType(boolean.class, GuiGraphics.class, String.class, float.class));
            MethodHandles.publicLookup().findStatic(api, "skip", MethodType.methodType(void.class, Class.class)).invoke(DqTitleScreen.class);
        } catch (Throwable e) {
            dev.deutschquest.DeutschQuest.LOGGER.warn("[pictures] Folder Images is installed but its interface could not be used: {}", e.toString());
            draw = null;
        }
    }

    /** Looks Folder Images up at once, so that it knows our own title screen draws its picture itself. */
    static void init() {
        find();
    }

    /** Draws the picture of a place over the screen; false if there is none (no Folder Images, no folder, no files). */
    static boolean draw(GuiGraphics g, String slot, float alpha) {
        find();
        if (draw == null) {
            return false;
        }
        try {
            return (boolean) draw.invoke(g, slot, alpha);
        } catch (Throwable e) {
            return false;
        }
    }
}
