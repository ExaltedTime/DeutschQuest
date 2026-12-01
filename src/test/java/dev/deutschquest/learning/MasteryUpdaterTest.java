package dev.deutschquest.learning;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

class MasteryUpdaterTest {
    static final long DAY = SkillState.DAY;
    static final long T0 = 1_700_000_000_000L;

    static Attempt attempt(double score, int hints, boolean uncertain, Modality m, String ctx) {
        return new Attempt("t", List.of("grammar.case"), 3, score, hints, m, ctx, uncertain, 0);
    }

    @Test
    void followsTheDocumentedFormula() {
        SkillState s = new SkillState("grammar.case");
        s.mastery = 0.5;
        MasteryUpdater.apply(s, attempt(1.0, 0, false, Modality.PRODUCTION, "quiz"), null, T0);
        assertEquals(0.85 * 0.5 + 0.15 * 1.0, s.mastery, 1e-9);
    }

    @Test
    void aHintAssistedAnswerCountsHalfAndAnUncertainJudgementCountsHalfAgain() {
        SkillState unassisted = new SkillState("a");
        SkillState hinted = new SkillState("b");
        SkillState both = new SkillState("c");
        MasteryUpdater.apply(unassisted, attempt(1, 0, false, Modality.PRODUCTION, "q"), null, T0);
        MasteryUpdater.apply(hinted, attempt(1, 1, false, Modality.PRODUCTION, "q"), null, T0);
        MasteryUpdater.apply(both, attempt(1, 1, true, Modality.PRODUCTION, "q"), null, T0);
        assertEquals(0.15, unassisted.mastery, 1e-9);
        assertEquals(0.075, hinted.mastery, 1e-9);
        assertEquals(0.0375, both.mastery, 1e-9);
        assertEquals(0, hinted.independentSuccesses, "a hinted answer is not an independent success");
        assertEquals(0, hinted.step < 0 ? 0 : hinted.step + 1, "and does not advance the review schedule");
    }

    @Test
    void reviewIntervalsAre1_3_7_14_30_DaysAfterIndependentSuccess() {
        SkillState s = new SkillState("x");
        long now = T0;
        int[] expected = {1, 3, 7, 14, 30, 30};
        for (int e : expected) {
            MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "q"), null, now);
            assertEquals(now + e * DAY, s.dueAt);
            now += e * DAY;
        }
    }

    @Test
    void aFailureStepsTheScheduleBackAndRecordsTheError() {
        SkillState s = new SkillState("x");
        long now = T0;
        for (int i = 0; i < 4; i++) {
            MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "q"), null, now += DAY);
        }
        assertEquals(3, s.step);
        MasteryUpdater.apply(s, attempt(0, 0, false, Modality.PRODUCTION, "q"), "trotz + Dativ", now);
        assertEquals(1, s.step);
        assertEquals(List.of("trotz + Dativ"), s.recentErrorList());
    }

    @Test
    void anUncertainJudgementNeverChangesTheScheduleOrTheErrorList() {
        SkillState s = new SkillState("x");
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "q"), null, T0);
        int step = s.step;
        MasteryUpdater.apply(s, attempt(0, 0, true, Modality.PRODUCTION, "q"), "should be ignored", T0 + DAY);
        assertEquals(step, s.step);
        assertTrue(s.recentErrors.isEmpty());
    }

    @Test
    void recentErrorsAreBounded() {
        SkillState s = new SkillState("x");
        for (int i = 0; i < 9; i++) {
            MasteryUpdater.apply(s, attempt(0, 0, false, Modality.RECOGNITION, "q"), "e" + i, T0 + i);
        }
        assertEquals(SkillState.MAX_RECENT_ERRORS, s.recentErrors.size());
        assertEquals("e8", s.recentErrors.peekLast());
    }

    @Test
    void aSkillIsSecureOnlyAfterThreeIndependentSuccessesInTwoContextsWithADelayedRetrieval() {
        SkillState s = new SkillState("x");
        s.mastery = 0.9;
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "quiz"), null, T0);
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "quiz"), null, T0 + 1000);
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.PRODUCTION, "quiz"), null, T0 + 2000);
        assertFalse(s.secure(), "three successes in one context within seconds are not enough");
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.TRANSFER, "chest"), null, T0 + 2 * DAY);
        assertTrue(s.secure());
        assertEquals(1, s.delayedSuccesses);
        assertEquals(2, s.contexts.size());
    }

    @Test
    void modalitiesAreCountedSeparately() {
        SkillState s = new SkillState("x");
        MasteryUpdater.apply(s, attempt(1, 0, false, Modality.RECOGNITION, "q"), null, T0);
        MasteryUpdater.apply(s, attempt(0, 0, false, Modality.PRODUCTION, "q"), "e", T0 + 1);
        assertEquals(1.0, s.rate(Modality.RECOGNITION));
        assertEquals(0.0, s.rate(Modality.PRODUCTION));
        assertEquals(-1.0, s.rate(Modality.TRANSFER));
    }

    @Test
    void scoresAreClamped() {
        Attempt a = new Attempt("t", List.of("x"), 9, 7.0, 0, Modality.PRODUCTION, "q", false, 0);
        assertEquals(1.0, a.score());
        assertEquals(5, a.difficulty());
    }
}
