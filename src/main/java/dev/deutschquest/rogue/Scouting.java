package dev.deutschquest.rogue;

import dev.deutschquest.campaign.CampaignState;
import dev.deutschquest.campaign.Lead;

/**
 * What the player knows beforehand about a lead (who waits there, what the ground is like, what can be found, how dangerous it is). Since 8.5.0 this is not bought: it
 * comes from experience. Every lead tells where it leads; each earlier expedition of the same family (success, abort or death) teaches more about the next one.
 * The result is written into {@link Lead#mask}, which the briefing and the lists read as before.
 */
public final class Scouting {
    /** The fields in the order they become known. */
    static final int[] FIELDS = {Lead.STRUCTURE, Lead.THREATS, Lead.HAZARDS, Lead.LOOT, Lead.RISK};
    /** How many fields are known after 0, 1, 2 and 3 or more earlier expeditions of the family. */
    private static final int[] KNOWN_AFTER = {1, 3, 4, 5};

    private Scouting() {}

    /** How many earlier expeditions of this lead's family there were. */
    public static int runs(CampaignState s, Lead l) {
        int n = 0;
        for (CampaignState.History h : s.history) {
            if (h.family().equals(l.family)) {
                n++;
            }
        }
        return n;
    }

    /** How many of the five fields are known for a family after {@code runs} expeditions. */
    public static int known(int runs) {
        return KNOWN_AFTER[Math.min(runs, KNOWN_AFTER.length - 1)];
    }

    /** Brings the lead's knowledge up to date; recoveries are always known in full (the player was there). */
    public static void refresh(CampaignState s, Lead l) {
        int k = l.isRecovery() ? FIELDS.length : known(runs(s, l));
        int mask = 0;
        for (int i = 0; i < k; i++) {
            mask |= FIELDS[i];
        }
        l.mask |= mask;
    }
}
