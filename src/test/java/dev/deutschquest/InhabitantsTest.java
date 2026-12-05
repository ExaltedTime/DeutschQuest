package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import dev.deutschquest.scenario.Scenario;

/** The data that puts people and scenarios into the world must be consistent: every offered scenario exists and every scenario can be reached. */
class InhabitantsTest {
    static final Set<String> SCENARIO_IDS = new HashSet<>();

    @BeforeAll
    static void load() throws Exception {
        for (String f : ScenarioService.FILES) {
            try (var in = InhabitantsTest.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/" + f + ".json")) {
                SCENARIO_IDS.add(Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).id);
            }
        }
        try (var in = InhabitantsTest.class.getResourceAsStream("/data/deutschquest/deutschquest/inhabitants.json")) {
            Inhabitants.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        try (var in = InhabitantsTest.class.getResourceAsStream("/data/deutschquest/deutschquest/foci.json")) {
            Foci.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void everySiteHasOneFocusScenarioAndTopicsThatExist() {
        Set<String> structures = new HashSet<>();
        Set<String> scenarios = new HashSet<>();
        for (var f : Foci.all()) {
            assertTrue(structures.add(f.structure()), "two foci for " + f.structure());
            assertTrue(scenarios.add(f.scenario()), "two foci for scenario " + f.scenario());
            assertTrue(SCENARIO_IDS.contains(f.scenario()), f.id() + " names unknown scenario " + f.scenario());
            assertFalse(f.topics().isEmpty(), f.id());
            for (String t : f.topics()) {
                assertTrue(Grammar.TOPICS.containsKey(t), f.id() + " unknown topic " + t);
            }
            assertTrue(f.tip().length() > 60 && f.tipEN().length() > 60, f.id() + " tip too short");
        }
        assertEquals(SCENARIO_IDS, scenarios, "every scenario belongs to exactly one site");
    }

    @Test
    void aFocusCategorySelectsOnlyItsOwnTopics() {
        Grammar.ensureLoaded();
        for (var f : Foci.all()) {
            String cat = Foci.category(f);
            assertTrue(Catalog.validCategory(cat), cat);
            long hits = Catalog.all().stream().filter(it -> Catalog.matches(it, cat)).count();
            assertEquals(Foci.items(f).size(), hits, cat);
        }
        assertFalse(Catalog.validCategory("focus:gibtesnicht"));
    }

    @Test
    void everyFocusHasEnoughExercises() {
        Grammar.ensureLoaded();
        for (var f : Foci.all()) {
            assertTrue(Foci.items(f).size() >= 30, f.id() + " has only " + Foci.items(f).size() + " exercises");
        }
    }

    @Test
    void everyRoleIsComplete() {
        assertFalse(Inhabitants.roles().isEmpty());
        for (var r : Inhabitants.roles()) {
            assertFalse(r.names().isEmpty(), r.id());
            assertTrue(r.greetings().size() >= 3, r.id());
            assertTrue(r.structure().startsWith("deutschquest:"), r.id());
        }
    }

    @Test
    void everyOfferedScenarioExists() {
        for (var r : Inhabitants.roles()) {
            for (String id : r.offers().keySet()) {
                assertTrue(SCENARIO_IDS.contains(id), r.id() + " offers unknown scenario " + id);
            }
        }
    }

    @Test
    void everyScenarioCanBeReachedInTheWorld() {
        Set<String> offered = new HashSet<>();
        Inhabitants.roles().forEach(r -> offered.addAll(r.offers().keySet()));
        for (String id : SCENARIO_IDS) {
            if (!id.equals("lagerbericht")) { // the storage report starts at a container
                assertTrue(offered.contains(id), id + " is offered by nobody");
            }
        }
    }

    @Test
    void everyKindOfRuinHasPeople() {
        for (var f : Foci.all()) {
            assertFalse(Inhabitants.rolesFor(f.structure()).isEmpty(), f.structure());
        }
    }

    @Test
    void placesAreNamedForTheMenu() {
        assertEquals("Turmwächter im Wortturm", Inhabitants.offeredBy("funkspruch"));
        assertNull(Inhabitants.offeredBy("lagerbericht"));
    }
}
