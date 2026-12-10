package dev.deutschquest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Loads and indexes vocabulary: built-in files in the mod jar plus external packs. */
public final class Vocab {
    public static final List<Word> ALL = new ArrayList<>();
    public static final Map<String, Word> BY_ID = new HashMap<>();
    /** Minecraft registry id (item, block or entity, vanilla or modded) to word. */
    public static final Map<String, Word> BY_MC = new HashMap<>();
    /** category key to display name */
    public static final Map<String, String> CATEGORIES = new LinkedHashMap<>();

    /** Words that share the same primary English meaning: either German answer is accepted for "write it in German". */
    private static final Map<String, List<Word>> SIBLINGS = new HashMap<>();
    private static final String[] BUILTIN = {"minecraft.tsv", "general.tsv", "advanced.tsv", "dictionary.tsv", "vanilla_labels.tsv", "orte.tsv", "welt.tsv", "c1_mehr.tsv", "alltag_mehr.tsv", "forschung.tsv", "welten_neu.tsv", "c1_neu.tsv", "c2_neu.tsv"};
    private static boolean loaded = false;

    static {
        CATEGORIES.put("bloecke", "Blöcke");
        CATEGORIES.put("werkzeuge", "Werkzeuge & Items");
        CATEGORIES.put("essen", "Essen");
        CATEGORIES.put("tiere", "Tiere");
        CATEGORIES.put("monster", "Monster");
        CATEGORIES.put("natur", "Natur");
        CATEGORIES.put("farben", "Farben");
        CATEGORIES.put("zahlen", "Zahlen");
        CATEGORIES.put("verben", "Verben");
        CATEGORIES.put("adjektive", "Adjektive");
        CATEGORIES.put("phrasen", "Phrasen");
        CATEGORIES.put("arbeit", "Arbeit & Uni");
        CATEGORIES.put("alltag", "Alltag");
        CATEGORIES.put("gesellschaft", "Gesellschaft & Wirtschaft");
        CATEGORIES.put("wissenschaft", "Wissenschaft & Umwelt");
        CATEGORIES.put("gefuehle", "Gefühle & Abstraktes");
        CATEGORIES.put("konnektoren", "Konnektoren");
        CATEGORIES.put("ausdruecke", "Ausdrücke & Redewendungen");
        CATEGORIES.put("nomen", "Nomen (Wörterbuch)");
        CATEGORIES.put("mods", "Mod-Inhalte");
    }

    private Vocab() {}

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (String name : BUILTIN) {
            try (InputStream in = Vocab.class.getResourceAsStream("/data/deutschquest/deutschquest/vocab/" + name)) {
                if (in != null) {
                    load(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), name, true);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + name, e);
            }
        }
        Grammar.ensureLoaded();
    }

    /**
     * Loads one vocabulary file. strict = built-in data (any error aborts); otherwise bad or duplicate
     * lines are skipped with a warning so one broken pack cannot break the game.
     */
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
                Word w = parse(line);
                if (BY_ID.containsKey(w.id()) && !w.mc().isEmpty()) {
                    // same German word, another item/block/mob (or biome): point it at the existing word
                    BY_MC.putIfAbsent(w.mc(), BY_ID.get(w.id()));
                    continue;
                }
                if (!w.mc().isEmpty() && BY_MC.containsKey(w.mc())) {
                    continue; // this registry id already has a word
                }
                if (add(w)) {
                    added++;
                }
            } catch (IllegalArgumentException e) {
                String msg = source + " line " + lineNo + ": " + e.getMessage();
                if (strict) {
                    throw new IllegalStateException(msg);
                }
                DeutschQuest.LOGGER.warn("Skipping vocabulary entry: {}", msg);
            }
        }
        return added;
    }

    /** 9 fields (with level) or 8 fields (level defaults to B2). */
    static Word parse(String line) {
        String[] f = line.split("\\|", -1);
        if (f.length != 8 && f.length != 9) {
            throw new IllegalArgumentException("expected 8 or 9 fields, got " + f.length);
        }
        String mc = f[0].trim();
        String article = f[1].trim();
        String de = f[2].trim();
        String plural = f[3].trim();
        String en = f[4].trim();
        String cat = f[5].trim();
        String ex = f[6].trim();
        String exEn = f[7].trim();
        String level = f.length == 9 ? f[8].trim().toUpperCase() : "B2";
        if (de.isEmpty() || en.isEmpty()) {
            throw new IllegalArgumentException("empty word");
        }
        if (!article.isEmpty() && !article.equals("der") && !article.equals("die") && !article.equals("das")) {
            throw new IllegalArgumentException("bad article '" + article + "'");
        }
        if (!CATEGORIES.containsKey(cat)) {
            throw new IllegalArgumentException("unknown category '" + cat + "'");
        }
        if (!Levels.valid(level)) {
            throw new IllegalArgumentException("bad level '" + level + "'");
        }
        List<String> alts = Arrays.stream(en.split("/")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
        String id = (article.isEmpty() ? "" : article + "_") + de.toLowerCase(Locale.ROOT).replace(' ', '_');
        return new Word(id, mc, article, de, plural, en, alts, cat, ex, exEn, level);
    }

    /** Adds a word. Throws on duplicates (the caller decides whether that is fatal). */
    public static boolean add(Word w) {
        if (BY_ID.containsKey(w.id())) {
            throw new IllegalArgumentException("duplicate word " + w.id());
        }
        String en = w.primaryEn().toLowerCase(Locale.ROOT);
        if (!w.mc().isEmpty() && BY_MC.containsKey(w.mc())) {
            throw new IllegalArgumentException("registry id " + w.mc() + " is already mapped");
        }
        ALL.add(w);
        BY_ID.put(w.id(), w);
        SIBLINGS.computeIfAbsent(en, k -> new ArrayList<>()).add(w);
        if (!w.mc().isEmpty()) {
            BY_MC.put(w.mc(), w);
        }
        return true;
    }

    public static List<Word> inCategory(String category) {
        if (category == null || category.isEmpty() || !CATEGORIES.containsKey(category)) {
            return ALL;
        }
        return ALL.stream().filter(w -> w.category().equals(category)).collect(Collectors.toList());
    }

    /** Other words with the same primary English meaning (including the word itself). */
    public static List<Word> siblings(Word w) {
        List<Word> l = SIBLINGS.get(w.primaryEn().toLowerCase(Locale.ROOT));
        return l == null ? List.of(w) : l;
    }
}
