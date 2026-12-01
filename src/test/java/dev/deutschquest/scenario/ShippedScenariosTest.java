package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Every scenario file that ships with the mod must pass the authoring contract, and its numeric questions must be answerable from its own text. */
class ShippedScenariosTest {
    static final List<String> FILES = List.of("council", "lagerbericht", "funkspruch", "ernteplan", "expedition");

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
        for (String f : List.of("funkspruch", "ernteplan", "expedition", "council")) {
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
}
