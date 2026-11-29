package dev.deutschquest;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Answer checking. Pure logic, no Minecraft classes, so it can be unit tested. */
public final class Answers {
    public enum Verdict { CORRECT, ALMOST, WRONG }

    private static final Pattern ARTICLE_PREFIX = Pattern.compile("^(der|die|das) (.+)$");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private Answers() {}

    /** Lower-case, umlaut-tolerant (ä = ae), no accents, no trailing punctuation. */
    public static String norm(String s) {
        String t = s.toLowerCase(Locale.ROOT).trim();
        t = t.replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
        t = Normalizer.normalize(t, Normalizer.Form.NFD);
        t = MARKS.matcher(t).replaceAll("");
        t = t.replaceAll("[.!?,;:]+$", "");
        t = t.replaceAll("\\s+", " ");
        return t.trim();
    }

    /** English answers: also ignore leading "to ", "the ", "a ", "an " and "(…)" notes. */
    static String normEn(String s) {
        String t = norm(s.replaceAll("\\s*\\(.*?\\)", ""));
        return t.replaceFirst("^(to|the|a|an) ", "");
    }

    /** Edit distance where swapping two neighbouring letters ("appel") counts as one typo. */
    public static int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }

    /** Is the player's German answer right? Articles matter for nouns. */
    public static Verdict checkGerman(Word w, String input) {
        String in = norm(input);
        if (in.isEmpty()) {
            return Verdict.WRONG;
        }
        String full = norm(w.full());
        String bare = norm(w.de());
        if (in.equals(full)) {
            return Verdict.CORRECT;
        }
        if (w.isNoun()) {
            if (in.equals(bare)) {
                return Verdict.ALMOST; // right word, forgot the article
            }
            var m = ARTICLE_PREFIX.matcher(in);
            if (m.matches() && m.group(2).equals(bare)) {
                return Verdict.WRONG; // right word, wrong article
            }
            if (m.matches() && m.group(1).equals(norm(w.article())) && full.length() >= 6
                    && distance(m.group(2), bare) <= 1) {
                return Verdict.ALMOST; // typo in the noun, article right
            }
            if (bare.length() >= 5 && distance(in, bare) <= 1) {
                return Verdict.ALMOST;
            }
            return Verdict.WRONG;
        }
        if (full.length() >= 5 && distance(in, full) <= 1) {
            return Verdict.ALMOST;
        }
        return Verdict.WRONG;
    }

    public static Verdict checkEnglish(Word w, String input) {
        String in = normEn(input);
        if (in.isEmpty()) {
            return Verdict.WRONG;
        }
        Verdict best = Verdict.WRONG;
        for (String alt : w.enAlts()) {
            String exp = normEn(alt);
            if (in.equals(exp)) {
                return Verdict.CORRECT;
            }
            if (exp.length() >= 5 && distance(in, exp) <= 1) {
                best = Verdict.ALMOST;
            }
        }
        return best;
    }

    public static Verdict checkCloze(Word w, String input) {
        List<String> answers = w.clozeAnswers();
        if (answers.isEmpty()) {
            return Verdict.WRONG;
        }
        String exp = norm(String.join(" ", answers));
        String in = norm(input);
        if (in.equals(exp)) {
            return Verdict.CORRECT;
        }
        if (exp.length() >= 5 && distance(in, exp) <= 1) {
            return Verdict.ALMOST;
        }
        return Verdict.WRONG;
    }

    /** Grammar answers: any accepted alternative, a typo in longer answers counts as "almost". */
    /** Like norm, but also drops punctuation inside the text (for whole-sentence answers). */
    static String normLoose(String s) {
        return norm(s.replaceAll("[.,;:!?„“\"'‚‘’()\\-–]", " "));
    }

    public static Verdict checkGrammar(GrammarItem g, String input) {
        if (g.answers().get(0).contains(" ") && !g.hasOptions()) {      // free sentence answer
            String in = normLoose(input);
            if (in.isEmpty()) {
                return Verdict.WRONG;
            }
            Verdict best = Verdict.WRONG;
            for (String a : g.answers()) {
                String exp = normLoose(a);
                if (in.equals(exp)) {
                    return Verdict.CORRECT;
                }
                if (distance(in, exp) <= Math.max(1, exp.length() / 25)) {
                    best = Verdict.ALMOST;
                }
            }
            return best;
        }
        String in = norm(input);
        if (in.isEmpty()) {
            return Verdict.WRONG;
        }
        Verdict best = Verdict.WRONG;
        for (String a : g.answers()) {
            String exp = norm(a);
            if (in.equals(exp)) {
                return Verdict.CORRECT;
            }
            if (exp.length() >= 5 && distance(in, exp) <= 1) {
                best = Verdict.ALMOST;
            }
        }
        return best;
    }
}
