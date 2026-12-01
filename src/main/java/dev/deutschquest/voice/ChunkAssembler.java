package dev.deutschquest.voice;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Reassembles an upload that arrives in small packets (a packet may carry at most {@link #CHUNK} bytes). Strict: in order, bounded, one upload per player. */
public final class ChunkAssembler {
    public static final int CHUNK = 30_000;
    public static final int MAX_CHUNKS = Wav.MAX_BYTES / CHUNK + 2;

    private static final class Part {
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        final int total;
        int next;
        Part(int total) { this.total = total; }
    }

    private final Map<UUID, Part> parts = new HashMap<>();

    /** Returns the complete upload when the last chunk arrived, null while more is expected; throws on any protocol violation (the partial upload is dropped). */
    public synchronized byte[] add(UUID player, int seq, int total, byte[] chunk) {
        if (total < 1 || total > MAX_CHUNKS || chunk == null || chunk.length > CHUNK || seq < 0 || seq >= total) {
            parts.remove(player);
            throw new IllegalArgumentException("bad chunk");
        }
        Part p = parts.get(player);
        if (seq == 0) {
            p = new Part(total);
            parts.put(player, p);
        } else if (p == null || p.total != total || p.next != seq) {
            parts.remove(player);
            throw new IllegalArgumentException("out of order");
        }
        p.data.writeBytes(chunk);
        p.next++;
        if (p.data.size() > Wav.MAX_BYTES) {
            parts.remove(player);
            throw new IllegalArgumentException("too large");
        }
        if (p.next == p.total) {
            parts.remove(player);
            return p.data.toByteArray();
        }
        return null;
    }

    public synchronized void forget(UUID player) {
        parts.remove(player);
    }
}
