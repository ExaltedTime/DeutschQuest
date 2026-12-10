package dev.deutschquest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * The answer options of reading questions. A test-taker should not be able to find the right one without reading: it must not be the only long
 * one, the wrong ones must look like answers to this very question (same theme, same way of starting, same length), and a wrong option must never
 * be a second right answer. Wrong options come from the right answers of other story entries and texts, which say something else.
 */
final class Options {
    private Options() {
    }

    /** Only questions about the content of a text qualify; "which sentence is correct" style questions have exactly one right sentence, so another entry's answer could be right too. */
    static boolean minable(GrammarItem g) {
        return g.hasOptions() && g.choiceOnly() && (g.topic().equals("chronik") || g.topic().equals("text"))
                && words(g.firstAnswer()) >= 3 && g.prompt().indexOf('„') < 0 && g.prompt().indexOf('"') < 0 && !g.context().isEmpty()
                && !INTERPRETIVE.matcher(g.prompt()).find();
    }

    /** Questions about the meaning or message of a text: another entry's answer ("Dass Mut wichtig ist.") might be just as defensible, so these keep their own options. */
    private static final java.util.regex.Pattern INTERPRETIVE = java.util.regex.Pattern.compile(
            "^(Was (zeigt|sagt|lässt|bedeutet|verdeutlicht|deutet)|Wofür steht|Worin liegt|Welche (Wirkung|Haltung|Aussage|Botschaft))");

    private static int words(String s) {
        return s.trim().isEmpty() ? 0 : s.trim().split("\\s+").length;
    }

    private static String first(String s) {
        String[] w = s.trim().split("\\s+");
        return w[0].toLowerCase(Locale.ROOT);
    }

    private static Set<String> content(String s) {
        Set<String> out = new HashSet<>();
        for (String w : s.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (w.length() >= 5) {
                out.add(w);
            }
        }
        return out;
    }

    /** The options of a question: the right answer and total - 1 wrong ones, shuffled. Items that do not qualify keep their own options. */
    static List<String> balance(GrammarItem g, Collection<GrammarItem> pool, int total, Random rng) {
        List<String> own = new ArrayList<>(g.options());
        if (!minable(g)) {
            return own;
        }
        String right = g.firstAnswer();
        int t = right.length();
        List<String> wrong = new ArrayList<>();
        for (String o : own) {
            if (!o.equals(right) && !g.answers().contains(o)) {
                wrong.add(o);
            }
        }
        List<String> kept = new ArrayList<>();
        Set<String> rightWords = content(right);
        Set<String> hay = content(g.context() + " " + g.prompt());
        Collections.shuffle(wrong, rng);
        // one of the author's own wrong options stays, because it fits the question best: the one that echoes the text most, if it is not tell-tale short or long
        String bestOwn = null;
        int bestEcho = -1;
        for (String o : wrong) {
            if (o.length() >= t * 0.75 && o.length() <= t * 1.4) {
                int echo = 0;
                for (String w : content(o)) {
                    if (hay.contains(w)) {
                        echo++;
                    }
                }
                if (echo > bestEcho) {
                    bestEcho = echo;
                    bestOwn = o;
                }
            }
        }
        if (bestOwn != null) {
            kept.add(bestOwn);
        }
        record Cand(String text, double score) { }
        List<Cand> cands = new ArrayList<>();
        Set<String> seen = new HashSet<>(own);
        for (GrammarItem o : pool) {
            if (o == g || !minable(o) || o.context().equals(g.context())) {
                continue;
            }
            String a = o.firstAnswer();
            if (a.length() < t * 0.75 || a.length() > t * 1.4 || a.indexOf('„') >= 0 || !seen.add(a)) {
                continue;
            }
            Set<String> aw = content(a);
            int shared = 0;
            for (String w : aw) {
                if (rightWords.contains(w)) {
                    shared++;
                }
            }
            if (!aw.isEmpty() && shared * 2 >= aw.size()) {
                continue; // says nearly the same as the right answer
            }
            int tempting = 0;
            for (String w : aw) {
                if (hay.contains(w)) {
                    tempting++;
                }
            }
            // words shared with the passage matter most: a wrong option that echoes the text is as tempting as the right one
            double score = (!g.theme().isEmpty() && g.theme().equals(o.theme()) ? 3 : 0) + (first(a).equals(first(right)) ? 3 : 0)
                    + (a.endsWith(".") == right.endsWith(".") ? 1 : 0) + Math.min(4, tempting) * 2.5 + rng.nextDouble() * 2.0;
            cands.add(new Cand(a, score));
        }
        cands.sort((x, y) -> Double.compare(y.score, x.score));
        List<String> chosen = new ArrayList<>(kept);
        for (Cand c : cands) {
            if (chosen.size() >= total - 1) {
                break;
            }
            chosen.add(c.text());
        }
        for (String o : wrong) { // not enough foreign answers: fall back to the author's options
            if (chosen.size() >= total - 1) {
                break;
            }
            if (!chosen.contains(o)) {
                chosen.add(o);
            }
        }
        // the right answer is neither the only longest nor the only shortest
        for (int pass = 0; pass < 2; pass++) {
            boolean longest = pass == 0;
            if (isUniqueExtreme(right, chosen, longest)) {
                String drop = null;
                for (String c : chosen) {
                    if (drop == null || (longest ? c.length() < drop.length() : c.length() > drop.length())) {
                        drop = c;
                    }
                }
                for (Cand c : cands) {
                    if (!chosen.contains(c.text()) && (longest ? c.text().length() >= t : c.text().length() <= t)) {
                        chosen.set(chosen.indexOf(drop), c.text());
                        break;
                    }
                }
            }
        }
        List<String> out = new ArrayList<>(chosen);
        out.add(right);
        Collections.shuffle(out, rng);
        return out;
    }

    private static boolean isUniqueExtreme(String right, List<String> wrong, boolean longest) {
        for (String w : wrong) {
            if (longest ? w.length() >= right.length() : w.length() <= right.length()) {
                return false;
            }
        }
        return !wrong.isEmpty();
    }
}
