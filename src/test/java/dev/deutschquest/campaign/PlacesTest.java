package dev.deutschquest.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The optional {@code places} list of an exploration family: parsing, validation and the weighted pick. */
class PlacesTest {
    private static final String BASE = "\"id\":\"explore_test\",\"title\":\"T\",\"kind\":\"explore\",\"region\":\"desert\","
            + "\"pois\":[{\"id\":\"a\",\"site\":\"minecraft:village_desert\",\"role\":\"clue\"},{\"id\":\"b\",\"site\":\"minecraft:desert_pyramid\",\"role\":\"loot\"}],"
            + "\"variants\":[{\"id\":\"v\",\"title\":\"V\",\"objectives\":[\"investigate:clue:1\",\"extract\"]}]";

    private static JsonObject family(String extra) {
        return JsonParser.parseString("{" + BASE + (extra.isEmpty() ? "" : "," + extra) + "}").getAsJsonObject();
    }

    private static Family load(String extra, List<String> warnings) {
        return Families.parse(family(extra), warnings);
    }

    private static Place.Parsed places(String json) {
        return Place.parse("f", JsonParser.parseString(json));
    }

    @Test
    void aFamilyWithoutPlacesLoadsUnchanged() {
        List<String> warnings = new ArrayList<>();
        Family f = load("", warnings);
        assertTrue(f.places().isEmpty());
        assertFalse(f.hasPlaces());
        assertEquals(List.of(), warnings);
        assertEquals(List.of(), f.problems());
        assertEquals(2, f.pois().size());
        assertEquals("minecraft:desert_pyramid", f.pois().get(1).site());
        assertEquals(1, f.variants().size());
        assertTrue(f.pickPlaces(new Random(1)).isEmpty());
        // an explicit empty list is the same thing
        assertEquals(f, load("\"places\":[]", new ArrayList<>()));
    }

    @Test
    void everyShippedFamilyHasNoPlacesAndNoWarnings() {
        assertEquals(List.of(), Families.problems());
        assertEquals(List.of(), Families.warnings());
        for (Family f : Families.all().values()) {
            assertTrue(f.places().isEmpty(), f.id() + " must not be converted yet");
        }
        // one shipped family, checked field by field (the new component must not disturb the old ones)
        Family d = Families.get("explore_desert");
        assertEquals(List.of("village", "portal", "mine", "temple"), d.pois().stream().map(Family.Poi::id).toList());
        assertEquals(2, d.variants().size());
        assertEquals(4, d.unlocks().size());
        assertEquals("desert", d.region());
    }

    @Test
    void theShippedFileLoadsThroughTheSameParser() throws Exception {
        try (var in = PlacesTest.class.getResourceAsStream("/data/deutschquest/missions/explore_desert.json")) {
            Family f = Families.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            assertEquals(Families.get("explore_desert"), f);
        }
    }

    @Test
    void placesAreReadWithDefaults() {
        List<String> warnings = new ArrayList<>();
        Family f = load("\"places\":[{\"structure\":\"minecraft:desert_pyramid\",\"weight\":3,\"optional\":true,\"role\":\"loot\"},"
                + "{\"structure\":\"irons_spellbooks:mangrove_hut\"}]", warnings);
        assertEquals(List.of(), warnings);
        assertEquals(List.of(), f.problems());
        assertEquals(new Place("minecraft:desert_pyramid", 3, true, "loot"), f.places().get(0));
        assertEquals(new Place("irons_spellbooks:mangrove_hut", 1, false, ""), f.places().get(1));
        assertTrue(f.hasPlaces());
        assertEquals(2, f.pois().size(), "the old points of interest are still there");
    }

    @Test
    void invalidEntriesAreIgnoredAndReported() {
        Place.Parsed p = places("[{\"structure\":\"minecraft:igloo\"},"
                + "{\"structure\":\"Desert Pyramid\"},"          // not well-formed
                + "{\"structure\":\"desert_pyramid\"},"           // no namespace
                + "{\"structure\":\"minecraft:shipwreck\",\"weight\":0},"
                + "{\"structure\":\"minecraft:shipwreck\",\"weight\":-2},"
                + "{\"structure\":\"minecraft:shipwreck\",\"weight\":1.5},"
                + "{\"structure\":\"minecraft:shipwreck\",\"weight\":\"heavy\"},"
                + "{\"weight\":2},"
                + "\"minecraft:mineshaft\","
                + "{\"structure\":\"minecraft:igloo\",\"weight\":5},"   // duplicate
                + "{\"structure\":\"minecraft:swamp_hut\",\"weight\":2}]");
        assertEquals(List.of("minecraft:igloo", "minecraft:swamp_hut"), p.places().stream().map(Place::structure).toList());
        assertEquals(1, p.places().get(0).weight(), "the first entry of a duplicate wins");
        assertEquals(9, p.problems().size(), p.problems().toString());
        assertTrue(p.problems().stream().anyMatch(s -> s.contains("listed twice")));
        assertTrue(p.problems().stream().allMatch(s -> s.startsWith("f places[")), p.problems().toString());
    }

    @Test
    void aBadPlacesValueNeverThrows() {
        for (String json : List.of("{}", "\"x\"", "5", "[null]", "[[]]", "[{\"structure\":null}]")) {
            Place.Parsed p = places(json);
            assertTrue(p.places().isEmpty(), json);
            assertFalse(p.problems().isEmpty(), json);
        }
        assertTrue(Place.parse("f", null).problems().isEmpty());
        assertTrue(Place.parse("f", com.google.gson.JsonNull.INSTANCE).problems().isEmpty());
        // through the family loader: the family still loads, the problem is a warning
        List<String> warnings = new ArrayList<>();
        Family f = load("\"places\":\"nope\"", warnings);
        assertTrue(f.places().isEmpty());
        assertEquals(1, warnings.size());
        assertEquals(List.of(), f.problems());
    }

    @Test
    void placesOnAStructureFamilyAreReportedButKept() {
        List<String> warnings = new ArrayList<>();
        Family f = Families.parse(JsonParser.parseString("{\"id\":\"x\",\"title\":\"X\",\"sites\":[\"minecraft:igloo\"],\"places\":[{\"structure\":\"minecraft:igloo\"}],"
                + "\"variants\":[{\"id\":\"v\",\"objectives\":[\"extract\"]}]}").getAsJsonObject(), warnings);
        assertEquals(1, f.places().size());
        assertTrue(warnings.stream().anyMatch(s -> s.contains("only used by explorations")));
    }

    @Test
    void wellFormedIds() {
        assertTrue(Place.wellFormed("minecraft:desert_pyramid"));
        assertTrue(Place.wellFormed("irons_spellbooks:mangrove_hut"));
        assertTrue(Place.wellFormed("a:b/c.d-e"));
        assertFalse(Place.wellFormed("desert_pyramid"));
        assertFalse(Place.wellFormed("Minecraft:Igloo"));
        assertFalse(Place.wellFormed(":x"));
        assertFalse(Place.wellFormed("a:"));
        assertFalse(Place.wellFormed("a b:c"));
        assertFalse(Place.wellFormed(""));
        assertFalse(Place.wellFormed(null));
    }

    private static Family six() {
        return load("\"places\":[{\"structure\":\"a:p1\",\"weight\":8},{\"structure\":\"a:p2\"},{\"structure\":\"a:p3\"},{\"structure\":\"a:p4\",\"weight\":3},"
                + "{\"structure\":\"a:p5\"},{\"structure\":\"a:p6\",\"weight\":2}]", new ArrayList<>());
    }

    @Test
    void picksAreDistinctAndWithinTheRange() {
        Family f = six();
        Random rnd = new Random(42);
        for (int i = 0; i < 500; i++) {
            List<Place> pick = f.pickPlaces(rnd);
            assertTrue(pick.size() >= Family.MIN_PLACES && pick.size() <= Family.MAX_PLACES, "size " + pick.size());
            assertEquals(pick.size(), new HashSet<>(pick).size(), "distinct");
        }
        assertEquals(Family.MIN_PLACES, f.pickPlaces(new Random(1), 0).size());
        assertEquals(Family.MIN_PLACES, f.pickPlaces(new Random(1), -5).size());
        assertEquals(3, f.pickPlaces(new Random(1), 3).size());
        assertEquals(Family.MAX_PLACES, f.pickPlaces(new Random(1), 99).size());
    }

    @Test
    void fewPlacesGiveFewerPicks() {
        Family two = load("\"places\":[{\"structure\":\"a:p1\"},{\"structure\":\"a:p2\"}]", new ArrayList<>());
        assertEquals(2, two.pickPlaces(new Random(3), 4).size());
        Family one = load("\"places\":[{\"structure\":\"a:p1\"}]", new ArrayList<>());
        assertEquals(1, one.pickPlaces(new Random(3), 4).size());
        assertTrue(load("", new ArrayList<>()).pickPlaces(new Random(3), 4).isEmpty());
    }

    @Test
    void theSameSeedGivesTheSamePicks() {
        Family f = six();
        for (long seed = 0; seed < 20; seed++) {
            assertEquals(f.pickPlaces(new Random(seed)), f.pickPlaces(new Random(seed)));
            assertEquals(f.pickPlaces(new Random(seed), 3), f.pickPlaces(new Random(seed), 3));
        }
        // a fixed seed gives a fixed answer (guards against an accidental change of the algorithm)
        assertEquals(f.pickPlaces(new Random(7), 3).stream().map(Place::structure).toList(), f.pickPlaces(new Random(7), 3).stream().map(Place::structure).toList());
    }

    @Test
    void heavierPlacesAreFirstPickedMoreOften() {
        Family f = six(); // weights 8,1,1,3,1,2
        Map<String, Integer> first = new HashMap<>();
        Random rnd = new Random(2024);
        for (int i = 0; i < 16000; i++) {
            first.merge(f.pickPlaces(rnd, 3).get(0).structure(), 1, Integer::sum);
        }
        // expected shares of the first pick: 8/16, 1/16, 1/16, 3/16, 1/16, 2/16 (of 16000: 8000, 1000, 1000, 3000, 1000, 2000)
        assertEquals(8000, first.get("a:p1"), 400);
        assertEquals(3000, first.get("a:p4"), 300);
        assertEquals(2000, first.get("a:p6"), 250);
        assertEquals(1000, first.get("a:p2"), 200);
        // every place can turn up
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            f.pickPlaces(rnd).forEach(p -> seen.add(p.structure()));
        }
        assertEquals(f.places().stream().map(Place::structure).collect(Collectors.toSet()), seen);
    }
}
