package dev.deutschquest.campaign;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the mission families from {@code /data/deutschquest/missions/} (an {@code index.json} lists the files). Everything is checked when it is read: a file that is
 * not sound is left out and reported, so a broken file can never produce an impossible mission at runtime.
 */
public final class Families {
    private static final String DIR = "/data/deutschquest/missions/";
    private static volatile Map<String, Family> loaded;
    private static final List<String> PROBLEMS = new ArrayList<>();

    private Families() {}

    public static synchronized Map<String, Family> all() {
        if (loaded == null) {
            PROBLEMS.clear();
            Map<String, Family> m = new LinkedHashMap<>();
            try (InputStream in = Families.class.getResourceAsStream(DIR + "index.json")) {
                if (in == null) {
                    PROBLEMS.add("index.json is missing");
                } else {
                    JsonArray files = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("families");
                    for (JsonElement f : files) {
                        String name = f.getAsString();
                        try (InputStream fin = Families.class.getResourceAsStream(DIR + name)) {
                            if (fin == null) {
                                PROBLEMS.add(name + ": file is missing");
                                continue;
                            }
                            Family fam = parse(JsonParser.parseReader(new InputStreamReader(fin, StandardCharsets.UTF_8)).getAsJsonObject());
                            List<String> p = fam.problems();
                            if (p.isEmpty()) {
                                m.put(fam.id(), fam);
                            } else {
                                PROBLEMS.addAll(p);
                            }
                        } catch (RuntimeException | IOException e) {
                            PROBLEMS.add(name + ": " + e.getMessage());
                        }
                    }
                }
            } catch (RuntimeException | IOException e) {
                PROBLEMS.add("index.json: " + e.getMessage());
            }
            // an unlock must name a family that exists
            for (Family f : m.values()) {
                for (Family.Unlock u : f.unlocks()) {
                    if (!m.containsKey(u.family())) {
                        PROBLEMS.add(f.id() + ": unlocks unknown family " + u.family());
                    }
                }
            }
            loaded = m;
        }
        return loaded;
    }

    /** Everything that was wrong with the files when they were read (for the log and for a test). */
    public static synchronized List<String> problems() {
        all();
        return List.copyOf(PROBLEMS);
    }

    public static Family get(String id) {
        return all().get(id);
    }

    static Family parse(JsonObject o) {
        List<Family.Variant> variants = new ArrayList<>();
        for (JsonElement e : arr(o, "variants")) {
            JsonObject v = e.getAsJsonObject();
            List<Family.Obj> req = new ArrayList<>();
            for (JsonElement x : arr(v, "objectives")) {
                req.add(Family.Obj.parse(x.getAsString()));
            }
            List<Family.Obj> opt = new ArrayList<>();
            for (JsonElement x : arr(v, "optional")) {
                opt.add(Family.Obj.parse(x.getAsString()));
            }
            variants.add(new Family.Variant(str(v, "id"), str(v, "title"), v.has("weight") ? v.get("weight").getAsInt() : 1, req, opt, strs(v, "grants"), str(v, "story"), str(v, "horror"), v.has("scale") ? v.get("scale").getAsDouble() : 1.0));
        }
        List<Family.Poi> pois = new ArrayList<>();
        for (JsonElement e : arr(o, "pois")) {
            JsonObject p = e.getAsJsonObject();
            pois.add(new Family.Poi(str(p, "id"), str(p, "site"), p.has("weight") ? p.get("weight").getAsInt() : 1, str(p, "role"), str(p, "reward")));
        }
        List<Family.Unlock> unlocks = new ArrayList<>();
        for (JsonElement e : arr(o, "unlocks")) {
            JsonObject u = e.getAsJsonObject();
            unlocks.add(new Family.Unlock(str(u, "family"), u.has("chance") ? u.get("chance").getAsInt() : 100, str(u, "clue"), u.has("onlyIfMissing") && u.get("onlyIfMissing").getAsBoolean()));
        }
        JsonObject clues = o.has("clues") ? o.getAsJsonObject("clues") : new JsonObject();
        return new Family(str(o, "id"), str(o, "title"), o.has("kind") ? str(o, "kind") : Family.STRUCTURE, o.has("minCampTier") ? o.get("minCampTier").getAsInt() : 1,
                o.has("realm") ? str(o, "realm") : "overworld", o.has("danger") ? o.get("danger").getAsInt() : 1, strs(o, "sites"), variants, pois, unlocks,
                strs(clues, "guaranteedWhenMissing"), strs(clues, "optional"), str(o, "story"), str(o, "horror"), str(o, "threat"), str(o, "reward"), str(o, "region"), strs(o, "requires"));
    }

    private static JsonArray arr(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsString() : "";
    }

    private static List<String> strs(JsonObject o, String key) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : arr(o, key)) {
            out.add(e.getAsString());
        }
        return out;
    }
}
