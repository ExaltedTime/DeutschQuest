package dev.deutschquest;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** What the mod remembers about one player outside the camp's own data: the bestiary. Saved with the world. */
public final class PlayerData {
    /** Set by DataStore. */
    public java.util.UUID owner = new java.util.UUID(0, 0);
    /** Bestiary: creatures seen, defeated counts and the loot seen dropping (entity id to item ids). */
    public final Set<String> beastSeen = new java.util.HashSet<>();
    public final Map<String, Integer> beastKills = new java.util.HashMap<>();
    public final Map<String, Set<String>> beastDrops = new java.util.HashMap<>();

    public CompoundTag toNbt() {
        CompoundTag n = new CompoundTag();
        ListTag beastList = new ListTag();
        for (String x : beastSeen) {
            beastList.add(StringTag.valueOf(x));
        }
        n.put("beastSeen", beastList);
        CompoundTag kills = new CompoundTag();
        for (Map.Entry<String, Integer> e : beastKills.entrySet()) {
            kills.putInt(e.getKey(), e.getValue());
        }
        n.put("beastKills", kills);
        CompoundTag drops = new CompoundTag();
        for (Map.Entry<String, Set<String>> e : beastDrops.entrySet()) {
            ListTag l = new ListTag();
            for (String s : e.getValue()) {
                l.add(StringTag.valueOf(s));
            }
            drops.put(e.getKey(), l);
        }
        n.put("beastDrops", drops);
        return n;
    }

    /** Reads a record; fields of the old learning layer that may still be in an old save are ignored. */
    public static PlayerData fromNbt(CompoundTag n) {
        PlayerData d = new PlayerData();
        for (Tag el : n.getList("beastSeen", Tag.TAG_STRING)) {
            d.beastSeen.add(el.getAsString());
        }
        CompoundTag kl = n.getCompound("beastKills");
        for (String k : kl.getAllKeys()) {
            d.beastKills.put(k, kl.getInt(k));
        }
        CompoundTag dl = n.getCompound("beastDrops");
        for (String k : dl.getAllKeys()) {
            Set<String> set = new LinkedHashSet<>();
            for (Tag el : dl.getList(k, Tag.TAG_STRING)) {
                set.add(el.getAsString());
            }
            d.beastDrops.put(k, set);
        }
        return d;
    }
}
