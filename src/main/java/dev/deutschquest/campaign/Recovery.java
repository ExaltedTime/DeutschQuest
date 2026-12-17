package dev.deutschquest.campaign;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * What a death left behind: the exact stacks the player had (with a number each) held in escrow. Nothing is returned automatically; a recovery expedition can bring
 * stacks back, and only what physically leaves the arena is credited. The record stays until everything is back, however long that takes.
 */
public final class Recovery {
    public String id;
    /** The family of the expedition on which the death happened. */
    public String family = "";
    public int danger = 1;
    public int campTierAtLoss = 1;
    /** How many times a recovery of this record has failed. */
    public int failures;
    /** Every lost stack: "RecId" (its number) and "Item" (the stack as saved). */
    public ListTag items = new ListTag();
    /** The numbers still owed. */
    public final Set<String> outstanding = new LinkedHashSet<>();
    /** The run that is trying to recover it now (empty if none). */
    public String activeRun = "";
    public int total;

    public static Recovery make(String id, String family, int danger, int campTier, List<CompoundTag> stacks) {
        Recovery r = new Recovery();
        r.id = id;
        r.family = family;
        r.danger = danger;
        r.campTierAtLoss = campTier;
        int n = 0;
        for (CompoundTag s : stacks) {
            CompoundTag e = new CompoundTag();
            String rid = id + "#" + (n++);
            e.putString("RecId", rid);
            e.put("Item", s);
            r.items.add(e);
            r.outstanding.add(rid);
        }
        r.total = n;
        return r;
    }

    public boolean done() {
        return outstanding.isEmpty();
    }

    /** The stacks that are still owed. */
    public List<CompoundTag> owed() {
        List<CompoundTag> out = new ArrayList<>();
        for (Tag t : items) {
            CompoundTag e = (CompoundTag) t;
            if (outstanding.contains(e.getString("RecId"))) {
                out.add(e);
            }
        }
        return out;
    }

    /** Credits stacks that physically left the arena. Returns how many of the claimed numbers were really owed (a number counts once). */
    public int credit(Set<String> brought) {
        int n = 0;
        for (String b : brought) {
            if (outstanding.remove(b)) {
                n++;
            }
        }
        return n;
    }

    /** Health multiplier of the enemies guarding a recovery, from the settings in the design: 1.20 + 0.12 per failed attempt + 0.10 per camp tier. */
    public double healthScale() {
        return 1.20 + 0.12 * failures + 0.10 * campTierAtLoss;
    }

    /** Damage multiplier: 1.10 + 0.07 per failure + 0.06 per tier. */
    public double damageScale() {
        return 1.10 + 0.07 * failures + 0.06 * campTierAtLoss;
    }

    /** More enemies with each failure, up to a cap that keeps the server's work in bounds (the strength itself has no cap). */
    public int extraGuards(int base) {
        return Math.min(base + failures * 2, 28);
    }

    public CompoundTag save() {
        CompoundTag n = new CompoundTag();
        n.putString("id", id);
        n.putString("family", family);
        n.putInt("danger", danger);
        n.putInt("tier", campTierAtLoss);
        n.putInt("failures", failures);
        n.putString("active", activeRun);
        n.putInt("total", total);
        n.put("items", items.copy());
        ListTag o = new ListTag();
        outstanding.forEach(x -> o.add(StringTag.valueOf(x)));
        n.put("outstanding", o);
        return n;
    }

    public static Recovery load(CompoundTag n) {
        Recovery r = new Recovery();
        r.id = n.getString("id");
        r.family = n.getString("family");
        r.danger = n.getInt("danger");
        r.campTierAtLoss = n.getInt("tier");
        r.failures = n.getInt("failures");
        r.activeRun = n.getString("active");
        r.total = n.getInt("total");
        r.items = n.getList("items", Tag.TAG_COMPOUND);
        for (Tag t : n.getList("outstanding", Tag.TAG_STRING)) {
            r.outstanding.add(t.getAsString());
        }
        return r;
    }
}
