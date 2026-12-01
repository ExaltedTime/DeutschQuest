package dev.deutschquest.learning;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LearningDataTest {
    static final long NOW = 1_700_000_000_000L;

    @Test
    void jsonRoundTripKeepsEverything() {
        LearningData d = new LearningData();
        d.record(new Attempt("t1", List.of("grammar.case", "grammar.gender"), 3, 1.0, 0, Modality.PRODUCTION, "quiz", false, 0), null, NOW);
        d.record(new Attempt("t2", List.of("grammar.case"), 3, 0.0, 0, Modality.RECOGNITION, "chest", false, 0), "Dativ", NOW + 1000);
        LearningData back = LearningData.fromJson(d.toJson());
        assertEquals(d.toJson(), back.toJson());
        assertEquals(2, back.skills().size());
        assertEquals(List.of("Dativ"), back.skill("grammar.case").recentErrorList());
        assertEquals(2, back.log().size());
    }

    @Test
    void unreadableJsonGivesAnEmptyModel() {
        assertTrue(LearningData.fromJson("{broken").skills().isEmpty());
        assertTrue(LearningData.fromJson("").skills().isEmpty());
        assertTrue(LearningData.fromJson("{\"skills\":5}").skills().isEmpty());
    }

    @Test
    void migrationIsCautious() {
        LearningData d = LearningData.migrate(Map.of("grammar.case", new int[] {200, 5}, "lexis.vocab.tiere", new int[] {0, 0}), NOW);
        SkillState s = d.skills().get("grammar.case");
        assertNotNull(s);
        assertNull(d.skills().get("lexis.vocab.tiere"), "no evidence, no skill");
        assertTrue(s.mastery <= 0.7, "capped");
        assertTrue(s.evidenceCount <= 10);
        assertFalse(s.secure(), "an old deck never makes a skill secure");
        assertTrue(NOW >= s.dueAt, "due again, so the engine re-checks it");
    }

    @Test
    void uncertainAttemptsDoNotEnterTheTrendLog() {
        LearningData d = new LearningData();
        d.record(new Attempt("t", List.of("grammar.case"), 3, 0.0, 0, Modality.PRODUCTION, "llm", true, 0), null, NOW);
        assertTrue(d.log().isEmpty());
        assertEquals(1, d.skill("grammar.case").evidenceCount, "but the skill still gets the (halved) evidence");
    }

    @Test
    void theLogIsBounded() {
        LearningData d = new LearningData();
        for (int i = 0; i < LearningData.LOG_SIZE + 50; i++) {
            d.record(new Attempt("t" + i, List.of("grammar.case"), 3, 1, 0, Modality.PRODUCTION, "q", false, 0), null, NOW + i);
        }
        assertEquals(LearningData.LOG_SIZE, d.log().size());
    }

    @Test
    void dashboardSeparatesModalitiesAndNeverClaimsACefrLevel() {
        LearningData d = new LearningData();
        for (int i = 0; i < 12; i++) {
            d.record(new Attempt("r" + i, List.of("grammar.case"), 3, 1, 0, Modality.RECOGNITION, "quiz", false, 0), null, NOW + i);
        }
        d.record(new Attempt("p", List.of("grammar.case"), 3, 0, 0, Modality.PRODUCTION, "quiz", false, 0), "Kasus", NOW + 100);
        List<Dashboard.CategoryView> v = Dashboard.view(d);
        assertEquals(1, v.size());
        assertEquals(1.0, v.get(0).recognition(), 1e-9);
        assertEquals(0.0, v.get(0).production(), 1e-9);
        assertEquals(-1.0, v.get(0).transfer(), 1e-9, "no transfer evidence yet");
        String all = String.join("\n", Dashboard.lines(d));
        assertTrue(all.contains("Erkennen 100 %") && all.contains("Anwenden 0 %") && all.contains("Transfer –"));
        assertTrue(all.contains("Kasus"));
        assertFalse(all.matches("(?s).*\\b(B2|C1|C2)\\b.*"), "no claimed level");
        assertTrue(all.contains("kein GER-Zertifikat"));
    }

    @Test
    void emptyDashboardSaysSo() {
        assertEquals(1, Dashboard.lines(new LearningData()).size());
    }

    @Test
    void everyGrammarTopicMapsToASkill() {
        for (String t : List.of("artikel", "kasus", "konjunktiv1", "konjunktiv2", "passiv", "nebensatz", "szenario", "text", "chronik", "gesetz")) {
            assertNotEquals(List.of("grammar.general"), Skills.forTopic(t), t);
        }
        assertEquals(List.of("grammar.general"), Skills.forTopic("unbekannt"));
        assertEquals(List.of("lexis.vocab.tiere", "grammar.gender"), Skills.forWord("tiere", true, true));
        assertEquals("grammar", Skills.category("grammar.case.genitive"));
    }
}
