package dev.deutschquest.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

class LedgerTest {
    private static Ledger.Placed placed(String id, int tier, int cx, int cz, BoundingBox... pieces) {
        return new Ledger.Placed(new ResourceLocation(id), tier, cx, cz, pieces, Ledger.union(pieces));
    }

    @Test
    void piecesDecideNotTheOverallBox() {
        // an L-shaped structure: its overall box covers the corner, but no piece does
        Ledger.Placed l = placed("a:l", 1, 0, 0, new BoundingBox(0, 60, 0, 40, 70, 4), new BoundingBox(0, 60, 0, 4, 70, 40));
        BoundingBox[] inCorner = {new BoundingBox(30, 60, 30, 36, 70, 36)};
        assertFalse(l.touches(inCorner, Ledger.union(inCorner), 1));
        BoundingBox[] onArm = {new BoundingBox(20, 60, 3, 26, 70, 9)};
        assertTrue(l.touches(onArm, Ledger.union(onArm), 1));
    }

    @Test
    void theVerticalAxisCounts() {
        Ledger.Placed cave = placed("a:cave", 0, 0, 0, new BoundingBox(0, -40, 0, 20, -20, 20));
        BoundingBox[] house = {new BoundingBox(2, 64, 2, 12, 72, 12)};
        assertFalse(cave.touches(house, Ledger.union(house), 1));
        BoundingBox[] deep = {new BoundingBox(2, -30, 2, 12, -22, 12)};
        assertTrue(cave.touches(deep, Ledger.union(deep), 1));
    }

    @Test
    void marginKeepsAGap() {
        Ledger.Placed a = placed("a:a", 1, 0, 0, new BoundingBox(0, 60, 0, 10, 70, 10));
        BoundingBox[] next = {new BoundingBox(12, 60, 0, 20, 70, 10)};
        assertFalse(a.touches(next, Ledger.union(next), 1));
        assertTrue(a.touches(next, Ledger.union(next), 2));
    }

    @Test
    void nearFindsOnlyNeighboursAndSurvivesAddRemove() {
        Ledger ledger = new Ledger();
        ledger.add(placed("a:a", 1, 0, 0, new BoundingBox(0, 60, 0, 10, 70, 10)));
        ledger.add(placed("a:far", 1, 100, 100, new BoundingBox(1600, 60, 1600, 1610, 70, 1610)));
        assertEquals(2, ledger.size());
        BoundingBox probe = new BoundingBox(5, 60, 5, 8, 70, 8);
        assertEquals(1, ledger.near(probe, 1).size());
        // the same chunk generated again replaces its entry
        ledger.add(placed("a:a", 1, 0, 0, new BoundingBox(0, 60, 0, 10, 70, 10)));
        assertEquals(2, ledger.size());
        assertEquals(1, ledger.near(probe, 1).size());
        ledger.remove(new ResourceLocation("a:a"), 0, 0);
        assertEquals(0, ledger.near(probe, 1).size());
    }

    @Test
    void storedAndReadBack() {
        Ledger ledger = new Ledger();
        ledger.add(placed("a:a", 2, -3, 7, new BoundingBox(-50, 60, 110, -40, 70, 120), new BoundingBox(-45, 61, 112, -41, 69, 118)));
        Ledger copy = new Ledger();
        assertEquals(1, copy.fromTag(ledger.toTag(), id -> 2));
        BoundingBox[] probe = {new BoundingBox(-44, 62, 114, -43, 63, 115)};
        var found = copy.near(Ledger.union(probe), 1);
        assertEquals(1, found.size());
        assertEquals(2, found.get(0).tier());
        assertTrue(found.get(0).touches(probe, Ledger.union(probe), 0));
    }

    @Test
    void tiersFollowTheSpacing() {
        // vanilla village: spacing 34, frequency 1  -> landmark; mineshaft: 1 / 0.004 -> middle; a ruin every 5 chunks -> common
        assertEquals(2, Tiers.tierForArea(Tiers.areaOf(34, 1f), 900));
        assertEquals(1, Tiers.tierForArea(Tiers.areaOf(1, 0.004f), 900));
        assertEquals(0, Tiers.tierForArea(Tiers.areaOf(5, 1f), 900));
        assertEquals(1, Tiers.tierForArea(Tiers.areaOf(24, 1f), 900));
        assertEquals(2, Tiers.tierForArea(Tiers.areaOf(24, 1f), 500));
    }
}
