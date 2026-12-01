package dev.deutschquest.voice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The one audio format the game records and accepts: 16 kHz, 16-bit, mono PCM in a WAV container, at most {@link #MAX_SECONDS} seconds. Plain Java, no game classes. */
public final class Wav {
    public static final int RATE = 16_000;
    public static final int MAX_SECONDS = 30;
    public static final int MIN_MILLIS = 600;
    public static final int MAX_BYTES = 44 + RATE * 2 * MAX_SECONDS;

    private Wav() {}

    /** Wraps raw little-endian PCM in a 44-byte WAV header. */
    public static byte[] wrap(byte[] pcm, int length) {
        ByteBuffer b = ByteBuffer.allocate(44 + length).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[] {'R', 'I', 'F', 'F'}).putInt(36 + length).put(new byte[] {'W', 'A', 'V', 'E', 'f', 'm', 't', ' '}).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16).put(new byte[] {'d', 'a', 't', 'a'}).putInt(length).put(pcm, 0, length);
        return b.array();
    }

    /** Checks an untrusted upload and returns its duration in milliseconds; throws {@link IllegalArgumentException} with a short reason otherwise. */
    public static int validate(byte[] wav) {
        if (wav == null || wav.length < 44) {
            throw new IllegalArgumentException("too short");
        }
        if (wav.length > MAX_BYTES) {
            throw new IllegalArgumentException("too long");
        }
        ByteBuffer b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        if (b.getInt(0) != 0x46464952 || b.getInt(8) != 0x45564157 || b.getInt(12) != 0x20746d66 || b.getInt(36) != 0x61746164) {
            throw new IllegalArgumentException("not a plain PCM wav");
        }
        if (b.getInt(16) != 16 || b.getShort(20) != 1 || b.getShort(22) != 1 || b.getInt(24) != RATE || b.getShort(34) != 16) {
            throw new IllegalArgumentException("wrong format (need 16 kHz 16-bit mono)");
        }
        int data = b.getInt(40);
        if (data < 0 || data != wav.length - 44) {
            throw new IllegalArgumentException("inconsistent length");
        }
        int millis = (int) (data / 2L * 1000 / RATE);
        if (millis < MIN_MILLIS) {
            throw new IllegalArgumentException("too short");
        }
        return millis;
    }

    /** Loudness 0..1 of the last samples (for the level meter). */
    public static double level(byte[] pcm, int length) {
        long sum = 0;
        int n = length / 2;
        for (int i = 0; i < n; i++) {
            int v = (short) ((pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8));
            sum += (long) v * v;
        }
        return n == 0 ? 0 : Math.min(1.0, Math.sqrt(sum / (double) n) / 8000.0);
    }
}
