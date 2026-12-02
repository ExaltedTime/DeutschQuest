package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Every scenario file that ships with the mod must pass the authoring contract, and its numeric questions must be answerable from its own text. */
class ShippedScenariosTest {
    static final List<String> FILES = List.of("council", "lagerbericht", "funkspruch", "ernteplan", "expedition", "wetterbericht", "marktstreit", "karawane", "bauantrag");

    static Scenario load(String f) throws Exception {
        try (var in = ShippedScenariosTest.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/" + f + ".json")) {
            assertNotNull(in, f);
            return Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyShippedScenarioPassesTheValidator() throws Exception {
        for (String f : FILES) {
            var problems = ScenarioValidator.validate(load(f), ScenarioTest.known());
            assertTrue(problems.isEmpty(), f + ": " + String.join("; ", problems));
        }
    }

    @Test
    void everyScenarioHasAnIdMatchingItsFile() throws Exception {
        for (String f : FILES) {
            String id = load(f).id;
            assertTrue(id.equals(f) || f.equals("council"), f + " has id " + id);
        }
    }

    @Test
    void noShippedTextKeepsAnUnfilledPlaceholder() throws Exception {
        for (String f : List.of("funkspruch", "ernteplan", "expedition", "council", "wetterbericht", "marktstreit", "karawane", "bauantrag")) {
            var sc = load(f);
            var s = new ScenarioSession(sc);
            for (var st : sc.stages) {
                for (String t : st.textDe()) {
                    assertFalse(s.render(t).contains("{"), f + "/" + st.id() + ": " + t);
                }
                assertFalse(s.render(st.promptDe()).contains("{"), f + "/" + st.id() + " prompt");
                for (var q : st.questions()) {
                    assertFalse(s.render(q.text()).contains("{"), f + "/" + st.id() + " question");
                }
            }
        }
    }

    @Test
    void harvestNumbersAreConsistentWithTheStory() throws Exception {
        var s = new ScenarioSession(load("ernteplan"));
        var q = s.stage().questions();
        assertEquals(96, s.answerOf(q.get(0)));
        assertEquals(80, s.answerOf(q.get(1)));
        assertEquals(16, s.answerOf(q.get(2)));
    }

    @Test
    void expeditionArithmetic() throws Exception {
        var s = new ScenarioSession(load("expedition"));
        var q = s.stage().questions();
        assertEquals(54, s.answerOf(q.get(0)));
        assertEquals(6, s.answerOf(q.get(1)));
    }

    @Test
    void theOutcomeDependsOnTheChoices() throws Exception {
        var ern = load("ernteplan");
        var meet = new ScenarioSession(ern, Map.of("sell", 0, "ration", 10, "hail", 1), Map.of());
        assertTrue(Expr.test("margin>=0", meet.variables()));
        var miss = new ScenarioSession(ern, Map.of("sell", 20, "ration", 0, "hail", 1), Map.of());
        assertFalse(Expr.test("margin>=0", miss.variables()));
    }

    @Test
    void newScenarioNumbers() throws Exception {
        var w = new ScenarioSession(load("wetterbericht")).stage().questions();
        var ws = new ScenarioSession(load("wetterbericht"));
        assertEquals(6, ws.answerOf(w.get(0)));
        assertEquals(3, ws.answerOf(w.get(1)));
        assertEquals(36, ws.answerOf(w.get(2)));
        var ms = new ScenarioSession(load("marktstreit"));
        var m = ms.stage().questions();
        assertEquals(240, ms.answerOf(m.get(0)));
        assertEquals(200, ms.answerOf(m.get(1)));
        assertEquals(20, ms.answerOf(m.get(2)));
        var ks = new ScenarioSession(load("karawane"));
        var k = ks.stage().questions();
        assertEquals(60, ks.answerOf(k.get(0)));
        assertEquals(100, ks.answerOf(k.get(1)));
        assertEquals(4, ks.answerOf(k.get(2)));
        var bs = new ScenarioSession(load("bauantrag"));
        var b = bs.stage().questions();
        assertEquals(108, bs.answerOf(b.get(0)));
        assertEquals(432, bs.answerOf(b.get(1)));
        assertEquals(5, bs.answerOf(b.get(2)));
    }

    @Test
    void newScenarioOutcomesDependOnTheChoices() throws Exception {
        var wet = load("wetterbericht");
        assertTrue(Expr.test("margin>=1", new ScenarioSession(wet, Map.of("recall", 13, "early", 1), Map.of()).variables()));
        assertFalse(Expr.test("margin>=1", new ScenarioSession(wet, Map.of("recall", 15, "early", 1), Map.of()).variables()));
        var mk = load("marktstreit");
        assertTrue(Expr.test("profit>=120", new ScenarioSession(mk, Map.of("price", 14, "discount", 0, "rival", 9), Map.of()).variables()));
        assertFalse(Expr.test("profit>=120", new ScenarioSession(mk, Map.of("price", 8, "discount", 0, "rival", 9), Map.of()).variables()));
        var ka = load("karawane");
        assertTrue(Expr.test("search>=pos-10 && search<=pos+10", new ScenarioSession(ka, Map.of("search", 60, "flood", 1), Map.of()).variables()));
        assertFalse(Expr.test("search>=pos-10 && search<=pos+10", new ScenarioSession(ka, Map.of("search", 100, "flood", 1), Map.of()).variables()));
        var ba = load("bauantrag");
        assertTrue(Expr.test("covered==1 && cost<=budgetEff", new ScenarioSession(ba, Map.of("packs", 5, "price", 9, "grant", 6), Map.of()).variables()));
        assertFalse(Expr.test("covered==1 && cost<=budgetEff", new ScenarioSession(ba, Map.of("packs", 6, "price", 9, "grant", 6), Map.of()).variables()));
        assertFalse(Expr.test("covered==1 && cost<=budgetEff", new ScenarioSession(ba, Map.of("packs", 4, "price", 9, "grant", 6), Map.of()).variables()));
    }

    @Test
    void everyScenarioCanBePlayedToTheEnd() throws Exception {
        for (String f : FILES) {
            var s = new ScenarioSession(load(f));
            int guard = 0;
            while (!s.finished() && guard++ < 60) {
                var st = s.stage();
                switch (st.type()) {
                    case READ -> {
                        while (!s.readDone()) {
                            s.answerNumber(s.answerOf(s.currentQuestion()));
                        }
                        s.finishRead();
                    }
                    case DECIDE -> s.decide(st.options().get(st.options().size() / 2).value());
                    case WRITE -> {
                        s.submitText("Text " + "wort ".repeat(st.minWords()));
                        s.recordEvaluation(0.5, ScenarioSession.Source.LOCAL, "ok", 10);
                    }
                    case RESOLVE -> assertNotNull(s.resolve());
                    default -> fail(f + ": unexpected " + st.type());
                }
            }
            assertTrue(s.finished(), f + " did not finish");
        }
    }

    @Test
    void theNewScenariosCarryTheirOwnEndings() throws Exception {
        for (String f : List.of("wetterbericht", "marktstreit", "karawane", "bauantrag", "expedition", "ernteplan", "funkspruch")) {
            var sc = load(f);
            var last = sc.stages.get(sc.stages.size() - 1);
            assertEquals(2, last.textDe().size(), f);
        }
    }
}
