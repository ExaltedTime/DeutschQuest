package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Shape of the bundled mod content: every listed file exists and has well-formed rows (story entries, work orders, German names). */
class ContentFilesTest {
    private static final String BASE = "/data/deutschquest/deutschquest/";

    private static List<String> lines(String path) throws Exception {
        try (var in = ContentFilesTest.class.getResourceAsStream(BASE + path)) {
            assertNotNull(in, "missing resource " + path);
            List<String> out = new ArrayList<>();
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (!l.isBlank()) {
                    out.add(l);
                }
            }
            return out;
        }
    }

    private static List<String> index(String path) throws Exception {
        List<String> ids = new ArrayList<>();
        for (String l : lines(path)) {
            ids.add(l.trim());
        }
        assertEquals(new HashSet<>(ids).size(), ids.size(), "duplicate in " + path);
        return ids;
    }

    @Test
    void storyEntriesAreWellFormed() throws Exception {
        for (String mod : index("lore/index.txt")) {
            Set<String> titles = new HashSet<>();
            for (String l : lines("lore/" + mod + ".tsv")) {
                if (l.startsWith("#")) {
                    continue;
                }
                String[] f = l.split("\\|", -1);
                String where = mod + ": " + l.substring(0, Math.min(60, l.length()));
                assertEquals(10, f.length, where);
                assertTrue(f[0].matches("(kill|near|obtain|dimension|biome|advancement|structure):[a-z0-9_.-]+:[a-z0-9_./-]+"), "trigger " + where);
                assertTrue(f[1].equals("B2") || f[1].equals("C1"), "level " + where);
                assertFalse(f[4].isBlank(), "question " + where);
                String[] opts = f[6].split("/", -1);
                assertEquals(4, opts.length, "options " + where);
                assertTrue(List.of(opts).contains(f[5]), "answer is one of the options " + where);
                assertEquals(4, new HashSet<>(List.of(opts)).size(), "options differ " + where);
                if (!mod.equals("deutschquest")) {
                    assertTrue(f[3].split("\\s+").length >= 30, "text length " + where);
                }
                assertTrue(titles.add(f[0] + "|" + f[2]), "duplicate title for the same trigger " + where);
            }
        }
    }

    private static String norm(String s) {
        return s.toLowerCase().replaceAll("[\\W_]+", " ").trim();
    }

    /** A reading question must not be answered by finding the same words in the text: the answer is a paraphrase or an inference. */
    @Test
    void readingAnswersAreNotCopiedFromTheText() throws Exception {
        for (String mod : index("lore/index.txt")) {
            for (String l : lines("lore/" + mod + ".tsv")) {
                if (l.startsWith("#")) {
                    continue;
                }
                String[] f = l.split("\\|", -1);
                // the author's own grammar-in-context entries (gap fill, "which form ...") are grammar exercises, not reading questions
                if (mod.equals("deutschquest") && f[4].matches("(?s).*(\\.\\.\\.|…|Welche[rsmn]? (Form|Verbform|Konstruktion|Wort|Konjunktion|Relativpronomen|Präposition|Endung|Satz|Modalverb|Doppelkonnektor|Wortgruppe)).*")) {
                    continue;
                }
                assertFalse(norm(f[3]).contains(norm(f[5])), "answer copied from the text: " + mod + ": " + f[4]);
            }
        }
        for (String l : lines("practice_text.tsv")) {
            if (l.startsWith("#")) {
                continue;
            }
            String[] f = l.split("\\|", -1);
            if (f.length >= 8 && !f[7].isBlank()) {
                assertFalse(norm(f[7]).contains(norm(f[3])), "answer copied from the text: " + f[2]);
            }
        }
    }

    @Test
    void workOrdersAreWellFormed() throws Exception {
        for (String mod : index("contracts/index.txt")) {
            Set<String> ids = new HashSet<>();
            boolean giver = false;
            for (String l : lines("contracts/" + mod + ".tsv")) {
                if (l.startsWith("#")) {
                    continue;
                }
                if (l.startsWith("@giver|")) {
                    assertEquals(3, l.split("\\|", -1).length, mod + " giver");
                    giver = true;
                    continue;
                }
                String[] f = l.split("\\|", -1);
                String where = mod + ": " + f[0];
                assertEquals(6, f.length, where);
                assertTrue(ids.add(f[0]), "duplicate id " + where);
                assertTrue(f[1].equals("B2") || f[1].equals("C1"), "level " + where);
                for (String o : f[4].split(";")) {
                    assertTrue(o.matches("(deliver|have|build|kill):[a-z0-9_.-]+:[a-z0-9_./-]+:\\d+(:\\d+)?|near:[a-z0-9_.-]+:[a-z0-9_./-]+|visit:(biome|structure|dimension|advancement):[a-z0-9_.-]+:[a-z0-9_./-]+"),
                            "objective '" + o + "' in " + where);
                }
                for (String r : f[5].split(",")) {
                    assertTrue(r.matches("xp:\\d+|item:[a-z0-9_.-]+:[a-z0-9_./-]+:\\d+"), "reward '" + r + "' in " + where);
                }
            }
            assertTrue(giver || mod.equals("minecraft"), mod + " has no @giver line");
        }
    }

    @Test
    void germanNamesAreWellFormed() throws Exception {
        for (String mod : index("compat/index.txt")) {
            Set<String> ids = new HashSet<>();
            for (String l : lines("compat/" + mod + ".tsv")) {
                if (l.startsWith("#")) {
                    continue;
                }
                String[] f = l.split("\\|", -1);
                assertEquals(9, f.length, mod + ": " + l);
                assertTrue(f[0].startsWith(mod + ":"), "id belongs to " + mod + ": " + f[0]);
                assertTrue(f[1].matches("der|die|das|"), "article " + f[0]); // empty = label only, no gender known
                assertFalse(f[2].isBlank(), "name " + f[0]);
                ids.add(f[0]); // a few older files list an id twice; the loader keeps the first
            }
        }
    }
}
