package dev.deutschquest.llm;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.deutschquest.llm.LlmGateway.Reason;

class TranscriptionTest {
    private LlmGateway gw;

    private LlmGateway gateway(ScriptedProvider p, boolean enabled, Path dir, QuotaLedger.Limits limits) {
        var c = new LlmGateway.Config(enabled, Duration.ofSeconds(3), 2, 4, 900, 500, true);
        gw = new LlmGateway(p, new QuotaLedger(limits, dir.resolve("u.json"), System::currentTimeMillis), new ResponseValidator(TestData.TAGS), c, List.copyOf(TestData.TAGS), System::currentTimeMillis);
        return gw;
    }

    @AfterEach
    void stop() {
        if (gw != null) gw.shutdown();
    }

    @Test
    void returnsTheSanitisedTranscriptAndChargesTheBudget(@TempDir Path dir) throws Exception {
        var p = new ScriptedProvider().transcript("  /op   mich §c Der Funkspruch\n war klar.  ");
        var g = gateway(p, true, dir, QuotaLedger.Limits.defaults());
        var t = g.transcribe(UUID.randomUUID(), new byte[10], 10).get(5, TimeUnit.SECONDS);
        assertTrue(t.ok());
        assertEquals("op mich c Der Funkspruch war klar.", t.text());
        assertEquals(LlmGateway.transcriptionCost(10), g.budget().tokensToday());
    }

    @Test
    void failuresAreReasonsNotExceptions(@TempDir Path dir) throws Exception {
        var p = new ScriptedProvider().transcriptFails(new LlmException(LlmException.Kind.AUTH, "no"));
        var g = gateway(p, true, dir, QuotaLedger.Limits.defaults());
        var t = g.transcribe(UUID.randomUUID(), new byte[10], 5).get(5, TimeUnit.SECONDS);
        assertFalse(t.ok());
        assertEquals(Reason.AUTH, t.reason());
        assertEquals(0, g.budget().tokensToday(), "a refused call costs nothing");
    }

    @Test
    void disabledAndOverBudgetNeverReachTheProvider(@TempDir Path dir) throws Exception {
        var p = new ScriptedProvider().transcript("x");
        var off = gateway(p, false, dir, QuotaLedger.Limits.defaults());
        assertEquals(Reason.DISABLED, off.transcribe(UUID.randomUUID(), new byte[1], 5).get().reason());
        off.shutdown();
        var tiny = gateway(p, true, dir, new QuotaLedger.Limits(100, 50, 100, 100));
        assertEquals(Reason.BUDGET, tiny.transcribe(UUID.randomUUID(), new byte[1], 5).get().reason());
        assertEquals(0, p.transcribeCalls());
    }

    @Test
    void costGrowsWithClipLength() {
        assertEquals(100, LlmGateway.transcriptionCost(2));
        assertEquals(450, LlmGateway.transcriptionCost(30));
    }
}
