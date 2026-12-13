package dev.deutschquest.client;

/**
 * The arithmetic of a menu panel's frame and scroll bar, kept free of Minecraft classes so it can be tested. The first version divided by the height of the content, which is zero
 * for a panel with text only; on a small window (the launcher's default is 854 x 480, 427 x 240 at the usual GUI scale) a long welcome text left a negative list height, the
 * bar was wanted, and the division crashed the game on the very first arrival in a new world.
 */
final class PanelMath {
    /** The smallest list area we promise, so a tiny window never produces a zero or negative view. */
    static final int MIN_VIEW = 24;
    /** Free space at the top and bottom of the screen around the panel. */
    static final int MARGIN = 16;

    private PanelMath() {}

    /**
     * Height of the panel and of the scrolling area inside it.
     *
     * @param screenH height of the screen in GUI pixels
     * @param headH   header (title, subtitle)
     * @param contentH everything that scrolls: the text and the cards
     * @param btnH    button row, 0 if there are none
     * @param footH   footer line
     * @return {panel height, height of the scrolling area}; the area is never smaller than {@link #MIN_VIEW}
     */
    static int[] frame(int screenH, int headH, int contentH, int btnH, int footH) {
        int fixed = headH + btnH + footH + 10;
        int wanted = fixed + Math.max(0, contentH) + 4;
        int ph = Math.min(Math.max(screenH - MARGIN, 0), wanted);
        ph = Math.max(ph, fixed + MIN_VIEW);
        return new int[] {ph, ph - fixed};
    }

    /** How far the content can be moved: nothing when it fits. */
    static int maxScroll(int contentH, int view) {
        return Math.max(0, contentH - Math.max(view, 0));
    }

    /**
     * The scroll bar's handle inside its track.
     *
     * @return {handle height, offset from the top of the track}; never throws, never leaves the track
     */
    static int[] thumb(int track, int contentH, double scroll, double maxScroll) {
        int t = Math.max(track, 1);
        int h = Math.min(t, Math.max(14, (int) ((long) t * t / Math.max(contentH, 1))));
        double frac = maxScroll > 0 ? Math.max(0, Math.min(1, scroll / maxScroll)) : 0;
        return new int[] {h, (int) ((t - h) * frac)};
    }
}
