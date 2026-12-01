package dev.deutschquest.learning;

import java.util.List;

/**
 * One answered task. {@code score} is already normalised to 0..1 (a deterministic check gives 0, 0.5 or 1; a rubric gives the mean of its 0-4 scores divided by 4).
 * An attempt only updates a skill if the task genuinely tests it.
 */
public record Attempt(
        String taskId,
        List<String> skills,
        int difficulty,
        double score,
        int hints,
        Modality modality,
        String context,
        boolean uncertain,
        long timeMillis) {

    public Attempt {
        skills = List.copyOf(skills);
        score = Math.max(0, Math.min(1, score));
        difficulty = Math.max(1, Math.min(5, difficulty));
    }

    /** True when the player did it without help and the judgement is reliable. */
    public boolean independentSuccess() {
        return hints == 0 && !uncertain && score >= 0.7;
    }

    public boolean failure() {
        return !uncertain && score < 0.5;
    }
}
