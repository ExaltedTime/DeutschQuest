package dev.deutschquest.llm;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * Orchestrates one evaluation: budget reservation, a bounded worker pool, a deadline, one retry of a transient 5xx, validation, and settlement of the
 * real token usage. It never throws into the caller: every path ends in an {@link Outcome}. It never touches game state; the caller hops back onto the
 * server thread, checks that the player, world and request id still match (see {@link Handle#generation}), and only then applies the result.
 *
 * <p>Failures are <b>non-punitive</b>: a {@link Fallback} means "use a local exercise or offer a retry", never "the player was wrong".
 */
public final class LlmGateway {
    public enum Reason { DISABLED, NO_KEY, BUDGET, PACED, BUSY, RATE_LIMITED, TIMEOUT, SERVER_ERROR, AUTH, NETWORK, INVALID, CANCELLED }

    public sealed interface Outcome permits Success, Fallback {}
    public record Success(Feedback feedback) implements Outcome {}
    public record Fallback(Reason reason, String detail) implements Outcome {}

    public record Config(boolean enabled, Duration deadline, int workers, int queue, int maxCompletionTokens, int estimatedPromptTokens, boolean retryTransient) {
        public static Config defaults() {
            return new Config(true, Duration.ofSeconds(20), 2, 8, 1200, 500, true);
        }
    }

    /** What the caller needs to recognise a stale answer. */
    public record Handle(UUID player, long generation, CompletableFuture<Outcome> result) {}

    private final LanguageProvider provider;
    private final QuotaLedger ledger;
    private final ResponseValidator validator;
    private final Config config;
    private final List<String> allowedTags;
    private final ThreadPoolExecutor pool;
    private final LongSupplier clock;
    private final Map<UUID, Long> pending = new ConcurrentHashMap<>();
    private final Map<UUID, Long> generation = new ConcurrentHashMap<>();
    private final PlayPacer pacer;
    private final AtomicLong ids = new AtomicLong();

    public LlmGateway(LanguageProvider provider, QuotaLedger ledger, ResponseValidator validator, Config config, List<String> allowedTags, LongSupplier clock) {
        this(provider, ledger, validator, config, allowedTags, clock, null);
    }

    /** @param pacer spreads the budget over play time; null = no pacing */
    public LlmGateway(LanguageProvider provider, QuotaLedger ledger, ResponseValidator validator, Config config, List<String> allowedTags, LongSupplier clock, PlayPacer pacer) {
        this.pacer = pacer;
        this.provider = provider;
        this.ledger = ledger;
        this.validator = validator;
        this.config = config;
        this.allowedTags = List.copyOf(allowedTags);
        this.clock = clock;
        this.pool = new ThreadPoolExecutor(config.workers(), config.workers(), 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(config.queue()), r -> {
            Thread t = new Thread(r, "deutschquest-llm");
            t.setDaemon(true);
            return t;
        });
    }

    public LanguageProvider provider() {
        return provider;
    }

    public PlayPacer pacer() {
        return pacer;
    }

    public QuotaLedger.Status budget() {
        return ledger.status();
    }

    public int estimatedTokens() {
        return config.estimatedPromptTokens() + config.maxCompletionTokens();
    }

    /** Starts an evaluation with high priority. At most one is pending per player. */
    public Handle evaluate(UUID player, EvalRequest request) {
        return evaluate(player, request, PlayPacer.Priority.HIGH);
    }

    public Handle evaluate(UUID player, EvalRequest request, PlayPacer.Priority priority) {
        long gen = generation.getOrDefault(player, 0L);
        if (!config.enabled()) {
            return done(player, gen, new Fallback(Reason.DISABLED, "LLM feedback is switched off"));
        }
        if (pending.putIfAbsent(player, ids.incrementAndGet()) != null) {
            return done(player, gen, new Fallback(Reason.BUSY, "an evaluation is already running for this player"));
        }
        if (pacer != null && !pacer.tryAcquire(estimatedTokens(), priority)) {
            pending.remove(player);
            return done(player, gen, new Fallback(Reason.PACED, "the budget is spread over play time; next call in about " + (pacer.millisUntilNext(estimatedTokens()) / 1000) + " s of play"));
        }
        QuotaLedger.Reservation res = ledger.tryReserve(estimatedTokens());
        if (res == null) {
            if (pacer != null) {
                pacer.refund(estimatedTokens());
            }
            pending.remove(player);
            boolean waiting = clock.getAsLong() < ledger.blockedUntilMillis();
            return done(player, gen, new Fallback(waiting ? Reason.RATE_LIMITED : Reason.BUDGET, waiting ? "the service asked us to wait" : "the daily or per-minute budget is used up"));
        }
        CompletableFuture<Outcome> out = new CompletableFuture<>();
        try {
            pool.execute(() -> {
                try {
                    out.complete(run(player, gen, request, res));
                } catch (Throwable t) { // never let a bug escape as an exception into the game
                    ledger.settle(res, res.tokens());
                    out.complete(new Fallback(Reason.NETWORK, "internal error: " + t.getClass().getSimpleName()));
                } finally {
                    pending.remove(player);
                }
            });
        } catch (RejectedExecutionException e) {
            ledger.cancel(res);
            if (pacer != null) {
                pacer.refund(estimatedTokens());
            }
            pending.remove(player);
            return done(player, gen, new Fallback(Reason.BUSY, "too many evaluations queued"));
        }
        return new Handle(player, gen, out);
    }

    /** Result of a speech-to-text call: the text, or a non-punitive reason why there is none. */
    public record Transcription(String text, Reason reason, String detail) {
        public boolean ok() { return reason == null; }
    }

    private final java.util.Set<UUID> transcribing = ConcurrentHashMap.newKeySet();

    /** Budget units for a clip: audio seconds are billed separately by the provider, but they spend the same play-time allowance (15 units per second, at least 100). */
    public static int transcriptionCost(int seconds) {
        return Math.max(100, seconds * 15);
    }

    /** Transcribes a short recorded clip. Same budget, pacing and failure rules as {@link #evaluate}; one clip per player at a time; no retry (the player can simply record again). */
    public CompletableFuture<Transcription> transcribe(UUID player, byte[] wav, int seconds) {
        if (!config.enabled()) {
            return CompletableFuture.completedFuture(new Transcription("", Reason.DISABLED, "LLM features are switched off"));
        }
        if (!transcribing.add(player)) {
            return CompletableFuture.completedFuture(new Transcription("", Reason.BUSY, "a recording is already being transcribed"));
        }
        int cost = transcriptionCost(seconds);
        if (pacer != null && !pacer.tryAcquire(cost, PlayPacer.Priority.HIGH)) {
            transcribing.remove(player);
            return CompletableFuture.completedFuture(new Transcription("", Reason.PACED, "spread over play time"));
        }
        QuotaLedger.Reservation res = ledger.tryReserve(cost);
        if (res == null) {
            if (pacer != null) {
                pacer.refund(cost);
            }
            transcribing.remove(player);
            boolean waiting = clock.getAsLong() < ledger.blockedUntilMillis();
            return CompletableFuture.completedFuture(new Transcription("", waiting ? Reason.RATE_LIMITED : Reason.BUDGET, "budget"));
        }
        CompletableFuture<Transcription> out = new CompletableFuture<>();
        long gen = generation.getOrDefault(player, 0L);
        try {
            pool.execute(() -> {
                try {
                    RawResponse raw = provider.transcribe(wav, "clip.wav", "de").orTimeout(config.deadline().toMillis() * 2, TimeUnit.MILLISECONDS).get();
                    ledger.settle(res, cost);
                    if (generation.getOrDefault(player, 0L) != gen) {
                        out.complete(new Transcription("", Reason.CANCELLED, "cancelled"));
                    } else {
                        out.complete(new Transcription(sanitize(raw.content()), null, ""));
                    }
                } catch (java.util.concurrent.ExecutionException | java.util.concurrent.CancellationException e) {
                    LlmException f = GroqProvider.unwrap(e);
                    if (f.kind() == LlmException.Kind.RATE_LIMITED) {
                        ledger.blockFor(f.retryAfterMillis() > 0 ? f.retryAfterMillis() : 30_000);
                    }
                    ledger.settle(res, f.kind() == LlmException.Kind.TIMEOUT ? cost : 0);
                    out.complete(new Transcription("", reasonOf(f), f.getMessage()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    ledger.settle(res, 0);
                    out.complete(new Transcription("", Reason.CANCELLED, "interrupted"));
                } catch (Throwable t) {
                    ledger.settle(res, cost);
                    out.complete(new Transcription("", Reason.NETWORK, "internal error: " + t.getClass().getSimpleName()));
                } finally {
                    transcribing.remove(player);
                }
            });
        } catch (RejectedExecutionException e) {
            ledger.cancel(res);
            if (pacer != null) {
                pacer.refund(cost);
            }
            transcribing.remove(player);
            return CompletableFuture.completedFuture(new Transcription("", Reason.BUSY, "too many requests queued"));
        }
        return out;
    }

    /** A transcript is player text: no control or formatting characters, no leading slash, bounded length. */
    static String sanitize(String t) {
        String c = t == null ? "" : t.replaceAll("[\\p{Cntrl}\u00a7]", " ").replaceAll("\\s+", " ").strip();
        while (c.startsWith("/")) {
            c = c.substring(1).strip();
        }
        return c.length() > 1500 ? c.substring(0, 1500) : c;
    }

    /** A new generation: results of earlier evaluations of this player are recognised as stale ({@link #isStale}). Pending ones finish as CANCELLED. */
    public void cancel(UUID player) {
        generation.merge(player, 1L, Long::sum);
    }

    public boolean isStale(Handle h) {
        return generation.getOrDefault(h.player(), 0L) != h.generation();
    }

    public void shutdown() {
        pool.shutdownNow();
    }

    private Handle done(UUID p, long gen, Outcome o) {
        return new Handle(p, gen, CompletableFuture.completedFuture(o));
    }

    private Outcome run(UUID player, long gen, EvalRequest request, QuotaLedger.Reservation res) {
        List<Message> messages = PromptFactory.evaluation(request, allowedTags);
        String schema = PromptFactory.schema(request.rubricDimensions());
        long deadline = clock.getAsLong() + config.deadline().toMillis();
        QuotaLedger.Reservation current = res;
        int retryCap = config.maxCompletionTokens();
        RawResponse raw = null;
        LlmException failure = null;
        for (int attempt = 0; attempt < (config.retryTransient() ? 2 : 1); attempt++) {
            if (attempt == 1) {
                // retry a transient server error once, with jitter, only if time and budget remain
                long wait = 200 + ThreadLocalRandom.current().nextLong(400);
                if (clock.getAsLong() + wait + 1000 >= deadline) {
                    break;
                }
                sleep(wait);
                QuotaLedger.Reservation again = ledger.tryReserve(estimatedTokens());
                if (again == null) {
                    break;
                }
                current = again;
            }
            long left = Math.max(1, deadline - clock.getAsLong());
            int cap = attempt == 0 ? config.maxCompletionTokens() : retryCap;
            try {
                raw = provider.chat(messages, PromptFactory.SCHEMA_NAME, schema, cap).orTimeout(left, TimeUnit.MILLISECONDS).get();
                failure = null;
                break;
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.CancellationException e) {
                failure = GroqProvider.unwrap(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                failure = new LlmException(LlmException.Kind.CANCELLED, "interrupted");
            }
            if (failure.kind() == LlmException.Kind.RATE_LIMITED) {
                ledger.blockFor(failure.retryAfterMillis() > 0 ? failure.retryAfterMillis() : 30_000);
                ledger.settle(current, 0);
                break;
            }
            if (failure.kind() == LlmException.Kind.AUTH || failure.kind() == LlmException.Kind.BAD_REQUEST) {
                ledger.settle(current, 0);
                break;
            }
            if (failure.kind() == LlmException.Kind.OUTPUT_INVALID) {
                retryCap = config.maxCompletionTokens() * 2; // the reply was cut off: ask once more with room for the reasoning
                ledger.settle(current, 0);
                continue;
            }
            if (!failure.transient5xx()) {
                ledger.settle(current, current.tokens()); // unknown usage after a timeout: stay conservative
                break;
            }
            ledger.settle(current, 0);
        }
        if (raw == null) {
            LlmException f = failure != null ? failure : new LlmException(LlmException.Kind.TIMEOUT, "no time left");
            return new Fallback(reasonOf(f), f.getMessage());
        }
        int used = raw.usage().totalTokens() > 0 ? raw.usage().totalTokens() : current.tokens();
        ledger.settle(current, used);
        if (pacer != null && used < estimatedTokens()) {
            pacer.refund(estimatedTokens() - used); // the estimate is conservative: unused tokens go back so the pace follows real usage
        }
        if (generation.getOrDefault(player, 0L) != gen) {
            return new Fallback(Reason.CANCELLED, "the session was cancelled");
        }
        ResponseValidator.Result r = validator.validate(raw.content(), request, raw.usage());
        if (r instanceof ResponseValidator.Valid v) {
            return new Success(v.feedback());
        }
        return new Fallback(Reason.INVALID, ((ResponseValidator.Invalid) r).reason());
    }

    private static Reason reasonOf(LlmException e) {
        return switch (e.kind()) {
            case RATE_LIMITED -> Reason.RATE_LIMITED;
            case TIMEOUT -> Reason.TIMEOUT;
            case SERVER_ERROR -> Reason.SERVER_ERROR;
            case AUTH -> Reason.AUTH;
            case CANCELLED -> Reason.CANCELLED;
            case BAD_REQUEST, NETWORK -> Reason.NETWORK;
            case OUTPUT_INVALID -> Reason.INVALID;
        };
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
