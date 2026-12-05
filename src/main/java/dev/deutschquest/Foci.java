package dev.deutschquest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The grammar focus of every site: one structure, one scenario and one set of exercise topics that belong together. The people of the site practise the focus with the
 * player (Quiz category "focus:id"), the scenario at the site uses it, and the lectern and the books in the structure explain it. Everything is data (foci.json).
 */
public final class Foci {
    public record Sound(String id, int chance, float volume, float pitch) {}
    public record Ambience(String particle, int count, double[] spread, double speed, boolean ground, List<Sound> sounds) {}
    public record Focus(String id, String structure, String place, String scenario, String name, List<String> topics, String tip, String tipEN, Ambience ambience) {}

    private static final List<Focus> ALL = new ArrayList<>();

    private Foci() {}

    public static void load() {
        try (var in = Foci.class.getResourceAsStream("/data/deutschquest/deutschquest/foci.json")) {
            if (in != null) {
                parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            DeutschQuest.LOGGER.warn("Foci could not be loaded: {}", e.toString());
        }
        DeutschQuest.LOGGER.info("Foci: {}", ALL.size());
    }

    static void parse(String json) {
        ALL.clear();
        for (JsonElement el : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("foci")) {
            JsonObject j = el.getAsJsonObject();
            Ambience amb = null;
            if (j.has("ambience")) {
                JsonObject a = j.getAsJsonObject("ambience");
                JsonArray sp = a.getAsJsonArray("spread");
                List<Sound> sounds = new ArrayList<>();
                if (a.has("sounds")) {
                    for (JsonElement s : a.getAsJsonArray("sounds")) {
                        JsonObject so = s.getAsJsonObject();
                        sounds.add(new Sound(so.get("id").getAsString(), so.get("chance").getAsInt(), so.get("volume").getAsFloat(), so.get("pitch").getAsFloat()));
                    }
                }
                amb = new Ambience(a.get("particle").getAsString(), a.get("count").getAsInt(), new double[] {sp.get(0).getAsDouble(), sp.get(1).getAsDouble(), sp.get(2).getAsDouble()},
                        a.get("speed").getAsDouble(), a.has("ground") && a.get("ground").getAsBoolean(), sounds);
            }
            List<String> topics = new ArrayList<>();
            j.getAsJsonArray("topics").forEach(t -> topics.add(t.getAsString()));
            ALL.add(new Focus(j.get("id").getAsString(), j.get("structure").getAsString(), j.get("place").getAsString(), j.get("scenario").getAsString(), j.get("name").getAsString(),
                    topics, j.get("tip").getAsString(), j.get("tipEN").getAsString(), amb));
        }
    }

    public static List<Focus> all() {
        return List.copyOf(ALL);
    }

    public static Focus byId(String id) {
        return ALL.stream().filter(f -> f.id().equals(id)).findFirst().orElse(null);
    }

    public static Focus forStructure(String structure) {
        return ALL.stream().filter(f -> f.structure().equals(structure)).findFirst().orElse(null);
    }

    public static Focus forScenario(String scenarioId) {
        return ALL.stream().filter(f -> f.scenario().equals(scenarioId)).findFirst().orElse(null);
    }

    /** The Quiz category for a focus. */
    public static String category(Focus f) {
        return "focus:" + f.id();
    }

    /** Whether an exercise topic belongs to the focus named by a "focus:id" category. */
    public static boolean covers(String category, String topic) {
        if (category == null || !category.startsWith("focus:")) {
            return false;
        }
        Focus f = byId(category.substring("focus:".length()));
        return f != null && f.topics().contains(topic);
    }

    public static boolean isFocusCategory(String c) {
        return c != null && c.startsWith("focus:") && byId(c.substring(6)) != null;
    }

    /** Every exercise of the focus. */
    public static List<GrammarItem> items(Focus f) {
        return Grammar.ALL.stream().filter(g -> f.topics().contains(g.topic())).toList();
    }

    public static Optional<Focus> optional(String id) {
        return Optional.ofNullable(byId(id));
    }
}
