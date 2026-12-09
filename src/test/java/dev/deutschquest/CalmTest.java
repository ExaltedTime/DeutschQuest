package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class CalmTest {
    @Test
    void newCharacterIsLeftAloneForFiveMinutes() {
        UUID id = UUID.randomUUID();
        long t = 1_000_000L;
        Calm.onJoin(id, true, t);
        assertFalse(Calm.ready(id, t + 1_000));
        assertFalse(Calm.ready(id, t + Calm.QUIET_FIRST_MS - 1));
        assertTrue(Calm.ready(id, t + Calm.QUIET_FIRST_MS));
    }

    @Test
    void returningPlayerWaitsOnlyBriefly() {
        UUID id = UUID.randomUUID();
        long t = 5_000_000L;
        Calm.onJoin(id, false, t);
        assertFalse(Calm.ready(id, t + 10_000));
        assertTrue(Calm.ready(id, t + Calm.QUIET_BACK_MS));
    }

    @Test
    void unaskedQuestionsArePaced() {
        UUID id = UUID.randomUUID();
        long t = 0;
        Calm.onJoin(id, false, t);
        long first = t + Calm.QUIET_BACK_MS;
        assertTrue(Calm.ready(id, first));
        Calm.asked(id, first);
        assertFalse(Calm.ready(id, first + Calm.GAP_MS - 1));
        assertTrue(Calm.ready(id, first + Calm.GAP_MS));
    }

    @Test
    void baselineOnlyCoversTheFirstSeconds() {
        UUID id = UUID.randomUUID();
        long t = 100;
        Calm.onJoin(id, true, t);
        assertTrue(Calm.baselining(id, t + 5_000));
        assertFalse(Calm.baselining(id, t + Calm.BASELINE_MS));
        Calm.forget(id);
        assertFalse(Calm.baselining(id, t + 1));
        assertTrue(Calm.ready(id, t + 1)); // unknown players are never held back (tests, fake players)
    }

    @Test
    void onlyStatesAreBaselined() {
        assertTrue(Lore.stateTrigger("advancement:cataclysm:root"));
        assertTrue(Lore.stateTrigger("biome:minecraft:plains"));
        assertTrue(Lore.stateTrigger("dimension:minecraft:overworld"));
        assertFalse(Lore.stateTrigger("kill:minecraft:zombie"));
        assertFalse(Lore.stateTrigger("structure:minecraft:village_plains"));
    }
}
