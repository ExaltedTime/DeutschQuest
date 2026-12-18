package dev.deutschquest.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** The campaign of tiers 2 and 3: data is sound, and random play, however unlucky, always reaches the end of the vanilla campaign. */
class CampaignT23Test {

    @Test
    void theDataIsSound() {
        assertEquals(List.of(), Families.problems());
        for (String id : List.of("border_patrol", "convoy", "occupied_village", "fort_outpost", "mansion", "archaeology", "excavation", "explore_sea", "sunken_archives", "lost_fleet", "monument",
                "explore_portal", "explore_nether_crimson", "fortress", "bastion", "ancient_city", "stronghold", "end_city", "dragon", "wither", "anomaly_echo")) {
            assertNotNull(Families.get(id), id);
        }
        for (Family f : Families.all().values()) {
            assertTrue(f.reward().isEmpty() || Rewards.all().containsKey(f.reward()), f.id() + " reward profile " + f.reward());
        }
        assertTrue(Families.get("dragon").isBoss());
        assertEquals(List.of("nether_room"), Families.get("fortress").requires());
        assertEquals(List.of("end_room"), Families.get("dragon").requires());
    }

    private static boolean offered(CampaignState s, int tier, String flag) {
        for (Lead l : s.leads.values()) {
            if (l.isRecovery() || l.status == Lead.Status.VISITED || l.minTier > tier) {
                continue;
            }
            Family.Variant v = Families.get(l.family).variant(l.variant);
            if (v.grants().contains(flag) || v.grants().contains(flag + "_if_missing") || l.guarantees.stream().anyMatch(g -> g.startsWith(flag))) {
                return true;
            }
        }
        return false;
    }

    @Test
    void randomPlayAlwaysReachesTheEndOfTheVanillaCampaign() {
        for (int seed = 0; seed < 200; seed++) {
            Random rnd = new Random(seed);
            CampaignState s = new CampaignState();
            LeadGraph.begin(s, rnd);
            int tier = 1;
            boolean done = false;
            for (int step = 0; step < 600 && !done; step++) {
                List<Lead> open = s.available(tier);
                assertFalse(open.isEmpty(), "seed " + seed + " step " + step + " tier " + tier + ": nothing to follow");
                for (String flag : LeadGraph.missing(s, tier)) {
                    if (flag.equals(LeadGraph.MAJOR2)) {
                        Set<String> fams = new HashSet<>();
                        for (Lead l : s.leads.values()) {
                            if (!l.isRecovery() && l.status != Lead.Status.VISITED && l.minTier <= tier && !s.flags.contains("major:" + l.family) && offered(s, tier, "major")) {
                                fams.add(l.family);
                            }
                        }
                        assertTrue(LeadGraph.majors(s) + fams.size() >= 2 || offered(s, tier, "major"), "seed " + seed + " step " + step + ": not enough major operations");
                    } else {
                        assertTrue(offered(s, tier, flag), "seed " + seed + " step " + step + " tier " + tier + ": no route to " + flag);
                    }
                }
                Lead l = open.get(rnd.nextInt(open.size()));
                int roll = rnd.nextInt(100);
                LeadGraph.finish(s, l, roll < 60 ? LeadGraph.Outcome.SUCCESS : roll < 80 ? LeadGraph.Outcome.ABORT : LeadGraph.Outcome.DEATH, tier, step, rnd);
                // what the player builds in the camp
                if (tier == 1 && LeadGraph.gateOpen(s, 1)) {
                    tier = 2;
                    LeadGraph.ensureProgress(s, tier, rnd);
                }
                if (tier == 2) {
                    if (s.has(LeadGraph.PORTAL_COMPONENT)) {
                        s.flags.add(LeadGraph.NETHER_ROOM);
                    }
                    if (LeadGraph.gateOpen(s, 2) && s.has(LeadGraph.NETHER_ROOM)) {
                        tier = 3;
                        LeadGraph.ensureProgress(s, tier, rnd);
                    }
                }
                if (tier == 3) {
                    if (s.has(LeadGraph.PORTAL_ACCESS)) {
                        s.flags.add(LeadGraph.END_ROOM);
                    }
                    done = s.has(LeadGraph.COMPLETE);
                }
            }
            assertTrue(done, "seed " + seed + " never finished (tier " + tier + ", missing " + LeadGraph.missing(s, tier) + ")");
        }
    }

    @Test
    void aFailedDragonRunKeepsTheDragonOnOffer() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(8);
        s.started = true;
        s.flags.addAll(List.of(LeadGraph.CONTACT, LeadGraph.SECURITY, LeadGraph.BLUEPRINT, LeadGraph.NETHER_ROOM, LeadGraph.END_ROOM, LeadGraph.PORTAL_ACCESS));
        LeadGraph.ensureProgress(s, 3, rnd);
        Lead d = s.available(3).stream().filter(l -> l.family.equals("dragon")).findFirst().orElse(null);
        assertNotNull(d, "the Dragon is on offer once the End room stands");
        LeadGraph.finish(s, d, LeadGraph.Outcome.DEATH, 3, 1, rnd);
        assertTrue(s.available(3).stream().anyMatch(l -> l.family.equals("dragon")), "a new Dragon lead appears after a death");
    }

    @Test
    void theNetherNeedsItsRoom() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(2);
        Lead l = LeadGraph.create(s, Families.get("fortress"), Lead.Status.AVAILABLE, "", rnd);
        assertFalse(s.available(3).contains(l));
        s.flags.add(LeadGraph.NETHER_ROOM);
        assertTrue(s.available(3).contains(l));
    }

    @org.junit.jupiter.api.Test
    void placesAreParsed() {
        var o = Family.Obj.parse("recover:records:2@high");
        org.junit.jupiter.api.Assertions.assertEquals("high", o.where());
        org.junit.jupiter.api.Assertions.assertEquals("recover:records:2@high", o.toString());
        org.junit.jupiter.api.Assertions.assertEquals("", Family.Obj.parse("recover:x:1").where());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> Family.Obj.parse("recover:x:1@nowhere"));
    }

    @org.junit.jupiter.api.Test
    void barterRespectsFlagsAndChance() throws Exception {
        try (var in = Barter.class.getResourceAsStream("/data/deutschquest/barter.json")) {
            var t = Barter.parse(com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject());
            org.junit.jupiter.api.Assertions.assertFalse(t.entries().isEmpty());
            var rnd = new java.util.Random(5);
            int got = 0;
            for (int i = 0; i < 2000; i++) {
                var e = Barter.roll(t, rnd, f -> false);
                if (e != null) {
                    got++;
                    org.junit.jupiter.api.Assertions.assertTrue(e.requires().isEmpty(), "flag-gated entry offered without its flag");
                }
            }
            org.junit.jupiter.api.Assertions.assertTrue(got > 400 && got < 800, "chance is about 0.3: " + got);
            boolean pearl = false;
            for (int i = 0; i < 2000; i++) {
                var e = Barter.roll(t, rnd, f -> true);
                pearl |= e != null && e.item().equals("minecraft:ender_pearl");
            }
            org.junit.jupiter.api.Assertions.assertTrue(pearl);
        }
    }
}
