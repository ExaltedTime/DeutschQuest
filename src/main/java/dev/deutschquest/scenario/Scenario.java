package dev.deutschquest.scenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A scenario is data: id, CEFR target, skill tags, fixed facts, derived values, stages, local objectives, a rubric, fallback text and bounded rewards.
 * The facts never change unless a stage of type {@code event} changes them, so no model can invent world facts.
 */
public final class Scenario {
    public enum Type { READ, DECIDE, WRITE, EVENT, RESOLVE }

    /** A numeric question; {@code expr} (if not empty) computes the answer from the run's variables, so questions can use facts read from the world. */
    public record Question(String text, int answer, String expr, int tolerance, String hintDe) {}
    public record Option(int value, String label) {}
    public record Challenge(String when, String textDe, List<String> keywords) {}
    public record Stage(String id, Type type, String promptDe, List<String> textDe,
                        List<Question> questions,                       // READ
                        String variable, List<Option> options,          // DECIDE
                        int minWords, int maxWords, List<String> requiredFacts, List<Challenge> challenges, // WRITE
                        List<String> rubric, String fallbackDe, int xp, // WRITE: rubric dimensions, local feedback text, bounded XP
                        Map<String, Integer> set,                       // EVENT: variables to set
                        String objective, int xpSuccess, int emeralds,
                        boolean audio) {}                               // READ: the text is spoken (a listening exercise) instead of shown

    public final String id;
    public final String title;
    public final String cefr;
    public final List<String> skills;
    public final Map<String, Integer> facts;
    public final Map<String, String> derived;
    public final List<Stage> stages;
    public final int version;
    /** "once" (rewards once) or "daily" (rewards once per real day; for scenarios built from the world's facts). */
    public final String repeat;
    /** A short description for the scenario menu. */
    public final String intro;

    private Scenario(String id, String title, String cefr, List<String> skills, Map<String, Integer> facts, Map<String, String> derived, List<Stage> stages, int version, String repeat, String intro) {
        this.id = id;
        this.title = title;
        this.cefr = cefr;
        this.skills = skills;
        this.facts = facts;
        this.derived = derived;
        this.stages = stages;
        this.version = version;
        this.repeat = repeat;
        this.intro = intro == null ? "" : intro;
    }

    public int stageIndex(String stageId) {
        for (int i = 0; i < stages.size(); i++) {
            if (stages.get(i).id().equals(stageId)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ parsing

    public static Scenario parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Map<String, Integer> facts = new LinkedHashMap<>();
        o.getAsJsonObject("facts").entrySet().forEach(e -> facts.put(e.getKey(), e.getValue().getAsInt()));
        Map<String, String> derived = new LinkedHashMap<>();
        if (o.has("derived")) {
            o.getAsJsonObject("derived").entrySet().forEach(e -> derived.put(e.getKey(), e.getValue().getAsString()));
        }
        List<Stage> stages = new ArrayList<>();
        for (JsonElement el : o.getAsJsonArray("stages")) {
            stages.add(stage(el.getAsJsonObject()));
        }
        return new Scenario(o.get("id").getAsString(), o.get("title").getAsString(), o.get("cefr").getAsString(), strings(o.getAsJsonArray("skills")), facts, derived, stages,
                o.has("version") ? o.get("version").getAsInt() : 1, o.has("repeat") ? o.get("repeat").getAsString() : "once", o.has("intro") ? o.get("intro").getAsString() : "");
    }

    private static Stage stage(JsonObject s) {
        List<Question> qs = new ArrayList<>();
        if (s.has("questions")) {
            for (JsonElement q : s.getAsJsonArray("questions")) {
                JsonObject j = q.getAsJsonObject();
                qs.add(new Question(j.get("q").getAsString(), j.has("answer") ? j.get("answer").getAsInt() : 0, str(j, "answerExpr"), j.has("tolerance") ? j.get("tolerance").getAsInt() : 0, str(j, "hint")));
            }
        }
        List<Option> opts = new ArrayList<>();
        if (s.has("options")) {
            for (JsonElement q : s.getAsJsonArray("options")) {
                JsonObject j = q.getAsJsonObject();
                opts.add(new Option(j.get("value").getAsInt(), j.get("label").getAsString()));
            }
        }
        List<Challenge> ch = new ArrayList<>();
        if (s.has("challenges")) {
            for (JsonElement q : s.getAsJsonArray("challenges")) {
                JsonObject j = q.getAsJsonObject();
                ch.add(new Challenge(str(j, "when"), j.get("text").getAsString(), j.has("keywords") ? strings(j.getAsJsonArray("keywords")) : List.of()));
            }
        }
        Map<String, Integer> set = new LinkedHashMap<>();
        if (s.has("set")) {
            s.getAsJsonObject("set").entrySet().forEach(e -> set.put(e.getKey(), e.getValue().getAsInt()));
        }
        return new Stage(s.get("id").getAsString(), Type.valueOf(s.get("type").getAsString().toUpperCase(java.util.Locale.ROOT)), str(s, "prompt"),
                s.has("text") ? strings(s.getAsJsonArray("text")) : List.of(), qs, str(s, "variable"), opts,
                s.has("minWords") ? s.get("minWords").getAsInt() : 0, s.has("maxWords") ? s.get("maxWords").getAsInt() : 0,
                s.has("requiredFacts") ? strings(s.getAsJsonArray("requiredFacts")) : List.of(), ch,
                s.has("rubric") ? strings(s.getAsJsonArray("rubric")) : List.of(), str(s, "fallback"), s.has("xp") ? s.get("xp").getAsInt() : 0, set,
                str(s, "objective"), s.has("xpSuccess") ? s.get("xpSuccess").getAsInt() : 0, s.has("emeralds") ? s.get("emeralds").getAsInt() : 0,
                s.has("audio") && s.get("audio").getAsBoolean());
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static List<String> strings(JsonArray a) {
        List<String> out = new ArrayList<>();
        a.forEach(e -> out.add(e.getAsString()));
        return out;
    }
}
