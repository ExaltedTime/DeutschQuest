package dev.deutschquest.llm;

/** One chat message. {@code role} is "system", "user" or "assistant". */
public record Message(String role, String content) {
    public static Message system(String s) { return new Message("system", s); }
    public static Message user(String s) { return new Message("user", s); }
    public static Message assistant(String s) { return new Message("assistant", s); }
}
