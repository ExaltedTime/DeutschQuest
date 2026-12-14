package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.deutschquest.DeutschQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;

/**
 * Floating captions in the camp: a name above every building and above every block that does something ("Einsatztafel · Aufträge annehmen"), so that nobody has to
 * guess what a house is for. They are text display entities of the game itself (no sign, no armour stand), turned to face whoever looks.
 *
 * What should exist is kept in {@link RogueData#labels}; {@link #keep} makes the world match it (one entity per label, none left over from an earlier layout), which
 * also copes with entities that load a little after their chunk.
 */
public final class Labels {
    public static final String TAG = "dq_label";
    private static final String KEY = "dq_key:";
    private static final String SCALE = "dq_scale:";

    private Labels() {}

    /** A caption to be shown: a unique key, where, a title and up to a few lines below it, and a scale (1 is name-tag size). */
    private record Spec(String key, double x, double y, double z, String title, String lines, float scale) {
        String stamp() {
            return key + ":" + Integer.toHexString(("v2|" + title + "|" + lines + "|" + scale + "|" + x + "|" + y + "|" + z).hashCode());
        }
    }

    // ------------------------------------------------------------------ what should be there

    /** Forgets every label of the camp (call before a rebuild; the entities are removed by the next {@link #keep}). */
    static void reset(RogueData d) {
        d.labels = new ListTag();
        d.setDirty();
    }

    /** Drops the caption with this key from the list (the entity goes with the next {@link #keep}); used when a caption's words change. */
    static void remove(RogueData d, String key) {
        for (int i = d.labels.size() - 1; i >= 0; i--) {
            if (((CompoundTag) d.labels.get(i)).getString("key").equals(key)) {
                d.labels.remove(i);
            }
        }
        d.setDirty();
    }

    /** A caption above a building's door or a station block. */
    static void add(RogueData d, String key, BlockPos at, double dy, String title, String lines, float scale) {
        CompoundTag t = new CompoundTag();
        t.putString("key", key);
        t.putDouble("x", at.getX() + 0.5);
        t.putDouble("y", at.getY() + dy);
        t.putDouble("z", at.getZ() + 0.5);
        t.putString("title", title);
        t.putString("lines", lines);
        t.putFloat("scale", scale);
        d.labels.add(t);
        d.setDirty();
    }

    private static List<Spec> specs(RogueData d) {
        List<Spec> out = new ArrayList<>();
        for (Tag el : d.labels) {
            CompoundTag t = (CompoundTag) el;
            out.add(new Spec(t.getString("key"), t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getString("title"), t.getString("lines"), t.getFloat("scale")));
        }
        return out;
    }

    // ------------------------------------------------------------------ making the world match

    /** Spawns the labels that are missing and removes duplicates and leftovers, in the loaded part of the camp. Called after a build and now and then while someone is there. */
    public static void keep(MinecraftServer server) {
        ServerLevel camp = Camp.level(server);
        if (camp == null) {
            return;
        }
        RogueData d = RogueData.get(server);
        List<Spec> want = specs(d);
        Set<String> stamps = new HashSet<>();
        for (Spec s : want) {
            stamps.add(s.stamp());
        }
        List<Entity> have = new ArrayList<>();
        for (Entity e : camp.getAllEntities()) {
            if (e.getTags().contains(TAG)) {
                have.add(e);
            }
        }
        Set<String> seen = new HashSet<>();
        for (Entity e : have) {
            String stamp = null;
            for (String t : e.getTags()) {
                if (t.startsWith(KEY)) {
                    stamp = t.substring(KEY.length());
                }
            }
            if (stamp == null || !stamps.contains(stamp) || !seen.add(stamp)) {
                e.discard(); // from an earlier layout, changed, or a second copy
            }
        }
        for (Spec s : want) {
            if (!seen.contains(s.stamp()) && camp.isLoaded(BlockPos.containing(s.x(), s.y(), s.z()))) {
                spawn(camp, s);
            }
        }
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) {
            l.add(FloatTag.valueOf(f));
        }
        return l;
    }

    private static void spawn(ServerLevel l, Spec s) {
        spawn(l, s, 0.9f);
    }

    /** A caption that is not part of the camp's list (the gallery's names): visible from far away, never touched by {@link #keep}. */
    static void floating(ServerLevel l, double x, double y, double z, String title, String lines, float scale) {
        spawn(l, new Spec("gallery", x, y, z, title, lines, scale), 6.0f);
    }

    private static void spawn(ServerLevel l, Spec s, float viewRange) {
        try {
            MutableComponent text = Component.literal(s.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            if (!s.lines().isEmpty()) {
                text.append(Component.literal("\n" + s.lines()).withStyle(style -> style.withBold(false).withColor(ChatFormatting.WHITE)));
            }
            CompoundTag t = new CompoundTag();
            t.putString("id", "minecraft:text_display");
            ListTag pos = new ListTag();
            pos.add(DoubleTag.valueOf(s.x()));
            pos.add(DoubleTag.valueOf(s.y()));
            pos.add(DoubleTag.valueOf(s.z()));
            t.put("Pos", pos);
            t.putString("text", Component.Serializer.toJson(text));
            t.putString("billboard", "center");
            t.putString("alignment", "center");
            t.putInt("line_width", 260);
            t.putInt("background", 0x90101010);
            t.putFloat("view_range", viewRange);
            CompoundTag tr = new CompoundTag();
            tr.put("translation", floats(0, 0, 0));
            tr.put("left_rotation", floats(0, 0, 0, 1));
            tr.put("right_rotation", floats(0, 0, 0, 1));
            tr.put("scale", floats(s.scale(), s.scale(), s.scale()));
            t.put("transformation", tr);
            ListTag tags = new ListTag();
            tags.add(StringTag.valueOf(TAG));
            tags.add(StringTag.valueOf(KEY + s.stamp()));
            tags.add(StringTag.valueOf(SCALE + s.scale()));
            t.put("Tags", tags);
            Entity e = EntityType.loadEntityRecursive(t, l, x -> x);
            if (e != null) {
                l.addFreshEntity(e);
            }
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.warn("[rogue] label {} could not be made: {}", s.key(), ex.toString());
        }
    }

    // ------------------------------------------------------------------ smaller when close

    /** From this distance (blocks) on a caption has its full size; at {@link #NEAR} or closer it is as small as it gets. Only very close does it shrink. */
    static final double FULL = 5.0;
    static final double NEAR = 2.0;
    static final float SMALLEST = 0.45f;

    /** How big a caption is, as a fraction of its size, for someone this far from it (1 beyond {@link #FULL}, {@link #SMALLEST} at {@link #NEAR} and closer, a straight line between). */
    static float factor(double distance) {
        if (distance >= FULL) {
            return 1f;
        }
        if (distance <= NEAR) {
            return SMALLEST;
        }
        return (float) (SMALLEST + (1 - SMALLEST) * (distance - NEAR) / (FULL - NEAR));
    }

    /** The size each caption was last set to, by entity (what is on the entity when this game starts is read once). */
    private static final java.util.Map<java.util.UUID, Float> CURRENT = new java.util.HashMap<>();

    private static float baseScale(Entity e) {
        for (String t : e.getTags()) {
            if (t.startsWith(SCALE)) {
                try {
                    return Float.parseFloat(t.substring(SCALE.length()));
                } catch (NumberFormatException ex) {
                    return 0f;
                }
            }
        }
        return 0f;
    }

    private static float scaleOnEntity(Entity e, float fallback) {
        CompoundTag t = e.saveWithoutId(new CompoundTag());
        ListTag sc = t.getCompound("transformation").getList("scale", Tag.TAG_FLOAT);
        return sc.size() == 3 ? sc.getFloat(0) : fallback;
    }

    /**
     * Called a few times a second: the captions near a player shrink as the player comes close (a name over a door is fine from afar, but right in front of it, it
     * fills the screen). Only the text display entities of the camp that are within reach of someone are looked at.
     */
    public static void fit(MinecraftServer server) {
        ServerLevel camp = Camp.level(server);
        if (camp == null || camp.players().isEmpty()) {
            return;
        }
        for (Entity e : camp.getAllEntities()) {
            if (!(e instanceof net.minecraft.world.entity.Display.TextDisplay) || !e.getTags().contains(TAG)) {
                continue;
            }
            float base = baseScale(e);
            if (base <= 0f) {
                continue;
            }
            double nearest = Double.MAX_VALUE;
            for (net.minecraft.server.level.ServerPlayer p : camp.players()) {
                nearest = Math.min(nearest, p.getEyePosition().distanceTo(e.position()));
            }
            float want = base * factor(nearest);
            float have = CURRENT.computeIfAbsent(e.getUUID(), k -> scaleOnEntity(e, base));
            if (Math.abs(have - want) < 0.02f && !(want == base && have != base)) {
                continue;
            }
            CompoundTag t = e.saveWithoutId(new CompoundTag());
            CompoundTag tr = t.getCompound("transformation");
            tr.put("scale", floats(want, want, want));
            t.put("transformation", tr);
            t.putInt("interpolation_duration", 4);
            t.putInt("start_interpolation", 0);
            e.load(t);
            CURRENT.put(e.getUUID(), want);
        }
        if (CURRENT.size() > 400) {
            CURRENT.clear();
        }
    }

    /** The smallest scale of the captions within {@code r} blocks of a position, 0 if there are none (used by the self-test). */
    static float scaleNear(ServerLevel l, BlockPos p, double r) {
        float min = 0f;
        for (Entity e : l.getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 2), x -> x.getTags().contains(TAG))) {
            float sc = scaleOnEntity(e, baseScale(e));
            min = min == 0f ? sc : Math.min(min, sc);
        }
        return min;
    }

    /** True if any label entity is near the position (used by the self-test). */
    static boolean near(ServerLevel l, BlockPos p, double r) {
        return !l.getEntitiesOfClass(Entity.class, new AABB(p).inflate(r), e -> e.getTags().contains(TAG)).isEmpty();
    }
}
