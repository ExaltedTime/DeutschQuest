package dev.deutschquest.rogue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The missions: every structure of vanilla Minecraft 1.20.1. The structures of other mods are not offered (their danger levels were all over the place; they come
 * back one mod at a time, each with its own table, see docs/ROADMAP.md). Plain data, so it can be tested without the game.
 */
public final class Vanilla {
    /** Where a structure belongs in the game. The arena is a land of overworld biomes, so Nether and End structures are set down there (the player is told). */
    public enum Realm { OVERWORLD, NETHER, END }

    /** {@code dossier} is the structure whose story entry is read for it (several variants share one). */
    public record Site(String id, String title, int tier, String dossier, Realm realm) {}

    private static Site s(String path, String title, int tier, String dossierPath, Realm realm) {
        return new Site("minecraft:" + path, title, tier, "minecraft:" + dossierPath, realm);
    }

    private static Site s(String path, String title, int tier) {
        return s(path, title, tier, path, Realm.OVERWORLD);
    }

    /** All 33 structures of 1.20.1, easiest first within each danger tier (1 to 4). */
    public static final List<Site> ALL = List.of(
            s("village_plains", "Dorf (Ebene)", 1),
            s("village_desert", "Wüstendorf", 1),
            s("village_savanna", "Savannendorf", 1),
            s("village_snowy", "Schneedorf", 1),
            s("village_taiga", "Taigadorf", 1),
            s("igloo", "Iglu", 1),
            s("swamp_hut", "Hexenhütte", 1),
            s("ocean_ruin_cold", "Kalte Ozeanruine", 1),
            s("ocean_ruin_warm", "Warme Ozeanruine", 1),
            s("shipwreck", "Schiffswrack", 1),
            s("shipwreck_beached", "Gestrandetes Schiffswrack", 1, "shipwreck", Realm.OVERWORLD),
            s("buried_treasure", "Vergrabener Schatz", 1),
            s("ruined_portal", "Portalruine", 1),
            s("ruined_portal_desert", "Portalruine (Wüste)", 1, "ruined_portal", Realm.OVERWORLD),
            s("ruined_portal_jungle", "Portalruine (Dschungel)", 1, "ruined_portal", Realm.OVERWORLD),
            s("ruined_portal_swamp", "Portalruine (Sumpf)", 1, "ruined_portal", Realm.OVERWORLD),
            s("ruined_portal_mountain", "Portalruine (Gebirge)", 1, "ruined_portal", Realm.OVERWORLD),
            s("ruined_portal_ocean", "Portalruine (Meer)", 1, "ruined_portal", Realm.OVERWORLD),
            s("nether_fossil", "Nether-Fossil", 1, "fortress", Realm.NETHER),
            s("desert_pyramid", "Wüstentempel", 2),
            s("jungle_pyramid", "Dschungeltempel", 2),
            s("pillager_outpost", "Plünderer-Außenposten", 2),
            s("mineshaft", "Verlassenes Bergwerk", 2),
            s("mineshaft_mesa", "Verlassenes Bergwerk (Tafelberge)", 2, "mineshaft", Realm.OVERWORLD),
            s("trail_ruins", "Pfadruinen", 2),
            s("ruined_portal_nether", "Portalruine (Nether)", 2, "ruined_portal", Realm.NETHER),
            s("mansion", "Waldanwesen", 3),
            s("monument", "Ozeanmonument", 3),
            s("fortress", "Netherfestung", 3, "fortress", Realm.NETHER),
            s("bastion_remnant", "Bastionsruine", 3, "bastion_remnant", Realm.NETHER),
            s("ancient_city", "Antike Stadt", 4),
            s("stronghold", "Festung", 4),
            s("end_city", "Endstadt", 4, "end_city", Realm.END));

    private static final Map<String, Site> BY_ID = new HashMap<>();

    static {
        for (Site x : ALL) {
            BY_ID.put(x.id(), x);
        }
    }

    public static Site byId(String id) {
        return BY_ID.get(id);
    }

    /** The structure whose story entry a mission to {@code id} reads (the id itself for anything that is not a variant). */
    public static String dossier(String id) {
        Site x = BY_ID.get(id);
        return x == null ? id : x.dossier();
    }

    /** The German name of a structure for menus (the id for one that is not in the table). */
    public static String title(String id) {
        Site x = BY_ID.get(id);
        return x == null ? id : x.title();
    }
}
