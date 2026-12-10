package dev.deutschquest.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.deutschquest.client.ButtonPlacement.Rect;

class ButtonPlacementTest {
    // the survival inventory at a 427 x 240 screen: panel 176 x 166 at (125, 37)
    private static final int W = 427, H = 240, L = 125, T = 37, PW = 176, PH = 166;

    @Test
    void freeScreenPutsItAbovePanelRight() {
        assertArrayEquals(new int[] {L + PW - 20, T - 22}, ButtonPlacement.choose(W, H, L, T, PW, PH, List.of()));
    }

    @Test
    void sidebarsAndListsAtTheScreenEdgesAreNotTouched() {
        // FTB sidebar top left, JEI bookmarks down the left edge, JEI ingredient list down the right edge
        List<Rect> others = List.of(new Rect(2, 2, 17, 40), new Rect(0, 0, 100, 240), new Rect(L + PW + 4, 0, 120, 240));
        int[] at = ButtonPlacement.choose(W, H, L, T, PW, PH, others);
        Rect r = new Rect(at[0], at[1], 20, 20);
        for (Rect o : others) {
            assertTrue(!r.hits(o, 0), "overlaps " + o);
        }
        assertEquals(T - 22, at[1]);
    }

    @Test
    void aBlockedSpotMovesItToTheNextOne() {
        int[] first = ButtonPlacement.choose(W, H, L, T, PW, PH, List.of());
        int[] next = ButtonPlacement.choose(W, H, L, T, PW, PH, List.of(new Rect(first[0] - 3, first[1] - 3, 26, 26)));
        assertArrayEquals(new int[] {L, T - 22}, next);
    }

    @Test
    void noRoomAboveUsesBelow() {
        // a panel that touches the top of a small screen
        int[] at = ButtonPlacement.choose(300, 240, 62, 5, 176, 166, List.of());
        assertEquals(5 + 166 + 2, at[1]);
    }

    @Test
    void whenEverythingIsBlockedItGoesInsideTheCorner() {
        int[] at = ButtonPlacement.choose(W, H, L, T, PW, PH, List.of(new Rect(0, 0, W, 36), new Rect(0, T + PH, W, 40), new Rect(0, 0, L, H), new Rect(L + PW, 0, 200, H)));
        assertArrayEquals(new int[] {L + PW - 20 - 4, T + 3}, at);
    }
}
