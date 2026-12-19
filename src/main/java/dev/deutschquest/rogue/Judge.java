package dev.deutschquest.rogue;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;

/**
 * Judges a free-text German answer with a keyword check that only looks at content words and says so. (There is no language model: the mod makes no network calls.)
 */
public final class Judge {
    public enum Verdict { CORRECT, PARTIAL, INCORRECT }

    /** {@code score} is 0..4 (4/2/0 from the keyword check). */
    public record Result(Verdict verdict, int score, String explanation, String backend) {
        /** Accepted as "told it in mostly correct German". */
        public boolean accepted() {
            return verdict == Verdict.CORRECT || verdict == Verdict.PARTIAL && score >= 2;
        }
    }

    private Judge() {}

    /** The callback runs at once, on the calling thread. */
    public static void judge(ServerPlayer p, String text, List<String> keywords, Consumer<Result> cb) {
        cb.accept(local(text, keywords, ""));
    }

    /** The keyword check: enough of the content words of the true description must occur (a keyword can list alternatives with a slash). It does not check grammar. */
    public static Result local(String text, List<String> keywords, String why) {
        Set<String> have = stems(text);
        int hits = 0;
        List<String> missing = new ArrayList<>();
        for (String k : keywords) { // a keyword may list alternatives with a slash (brand/brenn/feuer)
            boolean hit = false;
            for (String alt : k.split("/")) {
                hit |= have.contains(stem(alt));
            }
            if (hit) {
                hits++;
            } else {
                missing.add(k);
            }
        }
        int words = text.strip().isEmpty() ? 0 : text.strip().split("\\s+").length;
        int need = Math.max(2, (int) Math.ceil(keywords.size() * 0.4));
        Verdict v;
        int score;
        if (words < 4 || hits == 0) {
            v = Verdict.INCORRECT;
            score = 0;
        } else if (hits >= need) {
            v = Verdict.CORRECT;
            score = 4;
        } else {
            v = Verdict.PARTIAL;
            score = 2;
        }
        String ex = (why.isEmpty() ? "" : why + " ") + "Geprüft wurde nur, ob die wichtigen Wörter vorkommen (" + hits + " von " + keywords.size() + "), nicht die Grammatik.";
        return new Result(v, score, ex, "Stichwort-Prüfung");
    }

    static Set<String> stems(String s) {
        Set<String> out = new java.util.LinkedHashSet<>();
        for (String w : fold(s).split("[^a-z]+")) {
            if (w.length() >= 3) {
                out.add(stem(w));
            }
        }
        return out;
    }

    static String stem(String w) {
        String f = fold(w).replaceAll("[^a-z]", "");
        return f.length() > 5 ? f.substring(0, f.length() - 2) : f.length() > 3 ? f.substring(0, f.length() - 1) : f;
    }

    private static String fold(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
        return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
