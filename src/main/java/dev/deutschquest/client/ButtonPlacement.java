package dev.deutschquest.client;

import java.util.List;

/**
 * Where the notebook button goes on the inventory screen. The corner of the screen is where the sidebars of FTB Library / FTB Quests and the bookmark list
 * of JEI start, so the button is placed against the inventory panel instead: above it, then below it, then beside it, then inside its corner, taking the
 * first place that is on the screen and does not touch another widget. The sides of the panel come last because that is where JEI's lists are.
 * Plain numbers only, so that it can be tested without the game.
 */
public final class ButtonPlacement {
    public static final int SIZE = 20;
    private static final int GAP = 2;

    private ButtonPlacement() {}

    /** A rectangle on the screen. */
    public record Rect(int x, int y, int w, int h) {
        boolean hits(Rect o, int margin) {
            return x - margin < o.x + o.w && x + w + margin > o.x && y - margin < o.y + o.h && y + h + margin > o.y;
        }
    }

    /** The top left corner for the button: {x, y}. */
    public static int[] choose(int screenW, int screenH, int left, int top, int panelW, int panelH, List<Rect> obstacles) {
        int right = left + panelW - SIZE;
        int[][] candidates = {
                {right, top - SIZE - GAP},                      // above the panel, right
                {left, top - SIZE - GAP},                       // above, left
                {right, top + panelH + GAP},                    // below, right
                {left, top + panelH + GAP},                     // below, left
                {left - SIZE - GAP, top + panelH - SIZE},       // beside, lower left
                {left + panelW + GAP, top + panelH - SIZE},     // beside, lower right
                {right - 4, top + 3},                           // inside the top right corner of the panel
        };
        for (int[] c : candidates) {
            Rect r = new Rect(c[0], c[1], SIZE, SIZE);
            if (c[0] < 0 || c[1] < 0 || c[0] + SIZE > screenW || c[1] + SIZE > screenH) {
                continue;
            }
            boolean free = true;
            for (Rect o : obstacles) {
                if (r.hits(o, 1)) {
                    free = false;
                    break;
                }
            }
            if (free) {
                return c;
            }
        }
        return candidates[candidates.length - 1];
    }
}
