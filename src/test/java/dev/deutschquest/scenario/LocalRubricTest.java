package dev.deutschquest.scenario;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

class LocalRubricTest {
    private static Scenario.Stage stage(String id) throws Exception {
        Scenario sc = ScenarioTest.council();
        return sc.stages.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }

    static final String GOOD = "Ich empfehle dem Rat, zehn Einheiten an Birkenfurt abzugeben, weil unsere Vorräte von 60 Einheiten den Wochenbedarf von 45 Einheiten übersteigen. "
            + "Obwohl der Händler ein Angebot macht, sollten wir nichts kaufen, da die Stadtkasse nur zehn Smaragde besitzt. Andererseits hilft eine milde Rationierung, falls eine Straße gesperrt wird. "
            + "Deshalb schlage ich vor, die Reserve zu schützen, damit Eisenhain auch bei einem Rückschlag handlungsfähig bleibt, zumal Nachbarn einander helfen sollten. "
            + "Außerdem sollte der Rat die Lage in der kommenden Woche erneut prüfen, sofern sich die Ernte der Nachbarn nicht erholt hat.";

    @Test
    void aGoodProposalScoresHighOnTheDimensionsItCanAssess() throws Exception {
        LocalRubric.Result r = LocalRubric.evaluate(GOOD, stage("proposal"), List.of());
        assertEquals(4, r.scores().get("task"));
        assertTrue(r.scores().get("grammar") >= 3, r.scores().toString());
        assertTrue(r.scores().get("coherence") >= 2, r.scores().toString());
        assertEquals(4, r.scores().get("evidence"));
        assertTrue(r.scores().get("alternatives") >= 2, r.scores().toString());
        assertFalse(r.scores().containsKey("consistency"), "what it cannot judge is left out, not guessed");
        assertTrue(r.normalised(List.of()) > 0.6, r.scores().toString());
    }

    @Test
    void aShortInformalTextWithoutFactsScoresLowAndGetsConcreteAdvice() throws Exception {
        LocalRubric.Result r = LocalRubric.evaluate("Das ist echt krass, wir sollten halt helfen.", stage("proposal"), List.of());
        assertEquals(1, r.scores().get("register"));
        assertEquals(1, r.scores().get("evidence"));
        assertTrue(r.scores().get("task") <= 2);
        String notes = String.join(" ", r.notesDe());
        assertTrue(notes.contains("kürzer als verlangt") && notes.contains("umgangssprachlich") && notes.contains("Zahlen"));
    }

    @Test
    void responsivenessCountsTheChallengeKeywords() throws Exception {
        Scenario.Stage st = stage("opposition");
        List<String> kw = List.of("Rückschlag", "Bevölkerung", "Vorrat", "Reserve");
        LocalRubric.Result hit = LocalRubric.evaluate("Der Einwand ist berechtigt, denn ein Rückschlag träfe die Bevölkerung hart; dennoch bleibt eine Reserve, die den Vorrat schützt.", st, kw);
        LocalRubric.Result miss = LocalRubric.evaluate("Das sehe ich anders, weil Hilfe wichtig ist, jedoch nicht um jeden Preis.", st, kw);
        assertEquals(4, hit.scores().get("responsiveness"));
        assertEquals(1, miss.scores().get("responsiveness"));
    }

    @Test
    void anEmptyOrNullTextDoesNotCrash() throws Exception {
        for (String t : new String[] {null, "", "   "}) {
            LocalRubric.Result r = LocalRubric.evaluate(t, stage("proposal"), List.of());
            assertEquals(0, r.words());
            assertEquals(1, r.scores().get("task"));
        }
    }

    @Test
    void tokenisationHandlesUmlautsAndPunctuation() {
        assertEquals(List.of("größere", "änderungen", "über", "straße"), LocalRubric.tokens("Größere Änderungen, über (Straße)!"));
    }
}
