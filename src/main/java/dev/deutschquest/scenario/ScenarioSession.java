package dev.deutschquest.scenario;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * One player's run through a scenario. A deterministic state machine: the current stage, the variables (facts, decisions, derived values) and what the player wrote.
 * Nothing here calls a model; the service evaluates written answers and records the result with {@link #recordEvaluation}. Serialisable, so a run survives a restart.
 */
public final class ScenarioSession {
    /** How a written answer was judged. */
    public enum Source { LLM, LOCAL, NONE }

    public record Evaluation(String stageId, double score, Source source, String verdict, int xp) {}
    public record Outcome(boolean objectiveMet, int xp, int emeralds, Map<String, Integer> variables) {}
    public enum Answer { CORRECT, WRONG, REVEALED }

    private final Scenario scenario;
    private int stage;
    private int question;
    private int wrongOnQuestion;
    private final Map<String, Integer> vars = new LinkedHashMap<>();
    private final Map<String, String> texts = new LinkedHashMap<>();
    private final List<Evaluation> evaluations = new ArrayList<>();
    private boolean assistedNumbers;
    private boolean finished;
    private final Map<String, String> names = new LinkedHashMap<>();

    public ScenarioSession(Scenario scenario) {
        this(scenario, Map.of(), Map.of());
    }

    /** @param overrides facts read from the world (verified counts, ...) that replace the defaults; @param names display names for {name:key} placeholders */
    public ScenarioSession(Scenario scenario, Map<String, Integer> overrides, Map<String, String> names) {
        this.scenario = scenario;
        this.names.putAll(names);
        vars.putAll(scenario.facts);
        vars.putAll(overrides);
        for (Scenario.Stage s : scenario.stages) {
            if (s.type() == Scenario.Type.DECIDE) vars.putIfAbsent(s.variable(), 0);
            if (s.type() == Scenario.Type.EVENT) s.set().keySet().forEach(k -> vars.putIfAbsent(k, 0));
        }
        recompute();
        skipEvents();
    }

    public Scenario scenario() { return scenario; }
    public boolean finished() { return finished; }
    public Scenario.Stage stage() { return scenario.stages.get(stage); }
    public int stageIndex() { return stage; }
    public Map<String, Integer> variables() { return Map.copyOf(vars); }
    public List<Evaluation> evaluations() { return List.copyOf(evaluations); }
    public String text(String stageId) { return texts.get(stageId); }
    public boolean assistedNumbers() { return assistedNumbers; }
    /** The player used a help (read the transcript of a listening text): the stage then counts as assisted. */
    public void assist() { assistedNumbers = true; }

    private void recompute() {
        for (Map.Entry<String, String> d : scenario.derived.entrySet()) {
            vars.put(d.getKey(), Expr.eval(d.getValue(), vars));
        }
    }

    private void skipEvents() {
        while (!finished && stage().type() == Scenario.Type.EVENT) {
            vars.putAll(stage().set());
            recompute();
            stage++;
        }
    }

    private void advance() {
        stage++;
        question = 0;
        wrongOnQuestion = 0;
        if (stage >= scenario.stages.size()) {
            finished = true;
            stage = scenario.stages.size() - 1;
            return;
        }
        skipEvents();
    }

    /** Text shown when an event stage has just been applied (the stage before the current one), or null. */
    public String lastEventText() {
        for (int i = stage - 1; i >= 0; i--) {
            Scenario.Stage s = scenario.stages.get(i);
            if (s.type() != Scenario.Type.EVENT) return null;
            return String.join("\n", s.textDe());
        }
        return null;
    }

    /** Replaces {variable} and {name:key} placeholders with the run's values. Unknown placeholders stay visible, so authoring mistakes are noticed. */
    public String render(String text) {
        if (text == null || text.indexOf('{') < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int a = text.indexOf('{', i);
            int b = a < 0 ? -1 : text.indexOf('}', a);
            if (a < 0 || b < 0) {
                out.append(text, i, text.length());
                break;
            }
            out.append(text, i, a);
            String key = text.substring(a + 1, b);
            String val = key.startsWith("name:") ? names.get(key.substring(5)) : vars.containsKey(key) ? String.valueOf(vars.get(key)) : null;
            out.append(val != null ? val : "{" + key + "}");
            i = b + 1;
        }
        return out.toString();
    }

    public Map<String, String> names() {
        return Map.copyOf(names);
    }

    /** The correct answer of a numeric question for this run. */
    public int answerOf(Scenario.Question q) {
        return q.expr().isBlank() ? q.answer() : Expr.eval(q.expr(), vars);
    }

    // ------------------------------------------------------------------ READ

    public Scenario.Question currentQuestion() {
        Scenario.Stage s = stage();
        return s.type() == Scenario.Type.READ && question < s.questions().size() ? s.questions().get(question) : null;
    }

    /** True once a read stage has no more questions to ask. */
    public boolean readDone() {
        return stage().type() == Scenario.Type.READ && question >= stage().questions().size();
    }

    /** Checks a numeric answer locally. Two wrong answers reveal the number (and mark the run as assisted); progress is never blocked. */
    public Answer answerNumber(int value) {
        Scenario.Question q = currentQuestion();
        if (q == null) throw new IllegalStateException("no question");
        if (Math.abs(value - answerOf(q)) <= q.tolerance()) {
            question++;
            wrongOnQuestion = 0;
            return Answer.CORRECT;
        }
        if (++wrongOnQuestion >= 2) {
            assistedNumbers = true;
            question++;
            wrongOnQuestion = 0;
            return Answer.REVEALED;
        }
        return Answer.WRONG;
    }

    public void finishRead() {
        if (!readDone()) throw new IllegalStateException("questions left");
        advance();
    }

    // ------------------------------------------------------------------ DECIDE

    public void decide(int optionValue) {
        Scenario.Stage s = stage();
        if (s.type() != Scenario.Type.DECIDE) throw new IllegalStateException("not a decision");
        if (s.options().stream().noneMatch(o -> o.value() == optionValue)) throw new IllegalArgumentException("not an option: " + optionValue);
        vars.put(s.variable(), optionValue);
        recompute();
        advance();
    }

    // ------------------------------------------------------------------ WRITE

    public static int wordCount(String text) {
        if (text == null) return 0;
        String t = text.strip();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    public boolean wordsInBounds(String text) {
        Scenario.Stage s = stage();
        int n = wordCount(text);
        return n >= s.minWords() && n <= s.maxWords() + 20;
    }

    /** The counter-argument for this write stage, chosen by the decisions made so far (first matching condition; the default has none). */
    public Scenario.Challenge challenge() {
        for (Scenario.Challenge c : stage().challenges()) {
            if (Expr.test(c.when(), vars)) return c;
        }
        return null;
    }

    /** Stores what the player wrote for the current write stage; the stage advances when {@link #recordEvaluation} is called. */
    public void submitText(String text) {
        if (stage().type() != Scenario.Type.WRITE) throw new IllegalStateException("not a writing stage");
        texts.put(stage().id(), text);
    }

    public void recordEvaluation(double score, Source source, String verdict, int xp) {
        evaluations.add(new Evaluation(stage().id(), Math.max(0, Math.min(1, score)), source, verdict, xp));
        advance();
    }

    // ------------------------------------------------------------------ RESOLVE

    public Outcome resolve() {
        Scenario.Stage s = stage();
        if (s.type() != Scenario.Type.RESOLVE) throw new IllegalStateException("not the resolve stage");
        boolean met = Expr.test(s.objective(), vars);
        Outcome o = new Outcome(met, RewardPolicy.resolveXp(s, met), met ? s.emeralds() : 0, Map.copyOf(vars));
        finished = true;
        return o;
    }

    // ------------------------------------------------------------------ persistence

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("id", scenario.id);
        o.addProperty("ver", scenario.version);
        o.addProperty("stage", stage);
        o.addProperty("q", question);
        o.addProperty("wrong", wrongOnQuestion);
        o.addProperty("assisted", assistedNumbers);
        o.addProperty("done", finished);
        JsonObject v = new JsonObject();
        vars.forEach(v::addProperty);
        o.add("vars", v);
        JsonObject nm = new JsonObject();
        names.forEach(nm::addProperty);
        o.add("names", nm);
        JsonObject t = new JsonObject();
        texts.forEach(t::addProperty);
        o.add("texts", t);
        JsonArray ev = new JsonArray();
        for (Evaluation e : evaluations) {
            JsonObject j = new JsonObject();
            j.addProperty("s", e.stageId());
            j.addProperty("score", e.score());
            j.addProperty("src", e.source().name());
            j.addProperty("v", e.verdict());
            j.addProperty("xp", e.xp());
            ev.add(j);
        }
        o.add("eval", ev);
        return o.toString();
    }

    /** The scenario id stored in a saved run, or null. */
    public static String peekId(String json) {
        try {
            return JsonParser.parseString(json).getAsJsonObject().get("id").getAsString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Restores a run; null if the scenario changed incompatibly (different id or version) or the data is damaged. */
    public static ScenarioSession fromJson(String json, Scenario scenario) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (!o.get("id").getAsString().equals(scenario.id) || o.get("ver").getAsInt() != scenario.version) return null;
            ScenarioSession s = new ScenarioSession(scenario);
            if (o.has("names")) {
                o.getAsJsonObject("names").entrySet().forEach(e -> s.names.put(e.getKey(), e.getValue().getAsString()));
            }
            s.stage = Math.max(0, Math.min(scenario.stages.size() - 1, o.get("stage").getAsInt()));
            s.question = o.get("q").getAsInt();
            s.wrongOnQuestion = o.get("wrong").getAsInt();
            s.assistedNumbers = o.get("assisted").getAsBoolean();
            s.finished = o.get("done").getAsBoolean();
            s.vars.clear();
            o.getAsJsonObject("vars").entrySet().forEach(e -> s.vars.put(e.getKey(), e.getValue().getAsInt()));
            o.getAsJsonObject("texts").entrySet().forEach(e -> s.texts.put(e.getKey(), e.getValue().getAsString()));
            for (JsonElement el : o.getAsJsonArray("eval")) {
                JsonObject j = el.getAsJsonObject();
                s.evaluations.add(new Evaluation(j.get("s").getAsString(), j.get("score").getAsDouble(), Source.valueOf(j.get("src").getAsString()), j.get("v").getAsString(), j.get("xp").getAsInt()));
            }
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Mean of the written stages' scores that were actually judged (0 if none). */
    public double meanScore() {
        return evaluations.stream().filter(e -> e.source() != Source.NONE).mapToDouble(Evaluation::score).average().orElse(0);
    }
}
