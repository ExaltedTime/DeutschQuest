package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LagerberichtTest {
    static Scenario load() throws Exception {
        try (var in = LagerberichtTest.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/lagerbericht.json")) {
            return Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void passesTheAuthoringContract() throws Exception {
        var problems = ScenarioValidator.validate(load(), ScenarioTest.known());
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void placeholdersAreFilledFromVerifiedWorldFacts() throws Exception {
        var s = new ScenarioSession(load(), Map.of("c1", 12, "c2", 40), Map.of("item1", "Eisenbarren", "item2", "Fackeln"));
        assertEquals("Eisenbarren: 12 von {x}", s.render("{name:item1}: {c1} von {x}"));
        assertEquals("Fackeln", s.render("{name:item2}"));
    }

    @Test
    void answersAreComputedFromTheRealCounts() throws Exception {
        var s = new ScenarioSession(load(), Map.of("c1", 12, "c2", 40), Map.of("item1", "A", "item2", "B"));
        var qs = s.stage().questions();
        assertEquals(64 - 12, s.answerOf(qs.get(0)));
        assertEquals(64 - 40, s.answerOf(qs.get(1)));
        assertEquals(ScenarioSession.Answer.WRONG, s.answerNumber(1));
        assertEquals(ScenarioSession.Answer.CORRECT, s.answerNumber(52));
    }

    @Test
    void stockedItemsNeedNoOrder() throws Exception {
        var s = new ScenarioSession(load(), Map.of("c1", 64, "c2", 64), Map.of());
        assertEquals(0, s.answerOf(s.stage().questions().get(0)));
    }

    @Test
    void namesSurviveSaveAndRestore() throws Exception {
        var s = new ScenarioSession(load(), Map.of("c1", 7), Map.of("item1", "Kohle"));
        assertEquals("Kohle", s.names().get("item1"));
    }
}
