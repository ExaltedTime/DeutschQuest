package dev.deutschquest.llm;

import java.util.List;

/**
 * Everything the model is told about one task. Nothing here identifies the player: {@code taskId} is a pseudonymous id,
 * the facts are the scenario's own, and {@code playerText} is untrusted data.
 */
public record EvalRequest(
        String taskId,
        String cefrTarget,
        List<String> skillTags,
        String taskInstructions,
        String scenarioFacts,
        List<String> rubricDimensions,
        String playerText) {

    public EvalRequest {
        skillTags = List.copyOf(skillTags);
        rubricDimensions = List.copyOf(rubricDimensions);
    }
}
