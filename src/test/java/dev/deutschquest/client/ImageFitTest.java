package dev.deutschquest.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import dev.deutschquest.client.ImageFit.Mode;
import dev.deutschquest.client.ImageFit.Region;

class ImageFitTest {
    /** The shape on the screen of the part of the picture that is shown must equal the shape of the screen (within a pixel of rounding). */
    private static void assertSameShape(Region r, int sw, int sh) {
        assertEquals((double) sw / sh, (double) r.uw() / r.vh(), (double) sw / sh * 0.01 + 0.01, "shape " + r);
    }

    @Test
    void coverFillsEveryScreenWithoutDistortion() {
        int[][] screens = {{854, 480}, {1920, 1080}, {2560, 1080}, {3440, 1440}, {1280, 1024}, {800, 1200}, {360, 640}, {5120, 1440}};
        int[][] pictures = {{1920, 1080}, {1000, 1000}, {3000, 1000}, {600, 1400}, {7680, 4320}, {320, 180}};
        for (int[] s : screens) {
            for (int[] p : pictures) {
                Region r = ImageFit.compute(Mode.COVER, p[0], p[1], s[0], s[1]);
                assertEquals(0, r.x());
                assertEquals(0, r.y());
                assertEquals(s[0], r.w());
                assertEquals(s[1], r.h());
                assertTrue(r.u() >= 0 && r.v() >= 0 && r.u() + r.uw() <= p[0] && r.v() + r.vh() <= p[1], "inside the picture: " + r);
                assertSameShape(r, s[0], s[1]);
                // cut from the middle
                assertTrue(Math.abs(r.u() - (p[0] - r.uw() - r.u())) <= 1 && Math.abs(r.v() - (p[1] - r.vh() - r.v())) <= 1, "centred: " + r);
            }
        }
    }

    @Test
    void containShowsTheWholePictureCentredInsideTheScreen() {
        int[][] screens = {{854, 480}, {2560, 1080}, {800, 1200}, {360, 640}};
        int[][] pictures = {{1920, 1080}, {1000, 1000}, {600, 1400}};
        for (int[] s : screens) {
            for (int[] p : pictures) {
                Region r = ImageFit.compute(Mode.CONTAIN, p[0], p[1], s[0], s[1]);
                assertEquals(p[0], r.uw());
                assertEquals(p[1], r.vh());
                assertTrue(r.x() >= 0 && r.y() >= 0 && r.x() + r.w() <= s[0] && r.y() + r.h() <= s[1], "inside the screen: " + r);
                assertTrue(r.w() == s[0] || r.h() == s[1], "touches two edges: " + r);
                assertEquals((double) p[0] / p[1], (double) r.w() / r.h(), 0.02, "no distortion");
                assertTrue(Math.abs(r.x() - (s[0] - r.w() - r.x())) <= 1 && Math.abs(r.y() - (s[1] - r.h() - r.y())) <= 1, "centred");
            }
        }
    }

    @Test
    void stretchFillsTheScreenWithTheWholePicture() {
        Region r = ImageFit.compute(Mode.STRETCH, 1920, 1080, 800, 1200);
        assertEquals(new Region(0, 0, 800, 1200, 0, 0, 1920, 1080), r);
    }

    @Test
    void degenerateSizesDoNotThrowOrDivideByZero() {
        for (Mode m : Mode.values()) {
            ImageFit.compute(m, 0, 0, 100, 100);
            ImageFit.compute(m, 100, 100, 0, 0);
            ImageFit.compute(m, 1, 1, 1, 1);
            ImageFit.compute(m, 1, 5000, 3, 1);
        }
    }

    @Test
    void unknownModeFallsBackToCover() {
        assertEquals(Mode.COVER, Mode.parse("banana"));
        assertEquals(Mode.COVER, Mode.parse(null));
        assertEquals(Mode.CONTAIN, Mode.parse(" contain "));
    }
}
