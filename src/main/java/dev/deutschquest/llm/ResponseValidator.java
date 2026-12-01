package dev.deutschquest.llm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Turns the model's text into a {@link Feedback} or rejects it. Everything the model says is untrusted: sizes are bounded, tags are allowlisted,
 * scores are 0-4, evidence must occur in the player's text, formatting codes and leading slashes are removed. A rejected reply is not punished.
 */
public final class ResponseValidator {
    public static final int MAX_CORRECTED = 700;
    public static final int MAX_EXPLANATION = 600;
    public static final int MAX_NEXT = 300;
    public static final int MAX_TAGS = 4;
    public static final int MAX_SPANS = 4;
    public static final int MAX_SPAN_CHARS = 200;

    public sealed interface Result permits Valid, Invalid {}
    public record Valid(Feedback feedback) implements Result {}
    public record Invalid(String reason) implements Result {}

    private final Set<String> allowedTags;

    public ResponseValidator(Set<String> allowedTags) {
        this.allowedTags = Set.copyOf(allowedTags);
    }

    public Result validate(String raw, EvalRequest request, Usage usage) {
        JsonObject o;
        try {
            o = parse(raw);
        } catch (RuntimeException e) {
            return new Invalid("not a JSON object");
        }
        for (String f : new String[] {"verdict", "correctedText", "explanationDe", "errorTags", "rubricScores", "nextPrompt", "evidenceSpans"}) {
            if (!o.has(f) || o.get(f).isJsonNull()) {
                return new Invalid("missing field " + f);
            }
        }
        if (!o.get("verdict").isJsonPrimitive()) {
            return new Invalid("verdict is not a string");
        }
        String vs = o.get("verdict").getAsString().trim().toLowerCase(java.util.Locale.ROOT);
        if (!Set.of("correct", "partial", "incorrect", "uncertain").contains(vs)) {
            return new Invalid("unknown verdict");
        }
        Verdict verdict = Verdict.parse(vs);

        String corrected = text(o, "correctedText", MAX_CORRECTED);
        String explanation = text(o, "explanationDe", MAX_EXPLANATION);
        String next = text(o, "nextPrompt", MAX_NEXT);
        if (corrected == null || explanation == null || next == null) {
            return new Invalid("a text field is not a string or is too long");
        }

        List<String> tags = new ArrayList<>();
        if (!o.get("errorTags").isJsonArray()) {
            return new Invalid("errorTags is not an array");
        }
        for (JsonElement e : o.getAsJsonArray("errorTags")) {
            if (e.isJsonPrimitive() && allowedTags.contains(e.getAsString()) && !tags.contains(e.getAsString()) && tags.size() < MAX_TAGS) {
                tags.add(e.getAsString());
            }
        }

        Map<String, Integer> scores = new LinkedHashMap<>();
        if (!o.get("rubricScores").isJsonObject()) {
            return new Invalid("rubricScores is not an object");
        }
        JsonObject so = o.getAsJsonObject("rubricScores");
        for (String dim : request.rubricDimensions()) {
            if (!so.has(dim)) {
                continue;
            }
            JsonElement e = so.get(dim);
            if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
                return new Invalid("score " + dim + " is not a number");
            }
            double d = e.getAsDouble();
            if (d < 0 || d > 4 || d != Math.rint(d)) {
                return new Invalid("score " + dim + " out of range");
            }
            scores.put(dim, (int) d);
        }

        List<String> spans = new ArrayList<>();
        if (!o.get("evidenceSpans").isJsonArray()) {
            return new Invalid("evidenceSpans is not an array");
        }
        String player = normalise(request.playerText());
        for (JsonElement e : o.getAsJsonArray("evidenceSpans")) {
            if (!e.isJsonPrimitive()) {
                continue;
            }
            String s = e.getAsString();
            if (s.length() <= MAX_SPAN_CHARS && !s.isBlank() && player.contains(normalise(s)) && spans.size() < MAX_SPANS) {
                spans.add(s.strip());
            }
        }

        // a claim of an error without quoted evidence from the player's own text cannot be trusted
        if ((verdict == Verdict.INCORRECT || verdict == Verdict.PARTIAL) && spans.isEmpty() && !tags.isEmpty()) {
            verdict = Verdict.UNCERTAIN;
        }
        return new Valid(new Feedback(verdict, clean(corrected), clean(explanation), List.copyOf(tags), Map.copyOf(scores), clean(next), List.copyOf(spans), usage));
    }

    private static JsonObject parse(String raw) {
        String s = raw == null ? "" : raw.strip();
        if (s.startsWith("```")) {
            int nl = s.indexOf('\n');
            s = nl < 0 ? "" : s.substring(nl + 1);
            int end = s.lastIndexOf("```");
            if (end >= 0) {
                s = s.substring(0, end);
            }
        }
        int a = s.indexOf('{');
        int b = s.lastIndexOf('}');
        if (a < 0 || b < a) {
            throw new IllegalArgumentException("no object");
        }
        return JsonParser.parseString(s.substring(a, b + 1)).getAsJsonObject();
    }

    private static String text(JsonObject o, String field, int max) {
        JsonElement e = o.get(field);
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
            return null;
        }
        String s = e.getAsString();
        return s.length() > max ? null : s;
    }

    /** Safe to show in chat or a screen and to store: no section signs, control characters or leading slash. */
    public static String clean(String s) {
        String t = s.replace('§', ' ').replaceAll("[\\p{Cntrl}&&[^\\n]]", " ").strip();
        while (t.startsWith("/")) {
            t = t.substring(1).stripLeading();
        }
        return t;
    }

    private static String normalise(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").strip();
    }
}
