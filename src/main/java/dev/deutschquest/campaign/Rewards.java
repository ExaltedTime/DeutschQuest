package dev.deutschquest.campaign;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reward profiles (data/deutschquest/missions/rewards.json). Every profile is data: a few common rolls, sometimes one rare find. A mission's profile does not depend on
 * how dangerous it is in a uniform way, and nothing in it is a required upgrade material by chance: the materials a tier needs also come from the guaranteed routes.
 */
public final class Rewards {
    public record Entry(String item, int min, int max, int weight, String enchant) {}

    public record Profile(String id, int rolls, int rarePercent, List<Entry> common, List<Entry> rare) {}

    /** One thing that is handed out: the item id, the count and an enchantment id with level ("" for none). */
    public record Drop(String item, int count, String enchant) {}

    private static volatile Map<String, Profile> loaded;

    private Rewards() {}

    public static synchronized Map<String, Profile> all() {
        if (loaded == null) {
            Map<String, Profile> m = new LinkedHashMap<>();
            try (InputStream in = Rewards.class.getResourceAsStream("/data/deutschquest/missions/rewards.json")) {
                if (in != null) {
                    JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                        JsonObject o = e.getValue().getAsJsonObject();
                        m.put(e.getKey(), new Profile(e.getKey(), o.get("rolls").getAsInt(), o.get("rare").getAsInt(), entries(o, "entries"), entries(o, "rareEntries")));
                    }
                }
            } catch (IOException | RuntimeException ex) {
                m.clear();
            }
            loaded = m;
        }
        return loaded;
    }

    private static List<Entry> entries(JsonObject o, String key) {
        List<Entry> out = new ArrayList<>();
        if (o.has(key)) {
            for (JsonElement x : o.getAsJsonArray(key)) {
                JsonObject e = x.getAsJsonObject();
                out.add(new Entry(e.get("item").getAsString(), e.get("min").getAsInt(), e.get("max").getAsInt(), Math.max(0, e.get("weight").getAsInt()), e.has("enchant") ? e.get("enchant").getAsString() : ""));
            }
        }
        return out;
    }

    /** Draws a profile's loot with the given generator (the lead's seed makes it the same every time it is asked for the same attempt). */
    public static List<Drop> roll(String profile, Random rnd) {
        Profile p = all().get(profile);
        List<Drop> out = new ArrayList<>();
        if (p == null) {
            return out;
        }
        for (int i = 0; i < p.rolls(); i++) {
            Entry e = pick(p.common(), rnd);
            if (e != null) {
                out.add(drop(e, rnd));
            }
        }
        if (rnd.nextInt(100) < p.rarePercent()) {
            Entry e = pick(p.rare(), rnd);
            if (e != null) {
                out.add(drop(e, rnd));
            }
        }
        return out;
    }

    private static Entry pick(List<Entry> list, Random rnd) {
        int total = 0;
        for (Entry e : list) {
            total += e.weight();
        }
        if (total <= 0) {
            return null;
        }
        int roll = rnd.nextInt(total);
        for (Entry e : list) {
            roll -= e.weight();
            if (roll < 0) {
                return e;
            }
        }
        return list.get(list.size() - 1);
    }

    private static Drop drop(Entry e, Random rnd) {
        int n = e.min() >= e.max() ? e.min() : e.min() + rnd.nextInt(e.max() - e.min() + 1);
        return new Drop(e.item(), n, e.enchant());
    }
}
