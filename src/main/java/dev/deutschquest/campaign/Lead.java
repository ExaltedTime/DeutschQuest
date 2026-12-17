package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * A reason to go somewhere: not a place but a piece of knowledge ("a supply crate carries the same insignia"). It holds one seed and one outcome plan (the variant),
 * so opening a menu again never changes the job. It stays until it is visited. What research reveals is only a mask of fields shown to the player.
 */
public final class Lead {
    /** Fields of the plan that can be shown to the player. The extraction point is not one of them: it is always known. */
    public static final int STRUCTURE = 1, THREATS = 2, HAZARDS = 4, LOOT = 8, RISK = 16, ALL = 31;

    public enum Status { UNCERTAIN, IDENTIFIED, AVAILABLE, VISITED }

    public String id;
    public String family;
    public String variant = "";
    public long seed;
    public int minTier = 1;
    public Status status = Status.AVAILABLE;
    public int attempts;
    public int mask;
    /** Clue ids that made this lead known. */
    public final List<String> sources = new ArrayList<>();
    /** Flags this lead is guaranteed to give when it succeeds (an exploration made to replace a lost route carries what was missing). */
    public final List<String> guarantees = new ArrayList<>();
    /** The kind of landscape for an exploration (forest, plains, coast, snow, desert). */
    public String region = "";
    /** A recovery lead points at a record of lost equipment instead of a family: its id. */
    public String recovery = "";

    public Lead() {}

    public static Lead make(String id, Family f, long seed, int minTier, Status status) {
        Lead l = new Lead();
        l.id = id;
        l.family = f.id();
        l.seed = seed;
        l.minTier = minTier;
        l.status = status;
        l.variant = f.pick(new Random(seed ^ 0x5DEECE66DL)).id();
        return l;
    }

    /** New seed for a new attempt (after an abort or a death): the layout, the variant and the threats are decided afresh. */
    public void reseed(Family f, long fresh) {
        seed = fresh;
        attempts++;
        variant = f.pick(new Random(seed ^ 0x5DEECE66DL)).id();
    }

    public boolean selectable(int campTier) {
        return recovery.isEmpty() ? status != Status.VISITED && minTier <= campTier : true;
    }

    public boolean isRecovery() {
        return !recovery.isEmpty();
    }

    public CompoundTag save() {
        CompoundTag n = new CompoundTag();
        n.putString("id", id);
        n.putString("family", family);
        n.putString("variant", variant);
        n.putLong("seed", seed);
        n.putInt("minTier", minTier);
        n.putString("status", status.name());
        n.putInt("attempts", attempts);
        n.putInt("mask", mask);
        n.putString("region", region);
        n.putString("recovery", recovery);
        ListTag s = new ListTag();
        sources.forEach(x -> s.add(StringTag.valueOf(x)));
        n.put("sources", s);
        ListTag g = new ListTag();
        guarantees.forEach(x -> g.add(StringTag.valueOf(x)));
        n.put("guarantees", g);
        return n;
    }

    public static Lead load(CompoundTag n) {
        Lead l = new Lead();
        l.id = n.getString("id");
        l.family = n.getString("family");
        l.variant = n.getString("variant");
        l.seed = n.getLong("seed");
        l.minTier = Math.max(1, n.getInt("minTier"));
        try {
            l.status = Status.valueOf(n.getString("status"));
        } catch (IllegalArgumentException e) {
            l.status = Status.AVAILABLE;
        }
        l.attempts = n.getInt("attempts");
        l.mask = n.getInt("mask");
        l.region = n.getString("region");
        l.recovery = n.getString("recovery");
        for (Tag t : n.getList("sources", Tag.TAG_STRING)) {
            l.sources.add(t.getAsString());
        }
        for (Tag t : n.getList("guarantees", Tag.TAG_STRING)) {
            l.guarantees.add(t.getAsString());
        }
        return l;
    }
}
