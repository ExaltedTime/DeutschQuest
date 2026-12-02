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
    }

    @Test
    void everyRoleIsComplete() {
        assertFalse(Inhabitants.roles().isEmpty());
        for (var r : Inhabitants.roles()) {
            assertFalse(r.names().isEmpty(), r.id());
            assertTrue(r.greetings().size() >= 3, r.id());
            assertTrue(r.structure().startsWith("deutschquest:"), r.id());
            assertFalse(r.offers().isEmpty(), r.id() + " offers nothing");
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
        for (String s : new String[] {"deutschquest:lesehalle", "deutschquest:wortturm", "deutschquest:brunnen"}) {
            assertFalse(Inhabitants.rolesFor(s).isEmpty(), s);
        }
    }

    @Test
    void placesAreNamedForTheMenu() {
        assertEquals("Turmwächter im Wortturm", Inhabitants.offeredBy("funkspruch"));
        assertNull(Inhabitants.offeredBy("lagerbericht"));
    }
}
