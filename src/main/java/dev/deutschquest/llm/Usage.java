package dev.deutschquest.llm;

/** Token usage reported by the provider (reasoning tokens are included in {@code completionTokens}). */
public record Usage(int promptTokens, int completionTokens, int totalTokens) {
    public static final Usage NONE = new Usage(0, 0, 0);
}
