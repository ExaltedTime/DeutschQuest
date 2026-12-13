package dev.deutschquest.rogue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * The camp's storage is the storage hall: every barrel (or chest) in the hall that touches the others, which is exactly what Tom's Storage's inventory connector joins
 * and what its terminal shows. Loot from expeditions, the shop's goods and the materials for the camp's upgrades all go in and out of those barrels, so the terminal
 * is the one place to look and there is no second, hidden stash.
 *
 * The network is worked out here (not asked from the connector) so that it is right even while the hall's chunks are only just loaded and no connector has ticked.
 */
public final class Stash {
    private Stash() {}

    // ------------------------------------------------------------------ finding the barrels

    /** The positions of the hall's storage blocks: the barrel wall and everything that touches it inside the hall. */
    static List<BlockPos> blocks(ServerLevel camp, RogueData d) {
        List<BlockPos> out = new ArrayList<>();
        if (d.hallInterior == null) {
            return out;
        }
        net.minecraft.world.level.levelgen.structure.BoundingBox box = d.hallInterior;
        for (int cx = (box.minX() - 1) >> 4; cx <= (box.maxX() + 1) >> 4; cx++) {
            for (int cz = (box.minZ() - 1) >> 4; cz <= (box.maxZ() + 1) >> 4; cz++) {
                camp.getChunk(cx, cz); // the hall must be loaded to be used from anywhere (an expedition ends far away)
            }
        }
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos p : d.hallBarrels) {
            todo.add(p);
        }
        if (d.hallConnector != null) {
            for (Direction dir : Direction.values()) {
                todo.add(d.hallConnector.relative(dir));
            }
        }
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            if (!seen.add(p) || !box.isInside(p) || p.equals(d.hallConnector) || p.equals(d.hallTerminal)) {
                continue;
            }
            BlockState s = camp.getBlockState(p);
            if (!holds(camp, p, s)) {
                continue;
            }
            // a double chest answers with both halves from either block: count it once
            if (!(s.getBlock() instanceof ChestBlock && s.hasProperty(ChestBlock.TYPE) && s.getValue(ChestBlock.TYPE) == ChestType.RIGHT)) {
                out.add(p);
            }
            for (Direction dir : Direction.values()) {
                todo.add(p.relative(dir));
            }
        }
        return out;
    }

    private static boolean holds(ServerLevel camp, BlockPos p, BlockState s) {
        if (s.isAir() || !s.hasBlockEntity()) {
            return false;
        }
        String ns = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace();
        if (ns.equals(Hall.TS)) {
            return false; // the connector and terminals show the network, they are not part of it
        }
        BlockEntity be = camp.getBlockEntity(p);
        return be != null && be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent();
    }

    private static List<IItemHandler> handlers(ServerLevel camp, RogueData d) {
        List<IItemHandler> out = new ArrayList<>();
        for (BlockPos p : blocks(camp, d)) {
            BlockEntity be = camp.getBlockEntity(p);
            if (be != null) {
                be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(out::add);
            }
        }
        return out;
    }

    private static ServerLevel camp(MinecraftServer server) {
        return Camp.level(server);
    }

    // ------------------------------------------------------------------ using it

    /** Puts the stack into the hall; what did not fit is returned (empty if everything went in). */
    public static ItemStack add(MinecraftServer server, ItemStack stack) {
        ServerLevel camp = camp(server);
        if (camp == null || stack.isEmpty()) {
            return stack;
        }
        ItemStack rest = stack.copy();
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            rest = ItemHandlerHelper.insertItem(h, rest, false);
            if (rest.isEmpty()) {
                break;
            }
        }
        return rest;
    }

    /** How many of the item the hall holds. */
    public static int count(MinecraftServer server, Item item) {
        ServerLevel camp = camp(server);
        if (camp == null) {
            return 0;
        }
        long n = 0;
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (s.is(item)) {
                    n += s.getCount();
                }
            }
        }
        return (int) Math.min(n, Integer.MAX_VALUE);
    }

    /** Takes up to {@code n} of the item out of the hall; returns how many were taken. */
    public static int take(MinecraftServer server, Item item, int n) {
        ServerLevel camp = camp(server);
        if (camp == null) {
            return 0;
        }
        int left = n;
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            for (int i = 0; i < h.getSlots() && left > 0; i++) {
                while (left > 0 && h.getStackInSlot(i).is(item)) {
                    ItemStack got = h.extractItem(i, left, false);
                    if (got.isEmpty()) {
                        break;
                    }
                    left -= got.getCount();
                }
            }
            if (left <= 0) {
                break;
            }
        }
        return n - left;
    }

    /** Everything in the hall, as copies, one entry per occupied slot. */
    public static List<ItemStack> contents(MinecraftServer server) {
        List<ItemStack> out = new ArrayList<>();
        ServerLevel camp = camp(server);
        if (camp == null) {
            return out;
        }
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (!s.isEmpty()) {
                    out.add(s.copy());
                }
            }
        }
        return out;
    }

    /** Takes out exactly this kind of stack (same item and tags), up to {@code n}; returns the number taken. */
    public static int takeSame(MinecraftServer server, ItemStack like, int n) {
        ServerLevel camp = camp(server);
        if (camp == null) {
            return 0;
        }
        int left = n;
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            for (int i = 0; i < h.getSlots() && left > 0; i++) {
                while (left > 0 && ItemStack.isSameItemSameTags(h.getStackInSlot(i), like)) {
                    ItemStack got = h.extractItem(i, left, false);
                    if (got.isEmpty()) {
                        break;
                    }
                    left -= got.getCount();
                }
            }
        }
        return n - left;
    }

    /** How many slots the hall has and how many of them hold something. */
    public static int[] slots(MinecraftServer server) {
        int all = 0;
        int used = 0;
        ServerLevel camp = camp(server);
        if (camp != null) {
            for (IItemHandler h : handlers(camp, RogueData.get(server))) {
                all += h.getSlots();
                for (int i = 0; i < h.getSlots(); i++) {
                    if (!h.getStackInSlot(i).isEmpty()) {
                        used++;
                    }
                }
            }
        }
        return new int[] {all, used};
    }

    /** Removes everything from the hall (test and developer use). */
    public static void clearAll(MinecraftServer server) {
        ServerLevel camp = camp(server);
        if (camp == null) {
            return;
        }
        for (IItemHandler h : handlers(camp, RogueData.get(server))) {
            for (int i = 0; i < h.getSlots(); i++) {
                for (int k = 0; k < 64 && !h.extractItem(i, Integer.MAX_VALUE, false).isEmpty(); k++) {
                    // a slot of a barrel with stack upgrades gives its stack out in pieces
                }
            }
        }
    }

    // ------------------------------------------------------------------ what was kept elsewhere

    /** Puts a list of saved stacks into the hall; returns the stacks that did not fit (as a new list, same format). */
    private static ListTag put(MinecraftServer server, ListTag saved) {
        ListTag left = new ListTag();
        int slot = 0;
        for (Tag t : saved) {
            ItemStack s = ItemStack.of((CompoundTag) t);
            if (s.isEmpty()) {
                continue;
            }
            ItemStack rest = add(server, s);
            if (!rest.isEmpty()) {
                CompoundTag c = new CompoundTag();
                c.putInt("Slot", slot++);
                rest.save(c);
                left.add(c);
            }
        }
        return left;
    }

    /**
     * Moves what is lying around in the old places into the hall: the old personal stash of a player (before 4.4.0) and what was in the hall's barrels when the camp was
     * rebuilt. What does not fit stays where it is, and is tried again at the next visit.
     */
    public static void flush(MinecraftServer server, RogueData d, RogueData.Rec r) {
        if (Camp.level(server) == null || d.hallInterior == null) {
            return;
        }
        boolean any = false;
        if (r != null && !r.stash.isEmpty()) {
            int before = r.stash.size();
            r.stash = put(server, r.stash);
            any = true;
            DeutschQuest.LOGGER.info("[rogue] old stash moved into the hall ({} stacks, {} left)", before, r.stash.size());
        }
        if (!d.rescue.isEmpty()) {
            int before = d.rescue.size();
            d.rescue = put(server, d.rescue);
            any = true;
            DeutschQuest.LOGGER.info("[rogue] items of the old hall put back ({} stacks, {} left)", before, d.rescue.size());
        }
        if (any) {
            d.setDirty();
        }
    }

    /** How many stacks still wait for room in the hall (old stash and rescued items). */
    public static int waiting(RogueData d, RogueData.Rec r) {
        return d.rescue.size() + (r == null ? 0 : r.stash.size());
    }

    /** Before the old hall is cleared away: takes everything out of its barrels and keeps it in {@link RogueData#rescue}. */
    static void rescue(ServerLevel camp, RogueData d) {
        int n = 0;
        for (BlockPos p : blocks(camp, d)) {
            BlockEntity be = camp.getBlockEntity(p);
            if (be == null) {
                continue;
            }
            IItemHandler h = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
            if (h == null) {
                continue;
            }
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (s.isEmpty()) {
                    continue;
                }
                ItemStack got = h.extractItem(i, Integer.MAX_VALUE, false);
                int rounds = 0;
                while (!got.isEmpty() && rounds++ < 64) {
                    CompoundTag c = new CompoundTag();
                    c.putInt("Slot", d.rescue.size());
                    got.save(c);
                    d.rescue.add(c);
                    n++;
                    got = h.extractItem(i, Integer.MAX_VALUE, false);
                }
            }
            be.setChanged();
        }
        if (n > 0) {
            DeutschQuest.LOGGER.info("[rogue] {} stacks of the old hall are kept for the new one", n);
        }
        d.setDirty();
    }

    /** Hands out what could not be put into the hall (a full hall, or the hall missing) to a player. */
    public static void give(ServerPlayer p, ItemStack s) {
        if (s.isEmpty()) {
            return;
        }
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }
}
