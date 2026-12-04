package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The blocklist for tutoring monsters accepts exact ids and {@code *} wildcards. */
class PunishPatternTest {
    @Test
    void exactIdsAndWildcards() {
        List<String> p = List.of("minecraft:vex", "somemod:*", "other:*_minion", "x:siamese_*");
        assertTrue(Punish.matches(p, "minecraft:vex"));
        assertFalse(Punish.matches(p, "minecraft:vexx"));
        assertTrue(Punish.matches(p, "somemod:anything_at_all"));
        assertFalse(Punish.matches(p, "somemod2:anything"));
        assertTrue(Punish.matches(p, "other:bone_imp_minion"));
        assertFalse(Punish.matches(p, "other:bone_imp"));
        assertTrue(Punish.matches(p, "x:siamese_skeletonsleft"));
        assertFalse(Punish.matches(p, "y:siamese_skeletonsleft"));
    }

    @Test
    void dotsAndRegexCharactersAreLiteral() {
        assertTrue(Punish.matches(List.of("a.b:c+d"), "a.b:c+d"));
        assertFalse(Punish.matches(List.of("a.b:c*"), "aXb:c1"));
    }
}
