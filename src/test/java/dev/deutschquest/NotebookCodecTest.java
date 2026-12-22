package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** The notebook page packet: the bestiary writes "kind · mod" as the level and "Unbekannt" for creatures not seen yet; a field that is too long must not make the whole page vanish. */
class NotebookCodecTest {
    private static Net.NotebookData roundTrip(Net.NotebookData in) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        NotebookCodec.encode(in, buf);
        return NotebookCodec.decode(buf);
    }

    @Test
    void bestiaryEntriesSurviveTheTrip() {
        var in = new Net.NotebookData("~b:alexscaves", "Gesichtet: 3 von 90", List.of(new Net.NbSection("~b:alexscaves", "Alex's Caves", 3, 43)),
                List.of(new Net.NbEntry("@entity.alexscaves.tremorsaurus", "Monster · Alex's Caves", "Beschreibung.", "Bisher fiel nichts heraus.", "Wörter: a · b", "alexscaves:tremorsaurus"),
                        new Net.NbEntry("???", "Unbekannt", "Dieses Wesen hast du noch nicht gesehen.", "", "", "")));
        var out = roundTrip(in);
        assertEquals("Monster · Alex's Caves", out.entries().get(0).level());
        assertEquals("Unbekannt", out.entries().get(1).level());
        assertEquals(2, out.entries().size());
        assertEquals("~b:alexscaves", out.sections().get(0).id());
    }

    @Test
    void tooLongFieldsAreCutNotFatal() {
        String longText = "x".repeat(9000);
        var in = new Net.NotebookData("~b:minecraft", "s", List.of(), List.of(new Net.NbEntry("t", "l".repeat(500), longText, longText, longText, "x:y")));
        var out = roundTrip(in);
        assertEquals(4000, out.entries().get(0).text().length());
        assertTrue(out.entries().get(0).text().endsWith("…"));
        assertEquals(120, out.entries().get(0).level().length());
    }
}
