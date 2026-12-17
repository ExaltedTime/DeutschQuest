package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The rules of the campaign that need no game: how leads come into being, what finishing one reveals, and the guarantees that keep the campaign from getting stuck
 * (every flag the camp needs has a lead that can still give it; there is always something to do).
 */
public final class LeadGraph {
    public static final String CONTACT = "contact", SECURITY = "security", BLUEPRINT = "blueprint";
    /** What the first upgrade of the camp asks of the campaign (besides materials). */
    public static final List<String> CRITICAL = List.of(CONTACT, SECURITY, BLUEPRINT);
    /** Where each flag can come from, best first. The last resort is always an exploration that carries the missing piece. */
    private static final java.util.Map<String, List<String>> PROVIDERS = java.util.Map.of(
            CONTACT, List.of("village", "mine"),
            SECURITY, List.of("outpost"),
            BLUEPRINT, List.of("outpost", "village"));
    private static final List<String> REGIONS = List.of("explore_forest", "explore_plains", "explore_coast", "explore_snow", "explore_desert");

    public enum Outcome { SUCCESS, ABORT, DEATH }

    /** What a finished lead changed, for the report to the player. */
    public static final class Result {
        public final List<Lead> leads = new ArrayList<>();
        public final List<CampaignState.Clue> clues = new ArrayList<>();
        public final List<String> flags = new ArrayList<>();
        /** True if a settlement blueprint is to be handed over (the first one that has not been found yet). */
        public boolean blueprint;
    }

    private LeadGraph() {}

    // ------------------------------------------------------------------ making leads

    public static Lead create(CampaignState s, Family f, Lead.Status status, String clueId, Random rnd) {
        Lead l = Lead.make(s.newId("L"), f, rnd.nextLong(), f.minTier(), status);
        if (clueId != null && !clueId.isEmpty()) {
            l.sources.add(clueId);
        }
        if (f.isExplore()) {
            l.region = f.region();
        }
        s.add(l);
        return l;
    }

    /** A lead of this family whose variant gives the flag (searching the seeds until one does). */
    static Lead createGranting(CampaignState s, Family f, String flag, Lead.Status status, String clueId, Random rnd) {
        Lead l = create(s, f, status, clueId, rnd);
        for (int i = 0; i < 64 && !f.variant(l.variant).grants().contains(flag) && !f.variant(l.variant).grants().contains(flag + "_if_missing"); i++) {
            l.reseed(f, rnd.nextLong());
            l.attempts = 0;
        }
        return l;
    }

    private static CampaignState.Clue clue(CampaignState s, String family, String text, Random rnd) {
        String id = s.newId("C");
        CampaignState.Clue c = new CampaignState.Clue(id, family, text, List.of("seen_" + family), 1 + rnd.nextInt(3), rnd.nextBoolean() ? "item" : "testimony");
        s.clues.put(id, c);
        s.facts.add("seen_" + family);
        return c;
    }

    /** The start of a campaign: a safe forest to explore and an alternative low-risk region. */
    public static void begin(CampaignState s, Random rnd) {
        if (s.started) {
            return;
        }
        s.started = true;
        Family forest = Families.get("explore_forest");
        List<String> alt = List.of("explore_plains", "explore_coast");
        Family other = Families.get(alt.get(rnd.nextInt(alt.size())));
        if (forest != null) {
            create(s, forest, Lead.Status.AVAILABLE, "", rnd);
        }
        if (other != null) {
            create(s, other, Lead.Status.AVAILABLE, "", rnd);
        }
        ensureProgress(s, 1, rnd);
    }

    // ------------------------------------------------------------------ after an expedition

    public static Result finish(CampaignState s, Lead lead, Outcome how, int campTier, long run, Random rnd) {
        Result res = new Result();
        Family f = Families.get(lead.family);
        if (f == null) {
            ensureProgress(s, campTier, rnd);
            return res;
        }
        Family.Variant v = f.variant(lead.variant);
        switch (how) {
            case SUCCESS -> {
                lead.status = Lead.Status.VISITED;
                s.history.add(new CampaignState.History(lead.id, lead.family, lead.variant, "SUCCESS", run));
                List<String> grants = new ArrayList<>(v.grants());
                grants.addAll(lead.guarantees);
                for (String g : grants) {
                    if (g.endsWith("_if_missing")) {
                        String flag = g.substring(0, g.length() - "_if_missing".length());
                        if (!s.has(flag)) {
                            s.flags.add(flag);
                            res.flags.add(flag);
                            if (flag.equals(BLUEPRINT)) {
                                res.blueprint = true;
                            }
                        }
                    } else if (s.flags.add(g)) {
                        res.flags.add(g);
                        if (g.equals(BLUEPRINT)) {
                            res.blueprint = true;
                        }
                    }
                }
                for (Family.Unlock u : f.unlocks()) {
                    Family target = Families.get(u.family());
                    if (target == null) {
                        continue;
                    }
                    if (u.needsMissing() && !needed(s, target)) {
                        continue;
                    }
                    if (rnd.nextInt(100) >= u.chance()) {
                        continue;
                    }
                    CampaignState.Clue c = clue(s, f.id(), u.clue().isEmpty() ? "Ein Hinweis auf " + target.title() + "." : u.clue(), rnd);
                    res.clues.add(c);
                    res.leads.add(create(s, target, target.minTier() > campTier ? Lead.Status.IDENTIFIED : Lead.Status.AVAILABLE, c.id(), rnd));
                }
                for (String g : f.guaranteedClues()) {
                    if (!s.facts.contains(g)) {
                        s.facts.add(g);
                    }
                }
            }
            case ABORT -> {
                lead.reseed(f, rnd.nextLong());
                s.history.add(new CampaignState.History(lead.id, lead.family, lead.variant, "ABORT", run));
            }
            case DEATH -> {
                lead.status = Lead.Status.VISITED;
                s.history.add(new CampaignState.History(lead.id, lead.family, lead.variant, "DEATH", run));
            }
        }
        res.leads.addAll(ensureProgress(s, campTier, rnd));
        return res;
    }

    /** True if the family can give a flag that is still missing. */
    private static boolean needed(CampaignState s, Family f) {
        for (String flag : CRITICAL) {
            if (!s.has(flag) && f.canGrant(flag)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ guarantees

    /** Makes sure that something can be done and that every missing flag has a lead that can still give it. Returns the leads it had to make. */
    public static List<Lead> ensureProgress(CampaignState s, int campTier, Random rnd) {
        List<Lead> made = new ArrayList<>();
        List<Lead> open = s.available(campTier);
        for (String flag : CRITICAL) {
            if (s.has(flag) || covered(s, open, flag)) {
                continue;
            }
            Lead l = null;
            for (String fam : PROVIDERS.getOrDefault(flag, List.of())) {
                Family f = Families.get(fam);
                if (f != null && f.canGrant(flag)) {
                    l = createGranting(s, f, flag, Lead.Status.IDENTIFIED, "", rnd);
                    break;
                }
            }
            if (l == null) { // no structure gives it: an exploration that carries the missing piece
                l = exploration(s, rnd);
                if (l != null) {
                    l.guarantees.add(flag + (flag.equals(BLUEPRINT) ? "_if_missing" : ""));
                }
            }
            if (l != null) {
                made.add(l);
                open.add(l);
            }
        }
        if (open.isEmpty()) { // nothing to do at all: a fresh region to explore
            Lead l = exploration(s, rnd);
            if (l != null) {
                made.add(l);
            }
        }
        return made;
    }

    private static Lead exploration(CampaignState s, Random rnd) {
        for (int i = 0; i < REGIONS.size(); i++) {
            Family f = Families.get(REGIONS.get(rnd.nextInt(REGIONS.size())));
            if (f != null) {
                return create(s, f, Lead.Status.AVAILABLE, "", rnd);
            }
        }
        return null;
    }

    private static boolean covered(CampaignState s, List<Lead> open, String flag) {
        for (Lead l : open) {
            Family f = Families.get(l.family);
            if (f == null) {
                continue;
            }
            Family.Variant v = f.variant(l.variant);
            if (v.grants().contains(flag) || v.grants().contains(flag + "_if_missing") || l.guarantees.contains(flag) || l.guarantees.contains(flag + "_if_missing")) {
                return true;
            }
        }
        return false;
    }

    /** The settlement's first upgrade can be paid for with materials once all three flags are set. */
    public static boolean gateOpen(CampaignState s) {
        for (String f : CRITICAL) {
            if (!s.has(f)) {
                return false;
            }
        }
        return true;
    }

    public static List<String> missing(CampaignState s) {
        List<String> out = new ArrayList<>();
        for (String f : CRITICAL) {
            if (!s.has(f)) {
                out.add(f);
            }
        }
        return out;
    }
}
