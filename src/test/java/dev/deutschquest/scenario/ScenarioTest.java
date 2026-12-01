package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.deutschquest.learning.Skills;

class ScenarioTest {
    static Scenario council() throws IOException {
        try (var in = ScenarioTest.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/council.json")) {
            return Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    static Set<String> known() {
        Set<String> k = new java.util.HashSet<>(Skills.allMapped());
        k.addAll(List.of("discourse.argumentation", "discourse.register"));
        return k;
    }

    // ------------------------------------------------------------------ expressions

    @Test
    void expressionsFollowPrecedenceAndComparisons() {
        Map<String, Integer> v = Map.of("a", 20, "b", 5, "c", 3);
        assertEquals(35, Expr.eval("a+b*c", v));
        assertEquals(75, Expr.eval("(a+b)*c", v));
        assertEquals(1, Expr.eval("a>=20 && b<10", v));
        assertEquals(0, Expr.eval("a>=20 && b>10", v));
        assertEquals(-5, Expr.eval("-b", v));
        assertTrue(Expr.test("", v));
        assertTrue(Expr.test(null, v));
    }

    @Test
    void expressionErrorsAreExceptionsNotSilentZeros() {
        assertThrows(IllegalArgumentException.class, () -> Expr.eval("x+1", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> Expr.eval("1+", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> Expr.eval("(1+2", Map.of()));
        assertThrows(ArithmeticException.class, () -> Expr.eval("4/0", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> Expr.eval("1 2", Map.of()));
    }

    // ------------------------------------------------------------------ the shipped scenario

    @Test
    void theCouncilScenarioPassesTheAuthoringContract() throws Exception {
        List<String> problems = ScenarioValidator.validate(council(), known());
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theNumbersInTheBriefingMatchTheFacts() throws Exception {
        Scenario sc = council();
        Scenario.Stage read = sc.stages.get(0);
        Map<String, Integer> f = sc.facts;
        assertEquals(f.get("stock") - f.get("need"), read.questions().get(0).answer());
        assertEquals(f.get("need") - (f.get("stock") - f.get("max_aid")), read.questions().get(1).answer());
        // 30 units for 12 emeralds, 10 emeralds in the treasury
        assertEquals(f.get("treasury") * f.get("offer_units") / f.get("offer_price"), read.questions().get(2).answer());
    }

    @Test
    void everyCombinationOfDecisionsResolvesAndTheObjectiveIsARealChoice() throws Exception {
        Scenario sc = council();
        int met = 0, missed = 0;
        for (int aid : new int[] {0, 10, 20}) {
            for (int ration : new int[] {0, 5, 10}) {
                ScenarioSession s = playToResolve(sc, aid, 25, 10 - ration + ration, ration, aid, ration);
                ScenarioSession.Outcome o = s.resolve();
                if (o.objectiveMet()) met++;
                else missed++;
                assertEquals(60 - aid + 0 - (45 - ration), o.variables().get("margin"), "the road is closed: no import counts");
            }
        }
        assertTrue(met > 0 && missed > 0);
    }

    /** Plays the council scenario with the given decisions; text stages get a fixed text. */
    static ScenarioSession playToResolve(Scenario sc, int aid1, int imp, int ignored, int ration1, int aid2, int ration2) {
        ScenarioSession s = new ScenarioSession(sc);
        while (s.currentQuestion() != null) s.answerNumber(s.currentQuestion().answer());
        s.finishRead();
        s.decide(aid1);
        s.decide(imp == 25 ? 25 : imp);
        s.decide(ration1);
        s.submitText("Text");
        s.recordEvaluation(0.5, ScenarioSession.Source.LOCAL, "uncertain", 10);
        s.submitText("Antwort");
        s.recordEvaluation(0.5, ScenarioSession.Source.LOCAL, "uncertain", 10);
        // the event stage was applied automatically: the import is gone
        assertEquals(0, s.variables().get("import"));
        assertNotNull(s.lastEventText());
        s.decide(aid2);
        s.decide(ration2);
        s.submitText("Zusammenfassung");
        s.recordEvaluation(0.5, ScenarioSession.Source.LOCAL, "uncertain", 10);
        return s;
    }

    // ------------------------------------------------------------------ the state machine

    @Test
    void numericQuestionsNeverBlockProgress() throws Exception {
        ScenarioSession s = new ScenarioSession(council());
        assertEquals(ScenarioSession.Answer.WRONG, s.answerNumber(99));
        assertEquals(ScenarioSession.Answer.REVEALED, s.answerNumber(98), "the second wrong answer reveals the number");
        assertTrue(s.assistedNumbers());
        assertEquals(ScenarioSession.Answer.CORRECT, s.answerNumber(5));
        assertEquals(ScenarioSession.Answer.CORRECT, s.answerNumber(25));
        assertTrue(s.readDone());
        s.finishRead();
        assertEquals("decide_aid", s.stage().id());
    }

    @Test
    void decisionsMustBeRealOptionsAndUpdateDerivedValues() throws Exception {
        ScenarioSession s = new ScenarioSession(council());
        while (s.currentQuestion() != null) s.answerNumber(s.currentQuestion().answer());
        s.finishRead();
        assertThrows(IllegalArgumentException.class, () -> s.decide(7));
        s.decide(20);
        assertEquals(40, s.variables().get("food"));
        assertEquals(-5, s.variables().get("margin"));
    }

    @Test
    void theCounterArgumentDependsOnTheDecisions() throws Exception {
        Scenario sc = council();
        assertTrue(challengeFor(sc, 20, 0, 0).textDe().contains("Brandt"));
        assertTrue(challengeFor(sc, 0, 0, 0).textDe().contains("Birkenfurt"));
        assertTrue(challengeFor(sc, 10, 15, 0).textDe().contains("Voss"));
        assertTrue(challengeFor(sc, 10, 0, 0).textDe().contains("Müller"), "the default");
    }

    private static Scenario.Challenge challengeFor(Scenario sc, int aid, int imp, int ration) {
        ScenarioSession s = new ScenarioSession(sc);
        while (s.currentQuestion() != null) s.answerNumber(s.currentQuestion().answer());
        s.finishRead();
        s.decide(aid);
        s.decide(imp);
        s.decide(ration);
        s.submitText("x");
        s.recordEvaluation(0.5, ScenarioSession.Source.LOCAL, "u", 0);
        return s.challenge();
    }

    @Test
    void wordCountsAndBounds() throws Exception {
        assertEquals(0, ScenarioSession.wordCount(null));
        assertEquals(0, ScenarioSession.wordCount("   "));
        assertEquals(4, ScenarioSession.wordCount("  eins zwei\ndrei   vier "));
        ScenarioSession s = new ScenarioSession(council());
        while (s.currentQuestion() != null) s.answerNumber(s.currentQuestion().answer());
        s.finishRead();
        s.decide(10); s.decide(0); s.decide(0);
        assertFalse(s.wordsInBounds("zu kurz"));
        assertTrue(s.wordsInBounds("wort ".repeat(100)));
        assertFalse(s.wordsInBounds("wort ".repeat(200)));
    }

    @Test
    void aRunSurvivesARestartAndRefusesAChangedScenario() throws Exception {
        Scenario sc = council();
        ScenarioSession s = new ScenarioSession(sc);
        while (s.currentQuestion() != null) s.answerNumber(s.currentQuestion().answer());
        s.finishRead();
        s.decide(10);
        ScenarioSession back = ScenarioSession.fromJson(s.toJson(), sc);
        assertNotNull(back);
        assertEquals(s.stage().id(), back.stage().id());
        assertEquals(s.variables(), back.variables());
        assertNull(ScenarioSession.fromJson("{broken", sc));
        assertNull(ScenarioSession.fromJson(s.toJson().replace("\"ver\":1", "\"ver\":2"), sc), "an edited scenario does not resume an old run");
    }

    // ------------------------------------------------------------------ rewards

    @Test
    void rewardsAreBoundedAndNeverNegative() throws Exception {
        Scenario.Stage write = council().stages.get(4);
        assertEquals(40, RewardPolicy.writeXp(write, 1.0, ScenarioSession.Source.LLM));
        assertEquals(20, RewardPolicy.writeXp(write, 1.0, ScenarioSession.Source.LOCAL), "the offline judge earns half");
        assertEquals(0, RewardPolicy.writeXp(write, 1.0, ScenarioSession.Source.NONE));
        assertEquals(0, RewardPolicy.writeXp(write, -3, ScenarioSession.Source.LLM));
        assertEquals(40, RewardPolicy.writeXp(write, 9, ScenarioSession.Source.LLM));
        Scenario.Stage resolve = council().stages.get(council().stages.size() - 1);
        assertEquals(40, RewardPolicy.resolveXp(resolve, true));
        assertEquals(13, RewardPolicy.resolveXp(resolve, false), "a participation reward, not a penalty");
    }

    @Test
    void theValidatorRejectsBrokenScenarios() {
        String bad = "{\"id\":\"x\",\"title\":\"t\",\"cefr\":\"C1\",\"skills\":[\"nope\"],\"facts\":{\"a\":1},\"stages\":["
                + "{\"id\":\"w\",\"type\":\"write\",\"minWords\":50,\"maxWords\":10,\"xp\":500,\"rubric\":[]},"
                + "{\"id\":\"w\",\"type\":\"decide\",\"variable\":\"v\",\"options\":[{\"value\":1,\"label\":\"a\"}]}]}";
        List<String> p = ScenarioValidator.validate(Scenario.parse(bad), known());
        String all = String.join("\n", p);
        assertTrue(all.contains("unknown skill tag nope"));
        assertTrue(all.contains("word bounds invalid"));
        assertTrue(all.contains("rubric"));
        assertTrue(all.contains("fallback"));
        assertTrue(all.contains("xp out of bounds"));
        assertTrue(all.contains("duplicate stage id"));
        assertTrue(all.contains("no resolve stage"));
    }
}
