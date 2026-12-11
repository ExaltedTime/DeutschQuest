package dev.deutschquest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Grammar exercises, loaded from grammar.tsv (and optional packs). */
public final class Grammar {
    public static final List<GrammarItem> ALL = new ArrayList<>();
    public static final Map<String, GrammarItem> BY_ID = new HashMap<>();
    /** topic key to display name */
    public static final Map<String, String> TOPICS = new LinkedHashMap<>();

    private static final String[] BUILTIN = {"grammar.tsv", "grammar_advanced.tsv", "practice_alltag.tsv", "practice_text.tsv", "practice_umformung.tsv", "practice_fehler.tsv", "practice_gesetz.tsv", "practice_synonym.tsv",
            "focus_konnektoren.tsv", "focus_nominalstil.tsv", "focus_konjunktiv1.tsv", "focus_konjunktiv2.tsv", "focus_zeitformen.tsv", "focus_vermutung.tsv", "focus_passiv.tsv", "focus_satzbau.tsv", "focus_extra.tsv", "focus_extra2.tsv", "focus_extra3.tsv", "focus_extra4.tsv", "focus_extra5.tsv", "practice_more.tsv", "focus_extra6.tsv", "focus_extra7.tsv"};
    private static boolean loaded = false;

    static {
        TOPICS.put("artikel", "Artikel");
        TOPICS.put("kasus", "Kasus");
        TOPICS.put("praeposition", "Präpositionen");
        TOPICS.put("pronomen", "Pronomen");
        TOPICS.put("plural", "Plural");
        TOPICS.put("praesens", "Präsens");
        TOPICS.put("modal", "Modalverben");
        TOPICS.put("trennbar", "Trennbare Verben");
        TOPICS.put("perfekt", "Perfekt");
        TOPICS.put("praeteritum", "Präteritum");
        TOPICS.put("zeitform", "Plusquamperfekt");
        TOPICS.put("futur", "Futur");
        TOPICS.put("vermutung", "Vermutungen");
        TOPICS.put("imperativ", "Imperativ");
        TOPICS.put("negation", "Negation");
        TOPICS.put("adjektivendung", "Adjektivendungen");
        TOPICS.put("komparativ", "Steigerung");
        TOPICS.put("reflexiv", "Reflexive Verben");
        TOPICS.put("verbpraep", "Verben + Präposition");
        TOPICS.put("genitiv", "Genitiv");
        TOPICS.put("ndeklination", "n-Deklination");
        TOPICS.put("wortstellung", "Wortstellung");
        TOPICS.put("nebensatz", "Nebensätze");
        TOPICS.put("relativ", "Relativsätze");
        TOPICS.put("konnektor", "Konnektoren");
        TOPICS.put("konjunktiv2", "Konjunktiv II");
        TOPICS.put("konjunktiv1", "Konjunktiv I");
        TOPICS.put("passiv", "Passiv");
        TOPICS.put("partizip", "Partizipien");
        TOPICS.put("nominal", "Nominalisierung");
        TOPICS.put("funktionsverb", "Funktionsverbgefüge");
        TOPICS.put("nomenpraep", "Nomen + Präposition");
        TOPICS.put("wortbildung", "Wortbildung");
        TOPICS.put("szenario", "Alltagssituation");
        TOPICS.put("text", "Textverständnis");
        TOPICS.put("umformung", "Satz umformen");
        TOPICS.put("fehler", "Fehlerkorrektur");
        TOPICS.put("gesetz", "Gesetzestext");
        TOPICS.put("synonym", "Synonyme");
        TOPICS.put("chronik", "Chronik");
    }

    private Grammar() {}

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (String name : BUILTIN) {
            try (InputStream in = Grammar.class.getResourceAsStream("/data/deutschquest/deutschquest/" + name)) {
                if (in != null) {
                    load(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), name, true);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + name, e);
            }
        }
    }

    /** Loads a grammar file. strict = built-in data (errors abort), otherwise bad lines are skipped. */
    public static int load(BufferedReader reader, String source, boolean strict) throws IOException {
        String line;
        int lineNo = 0;
        int added = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            try {
                add(parse(line));
                added++;
            } catch (IllegalArgumentException e) {
                String msg = source + " line " + lineNo + ": " + e.getMessage();
                if (strict) {
                    throw new IllegalStateException(msg);
                }
                DeutschQuest.LOGGER.warn("Skipping grammar entry: {}", msg);
            }
        }
        return added;
    }

    static GrammarItem parse(String line) {
        String[] f = line.split("\\|", -1);
        if (f.length != 7 && f.length != 8) {
            throw new IllegalArgumentException("expected 7 or 8 fields, got " + f.length);
        }
        String context = f.length == 8 ? f[7].trim() : "";
        String level = f[0].trim();
        String topic = f[1].trim();
        String prompt = f[2].trim();
        List<String> answers = split(f[3]);
        List<String> options = split(f[4]);
        if (!Levels.valid(level)) {
            throw new IllegalArgumentException("bad level '" + level + "'");
        }
        if (!TOPICS.containsKey(topic)) {
            throw new IllegalArgumentException("unknown topic '" + topic + "'");
        }
        if (prompt.isEmpty() || answers.isEmpty()) {
            throw new IllegalArgumentException("empty prompt or answer");
        }
        if (!options.isEmpty() && !options.contains(answers.get(0))) {
            throw new IllegalArgumentException("first answer '" + answers.get(0) + "' is not among the options");
        }
        if (!prompt.contains("____") && options.isEmpty() && !topic.equals("umformung")) {
            throw new IllegalArgumentException("a prompt without a blank needs options (or be a rewrite exercise)");
        }
        String id = "g:" + Integer.toHexString((topic + context + prompt + answers.get(0)).hashCode());
        return new GrammarItem(id, level.toUpperCase(), topic, prompt, answers, options, f[5].trim(), f[6].trim(), context);
    }

    private static List<String> split(String s) {
        return Arrays.stream(s.split("/")).map(String::trim).filter(x -> !x.isEmpty()).collect(Collectors.toList());
    }

    private static void add(GrammarItem g) {
        if (BY_ID.containsKey(g.id())) {
            throw new IllegalArgumentException("duplicate exercise: " + g.prompt());
        }
        ALL.add(g);
        BY_ID.put(g.id(), g);
    }

    /** Registers an exercise so that its card can be found, but keeps it out of the pool the random questions are drawn from (a question that another entry already asks). */
    public static boolean addHidden(GrammarItem g) {
        if (BY_ID.containsKey(g.id())) {
            return false;
        }
        BY_ID.put(g.id(), g);
        return true;
    }

    public static boolean addExternal(GrammarItem g) {
        if (BY_ID.containsKey(g.id())) {
            return false;
        }
        add(g);
        return true;
    }
}
