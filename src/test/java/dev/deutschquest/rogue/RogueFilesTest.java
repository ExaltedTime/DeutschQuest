package dev.deutschquest.rogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.deutschquest.rogue.Judge.Verdict;

/** The data files of the roguelite layer and the keyword judge that works without a language model. */
class RogueFilesTest {
    private static List<String[]> rows(String name, int fields) throws Exception {
        List<String[]> out = new ArrayList<>();
        try (InputStream in = RogueFilesTest.class.getResourceAsStream("/data/deutschquest/deutschquest/rogue/" + name)) {
            assertTrue(in != null, name + " exists");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\\|", fields);
                assertEquals(fields, f.length, name + ": " + line);
                out.add(f);
            }
        }
        return out;
    }

    @Test
    void enchantTableIsWellFormed() throws Exception {
        Set<String> ids = new HashSet<>();
        for (String[] f : rows("enchants.tsv", 4)) {
            assertTrue(f[0].matches("[a-z0-9_.-]+:[a-z0-9_./-]+"), "namespaced id " + f[0]);
            assertTrue(ids.add(f[0]), "duplicate " + f[0]);
            assertFalse(f[1].isBlank() || f[2].isBlank(), f[0]);
            assertTrue(f[3].split(",").length >= 3, "keywords of " + f[0]);
            assertTrue(f[2].endsWith("."), "description of " + f[0] + " is a sentence");
        }
        assertTrue(ids.stream().filter(i -> i.startsWith("minecraft:")).count() >= 38, "all vanilla enchantments are described");
    }

    @Test
    void knownAnswersMatchTheTable() throws Exception {
        Set<String> table = new HashSet<>();
        for (String[] f : rows("enchants.tsv", 4)) {
            table.add(f[0]);
        }
        Set<String> withRight = new HashSet<>();
        for (String[] f : rows("bench.tsv", 3)) {
            assertTrue(table.contains(f[0]), "known-answer enchantment is described: " + f[0]);
            Verdict v = Verdict.valueOf(f[1].toUpperCase(java.util.Locale.ROOT));
            if (v == Verdict.CORRECT) {
                withRight.add(f[0]);
            }
        }
        assertEquals(6, withRight.size(), "every known-answer enchantment has a right answer");
    }

    /** The keyword check must at least tell the clearly right from the clearly wrong answers of the known set. */
    @Test
    void keywordJudgeSeparatesRightFromWrong() throws Exception {
        java.util.Map<String, List<String>> kw = new java.util.HashMap<>();
        for (String[] f : rows("enchants.tsv", 4)) {
            kw.put(f[0], List.of(f[3].split(",")));
        }
        int right = 0;
        int rightOk = 0;
        int wrong = 0;
        int wrongOk = 0;
        for (String[] f : rows("bench.tsv", 3)) {
            Verdict exp = Verdict.valueOf(f[1].toUpperCase(java.util.Locale.ROOT));
            Verdict got = Judge.local(f[2], kw.get(f[0]), "").verdict();
            if (exp == Verdict.CORRECT) {
                right++;
                rightOk += got == Verdict.CORRECT ? 1 : 0;
            } else if (exp == Verdict.INCORRECT) {
                wrong++;
                wrongOk += got == Verdict.INCORRECT ? 1 : 0;
            }
        }
        assertTrue(rightOk >= right * 0.8, "right answers accepted: " + rightOk + "/" + right);
        assertTrue(wrongOk >= wrong * 0.8, "wrong answers rejected: " + wrongOk + "/" + wrong);
    }

    @Test
    void tooShortOrEmptyIsNeverAccepted() {
        assertEquals(Verdict.INCORRECT, Judge.local("", List.of("schaden", "waffe"), "").verdict());
        assertEquals(Verdict.INCORRECT, Judge.local("Schaden", List.of("schaden", "waffe"), "").verdict());
    }

    @Test
    void structureTiersAreInRange() {
        for (String id : new String[] {"minecraft:desert_pyramid", "minecraft:ancient_city", "cataclysm:ancient_factory", "alexscaves:magnetic_caves", "x:y"}) {
            int t = Missions.tierOf(id);
            assertTrue(t >= 1 && t <= 4, id + " " + t);
        }
        assertEquals(4, Missions.tierOf("minecraft:ancient_city"));
        assertTrue(Missions.tierOf("cataclysm:something") >= 3);
    }

    @Test
    void rogueDataSurvivesASaveAndLoad() {
        RogueData d = new RogueData();
        d.tier = 3;
        d.built = true;
        d.builtTier = 3;
        d.runCounter = 12;
        d.stations.put("lager", new net.minecraft.core.BlockPos(-8, 65, 7));
        java.util.UUID id = java.util.UUID.randomUUID();
        RogueData.Rec r = d.players.computeIfAbsent(id, k -> new RogueData.Rec());
        r.wissen = 77;
        r.known.add("minecraft:mending");
        r.experienced.put("minecraft:sharpness", "item.minecraft.iron_sword");
        r.intel.put("minecraft:desert_pyramid", 2);
        r.mission = "x|LOOT|1|3";
        r.migrated = true;
        RogueData back = RogueData.fromNbt(d.save(new net.minecraft.nbt.CompoundTag()));
        assertEquals(3, back.tier);
        assertEquals(12, back.runCounter);
        assertEquals(new net.minecraft.core.BlockPos(-8, 65, 7), back.stations.get("lager"));
        RogueData.Rec b = back.players.get(id);
        assertEquals(77, b.wissen);
        assertTrue(b.known.contains("minecraft:mending"));
        assertEquals("item.minecraft.iron_sword", b.experienced.get("minecraft:sharpness"));
        assertEquals(2, b.intel.get("minecraft:desert_pyramid"));
        assertEquals("x|LOOT|1|3", b.mission);
        assertTrue(b.migrated);
    }
}
