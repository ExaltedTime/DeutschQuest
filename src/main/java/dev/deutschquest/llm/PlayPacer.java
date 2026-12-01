package dev.deutschquest.llm;

import java.util.function.LongSupplier;

/**
 * Spreads the API budget over <b>play time</b>, so that the day's token allowance is used up after roughly {@code hoursToExhaust} hours of active play
 * (default 5) instead of in the first few minutes. A token bucket that refills with <i>active play milliseconds</i> (time during which at least one
 * player is online), not with the wall clock: an idle server accumulates nothing. A small burst capacity lets one scenario make its few calls in a row.
 *
 * <p>Two priorities: {@code HIGH} (assessing a scenario answer the player is waiting for) may drain the bucket; {@code LOW} (optional extras) is only
 * allowed while the bucket is at least half full, so the budget is kept for what matters.
 */
public final class PlayPacer {
    public enum Priority { HIGH, LOW }

    public record Policy(double hoursToExhaust, int dailyTokens, int burstCalls, int tokensPerCall) {
        public static Policy defaults() {
            return new Policy(5.0, 160_000, 4, 1000);
        }

        /** Sustained allowance in tokens per hour of active play. */
        public double tokensPerPlayHour() {
            return dailyTokens / hoursToExhaust;
        }

        public double capacity() {
            return (double) burstCalls * tokensPerCall;
        }
    }

    private final Policy policy;
    private final LongSupplier activeMillis;
    private double bucket;
    private long last;

    /** The bucket starts half full, so restarting the server is not a way to get a fresh burst. */
    public PlayPacer(Policy policy, LongSupplier activeMillis) {
        this.policy = policy;
        this.activeMillis = activeMillis;
        this.bucket = policy.capacity() / 2;
        this.last = activeMillis.getAsLong();
    }

    private void refill() {
        long now = activeMillis.getAsLong();
        long dt = Math.max(0, now - last);
        last = now;
        bucket = Math.min(policy.capacity(), bucket + dt / 3_600_000.0 * policy.tokensPerPlayHour());
    }

    /** True and spends the tokens if the pace allows a call now. */
    public synchronized boolean tryAcquire(int estimatedTokens, Priority priority) {
        refill();
        if (priority == Priority.LOW && bucket < policy.capacity() / 2) {
            return false;
        }
        if (bucket < estimatedTokens) {
            return false;
        }
        bucket -= estimatedTokens;
        return true;
    }

    /** Gives tokens back when the call did not happen or used less than estimated. */
    public synchronized void refund(int tokens) {
        bucket = Math.min(policy.capacity(), bucket + Math.max(0, tokens));
    }

    /** Active play time until the next call of this size is allowed (0 if now); for the status line. */
    public synchronized long millisUntilNext(int estimatedTokens) {
        refill();
        if (bucket >= estimatedTokens) {
            return 0;
        }
        return (long) ((estimatedTokens - bucket) / policy.tokensPerPlayHour() * 3_600_000.0);
    }

    public synchronized double level() {
        refill();
        return bucket;
    }

    public Policy policy() {
        return policy;
    }
}
