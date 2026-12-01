package dev.deutschquest.llm;

import java.util.List;
import java.util.Map;

/** Validated feedback. Only produced by {@link ResponseValidator}; every field is bounded and the evidence spans occur in the player's text. */
public record Feedback(
        Verdict verdict,
        String correctedText,
        String explanationDe,
        List<String> errorTags,
        Map<String, Integer> rubricScores,
        String nextPrompt,
        List<String> evidenceSpans,
        Usage usage) {

    /** Score of a rubric dimension, or -1 when the model gave none. */
    public int score(String dimension) {
        return rubricScores.getOrDefault(dimension, -1);
    }
}
