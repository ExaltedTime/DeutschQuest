package dev.deutschquest.llm;

import static dev.deutschquest.llm.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.deutschquest.llm.LlmGateway.Fallback;
import dev.deutschquest.llm.LlmGateway.Reason;
import dev.deutschquest.llm.LlmGateway.Success;

class PlayPacerTest {
    static final long HOUR = 3_600_000L;
    final AtomicLong active = new AtomicLong();

    PlayPacer pacer() {
        return new PlayPacer(PlayPacer.Policy.defaults(), active::get);
    }

    @Test
    void theDailyBudgetIsSpentAfterAboutFiveHoursOfPlayEvenIfTheGameAsksAsOftenAsItCan() {
        PlayPacer p = pacer();
        long spent = 0;
        long firstHour = 0;
        long minutes = 0;
        // the game tries to call every 30 seconds of play, with the typical ~1000 tokens per call
        for (long t = 0; spent < 160_000 && t < 12 * HOUR; t += 30_000) {
            active.set(t);
            if (p.tryAcquire(1000, PlayPacer.Priority.HIGH)) {
                spent += 1000;
                if (t <= HOUR) {
                    firstHour = spent;
                }
            }
            minutes = t / 60_000;
        }
        double hours = minutes / 60.0;
        assertTrue(hours >= 4.5 && hours <= 5.5, "daily budget used after " + hours + " h of play");
        assertTrue(firstHour <= 32_000 + 4_000 + 1_000, "first hour spent " + firstHour);
    }

    @Test
    void nothingAccumulatesWhileNobodyIsOnline() {
        PlayPacer p = pacer();
        while (p.tryAcquire(1000, PlayPacer.Priority.HIGH)) {
            // drain the starting bucket
        }
        // the server idles for a week: the active-play clock does not move
        assertFalse(p.tryAcquire(1000, PlayPacer.Priority.HIGH));
        assertTrue(p.millisUntilNext(1000) > 0);
    }

    @Test
    void aShortBurstIsAllowedButBounded() {
        PlayPacer p = pacer();
        active.set(10 * HOUR); // fully refilled
        int granted = 0;
        while (p.tryAcquire(1000, PlayPacer.Priority.HIGH)) {
            granted++;
        }
        assertEquals(4, granted, "one scenario can make its few calls in a row, no more");
    }

    @Test
    void restartingTheServerDoesNotGiveAFreshBurst() {
        PlayPacer fresh = pacer();
        int granted = 0;
        while (fresh.tryAcquire(1000, PlayPacer.Priority.HIGH)) {
            granted++;
        }
        assertEquals(2, granted, "starts half full");
    }

    @Test
    void lowPriorityNeedsAHalfFullBucket() {
        PlayPacer p = pacer();
        active.set(10 * HOUR);
        assertTrue(p.tryAcquire(1000, PlayPacer.Priority.LOW));
        assertTrue(p.tryAcquire(1000, PlayPacer.Priority.LOW));
        assertTrue(p.tryAcquire(1000, PlayPacer.Priority.LOW), "still exactly half full");
        assertFalse(p.tryAcquire(1000, PlayPacer.Priority.LOW), "kept for what matters");
        assertTrue(p.tryAcquire(1000, PlayPacer.Priority.HIGH), "high priority may still use it");
    }

    @Test
    void refundsGoBackButNeverAboveCapacity() {
        PlayPacer p = pacer();
        active.set(10 * HOUR);
        p.tryAcquire(1000, PlayPacer.Priority.HIGH);
        p.refund(5000);
        assertEquals(p.policy().capacity(), p.level(), 1e-6);
    }

    @Test
    void theGatewayAnswersPacedWithoutCallingTheProviderOrSpendingBudget(@TempDir Path dir) throws Exception {
        ScriptedProvider prov = new ScriptedProvider().reply(goodJson(), 900);
        QuotaLedger ledger = new QuotaLedger(QuotaLedger.Limits.defaults(), dir.resolve("u.json"), System::currentTimeMillis);
        LlmGateway gw = new LlmGateway(prov, ledger, new ResponseValidator(TAGS), new LlmGateway.Config(true, Duration.ofSeconds(5), 2, 4, 900, 500, true),
                java.util.List.copyOf(TAGS), System::currentTimeMillis, pacer());
        try {
            int successes = 0;
            Object last = null;
            for (int i = 0; i < 10; i++) {
                last = gw.evaluate(UUID.randomUUID(), request()).result().get(5, TimeUnit.SECONDS);
                if (last instanceof Success) {
                    successes++;
                } else {
                    break;
                }
            }
            assertTrue(successes >= 1 && successes < 10, "some calls pass, then the pace says wait: " + successes);
            assertInstanceOf(Fallback.class, last);
            assertEquals(Reason.PACED, ((Fallback) last).reason());
            assertEquals(successes, prov.calls(), "the refused call never reached the provider");
            assertTrue(ledger.status().requestsToday() < 10);
        } finally {
            gw.shutdown();
        }
    }

    @Test
    void lowPriorityIsRefusedFirstThroughTheGateway(@TempDir Path dir) throws Exception {
        ScriptedProvider prov = new ScriptedProvider().reply(goodJson(), 900);
        LlmGateway gw = new LlmGateway(prov, new QuotaLedger(QuotaLedger.Limits.defaults(), null, System::currentTimeMillis), new ResponseValidator(TAGS),
                new LlmGateway.Config(true, Duration.ofSeconds(5), 2, 4, 900, 500, true), java.util.List.copyOf(TAGS), System::currentTimeMillis, pacer());
        try {
            // starting bucket is exactly half: a LOW call needs the bucket to stay at or above half *before* it is spent
            Object last = null;
            for (int i = 0; i < 6 && !(last instanceof Fallback); i++) {
                last = gw.evaluate(UUID.randomUUID(), request(), PlayPacer.Priority.LOW).result().get(5, TimeUnit.SECONDS);
            }
            assertInstanceOf(Fallback.class, last, "optional calls are refused once the bucket is at or below half");
            assertEquals(Reason.PACED, ((Fallback) last).reason());
            active.addAndGet(60_000); // one more minute of play: enough for one real call, not enough to reach half full again
            assertInstanceOf(Fallback.class, gw.evaluate(UUID.randomUUID(), request(), PlayPacer.Priority.LOW).result().get(5, TimeUnit.SECONDS));
            assertInstanceOf(Success.class, gw.evaluate(UUID.randomUUID(), request(), PlayPacer.Priority.HIGH).result().get(5, TimeUnit.SECONDS), "but a call the player is waiting for still passes");
        } finally {
            gw.shutdown();
        }
    }
}
