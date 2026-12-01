package dev.deutschquest.llm;

import java.util.List;
import java.util.Set;

final class TestData {
    static final List<String> DIMS = List.of("task", "grammar", "lexis", "coherence", "register");
    static final Set<String> TAGS = Set.of("grammar.case.dative", "grammar.case.genitive", "grammar.syntax.subordinate", "lexis.collocation", "discourse.argumentation");
    static final String PLAYER = "Trotz dem Mangel an Eisen sollten wir mit den Händler sprechen.";

    static EvalRequest request() {
        return request(PLAYER);
    }

    static EvalRequest request(String player) {
        return new EvalRequest("council-1", "C1", List.of("grammar.case.genitive"), "Schlage eine Lösung vor.", "Das Dorf hat 60 Nahrungseinheiten.", DIMS, player);
    }

    static String json(String verdict, String spans, String tags) {
        return "{\"verdict\":\"" + verdict + "\",\"correctedText\":\"Trotz des Mangels an Eisen sollten wir mit den Händlern sprechen.\","
                + "\"explanationDe\":\"Trotz verlangt den Genitiv.\",\"errorTags\":" + tags + ",\"rubricScores\":{\"task\":3,\"grammar\":1,\"lexis\":3,\"coherence\":3,\"register\":3},"
                + "\"nextPrompt\":\"Formuliere es höflicher.\",\"evidenceSpans\":" + spans + "}";
    }

    static String goodJson() {
        return json("partial", "[\"Trotz dem Mangel\"]", "[\"grammar.case.genitive\"]");
    }

    private TestData() {}
}
