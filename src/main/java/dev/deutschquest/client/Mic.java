package dev.deutschquest.client;

import java.io.ByteArrayOutputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

import dev.deutschquest.voice.Wav;

/**
 * Records one short clip from the default microphone, only between {@link #start} and {@link #stop} (the player clicks the button; nothing is ever recorded in the
 * background). 16 kHz, 16-bit, mono; at most {@link Wav#MAX_SECONDS} seconds, then it stops by itself. Nothing is written to disk.
 */
final class Mic {
    private static final AudioFormat FORMAT = new AudioFormat(Wav.RATE, 16, 1, true, false);

    private TargetDataLine line;
    private Thread thread;
    private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
    private volatile boolean running;
    private volatile double level;
    private volatile long startedAt;

    /** Starts recording. Returns null on success, otherwise a short German explanation. */
    synchronized String start() {
        if (running) {
            return null;
        }
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            if (!AudioSystem.isLineSupported(info)) {
                return "Kein Mikrofon gefunden (oder Windows erlaubt Java keinen Zugriff: Einstellungen > Datenschutz > Mikrofon).";
            }
            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(FORMAT);
            line.start();
        } catch (LineUnavailableException | SecurityException | IllegalArgumentException e) {
            line = null;
            return "Das Mikrofon ist nicht verfügbar (wird es von einem anderen Programm benutzt?).";
        }
        pcm.reset();
        running = true;
        startedAt = System.currentTimeMillis();
        TargetDataLine l = line;
        thread = new Thread(() -> {
            byte[] buf = new byte[3200];
            int max = Wav.RATE * 2 * Wav.MAX_SECONDS;
            try {
                while (running && pcm.size() < max) {
                    int n = l.read(buf, 0, buf.length);
                    if (n <= 0) {
                        break;
                    }
                    synchronized (pcm) {
                        pcm.write(buf, 0, Math.min(n, max - pcm.size()));
                    }
                    level = Wav.level(buf, n);
                }
            } finally {
                running = false;
                l.stop();
                l.close();
            }
        }, "DeutschQuest-Mic");
        thread.setDaemon(true);
        thread.start();
        return null;
    }

    boolean running() {
        return running;
    }

    double level() {
        return running ? level : 0;
    }

    int seconds() {
        return running ? (int) ((System.currentTimeMillis() - startedAt) / 1000) : 0;
    }

    /** Stops and returns the clip as a WAV, or null if nothing usable was recorded. */
    byte[] stop() {
        running = false;
        Thread t = thread;
        if (t != null) {
            try {
                t.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (pcm) {
            byte[] raw = pcm.toByteArray();
            pcm.reset();
            return raw.length < Wav.RATE * 2 * Wav.MIN_MILLIS / 1000 ? null : Wav.wrap(raw, raw.length);
        }
    }

    /** Throws the recording away. */
    void cancel() {
        running = false;
        synchronized (pcm) {
            pcm.reset();
        }
    }
}
