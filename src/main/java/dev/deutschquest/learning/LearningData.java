package dev.deutschquest.learning;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Everything the adaptive engine remembers about one player: skill states, difficulty per category and a short log for trends. Saved as one JSON string
 * inside the player's data (versioned, with an explicit migration from saves that predate it).
 */
public final class LearningData {
    /** 1 = a save without learning data (the item-level spaced repetition only); 2 = this model. */
    public static final int VERSION = 2;
    public static final int LOG_SIZE = 200;

    /** One log line: when, category, whether it was a hint-free success. */
    public record Entry(long time, String category, boolean success) {}

    private final Map<String, SkillState> skills = new LinkedHashMap<>();
    private final DifficultyController difficulty = new DifficultyController();
    private final ArrayDeque<Entry> log = new ArrayDeque<>();

    public Map<String, SkillState> skills() {
        return skills;
    }

    public DifficultyController difficulty() {
        return difficulty;
    }

    public ArrayDeque<Entry> log() {
        return log;
    }

    public SkillState skill(String id) {
        return skills.computeIfAbsent(id, SkillState::new);
    }

    /** Records an attempt: updates every skill it tests, the difficulty of the first skill's category and the trend log. */
    public void record(Attempt a, String errorLabel, long now) {
        if (a.skills().isEmpty()) {
            return;
        }
        for (String id : a.skills()) {
            MasteryUpdater.apply(skill(id), a, errorLabel, now);
        }
        String cat = Skills.category(a.skills().get(0));
        boolean ok = a.independentSuccess();
        if (!a.uncertain()) {
            difficulty.record(cat, ok);
            log.addLast(new Entry(now, cat, ok));
            while (log.size() > LOG_SIZE) {
                log.pollFirst();
            }
        }
    }

    /**
     * Migration from a save without learning data: the old per-item results become a cautious starting estimate. No skill counts as secure (no independent
     * successes are claimed), and the review schedule starts due so that the engine re-checks what the player supposedly knows.
     *
     * @param legacy skill id to {right, wrong} totals taken from the old deck
     */
    public static LearningData migrate(Map<String, int[]> legacy, long now) {
        LearningData d = new LearningData();
        for (Map.Entry<String, int[]> e : legacy.entrySet()) {
            int right = e.getValue()[0];
            int wrong = e.getValue()[1];
            if (right + wrong == 0) {
                continue;
            }
            SkillState s = d.skill(e.getKey());
            s.mastery = Math.min(0.7, (right + 1.0) / (right + wrong + 3.0)); // shrunk towards 0.33 and capped: it is an old, unassisted estimate
            s.evidenceCount = Math.min(right + wrong, 10);
            s.lastSeen = now;
            s.dueAt = now;
            s.attempts.put(Modality.RECOGNITION, right + wrong);
            s.successes.put(Modality.RECOGNITION, right);
            s.contexts.add("legacy");
        }
        return d;
    }

    // ------------------------------------------------------------------ JSON

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("v", VERSION);
        JsonObject ss = new JsonObject();
        for (SkillState s : skills.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("m", Math.round(s.mastery * 10000) / 10000.0);
            j.addProperty("n", s.evidenceCount);
            j.addProperty("ls", s.lastSeen);
            j.addProperty("due", s.dueAt);
            j.addProperty("st", s.step);
            j.addProperty("is", s.independentSuccesses);
            j.addProperty("ds", s.delayedSuccesses);
            j.addProperty("lsu", s.lastSuccess);
            JsonArray c = new JsonArray();
            s.contexts.forEach(c::add);
            j.add("ctx", c);
            JsonArray er = new JsonArray();
            s.recentErrors.forEach(er::add);
            j.add("err", er);
            JsonObject su = new JsonObject();
            JsonObject at = new JsonObject();
            for (Modality m : Modality.values()) {
                su.addProperty(m.name(), s.successes.get(m));
                at.addProperty(m.name(), s.attempts.get(m));
            }
            j.add("suc", su);
            j.add("att", at);
            ss.add(s.skillId, j);
        }
        o.add("skills", ss);
        JsonObject df = new JsonObject();
        for (Map.Entry<String, DifficultyController.State> e : difficulty.all().entrySet()) {
            JsonObject j = new JsonObject();
            j.addProperty("lvl", e.getValue().level);
            j.addProperty("since", e.getValue().sinceChange);
            JsonArray r = new JsonArray();
            e.getValue().recent.forEach(r::add);
            j.add("recent", r);
            df.add(e.getKey(), j);
        }
        o.add("diff", df);
        JsonArray lg = new JsonArray();
        for (Entry e : log) {
            JsonArray row = new JsonArray();
            row.add(e.time());
            row.add(e.category());
            row.add(e.success());
            lg.add(row);
        }
        o.add("log", lg);
        return o.toString();
    }

    /** Reads what {@link #toJson} wrote; anything unreadable gives an empty model rather than an exception (the old deck is untouched). */
    public static LearningData fromJson(String json) {
        LearningData d = new LearningData();
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("skills").entrySet()) {
                JsonObject j = e.getValue().getAsJsonObject();
                SkillState s = d.skill(e.getKey());
                s.mastery = j.get("m").getAsDouble();
                s.evidenceCount = j.get("n").getAsInt();
                s.lastSeen = j.get("ls").getAsLong();
                s.dueAt = j.get("due").getAsLong();
                s.step = j.get("st").getAsInt();
                s.independentSuccesses = j.get("is").getAsInt();
                s.delayedSuccesses = j.get("ds").getAsInt();
                s.lastSuccess = j.get("lsu").getAsLong();
                j.getAsJsonArray("ctx").forEach(x -> s.contexts.add(x.getAsString()));
                j.getAsJsonArray("err").forEach(x -> s.recentErrors.addLast(x.getAsString()));
                for (Modality m : Modality.values()) {
                    s.successes.put(m, j.getAsJsonObject("suc").get(m.name()).getAsInt());
                    s.attempts.put(m, j.getAsJsonObject("att").get(m.name()).getAsInt());
                }
            }
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("diff").entrySet()) {
                JsonObject j = e.getValue().getAsJsonObject();
                DifficultyController.State s = d.difficulty.state(e.getKey());
                s.level = Math.max(1, Math.min(5, j.get("lvl").getAsInt()));
                s.sinceChange = j.get("since").getAsInt();
                j.getAsJsonArray("recent").forEach(x -> s.recent.addLast(x.getAsBoolean()));
            }
            for (JsonElement r : o.getAsJsonArray("log")) {
                JsonArray row = r.getAsJsonArray();
                d.log.addLast(new Entry(row.get(0).getAsLong(), row.get(1).getAsString(), row.get(2).getAsBoolean()));
            }
        } catch (RuntimeException ex) {
            return new LearningData();
        }
        return d;
    }
}
