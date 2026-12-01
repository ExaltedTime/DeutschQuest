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

    public List<Message> lastMessages() {
        return lastMessages;
    }

    @Override
    public CompletableFuture<RawResponse> chat(List<Message> messages, String schemaName, String schemaJson, int maxCompletionTokens) {
        calls.incrementAndGet();
        lastMessages = List.copyOf(messages);
        Supplier<CompletableFuture<RawResponse>> s = steps.poll();
        if (s == null) {
            s = last;
        }
        return s == null ? CompletableFuture.failedFuture(new LlmException(LlmException.Kind.NETWORK, "no script")) : s.get();
    }

    @Override
    public String name() {
        return "scripted";
    }
}
