package dev.deutschquest.scenario;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The offline judge. Coarse, deterministic heuristics (length, subordinate clauses, connectors, vocabulary variety, formal register, required facts, counter-argument
 * markers). It cannot tell whether German is correct, so its scores are always reported as <i>uncertain</i> and earn half XP; it exists so that every stage works with no key,
 * no network or an exhausted budget. Dimensions it cannot assess are left out.
 */
public final class LocalRubric {
    public record Result(Map<String, Integer> scores, List<String> notesDe, int words) {
        public double normalised(List<String> asked) {
            if (scores.isEmpty()) return 0;
            return scores.values().stream().mapToInt(Integer::intValue).average().orElse(0) / 4.0;
        }
    }

    static final Set<String> SUBORDINATORS = Set.of("weil", "obwohl", "dass", "da", "wenn", "sofern", "damit", "während", "indem", "falls", "nachdem", "sodass", "bevor", "obgleich", "zumal", "ob");
    static final Set<String> CONNECTORS = Set.of("jedoch", "dennoch", "deshalb", "daher", "außerdem", "zudem", "trotzdem", "hingegen", "dagegen", "allerdings", "folglich", "somit", "zunächst", "schließlich",
            "einerseits", "andererseits", "darüber", "hinaus", "demnach", "insofern", "also", "denn", "aber", "sondern");
    static final Set<String> FORMAL = Set.of("sie", "ihnen", "sollte", "sollten", "könnte", "könnten", "möchte", "schlage", "vorschlag", "empfehle", "empfehlen", "bitte", "geehrte", "würde", "würden");
    static final Set<String> INFORMAL = Set.of("krass", "ey", "halt", "mega", "voll", "cool", "geil", "echt", "bock", "alter", "digga");
    static final Set<String> ALTERNATIVE = Set.of("alternativ", "alternative", "andererseits", "hingegen", "dagegen", "oder", "stattdessen", "zwar", "aber", "einerseits");

    private LocalRubric() {}

    public static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String t : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** @param challengeKeywords words of the counter-argument that a good reply should pick up (may be empty) */
    public static Result evaluate(String text, Scenario.Stage st, List<String> challengeKeywords) {
        return evaluate(text, st, st.requiredFacts(), challengeKeywords);
    }

    /** @param requiredFacts the facts a good answer should mention, with placeholders already filled in */
    public static Result evaluate(String text, Scenario.Stage st, List<String> requiredFacts, List<String> challengeKeywords) {
        List<String> tok = tokens(text);
        int words = ScenarioSession.wordCount(text);
        Map<String, Integer> sc = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        List<String> dims = st.rubric();

        if (dims.contains("task")) {
            int s = words >= st.minWords() && words <= st.maxWords() + 20 ? 4 : words >= st.minWords() * 0.7 ? 3 : words >= st.minWords() * 0.5 ? 2 : 1;
            sc.put("task", s);
            if (words < st.minWords()) notes.add("Ihr Text ist mit " + words + " Wörtern kürzer als verlangt (mindestens " + st.minWords() + ").");
            if (words > st.maxWords() + 20) notes.add("Ihr Text ist mit " + words + " Wörtern länger als verlangt (höchstens " + st.maxWords() + ").");
        }
        String[] sentences = text == null ? new String[0] : text.split("(?<=[.!?])\\s+");
        int withSub = 0;
        for (String sentence : sentences) {
            List<String> st2 = tokens(sentence);
            if (st2.stream().anyMatch(SUBORDINATORS::contains) && sentence.contains(",")) withSub++;
        }
        if (dims.contains("grammar")) {
            double share = sentences.length == 0 ? 0 : withSub / (double) sentences.length;
            sc.put("grammar", share >= 0.5 ? 4 : share >= 0.35 ? 3 : share >= 0.2 ? 2 : 1);
            if (share < 0.35) notes.add("Nutzen Sie mehr Nebensätze (weil, obwohl, sofern, damit), um Zusammenhänge auszudrücken.");
        }
        if (dims.contains("lexis")) {
            List<String> longWords = tok.stream().filter(t -> t.length() >= 5).toList();
            double ttr = longWords.isEmpty() ? 0 : new HashSet<>(longWords).size() / (double) longWords.size();
            sc.put("lexis", ttr >= 0.85 ? 4 : ttr >= 0.75 ? 3 : ttr >= 0.6 ? 2 : 1);
            if (ttr < 0.75) notes.add("Variieren Sie Ihren Wortschatz; manche Wörter wiederholen sich.");
        }
        if (dims.contains("coherence")) {
            long conn = tok.stream().filter(CONNECTORS::contains).count();
            double perSentence = sentences.length == 0 ? 0 : conn / (double) sentences.length;
            sc.put("coherence", perSentence >= 0.8 ? 4 : perSentence >= 0.5 ? 3 : perSentence >= 0.25 ? 2 : 1);
            if (perSentence < 0.5) notes.add("Verbinden Sie Ihre Sätze deutlicher (jedoch, deshalb, zudem, andererseits).");
        }
        if (dims.contains("register")) {
            long formal = tok.stream().filter(FORMAL::contains).count();
            long informal = tok.stream().filter(INFORMAL::contains).count();
            sc.put("register", informal > 0 ? 1 : formal >= 3 ? 4 : formal >= 1 ? 3 : 2);
            if (informal > 0) notes.add("Der Ton ist stellenweise umgangssprachlich; für einen Ratsbeschluss passt ein sachlicher Stil besser.");
        }
        if (dims.contains("evidence")) {
            List<String> req = requiredFacts;
            if (!req.isEmpty()) {
                long found = req.stream().filter(r -> text != null && text.toLowerCase(Locale.ROOT).contains(r.toLowerCase(Locale.ROOT))).count();
                double share = found / (double) req.size();
                sc.put("evidence", share >= 0.99 ? 4 : share >= 0.66 ? 3 : share >= 0.33 ? 2 : 1);
                if (share < 0.66) notes.add("Belegen Sie Ihre Entscheidung mit den Zahlen aus dem Protokoll (" + String.join(", ", req) + ").");
            }
        }
        if (dims.contains("alternatives")) {
            long alt = tok.stream().filter(ALTERNATIVE::contains).count();
            sc.put("alternatives", alt >= 3 ? 4 : alt >= 2 ? 3 : alt >= 1 ? 2 : 1);
            if (alt < 2) notes.add("Gehen Sie auch auf eine Alternative oder ein Gegenargument ein.");
        }
        if (dims.contains("responsiveness") && !challengeKeywords.isEmpty()) {
            long hit = challengeKeywords.stream().filter(k -> tok.contains(k.toLowerCase(Locale.ROOT))).count();
            double share = hit / (double) challengeKeywords.size();
            sc.put("responsiveness", share >= 0.66 ? 4 : share >= 0.33 ? 3 : hit > 0 ? 2 : 1);
            if (hit == 0) notes.add("Gehen Sie direkt auf den Einwand ein und greifen Sie seine Begriffe auf.");
        }
        return new Result(sc, notes, words);
    }
}
