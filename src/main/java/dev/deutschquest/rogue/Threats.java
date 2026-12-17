package dev.deutschquest.rogue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.deutschquest.DeutschQuest;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * What a mission is dangerous with. The expedition land is ordinary world generation, and ordinary world generation fills it with creatures that have nothing to do
 * with the place: zombies and creepers on the surface, spiders in every cave, whatever another mod adds. That made the difficulty random. Here the rule is:
 * <ul>
 * <li>no hostile creature appears by itself in an expedition dimension, except the ones the structure itself is known for (its spawn overrides: blazes in a
 * fortress, guardians at a monument, witches at a hut) and only inside the structure, and except those of spawner blocks, shriekers and the structure's own
 * pieces;</li>
 * <li>each structure has its <em>guards</em>, placed inside it when the mission starts, its <em>wild</em> groups, placed outside it in the fenced land, and its own
 * <em>hunt target</em>. A guard (or wild group) is a creature, how many, and everything that can be said about it: multipliers for health and damage, any
 * attribute, effects, equipment, a name, NBT as {@code /summon} takes it, what it drops and a list of <em>abilities</em> ({@link Abilities}: summoning,
 * defending a place, calling the others, lying in ambush, enraging, hitting with effects, an aura).</li>
 * </ul>
 * The table below holds the defaults; {@code config/deutschquest/threats.json} is written from it and can be edited (a restart of the game, not of the world), so a
 * different danger for a place is one line.
 */
public final class Threats {
    /** The version of the file's layout; a file of another version is moved aside and rewritten from the defaults. */
    public static final int VERSION = 2;

    /** An attribute change: {@code op} is "mul" (times the base value), "add" (plus) or "set" (instead). */
    public record Attr(String attribute, String op, double value) {}

    /** An extra drop: an item, how many (min to max), and the chance that it drops at all. */
    public record Loot(String item, int min, int max, double chance) {}

    /** One ability of a creature, as written in the file: its kind ("summon", "defend", ...) and its other fields. */
    public record Ability(String kind, JsonObject args) {
        // (the file is edited by hand: a value of the wrong kind means "not said", never a crash in the middle of a tick)
        public double num(String key, double fallback) {
            try {
                return args.has(key) && args.get(key).isJsonPrimitive() ? args.get(key).getAsDouble() : fallback;
            } catch (RuntimeException e) {
                return fallback;
            }
        }

        public int integer(String key, int fallback) {
            return (int) Math.round(num(key, fallback));
        }

        public String str(String key, String fallback) {
            try {
                return args.has(key) && args.get(key).isJsonPrimitive() ? args.get(key).getAsString() : fallback;
            } catch (RuntimeException e) {
                return fallback;
            }
        }

        public boolean flag(String key, boolean fallback) {
            try {
                return args.has(key) && args.get(key).isJsonPrimitive() ? args.get(key).getAsBoolean() : fallback;
            } catch (RuntimeException e) {
                return fallback;
            }
        }

        public List<String> strings(String key) {
            List<String> out = new ArrayList<>();
            try {
                if (args.has(key) && args.get(key).isJsonArray()) {
                    args.getAsJsonArray(key).forEach(x -> out.add(x.getAsString()));
                }
            } catch (RuntimeException e) {
                out.clear();
            }
            return out;
        }
    }

    /**
     * A group of creatures: an entity id, how many, multipliers for health and attack damage, effects as "namespace:id[:level[:ticks]]" (level 0 is the first),
     * attributes, equipment (slot to an item as a command writes it, {@code minecraft:iron_sword{Damage:5}}), a custom name, NBT (SNBT, merged into the creature),
     * what it drops ("vanilla" or "none"), extra drops and abilities.
     */
    public record Guard(String type, int count, double health, double damage, List<String> effects, List<Attr> attributes, Map<String, String> equipment, String nbt, String name,
            String drops, List<Loot> loot, List<Ability> abilities) {
        public Guard(String type, int count, double health, double damage, List<String> effects) {
            this(type, count, health, damage, effects, List.of(), Map.of(), "", "", "vanilla", List.of(), List.of());
        }

        public Guard withAbilities(Ability... a) {
            return new Guard(type, count, health, damage, effects, attributes, equipment, nbt, name, drops, loot, List.of(a));
        }

        public Guard withGear(String slot, String item) {
            Map<String, String> m = new LinkedHashMap<>(equipment);
            m.put(slot, item);
            return new Guard(type, count, health, damage, effects, attributes, m, nbt, name, drops, loot, abilities);
        }

        public Guard withAttribute(String attribute, String op, double value) {
            List<Attr> l = new ArrayList<>(attributes);
            l.add(new Attr(attribute, op, value));
            return new Guard(type, count, health, damage, effects, l, equipment, nbt, name, drops, loot, abilities);
        }

        public Guard withName(String n) {
            return new Guard(type, count, health, damage, effects, attributes, equipment, nbt, n, drops, loot, abilities);
        }

        public Guard withDrops(String d) {
            return new Guard(type, count, health, damage, effects, attributes, equipment, nbt, name, d, loot, abilities);
        }

        public Guard withCount(int c) {
            return new Guard(type, c, health, damage, effects, attributes, equipment, nbt, name, drops, loot, abilities);
        }
    }

    /** A group placed outside the structure: {@code groups} clusters of the creature, each between {@code from} and {@code to} blocks from the structure's middle. */
    public record Wild(Guard mob, int groups, int from, int to) {}

    /** The danger of one structure: the hunt target, whether the structure's own natural spawns stay, the guards inside it and the wild groups around it. */
    public record Plan(String hunt, boolean natives, List<Guard> guards, List<Wild> wild) {
        public Plan(String hunt, boolean natives, List<Guard> guards) {
            this(hunt, natives, guards, List.of());
        }
    }

    public static final Set<String> KINDS = Set.of("summon", "defend", "alert", "ambush", "enrage", "onhit", "aura");
    public static final Set<String> SLOTS = Set.of("mainhand", "offhand", "head", "helmet", "chest", "chestplate", "legs", "leggings", "feet", "boots");

    private static final Map<String, Plan> DEFAULTS = new LinkedHashMap<>();
    private static Map<String, Plan> table = DEFAULTS;

    private Threats() {}

    private static Guard g(String type, int count, String... effects) {
        return new Guard(type, count, 1.0, 1.0, List.of(effects));
    }

    /** An ability from alternating keys and values (numbers, strings, booleans, lists of strings). */
    static Ability ab(String kind, Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            String k = (String) kv[i];
            Object v = kv[i + 1];
            if (v instanceof Number n) {
                o.addProperty(k, n);
            } else if (v instanceof Boolean b) {
                o.addProperty(k, b);
            } else if (v instanceof JsonElement je) {
                o.add(k, je);
            } else if (v instanceof List<?> l) {
                JsonArray a = new JsonArray();
                l.forEach(x -> a.add(String.valueOf(x)));
                o.add(k, a);
            } else {
                o.addProperty(k, String.valueOf(v));
            }
        }
        return new Ability(kind, o);
    }

    private static Wild wild(Guard mob, int groups, int from, int to) {
        return new Wild(mob, groups, from, to);
    }

    private static void add(String id, String hunt, boolean natives, Guard... guards) {
        DEFAULTS.put("minecraft:" + id, new Plan(hunt, natives, List.of(guards)));
    }

    private static void add(String id, String hunt, boolean natives, List<Guard> guards, Wild... wild) {
        DEFAULTS.put("minecraft:" + id, new Plan(hunt, natives, guards, List.of(wild)));
    }

    static {
        String speed = "minecraft:speed:0";
        String strength = "minecraft:strength:0";
        String resist = "minecraft:resistance:0";
        // a raiding party that waits outside a settlement or an outpost and comes together when one of them sees you
        Wild raiders = wild(g("minecraft:pillager", 3).withAbilities(ab("alert", "radius", 28)), 1, 50, 90);
        // villages: a settlement under siege
        add("village_plains", "minecraft:vindicator", false, List.of(g("minecraft:zombie", 5, speed), g("minecraft:pillager", 2)), raiders);
        add("village_desert", "minecraft:vindicator", false, List.of(g("minecraft:husk", 6, speed), g("minecraft:pillager", 2)), raiders);
        add("village_savanna", "minecraft:vindicator", false, List.of(g("minecraft:zombie", 4, speed), g("minecraft:vindicator", 2)), raiders);
        add("village_snowy", "minecraft:vindicator", false, List.of(g("minecraft:stray", 5), g("minecraft:zombie", 3)), raiders);
        add("village_taiga", "minecraft:vindicator", false, List.of(g("minecraft:zombie", 5, speed), g("minecraft:pillager", 2)), raiders);
        add("pillager_outpost", "minecraft:ravager", false,
                List.of(g("minecraft:pillager", 6).withAbilities(ab("alert", "radius", 28), ab("defend", "radius", 40)), g("minecraft:vindicator", 2, strength).withAbilities(ab("alert", "radius", 28))),
                wild(g("minecraft:pillager", 3).withAbilities(ab("alert", "radius", 28)), 2, 45, 90));
        add("mansion", "minecraft:evoker", true,
                List.of(g("minecraft:vindicator", 5, strength).withAbilities(ab("alert", "radius", 32), ab("defend", "radius", 36)), g("minecraft:evoker", 2).withAbilities(ab("defend", "radius", 30)),
                        g("minecraft:pillager", 2, speed).withAbilities(ab("alert", "radius", 32))),
                wild(g("minecraft:pillager", 3).withAbilities(ab("alert", "radius", 28)), 1, 50, 90));
        add("stronghold", "minecraft:enderman", true,
                g("minecraft:silverfish", 4, "minecraft:speed:1"), g("minecraft:zombie", 4, resist),
                g("minecraft:skeleton", 3).withAbilities(ab("summon", "type", "minecraft:silverfish", "count", 2, "every", 260, "max", 6, "range", 20, "delay", 100)));
        add("mineshaft", "minecraft:spider", true, g("minecraft:cave_spider", 6), g("minecraft:spider", 3, speed).withAbilities(ab("summon", "type", "minecraft:cave_spider", "count", 2, "every", 300, "max", 4, "range", 18, "delay", 120)),
                g("minecraft:skeleton", 3), g("minecraft:zombie", 3));
        add("mineshaft_mesa", "minecraft:spider", true, g("minecraft:cave_spider", 6), g("minecraft:spider", 3, speed).withAbilities(ab("summon", "type", "minecraft:cave_spider", "count", 2, "every", 300, "max", 4, "range", 18, "delay", 120)),
                g("minecraft:skeleton", 4), g("minecraft:zombie", 3));
        add("monument", "minecraft:elder_guardian", true, g("minecraft:guardian", 4, resist).withAbilities(ab("defend", "radius", 36)));
        add("ocean_ruin_cold", "minecraft:drowned", true, g("minecraft:drowned", 5, speed));
        add("ocean_ruin_warm", "minecraft:drowned", true, g("minecraft:drowned", 5, speed));
        add("shipwreck", "minecraft:drowned", false, g("minecraft:drowned", 5, resist));
        add("shipwreck_beached", "minecraft:zombie", false, g("minecraft:drowned", 3, resist), g("minecraft:zombie", 2, speed));
        add("buried_treasure", "minecraft:zombie", false, g("minecraft:skeleton", 3, speed), g("minecraft:zombie", 3));
        add("desert_pyramid", "minecraft:husk", true, List.of(g("minecraft:husk", 5, strength).withAbilities(ab("ambush", "radius", 9)), g("minecraft:skeleton", 2, speed)),
                wild(g("minecraft:husk", 3, speed), 2, 45, 90));
        add("jungle_pyramid", "minecraft:skeleton", true, List.of(g("minecraft:skeleton", 4, strength).withAbilities(ab("ambush", "radius", 9)), g("minecraft:spider", 3, speed)),
                wild(g("minecraft:spider", 2), 2, 40, 90));
        add("igloo", "minecraft:stray", true, g("minecraft:stray", 4), g("minecraft:zombie", 2));
        add("swamp_hut", "minecraft:witch", true, g("minecraft:witch", 2).withAbilities(ab("defend", "radius", 20)), g("minecraft:zombie", 3, speed));
        for (String portal : new String[] {"ruined_portal", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_swamp", "ruined_portal_mountain", "ruined_portal_ocean"}) {
            add(portal, "minecraft:piglin_brute", false, g("minecraft:zombified_piglin", 4, strength), g("minecraft:piglin", 2));
        }
        add("ruined_portal_nether", "minecraft:piglin_brute", false, g("minecraft:piglin", 3), g("minecraft:wither_skeleton", 2, strength));
        add("ancient_city", "minecraft:wither_skeleton", true,
                g("minecraft:wither_skeleton", 3, resist).withAbilities(ab("aura", "radius", 10, "effects", List.of("minecraft:darkness:0:120"))), g("minecraft:stray", 3, speed));
        add("trail_ruins", "minecraft:zombie", true, g("minecraft:zombie", 4, speed), g("minecraft:skeleton", 2, strength));
        add("fortress", "minecraft:blaze", true,
                g("minecraft:blaze", 3).withAbilities(ab("defend", "radius", 36)), g("minecraft:wither_skeleton", 4, resist).withAbilities(ab("alert", "radius", 24), ab("defend", "radius", 40)));
        add("bastion_remnant", "minecraft:piglin_brute", true,
                List.of(g("minecraft:piglin_brute", 5, strength).withAbilities(ab("alert", "radius", 28), ab("defend", "radius", 34)), g("minecraft:piglin", 3, resist), g("minecraft:hoglin", 2)),
                wild(g("minecraft:hoglin", 2), 1, 40, 80));
        add("nether_fossil", "minecraft:wither_skeleton", false, g("minecraft:skeleton", 4, speed));
        add("end_city", "minecraft:enderman", true,
                List.of(g("minecraft:enderman", 4, speed).withAbilities(ab("enrage", "below", 0.5, "effects", List.of("minecraft:strength:1"))), g("minecraft:shulker", 3)),
                wild(g("minecraft:enderman", 2), 2, 40, 90));
    }

    /** The default table, for tests and for writing the config file. */
    public static Map<String, Plan> defaults() {
        return DEFAULTS;
    }

    /** What is known about a structure (a plan with no guards and the tier's usual hunt target for a structure the table does not know). */
    public static Plan plan(String structureId) {
        Plan p = table.get(structureId);
        return p != null ? p : new Plan("", true, List.of());
    }

    // ------------------------------------------------------------------ the file

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("deutschquest").resolve("threats.json");
    }

    /**
     * Reads config/deutschquest/threats.json (writing it from the defaults first if it does not exist). A file of an older layout is moved to threats.v1.json and
     * replaced, so that the new dangers of the defaults are not hidden by an old copy of them. A broken file is reported and ignored.
     */
    public static void load() {
        Path f = file();
        try {
            if (Files.exists(f)) {
                JsonObject root = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
                int v = versionOf(root);
                if (v >= VERSION) {
                    table = merge(DEFAULTS, root);
                    DeutschQuest.LOGGER.info("[rogue] threats.json read: {} structures", table.size());
                    return;
                }
                Path old = f.resolveSibling("threats.v" + v + ".json");
                Files.move(f, old, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                DeutschQuest.LOGGER.info("[rogue] threats.json was of layout {}; it was moved to {} and a new one written", v, old.getFileName());
            }
            Files.createDirectories(f.getParent());
            Files.writeString(f, toJson(DEFAULTS), StandardCharsets.UTF_8);
            table = DEFAULTS;
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] threats.json could not be used ({}); the built-in dangers are used", e.toString());
            table = DEFAULTS;
        }
    }

    /** The layout version a file says it has; a file without one is of the first layout (4.5.0), which had no abilities, attributes or outer groups. */
    static int versionOf(JsonObject root) {
        return root != null && root.has("_version") && root.get("_version").isJsonPrimitive() ? root.get("_version").getAsInt() : 1;
    }

    static JsonObject guardJson(Guard gd) {
        JsonObject go = new JsonObject();
        go.addProperty("type", gd.type());
        go.addProperty("count", gd.count());
        go.addProperty("health", gd.health());
        go.addProperty("damage", gd.damage());
        JsonArray fx = new JsonArray();
        gd.effects().forEach(fx::add);
        go.add("effects", fx);
        if (!gd.attributes().isEmpty()) {
            JsonArray a = new JsonArray();
            for (Attr at : gd.attributes()) {
                JsonObject ao = new JsonObject();
                ao.addProperty("attribute", at.attribute());
                ao.addProperty(at.op(), at.value());
                a.add(ao);
            }
            go.add("attributes", a);
        }
        if (!gd.equipment().isEmpty()) {
            JsonObject eq = new JsonObject();
            gd.equipment().forEach(eq::addProperty);
            go.add("equipment", eq);
        }
        if (!gd.nbt().isEmpty()) {
            go.addProperty("nbt", gd.nbt());
        }
        if (!gd.name().isEmpty()) {
            go.addProperty("name", gd.name());
        }
        if (!"vanilla".equals(gd.drops())) {
            go.addProperty("drops", gd.drops());
        }
        if (!gd.loot().isEmpty()) {
            go.add("loot", lootJson(gd.loot()));
        }
        if (!gd.abilities().isEmpty()) {
            go.add("abilities", abilitiesJson(gd.abilities()));
        }
        return go;
    }

    static JsonArray lootJson(List<Loot> loot) {
        JsonArray a = new JsonArray();
        for (Loot l : loot) {
            JsonObject lo = new JsonObject();
            lo.addProperty("item", l.item());
            lo.addProperty("min", l.min());
            lo.addProperty("max", l.max());
            lo.addProperty("chance", l.chance());
            a.add(lo);
        }
        return a;
    }

    static JsonArray abilitiesJson(List<Ability> abilities) {
        JsonArray a = new JsonArray();
        for (Ability ab : abilities) {
            JsonObject o = new JsonObject();
            o.addProperty("kind", ab.kind());
            ab.args().entrySet().forEach(e -> o.add(e.getKey(), e.getValue()));
            a.add(o);
        }
        return a;
    }

    /** A guard (or a minion) from its JSON; {@code defaultDrops} is what it drops if the entry does not say. */
    static Guard parseGuard(JsonObject go, String defaultDrops) {
        List<String> fx = new ArrayList<>();
        if (go.has("effects")) {
            go.getAsJsonArray("effects").forEach(x -> fx.add(x.getAsString()));
        }
        List<Attr> attrs = go.has("attributes") ? parseAttributes(go.getAsJsonArray("attributes")) : List.of();
        Map<String, String> eq = new LinkedHashMap<>();
        if (go.has("equipment")) {
            go.getAsJsonObject("equipment").entrySet().forEach(e -> eq.put(e.getKey(), e.getValue().getAsString()));
        }
        List<Loot> loot = new ArrayList<>();
        if (go.has("loot")) {
            for (JsonElement el : go.getAsJsonArray("loot")) {
                JsonObject lo = el.getAsJsonObject();
                int min = lo.has("min") ? lo.get("min").getAsInt() : 1;
                loot.add(new Loot(lo.get("item").getAsString(), min, lo.has("max") ? lo.get("max").getAsInt() : min, lo.has("chance") ? lo.get("chance").getAsDouble() : 1.0));
            }
        }
        List<Ability> abilities = new ArrayList<>();
        if (go.has("abilities")) {
            for (JsonElement el : go.getAsJsonArray("abilities")) {
                JsonObject ao = el.getAsJsonObject().deepCopy();
                String kind = ao.get("kind").getAsString();
                ao.remove("kind");
                abilities.add(new Ability(kind, ao));
            }
        }
        return new Guard(go.get("type").getAsString(), go.has("count") ? go.get("count").getAsInt() : 1, go.has("health") ? go.get("health").getAsDouble() : 1.0,
                go.has("damage") ? go.get("damage").getAsDouble() : 1.0, fx, attrs, eq, go.has("nbt") ? go.get("nbt").getAsString() : "", go.has("name") ? go.get("name").getAsString() : "",
                go.has("drops") ? go.get("drops").getAsString() : defaultDrops, loot, abilities);
    }

    public static String toJson(Map<String, Plan> plans) {
        JsonObject root = new JsonObject();
        root.addProperty("_version", VERSION);
        for (var e : plans.entrySet()) {
            JsonObject o = new JsonObject();
            o.addProperty("hunt", e.getValue().hunt());
            o.addProperty("natives", e.getValue().natives());
            JsonArray gs = new JsonArray();
            for (Guard gd : e.getValue().guards()) {
                gs.add(guardJson(gd));
            }
            o.add("guards", gs);
            if (!e.getValue().wild().isEmpty()) {
                JsonArray ws = new JsonArray();
                for (Wild w : e.getValue().wild()) {
                    JsonObject wo = guardJson(w.mob());
                    wo.addProperty("groups", w.groups());
                    wo.addProperty("from", w.from());
                    wo.addProperty("to", w.to());
                    ws.add(wo);
                }
                o.add("wild", ws);
            }
            root.add(e.getKey(), o);
        }
        return GSON.toJson(root);
    }

    /** The defaults with the entries of an edited file on top (a structure missing from the file keeps its default; a missing field keeps the default's). */
    public static Map<String, Plan> merge(Map<String, Plan> base, JsonObject edited) {
        Map<String, Plan> out = new LinkedHashMap<>(base);
        if (edited == null) {
            return out;
        }
        for (var e : edited.entrySet()) {
            if (!e.getValue().isJsonObject()) {
                continue; // "_version" and anything else that is not a structure
            }
            JsonObject o = e.getValue().getAsJsonObject();
            Plan old = base.getOrDefault(e.getKey(), new Plan("", true, List.of()));
            String hunt = o.has("hunt") ? o.get("hunt").getAsString() : old.hunt();
            boolean natives = o.has("natives") ? o.get("natives").getAsBoolean() : old.natives();
            List<Guard> guards = old.guards();
            if (o.has("guards") && o.get("guards").isJsonArray()) {
                guards = new ArrayList<>();
                for (JsonElement el : o.getAsJsonArray("guards")) {
                    guards.add(parseGuard(el.getAsJsonObject(), "vanilla"));
                }
            }
            List<Wild> wild = old.wild();
            if (o.has("wild") && o.get("wild").isJsonArray()) {
                wild = new ArrayList<>();
                for (JsonElement el : o.getAsJsonArray("wild")) {
                    JsonObject wo = el.getAsJsonObject();
                    wild.add(new Wild(parseGuard(wo, "vanilla"), wo.has("groups") ? wo.get("groups").getAsInt() : 1, wo.has("from") ? wo.get("from").getAsInt() : 30,
                            wo.has("to") ? wo.get("to").getAsInt() : 90));
                }
            }
            out.put(e.getKey(), new Plan(hunt, natives, guards, wild));
        }
        return out;
    }

    // ------------------------------------------------------------------ effects

    /** An effect: its id, its level (counted from 0) and how long it lasts in ticks (-1: as long as the creature lives, or the ability's own default). */
    public record Fx(String id, int level, int ticks) {}

    /** An effect written as "namespace:id", "namespace:id:level" or "namespace:id:level:ticks"; null if it is not one. */
    public static Fx parseFx(String spec) {
        String[] p = spec.split(":");
        try {
            return switch (p.length) {
                case 1 -> new Fx(p[0], 0, -1);
                case 2 -> new Fx(p[0] + ":" + p[1], 0, -1);
                case 3 -> new Fx(p[0] + ":" + p[1], Integer.parseInt(p[2]), -1);
                case 4 -> new Fx(p[0] + ":" + p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                default -> null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** The level of an effect written as in {@link #parseFx}; null if it is not one. {@code level} counts from 0. */
    public static int[] effectLevel(String spec) {
        Fx f = parseFx(spec);
        return f == null ? null : new int[] {f.level()};
    }

    static String effectId(String spec) {
        Fx f = parseFx(spec);
        return f == null ? spec : f.id();
    }

    /** Gives the effects to a creature; {@code ticks} is how long an effect lasts that does not say. */
    static void applyEffects(LivingEntity e, List<String> specs, int ticks, boolean particles) {
        for (String spec : specs) {
            Fx f = parseFx(spec);
            ResourceLocation id = f == null ? null : ResourceLocation.tryParse(f.id());
            MobEffect fx = id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id);
            if (fx == null) {
                DeutschQuest.LOGGER.warn("[rogue] threats: unknown effect {}", spec);
                continue;
            }
            e.addEffect(new MobEffectInstance(fx, f.ticks() > 0 ? f.ticks() : ticks, f.level(), false, particles));
        }
    }

    // ------------------------------------------------------------------ what may spawn

    /** The open run: where its structures are and which creatures those structures spawn by themselves. */
    private static volatile List<BoundingBox> boxes = List.of();
    private static volatile Set<EntityType<?>> natives = Set.of();

    /** Called when a mission is set up or taken up again: remembers the structure's box and its own spawns. */
    public static void begin(Structure structure, BoundingBox where, String structureId) {
        beginAll(List.<Object[]>of(new Object[] {structure, where, structureId}));
    }

    /** The same for an exploration with several structures: each entry is {Structure, BoundingBox, String id}. */
    public static void beginAll(List<Object[]> sites) {
        Set<EntityType<?>> set = new HashSet<>();
        List<BoundingBox> all = new ArrayList<>();
        for (Object[] s : sites) {
            Structure structure = (Structure) s[0];
            if (plan((String) s[2]).natives()) {
                for (var o : structure.spawnOverrides().values()) {
                    o.spawns().unwrap().forEach(d -> set.add(d.type));
                }
            }
            all.add((BoundingBox) s[1]);
        }
        natives = set;
        boxes = all;
    }

    public static void end() {
        boxes = List.of();
        natives = Set.of();
        Abilities.clear();
    }

    private static boolean byItself(MobSpawnType t) {
        return switch (t) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT, EVENT, JOCKEY -> true;
            default -> false;
        };
    }

    /**
     * True if a spawn in an expedition dimension has to be stopped: a hostile creature that appears by itself (not from a spawner, a shrieker, the structure's
     * own pieces, an egg or a command) unless the structure itself is known for it and it appears inside the structure.
     */
    public static boolean blocks(Mob m, MobSpawnType type, double x, double y, double z) {
        if (!(m instanceof Enemy) || !byItself(type)) {
            return false;
        }
        if ((type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION) && natives.contains(m.getType())) {
            BlockPos at = BlockPos.containing(x, y, z);
            for (BoundingBox b : boxes) {
                if (b.isInside(at)) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ placing

    /** The hunt target's entity id for a structure ("" if the table has none: the tier's usual pool is used then). */
    public static String huntOf(String structureId) {
        return plan(structureId).hunt();
    }

    /** An item as a command writes it ("minecraft:iron_sword{Damage:5}"); null if it is not one. */
    static ItemStack parseItem(String spec) {
        try {
            var r = ItemParser.parseForItem(BuiltInRegistries.ITEM.asLookup(), new StringReader(spec));
            ItemStack s = new ItemStack(r.item(), 1);
            if (r.nbt() != null) {
                s.setTag(r.nbt());
            }
            return s;
        } catch (CommandSyntaxException | RuntimeException e) {
            return null;
        }
    }

    static EquipmentSlot slotOf(String name) {
        return switch (name) {
            case "mainhand" -> EquipmentSlot.MAINHAND;
            case "offhand" -> EquipmentSlot.OFFHAND;
            case "head", "helmet" -> EquipmentSlot.HEAD;
            case "chest", "chestplate" -> EquipmentSlot.CHEST;
            case "legs", "leggings" -> EquipmentSlot.LEGS;
            case "feet", "boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    /**
     * Makes a creature from its description, standing at {@code at}, not yet in the level (the caller adds it). Order matters: NBT first (it may carry anything),
     * then name, equipment, attributes, effects, and last the tags and abilities, so that what the description says wins over what the creature spawned with.
     * Returns null if the creature is unknown (which is logged).
     */
    public static Mob create(ServerLevel level, Guard gd, BlockPos at, boolean minion) {
        ResourceLocation id = ResourceLocation.tryParse(gd.type());
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            DeutschQuest.LOGGER.warn("[rogue] threats: unknown creature {}", gd.type());
            return null;
        }
        if (!(BuiltInRegistries.ENTITY_TYPE.get(id).create(level) instanceof Mob m)) {
            return null;
        }
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Random(at.asLong()).nextFloat() * 360f, 0f);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), minion ? MobSpawnType.MOB_SUMMONED : MobSpawnType.EVENT, null, null);
        if (!gd.nbt().isEmpty()) {
            try {
                CompoundTag cur = m.saveWithoutId(new CompoundTag());
                cur.merge(TagParser.parseTag(gd.nbt()));
                m.load(cur);
            } catch (CommandSyntaxException | RuntimeException e) {
                DeutschQuest.LOGGER.warn("[rogue] threats: the NBT of {} could not be used: {}", gd.type(), e.toString());
            }
        }
        if (!gd.name().isEmpty()) {
            m.setCustomName(Component.literal(gd.name()));
            m.setCustomNameVisible(true);
        }
        for (var en : gd.equipment().entrySet()) {
            EquipmentSlot slot = slotOf(en.getKey());
            ItemStack item = slot == null ? null : parseItem(en.getValue());
            if (item == null) {
                DeutschQuest.LOGGER.warn("[rogue] threats: equipment {}={} of {} is not usable", en.getKey(), en.getValue(), gd.type());
                continue;
            }
            m.setItemSlot(slot, item);
            m.setDropChance(slot, 0f); // gear that the table hands out is not a loot source
        }
        scale(m, Attributes.MAX_HEALTH, gd.health());
        scale(m, Attributes.ATTACK_DAMAGE, gd.damage());
        applyAttributes(m, gd.attributes(), gd.type());
        m.setHealth(m.getMaxHealth());
        applyEffects(m, gd.effects(), Integer.MAX_VALUE, false);
        if (m instanceof net.minecraft.world.entity.monster.Zombie || m instanceof net.minecraft.world.entity.monster.AbstractSkeleton) {
            m.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false)); // the sun must not do the guards' work
        }
        m.setPersistenceRequired();
        m.addTag(minion ? Abilities.MINION : "dq_guard");
        if ("none".equals(gd.drops())) {
            m.addTag(Abilities.NO_DROPS);
        }
        if (!gd.loot().isEmpty()) {
            m.getPersistentData().putString(Abilities.LOOT, lootJson(gd.loot()).toString());
        }
        if (!gd.abilities().isEmpty()) {
            m.addTag(Abilities.TAG);
            m.getPersistentData().putString(Abilities.DATA, abilitiesJson(gd.abilities()).toString());
            m.getPersistentData().putIntArray(Abilities.HOME, new int[] {at.getX(), at.getY(), at.getZ()});
        }
        return m;
    }

    /**
     * Places a structure's guards in it: the first near the middle (where the objective is), the others further out the more there are. Returns how many were
     * placed. {@code spots} are the standable places found by the caller, nearest the middle first.
     */
    public static int place(ServerLevel level, String structureId, int tier, List<BlockPos> spots) {
        return place(level, plan(structureId), tier, spots);
    }

    /** The guards made by the last {@link #place}, so that a caller can hand something to them. */
    static final List<Mob> lastGuards = new ArrayList<>();

    /** A plan with its counts, health and damage changed (the campaign's variants and a recovery make a structure's table easier or harder). */
    static Plan scaled(Plan p, double count, double health, double damage) {
        List<Guard> guards = new ArrayList<>();
        for (Guard g : p.guards()) {
            guards.add(scaled(g, count, health, damage));
        }
        List<Wild> wild = new ArrayList<>();
        for (Wild w : p.wild()) {
            wild.add(new Wild(scaled(w.mob(), count, health, damage), w.groups(), w.from(), w.to()));
        }
        return new Plan(p.hunt(), p.natives(), guards, wild);
    }

    private static Guard scaled(Guard g, double count, double health, double damage) {
        return new Guard(g.type(), Math.max(1, (int) Math.round(g.count() * count)), g.health() * health, g.damage() * damage, g.effects(), g.attributes(), g.equipment(), g.nbt(), g.name(), g.drops(), g.loot(), g.abilities());
    }

    public static int place(ServerLevel level, Plan plan, int tier, List<BlockPos> spots) {
        lastGuards.clear();
        int placed = 0;
        int next = 0;
        for (Guard gd : plan.guards()) {
            for (int i = 0; i < Math.max(0, gd.count()); i++) {
                if (spots.isEmpty()) {
                    return placed;
                }
                Mob m = create(level, gd.withCount(1), spots.get(next++ % spots.size()), false);
                if (m == null) {
                    break;
                }
                level.addFreshEntity(m);
                lastGuards.add(m);
                placed++;
            }
        }
        return placed;
    }

    /** Where the wild creatures of the last mission were put (for tests and the log). */
    static final List<BlockPos> lastWild = new ArrayList<>();

    /**
     * Places a structure's wild groups in the fenced land around it: each group a few blocks apart from itself, between its two distances from the structure's
     * middle, never inside the structure's footprint, never in the outer twelve blocks of the border and never within 28 blocks of where the player lands. Returns how many creatures were placed.
     */
    public static int placeWild(ServerLevel level, String structureId, BoundingBox where, BlockPos center, double half, BlockPos landing) {
        lastWild.clear();
        return placeWild(level, plan(structureId), where, center, half, landing);
    }

    public static int placeWild(ServerLevel level, Plan plan, BoundingBox where, BlockPos center, double half, BlockPos landing) {
        Random rnd = new Random(center.asLong() ^ 0x5DEECE66DL);
        double inner = Math.max(where.getXSpan(), where.getZSpan()) / 2.0 + 10;
        double outer = half - 12;
        int placed = 0;
        for (Wild w : plan.wild()) {
            double from = Math.max(w.from(), inner);
            double to = Math.min(Math.max(w.to(), from + 1), outer);
            if (to < from) {
                continue;
            }
            for (int gi = 0; gi < Math.max(0, w.groups()); gi++) {
                BlockPos spot = null;
                for (int tries = 0; tries < 40 && spot == null; tries++) {
                    double rad = from + rnd.nextDouble() * (to - from);
                    double a = rnd.nextDouble() * Math.PI * 2;
                    int x = center.getX() + (int) (Math.cos(a) * rad);
                    int z = center.getZ() + (int) (Math.sin(a) * rad);
                    BlockPos g = Ground.floor(level, x, z, center.getY());
                    if (g != null && level.getBlockState(g.below()).getFluidState().isEmpty() && (landing == null || g.distSqr(landing) >= 28 * 28)) { // not where the player arrives
                        spot = g;
                    }
                }
                if (spot == null) {
                    continue;
                }
                for (int i = 0; i < Math.max(0, w.mob().count()); i++) {
                    BlockPos at = spot.offset(rnd.nextInt(5) - 2, 0, rnd.nextInt(5) - 2);
                    BlockPos g = Ground.floor(level, at.getX(), at.getZ(), spot.getY());
                    Mob m = create(level, w.mob().withCount(1), g != null && Math.abs(g.getY() - spot.getY()) <= 3 ? g : spot, false);
                    if (m != null) {
                        level.addFreshEntity(m);
                        lastWild.add(m.blockPosition());
                        placed++;
                    }
                }
            }
        }
        return placed;
    }

    /** Attribute changes as a JSON array of {@code {"attribute": "...", "mul"|"add"|"set": n}}. */
    static List<Attr> parseAttributes(JsonArray arr) {
        List<Attr> attrs = new ArrayList<>();
        for (JsonElement el : arr) {
            JsonObject ao = el.getAsJsonObject();
            String op = ao.has("add") ? "add" : ao.has("set") ? "set" : "mul";
            attrs.add(new Attr(ao.get("attribute").getAsString(), op, ao.get(op).getAsDouble()));
        }
        return attrs;
    }

    /** Changes the attributes of a creature; one it does not have (a zombie has no flying speed) is skipped with a note in the log. */
    static void applyAttributes(Mob m, List<Attr> list, String label) {
        for (Attr a : list) {
            ResourceLocation aid = ResourceLocation.tryParse(a.attribute());
            Attribute attr = aid == null ? null : BuiltInRegistries.ATTRIBUTE.get(aid);
            AttributeInstance inst = attr == null ? null : m.getAttribute(attr);
            if (inst == null) {
                DeutschQuest.LOGGER.info("[rogue] threats: {} has no attribute {} (ignored)", label, a.attribute());
                continue;
            }
            switch (a.op()) {
                case "add" -> inst.setBaseValue(inst.getBaseValue() + a.value());
                case "set" -> inst.setBaseValue(a.value());
                default -> inst.setBaseValue(inst.getBaseValue() * a.value());
            }
        }
    }

    private static void scale(Mob m, Attribute a, double by) {
        var inst = m.getAttribute(a);
        if (inst != null && by != 1.0) {
            inst.setBaseValue(inst.getBaseValue() * by);
        }
    }
}
