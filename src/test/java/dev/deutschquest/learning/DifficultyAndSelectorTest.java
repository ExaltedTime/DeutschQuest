package dev.deutschquest.learning;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class DifficultyAndSelectorTest {
    static final long NOW = 1_700_000_000_000L;

    @Test
    void difficultyRisesAboveEightyFivePercentAndFallsBelowSeventy() {
        DifficultyController c = new DifficultyController();
        for (int i = 0; i < 12; i++) {
            c.record("grammar", true);
        }
        assertEquals(4, c.level("grammar"), "all successes: harder");
        for (int i = 0; i < 20; i++) {
            c.record("grammar", i % 2 == 0); // 50 %
        }
        assertTrue(c.level("grammar") < 4, "half failures: easier");
        assertTrue(c.level("grammar") >= 1);
    }

    @Test
    void difficultyStaysInRangeAndDoesNotFlapEveryAnswer() {
        DifficultyController c = new DifficultyController();
        for (int i = 0; i < 200; i++) {
            c.record("lexis", true);
        }
        assertEquals(5, c.level("lexis"));
        DifficultyController d = new DifficultyController();
        int changes = 0;
        int last = d.level("x");
        for (int i = 0; i < 100; i++) {
            d.record("x", i % 5 != 0); // 80 %: inside the target band
            if (d.level("x") != last) {
                changes++;
                last = d.level("x");
            }
        }
        assertEquals(0, changes, "a success rate inside 70-85 % keeps the level");
    }

    private static LearningData data() {
        LearningData d = new LearningData();
        SkillState weak = d.skill("grammar.case");
        weak.mastery = 0.1;
        weak.evidenceCount = 5;
        weak.lastSeen = NOW;
        weak.dueAt = NOW + 10 * SkillState.DAY;
        SkillState strong = d.skill("grammar.passive");
        strong.mastery = 0.95;
        strong.evidenceCount = 9;
        strong.lastSeen = NOW;
        strong.dueAt = NOW + 10 * SkillState.DAY;
        SkillState due = d.skill("lexis.collocation");
        due.mastery = 0.8;
        due.evidenceCount = 6;
        due.lastSeen = NOW - 20 * SkillState.DAY;
        due.dueAt = NOW - 5 * SkillState.DAY;
        return d;
    }

    @Test
    void theComponentsAreWeightedFortyThirtyTwentyTen() {
        assertEquals(0.4, TaskSelector.W_URGENCY + 0, 1e-9);
        assertEquals(1.0, TaskSelector.W_URGENCY + TaskSelector.W_WEAKNESS + TaskSelector.W_TRANSFER + TaskSelector.W_NOVELTY, 1e-9);
        LearningData d = data();
        TaskSelector.Candidate unseen = new TaskSelector.Candidate("u", List.of("reading.legal"), 3);
        assertEquals(1.0, TaskSelector.novelty(unseen, d), 1e-9);
        assertEquals(0.5, TaskSelector.weakness(unseen, d), 1e-9);
        assertEquals(0.3 * 0.5 + 0.1 * 1.0, TaskSelector.priority(unseen, d, NOW), 1e-9);
        TaskSelector.Candidate overdue = new TaskSelector.Candidate("o", List.of("lexis.collocation"), 3);
        assertTrue(TaskSelector.urgency(overdue, d, NOW) > 0.5);
        assertTrue(TaskSelector.transferGap(overdue, d) > 0.7, "high mastery but never tried in a new context");
    }

    @Test
    void weaknessPracticeDominatesButTheMixContainsReviewAndStretch() {
        LearningData d = data();
        List<TaskSelector.Candidate> pool = List.of(
                new TaskSelector.Candidate("weak", List.of("grammar.case"), 3),
                new TaskSelector.Candidate("strong", List.of("grammar.passive"), 3),
                new TaskSelector.Candidate("due", List.of("lexis.collocation"), 3),
                new TaskSelector.Candidate("hard", List.of("grammar.passive"), 5));
        Random rng = new Random(42);
        int weak = 0, due = 0, hard = 0, strong = 0;
        for (int i = 0; i < 3000; i++) {
            switch (TaskSelector.select(pool, d, new ArrayDeque<>(), NOW, rng).taskId()) {
                case "weak" -> weak++;
                case "due" -> due++;
                case "hard" -> hard++;
                default -> strong++;
            }
        }
        assertTrue(weak > strong, "weak " + weak + " strong " + strong);
        assertTrue(due > 300, "reviews appear: " + due);
        assertTrue(hard > 300, "stretch tasks appear: " + hard);
    }

    @Test
    void selectionIsDeterministicForASeed() {
        LearningData d = data();
        List<TaskSelector.Candidate> pool = List.of(new TaskSelector.Candidate("a", List.of("grammar.case"), 3), new TaskSelector.Candidate("b", List.of("lexis.collocation"), 3),
                new TaskSelector.Candidate("c", List.of("reading.legal"), 3));
        for (int i = 0; i < 20; i++) {
            Random r1 = new Random(i);
            Random r2 = new Random(i);
            assertEquals(TaskSelector.select(pool, d, new ArrayDeque<>(), NOW, r1).taskId(), TaskSelector.select(pool, d, new ArrayDeque<>(), NOW, r2).taskId());
        }
    }

    @Test
    void avoidsTheSkillsOfTheLastPicksWhileAlternativesExist() {
        LearningData d = data();
        List<TaskSelector.Candidate> pool = List.of(new TaskSelector.Candidate("a", List.of("grammar.case"), 3), new TaskSelector.Candidate("b", List.of("lexis.collocation"), 3));
        ArrayDeque<String> recent = new ArrayDeque<>(List.of("grammar.case"));
        for (int i = 0; i < 100; i++) {
            assertEquals("b", TaskSelector.select(pool, d, recent, NOW, new Random(i)).taskId());
        }
        // if only the repeated skill is available it is still offered
        assertEquals("a", TaskSelector.select(List.of(pool.get(0)), d, recent, NOW, new Random(1)).taskId());
        assertNull(TaskSelector.select(List.of(), d, recent, NOW, new Random(1)));
    }
}
