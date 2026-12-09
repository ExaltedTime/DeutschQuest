package dev.deutschquest.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OptimizationCheckTest {
    @TempDir
    Path dir;

    @Test
    void settingsThatAreOffAreListedAndOnesTheUserSwitchedOnAreNot() throws IOException {
        Files.writeString(dir.resolve("modernfix-mixins.properties"), """
                # comment
                #  mixin.perf.dynamic_resources=false # (default)
                mixin.perf.dynamic_resources=true
                mixin.perf.clear_mixin_classinfo=false
                """);
        List<String> advice = OptimizationCheck.advise(Set.of("modernfix"), dir);
        String all = String.join("\n", advice);
        assertTrue(!all.contains("dynamic_resources"), all);
        assertTrue(all.contains("remove_spawn_chunks"), all);
        assertTrue(all.contains("clear_mixin_classinfo"), all);
        assertTrue(!all.contains("compactFastMap"), "FerriteCore is not installed");
    }

    @Test
    void tomlSettingsAndMissingFilesCountAsDefaults() throws IOException {
        Files.writeString(dir.resolve("ferritecore-mixin.toml"), "#comment\ncompactFastMap = true\nreplaceNeighborLookup = true\n");
        assertEquals(0, OptimizationCheck.advise(Set.of("ferritecore"), dir).size());
        assertEquals(1, OptimizationCheck.advise(Set.of("ferritecore"), dir.resolve("nowhere")).size());
    }

    @Test
    void twoRenderersAreReported() {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("embeddium", dir.resolve("missing1.jar"));
        mods.put("sodium", dir.resolve("missing2.jar"));
        String report = OptimizationCheck.run(mods, MixinOverlap.NO_GATE, "client", dir);
        assertTrue(report.contains("Two mods do the same job (chunk renderer)"), report);
        assertTrue(OptimizationCheck.summary().contains("both installed"), OptimizationCheck.summary());
    }

    @Test
    void aCleanPackSaysSo() {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("ferritecore", dir.resolve("missing.jar"));
        String report = OptimizationCheck.run(mods, MixinOverlap.NO_GATE, "server", dir);
        assertTrue(OptimizationCheck.summary().startsWith("1 performance mods; no conflicts found"), OptimizationCheck.summary());
        assertTrue(report.contains("ferritecore - block-state and model memory"));
    }

    @Test
    void conflictsLoggedByMixinAreQuoted() throws IOException {
        Path log = dir.resolve("latest.log");
        Files.writeString(log, String.join("\n",
                "[10:00:00] [main/INFO] [mixin/]: something fine",
                "[10:00:01] [main/WARN] [mixin/]: Method overwrite conflict for m_1_ in a.mixins.json:X, previously written by b.Y. Skipping method.",
                "[10:00:01] [main/WARN] [mixin/]: Method overwrite conflict for m_1_ in a.mixins.json:X, previously written by b.Y. Skipping method.",
                "\tat some.stack.Frame(overwrite conflict)",
                "[10:00:02] [main/ERROR] [mixin/]: Critical injection failure: Redirector foo in c.json failed"));
        List<String> found = OptimizationCheck.loggedConflicts(log, 10);
        assertEquals(2, found.size(), String.valueOf(found));
        assertTrue(found.get(0).startsWith("Method overwrite conflict"));
        assertEquals(0, OptimizationCheck.loggedConflicts(dir.resolve("none.log"), 10).size());
    }
}
