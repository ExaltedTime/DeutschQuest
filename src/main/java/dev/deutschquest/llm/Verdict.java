package dev.deutschquest.llm;

/** The model's judgement of an answer. {@code UNCERTAIN} is never punished. */
public enum Verdict {
    CORRECT, PARTIAL, INCORRECT, UNCERTAIN;

    public static Verdict parse(String s) {
        if (s == null) {
            return UNCERTAIN;
        }
        return switch (s.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "correct" -> CORRECT;
            case "partial" -> PARTIAL;
            case "incorrect" -> INCORRECT;
            default -> UNCERTAIN;
        };
    }
}
