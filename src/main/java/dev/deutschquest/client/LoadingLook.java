package dev.deutschquest.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The look of every loading screen of the game: the picture folder's picture (or a dark gradient), the name, what is going on, and a bar (a moving one while the
 * progress is not known). {@link LoadingScreen} draws the mod's own set-up with it, {@link LoadingOverride} the game's own (world loading, terrain, dimension change).
 */
final class LoadingLook {
    private static final int GOLD = 0xFFD9A441;

    private LoadingLook() {}

    /** @param percent 0 to 100, or negative when the progress is not known; @param shown the bar's smoothed value (kept by the caller), or negative */
    static void draw(GuiGraphics g, Font font, int width, int height, String text, float percent, long sinceMs) {
        if (!Pictures.draw(g, Pictures.LOADING, 1f)) {
            g.fill(0, 0, width, height, 0xFF0B0A12);
        }
        g.fillGradient(0, 0, width, height, 0xAA050510, 0xEE050510);
        int cx = width / 2;
        int cy = height / 2;
        g.drawCenteredString(font, Component.literal("DEUTSCHQUEST"), cx, cy - 34, GOLD);
        g.drawCenteredString(font, Component.literal(text), cx, cy - 14, 0xFFFFFFFF);
        int w = Math.min(200, width - 40);
        int x0 = cx - w / 2;
        g.fill(x0 - 1, cy + 2, x0 + w + 1, cy + 10, 0xFF3A3A44);
        g.fill(x0, cy + 3, x0 + w, cy + 9, 0xFF14141C);
        if (percent >= 0) {
            g.fill(x0, cy + 3, x0 + (int) (w * Mth.clamp(percent, 0f, 100f) / 100f), cy + 9, GOLD);
        } else { // a light that travels along the bar
            float k = (sinceMs % 1400L) / 1400f;
            int seg = w / 4;
            int a = x0 + (int) ((w + seg) * k) - seg;
            g.fill(Math.max(x0, a), cy + 3, Math.min(x0 + w, a + seg), cy + 9, GOLD);
        }
        int dots = (int) (sinceMs / 400 % 4);
        g.drawCenteredString(font, Component.literal(".".repeat(dots)), cx, cy + 16, 0xFF888899);
    }
}
