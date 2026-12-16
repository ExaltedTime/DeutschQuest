package dev.deutschquest.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookStyleTest {
    @Test
    void sameIdSameLook() {
        assertEquals(BookStyle.cover("minecraft:sharpness", 0, false), BookStyle.cover("minecraft:sharpness", 0, false));
        assertEquals(BookStyle.ribbon("apotheosis:crescendo"), BookStyle.ribbon("apotheosis:crescendo"));
    }

    @Test
    void differentEnchantmentsDiffer() {
        assertNotEquals(BookStyle.cover("minecraft:fire_aspect", 2, false), BookStyle.cover("minecraft:frost_walker", 2, false));
        assertNotEquals(BookStyle.ribbon("minecraft:fire_aspect"), BookStyle.ribbon("minecraft:frost_walker"));
    }

    @Test
    void colorsAreValidRgb() {
        for (String id : new String[] {"minecraft:mending", "x:y", "a:b"}) {
            for (int r = 0; r < 4; r++) {
                int c = BookStyle.cover(id, r, r == 3);
                assertTrue(c >= 0 && c <= 0xFFFFFF);
            }
        }
    }

    @Test
    void vanillaClaspIsGoldAndModsDiffer() {
        int gold = BookStyle.clasp("minecraft");
        int r = gold >> 16 & 255;
        int b = gold & 255;
        assertTrue(r > 200 && b < 80, "gold");
        assertNotEquals(BookStyle.clasp("apotheosis"), BookStyle.clasp("ensorcellation"));
        assertNotEquals(gold, BookStyle.clasp("farmersdelight"));
    }

    @Test
    void kinds() {
        //                                            sword  pick   helm   boots  bow    rod    trid   cross  axe
        assertEquals(BookStyle.SWORD, BookStyle.kind(true, false, false, false, false, false, false, false, false));
        assertEquals(BookStyle.TOOL, BookStyle.kind(false, true, false, false, false, false, false, false, true));
        assertEquals(BookStyle.ARMOR, BookStyle.kind(false, false, true, true, false, false, false, false, false));
        assertEquals(BookStyle.BOOTS, BookStyle.kind(false, false, false, true, false, false, false, false, false));
        assertEquals(BookStyle.BOW, BookStyle.kind(false, false, false, false, true, false, false, true, false));
        assertEquals(BookStyle.ROD, BookStyle.kind(false, false, false, false, false, true, false, false, false));
        assertEquals(BookStyle.TRIDENT, BookStyle.kind(false, false, false, false, false, false, true, false, false));
        assertEquals(BookStyle.ANY, BookStyle.kind(true, true, true, true, true, true, true, true, true));
        assertEquals(BookStyle.ANY, BookStyle.kind(true, true, true, true, false, true, false, false, true)); // unbreaking-like
        assertEquals(BookStyle.NONE, BookStyle.kind(false, false, false, false, false, false, false, false, false));
    }

    @Test
    void kindNames() {
        assertEquals("Schwert", BookStyle.kindName(BookStyle.SWORD));
        assertEquals("", BookStyle.kindName(BookStyle.NONE));
    }
}
