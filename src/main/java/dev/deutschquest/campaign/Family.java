package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One kind of expedition ("Dorf", "Mine", "Vorposten", "Erkundung" ...), read from {@code data/deutschquest/missions/}. A family says why a site exists
 * (its story), which variants it can have (with weights), what each variant asks for and what finishing it grants. A lead picks one variant once, from its seed.
 */
public record Family(String id, String title, String kind, int minTier, String realm, int danger, List<String> sites, List<Variant> variants, List<Poi> pois,
        List<Unlock> unlocks, List<String> guaranteedClues, List<String> optionalClues, String story, String horror, String threat, String reward, String region, List<String> requires, List<Place> places) {

    /** How many places a run holds (the range of points of interest an exploration is built with today, see Regions.prepare). */
    public static final int MIN_PLACES = 2;
    public static final int MAX_PLACES = 4;

    public static final String STRUCTURE = "structure";
    public static final String EXPLORE = "explore";
    /** A dedicated arena for one fight (the Ender Dragon, the Wither): no structure, a platform built for it. */
    public static final String BOSS = "boss";

    /** What the player has to do (or may do on the side), as written in the data file: {@code type:key:count}. */
    public record Obj(String type, String key, int count, String where) {
        /**
         * Where a recovered item is hidden inside the structure: any, high, low, far, near (see the rogue package's StructureChests). Only {@code own} puts a chest of our
         * own into the structure; a data file has to ask for it, nothing does it by default.
         */
        public static final List<String> PLACES = List.of("", "any", "high", "low", "far", "near", "own");

        public Obj(String type, String key, int count) {
            this(type, key, count, "");
        }

        public static final List<String> TYPES = List.of("recover", "rescue", "hunt", "investigate", "destroy", "activate", "defend", "free", "extract");

        public static Obj parse(String s) {
            String where = "";
            int at = s.indexOf('@');
            if (at >= 0) {
                where = s.substring(at + 1);
                s = s.substring(0, at);
                if (!PLACES.contains(where)) {
                    throw new IllegalArgumentException("unknown place '" + where + "'");
                }
            }
            String[] p = s.split(":");
            if (p.length < 1 || !TYPES.contains(p[0])) {
                throw new IllegalArgumentException("unknown objective '" + s + "'");
            }
            String key = p.length > 1 ? p[1] : "";
            int count = 1;
            if (p.length > 2) {
                count = Integer.parseInt(p[2]);
            }
            if (count < 1 || count > 16) {
                throw new IllegalArgumentException("count out of range in '" + s + "'");
            }
            return new Obj(p[0], key, count, where);
        }

        @Override
        public String toString() {
            return type + ":" + key + ":" + count + (where.isEmpty() ? "" : "@" + where);
        }
    }

    public record Variant(String id, String title, int weight, List<Obj> required, List<Obj> optional, List<String> grants, String story, String horror, double scale) {}

    /** A point of interest inside an exploration region. */
    public record Poi(String id, String site, int weight, String role, String reward) {}

    /** What finishing a lead of this family can reveal: a new lead of {@code family}, with a chance in percent. */
    public record Unlock(String family, int chance, String clue, boolean needsMissing) {}

    public Variant variant(String id) {
        for (Variant v : variants) {
            if (v.id().equals(id)) {
                return v;
            }
        }
        return variants.get(0);
    }

    /** Picks a variant by weight with the given generator (a lead uses the one made from its own seed, so reopening a menu cannot change the pick). */
    public Variant pick(Random rnd) {
        int total = 0;
        for (Variant v : variants) {
            total += Math.max(0, v.weight());
        }
        if (total <= 0) {
            return variants.get(0);
        }
        int roll = rnd.nextInt(total);
        for (Variant v : variants) {
            roll -= Math.max(0, v.weight());
            if (roll < 0) {
                return v;
            }
        }
        return variants.get(variants.size() - 1);
    }

    /** True if some variant of this family grants the flag (or a point of interest of an exploration does). */
    public boolean canGrant(String flag) {
        for (Variant v : variants) {
            if (v.grants().contains(flag) || v.grants().contains(flag + "_if_missing")) {
                return true;
            }
        }
        return false;
    }

    /** True if the family file has a {@code places} list (see {@link Place}); a family without one behaves as before. */
    public boolean hasPlaces() {
        return !places.isEmpty();
    }

    /** {@link #pickPlaces(Random, int)} with a count drawn from the usual range, MIN_PLACES to MAX_PLACES. */
    public List<Place> pickPlaces(Random rnd) {
        return pickPlaces(rnd, MIN_PLACES + rnd.nextInt(MAX_PLACES - MIN_PLACES + 1));
    }

    /**
     * Picks {@code n} distinct places by weight (without putting one back). {@code n} is first limited to MIN_PLACES..MAX_PLACES, then to the number of
     * places the family has; a family without places gives an empty list. The same generator state gives the same picks. The order is the order of picking.
     */
    public List<Place> pickPlaces(Random rnd, int n) {
        List<Place> pool = new ArrayList<>(places);
        List<Place> out = new ArrayList<>();
        int want = Math.min(Math.max(MIN_PLACES, Math.min(MAX_PLACES, n)), pool.size());
        while (out.size() < want) {
            int total = 0;
            for (Place p : pool) {
                total += Math.max(1, p.weight());
            }
            int roll = rnd.nextInt(total);
            Place chosen = pool.get(pool.size() - 1);
            for (Place p : pool) {
                roll -= Math.max(1, p.weight());
                if (roll < 0) {
                    chosen = p;
                    break;
                }
            }
            out.add(chosen);
            pool.remove(chosen);
        }
        return out;
    }

    public boolean isBoss() {
        return BOSS.equals(kind);
    }

    public boolean isExplore() {
        return EXPLORE.equals(kind);
    }

    /** Problems with the data (empty if it is sound): used by the loader and by a test. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        if (id.isBlank()) {
            out.add("no id");
        }
        if (!STRUCTURE.equals(kind) && !EXPLORE.equals(kind) && !BOSS.equals(kind)) {
            out.add(id + ": kind must be structure, explore or boss");
        }
        if (minTier < 1 || minTier > 9) {
            out.add(id + ": minCampTier out of range");
        }
        if (variants.isEmpty()) {
            out.add(id + ": no variants");
        }
        int total = 0;
        for (Variant v : variants) {
            if (v.weight() < 0) {
                out.add(id + "/" + v.id() + ": negative weight");
            }
            total += Math.max(0, v.weight());
            boolean extract = false;
            for (Obj o : v.required()) {
                extract |= o.type().equals("extract");
            }
            if (!extract) {
                out.add(id + "/" + v.id() + ": every variant needs an extract objective");
            }
            if (v.scale() <= 0 || v.scale() > 3) {
                out.add(id + "/" + v.id() + ": scale out of range");
            }
            if (v.required().size() < 2) {
                out.add(id + "/" + v.id() + ": needs a task besides extraction");
            }
        }
        if (total <= 0) {
            out.add(id + ": all weights are zero");
        }
        if (isExplore()) {
            if (pois.size() < 2) {
                out.add(id + ": an exploration needs at least two points of interest to choose from");
            }
        } else if (!isBoss() && sites.isEmpty()) {
            out.add(id + ": no structure sites");
        }
        for (Unlock u : unlocks) {
            if (u.chance() < 0 || u.chance() > 100) {
                out.add(id + ": unlock chance out of range");
            }
        }
        return out;
    }
}
