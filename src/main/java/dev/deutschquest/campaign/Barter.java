package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * What a piglin may offer on top of vanilla bartering (data/deutschquest/barter.json): a weighted list of items, some of which only appear once the campaign has a flag
 * (so the Nether trade grows with the story). Pure data; the loot modifier that applies it is in the game package.
 */
public final class Barter {
    private Barter() {}

    public record Entry(String item, int min, int max, int weight, String requires) {}

    /** A table: the chance that a barter gets one extra offer from the list, and the list. */
    public record Table(double chance, List<Entry> entries) {}

    public static Table parse(JsonObject o) {
        List<Entry> out = new ArrayList<>();
        JsonArray arr = o.has("entries") ? o.getAsJsonArray("entries") : new JsonArray();
        for (JsonElement e : arr) {
            JsonObject x = e.getAsJsonObject();
            int min = x.has("min") ? x.get("min").getAsInt() : 1;
            int max = x.has("max") ? x.get("max").getAsInt() : min;
            out.add(new Entry(x.get("item").getAsString(), Math.max(1, min), Math.max(min, max), Math.max(1, x.has("weight") ? x.get("weight").getAsInt() : 1),
                    x.has("requires") ? x.get("requires").getAsString() : ""));
        }
        return new Table(o.has("chance") ? o.get("chance").getAsDouble() : 0.25, out);
    }

    /** The extra offer of one barter, or null for none. {@code has} says whether the campaign owns a flag. */
    public static Entry roll(Table t, Random rnd, Predicate<String> has) {
        if (rnd.nextDouble() >= t.chance()) {
            return null;
        }
        List<Entry> open = new ArrayList<>();
        int total = 0;
        for (Entry e : t.entries()) {
            if (e.requires().isEmpty() || has.test(e.requires())) {
                open.add(e);
                total += e.weight();
            }
        }
        if (total <= 0) {
            return null;
        }
        int r = rnd.nextInt(total);
        for (Entry e : open) {
            r -= e.weight();
            if (r < 0) {
                return e;
            }
        }
        return open.get(open.size() - 1);
    }

    public static int amount(Entry e, Random rnd) {
        return e.min() + (e.max() > e.min() ? rnd.nextInt(e.max() - e.min() + 1) : 0);
    }
}
