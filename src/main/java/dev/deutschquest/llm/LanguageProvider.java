package dev.deutschquest.llm;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The only thing the game knows about an LLM. Implementations are asynchronous and must never touch game state.
 * The provider returns text; {@link ResponseValidator} decides whether it may be used.
 */
public interface LanguageProvider {
    /** Model judges an answer; {@code schemaJson} is the JSON schema the reply must follow. */
    CompletableFuture<RawResponse> chat(List<Message> messages, String schemaName, String schemaJson, int maxCompletionTokens);

    /** Speech to text (German unless {@code languageHint} says otherwise). Providers without it throw {@link UnsupportedOperationException}. */
    default CompletableFuture<RawResponse> transcribe(byte[] audio, String filename, String languageHint) {
        return CompletableFuture.failedFuture(new UnsupportedOperationException("transcription not supported"));
    }

    /** A short name for logs, e.g. "groq:openai/gpt-oss-20b". Never contains a key. */
    String name();
}
