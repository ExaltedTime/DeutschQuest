package dev.deutschquest.llm;

/** What a provider returns: the model's text and the usage the account was charged. */
public record RawResponse(String content, Usage usage, String model) {}
