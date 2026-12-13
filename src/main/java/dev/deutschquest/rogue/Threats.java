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

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * What a mission is dangerous with. The expedition land is ordinary world generation, and ordinary world generation fills it with creatures that have nothing to do
 * with the place: zombies and creepers on the surface, spiders in every cave, whatever another mod adds. That made the difficulty random. Here the rule is:
 * <ul>
 * <li>no hostile creature appears by itself in the expedition dimension, except the ones the structure itself is known for (its spawn overrides: blazes in a
 * fortress, guardians at a monument, witches at a hut) and only inside the structure, and except those of spawner blocks, shriekers and the structure's own
 * pieces;</li>
 * <li>each structure has its <em>guards</em>: which creature, how many, which effects they carry, and which creature is the hunt target. They are placed when the
 * mission is set up.</li>
 * </ul>
 * The table below holds the defaults; {@code config/deutschquest/threats.json} is written from it and can be edited (no restart of the world is needed, only of the
 * game), so a different danger for a place is one line.
 */
public final class Threats {
    /** A group of guards: an entity id, how many, multipliers for health and attack damage, and effects as "namespace:id:level" (level 0 is the first). */
    public record Guard(String type, int count, double health, double damage, List<String> effects) {}

    /** The danger of one structure: the hunt target, whether the structure's own natural spawns stay, and the guards. */
    public record Plan(String hunt, boolean natives, List<Guard> guards) {}

    private static final Map<String, Plan> DEFAULTS = new LinkedHashMap<>();
    private static Map<String, Plan> table = DEFAULTS;

    private Threats() {}

    private static Guard g(String type, int count, String... effects) {
        return new Guard(type, count, 1.0, 1.0, List.of(effects));
    }

    private static void add(String id, String hunt, boolean natives, Guard... guards) {
        DEFAULTS.put("minecraft:" + id, new Plan(hunt, natives, List.of(guards)));
    }

    static {
        String speed = "minecraft:speed:0";
        String strength = "minecraft:strength:0";
        String resist = "minecraft:resistance:0";
        // villages: a settlement under siege
        add("village_plains", "minecraft:vindicator", false, g("minecraft:zombie", 5, speed), g("minecraft:pillager", 2));
        add("village_desert", "minecraft:vindicator", false, g("minecraft:husk", 6, speed), g("minecraft:pillager", 2));
        add("village_savanna", "minecraft:vindicator", false, g("minecraft:zombie", 4, speed), g("minecraft:vindicator", 2));
        add("village_snowy", "minecraft:vindicator", false, g("minecraft:stray", 5), g("minecraft:zombie", 3));
        add("village_taiga", "minecraft:vindicator", false, g("minecraft:zombie", 5, speed), g("minecraft:pillager", 2));
        add("pillager_outpost", "minecraft:ravager", false, g("minecraft:pillager", 6), g("minecraft:vindicator", 2, strength));
        add("mansion", "minecraft:evoker", true, g("minecraft:vindicator", 5, strength), g("minecraft:evoker", 2), g("minecraft:pillager", 2, speed));
        add("stronghold", "minecraft:enderman", true, g("minecraft:silverfish", 6, "minecraft:speed:1"), g("minecraft:zombie", 4, resist), g("minecraft:skeleton", 3));
        add("mineshaft", "minecraft:spider", true, g("minecraft:cave_spider", 6), g("minecraft:spider", 3, speed), g("minecraft:skeleton", 3), g("minecraft:zombie", 3));
        add("mineshaft_mesa", "minecraft:spider", true, g("minecraft:cave_spider", 6), g("minecraft:spider", 3, speed), g("minecraft:skeleton", 4), g("minecraft:zombie", 3));
        add("monument", "minecraft:elder_guardian", true, g("minecraft:guardian", 4, resist));
        add("ocean_ruin_cold", "minecraft:drowned", true, g("minecraft:drowned", 5, speed));
        add("ocean_ruin_warm", "minecraft:drowned", true, g("minecraft:drowned", 5, speed));
        add("shipwreck", "minecraft:drowned", false, g("minecraft:drowned", 5, resist));
        add("shipwreck_beached", "minecraft:zombie", false, g("minecraft:drowned", 3, resist), g("minecraft:zombie", 2, speed));
        add("buried_treasure", "minecraft:zombie", false, g("minecraft:skeleton", 3, speed), g("minecraft:zombie", 3));
        add("desert_pyramid", "minecraft:husk", true, g("minecraft:husk", 5, strength), g("minecraft:skeleton", 2, speed));
        add("jungle_pyramid", "minecraft:skeleton", true, g("minecraft:skeleton", 4, strength), g("minecraft:spider", 3, speed));
        add("igloo", "minecraft:stray", true, g("minecraft:stray", 4), g("minecraft:zombie", 2));
        add("swamp_hut", "minecraft:witch", true, g("minecraft:witch", 2), g("minecraft:zombie", 3, speed));
        for (String portal : new String[] {"ruined_portal", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_swamp", "ruined_portal_mountain", "ruined_portal_ocean"}) {
            add(portal, "minecraft:piglin_brute", false, g("minecraft:zombified_piglin", 4, strength), g("minecraft:piglin", 2));
        }
        add("ruined_portal_nether", "minecraft:piglin_brute", false, g("minecraft:piglin", 3), g("minecraft:wither_skeleton", 2, strength));
        add("ancient_city", "minecraft:wither_skeleton", true, g("minecraft:wither_skeleton", 3, resist), g("minecraft:stray", 3, speed));
        add("trail_ruins", "minecraft:zombie", true, g("minecraft:zombie", 4, speed), g("minecraft:skeleton", 2, strength));
        add("fortress", "minecraft:blaze", true, g("minecraft:blaze", 3), g("minecraft:wither_skeleton", 4, resist));
        add("bastion_remnant", "minecraft:piglin_brute", true, g("minecraft:piglin_brute", 5, strength), g("minecraft:piglin", 3, resist), g("minecraft:hoglin", 2));
        add("nether_fossil", "minecraft:wither_skeleton", false, g("minecraft:skeleton", 4, speed));
        add("end_city", "minecraft:enderman", true, g("minecraft:enderman", 4, speed), g("minecraft:shulker", 3));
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

    /** Reads config/deutschquest/threats.json (writing it from the defaults first if it does not exist). A broken file is reported and ignored. */
    public static void load() {
        Path f = file();
        try {
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                Files.writeString(f, toJson(DEFAULTS), StandardCharsets.UTF_8);
                table = DEFAULTS;
                return;
            }
            table = merge(DEFAULTS, GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class));
            DeutschQuest.LOGGER.info("[rogue] threats.json read: {} structures", table.size());
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] threats.json could not be used ({}); the built-in dangers are used", e.toString());
            table = DEFAULTS;
        }
    }

    public static String toJson(Map<String, Plan> plans) {
        JsonObject root = new JsonObject();
        for (var e : plans.entrySet()) {
            JsonObject o = new JsonObject();
            o.addProperty("hunt", e.getValue().hunt());
            o.addProperty("natives", e.getValue().natives());
            JsonArray gs = new JsonArray();
            for (Guard gd : e.getValue().guards()) {
                JsonObject go = new JsonObject();
                go.addProperty("type", gd.type());
                go.addProperty("count", gd.count());
                go.addProperty("health", gd.health());
                go.addProperty("damage", gd.damage());
                JsonArray fx = new JsonArray();
                gd.effects().forEach(fx::add);
                go.add("effects", fx);
                gs.add(go);
            }
            o.add("guards", gs);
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
                continue;
            }
            JsonObject o = e.getValue().getAsJsonObject();
            Plan old = base.getOrDefault(e.getKey(), new Plan("", true, List.of()));
            String hunt = o.has("hunt") ? o.get("hunt").getAsString() : old.hunt();
            boolean natives = o.has("natives") ? o.get("natives").getAsBoolean() : old.natives();
            List<Guard> guards = old.guards();
            if (o.has("guards") && o.get("guards").isJsonArray()) {
                guards = new ArrayList<>();
                for (JsonElement el : o.getAsJsonArray("guards")) {
                    JsonObject go = el.getAsJsonObject();
                    List<String> fx = new ArrayList<>();
                    if (go.has("effects")) {
                        go.getAsJsonArray("effects").forEach(x -> fx.add(x.getAsString()));
                    }
                    guards.add(new Guard(go.get("type").getAsString(), go.has("count") ? go.get("count").getAsInt() : 1,
                            go.has("health") ? go.get("health").getAsDouble() : 1.0, go.has("damage") ? go.get("damage").getAsDouble() : 1.0, fx));
                }
            }
            out.put(e.getKey(), new Plan(hunt, natives, guards));
        }
        return out;
    }

    /** An effect written as "namespace:id" or "namespace:id:level"; null if it is not one. {@code level} counts from 0. */
    public static int[] effectLevel(String spec) {
        int last = spec.lastIndexOf(':');
        if (last > spec.indexOf(':')) {
            try {
                return new int[] {Integer.parseInt(spec.substring(last + 1))};
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new int[] {0};
    }

    static String effectId(String spec) {
        int first = spec.indexOf(':');
        int last = spec.lastIndexOf(':');
        return last > first ? spec.substring(0, last) : spec;
    }

    // ------------------------------------------------------------------ what may spawn

    /** The open run: where its structure is and which creatures that structure spawns by itself. */
    private static volatile BoundingBox box;
    private static volatile Set<EntityType<?>> natives = Set.of();

    /** Called when a mission is set up or taken up again: remembers the structure's box and its own spawns. */
    public static void begin(Structure structure, BoundingBox where, String structureId) {
        Set<EntityType<?>> set = new HashSet<>();
        if (plan(structureId).natives()) {
            for (var o : structure.spawnOverrides().values()) {
                o.spawns().unwrap().forEach(d -> set.add(d.type));
            }
        }
        natives = set;
        box = where;
    }

    public static void end() {
        box = null;
        natives = Set.of();
    }

    private static boolean byItself(MobSpawnType t) {
        return switch (t) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT, EVENT, JOCKEY -> true;
            default -> false;
        };
    }

    /**
     * True if a spawn in the expedition dimension has to be stopped: a hostile creature that appears by itself (not from a spawner, a shrieker, the structure's
     * own pieces, an egg or a command) unless the structure itself is known for it and it appears inside the structure.
     */
    public static boolean blocks(Mob m, MobSpawnType type, double x, double y, double z) {
        if (!(m instanceof Enemy) || !byItself(type)) {
            return false;
        }
        BoundingBox b = box;
        if (b != null && (type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION) && natives.contains(m.getType()) && b.isInside(BlockPos.containing(x, y, z))) {
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ placing the guards

    /** The hunt target's entity id for a structure ("" if the table has none: the tier's usual pool is used then). */
    public static String huntOf(String structureId) {
        return plan(structureId).hunt();
    }

    private static MobEffect effect(String spec) {
        ResourceLocation id = ResourceLocation.tryParse(effectId(spec));
        return id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id);
    }

    /**
     * Places a structure's guards in it: the first near the middle (where the objective is), the others further out the more there are. Returns how many were
     * placed. {@code spots} are the standable places found by the caller, nearest the middle first.
     */
    public static int place(ServerLevel level, String structureId, int tier, List<BlockPos> spots) {
        Plan plan = plan(structureId);
        int placed = 0;
        int next = 0;
        for (Guard gd : plan.guards()) {
            ResourceLocation id = ResourceLocation.tryParse(gd.type());
            if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                DeutschQuest.LOGGER.warn("[rogue] threats: unknown creature {} for {}", gd.type(), structureId);
                continue;
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
            for (int i = 0; i < Math.max(0, gd.count()); i++) {
                if (spots.isEmpty()) {
                    return placed;
                }
                BlockPos at = spots.get(next++ % spots.size());
                if (!(type.create(level) instanceof Mob m)) {
                    break;
                }
                m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Random(at.asLong()).nextFloat() * 360f, 0f);
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                m.setPersistenceRequired();
                m.addTag("dq_guard");
                scale(m, Attributes.MAX_HEALTH, gd.health());
                m.setHealth(m.getMaxHealth());
                scale(m, Attributes.ATTACK_DAMAGE, gd.damage());
                for (String spec : gd.effects()) {
                    MobEffect fx = effect(spec);
                    int[] lv = effectLevel(spec);
                    if (fx != null && lv != null) {
                        m.addEffect(new MobEffectInstance(fx, Integer.MAX_VALUE, lv[0], false, false));
                    }
                }
                if (m instanceof net.minecraft.world.entity.monster.Zombie || m instanceof net.minecraft.world.entity.monster.AbstractSkeleton) {
                    m.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false)); // the sun must not do the guards' work
                }
                level.addFreshEntity(m);
                placed++;
            }
        }
        return placed;
    }

    private static void scale(Mob m, net.minecraft.world.entity.ai.attributes.Attribute a, double by) {
        var inst = m.getAttribute(a);
        if (inst != null && by != 1.0) {
            inst.setBaseValue(inst.getBaseValue() * by);
        }
    }
}
