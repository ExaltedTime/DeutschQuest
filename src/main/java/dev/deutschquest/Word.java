package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One vocabulary entry. */
public record Word(
        String id,
        String mc,
        String article,
        String de,
        String plural,
        String en,
        List<String> enAlts,
        String category,
        String example,
        String exampleEn,
        String level) implements Item {

    private static final Pattern BLANK = Pattern.compile("\\[\\[(.*?)\\]\\]");

    /** "der Apfel" for nouns, plain word otherwise. */
    public String full() {
        return article.isEmpty() ? de : article + " " + de;
    }

    public boolean isNoun() {
        return !article.isEmpty();
    }

    public String primaryEn() {
        return enAlts.get(0);
    }

    public boolean hasExample() {
        return !example.isEmpty();
    }

    /** Example sentence without markers. */
    public String exampleFull() {
        return example.replace("[[", "").replace("]]", "");
    }

    /** Example sentence with the target word replaced by blanks. */
    public String exampleBlank() {
        return BLANK.matcher(example).replaceAll("____");
    }

    /** The word forms hidden by the blanks, in order. */
    public List<String> clozeAnswers() {
        List<String> out = new ArrayList<>();
        Matcher m = BLANK.matcher(example);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    /** English translation of the example without the trailing "(infinitive)" helper. */
    public String exampleEnClean() {
        return exampleEn.replaceAll("\\s*\\([a-zäöüß ]+\\)\\s*$", "");
    }
}
