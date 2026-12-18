package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * Everything the campaign remembers (one per world): the flags that open the camp's tiers, the facts and clues the player has committed, the leads, what has happened
 * so far, the inhabitants found, the buildings, and the records of lost equipment. It is a plain object with a versioned NBT form, so it can be tested without the game.
 */
public final class CampaignState {
    public static final int SCHEMA = 1;

    public int schema = SCHEMA;
    public long counter;
    /** Set once, when the campaign begins. */
    public boolean started;
    public final Set<String> flags = new LinkedHashSet<>();
    public final Set<String> facts = new LinkedHashSet<>();
    public final Map<String, Clue> clues = new LinkedHashMap<>();
    public final Map<String, Lead> leads = new LinkedHashMap<>();
    public final List<History> history = new ArrayList<>();
    /** Inhabitants who live in the camp now: trader, handler, smith, alchemist, scholar. */
    public final Set<String> residents = new LinkedHashSet<>();
    /** Level of each facility (0 not built). */
    public final Map<String, Integer> facilities = new LinkedHashMap<>();
    public final Map<String, Recovery> recoveries = new LinkedHashMap<>();
    /** Optional encounters that are done (a witness, a side cache ...), so that a repeated run cannot farm them. */
    public final Set<String> encounters = new LinkedHashSet<>();

    /** A piece of knowledge the player carries home. {@code reliability}: 1 hearsay, 2 likely, 3 confirmed. */
    public record Clue(String id, String family, String text, List<String> facts, int reliability, String mode) {}

    /** What became of a lead. */
    public record History(String lead, String family, String variant, String outcome, long run) {}

    public long next() {
        return ++counter;
    }

    public String newId(String prefix) {
        return prefix + next();
    }

    public boolean has(String flag) {
        return flags.contains(flag);
    }

    public void add(Lead l) {
        leads.put(l.id, l);
    }

    /** Leads the player can choose now: known, not visited, within the camp's tier. */
    public List<Lead> available(int campTier) {
        List<Lead> out = new ArrayList<>();
        for (Lead l : leads.values()) {
            if (!l.isRecovery() && l.status != Lead.Status.VISITED && l.minTier <= campTier && ready(l)) {
                out.add(l);
            }
        }
        return out;
    }

    /** Hints at things the camp is not ready for: shown, but not selectable. */
    public List<Lead> hints(int campTier) {
        List<Lead> out = new ArrayList<>();
        for (Lead l : leads.values()) {
            if (!l.isRecovery() && l.status != Lead.Status.VISITED && (l.minTier > campTier || !ready(l))) {
                out.add(l);
            }
        }
        return out;
    }

    /** True if the camp has what the family of this lead needs (the Nether room for a Nether lead, the End room for the End ...). */
    public boolean ready(Lead l) {
        Family f = Families.get(l.family);
        if (f == null) {
            return true;
        }
        for (String need : f.requires()) {
            if (!has(need)) {
                return false;
            }
        }
        return true;
    }

    /** What the lead still waits for (for the map: "needs the Nether room"). */
    public List<String> unmet(Lead l) {
        List<String> out = new ArrayList<>();
        Family f = Families.get(l.family);
        if (f != null) {
            for (String need : f.requires()) {
                if (!has(need)) {
                    out.add(need);
                }
            }
        }
        return out;
    }

    public List<Lead> recoveryLeads() {
        List<Lead> out = new ArrayList<>();
        for (Lead l : leads.values()) {
            if (l.isRecovery()) {
                out.add(l);
            }
        }
        return out;
    }

    public int level(String facility) {
        return facilities.getOrDefault(facility, 0);
    }

    public CompoundTag save() {
        CompoundTag n = new CompoundTag();
        n.putInt("schema", SCHEMA);
        n.putLong("counter", counter);
        n.putBoolean("started", started);
        n.put("flags", strings(flags));
        n.put("facts", strings(facts));
        n.put("residents", strings(residents));
        n.put("encounters", strings(encounters));
        ListTag c = new ListTag();
        for (Clue k : clues.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", k.id());
            t.putString("family", k.family());
            t.putString("text", k.text());
            t.put("facts", strings(k.facts()));
            t.putInt("rel", k.reliability());
            t.putString("mode", k.mode());
            c.add(t);
        }
        n.put("clues", c);
        ListTag l = new ListTag();
        leads.values().forEach(x -> l.add(x.save()));
        n.put("leads", l);
        ListTag h = new ListTag();
        for (History x : history) {
            CompoundTag t = new CompoundTag();
            t.putString("lead", x.lead());
            t.putString("family", x.family());
            t.putString("variant", x.variant());
            t.putString("outcome", x.outcome());
            t.putLong("run", x.run());
            h.add(t);
        }
        n.put("history", h);
        CompoundTag f = new CompoundTag();
        facilities.forEach(f::putInt);
        n.put("facilities", f);
        ListTag r = new ListTag();
        recoveries.values().forEach(x -> r.add(x.save()));
        n.put("recoveries", r);
        return n;
    }

    public static CampaignState load(CompoundTag n) {
        CampaignState s = new CampaignState();
        s.schema = Math.max(1, n.getInt("schema"));
        s.counter = n.getLong("counter");
        s.started = n.getBoolean("started");
        strings(n.getList("flags", Tag.TAG_STRING), s.flags);
        strings(n.getList("facts", Tag.TAG_STRING), s.facts);
        strings(n.getList("residents", Tag.TAG_STRING), s.residents);
        strings(n.getList("encounters", Tag.TAG_STRING), s.encounters);
        for (Tag t : n.getList("clues", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            List<String> facts = new ArrayList<>();
            strings(c.getList("facts", Tag.TAG_STRING), facts);
            s.clues.put(c.getString("id"), new Clue(c.getString("id"), c.getString("family"), c.getString("text"), facts, c.getInt("rel"), c.getString("mode")));
        }
        for (Tag t : n.getList("leads", Tag.TAG_COMPOUND)) {
            Lead l = Lead.load((CompoundTag) t);
            s.leads.put(l.id, l);
        }
        for (Tag t : n.getList("history", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            s.history.add(new History(c.getString("lead"), c.getString("family"), c.getString("variant"), c.getString("outcome"), c.getLong("run")));
        }
        CompoundTag f = n.getCompound("facilities");
        for (String k : f.getAllKeys()) {
            s.facilities.put(k, f.getInt(k));
        }
        for (Tag t : n.getList("recoveries", Tag.TAG_COMPOUND)) {
            Recovery r = Recovery.load((CompoundTag) t);
            s.recoveries.put(r.id, r);
        }
        return s;
    }

    private static ListTag strings(java.util.Collection<String> c) {
        ListTag l = new ListTag();
        c.forEach(x -> l.add(StringTag.valueOf(x)));
        return l;
    }

    private static void strings(ListTag l, java.util.Collection<String> out) {
        for (Tag t : l) {
            out.add(t.getAsString());
        }
    }
}
