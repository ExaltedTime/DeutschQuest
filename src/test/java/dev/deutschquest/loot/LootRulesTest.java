package dev.deutschquest.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** The pure parts of the loot nerf: parsing, which tables a rule names, and the arithmetic on one stack. A full loot roll needs a running game and is not covered here. */
class LootRulesTest {
    private static LootRules.Parsed parse(String json) {
        return LootRules.parse("test:file", JsonParser.parseString(json));
    }

    private static LootRules.Rule only(String json) {
        LootRules.Parsed p = parse(json);
        assertEquals(List.of(), p.problems());
        assertEquals(1, p.set().rules().size());
        return p.set().rules().get(0);
    }

    @Test
    void aSimpleRuleIsRead() {
        var r = only("{\"rules\":[{\"tables\":[\"minecraft:chests/desert_pyramid\",\"chests/ruined_portal\"],\"multiply\":0.7}]}");
        assertEquals(Set.of("minecraft:chests/desert_pyramid", "minecraft:chests/ruined_portal"), r.tables());
        assertEquals(0.7, r.multiply(), 1e-9);
        assertEquals(0.0, r.dropChance(), 1e-9);
        assertTrue(r.items().isAll());
    }

    @Test
    void itemFiltersAreSplitIntoIdsTagsAndMods() {
        var r = only("{\"rules\":[{\"tables\":[\"a:b\"],\"items\":[\"minecraft:diamond\",\"#forge:ingots\",\"@iceandfire\"],\"dropChance\":0.25}]}");
        assertEquals(Set.of("minecraft:diamond"), r.items().ids());
        assertEquals(Set.of("forge:ingots"), r.items().tags());
        assertEquals(Set.of("iceandfire"), r.items().mods());
        assertTrue(r.items().matches("minecraft:diamond", t -> false));
        assertTrue(r.items().matches("iceandfire:dragon_scale", t -> false));
        assertTrue(r.items().matches("minecraft:iron_ingot", t -> t.equals("forge:ingots")));
        assertFalse(r.items().matches("minecraft:apple", t -> false));
    }

    @Test
    void exactIdsMatchOnlyThatTable() {
        var r = only("{\"rules\":[{\"tables\":[\"minecraft:chests/desert_pyramid\"],\"multiply\":0.5}]}");
        assertTrue(r.appliesTo("minecraft:chests/desert_pyramid"));
        assertFalse(r.appliesTo("minecraft:chests/desert_pyramid_extra"));
        assertFalse(r.appliesTo("minecraft:chests/simple_dungeon"));
        assertFalse(r.appliesTo("other:chests/desert_pyramid"));
    }

    @Test
    void aRegexMustMatchTheWholeId() {
        var r = only("{\"rules\":[{\"tableRegex\":\"minecraft:chests/(desert|jungle)_.*\",\"multiply\":0.5}]}");
        assertTrue(r.appliesTo("minecraft:chests/desert_pyramid"));
        assertTrue(r.appliesTo("minecraft:chests/jungle_temple_dispenser"));
        assertFalse(r.appliesTo("minecraft:chests/simple_dungeon"));
        assertFalse(r.appliesTo("x:minecraft:chests/desert_pyramid"));
        var r2 = only("{\"rules\":[{\"tableRegex\":\"chests/desert\",\"multiply\":0.5}]}");
        assertFalse(r2.appliesTo("minecraft:chests/desert_pyramid"), "a partial match is not a match");
    }

    @Test
    void tablesAndRegexAreAUnion() {
        var r = only("{\"rules\":[{\"tables\":[\"a:one\"],\"tableRegex\":\"b:.*\",\"multiply\":0.5}]}");
        assertTrue(r.appliesTo("a:one"));
        assertTrue(r.appliesTo("b:two"));
        assertFalse(r.appliesTo("a:two"));
    }

    @Test
    void badRulesAreIgnoredAndTheGoodOnesKept() {
        var p = parse("{\"rules\":["
                + "{\"tables\":[\"Bad Id!\"],\"multiply\":0.5},"
                + "{\"tableRegex\":\"(unclosed\",\"multiply\":0.5},"
                + "{\"multiply\":0.5},"
                + "{\"tables\":[\"a:b\"],\"multiply\":-1},"
                + "{\"tables\":[\"a:b\"],\"multiply\":99},"
                + "{\"tables\":[\"a:b\"],\"dropChance\":1.5},"
                + "{\"tables\":[\"a:b\"]},"
                + "{\"tables\":[\"a:b\"],\"items\":[\"#Bad Tag\"],\"multiply\":0.5},"
                + "{\"tables\":[\"a:b\"],\"multiply\":\"lots\"},"
                + "{\"tables\":\"a:b\",\"multiply\":0.5},"
                + "\"just a string\","
                + "{\"tables\":[\"a:good\"],\"multiply\":0.5}]}");
        assertEquals(1, p.set().rules().size());
        assertTrue(p.set().rules().get(0).appliesTo("a:good"));
        assertEquals(11, p.problems().size(), p.problems().toString());
    }

    @Test
    void aMalformedFileGivesAnEmptySetAndNeverThrows() {
        for (String json : List.of("[]", "\"x\"", "42", "null", "{}", "{\"rules\":5}", "{\"rules\":{}}")) {
            var p = parse(json);
            assertTrue(p.set().rules().isEmpty(), json);
            assertFalse(p.problems().isEmpty(), json);
        }
        var p = LootRules.parse("x", null);
        assertTrue(p.set().rules().isEmpty());
        assertFalse(p.problems().isEmpty());
    }

    @Test
    void thePlaceholderFlagIsRead() {
        assertTrue(parse("{\"placeholder\":true,\"rules\":[]}").set().placeholder());
        assertFalse(parse("{\"rules\":[]}").set().placeholder());
        assertFalse(parse("{\"placeholder\":\"maybe\",\"rules\":[]}").set().placeholder());
    }

    @Test
    void scalingRoundsAndKeepsAtLeastOne() {
        assertEquals(7, LootRules.scale(10, 0.7, 64));
        assertEquals(1, LootRules.scale(1, 0.7, 64)); // 0.7 rounds to 1
        assertEquals(1, LootRules.scale(1, 0.3, 64)); // would round to 0, kept at 1
        assertEquals(1, LootRules.scale(2, 0.1, 64));
        assertEquals(3, LootRules.scale(5, 0.5, 64)); // 2.5 rounds up
        assertEquals(0, LootRules.scale(5, 0.0, 64)); // factor 0 removes
        assertEquals(64, LootRules.scale(40, 3.0, 64)); // capped at the stack size
        assertEquals(1, LootRules.scale(1, 1.6, 1)); // an item that does not stack stays one
    }

    @Test
    void applyDropsByChanceThenScalesAndSkipsOtherItems() {
        var r = only("{\"rules\":[{\"tables\":[\"a:b\"],\"items\":[\"minecraft:gold_ingot\"],\"multiply\":0.5,\"dropChance\":0.3}]}");
        // roll 0.1 < 0.3: dropped
        assertEquals(0, LootRules.apply(r, "minecraft:gold_ingot", t -> false, 8, 64, () -> 0.1));
        // roll 0.9: kept and halved
        assertEquals(4, LootRules.apply(r, "minecraft:gold_ingot", t -> false, 8, 64, () -> 0.9));
        // another item: untouched and the dice are not even rolled
        assertEquals(8, LootRules.apply(r, "minecraft:iron_ingot", t -> false, 8, 64, () -> {
            throw new AssertionError("rolled for an item the rule does not touch");
        }));
        // an empty stack stays empty
        assertEquals(0, LootRules.apply(r, "minecraft:gold_ingot", t -> false, 0, 64, () -> 0.9));
    }

    @Test
    void aRuleWithoutDropChanceDoesNotRoll() {
        var r = only("{\"rules\":[{\"tables\":[\"a:b\"],\"multiply\":0.5}]}");
        assertEquals(5, LootRules.apply(r, "minecraft:apple", t -> false, 10, 64, () -> {
            throw new AssertionError("rolled without a drop chance");
        }));
    }

    @Test
    void theShippedRuleSetIsSoundAndTouchesOnlyTheTwoTables() throws Exception {
        try (var in = LootRulesTest.class.getResourceAsStream("/data/deutschquest/loot_nerf/structure_chests.json")) {
            assertNotNull(in);
            var p = LootRules.parse("deutschquest:structure_chests", JsonParser.parseReader(new InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)));
            assertEquals(List.of(), p.problems());
            assertTrue(p.set().placeholder(), "the amounts are placeholders and the file must say so");
            var rules = p.set().rules();
            assertEquals(1, rules.size());
            assertTrue(rules.get(0).appliesTo("minecraft:chests/desert_pyramid"));
            assertTrue(rules.get(0).appliesTo("minecraft:chests/ruined_portal"));
            for (String other : List.of("minecraft:chests/simple_dungeon", "minecraft:chests/jungle_temple", "minecraft:chests/igloo_chest", "minecraft:chests/ruined_portal_x",
                    "minecraft:gameplay/piglin_bartering", "minecraft:entities/zombie", "minecraft:blocks/stone")) {
                assertFalse(rules.get(0).appliesTo(other), other);
            }
        }
    }

    @Test
    void theModifierIsRegisteredWithForge() throws Exception {
        String t = new String(LootRulesTest.class.getResourceAsStream("/data/forge/loot_modifiers/global_loot_modifiers.json").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(t.contains("deutschquest:piglin_barter") && t.contains("deutschquest:loot_nerf"));
        String m = new String(LootRulesTest.class.getResourceAsStream("/data/deutschquest/loot_modifiers/loot_nerf.json").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(m.contains("\"type\": \"deutschquest:loot_nerf\""));
    }
}
