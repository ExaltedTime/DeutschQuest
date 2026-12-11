package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

/** The profile that follows a player into a new world: what is carried, what wins when both sides know a card, what stays behind. */
class CrossWorldTest {
    private static PlayerData withCard(String id, int box, int right, int wrong) {
        PlayerData d = new PlayerData();
        PlayerData.Card c = d.card(id);
        c.box = box;
        c.right = right;
        c.wrong = wrong;
        d.totalRight = right;
        d.totalWrong = wrong;
        return d;
    }

    @Test
    void aNewWorldReceivesTheCardsAndTheStudyPreferences() {
        PlayerData old = withCard("w:Haus", 4, 5, 1);
        old.levelMin = 1;
        old.levelMax = 4;
        old.grammarShare = 60;
        old.seenMods.add("create:cogwheel");
        JsonObject profile = CrossWorld.export(old);

        PlayerData fresh = new PlayerData();
        int added = CrossWorld.apply(fresh, profile, id -> true);
        assertEquals(1, added);
        assertEquals(4, fresh.cards.get("w:Haus").box);
        assertEquals(5, fresh.cards.get("w:Haus").right);
        assertEquals(60, fresh.grammarShare);
        assertEquals(1, fresh.levelMin);
        assertTrue(fresh.seenMods.contains("create:cogwheel"));
        assertEquals(6, fresh.totalRight + fresh.totalWrong);
    }

    @Test
    void aWorldWithItsOwnAnswersKeepsItsPreferencesAndTheCardWithMoreAnswers() {
        JsonObject profile = CrossWorld.export(withCard("w:Haus", 4, 5, 1));
        PlayerData mine = withCard("w:Haus", 2, 1, 0);
        mine.grammarShare = 10;
        CrossWorld.apply(mine, profile, id -> true);
        assertEquals(4, mine.cards.get("w:Haus").box, "the profile card has more answers");
        assertEquals(10, mine.grammarShare, "preferences only go into a world without answers");

        PlayerData richer = withCard("w:Haus", 5, 20, 2);
        CrossWorld.apply(richer, profile, id -> true);
        assertEquals(20, richer.cards.get("w:Haus").right, "this world's card has more answers and stays");
    }

    @Test
    void storyEntriesAlreadyShownAreCarriedToTheNextWorldAndMergedWhenWriting() {
        PlayerData old = new PlayerData();
        old.lore.add("obtain:artifacts:any");
        JsonObject profile = CrossWorld.export(old);
        PlayerData fresh = new PlayerData();
        CrossWorld.apply(fresh, profile, id -> true);
        assertTrue(fresh.lore.contains("obtain:artifacts:any"), "the first-artifact entry must not come back in a new world");

        PlayerData other = new PlayerData();
        other.lore.add("structure:cataclysm:burning_arena");
        JsonObject merged = CrossWorld.merge(profile, CrossWorld.export(other));
        PlayerData third = new PlayerData();
        CrossWorld.apply(third, merged, id -> true);
        assertTrue(third.lore.contains("obtain:artifacts:any") && third.lore.contains("structure:cataclysm:burning_arena"), "two worlds' entries are united");
    }

    @Test
    void cardsThatNoLongerExistAreNotImported() {
        JsonObject profile = CrossWorld.export(withCard("w:Gone", 3, 3, 0));
        PlayerData fresh = new PlayerData();
        assertEquals(0, CrossWorld.apply(fresh, profile, id -> false));
        assertTrue(fresh.cards.isEmpty());
    }

    @Test
    void writingMergesWithTheFileSoTwoWorldsDoNotOverwriteEachOther() {
        JsonObject file = CrossWorld.export(withCard("w:A", 3, 4, 0));
        JsonObject fileWithGone = file.deepCopy();
        fileWithGone.getAsJsonObject("cards").add("w:OnlyOld", file.getAsJsonObject("cards").get("w:A"));
        PlayerData other = withCard("w:B", 2, 2, 0);
        JsonObject merged = CrossWorld.merge(fileWithGone, CrossWorld.export(other));
        assertTrue(merged.getAsJsonObject("cards").has("w:A"));
        assertTrue(merged.getAsJsonObject("cards").has("w:B"));
        assertTrue(merged.getAsJsonObject("cards").has("w:OnlyOld"), "ids this version does not know stay in the file");
        assertFalse(merged.getAsJsonObject("cards").has("w:C"));
        assertEquals(4, merged.get("totalRight").getAsInt());
    }
}
