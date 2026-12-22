package dev.deutschquest.rogue;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.deutschquest.Net;

/** The loadout (what goes on the next expedition): a locked chest window whose slots are saved to the player's record when it closes. The camp's storage is the hall (see {@link Stash}). */
public final class Loadout {
    private Loadout() {}

    public static int loadoutSlots(int tier) {
        return switch (tier) {
            case 1 -> 9;
            case 2 -> 14;
            case 3 -> 18;
            case 4 -> 27;
            default -> 36;
        };
    }

    // ------------------------------------------------------------------ item lists

    public static ListTag toList(Container c, int slots) {
        ListTag out = new ListTag();
        for (int i = 0; i < Math.min(slots, c.getContainerSize()); i++) {
            ItemStack s = c.getItem(i);
            if (!s.isEmpty() && !isLock(s)) {
                CompoundTag t = new CompoundTag();
                t.putInt("Slot", i);
                s.save(t);
                out.add(t);
            }
        }
        return out;
    }

    public static void fromList(ListTag list, Container c) {
        for (Tag el : list) {
            CompoundTag t = (CompoundTag) el;
            int slot = t.getInt("Slot");
            if (slot >= 0 && slot < c.getContainerSize()) {
                c.setItem(slot, ItemStack.of(t));
            }
        }
    }

    /**
     * What the player went with and brought home goes back into the same slot of the loadout, so it need not be put in again for every expedition. {@code went} is the
     * loadout the expedition began with; {@code back} is what the player carries when it ends, and what is kept is taken out of it (the rest goes to the hall). An item
     * counts as the same if it is the same item with the same tags apart from its wear, so a sword that lost durability is still the sword; a stack that was used up in
     * part (arrows, food) comes back as far as there is any.
     */
    public static ListTag keep(ListTag went, java.util.List<ItemStack> back) {
        ListTag out = new ListTag();
        for (Tag el : went) {
            CompoundTag t = (CompoundTag) el;
            ItemStack want = ItemStack.of(t);
            if (want.isEmpty()) {
                continue;
            }
            int need = want.getCount();
            ItemStack got = ItemStack.EMPTY;
            for (var it = back.iterator(); it.hasNext() && need > 0;) {
                ItemStack s = it.next();
                if (!same(s, want)) {
                    continue;
                }
                int take = Math.min(need, s.getCount());
                if (got.isEmpty()) {
                    got = s.copy();
                    got.setCount(take);
                } else {
                    got.grow(take);
                }
                s.shrink(take);
                need -= take;
                if (s.isEmpty()) {
                    it.remove();
                }
            }
            if (!got.isEmpty()) {
                CompoundTag n = new CompoundTag();
                n.putInt("Slot", t.getInt("Slot"));
                got.save(n);
                out.add(n);
            }
        }
        return out;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        if (!ItemStack.isSameItem(a, b)) {
            return false;
        }
        CompoundTag ta = a.hasTag() ? a.getTag().copy() : new CompoundTag();
        CompoundTag tb = b.hasTag() ? b.getTag().copy() : new CompoundTag();
        ta.remove("Damage");
        tb.remove("Damage");
        return ta.equals(tb);
    }

    public static boolean isLock(ItemStack s) {
        return s.is(Items.BARRIER) && s.hasTag() && s.getTag().getBoolean("dq_lock");
    }

    private static ItemStack lock() {
        ItemStack s = new ItemStack(Items.BARRIER);
        s.getOrCreateTag().putBoolean("dq_lock", true);
        s.setHoverName(Component.literal("Gesperrt – wird mit dem Ausbau frei").withStyle(ChatFormatting.DARK_GRAY));
        return s;
    }
    // ------------------------------------------------------------------ windows

    /** A chest window whose slots from {@code usable} on are locked, saved to the record when it closes. */
    private static final class Locked extends ChestMenu {
        private final int usable;
        private final Runnable onClose;
        private final Container box;

        Locked(MenuType<?> type, int id, Inventory inv, Container box, int rows, int usable, Runnable onClose) {
            super(type, id, inv, box, rows);
            this.usable = usable;
            this.onClose = onClose;
            this.box = box;
            for (int i = usable; i < rows * 9; i++) { // slots that cannot be used yet: nothing goes in, nothing comes out
                Slot old = this.slots.get(i);
                Slot locked = new Slot(box, i, old.x, old.y) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return false;
                    }

                    @Override
                    public boolean mayPickup(Player pl) {
                        return false;
                    }
                };
                locked.index = i;
                this.slots.set(i, locked);
            }
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (slot >= usable && slot < box.getContainerSize()) {
                return; // a locked slot: nothing happens
            }
            if (type == ClickType.QUICK_MOVE && slot >= box.getContainerSize()) {
                // shift-click from the inventory: only into a usable slot (the vanilla routine would also try the locked ones, which are occupied and are skipped)
            }
            super.clicked(slot, button, type, player);
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            onClose.run();
        }
    }

    private static MenuType<ChestMenu> type(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    private static void open(ServerPlayer p, Component title, Component sub, int accent, ListTag content, int usable, java.util.function.Consumer<ListTag> save) {
        int rows = Math.max(1, Math.min(6, (usable + 8) / 9));
        SimpleContainer box = new SimpleContainer(rows * 9);
        fromList(content, box);
        Net.sendChestStyle(p, new Net.ChestStyle(usable, title, sub, accent));
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Locked(type(rows), id, inv, box, rows, usable, () -> {
            // items past the usable range (from an earlier, larger tier cannot happen; tiers only grow) are kept by the list only if within range
            save.accept(toList(box, usable));
        }), title));
    }

    public static void openArmory(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        open(p, Component.literal("Ausrüstung"), Component.literal(dev.deutschquest.compat.CuriosCompat.on() ? "Das nimmst du mit, auch Ringe und Amulette (Curios). Es kann verloren gehen." : "Das nimmst du mit. Es kann verloren gehen."), 0xFFE0B040, r.loadout, loadoutSlots(d.tier), l -> {
            r.loadout = l;
            d.setDirty();
        });
    }
}
