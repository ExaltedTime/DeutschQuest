package dev.deutschquest;

import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Level-level save data: one {@link PlayerData} per player UUID. */
public final class DataStore extends SavedData {
    private final Map<UUID, PlayerData> players = new HashMap<>();

    public static DataStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DataStore::fromNbt, DataStore::new, "deutschquest");
    }

    /** Returns the player's data (creating it on first use) and marks the save dirty. */
    public PlayerData of(UUID id) {
        setDirty();
        PlayerData d = players.computeIfAbsent(id, k -> {
            PlayerData fresh = new PlayerData();
            fresh.owner = id;
            return fresh;
        });
        d.rollDay();
        return d;
    }

    /** Forgets a player's data (a fresh record is created on next use). */
    public void reset(UUID id) {
        players.remove(id);
        setDirty();
    }

    public boolean has(UUID id) {
        return players.containsKey(id);
    }

    public static DataStore fromNbt(CompoundTag nbt) {
        Vocab.ensureLoaded();
        DataStore s = new DataStore();
        for (Tag el : nbt.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) el;
            PlayerData pd = PlayerData.fromNbt(c.getCompound("data"));
            pd.owner = c.getUUID("uuid");
            s.players.put(pd.owner, pd);
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("uuid", e.getKey());
            c.put("data", e.getValue().toNbt());
            list.add(c);
        }
        nbt.put("players", list);
        return nbt;
    }
}
