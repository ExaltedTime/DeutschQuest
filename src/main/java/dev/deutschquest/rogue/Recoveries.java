package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import dev.deutschquest.campaign.Recovery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * The runtime side of lost equipment (the numbers are in {@link Recovery}). A death puts every carried stack, with its exact tag, into a record. A recovery expedition
 * hides each owed stack exactly once, in a chest or in a guard's hand (a guard always drops it), marks it with its number, and credits only what leaves the arena.
 */
final class Recoveries {
    private Recoveries() {}

    /** The number of a stack of lost equipment, carried in its tag while it is out in an arena. */
    static final String TAG = "dq_recov";

    /** New losses of a failed recovery are added to the record (the stacks that were being recovered are not: they are still owed as they were). */
    static void merge(Recovery rec, List<CompoundTag> saved) {
        int n = rec.total;
        for (CompoundTag s : saved) {
            CompoundTag e = new CompoundTag();
            String rid = rec.id + "#" + (n++);
            e.putString("RecId", rid);
            e.put("Item", s);
            rec.items.add(e);
            rec.outstanding.add(rid);
        }
        rec.total = n;
    }

    /** Stamps a stack with its number. */
    static ItemStack stamp(CompoundTag entry) {
        ItemStack s = ItemStack.of(entry.getCompound("Item"));
        if (!s.isEmpty()) {
            s.getOrCreateTag().putString(TAG, entry.getString("RecId"));
        }
        return s;
    }

    /**
     * Hides the owed stacks in the arena: each number gets exactly one place. About two thirds go into chests (up to three to a chest), the rest into the hands of the
     * guards (their drop chance is more than certain). If there are no guards, everything is in chests. {@code guards} are the creatures just placed.
     */
    static void deploy(ServerLevel arena, Missions.Run st, List<Mob> guards, Random rnd) {
        Recovery rec = st.recovery;
        List<ItemStack> chestItems = new ArrayList<>();
        List<ItemStack> mobItems = new ArrayList<>();
        for (CompoundTag e : rec.owed()) {
            ItemStack s = stamp(e);
            if (s.isEmpty()) {
                continue;
            }
            if (!guards.isEmpty() && mobItems.size() < guards.size() && rnd.nextInt(3) == 0) {
                mobItems.add(s);
            } else {
                chestItems.add(s);
            }
        }
        List<Mob> pool = new ArrayList<>(guards);
        for (ItemStack s : mobItems) {
            Mob m = pool.remove(rnd.nextInt(pool.size()));
            m.setItemSlot(EquipmentSlot.MAINHAND, s);
            m.setDropChance(EquipmentSlot.MAINHAND, 2.0f);
            m.setCanPickUpLoot(false);
        }
        int chests = (chestItems.size() + 2) / 3;
        Missions.Place site = st.sites.get(0);
        List<BlockPos> spots = Missions.standSpots(arena, site.box(), site.center(), chests + 2);
        int next = 0;
        for (int i = 0; i < chests; i++) {
            BlockPos at = spots.isEmpty() ? site.center().offset(i, 0, 0) : spots.get(Math.min(spots.size() - 1, i));
            arena.getChunk(at.getX() >> 4, at.getZ() >> 4);
            arena.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
            if (arena.getBlockEntity(at) instanceof ChestBlockEntity c) {
                c.setCustomName(Component.literal("Verlorene Ausrüstung").withStyle(ChatFormatting.GOLD));
                int slot = 0;
                for (int k = 0; k < 3 && next < chestItems.size(); k++) {
                    c.setItem(slot, chestItems.get(next++));
                    slot += 4;
                }
            }
        }
        // anything that found no chest (too few places) goes to the first chest's neighbours
        while (next < chestItems.size()) {
            BlockPos at = site.center().offset(next, 0, 1);
            arena.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
            if (arena.getBlockEntity(at) instanceof ChestBlockEntity c) {
                c.setItem(0, chestItems.get(next++));
            } else {
                next++;
            }
        }
    }

    /** How many numbered stacks the player carries right now. */
    static int carriedCount(ServerPlayer p) {
        int n = 0;
        for (List<ItemStack> part : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : part) {
                if (!s.isEmpty() && s.hasTag() && s.getTag().contains(TAG)) {
                    n++;
                }
            }
        }
        return n;
    }

    /**
     * Credits what was brought out: every carried stack whose number is still owed goes home (without its number); the number is then owed no more. A numbered stack
     * that is not owed (a stray duplicate) is not given back. Returns the stacks to hand over and how many numbers were credited.
     */
    static int credit(Recovery rec, List<ItemStack> carried, List<ItemStack> back) {
        Set<String> brought = new HashSet<>();
        List<ItemStack> keep = new ArrayList<>();
        for (ItemStack s : carried) {
            if (s.hasTag() && s.getTag().contains(TAG)) {
                String id = s.getTag().getString(TAG);
                if (rec.outstanding.contains(id) && brought.add(id)) {
                    ItemStack clean = s.copy();
                    clean.removeTagKey(TAG);
                    if (clean.hasTag() && clean.getTag().isEmpty()) {
                        clean.setTag(null);
                    }
                    keep.add(clean);
                }
            } else {
                keep.add(s);
            }
        }
        int credited = rec.credit(brought);
        back.clear();
        back.addAll(keep);
        return credited;
    }
}
