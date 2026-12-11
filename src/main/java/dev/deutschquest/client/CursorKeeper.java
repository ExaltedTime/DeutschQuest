package dev.deutschquest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Keeps the mouse where it was when a dialog is followed straight away by the next one (Satzbau, multi-step choices).
 * Closing a screen hands the mouse back to the game, which re-centres it when the next screen opens; the player then has to
 * move the cursor to the word buttons again after every click. Remember the position at close, put it back at open.
 */
final class CursorKeeper {
    private static final long WINDOW_NANOS = 3_000_000_000L; // the next screen must follow within three seconds
    private static double x;
    private static double y;
    private static long closedAt;

    private CursorKeeper() {
    }

    /** Call just before a screen closes because of an answer. */
    static void remember() {
        Minecraft mc = Minecraft.getInstance();
        x = mc.mouseHandler.xpos();
        y = mc.mouseHandler.ypos();
        closedAt = System.nanoTime();
    }

    /** Call from init() of a screen: moves the cursor back if the previous dialog closed a moment ago. */
    static void restore() {
        if (closedAt == 0 || System.nanoTime() - closedAt > WINDOW_NANOS) {
            return;
        }
        closedAt = 0;
        Minecraft mc = Minecraft.getInstance();
        InputConstants.grabOrReleaseMouse(mc.getWindow().getWindow(), InputConstants.CURSOR_NORMAL, x, y);
    }
}
