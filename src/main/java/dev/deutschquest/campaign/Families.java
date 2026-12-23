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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the mission families from {@code /data/deutschquest/missions/} (an {@code index.json} lists the files). Everything is checked when it is read: a file that is
 * not sound is left out and reported, so a broken file can never produce an impossible mission at runtime.
 */
public final class Families {
    private static final String DIR = "/data/deutschquest/missions/";
    private static volatile Map<String, Family> loaded;
    private static final List<String> PROBLEMS = new ArrayList<>();
    /** Things that were left out of a family that is otherwise sound (an invalid entry of {@code places}); the family still loads. */
    private static final List<String> WARNINGS = new ArrayList<>();
    private static final Logger LOG = LoggerFactory.getLogger("deutschquest");

    private Families() {}

    public static synchronized Map<String, Family> all() {
        if (loaded == null) {
            PROBLEMS.clear();
            WARNINGS.clear();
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
                            Family fam = parse(JsonParser.parseReader(new InputStreamReader(fin, StandardCharsets.UTF_8)).getAsJsonObject(), WARNINGS);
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
            WARNINGS.forEach(w -> LOG.warn("[campaign] {}", w));
            loaded = m;
        }
        return loaded;
    }

    /** Everything that was wrong with the files when they were read (for the log and for a test). */
    public static synchronized List<String> problems() {
        all();
        return List.copyOf(PROBLEMS);
    }

    /** Invalid entries that were ignored while reading the families (for the log and for a test); empty if everything was sound. */
    public static synchronized List<String> warnings() {
        all();
        return List.copyOf(WARNINGS);
    }

    public static Family get(String id) {
        return all().get(id);
    }

    static Family parse(JsonObject o) {
        return parse(o, new ArrayList<>());
    }

    /** Reads one family file; invalid entries of the optional {@code places} list are left out and added to {@code warnings}, the family itself still loads. */
    static Family parse(JsonObject o, List<String> warnings) {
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
        Place.Parsed places = Place.parse(str(o, "id"), o.get("places"));
        warnings.addAll(places.problems());
        if (!places.places().isEmpty() && !(o.has("kind") ? str(o, "kind") : Family.STRUCTURE).equals(Family.EXPLORE)) {
            warnings.add(str(o, "id") + ": 'places' is only used by explorations (kind explore)");
        }
        JsonObject clues = o.has("clues") ? o.getAsJsonObject("clues") : new JsonObject();
        return new Family(str(o, "id"), str(o, "title"), o.has("kind") ? str(o, "kind") : Family.STRUCTURE, o.has("minCampTier") ? o.get("minCampTier").getAsInt() : 1,
                o.has("realm") ? str(o, "realm") : "overworld", o.has("danger") ? o.get("danger").getAsInt() : 1, strs(o, "sites"), variants, pois, unlocks,
                strs(clues, "guaranteedWhenMissing"), strs(clues, "optional"), str(o, "story"), str(o, "horror"), str(o, "threat"), str(o, "reward"), str(o, "region"), strs(o, "requires"), List.copyOf(places.places()));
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
