package dev.deutschquest.client;

/**
 * How an enchanted book looks, worked out from the enchantment's id, its rarity and the mod it comes from. No Minecraft classes here, so it can be tested.
 * The book is drawn in layers (see tools/gen_book_layers.py): the cover, the ribbon and the clasp are grey textures that are multiplied by the colours below.
 * The textures are normalised to the value of the vanilla book's brown, red and gold ({@link #COVER_V}, {@link #RIBBON_V}, {@link #CLASP_V}).
 */
public final class BookStyle {
    static final float COVER_V = 0.40f;
    static final float RIBBON_V = 0.80f;
    static final float CLASP_V = 0.90f;

    /** What an enchantment is for (the glyph on the cover). 0 means no glyph. */
    public static final int NONE = 0;
    public static final int SWORD = 1;
    public static final int TOOL = 2;
    public static final int ARMOR = 3;
    public static final int BOOTS = 4;
    public static final int BOW = 5;
    public static final int ROD = 6;
    public static final int TRIDENT = 7;
    public static final int ANY = 8;

    private static final String[] KIND_NAMES = {"", "Schwert", "Werkzeug", "Rüstung", "Stiefel", "Bogen", "Angel", "Dreizack", "alles"};

    private BookStyle() {}

    /** A stable 32-bit hash (FNV-1a), the same in every run and on every machine. */
    static int hash(String s) {
        int h = 0x811C9DC5;
        for (int i = 0; i < s.length(); i++) {
            h ^= s.charAt(i);
            h *= 0x01000193;
        }
        return h & 0x7fffffff;
    }

    static int rgb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        s = Math.max(0, Math.min(1, s));
        v = Math.max(0, Math.min(1, v));
        float f = h * 6;
        int i = (int) Math.floor(f);
        float ff = f - i;
        float p = v * (1 - s);
        float q = v * (1 - s * ff);
        float t = v * (1 - s * (1 - ff));
        float r;
        float g;
        float b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    private static float baseHue(String id) {
        return (hash(id) % 1000) / 1000f;
    }

    /** Rarity 0 common, 1 uncommon, 2 rare, 3 very rare. Common books stay close to the vanilla brown; the rarer, the more colourful and bright. */
    public static int cover(String id, int rarity, boolean curse) {
        int seed = hash(id);
        if (curse) {
            return rgb(0f, 0.55f, COVER_V * 0.55f);
        }
        return switch (Math.max(0, Math.min(3, rarity))) {
            case 0 -> rgb(0.08f + (seed % 7) / 100f, 0.78f, COVER_V);
            case 1 -> rgb(baseHue(id), 0.95f, COVER_V);
            case 2 -> rgb(baseHue(id), 1f, COVER_V * 1.12f);
            default -> rgb(baseHue(id), 1f, COVER_V * 1.25f);
        };
    }

    /** The bookmark: the contrasting colour of the cover's hue. */
    public static int ribbon(String id) {
        return rgb(baseHue(id) + 0.5f, 0.9f, RIBBON_V);
    }

    /** The clasp: gold for the game itself, a colour of its own for every mod. */
    public static int clasp(String namespace) {
        if ("minecraft".equals(namespace)) {
            return rgb(0.12f, 0.9f, CLASP_V);
        }
        return rgb((hash(namespace) % 360) / 360f, 0.9f, CLASP_V);
    }

    /** The look of a book without an enchantment (like the vanilla one). */
    public static int plainCover() {
        return rgb(0.09f, 0.78f, COVER_V);
    }

    public static int plainRibbon() {
        return rgb(0.97f, 0.9f, RIBBON_V);
    }

    /**
     * What the enchantment is for, from which sample items it can go on: sword, pickaxe, helmet, boots, bow, fishing rod, trident, crossbow, axe. An enchantment
     * that fits most of them is for anything.
     */
    public static int kind(boolean sword, boolean pick, boolean helmet, boolean boots, boolean bow, boolean rod, boolean trident, boolean crossbow, boolean axe) {
        int n = (sword ? 1 : 0) + (pick ? 1 : 0) + (helmet ? 1 : 0) + (boots ? 1 : 0) + (bow ? 1 : 0) + (rod ? 1 : 0) + (trident ? 1 : 0) + (crossbow ? 1 : 0) + (axe ? 1 : 0);
        if (n >= 5) {
            return ANY;
        }
        if (trident) {
            return TRIDENT;
        }
        if (bow || crossbow) {
            return BOW;
        }
        if (rod) {
            return ROD;
        }
        if (helmet) {
            return ARMOR;
        }
        if (boots) {
            return BOOTS;
        }
        if (sword) {
            return SWORD;
        }
        if (pick || axe) {
            return TOOL;
        }
        return NONE;
    }

    public static String kindName(int kind) {
        return kind >= 0 && kind < KIND_NAMES.length ? KIND_NAMES[kind] : "";
    }
}
