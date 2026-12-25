package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class BestiaryFilesTest {
    /** The values of a creature are shown once it was defeated, or at once in a test world where the bestiary shows everything. */
    @Test
    void valuesAreKnownAfterAKillOrInTestWorlds() {
        assertTrue(!Bestiary.known(false, 0), "an unmet creature stays hidden in a normal world");
        assertTrue(Bestiary.known(false, 1), "a defeated creature shows its values");
        assertTrue(Bestiary.known(true, 0), "a test world shows everything");
        assertTrue(Bestiary.known(true, 3));
    }

    @Test
    void textFileIsWellFormed() throws Exception {
        Pattern id = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
        Set<String> seen = new HashSet<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                BestiaryFilesTest.class.getResourceAsStream("/data/deutschquest/deutschquest/bestiary.tsv"), StandardCharsets.UTF_8))) {
            String line;
            int n = 0;
            while ((line = r.readLine()) != null) {
                n++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\\|", -1);
                assertEquals(4, p.length, "line " + n);
                assertTrue(id.matcher(p[0]).matches(), "line " + n + ": bad id " + p[0]);
                assertTrue(seen.add(p[0]), "line " + n + ": duplicate " + p[0]);
                assertTrue(p[1].length() >= 60 && p[1].length() <= 420, "line " + n + ": description length " + p[1].length());
                assertTrue(p[1].endsWith(".") || p[1].endsWith("!"), "line " + n + ": description should end with a full stop");
                assertTrue(p[3].length() <= 160, "line " + n + ": tip too long");
            }
        }
        assertTrue(seen.size() >= 40);
    }
}
