package dev.deutschquest.voice;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class SpeechCommandTest {
    @Test
    void speechTextNeverReachesTheCommandLine() {
        String evil = "Hallo\"; Remove-Item -Recurse C:\\ ; $(calc) `n";
        String joined = String.join(" ", SpeechCommand.command());
        assertFalse(joined.contains("Remove-Item"));
        String[] lines = SpeechCommand.stdin(evil, 3).split("\n");
        assertEquals(evil.strip(), new String(Base64.getDecoder().decode(lines[0]), StandardCharsets.UTF_8));
        assertEquals("3", lines[1]);
        assertEquals("10", SpeechCommand.stdin("x", 99).split("\n")[1], "rate is clamped");
    }

    @Test
    void longTextsAreTruncated() {
        String lines = SpeechCommand.stdin("a".repeat(5000), 0).split("\n")[0];
        assertEquals(SpeechCommand.MAX_CHARS, Base64.getDecoder().decode(lines).length);
    }

}
