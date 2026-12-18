package dev.deutschquest.rogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.deutschquest.campaign.Families;
import dev.deutschquest.campaign.Family;
import dev.deutschquest.campaign.Rewards;

/** Every mission family is playable on paper: known jobs, German names for them, known structures, a loot profile that exists. */
class CampaignDataTest {
    @Test
    void everyFamilyLoadsWithoutProblems() {
        assertTrue(Families.problems().isEmpty(), "problems: " + Families.problems());
        assertTrue(Families.all().size() >= 10, "families: " + Families.all().keySet());
    }

    @Test
    void sitesAndRewardsExist() {
        List<String> bad = new ArrayList<>();
        for (Family f : Families.all().values()) {
            if (!Rewards.all().containsKey(f.reward())) {
                bad.add(f.id() + ": reward profile " + f.reward() + " is missing");
            }
            List<String> sites = new ArrayList<>(f.sites());
            f.pois().forEach(p -> sites.add(p.site()));
            for (String s : sites) {
                if (Vanilla.byId(s) == null) {
                    bad.add(f.id() + ": structure " + s + " is not in the structure table");
                }
            }
            for (Family.Poi p : f.pois()) {
                if (!p.reward().isEmpty() && !Rewards.all().containsKey(p.reward())) {
                    bad.add(f.id() + "/" + p.id() + ": reward profile " + p.reward() + " is missing");
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
