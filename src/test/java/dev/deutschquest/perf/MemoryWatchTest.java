package dev.deutschquest.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MemoryWatchTest {
    private static final String SAMPLE = """
             num     #instances         #bytes  class name (module)
            -------------------------------------------------------
               1:       1095004      136453568  [B (java.base@21.0.13.1)
               2:       2336811       56083464  net.minecraft.core.BlockPos (minecraft@1.20.1)
               3:             2           1000  net.minecraft.client.multiplayer.ClientLevel (minecraft@1.20.1)
               4:             3           3000  net.minecraft.client.player.LocalPlayer (minecraft@1.20.1)
               5:             5           500  [Lnet.minecraft.server.level.ServerLevel; (minecraft@1.20.1)
               6:             1           100  net.minecraft.server.level.ServerLevel (minecraft@1.20.1)
               7:            10           800  com.example.mod.Thing (examplemod@1.0)
            Total       3431826      193538432
            """;

    @Test
    void parsesRowsAndFoldsArrays() {
        List<MemoryWatch.Row> rows = MemoryWatch.parse(SAMPLE);
        assertEquals(7, rows.size());
        assertEquals(1095004, rows.get(0).instances());
        assertEquals("java.base", rows.get(0).module());
        assertEquals(6, MemoryWatch.count(rows, "net.minecraft.server.level.ServerLevel"), "the array of levels counts under the element class");
    }

    @Test
    void leftWorldsThatAreStillThereAreReported() {
        List<MemoryWatch.Row> rows = MemoryWatch.parse(SAMPLE);
        List<String> afterLeaving = MemoryWatch.retained(rows, false, true);
        assertEquals(2, afterLeaving.size());
        assertTrue(afterLeaving.get(0).contains("2 ClientLevel and 3 LocalPlayer"));
        List<String> inWorld = MemoryWatch.retained(rows, true, true);
        assertEquals(1, inWorld.size());
        assertTrue(inWorld.get(0).contains("an earlier world was kept"));
        assertEquals(0, MemoryWatch.retained(rows, false, false).size(), "a server has no client objects to judge");
    }

    @Test
    void censusTextHasTheNumbersThatMatter() {
        String text = MemoryWatch.format(MemoryWatch.parse(SAMPLE), "test", List.of("something is kept"));
        assertTrue(text.contains("ClientLevel=2"));
        assertTrue(text.contains("PROBLEM:"));
        assertTrue(text.contains("Biggest modules"));
        assertTrue(text.contains("examplemod"));
    }

    @Test
    void theJvmGivesItsOwnHistogram() throws Exception {
        List<MemoryWatch.Row> rows = MemoryWatch.parse(MemoryWatch.histogram());
        assertTrue(MemoryWatch.count(rows, "java.lang.String") > 0);
        assertTrue(rows.stream().anyMatch(r -> r.module().equals("java.base")));
    }
}
