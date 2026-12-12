package dev.deutschquest.llm;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * An offline stand-in for the language model ("Test" backend). It needs no key and no network, answers at once, and always returns a reply that
 * passes {@link ResponseValidator}. It judges only by how many of the longer words of the task and the facts the player used, so it is good for trying the
 * screens and the plumbing and says nothing about how well a real model grades German. Its replies say so.
 */
public final class TestProvider implements LanguageProvider {
    private static final Pattern PLAYER = Pattern.compile("<<<PLAYER_TEXT\\n(.*?)\\nPLAYER_TEXT>>>", Pattern.DOTALL);
    private static final Pattern FACTS = Pattern.compile("<<<FACTS\\n(.*?)\\nFACTS>>>", Pattern.DOTALL);
    private static final Pattern DIMS = Pattern.compile("Rubric dimensions to score \\(0-4\\): ([^\\n]*)");
    private static final Pattern TASK = Pattern.compile("Task instructions: ([^\\n]*)");

    @Override
    public CompletableFuture<RawResponse> chat(List<Message> messages, String schemaName, String schemaJson, int maxCompletionTokens) {
        String user = messages.isEmpty() ? "" : messages.get(messages.size() - 1).content();
        String player = group(PLAYER, user).strip();
        String reference = group(FACTS, user) + " " + group(TASK, user);
        Set<String> want = words(reference);
        Set<String> have = words(player);
        int hit = 0;
        for (String w : have) {
            if (want.contains(w)) {
                hit++;
            }
        }
        double ratio = want.isEmpty() ? 0 : (double) hit / Math.min(want.size(), 8);
        String verdict;
        int score;
        String explanation;
        if (player.split("\\s+").length < 3) {
            verdict = "incorrect";
            score = 1;
            explanation = "Testmodus: Die Antwort ist zu kurz, um sie zu beurteilen.";
        } else if (ratio >= 0.5) {
            verdict = "correct";
            score = 4;
            explanation = "Testmodus: Viele wichtige Wörter kommen vor. Das ist keine echte Sprachprüfung.";
        } else if (ratio >= 0.2) {
            verdict = "partial";
            score = 2;
            explanation = "Testmodus: Einige wichtige Wörter fehlen noch. Das ist keine echte Sprachprüfung.";
        } else {
            verdict = "incorrect";
            score = 1;
            explanation = "Testmodus: Kaum ein wichtiges Wort kommt vor. Das ist keine echte Sprachprüfung.";
        }
        JsonObject o = new JsonObject();
        o.addProperty("verdict", verdict);
        o.addProperty("correctedText", player.length() > 600 ? player.substring(0, 600) : player);
        o.addProperty("explanationDe", explanation);
        o.add("errorTags", new JsonArray());
        JsonObject scores = new JsonObject();
        for (String d : group(DIMS, user).split(",")) {
            if (!d.isBlank()) {
                scores.addProperty(d.strip(), score);
            }
        }
        o.add("rubricScores", scores);
        o.addProperty("nextPrompt", "Beschreibe es noch einmal mit anderen Worten.");
        JsonArray spans = new JsonArray();
        if (!"correct".equals(verdict) && !player.isBlank()) {
            String[] w = player.split("\\s+");
            spans.add(String.join(" ", Arrays.copyOf(w, Math.min(3, w.length))));
        }
        o.add("evidenceSpans", spans);
        int tokens = (user.length() + o.toString().length()) / 4;
        return CompletableFuture.completedFuture(new RawResponse(o.toString(), new Usage(user.length() / 4, tokens - user.length() / 4, tokens), "test"));
    }

    @Override
    public String name() {
        return "test";
    }

    private static String group(Pattern p, String s) {
        Matcher m = p.matcher(s);
        return m.find() ? m.group(1) : "";
    }

    /** Lower-case words of at least five letters, without the ending that most often differs between forms. */
    static Set<String> words(String s) {
        Set<String> out = new LinkedHashSet<>();
        for (String w : s.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (w.length() >= 5) {
                out.add(w.substring(0, Math.max(4, w.length() - 2)));
            }
        }
        return out;
    }
}
