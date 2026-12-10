package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Measures how often a test-taker could find the answer without reading: the right option is the longest, or the only one that echoes the passage. */
class OptionLeakTest {
    @BeforeAll
    static void load() {
        Vocab.ensureLoaded();
        Grammar.ensureLoaded();
        try {
            for (String mod : new String(OptionLeakTest.class.getResourceAsStream("/data/deutschquest/deutschquest/lore/index.txt").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                mod = mod.trim();
                if (mod.isEmpty() || mod.startsWith("#")) {
                    continue;
                }
                String text = new String(OptionLeakTest.class.getResourceAsStream("/data/deutschquest/deutschquest/lore/" + mod + ".tsv").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                for (String line : text.split("\\R")) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    String[] f = line.split("\\|", -1);
                    GrammarItem gi = new GrammarItem("lore:" + mod + f[2].hashCode() + f[0], f[1], "chronik", f[4], List.of(f[5]), List.of(f[6].split("/")), f[7], f[8], f[3], mod);
                    Grammar.addExternal(gi);
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static double[] measure(boolean hard) {
        PlayerData d = new PlayerData();
        d.hardQuestions = hard;
        int n = 0;
        int longest = 0;
        int overlap = 0;
        for (GrammarItem g : Grammar.ALL) {
            if (!g.choiceOnly() || g.context().isEmpty() || g.options().stream().mapToInt(String::length).sum() / g.options().size() < 14) {
                continue;
            }
            Quiz.Question q = Quiz.build(d, g, 1, true);
            List<String> o = q.options;
            String right = o.get(q.correct);
            n++;
            int max = o.stream().mapToInt(String::length).max().getAsInt();
            if (right.length() == max && o.stream().filter(x -> x.length() == max).count() == 1) {
                longest++;
            }
            String hay = g.context().toLowerCase();
            int best = -1;
            int bestCount = 0;
            int rightScore = 0;
            for (String s : o) {
                int sc = 0;
                for (String w : s.toLowerCase().split("[^\\p{L}]+")) {
                    if (w.length() >= 5 && hay.contains(w)) {
                        sc++;
                    }
                }
                if (s.equals(right)) {
                    rightScore = sc;
                }
                if (sc > best) {
                    best = sc;
                    bestCount = 1;
                } else if (sc == best) {
                    bestCount++;
                }
            }
            if (rightScore == best && bestCount == 1) {
                overlap++;
            }
        }
        return new double[] {n, longest / (double) n, overlap / (double) n};
    }

    @Test
    void theRightOptionIsNotGivenAwayByItsLength() {
        for (boolean hard : new boolean[] {false, true}) {
            double[] m = measure(hard);
            System.out.println("LEAK hard=" + hard + " n=" + (int) m[0] + " longest=" + m[1] + " overlap=" + m[2]);
            assertTrue(m[0] > 800, "questions measured: " + m[0]);
            assertTrue(m[1] < 0.28, "right option is the only longest in " + m[1] + " of the questions (hard=" + hard + ")");
        }
    }

    @Test
    void everyQuestionHasTheRightOptionOnceAndTheExpectedCount() {
        for (boolean hard : new boolean[] {false, true}) {
            PlayerData d = new PlayerData();
            d.hardQuestions = hard;
            for (GrammarItem g : Grammar.ALL) {
                if (!g.choiceOnly()) {
                    continue;
                }
                Quiz.Question q = Quiz.build(d, g, 1, true);
                assertTrue(q.options.size() == new java.util.HashSet<>(q.options).size(), "distinct options for " + g.id());
                assertTrue(q.correct >= 0 && q.options.get(q.correct).equals(g.firstAnswer()), "right option for " + g.id());
                if (Options.minable(g) && g.options().stream().mapToInt(String::length).sum() / g.options().size() >= 14) {
                    assertTrue(q.options.size() == (hard ? 5 : 4), g.id() + " has " + q.options.size());
                }
            }
        }
    }

    @Test
    void correctnessQuestionsAreNeverPaddedWithAnotherRightSentence() {
        // "Welcher Satz ist korrekt?" has exactly one right sentence: other items' right answers must not be added as wrong options
        PlayerData d = new PlayerData();
        d.hardQuestions = true;
        int checked = 0;
        for (GrammarItem g : Grammar.ALL) {
            if (g.choiceOnly() && !g.topic().equals("chronik") && !g.topic().equals("text")) {
                for (int i = 0; i < 5; i++) {
                    Quiz.Question q = Quiz.build(d, g, 1, true);
                    assertTrue(new java.util.HashSet<>(q.options).equals(new java.util.HashSet<>(g.options())), "options of " + g.id() + " were changed: " + q.options);
                }
                checked++;
            }
        }
        assertTrue(checked > 50, "checked " + checked);
    }

    @Test
    void wrongOptionsComeFromTheSameThemeFirst() {
        GrammarItem a = new GrammarItem("a", "B2", "chronik", "Wie besiegt man den Wächter?", List.of("Indem man seine Teile zugleich trifft."),
                List.of("Indem man seine Teile zugleich trifft.", "Indem man ihn jagt.", "Indem man ihn bricht.", "Indem man schläft."), "", "", "Der Wächter besteht aus Scherben und setzt sich neu zusammen.", "dark");
        List<GrammarItem> pool = new java.util.ArrayList<>(List.of(a));
        for (int i = 0; i < 12; i++) {
            String ans = i % 2 == 0 ? "Indem man die Fackel hebt und wartet" + i + "." : "Indem man die Fackel hebt, wartet" + i;
            pool.add(new GrammarItem("d" + i, "B2", "chronik", "Frage " + i + "?", List.of(ans),
                    List.of(ans, "x", "y", "z"), "", "", "Text " + i + " über etwas anderes.", i < 6 ? "dark" : "other"));
        }
        for (int run = 0; run < 20; run++) {
            List<String> opts = Options.balance(a, pool, 5, new java.util.Random(run));
            assertTrue(opts.size() == 5 && opts.contains(a.firstAnswer()), opts.toString());
            long fromTheme = opts.stream().filter(o -> o.contains("Fackel")).count();
            assertTrue(fromTheme >= 2, opts.toString());
            long notShorter = opts.stream().filter(o -> !o.equals(a.firstAnswer()) && o.length() >= a.firstAnswer().length()).count();
            long notLonger = opts.stream().filter(o -> !o.equals(a.firstAnswer()) && o.length() <= a.firstAnswer().length()).count();
            assertTrue(notShorter > 0 && notLonger > 0, "the right option is not the only longest or shortest: " + opts);
        }
    }
}
