package dev.deutschquest.compat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * Curios (rings, amulets, belts, charms of Relics, Artifacts and others) in the equipment system. An expedition takes the player's worn curios away with the rest of their
 * things and puts back the loadout's curios into free matching slots, so what you wear out there is what you chose to take, and what you lose is what you wore. Without
 * the Curios mod nothing here does anything. The calls into the Curios API are in {@link Impl}, which is only touched when the mod is present.
 */
public final class CuriosCompat {
    private CuriosCompat() {}

    public static boolean on() {
        return ModList.get().isLoaded("curios");
    }

    /** Takes every worn curio off the player and returns them as a list ({@code Id} = slot type, {@code Slot} = place in it, plus the stack). Empty without Curios. */
    public static ListTag takeAll(ServerPlayer p) {
        return on() ? Impl.takeAll(p) : new ListTag();
    }

    /** What is worn right now, as copies (for the list of what the player carries). */
    public static List<ItemStack> worn(ServerPlayer p) {
        return on() ? Impl.worn(p) : List.of();
    }

    /** Empties every curio slot (what is worn there is gone or already dealt with). */
    public static void clear(ServerPlayer p) {
        if (on()) {
            Impl.clear(p);
        }
    }

    /** Puts the saved curios back into their own slots; one that no longer fits goes into the inventory. */
    public static void restore(ServerPlayer p, ListTag saved) {
        if (on() && !saved.isEmpty()) {
            Impl.restore(p, saved);
        }
    }

    /** Wears the item in a free matching curio slot if it is a curio at all. False if it is not one or every slot of its kind is taken. */
    public static boolean equip(ServerPlayer p, ItemStack s) {
        return on() && Impl.equip(p, s);
    }

    private static final class Impl {
        private static net.minecraftforge.common.util.LazyOptional<top.theillusivec4.curios.api.type.capability.ICuriosItemHandler> inv(ServerPlayer p) {
            return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p);
        }

        static ListTag takeAll(ServerPlayer p) {
            ListTag out = new ListTag();
            inv(p).ifPresent(h -> h.getCurios().forEach((id, stacks) -> {
                var s = stacks.getStacks();
                for (int i = 0; i < s.getSlots(); i++) {
                    ItemStack st = s.getStackInSlot(i);
                    if (!st.isEmpty()) {
                        CompoundTag t = new CompoundTag();
                        t.putString("Id", id);
                        t.putInt("Slot", i);
                        st.save(t);
                        out.add(t);
                        s.setStackInSlot(i, ItemStack.EMPTY);
                    }
                }
            }));
            return out;
        }

        static List<ItemStack> worn(ServerPlayer p) {
            List<ItemStack> out = new ArrayList<>();
            inv(p).ifPresent(h -> h.getCurios().forEach((id, stacks) -> {
                var s = stacks.getStacks();
                for (int i = 0; i < s.getSlots(); i++) {
                    if (!s.getStackInSlot(i).isEmpty()) {
                        out.add(s.getStackInSlot(i).copy());
                    }
                }
            }));
            return out;
        }

        static void clear(ServerPlayer p) {
            inv(p).ifPresent(h -> h.getCurios().forEach((id, stacks) -> {
                var s = stacks.getStacks();
                for (int i = 0; i < s.getSlots(); i++) {
                    s.setStackInSlot(i, ItemStack.EMPTY);
                }
            }));
        }

        static void restore(ServerPlayer p, ListTag saved) {
            var handler = inv(p).resolve();
            for (Tag el : saved) {
                CompoundTag t = (CompoundTag) el;
                ItemStack st = ItemStack.of(t);
                boolean placed = false;
                if (handler.isPresent() && !st.isEmpty()) {
                    var stacks = handler.get().getCurios().get(t.getString("Id"));
                    if (stacks != null) {
                        int slot = t.getInt("Slot");
                        var s = stacks.getStacks();
                        if (slot >= 0 && slot < s.getSlots() && s.getStackInSlot(slot).isEmpty()) {
                            s.setStackInSlot(slot, st);
                            placed = true;
                        }
                    }
                }
                if (!placed && !st.isEmpty() && !p.getInventory().add(st)) {
                    p.drop(st, false);
                }
            }
        }

        static boolean equip(ServerPlayer p, ItemStack st) {
            var handler = inv(p).resolve();
            if (handler.isEmpty() || st.isEmpty()) {
                return false;
            }
            var kinds = top.theillusivec4.curios.api.CuriosApi.getItemStackSlots(st, p);
            for (String id : kinds.keySet()) {
                var stacks = handler.get().getCurios().get(id);
                if (stacks == null) {
                    continue;
                }
                var s = stacks.getStacks();
                for (int i = 0; i < s.getSlots(); i++) {
                    if (s.getStackInSlot(i).isEmpty() && top.theillusivec4.curios.api.CuriosApi.isStackValid(new top.theillusivec4.curios.api.SlotContext(id, p, i, false, stacks.getRenders().get(Math.min(i, stacks.getRenders().size() - 1))), st)) {
                        s.setStackInSlot(i, st);
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
