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
    public static final String PORTAL_COMPONENT = "portal_component", NETHER_EXTRACTION = "nether_extraction", SURVEY = "survey", MAJOR2 = "major2";
    public static final String PORTAL_ACCESS = "portal_access", DRAGON = "dragon", P_OVERWORLD = "pattern_overworld", P_NETHER = "pattern_nether", P_END = "pattern_end";
    /** Set by building the rooms in the dimension station (not by an expedition). */
    public static final String NETHER_ROOM = "nether_room", END_ROOM = "end_room";
    /** The vanilla campaign is done: the Dragon is down and the three-realm survey dossier is assembled. */
    public static final String COMPLETE = "vanilla_complete";
    /** What the first upgrade of the camp asks of the campaign (besides materials). */
    public static final List<String> CRITICAL = List.of(CONTACT, SECURITY, BLUEPRINT);
    /** What the second upgrade asks: a portal component for the Nether room, a first Nether extraction, the survey part and two different major operations. */
    public static final List<String> CRITICAL_2 = List.of(PORTAL_COMPONENT, NETHER_EXTRACTION, SURVEY, MAJOR2);
    /** What the end of the vanilla campaign asks: stronghold access, the Dragon, and evidence from all three realms. */
    public static final List<String> CRITICAL_3 = List.of(PORTAL_ACCESS, DRAGON, P_OVERWORLD, P_NETHER, P_END);
    /** Where each flag can come from, best first. The last resort is an exploration that carries the missing piece (where one makes sense). */
    private static final java.util.Map<String, List<String>> PROVIDERS = java.util.Map.ofEntries(
            java.util.Map.entry(CONTACT, List.of("village", "mine")),
            java.util.Map.entry(SECURITY, List.of("outpost")),
            java.util.Map.entry(BLUEPRINT, List.of("outpost", "village")),
            java.util.Map.entry(PORTAL_COMPONENT, List.of("explore_portal", "excavation", "mansion")),
            java.util.Map.entry(NETHER_EXTRACTION, List.of("explore_nether_crimson", "explore_nether_basalt", "explore_nether_soul")),
            java.util.Map.entry(SURVEY, List.of("mansion", "excavation", "monument")),
            java.util.Map.entry(PORTAL_ACCESS, List.of("stronghold")),
            java.util.Map.entry(DRAGON, List.of("dragon")),
            java.util.Map.entry(P_OVERWORLD, List.of("ancient_city", "anomaly_echo")),
            java.util.Map.entry(P_NETHER, List.of("fortress", "bastion")),
            java.util.Map.entry(P_END, List.of("end_city")));
    /** The families that count as a major operation for the second upgrade (two different ones are needed). */
    private static final List<String> MAJORS = List.of("fort_outpost", "mansion", "excavation", "monument", "fortress", "bastion");
    private static final List<String> REGIONS = List.of("explore_forest", "explore_plains", "explore_coast", "explore_snow", "explore_desert");

    /** The flags a camp of this tier is working towards. */
    public static List<String> criticalFor(int campTier) {
        return campTier <= 1 ? CRITICAL : campTier == 2 ? CRITICAL_2 : CRITICAL_3;
    }

    public static int majors(CampaignState s) {
        int n = 0;
        for (String f : s.flags) {
            if (f.startsWith("major:")) {
                n++;
            }
        }
        return n;
    }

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
                for (int gi = 0; gi < grants.size(); gi++) {
                    if (grants.get(gi).equals("major")) {
                        grants.set(gi, "major:" + f.id());
                    }
                }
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
                if (majors(s) >= 2 && s.flags.add(MAJOR2)) {
                    res.flags.add(MAJOR2);
                }
                if (s.has(DRAGON) && s.has(P_OVERWORLD) && s.has(P_NETHER) && s.has(P_END) && s.flags.add(COMPLETE)) {
                    res.flags.add(COMPLETE);
                }
                for (Family.Unlock u : f.unlocks()) {
                    Family target = Families.get(u.family());
                    if (target == null) {
                        continue;
                    }
                    if (u.needsMissing() && !needed(s, target, campTier)) {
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
    private static boolean needed(CampaignState s, Family f, int campTier) {
        for (String flag : criticalFor(campTier)) {
            if (!s.has(flag) && f.canGrant(flag)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ guarantees

    /** Leads that are not visited and not too hard for the camp, whether or not the camp has the rooms for them yet. */
    private static List<Lead> openAll(CampaignState s, int campTier) {
        List<Lead> out = new ArrayList<>();
        for (Lead l : s.leads.values()) {
            if (!l.isRecovery() && l.status != Lead.Status.VISITED && l.minTier <= campTier) {
                out.add(l);
            }
        }
        return out;
    }

    /** Makes sure that something can be done and that every missing flag has a lead that can still give it. Returns the leads it had to make. */
    public static List<Lead> ensureProgress(CampaignState s, int campTier, Random rnd) {
        List<Lead> made = new ArrayList<>();
        List<Lead> open = openAll(s, campTier);
        for (String flag : criticalFor(campTier)) {
            if (s.has(flag)) {
                continue;
            }
            if (flag.equals(MAJOR2)) {
                made.addAll(ensureMajors(s, campTier, open, rnd));
                continue;
            }
            if (covered(s, open, flag)) {
                continue;
            }
            Lead l = null;
            for (String fam : PROVIDERS.getOrDefault(flag, List.of())) {
                Family f = Families.get(fam);
                if (f != null && f.canGrant(flag) && f.minTier() <= campTier) {
                    l = createGranting(s, f, flag, Lead.Status.IDENTIFIED, "", rnd);
                    break;
                }
            }
            if (l == null && fallbackOk(flag)) { // no structure gives it: an exploration that carries the missing piece
                l = exploration(s, rnd, campTier);
                if (l != null) {
                    l.guarantees.add(flag + (flag.equals(BLUEPRINT) || flag.equals(SURVEY) || flag.equals(PORTAL_COMPONENT) ? "_if_missing" : ""));
                }
            }
            if (l != null) {
                made.add(l);
                open.add(l);
            }
        }
        if (s.available(campTier).isEmpty()) { // nothing to do at all: a fresh region to explore
            Lead l = exploration(s, rnd, campTier);
            if (l != null) {
                made.add(l);
            }
        }
        return made;
    }

    /** Flags that an ordinary overworld exploration can carry (the others need their own realm or a boss). */
    private static boolean fallbackOk(String flag) {
        return flag.equals(CONTACT) || flag.equals(SECURITY) || flag.equals(BLUEPRINT) || flag.equals(PORTAL_COMPONENT) || flag.equals(SURVEY);
    }

    /** Two different major operations are needed: keep enough of them on offer. */
    private static List<Lead> ensureMajors(CampaignState s, int campTier, List<Lead> open, Random rnd) {
        List<Lead> made = new ArrayList<>();
        java.util.Set<String> offered = new java.util.LinkedHashSet<>();
        for (Lead l : open) {
            Family f = Families.get(l.family);
            if (f != null && MAJORS.contains(f.id()) && !s.flags.contains("major:" + f.id())) {
                offered.add(f.id());
            }
        }
        int need = 2 - majors(s);
        for (String fam : MAJORS) {
            if (offered.size() >= need) {
                break;
            }
            Family f = Families.get(fam);
            if (f == null || f.minTier() > campTier || offered.contains(fam) || s.flags.contains("major:" + fam)) {
                continue;
            }
            made.add(create(s, f, Lead.Status.IDENTIFIED, "", rnd));
            offered.add(fam);
        }
        open.addAll(made);
        return made;
    }

    private static Lead exploration(CampaignState s, Random rnd, int campTier) {
        for (int i = 0; i < REGIONS.size(); i++) {
            Family f = Families.get(REGIONS.get(rnd.nextInt(REGIONS.size())));
            if (f != null && f.minTier() <= campTier) {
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
        return gateOpen(s, 1);
    }

    public static boolean gateOpen(CampaignState s, int campTier) {
        return missing(s, campTier).isEmpty();
    }

    public static List<String> missing(CampaignState s) {
        return missing(s, 1);
    }

    public static List<String> missing(CampaignState s, int campTier) {
        List<String> out = new ArrayList<>();
        for (String f : criticalFor(campTier)) {
            if (!s.has(f)) {
                out.add(f);
            }
        }
        return out;
    }
}
