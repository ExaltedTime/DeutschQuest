package dev.deutschquest.voice;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class VoiceTest {
    private static byte[] pcm(int millis) {
        return new byte[Wav.RATE * 2 * millis / 1000];
    }

    @Test
    void roundTripsAValidClip() {
        byte[] wav = Wav.wrap(pcm(2000), pcm(2000).length);
        assertEquals(2000, Wav.validate(wav));
    }

    @Test
    void rejectsGarbageWrongFormatsAndTooLongClips() {
        assertThrows(IllegalArgumentException.class, () -> Wav.validate(new byte[100]));
        assertThrows(IllegalArgumentException.class, () -> Wav.validate(Wav.wrap(pcm(100), pcm(100).length)), "too short to be speech");
        assertThrows(IllegalArgumentException.class, () -> Wav.validate(Wav.wrap(pcm(31_000), pcm(31_000).length)));
        byte[] bad = Wav.wrap(pcm(2000), pcm(2000).length);
        bad[24] = 0x44; // a different sample rate
        assertThrows(IllegalArgumentException.class, () -> Wav.validate(bad));
        byte[] lie = Wav.wrap(pcm(2000), pcm(2000).length);
        lie[40] = 1; // the header claims a different data size than was sent
        assertThrows(IllegalArgumentException.class, () -> Wav.validate(lie));
    }

    @Test
    void chunksReassembleInOrder() {
        byte[] wav = Wav.wrap(pcm(5000), pcm(5000).length);
        ChunkAssembler a = new ChunkAssembler();
        UUID p = UUID.randomUUID();
        int total = (wav.length + ChunkAssembler.CHUNK - 1) / ChunkAssembler.CHUNK;
        byte[] out = null;
        for (int i = 0; i < total; i++) {
            int from = i * ChunkAssembler.CHUNK;
            byte[] part = java.util.Arrays.copyOfRange(wav, from, Math.min(wav.length, from + ChunkAssembler.CHUNK));
            out = a.add(p, i, total, part);
            if (i < total - 1) assertNull(out);
        }
        assertArrayEquals(wav, out);
    }

    @Test
    void protocolViolationsDropTheUpload() {
        ChunkAssembler a = new ChunkAssembler();
        UUID p = UUID.randomUUID();
        assertNull(a.add(p, 0, 3, new byte[10]));
        assertThrows(IllegalArgumentException.class, () -> a.add(p, 2, 3, new byte[10]), "a chunk was skipped");
        assertThrows(IllegalArgumentException.class, () -> a.add(p, 1, 3, new byte[10]), "the upload was dropped");
        assertThrows(IllegalArgumentException.class, () -> a.add(p, 0, 9999, new byte[10]));
        assertThrows(IllegalArgumentException.class, () -> a.add(p, 0, 2, new byte[ChunkAssembler.CHUNK + 1]));
    }

    @Test
    void uploadsAreBoundedInTotalSize() {
        ChunkAssembler a = new ChunkAssembler();
        UUID p = UUID.randomUUID();
        int total = ChunkAssembler.MAX_CHUNKS;
        assertThrows(IllegalArgumentException.class, () -> {
            for (int i = 0; i < total; i++) a.add(p, i, total, new byte[ChunkAssembler.CHUNK]);
        });
    }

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

    @Test
    void levelMeterIsBounded() {
        assertEquals(0.0, Wav.level(new byte[100], 100));
        byte[] loud = new byte[100];
        for (int i = 0; i < 100; i += 2) { loud[i] = (byte) 0xff; loud[i + 1] = 0x7f; }
        assertEquals(1.0, Wav.level(loud, 100));
    }
}
