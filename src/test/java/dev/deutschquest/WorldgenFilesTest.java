package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** Every site of the Akademie needs its whole set of worldgen files: structure, set, pool with six layouts, biome tag, loot table and the layouts themselves. */
class WorldgenFilesTest {
    private static String res(String path) throws Exception {
        try (var in = WorldgenFilesTest.class.getResourceAsStream("/data/deutschquest/" + path)) {
            assertNotNull(in, "missing resource " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everySiteHasItsWorldgenFiles() throws Exception {
        try (var in = WorldgenFilesTest.class.getResourceAsStream("/data/deutschquest/deutschquest/foci.json")) {
            Foci.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals(9, Foci.all().size());
        java.util.Set<Integer> salts = new java.util.HashSet<>();
        for (var f : Foci.all()) {
            String name = f.structure().substring("deutschquest:".length());
            var structure = JsonParser.parseString(res("worldgen/structure/" + name + ".json")).getAsJsonObject();
            assertEquals("deutschquest:dry_jigsaw", structure.get("type").getAsString(), name);
            assertEquals("deutschquest:" + name, structure.getAsJsonObject("jigsaw").get("start_pool").getAsString(), name);
            var set = JsonParser.parseString(res("worldgen/structure_set/" + name + ".json")).getAsJsonObject();
            assertTrue(salts.add(set.getAsJsonObject("placement").get("salt").getAsInt()), name + " shares a salt");
            var pool = JsonParser.parseString(res("worldgen/template_pool/" + name + ".json")).getAsJsonObject();
            assertEquals(6, pool.getAsJsonArray("elements").size(), name + " layouts");
            for (var el : pool.getAsJsonArray("elements")) {
                String loc = el.getAsJsonObject().getAsJsonObject("element").get("location").getAsString().substring("deutschquest:".length());
                assertNotNull(WorldgenFilesTest.class.getResourceAsStream("/data/deutschquest/structures/" + loc + ".nbt"), "layout " + loc);
            }
            assertTrue(res("tags/worldgen/biome/has_" + name + ".json").contains("values"), name);
            if (!name.equals("brunnen")) { // the fountain has no chest
                assertTrue(res("loot_tables/chests/" + name + ".json").contains("pools"), name);
            }
        }
    }
}
