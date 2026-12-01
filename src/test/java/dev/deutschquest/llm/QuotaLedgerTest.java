package dev.deutschquest.llm;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class QuotaLedgerTest {
    private final AtomicLong now = new AtomicLong(1_700_000_000_000L);

    private QuotaLedger ledger(QuotaLedger.Limits l, Path file) {
        return new QuotaLedger(l, file, now::get);
    }

    @Test
    void reservationsCountAndAreSettledWithRealUsage(@TempDir Path dir) {
        QuotaLedger q = ledger(new QuotaLedger.Limits(10, 10_000, 10, 10_000), dir.resolve("u.json"));
        QuotaLedger.Reservation r = q.tryReserve(1000);
        assertNotNull(r);
        assertEquals(1000, q.status().tokensToday());
        q.settle(r, 400); // the real usage was smaller: the difference is released
        assertEquals(400, q.status().tokensToday());
        q.settle(r, 9999); // settling twice changes nothing
        assertEquals(400, q.status().tokensToday());
        assertEquals(1, q.status().requestsToday());
    }

    @Test
    void cancelGivesEverythingBack(@TempDir Path dir) {
        QuotaLedger q = ledger(QuotaLedger.Limits.defaults(), dir.resolve("u.json"));
        QuotaLedger.Reservation r = q.tryReserve(500);
        q.cancel(r);
        assertEquals(0, q.status().requestsToday());
        assertEquals(0, q.status().tokensToday());
    }

    @Test
    void everyCapIsEnforced(@TempDir Path dir) {
        QuotaLedger perDay = ledger(new QuotaLedger.Limits(2, 10_000, 100, 100_000), null);
        assertNotNull(perDay.tryReserve(1));
        assertNotNull(perDay.tryReserve(1));
        assertNull(perDay.tryReserve(1), "requests per day");

        QuotaLedger tokensDay = ledger(new QuotaLedger.Limits(100, 1000, 100, 100_000), null);
        assertNotNull(tokensDay.tryReserve(900));
        assertNull(tokensDay.tryReserve(200), "tokens per day");

        QuotaLedger perMinute = ledger(new QuotaLedger.Limits(100, 100_000, 2, 100_000), null);
        assertNotNull(perMinute.tryReserve(1));
        assertNotNull(perMinute.tryReserve(1));
        assertNull(perMinute.tryReserve(1), "requests per minute");
        now.addAndGet(61_000);
        assertNotNull(perMinute.tryReserve(1), "the minute window slides");

        QuotaLedger tokMinute = ledger(new QuotaLedger.Limits(100, 100_000, 100, 1000), null);
        assertNotNull(tokMinute.tryReserve(800));
        assertNull(tokMinute.tryReserve(300), "tokens per minute");
    }

    @Test
    void dayCountersRollOverAtUtcMidnightAndSurviveRestart(@TempDir Path dir) {
        Path f = dir.resolve("u.json");
        QuotaLedger a = ledger(new QuotaLedger.Limits(5, 5000, 100, 100_000), f);
        a.tryReserve(100);
        a.tryReserve(100);
        QuotaLedger b = ledger(new QuotaLedger.Limits(5, 5000, 100, 100_000), f);
        assertEquals(2, b.status().requestsToday(), "persisted across a restart");
        assertEquals(200, b.status().tokensToday());
        now.addAndGet(26L * 3600_000L);
        assertEquals(0, b.status().requestsToday(), "a new day starts at zero");
    }

    @Test
    void damagedFileDoesNotBlockTheFeature(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("u.json");
        Files.writeString(f, "{not json");
        QuotaLedger q = ledger(QuotaLedger.Limits.defaults(), f);
        assertNotNull(q.tryReserve(10));
    }

    @Test
    void retryAfterBlocksNewReservations() {
        QuotaLedger q = ledger(QuotaLedger.Limits.defaults(), null);
        q.blockFor(5000);
        assertNull(q.tryReserve(1));
        now.addAndGet(5001);
        assertNotNull(q.tryReserve(1));
    }

    @Test
    void concurrentReservationsNeverExceedTheCaps() throws Exception {
        QuotaLedger q = ledger(new QuotaLedger.Limits(50, 1_000_000, 1000, 1_000_000), null);
        ExecutorService ex = Executors.newFixedThreadPool(16);
        AtomicInteger granted = new AtomicInteger();
        for (int i = 0; i < 400; i++) {
            ex.execute(() -> {
                if (q.tryReserve(10) != null) {
                    granted.incrementAndGet();
                }
            });
        }
        ex.shutdown();
        assertTrue(ex.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(50, granted.get());
        assertEquals(50, q.status().requestsToday());
    }
}
