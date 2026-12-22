package dev.deutschquest;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/** Wire format of the notebook page packet (kept apart from {@link Net} so it can be tested without the network layer). */
final class NotebookCodec {
    private NotebookCodec() {}

    /** Writes a string, cut to {@code max} instead of failing: a too long text must never make a whole notebook page vanish. */
    private static void writeCut(FriendlyByteBuf b, String s, int max) {
        b.writeUtf(s.length() > max ? s.substring(0, max - 1) + "…" : s, max);
    }

    static void encode(Net.NotebookData m, FriendlyByteBuf b) {
        writeCut(b, m.selected(), 80);
        writeCut(b, m.stats(), 300);
        b.writeVarInt(m.sections().size());
        for (Net.NbSection x : m.sections()) {
            writeCut(b, x.id(), 80);
            writeCut(b, x.name(), 120);
            b.writeVarInt(x.found());
            b.writeVarInt(x.total());
        }
        b.writeVarInt(m.entries().size());
        for (Net.NbEntry x : m.entries()) {
            writeCut(b, x.title(), 200);
            writeCut(b, x.level(), 120); // the bestiary writes "kind · mod" here: it was limited to 8 characters, so no bestiary section could be sent
            writeCut(b, x.text(), 4000);
            writeCut(b, x.answer(), 1000);
            writeCut(b, x.rule(), 1000);
            writeCut(b, x.entity(), 120);
        }
    }

    static Net.NotebookData decode(FriendlyByteBuf b) {
        String sel = b.readUtf(80);
        String stats = b.readUtf(300);
        int n = b.readVarInt();
        List<Net.NbSection> secs = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            secs.add(new Net.NbSection(b.readUtf(80), b.readUtf(120), b.readVarInt(), b.readVarInt()));
        }
        int k = b.readVarInt();
        List<Net.NbEntry> ents = new java.util.ArrayList<>();
        for (int i = 0; i < k; i++) {
            ents.add(new Net.NbEntry(b.readUtf(200), b.readUtf(120), b.readUtf(4000), b.readUtf(1000), b.readUtf(1000), b.readUtf(120)));
        }
        return new Net.NotebookData(sel, stats, secs, ents);
    }
}
