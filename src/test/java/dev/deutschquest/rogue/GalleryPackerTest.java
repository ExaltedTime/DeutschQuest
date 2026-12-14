package dev.deutschquest.rogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class GalleryPackerTest {
    @Test
    void rowsWrapAndNothingOverlaps() {
        GalleryPacker p = new GalleryPacker(100, 10, 5);
        List<int[]> boxes = new ArrayList<>();
        int[][] sizes = {{30, 20}, {40, 10}, {35, 25}, {50, 12}, {20, 20}, {90, 30}, {5, 5}};
        for (int[] s : sizes) {
            int[] at = p.reserve(s[0], s[1]);
            boxes.add(new int[] {at[0], at[1], at[0] + s[0] - 1, at[1] + s[1] - 1});
            assertTrue(at[0] + s[0] <= 100 || at[0] == 0, "fits the row unless alone in it");
        }
        for (int i = 0; i < boxes.size(); i++) {
            for (int k = i + 1; k < boxes.size(); k++) {
                int[] a = boxes.get(i);
                int[] b = boxes.get(k);
                boolean overlap = a[0] <= b[2] && b[0] <= a[2] && a[1] <= b[3] && b[1] <= a[3];
                assertTrue(!overlap, "box " + i + " and " + k);
            }
        }
    }

    @Test
    void newRowLeavesRoomForTheNames() {
        GalleryPacker p = new GalleryPacker(100, 10, 5);
        p.reserve(60, 20);
        p.newRow();
        assertEquals(0, p.cx);
        assertEquals(20 + 10 + 5, p.rowZ);
        p.newRow(); // an empty row is not skipped again
        assertEquals(35, p.rowZ);
    }

    @Test
    void realSizeMovesTheCursorPastTheStructure() {
        GalleryPacker p = new GalleryPacker(500, 10, 5);
        p.used(120, 80);
        assertEquals(131, p.cx);
        assertEquals(81, p.rowDepth);
    }
}
