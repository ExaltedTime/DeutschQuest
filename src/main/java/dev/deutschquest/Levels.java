package dev.deutschquest;

import dev.deutschquest.PlayerData.Card;

/** CEFR levels and how far the player has come. */
public final class Levels {
    public static final String[] NAMES = {"A1", "A2", "B1", "B2", "C1"};
    public static final String[] TITLES = {"Anfänger", "Grundstufe", "Mittelstufe", "Fortgeschritten", "Kompetent"};

    private Levels() {}

    /** Index 0..4; unknown strings count as B2. */
    public static int index(String level) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equalsIgnoreCase(level)) {
                return i;
            }
        }
        return 3;
    }

    public static boolean valid(String level) {
        for (String n : NAMES) {
            if (n.equalsIgnoreCase(level)) {
                return true;
            }
        }
        return false;
    }

    public static String name(int i) {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, i))];
    }

    /** Is this item inside the player's chosen study range? */
    public static boolean inRange(PlayerData d, Item it) {
        int l = it.levelIndex();
        return l >= d.levelMin && l <= d.levelMax;
    }

    /** {learned, total}: items of this level the player has answered correctly at least once. */
    public static int[] progress(PlayerData d, int level) {
        int learned = 0;
        int total = 0;
        for (Item it : Catalog.all()) {
            if (it.levelIndex() != level) {
                continue;
            }
            total++;
            Card c = d.cards.get(it.id());
            if (c != null && c.box >= 2) {
                learned++;
            }
        }
        return new int[] {learned, total};
    }
}
