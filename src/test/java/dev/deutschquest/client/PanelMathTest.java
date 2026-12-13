package dev.deutschquest.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The frame and scroll bar of a menu panel: the cases that crashed the game on a small window. */
class PanelMathTest {
    // the welcome text: 18 lines of text, no cards, on the launcher's default window (854 x 480 at GUI scale 2 = 427 x 240)
    private static final int HEAD = 42;
    private static final int BTN = 28;
    private static final int FOOT = 14;

    @Test
    void textOnlyPanelOnASmallWindowHasAUsableViewAndAScrollBar() {
        int contentH = 18 * 10 + 6;
        int[] f = PanelMath.frame(240, HEAD, contentH, BTN, FOOT);
        assertTrue(f[0] <= 240 - PanelMath.MARGIN, "the panel stays inside the screen");
        assertTrue(f[1] >= PanelMath.MIN_VIEW, "there is room to read");
        int max = PanelMath.maxScroll(contentH, f[1]);
        assertTrue(max > 0, "the text is longer than the view: it scrolls");
        int[] t = PanelMath.thumb(f[1], contentH, 0, max); // this call used to divide by zero for a text-only panel
        assertTrue(t[0] >= 14 && t[0] <= f[1]);
        assertEquals(0, t[1]);
        int[] end = PanelMath.thumb(f[1], contentH, max, max);
        assertEquals(f[1], end[0] + end[1], "at the end the handle touches the bottom of the track");
    }

    @Test
    void scrollBarNeverDividesByZeroOrLeavesTheTrack() {
        for (int track : new int[] {-50, 0, 1, 10, 80, 400}) {
            for (int content : new int[] {-3, 0, 1, 50, 5000}) {
                for (double scroll : new double[] {-10, 0, 7, 9999}) {
                    int[] t = PanelMath.thumb(track, content, scroll, Math.max(0, content - Math.max(track, 0)));
                    int tr = Math.max(track, 1);
                    assertTrue(t[0] >= 1 && t[0] <= tr, "handle fits: " + track + "/" + content);
                    assertTrue(t[1] >= 0 && t[1] + t[0] <= tr, "handle stays in the track: " + track + "/" + content + "/" + scroll);
                }
            }
        }
    }

    @Test
    void anAbsurdlyLowWindowStillGivesAPositiveView() {
        for (int h : new int[] {0, 30, 90, 120}) {
            int[] f = PanelMath.frame(h, HEAD, 0, BTN, FOOT);
            assertTrue(f[1] >= PanelMath.MIN_VIEW, "height " + h);
        }
    }

    @Test
    void aPanelThatFitsIsNotScrollableAndKeepsItsOldSize() {
        int contentH = 3 * 43; // three cards
        int[] f = PanelMath.frame(480, HEAD, contentH, BTN, FOOT);
        assertEquals(HEAD + BTN + FOOT + 14 + contentH, f[0], "same size as before the change");
        assertEquals(0, PanelMath.maxScroll(contentH, f[1]));
    }

    @Test
    void aTallPanelIsCappedAtTheScreen() {
        int[] f = PanelMath.frame(240, HEAD, 2000, BTN, FOOT);
        assertEquals(240 - PanelMath.MARGIN, f[0]);
        assertTrue(PanelMath.maxScroll(2000, f[1]) > 0);
    }
}
