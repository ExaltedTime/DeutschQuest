package dev.deutschquest.llm;

/** A failed provider call. {@code kind} tells the gateway whether retrying is sensible. */
public class LlmException extends Exception {
    public enum Kind { RATE_LIMITED, TIMEOUT, SERVER_ERROR, BAD_REQUEST, AUTH, NETWORK, CANCELLED, OUTPUT_INVALID }

    private final Kind kind;
    private final long retryAfterMillis;

    public LlmException(Kind kind, String message, long retryAfterMillis) {
        super(message);
        this.kind = kind;
        this.retryAfterMillis = retryAfterMillis;
    }

    public LlmException(Kind kind, String message) {
        this(kind, message, 0);
    }

    public Kind kind() { return kind; }

    /** From a Retry-After header, 0 if absent. */
    public long retryAfterMillis() { return retryAfterMillis; }

    public boolean transient5xx() { return kind == Kind.SERVER_ERROR; }
}
