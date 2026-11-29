package dev.deutschquest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Progress gates: parts of the game that stay locked until the player has passed a German exam
 * (and optionally did some real work today). Gates are data driven (JSON), so they can lock
 * modded blocks, mobs, dimensions and items too.
 */
public final class Gates {
    public record ItemOnBlock(String item, String block) {}

    public record Gate(
            String id,
            String name,
            Set<String> breakBlocks,
            Set<String> useBlocks,
            Set<String> useEntities,
            Set<String> dimensions,
            List<ItemOnBlock> itemOnBlock,
            int needFocusMinutes,
            boolean needDailyGoal,
            int needWins) {}

    public static final Map<String, Gate> GATES = new LinkedHashMap<>();
    private static final Set<String> DISABLED = new HashSet<>();
    private static final Map<UUID, Long> LAST_NOTE = new HashMap<>();
    private static boolean loaded = false;

    private Gates() {}

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (InputStream in = Gates.class.getResourceAsStream("/data/deutschquest/deutschquest/gates/vanilla.json")) {
            if (in != null) {
                loadJson(new InputStreamReader(in, StandardCharsets.UTF_8), "vanilla.json");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read vanilla gates", e);
        }
    }

    /** Loads a gate file. Bad files are skipped with a warning. */
    public static void loadJson(Reader reader, String source) {
        try {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("disable")) {
                for (JsonElement e : root.getAsJsonArray("disable")) {
                    DISABLED.add(e.getAsString());
                    GATES.remove(e.getAsString());
                }
            }
            if (root.has("gates")) {
                for (JsonElement e : root.getAsJsonArray("gates")) {
                    Gate g = parseGate(e.getAsJsonObject());
                    if (!DISABLED.contains(g.id())) {
                        GATES.put(g.id(), g);
                    }
                }
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("Skipping gate file {}: {}", source, e.toString());
        }
    }

    private static Gate parseGate(JsonObject o) {
        String id = o.get("id").getAsString();
        Set<String> breakBlocks = set(o, "breakBlocks");
        Set<String> useBlocks = set(o, "useBlocks");
        Set<String> both = set(o, "blocks");
        breakBlocks.addAll(both);
        useBlocks.addAll(both);
        List<ItemOnBlock> pairs = new ArrayList<>();
        if (o.has("itemOnBlock")) {
            for (JsonElement e : o.getAsJsonArray("itemOnBlock")) {
                JsonObject p = e.getAsJsonObject();
                pairs.add(new ItemOnBlock(p.get("item").getAsString(), p.get("block").getAsString()));
            }
        }
        return new Gate(id, o.has("name") ? o.get("name").getAsString() : id, breakBlocks, useBlocks,
                set(o, "useEntities"), set(o, "dimensions"), pairs,
                o.has("needFocusMinutes") ? o.get("needFocusMinutes").getAsInt() : 0,
                o.has("needDailyGoal") && o.get("needDailyGoal").getAsBoolean(),
                o.has("needWins") ? o.get("needWins").getAsInt() : 0);
    }

    private static Set<String> set(JsonObject o, String key) {
        Set<String> out = new HashSet<>();
        if (o.has(key)) {
            JsonArray a = o.getAsJsonArray(key);
            for (JsonElement e : a) {
                out.add(e.getAsString());
            }
        }
        return out;
    }

    /** Programmatic registration for the mod API. */
    public static void register(Gate g) {
        if (!DISABLED.contains(g.id())) {
            GATES.put(g.id(), g);
        }
    }

    // ------------------------------------------------------------------ rules

    public static boolean locked(PlayerData d, Gate g) {
        if (g.needFocusMinutes() > d.todayFocusMin || g.needWins() > d.winsToday) {
            return true;
        }
        return g.needDailyGoal() && !d.goalRewarded;
    }

    private static boolean exempt(ServerPlayer p) {
        return p.isCreative() || p.isSpectator();
    }

    private static Gate firstLocked(PlayerData d, java.util.function.Predicate<Gate> matches) {
        for (Gate g : GATES.values()) {
            if (matches.test(g) && locked(d, g)) {
                return g;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ enforcement (server side)

    /** True = the break must be cancelled. */
    public static boolean denyBreak(ServerPlayer p, Block block) {
        if (exempt(p) || GATES.isEmpty()) {
            return false;
        }
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        PlayerData d = DeutschQuest.data(p);
        Gate g = firstLocked(d, x -> x.breakBlocks().contains(id));
        if (g == null) {
            return false;
        }
        notifyLocked(p, d, g);
        return true;
    }

    public static boolean denyUse(ServerPlayer p, Block block, Item held) {
        if (exempt(p) || GATES.isEmpty()) {
            return false;
        }
        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
        String itemId = BuiltInRegistries.ITEM.getKey(held).toString();
        PlayerData d = DeutschQuest.data(p);
        Gate g = firstLocked(d, x -> x.useBlocks().contains(blockId)
                || x.itemOnBlock().stream().anyMatch(pair -> pair.item().equals(itemId) && pair.block().equals(blockId)));
        if (g == null) {
            return false;
        }
        notifyLocked(p, d, g);
        return true;
    }

    public static boolean denyEntity(ServerPlayer p, EntityType<?> type) {
        if (exempt(p) || GATES.isEmpty()) {
            return false;
        }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        PlayerData d = DeutschQuest.data(p);
        Gate g = firstLocked(d, x -> x.useEntities().contains(id));
        if (g == null) {
            return false;
        }
        notifyLocked(p, d, g);
        return true;
    }

    /** Called every second: players who got into a locked dimension are sent back. */
    public static void checkDimension(ServerPlayer p, PlayerData d) {
        if (exempt(p) || GATES.isEmpty()) {
            return;
        }
        String dim = p.level().dimension().location().toString();
        Gate g = firstLocked(d, x -> x.dimensions().contains(dim));
        if (g == null) {
            return;
        }
        ServerLevel overworld = p.getServer().overworld();
        BlockPos spawn = p.getRespawnPosition() != null && p.getRespawnDimension() == Level.OVERWORLD
                ? p.getRespawnPosition() : overworld.getSharedSpawnPos();
        p.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, p.getYRot(), p.getXRot());
        LAST_NOTE.remove(p.getUUID());
        notifyLocked(p, d, g);
    }

    /** Tells the player what is missing (rate limited). */
    public static void notifyLocked(ServerPlayer p, PlayerData d, Gate g) {
        long now = System.currentTimeMillis();
        Long last = LAST_NOTE.get(p.getUUID());
        if (last != null && now - last < 2500) {
            return;
        }
        LAST_NOTE.put(p.getUUID(), now);
        for (MutableComponent line : describe(d, g)) {
            p.sendSystemMessage(line);
        }
        Msg.actionbar(p, Msg.bi("Gesperrt: " + g.name(), "Locked: " + g.name(), ChatFormatting.RED));
        Msg.sound(p, net.minecraft.sounds.SoundEvents.CHEST_LOCKED, 1.0f);
    }

    public static List<MutableComponent> describe(PlayerData d, Gate g) {
        List<MutableComponent> out = new ArrayList<>();
        if (g.needFocusMinutes() > d.todayFocusMin) {
            out.add(Msg.bi("Gesperrt: erst " + g.needFocusMinutes() + " Min echte Arbeit heute (" + d.todayFocusMin + " geschafft).",
                    "Locked: do " + g.needFocusMinutes() + " minutes of real work first.", ChatFormatting.RED));
        }
        if (g.needWins() > d.winsToday) {
            out.add(Msg.bi("Gesperrt: erst " + g.needWins() + " Minispiele heute gewinnen (" + d.winsToday + " geschafft).",
                    "Locked: win minigames first.", ChatFormatting.RED));
        }
        if (g.needDailyGoal() && !d.goalRewarded) {
            out.add(Msg.bi("Gesperrt: erst das Tagesziel erreichen (" + d.todayRight + "/" + d.dailyGoal + ").",
                    "Locked: reach today's goal first.", ChatFormatting.RED));
        }
        return out;
    }
}
