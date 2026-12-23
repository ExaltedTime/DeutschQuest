package dev.deutschquest.loot;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The rules of the loot nerf, read from {@code data/<namespace>/loot_nerf/*.json} (see docs/LOOT.md). Pure Java: ids are plain strings and the item
 * checks come in as predicates, so everything here is unit-tested without a game. Parsing never throws: a rule that is not sound is left out and
 * reported in {@link Parsed#problems()}, the other rules of the file still count.
 */
public final class LootRules {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    /** The highest factor a rule may use (a factor above 1 is allowed, it is capped by the stack size when applied). */
    public static final double MAX_MULTIPLY = 16.0;

    private LootRules() {}

    /** Which items of a table a rule touches: item ids, {@code #tags} and {@code @modid}s. No entries means every item. */
    public record ItemFilter(Set<String> ids, Set<String> tags, Set<String> mods) {
        public static final ItemFilter ALL = new ItemFilter(Set.of(), Set.of(), Set.of());

        public boolean isAll() {
            return ids.isEmpty() && tags.isEmpty() && mods.isEmpty();
        }

        public boolean matches(String itemId, Predicate<String> inTag) {
            if (isAll() || ids.contains(itemId)) {
                return true;
            }
            int colon = itemId.indexOf(':');
            if (colon > 0 && mods.contains(itemId.substring(0, colon))) {
                return true;
            }
            for (String t : tags) {
                if (inTag.test(t)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** One rule: the tables it applies to (exact ids and/or a regex over the whole id), the items it touches and what it does to a matching stack. */
    public record Rule(Set<String> tables, Pattern tableRegex, ItemFilter items, double multiply, double dropChance) {
        public boolean appliesTo(String tableId) {
            return tables.contains(tableId) || (tableRegex != null && tableRegex.matcher(tableId).matches());
        }
    }

    /** All rules of one file. {@code placeholder} is a marker for amounts the author has not decided; it changes nothing in the game. */
    public record RuleSet(String id, boolean placeholder, List<Rule> rules) {}

    public record Parsed(RuleSet set, List<String> problems) {}

    /** Reads one rule file. Never throws; a null or non-object element gives an empty set and a problem. */
    public static Parsed parse(String id, JsonElement json) {
        List<String> problems = new ArrayList<>();
        List<Rule> rules = new ArrayList<>();
        boolean placeholder = false;
        try {
            if (json == null || !json.isJsonObject()) {
                problems.add(id + ": the file must be a JSON object");
                return new Parsed(new RuleSet(id, false, List.of()), problems);
            }
            JsonObject o = json.getAsJsonObject();
            placeholder = flag(o, "placeholder");
            if (!o.has("rules") || !o.get("rules").isJsonArray()) {
                problems.add(id + ": 'rules' must be a list");
            } else {
                int n = 0;
                for (JsonElement e : o.getAsJsonArray("rules")) {
                    String where = id + " rule " + n++;
                    Rule r = rule(where, e, problems);
                    if (r != null) {
                        rules.add(r);
                    }
                }
            }
        } catch (RuntimeException e) {
            problems.add(id + ": " + e);
        }
        return new Parsed(new RuleSet(id, placeholder, List.copyOf(rules)), problems);
    }

    private static Rule rule(String where, JsonElement e, List<String> problems) {
        if (e == null || !e.isJsonObject()) {
            problems.add(where + ": a rule must be an object");
            return null;
        }
        try {
            JsonObject o = e.getAsJsonObject();
            Set<String> tables = new LinkedHashSet<>();
            if (o.has("tables")) {
                for (JsonElement t : o.getAsJsonArray("tables")) {
                    String id = normalize(t.getAsString());
                    if (id == null) {
                        problems.add(where + ": table id '" + t.getAsString() + "' is not well-formed (rule ignored)");
                        return null;
                    }
                    tables.add(id);
                }
            }
            Pattern regex = null;
            if (o.has("tableRegex")) {
                try {
                    regex = Pattern.compile(o.get("tableRegex").getAsString());
                } catch (PatternSyntaxException ex) {
                    problems.add(where + ": tableRegex is not a valid regular expression: " + ex.getDescription() + " (rule ignored)");
                    return null;
                }
            }
            if (tables.isEmpty() && regex == null) {
                problems.add(where + ": needs 'tables' and/or 'tableRegex' (rule ignored)");
                return null;
            }
            Set<String> ids = new LinkedHashSet<>();
            Set<String> tags = new LinkedHashSet<>();
            Set<String> mods = new LinkedHashSet<>();
            if (o.has("items")) {
                for (JsonElement x : o.getAsJsonArray("items")) {
                    String s = x.getAsString().trim();
                    String bad = null;
                    if (s.startsWith("#")) {
                        String t = normalize(s.substring(1));
                        if (t == null) {
                            bad = s;
                        } else {
                            tags.add(t);
                        }
                    } else if (s.startsWith("@")) {
                        String m = s.substring(1);
                        if (!m.matches("[a-z0-9_.-]+")) {
                            bad = s;
                        } else {
                            mods.add(m);
                        }
                    } else {
                        String i = normalize(s);
                        if (i == null) {
                            bad = s;
                        } else {
                            ids.add(i);
                        }
                    }
                    if (bad != null) {
                        problems.add(where + ": item filter '" + bad + "' is not well-formed (rule ignored)");
                        return null;
                    }
                }
            }
            double multiply = o.has("multiply") ? o.get("multiply").getAsDouble() : 1.0;
            double drop = o.has("dropChance") ? o.get("dropChance").getAsDouble() : 0.0;
            if (Double.isNaN(multiply) || multiply < 0 || multiply > MAX_MULTIPLY) {
                problems.add(where + ": multiply must be between 0 and " + MAX_MULTIPLY + " (rule ignored)");
                return null;
            }
            if (Double.isNaN(drop) || drop < 0 || drop > 1) {
                problems.add(where + ": dropChance must be between 0 and 1 (rule ignored)");
                return null;
            }
            if (multiply == 1.0 && drop == 0.0) {
                problems.add(where + ": changes nothing (multiply 1 and dropChance 0), rule ignored");
                return null;
            }
            return new Rule(Set.copyOf(tables), regex, new ItemFilter(Set.copyOf(ids), Set.copyOf(tags), Set.copyOf(mods)), multiply, drop);
        } catch (RuntimeException ex) {
            problems.add(where + ": " + ex + " (rule ignored)");
            return null;
        }
    }

    private static boolean flag(JsonObject o, String key) {
        try {
            return o.has(key) && o.get(key).getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** {@code "chests/x"} is read as {@code minecraft:chests/x}; null if the result is not a well-formed resource id. */
    public static String normalize(String s) {
        String t = s.trim();
        if (!t.contains(":")) {
            t = "minecraft:" + t;
        }
        return ID.matcher(t).matches() ? t : null;
    }

    /**
     * What a rule does to one stack: the new count, 0 meaning the stack is removed. First the drop chance (one roll), then the factor: the count is
     * multiplied and rounded, at least 1 unless the factor is 0, and not above {@code maxStack}. A stack of an item the rule does not touch is returned as it was.
     */
    public static int apply(Rule rule, String itemId, Predicate<String> inTag, int count, int maxStack, DoubleSupplier roll) {
        if (count <= 0 || !rule.items().matches(itemId, inTag)) {
            return count;
        }
        if (rule.dropChance() > 0 && roll.getAsDouble() < rule.dropChance()) {
            return 0;
        }
        return scale(count, rule.multiply(), maxStack);
    }

    public static int scale(int count, double factor, int maxStack) {
        if (factor == 0.0) {
            return 0;
        }
        long n = Math.round(count * factor);
        return (int) Math.max(1, Math.min(n, Math.max(count, maxStack)));
    }
}
