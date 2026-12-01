package dev.deutschquest.llm;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * A provider that plays back scripted replies: for tests and for running the game with no network. Each call takes the next step;
 * the last step repeats. A step can be a reply, a failure, a delay, or a call that never completes (a timeout).
 */
public final class ScriptedProvider implements LanguageProvider {
    private final ConcurrentLinkedQueue<Supplier<CompletableFuture<RawResponse>>> steps = new ConcurrentLinkedQueue<>();
    private Supplier<CompletableFuture<RawResponse>> last;
    private final AtomicInteger calls = new AtomicInteger();
    private volatile List<Message> lastMessages = List.of();
    private final java.util.concurrent.CopyOnWriteArrayList<Integer> tokenCaps = new java.util.concurrent.CopyOnWriteArrayList<>();

    public ScriptedProvider reply(String content, int totalTokens) {
        return add(() -> CompletableFuture.completedFuture(new RawResponse(content, new Usage(totalTokens / 2, totalTokens - totalTokens / 2, totalTokens), "scripted")));
    }

    public ScriptedProvider fail(LlmException e) {
        return add(() -> CompletableFuture.failedFuture(e));
    }

    /** A call that never completes (the gateway's deadline must fire). */
    public ScriptedProvider hang() {
        return add(CompletableFuture::new);
    }

    public ScriptedProvider replyAfter(long millis, String content, int totalTokens) {
        return add(() -> CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new RawResponse(content, new Usage(totalTokens / 2, totalTokens - totalTokens / 2, totalTokens), "scripted");
        }));
    }

    private ScriptedProvider add(Supplier<CompletableFuture<RawResponse>> s) {
        steps.add(s);
        last = s;
        return this;
    }

    public int calls() {
        return calls.get();
    }

    /** The max_completion_tokens of every call, in order. */
    public List<Integer> tokenCaps() {
        return tokenCaps;
    }

    public List<Message> lastMessages() {
        return lastMessages;
    }

    @Override
    public CompletableFuture<RawResponse> chat(List<Message> messages, String schemaName, String schemaJson, int maxCompletionTokens) {
        calls.incrementAndGet();
        tokenCaps.add(maxCompletionTokens);
        lastMessages = List.copyOf(messages);
        Supplier<CompletableFuture<RawResponse>> s = steps.poll();
        if (s == null) {
            s = last;
        }
        return s == null ? CompletableFuture.failedFuture(new LlmException(LlmException.Kind.NETWORK, "no script")) : s.get();
    }

    private volatile Supplier<CompletableFuture<RawResponse>> transcript;
    private final AtomicInteger transcribeCalls = new AtomicInteger();

    /** Script the speech-to-text reply. */
    public ScriptedProvider transcript(String text) {
        transcript = () -> CompletableFuture.completedFuture(new RawResponse(text, Usage.NONE, "scripted-stt"));
        return this;
    }

    public ScriptedProvider transcriptFails(LlmException e) {
        transcript = () -> CompletableFuture.failedFuture(e);
        return this;
    }

    public int transcribeCalls() {
        return transcribeCalls.get();
    }

    @Override
    public CompletableFuture<RawResponse> transcribe(byte[] audio, String filename, String languageHint) {
        transcribeCalls.incrementAndGet();
        return transcript == null ? CompletableFuture.failedFuture(new LlmException(LlmException.Kind.NETWORK, "no script")) : transcript.get();
    }

    @Override
    public String name() {
        return "scripted";
    }
}
