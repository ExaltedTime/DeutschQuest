package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * A structure that can be one of the points of interest of an exploration ("a place inside an exploration"), from the optional {@code places} list of a
 * family file (see docs/CAMPAIGN.md). The structure may be vanilla or modded. {@code optional}: the run does not fail if this place cannot be set down in
 * the world. {@code role} is free text for the later hook ("clue", "loot", or empty).
 */
public record Place(String structure, int weight, boolean optional, String role) {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    /** The places that survived validation, and what was wrong with the others (one line each, with the family and the entry number). */
    public record Parsed(List<Place> places, List<String> problems) {}

    /** True for a resource id with an explicit namespace, such as {@code minecraft:desert_pyramid} or {@code irons_spellbooks:mangrove_hut}. */
    public static boolean wellFormed(String structureId) {
        return structureId != null && ID.matcher(structureId).matches();
    }

    /**
     * Reads the {@code places} value of a family file. Never throws: an entry that is not sound (not an object, a structure id that is not well-formed, a weight
     * that is not a whole number above zero, a structure listed twice) is left out and reported; the other entries still count. {@code null} (no field) gives no places and no problems.
     */
    public static Parsed parse(String familyId, JsonElement json) {
        List<Place> out = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        if (json == null || json.isJsonNull()) {
            return new Parsed(out, problems);
        }
        if (!json.isJsonArray()) {
            problems.add(familyId + ": 'places' must be a list, ignored");
            return new Parsed(out, problems);
        }
        Set<String> seen = new HashSet<>();
        int n = 0;
        for (JsonElement e : json.getAsJsonArray()) {
            String where = familyId + " places[" + n++ + "]";
            try {
                if (!e.isJsonObject()) {
                    problems.add(where + ": an entry must be an object, ignored");
                    continue;
                }
                JsonObject o = e.getAsJsonObject();
                String id = o.has("structure") ? o.get("structure").getAsString().trim() : "";
                if (!wellFormed(id)) {
                    problems.add(where + ": structure '" + id + "' is not a well-formed id (expected namespace:path, lower case), ignored");
                    continue;
                }
                int weight = 1;
                if (o.has("weight")) {
                    JsonElement w = o.get("weight");
                    double d = w.getAsDouble();
                    if (d != Math.rint(d) || d < 1 || d > 1000) {
                        problems.add(where + " (" + id + "): weight must be a whole number from 1 to 1000, ignored");
                        continue;
                    }
                    weight = (int) d;
                }
                if (!seen.add(id)) {
                    problems.add(where + ": " + id + " is listed twice in this family, the later entry is ignored");
                    continue;
                }
                boolean optional = o.has("optional") && o.get("optional").getAsBoolean();
                String role = o.has("role") ? o.get("role").getAsString() : "";
                out.add(new Place(id, weight, optional, role));
            } catch (RuntimeException ex) {
                problems.add(where + ": " + ex + ", ignored");
            }
        }
        return new Parsed(out, problems);
    }
}
