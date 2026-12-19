package dev.deutschquest.client;

import java.util.Locale;

/**
 * How a picture is laid onto a screen of any size and shape. Plain arithmetic, no Minecraft classes, so it can be tested.
 * COVER fills the screen and crops what does not fit (from the middle), CONTAIN shows the whole picture with bars, STRETCH fills the screen and distorts.
 */
public final class ImageFit {
    public enum Mode {
        COVER, CONTAIN, STRETCH;

        public static Mode parse(String s) {
            try {
                return valueOf(s == null ? "" : s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return COVER;
            }
        }
    }

    /** Where on the screen (x, y, w, h) which part of the picture (u, v, uw, vh, in pixels of the picture) goes. */
    public record Region(int x, int y, int w, int h, int u, int v, int uw, int vh) {}

    private ImageFit() {}

    public static Region compute(Mode mode, int texW, int texH, int screenW, int screenH) {
        if (texW < 1 || texH < 1 || screenW < 1 || screenH < 1) {
            return new Region(0, 0, Math.max(0, screenW), Math.max(0, screenH), 0, 0, Math.max(1, texW), Math.max(1, texH));
        }
        switch (mode) {
            case CONTAIN: {
                double scale = Math.min((double) screenW / texW, (double) screenH / texH);
                int w = Math.max(1, (int) Math.round(texW * scale));
                int h = Math.max(1, (int) Math.round(texH * scale));
                return new Region((screenW - w) / 2, (screenH - h) / 2, w, h, 0, 0, texW, texH);
            }
            case STRETCH:
                return new Region(0, 0, screenW, screenH, 0, 0, texW, texH);
            default: {
                // the picture is wider than the screen (relatively): keep its full height and cut the sides; otherwise keep the full width and cut top and bottom
                if ((long) texW * screenH > (long) texH * screenW) {
                    int uw = Math.max(1, Math.min(texW, (int) Math.round((double) texH * screenW / screenH)));
                    return new Region(0, 0, screenW, screenH, (texW - uw) / 2, 0, uw, texH);
                }
                int vh = Math.max(1, Math.min(texH, (int) Math.round((double) texW * screenH / screenW)));
                return new Region(0, 0, screenW, screenH, 0, (texH - vh) / 2, texW, vh);
            }
        }
    }
}
