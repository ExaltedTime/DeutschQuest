package dev.deutschquest.llm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.function.LongSupplier;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Counts requests and tokens against conservative caps (per minute and per UTC day). Tokens are <b>reserved before</b> a call from an estimate and
 * <b>settled after</b> it with the real usage, releasing the difference. The day counters survive restarts (a small JSON file); the minute windows are in memory.
 * The account's real allowance belongs to the Groq account, not to a player, so this ledger is shared by everybody on the server.
 */
public final class QuotaLedger {
    public record Limits(int requestsPerDay, int tokensPerDay, int requestsPerMinute, int tokensPerMinute) {
        /** Starting values from the development plan. */
        public static Limits defaults() {
            return new Limits(800, 160_000, 20, 6_000);
        }
    }

    /** A hold on part of the budget. Settle or cancel it exactly once. */
    public static final class Reservation {
        private final int tokens;
        private final long at;
        private boolean done;

        private Reservation(int tokens, long at) {
            this.tokens = tokens;
            this.at = at;
        }

        public int tokens() {
            return tokens;
        }
    }

    public record Status(int requestsToday, int tokensToday, int requestsLastMinute, int tokensLastMinute, Limits limits) {
        public int requestsLeft() { return Math.max(0, limits.requestsPerDay() - requestsToday); }
        public int tokensLeft() { return Math.max(0, limits.tokensPerDay() - tokensToday); }
    }

    private final Limits limits;
    private final Path file;
    private final LongSupplier clock;
    private LocalDate day;
    private int requestsToday;
    private int tokensToday;
    /** (time, tokens) of requests in the last minute; tokens are the reserved or settled amount. */
    private final ArrayDeque<long[]> window = new ArrayDeque<>();
    private long blockedUntil;

    public QuotaLedger(Limits limits, Path file, LongSupplier clock) {
        this.limits = limits;
        this.file = file;
        this.clock = clock;
        this.day = today();
        load();
    }

    private LocalDate today() {
        return Instant.ofEpochMilli(clock.getAsLong()).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private void rollDay() {
        LocalDate t = today();
        if (!t.equals(day)) {
            day = t;
            requestsToday = 0;
            tokensToday = 0;
            save();
        }
    }

    private void trim(long now) {
        while (!window.isEmpty() && now - window.peekFirst()[0] >= 60_000) {
            window.pollFirst();
        }
    }

    /** Reserves budget for one request, or returns null if any cap would be exceeded (or the provider asked us to wait). */
    public synchronized Reservation tryReserve(int estimatedTokens) {
        long now = clock.getAsLong();
        rollDay();
        trim(now);
        if (now < blockedUntil) {
            return null;
        }
        int tokMinute = window.stream().mapToInt(a -> (int) a[1]).sum();
        if (requestsToday + 1 > limits.requestsPerDay() || tokensToday + estimatedTokens > limits.tokensPerDay()
                || window.size() + 1 > limits.requestsPerMinute() || tokMinute + estimatedTokens > limits.tokensPerMinute()) {
            return null;
        }
        requestsToday++;
        tokensToday += estimatedTokens;
        window.addLast(new long[] {now, estimatedTokens});
        save();
        return new Reservation(estimatedTokens, now);
    }

    /** Replaces the estimate with the real usage and releases or charges the difference. */
    public synchronized void settle(Reservation r, int actualTokens) {
        if (r == null || r.done) {
            return;
        }
        r.done = true;
        rollDay();
        tokensToday = Math.max(0, tokensToday + (actualTokens - r.tokens));
        for (long[] w : window) {
            if (w[0] == r.at && w[1] == r.tokens) {
                w[1] = actualTokens;
                break;
            }
        }
        save();
    }

    /** The call never happened (cancelled before sending): give everything back. */
    public synchronized void cancel(Reservation r) {
        if (r == null || r.done) {
            return;
        }
        r.done = true;
        requestsToday = Math.max(0, requestsToday - 1);
        tokensToday = Math.max(0, tokensToday - r.tokens);
        window.removeIf(w -> w[0] == r.at && w[1] == r.tokens);
        save();
    }

    /** The provider answered 429 with Retry-After: no new reservations until then. */
    public synchronized void blockFor(long millis) {
        blockedUntil = Math.max(blockedUntil, clock.getAsLong() + Math.max(0, millis));
    }

    public synchronized long blockedUntilMillis() {
        return blockedUntil;
    }

    public synchronized Status status() {
        long now = clock.getAsLong();
        rollDay();
        trim(now);
        return new Status(requestsToday, tokensToday, window.size(), window.stream().mapToInt(a -> (int) a[1]).sum(), limits);
    }

    private void load() {
        if (file == null || !Files.exists(file)) {
            return;
        }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (day.toString().equals(o.get("day").getAsString())) {
                requestsToday = o.get("requests").getAsInt();
                tokensToday = o.get("tokens").getAsInt();
            }
        } catch (IOException | RuntimeException e) {
            // a damaged file starts the day from zero rather than blocking the feature
        }
    }

    private void save() {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            JsonObject o = new JsonObject();
            o.addProperty("day", day.toString());
            o.addProperty("requests", requestsToday);
            o.addProperty("tokens", tokensToday);
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // best effort: the counters still work in memory
        }
    }
}
