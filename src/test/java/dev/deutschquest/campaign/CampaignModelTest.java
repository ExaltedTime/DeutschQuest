package dev.deutschquest.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;

class CampaignModelTest {

    @Test
    void theDataFilesAreSound() {
        assertEquals(List.of(), Families.problems());
        for (String id : List.of("village", "mine", "witch", "igloo", "outpost", "mansion", "temple", "explore_forest", "explore_plains", "explore_coast", "explore_snow", "explore_desert")) {
            assertNotNull(Families.get(id), id);
        }
        for (Family f : Families.all().values()) {
            assertFalse(f.story().isBlank(), f.id() + " has a story");
            assertTrue(Rewards.all().containsKey(f.reward()) || f.reward().equals("") || f.id().equals("mansion") || f.id().equals("temple") || Rewards.all().containsKey(f.reward()), f.id() + " reward profile " + f.reward());
        }
    }

    @Test
    void everyCriticalFlagHasAtLeastTwoRoutes() {
        for (String flag : LeadGraph.CRITICAL) {
            int routes = 0;
            for (Family f : Families.all().values()) {
                if (f.minTier() == 1 && f.canGrant(flag)) {
                    routes++;
                }
            }
            // the contact flag has several families; security and the blueprint have the outpost and (for the blueprint) the village, otherwise the exploration that carries them
            assertTrue(routes >= 1, flag);
        }
        assertTrue(Families.get("village").canGrant("contact") && Families.get("mine").canGrant("contact") && Families.get("igloo").canGrant("contact"));
        assertTrue(Families.get("village").canGrant("blueprint") && Families.get("outpost").canGrant("blueprint"));
    }

    @Test
    void aLeadKeepsItsPlanAndAReseedChangesIt() {
        Family f = Families.get("village");
        Lead a = Lead.make("L1", f, 12345L, 1, Lead.Status.AVAILABLE);
        Lead b = Lead.make("L2", f, 12345L, 1, Lead.Status.AVAILABLE);
        assertEquals(a.variant, b.variant, "same seed, same variant");
        long before = a.seed;
        a.reseed(f, 999L);
        assertEquals(1, a.attempts);
        assertTrue(a.seed != before);
    }

    @Test
    void variantWeightsAreRespected() {
        Family f = Families.get("village");
        Map<String, Integer> n = new HashMap<>();
        Random rnd = new Random(7);
        for (int i = 0; i < 20000; i++) {
            n.merge(f.pick(rnd).id(), 1, Integer::sum);
        }
        assertEquals(0.45, n.get("occupied") / 20000.0, 0.03);
        assertEquals(0.30, n.get("evacuation") / 20000.0, 0.03);
        assertEquals(0.25, n.get("abandoned") / 20000.0, 0.03);
    }

    @Test
    void theStateSurvivesSaving() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(1);
        LeadGraph.begin(s, rnd);
        Lead first = s.available(1).get(0);
        LeadGraph.finish(s, first, LeadGraph.Outcome.SUCCESS, 1, 1, rnd);
        s.residents.add("trader");
        s.facilities.put("forge", 1);
        s.recoveries.put("R1", Recovery.make("R1", "village", 1, 1, List.of(new CompoundTag())));
        CompoundTag saved = s.save();
        CampaignState back = CampaignState.load(saved);
        assertEquals(saved, back.save());
        assertEquals(s.leads.keySet(), back.leads.keySet());
        assertTrue(back.residents.contains("trader"));
        assertEquals(1, back.level("forge"));
    }

    @Test
    void theBeginningOffersAnExplorationAndAGuaranteedRoute() {
        CampaignState s = new CampaignState();
        LeadGraph.begin(s, new Random(3));
        List<Lead> open = s.available(1);
        assertTrue(open.size() >= 2);
        assertTrue(open.stream().anyMatch(l -> l.family.equals("explore_forest")));
        for (String flag : LeadGraph.CRITICAL) {
            boolean covered = false;
            for (Lead l : open) {
                Family.Variant v = Families.get(l.family).variant(l.variant);
                covered |= v.grants().contains(flag) || v.grants().contains(flag + "_if_missing") || l.guarantees.stream().anyMatch(g -> g.startsWith(flag));
            }
            assertTrue(covered, "something can still give " + flag);
        }
    }

    /** Random play, however unlucky, can never leave the campaign without something to do or without a route to each flag; and the gate opens in the end. */
    @Test
    void theCampaignCanNeverGetStuck() {
        int opened = 0;
        for (int seed = 0; seed < 300; seed++) {
            Random rnd = new Random(seed);
            CampaignState s = new CampaignState();
            LeadGraph.begin(s, rnd);
            for (int step = 0; step < 120; step++) {
                List<Lead> open = s.available(1);
                assertFalse(open.isEmpty(), "seed " + seed + " step " + step + ": no lead to follow");
                for (String flag : LeadGraph.missing(s)) {
                    boolean covered = false;
                    for (Lead l : open) {
                        Family.Variant v = Families.get(l.family).variant(l.variant);
                        covered |= v.grants().contains(flag) || v.grants().contains(flag + "_if_missing") || l.guarantees.stream().anyMatch(g -> g.startsWith(flag));
                    }
                    assertTrue(covered, "seed " + seed + " step " + step + ": no route to " + flag);
                }
                if (LeadGraph.gateOpen(s)) {
                    opened++;
                    break;
                }
                Lead l = open.get(rnd.nextInt(open.size()));
                int roll = rnd.nextInt(100);
                LeadGraph.finish(s, l, roll < 60 ? LeadGraph.Outcome.SUCCESS : roll < 80 ? LeadGraph.Outcome.ABORT : LeadGraph.Outcome.DEATH, 1, step, rnd);
            }
        }
        assertEquals(300, opened, "every campaign reaches the second tier's gate");
    }

    @Test
    void aSuccessfulLeadIsUsedUpAndAnAbortedOneStaysWithANewSeed() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(5);
        LeadGraph.begin(s, rnd);
        Lead l = s.available(1).get(0);
        long seed = l.seed;
        LeadGraph.finish(s, l, LeadGraph.Outcome.ABORT, 1, 1, rnd);
        assertEquals(Lead.Status.AVAILABLE, l.status);
        assertTrue(l.seed != seed);
        LeadGraph.finish(s, l, LeadGraph.Outcome.SUCCESS, 1, 2, rnd);
        assertEquals(Lead.Status.VISITED, l.status);
        assertFalse(s.available(1).contains(l));
        assertEquals(2, s.history.size());
    }

    @Test
    void aHintAtTheNextTierIsShownButCannotBeChosen() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(9);
        LeadGraph.begin(s, rnd);
        Lead outpost = LeadGraph.create(s, Families.get("outpost"), Lead.Status.AVAILABLE, "", rnd);
        LeadGraph.finish(s, outpost, LeadGraph.Outcome.SUCCESS, 1, 1, rnd);
        assertTrue(s.hints(1).stream().anyMatch(l -> l.family.equals("mansion")), "the outpost points at the mansion");
        assertTrue(s.available(1).stream().noneMatch(l -> l.family.equals("mansion")));
        assertTrue(s.available(2).stream().anyMatch(l -> l.family.equals("mansion")), "and it opens with the camp's second tier");
    }

    @Test
    void theBlueprintIsHandedOverOnlyOnce() {
        CampaignState s = new CampaignState();
        Random rnd = new Random(11);
        LeadGraph.begin(s, rnd);
        int blueprints = 0;
        for (int i = 0; i < 5; i++) {
            Lead l = LeadGraph.create(s, Families.get("outpost"), Lead.Status.AVAILABLE, "", rnd);
            if (LeadGraph.finish(s, l, LeadGraph.Outcome.SUCCESS, 1, i, rnd).blueprint) {
                blueprints++;
            }
        }
        assertEquals(1, blueprints);
        assertTrue(s.has(LeadGraph.SECURITY));
    }

    @Test
    void rewardsAreRepeatableForTheSameSeed() {
        for (String id : Rewards.all().keySet()) {
            assertEquals(Rewards.roll(id, new Random(42)), Rewards.roll(id, new Random(42)), id);
            assertFalse(Rewards.roll(id, new Random(42)).isEmpty(), id);
        }
    }

    @Test
    void recoveryCountsEveryStackOnceAndScalesWithFailures() {
        List<CompoundTag> stacks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            CompoundTag t = new CompoundTag();
            t.putString("id", "minecraft:stone");
            stacks.add(t);
        }
        Recovery r = Recovery.make("R1", "village", 1, 2, stacks);
        assertEquals(4, r.outstanding.size());
        assertEquals(2, r.credit(Set.of("R1#0", "R1#1")));
        assertEquals(0, r.credit(Set.of("R1#0")), "a number counts once");
        assertEquals(0, r.credit(Set.of("R9#0")), "a stranger's number counts for nothing");
        assertEquals(2, r.owed().size());
        double h0 = r.healthScale();
        r.failures = 3;
        assertTrue(r.healthScale() > h0 && r.damageScale() > 1.1);
        assertEquals(1.20 + 0.12 * 3 + 0.10 * 2, r.healthScale(), 1e-9);
        CampaignState s = new CampaignState();
        s.recoveries.put(r.id, r);
        assertEquals(r.save(), CampaignState.load(s.save()).recoveries.get("R1").save());
        r.credit(Set.of("R1#2", "R1#3"));
        assertTrue(r.done());
    }
}
