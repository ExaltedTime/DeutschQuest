package dev.deutschquest.llm;

import java.util.concurrent.atomic.AtomicLong;

/** Counts active play time: the game adds one second each second in which at least one player is online. */
public final class PlayClock {
    private static final AtomicLong ACTIVE = new AtomicLong();

    private PlayClock() {}

    public static void add(long millis) {
        ACTIVE.addAndGet(millis);
    }

    public static long activeMillis() {
        return ACTIVE.get();
    }
}
