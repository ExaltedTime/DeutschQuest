package dev.deutschquest.rogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The rules of this version that need no running game: the test-world rule, the vanilla mission table, the threat table, the handbook blocker, the captions, the wolves. */
class RogueRulesTest {
    // ------------------------------------------------------------------ test mode

    @Test
    void testModeBelongsToWorldsMadeInCreative() {
        assertEquals(1, TestMode.decide(0, true, null), "a new world in creative is a test world");
        assertEquals(2, TestMode.decide(0, false, null), "a new world in survival is not");
        assertEquals(2, TestMode.decide(0, false, ""), "an empty developer switch does nothing");
    }

    @Test
    void theDecisionIsMadeOnceAndKept() {
        assertEquals(1, TestMode.decide(1, false, null), "a test world stays one when the game mode is changed later");
        assertEquals(2, TestMode.decide(2, true, null), "a survival world cannot be turned into a test world by switching to creative");
    }

    @Test
    void theDeveloperSwitchWins() {
        assertEquals(1, TestMode.decide(2, false, "on"));
        assertEquals(2, TestMode.decide(1, true, "off"));
        assertEquals(1, TestMode.decide(0, false, "ON"));
    }

    // ------------------------------------------------------------------ vanilla missions

    @Test
    void everyVanillaStructureIsListedOnce() {
        assertEquals(33, Vanilla.ALL.size(), "1.20.1 has 33 structures");
        Set<String> ids = new HashSet<>();
        for (Vanilla.Site s : Vanilla.ALL) {
            assertTrue(s.id().startsWith("minecraft:"), s.id());
            assertTrue(ids.add(s.id()), "duplicate " + s.id());
            assertTrue(s.tier() >= 1 && s.tier() <= 4, s.id() + " tier " + s.tier());
            assertFalse(s.title().isBlank(), s.id());
            assertTrue(s.dossier().startsWith("minecraft:"), s.id());
        }
    }

    @Test
    void everyDangerTierHasMissions() {
        for (int t = 1; t <= 4; t++) {
            final int tier = t;
            assertTrue(Vanilla.ALL.stream().anyMatch(s -> s.tier() == tier), "tier " + t);
        }
    }

    @Test
    void variantsShareTheirStoryEntry() {
        assertEquals("minecraft:ruined_portal", Vanilla.dossier("minecraft:ruined_portal_swamp"));
        assertEquals("minecraft:mineshaft", Vanilla.dossier("minecraft:mineshaft_mesa"));
        assertEquals("minecraft:shipwreck", Vanilla.dossier("minecraft:shipwreck_beached"));
        assertEquals("minecraft:ancient_city", Vanilla.dossier("minecraft:ancient_city"));
    }

    @Test
    void netherAndEndStructuresAreMarked() {
        assertEquals(Vanilla.Realm.NETHER, Vanilla.byId("minecraft:fortress").realm());
        assertEquals(Vanilla.Realm.NETHER, Vanilla.byId("minecraft:bastion_remnant").realm());
        assertEquals(Vanilla.Realm.END, Vanilla.byId("minecraft:end_city").realm());
        assertEquals(Vanilla.Realm.OVERWORLD, Vanilla.byId("minecraft:village_plains").realm());
        assertNull(Vanilla.byId("somemod:something"));
    }

    // ------------------------------------------------------------------ what lurks in a mission

    @Test
    void everyStructureHasItsDangerInTheTable() {
        for (Vanilla.Site s : Vanilla.ALL) {
            Threats.Plan plan = Threats.defaults().get(s.id());
            assertNotNull(plan, "the threat table lacks " + s.id());
            assertFalse(plan.guards().isEmpty(), s.id() + " has guards");
        }
    }

    @Test
    void theTableOnlyNamesRealisticCreaturesAndEffects() {
        for (var e : Threats.defaults().entrySet()) {
            for (Threats.Guard g : e.getValue().guards()) {
                assertTrue(g.type().startsWith("minecraft:"), e.getKey() + ": " + g.type());
                assertTrue(g.count() >= 0 && g.count() <= 12, e.getKey() + ": " + g.count());
                assertTrue(g.health() > 0 && g.damage() > 0, e.getKey());
                for (String fx : g.effects()) {
                    assertNotNull(Threats.effectLevel(fx), e.getKey() + ": " + fx);
                    assertTrue(Threats.effectId(fx).startsWith("minecraft:"), e.getKey() + ": " + fx);
                }
            }
            if (!e.getValue().hunt().isEmpty()) {
                assertTrue(e.getValue().hunt().startsWith("minecraft:"), e.getKey());
            }
        }
    }

    @Test
    void effectsAreWrittenWithAnOptionalLevel() {
        assertEquals(0, Threats.effectLevel("minecraft:speed")[0]);
        assertEquals(2, Threats.effectLevel("minecraft:speed:2")[0]);
        assertNull(Threats.effectLevel("minecraft:speed:fast"));
        assertEquals("minecraft:speed", Threats.effectId("minecraft:speed:2"));
        assertEquals("minecraft:speed", Threats.effectId("minecraft:speed"));
    }

    @Test
    void theFileRoundTripsAndCanBeEdited() {
        String json = Threats.toJson(Threats.defaults());
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        Map<String, Threats.Plan> back = Threats.merge(Map.of(), root);
        assertEquals(Threats.defaults().size(), back.size());
        for (var e : Threats.defaults().entrySet()) {
            assertEquals(e.getValue(), back.get(e.getKey()), e.getKey());
        }
        // an edited file: one structure given a different guard, the rest left as they are
        JsonObject edited = JsonParser.parseString("{\"minecraft:igloo\":{\"guards\":[{\"type\":\"minecraft:stray\",\"count\":7,\"effects\":[\"minecraft:slowness:1\"]}]}}").getAsJsonObject();
        Map<String, Threats.Plan> merged = Threats.merge(Threats.defaults(), edited);
        List<Threats.Guard> igloo = merged.get("minecraft:igloo").guards();
        assertEquals(1, igloo.size());
        assertEquals("minecraft:stray", igloo.get(0).type());
        assertEquals(7, igloo.get(0).count());
        assertEquals(1.0, igloo.get(0).health(), "a field that is not written keeps its neutral value");
        assertEquals(List.of("minecraft:slowness:1"), igloo.get(0).effects());
        assertEquals(Threats.defaults().get("minecraft:trail_ruins"), merged.get("minecraft:trail_ruins"), "other structures keep their danger");
        assertEquals(Threats.defaults().get("minecraft:igloo").hunt(), merged.get("minecraft:igloo").hunt(), "an unwritten hunt target stays");
    }

    @Test
    void theToolkitFieldsSurviveTheFile() {
        String text = "{\"minecraft:igloo\":{\"guards\":[{\"type\":\"minecraft:zombie\",\"count\":2,\"health\":2.5,\"damage\":1.5,\"effects\":[\"minecraft:speed:1:600\"],"
                + "\"attributes\":[{\"attribute\":\"minecraft:generic.movement_speed\",\"mul\":1.3},{\"attribute\":\"minecraft:generic.armor\",\"add\":6},{\"attribute\":\"minecraft:generic.follow_range\",\"set\":48}],"
                + "\"equipment\":{\"mainhand\":\"minecraft:iron_sword{Damage:5}\",\"head\":\"minecraft:iron_helmet\"},\"nbt\":\"{CanPickUpLoot:0b}\",\"name\":\"Wächter\",\"drops\":\"none\","
                + "\"loot\":[{\"item\":\"minecraft:emerald\",\"min\":1,\"max\":3,\"chance\":0.5}],"
                + "\"abilities\":[{\"kind\":\"summon\",\"type\":\"minecraft:silverfish\",\"count\":2,\"every\":300,\"max\":5,\"effects\":[\"minecraft:speed\"]},{\"kind\":\"aura\",\"radius\":6,\"effects\":[\"minecraft:darkness:0:100\"]}]}],"
                + "\"wild\":[{\"type\":\"minecraft:pillager\",\"count\":3,\"groups\":2,\"from\":40,\"to\":80,\"abilities\":[{\"kind\":\"alert\",\"radius\":30}]}]}}";
        Map<String, Threats.Plan> merged = Threats.merge(Threats.defaults(), JsonParser.parseString(text).getAsJsonObject());
        Threats.Guard z = merged.get("minecraft:igloo").guards().get(0);
        assertEquals(2.5, z.health());
        assertEquals(List.of(new Threats.Attr("minecraft:generic.movement_speed", "mul", 1.3), new Threats.Attr("minecraft:generic.armor", "add", 6), new Threats.Attr("minecraft:generic.follow_range", "set", 48)), z.attributes());
        assertEquals("minecraft:iron_sword{Damage:5}", z.equipment().get("mainhand"));
        assertEquals("{CanPickUpLoot:0b}", z.nbt());
        assertEquals("Wächter", z.name());
        assertEquals("none", z.drops());
        assertEquals(new Threats.Loot("minecraft:emerald", 1, 3, 0.5), z.loot().get(0));
        assertEquals(2, z.abilities().size());
        assertEquals("summon", z.abilities().get(0).kind());
        assertEquals("minecraft:silverfish", z.abilities().get(0).str("type", ""));
        assertEquals(5, z.abilities().get(0).integer("max", 3));
        assertEquals(300, z.abilities().get(0).integer("every", 200));
        assertEquals(List.of("minecraft:speed"), z.abilities().get(0).strings("effects"));
        assertEquals(1, merged.get("minecraft:igloo").wild().size());
        Threats.Wild w = merged.get("minecraft:igloo").wild().get(0);
        assertEquals(3, w.mob().count());
        assertEquals(2, w.groups());
        assertEquals(40, w.from());
        assertEquals(80, w.to());
        assertEquals("alert", w.mob().abilities().get(0).kind());
        // and what was read is written out the same way
        Map<String, Threats.Plan> again = Threats.merge(Map.of(), JsonParser.parseString(Threats.toJson(merged)).getAsJsonObject());
        assertEquals(merged.get("minecraft:igloo"), again.get("minecraft:igloo"));
        // a wild group that the file leaves out of a structure keeps the default's
        assertEquals(Threats.defaults().get("minecraft:desert_pyramid").wild(), merged.get("minecraft:desert_pyramid").wild());
    }

    @Test
    void theDefaultsUseTheToolkitCorrectly() {
        int abilities = 0;
        for (var e : Threats.defaults().entrySet()) {
            List<Threats.Guard> all = new java.util.ArrayList<>(e.getValue().guards());
            for (Threats.Wild w : e.getValue().wild()) {
                all.add(w.mob());
                assertTrue(w.groups() >= 1 && w.groups() <= 4, e.getKey());
                assertTrue(w.from() >= 20 && w.from() <= w.to() && w.to() <= 140, e.getKey() + ": " + w.from() + ".." + w.to());
                assertTrue(w.mob().count() >= 1 && w.mob().count() <= 6, e.getKey());
            }
            for (Threats.Guard g : all) {
                for (String slot : g.equipment().keySet()) {
                    assertTrue(Threats.SLOTS.contains(slot), e.getKey() + ": " + slot);
                }
                for (Threats.Attr a : g.attributes()) {
                    assertTrue(a.attribute().startsWith("minecraft:generic.") && Set.of("mul", "add", "set").contains(a.op()), e.getKey() + ": " + a);
                }
                assertTrue(Set.of("vanilla", "none").contains(g.drops()), e.getKey());
                for (Threats.Ability a : g.abilities()) {
                    abilities++;
                    assertTrue(Threats.KINDS.contains(a.kind()), e.getKey() + ": " + a.kind());
                    for (String fx : a.strings("effects")) {
                        assertNotNull(Threats.parseFx(fx), e.getKey() + ": " + fx);
                    }
                    if (a.kind().equals("summon")) {
                        assertTrue(a.str("type", "").startsWith("minecraft:"), e.getKey());
                        assertTrue(a.integer("max", 3) >= 1 && a.integer("max", 3) <= 8 && a.integer("count", 1) <= 4, e.getKey());
                        assertTrue(a.integer("every", 200) >= 100, e.getKey() + ": a summoner that is too fast");
                    }
                    if (a.args().has("radius")) {
                        assertTrue(a.integer("radius", 0) >= 4 && a.integer("radius", 0) <= 48, e.getKey());
                    }
                }
            }
        }
        assertTrue(abilities >= 10, "the defaults show what the toolkit does (" + abilities + ")");
    }

    @Test
    void effectsCanSayHowLong() {
        Threats.Fx f = Threats.parseFx("minecraft:slowness:1:200");
        assertEquals(new Threats.Fx("minecraft:slowness", 1, 200), f);
        assertEquals(new Threats.Fx("minecraft:speed", 0, -1), Threats.parseFx("minecraft:speed"));
        assertNull(Threats.parseFx("minecraft:speed:1:soon"));
        assertNull(Threats.parseFx("a:b:1:2:3"));
    }

    @Test
    void aValueOfTheWrongKindIsTakenAsNotSaid() {
        Threats.Ability a = new Threats.Ability("summon", JsonParser.parseString("{\"max\":\"many\",\"every\":[1],\"range\":{},\"effects\":[{}],\"type\":\"minecraft:silverfish\"}").getAsJsonObject());
        assertEquals(3, a.integer("max", 3));
        assertEquals(200, a.integer("every", 200));
        assertEquals(24.0, a.num("range", 24.0));
        assertTrue(a.strings("effects").isEmpty());
        assertEquals("minecraft:silverfish", a.str("type", ""));
        assertEquals("none", a.str("drops", "none"));
    }

    @Test
    void anOldFileIsToldFromANewOne() {
        assertEquals(1, Threats.versionOf(JsonParser.parseString("{\"minecraft:igloo\":{}}").getAsJsonObject()));
        assertEquals(Threats.VERSION, Threats.versionOf(JsonParser.parseString(Threats.toJson(Threats.defaults())).getAsJsonObject()));
        assertEquals(1, Threats.versionOf(null));
        // the version entry is not a structure
        assertEquals(Threats.defaults().size(), Threats.merge(Threats.defaults(), JsonParser.parseString("{\"_version\":2}").getAsJsonObject()).size());
    }

    @Test
    void netherAndEndStructuresAreGuardedByTheirOwnKind() {
        Set<String> nether = Set.of("minecraft:fortress", "minecraft:bastion_remnant", "minecraft:nether_fossil", "minecraft:ruined_portal_nether");
        for (Vanilla.Site s : Vanilla.ALL) {
            Vanilla.Realm want = nether.contains(s.id()) ? Vanilla.Realm.NETHER : s.id().equals("minecraft:end_city") ? Vanilla.Realm.END : Vanilla.Realm.OVERWORLD;
            assertEquals(want, s.realm(), s.id());
        }
    }

    @Test
    void nothingToMergeKeepsTheDefaults() {
        assertEquals(Threats.defaults(), Threats.merge(Threats.defaults(), null));
    }

    // ------------------------------------------------------------------ handbooks

    @Test
    void otherModsHandbooksAreRecognised() {
        assertTrue(Gifts.isHandbook("patchouli:guide_book"), "Terramity's and Iron's Spells' book is a Patchouli book");
        assertTrue(Gifts.isHandbook("netherman:azazel_guide_book"));
        assertTrue(Gifts.isHandbook("hexerei:book_of_shadows"));
        assertTrue(Gifts.isHandbook("somemod:handbook"));
        assertTrue(Gifts.isHandbook("somemod:MyGuidebook".toLowerCase()));
        assertTrue(Gifts.isHandbook("somemod:starter_book"));
    }

    @Test
    void ordinaryItemsAreNotTouched() {
        assertFalse(Gifts.isHandbook("minecraft:book"));
        assertFalse(Gifts.isHandbook("minecraft:writable_book"));
        assertFalse(Gifts.isHandbook("minecraft:enchanted_book"));
        assertFalse(Gifts.isHandbook("minecraft:knowledge_book"));
        assertFalse(Gifts.isHandbook("deutschquest:wissen"));
        assertFalse(Gifts.isHandbook(null));
    }

    // ------------------------------------------------------------------ the border

    private static net.minecraft.world.level.border.WorldBorder border() {
        var wb = new net.minecraft.world.level.border.WorldBorder();
        wb.setCenter(10, -20);
        wb.setSize(128); // x from -54 to 74, z from -84 to 44
        return wb;
    }

    @Test
    void whoRestsAtTheWallIsLeftAlone() {
        var wb = border();
        assertNull(Wall.inside(wb, 74 - 0.3, 0), "vanilla's own collision leaves a walker 0.3 inside");
        assertNull(Wall.inside(wb, 10, -20));
        assertNull(Wall.inside(wb, -54 + 0.3, 44 - 0.3));
    }

    @Test
    void whoIsCarriedPastTheWallIsPutBackInside() {
        var wb = border();
        double[] a = Wall.inside(wb, 74.2, 0);
        assertNotNull(a);
        assertEquals(74 - Wall.REST, a[0], 1e-9);
        assertEquals(0, a[1], 1e-9, "only the axis that was crossed changes");
        double[] b = Wall.inside(wb, -500, 500);
        assertNotNull(b);
        assertEquals(-54 + Wall.REST, b[0], 1e-9);
        assertEquals(44 - Wall.REST, b[1], 1e-9);
        assertNotNull(Wall.inside(wb, 74 - 0.01, 0), "right at the line counts as past it");
    }

    // ------------------------------------------------------------------ captions

    @Test
    void captionsShrinkOnlyWhenVeryClose() {
        assertEquals(1f, Labels.factor(40), 1e-6);
        assertEquals(1f, Labels.factor(8), 1e-6);
        assertEquals(1f, Labels.factor(5), 1e-6, "from five blocks on they keep their size");
        assertEquals(Labels.SMALLEST, Labels.factor(2), 1e-6);
        assertEquals(Labels.SMALLEST, Labels.factor(0), 1e-6);
        float mid = Labels.factor(3.5);
        assertTrue(mid > Labels.SMALLEST && mid < 1f, "in between they are in between: " + mid);
        assertTrue(Labels.factor(3) < Labels.factor(4), "the closer, the smaller");
    }

    // ------------------------------------------------------------------ wolves

    @Test
    void wolvesComeWithTheThirdTier() {
        assertEquals(0, Companions.cap(1));
        assertEquals(0, Companions.cap(2));
        assertEquals(1, Companions.cap(3));
        assertEquals(2, Companions.cap(4));
        assertEquals(3, Companions.cap(5));
        assertTrue(Companions.price(1) > Companions.price(0), "each further wolf costs more");
        assertTrue(Companions.health(5) > Companions.health(3) && Companions.health(3) >= 20, "they get stronger with the camp");
    }
}
