package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class FunkspruchTest {
    private static Scenario load() throws Exception {
        try (var in = FunkspruchTest.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/funkspruch.json")) {
            return Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void passesTheAuthoringContract() throws Exception {
        var problems = ScenarioValidator.validate(load(), ScenarioTest.known());
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void firstStageIsAListeningStageWithComputedAnswers() throws Exception {
        var sc = load();
        assertTrue(sc.stages.get(0).audio());
        var s = new ScenarioSession(sc);
        var qs = s.stage().questions();
        assertEquals(5, s.answerOf(qs.get(0)));
        assertEquals(11, s.answerOf(qs.get(1)));
        assertEquals(3, s.answerOf(qs.get(2)));
    }

    @Test
    void readingTheTranscriptCountsAsHelp() throws Exception {
        var s = new ScenarioSession(load());
        assertFalse(s.assistedNumbers());
        s.assist();
        assertTrue(s.assistedNumbers());
    }

    @Test
    void theSpokenTextContainsTheNumbersTheQuestionsNeed() throws Exception {
        var s = new ScenarioSession(load());
        String text = String.join(" ", s.stage().textDe().stream().map(s::render).toList());
        for (String n : new String[] {"14", "35", "7", "3"}) {
            assertTrue(text.contains(n), "the radio message must state " + n);
        }
        assertFalse(text.contains("{"), "no unfilled placeholder");
    }
}
