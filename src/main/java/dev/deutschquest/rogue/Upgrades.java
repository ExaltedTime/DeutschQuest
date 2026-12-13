package dev.deutschquest.rogue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

/**
 * The hall's upgrades that are bought with Münzen and put to work at once (instead of handing out the items for the player to carry around): the tier of every
 * barrel (Sophisticated Storage's own tier upgrade does the work, so what is inside, the wood and the upgrades stay) and the stack upgrades in the barrels' upgrade slots.
 * Everything of Sophisticated Storage is reached by name and by reflection; without that mod there is simply nothing to buy.
 */
final class Upgrades {
    private Upgrades() {}

    /** Barrel tiers in order: the block's name and what a step up to this tier costs per barrel. */
    static final String[] TIER_NAMES = {"Holz", "Kupfer", "Eisen", "Gold", "Diamant"};
    private static final String[] BARREL_BLOCKS = {"barrel", "copper_barrel", "iron_barrel", "gold_barrel", "diamond_barrel"};
    private static final String[] TIER_ITEMS = {"", "basic_to_copper_tier_upgrade", "copper_to_iron_tier_upgrade", "iron_to_gold_tier_upgrade", "gold_to_diamond_tier_upgrade"};
    static final int[] BARREL_PRICE = {0, 12, 24, 48, 96};
    static final int[] STACK_PRICE = {0, 8, 16, 32, 64};
    static final int WIRELESS_PRICE = 120;
    static final int ADVANCED_PRICE = 400;

    private static final Pattern STACK_ITEM = Pattern.compile("^stack_upgrade_tier_(\\d)$");

    /** The highest barrel tier / stack level the camp allows: one per camp tier above the first. */
    static int allowed(int campTier) {
        return Math.max(0, Math.min(4, campTier - 1));
    }

    /** What a barrel in the hall is like right now. {@code freeSlot} is the upgrade slot a stack upgrade can go to (-1: none). */
    record Barrel(BlockPos pos, int tier, int stack, int freeSlot) {}

    static boolean available() {
        return Hall.block(Hall.SS, "barrel") != null;
    }

    static int tierOfBlock(BlockState s) {
        var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if (!Hall.SS.equals(id.getNamespace())) {
            return -1;
        }
        for (int i = 0; i < BARREL_BLOCKS.length; i++) {
            if (BARREL_BLOCKS[i].equals(id.getPath())) {
                return i;
            }
        }
        return -1;
    }

    private static IItemHandlerModifiable upgradeSlots(BlockEntity be) {
        try {
            Object wrapper = be.getClass().getMethod("getStorageWrapper").invoke(be);
            Object handler = wrapper.getClass().getMethod("getUpgradeHandler").invoke(wrapper);
            return handler instanceof IItemHandlerModifiable m ? m : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Every Sophisticated Storage barrel of the hall with its tier, stack level and free upgrade slot. */
    static List<Barrel> scan(ServerLevel camp, RogueData d) {
        List<Barrel> out = new ArrayList<>();
        for (BlockPos p : Stash.blocks(camp, d)) {
            BlockState s = camp.getBlockState(p);
            int tier = tierOfBlock(s);
            if (tier < 0) {
                continue;
            }
            int level = 0;
            int free = -1;
            BlockEntity be = camp.getBlockEntity(p);
            IItemHandlerModifiable ups = be == null ? null : upgradeSlots(be);
            if (ups != null) {
                for (int i = 0; i < ups.getSlots(); i++) {
                    ItemStack u = ups.getStackInSlot(i);
                    if (u.isEmpty()) {
                        if (free < 0) {
                            free = i;
                        }
                        continue;
                    }
                    Matcher m = STACK_ITEM.matcher(BuiltInRegistries.ITEM.getKey(u.getItem()).getPath());
                    if (m.matches()) {
                        level = Integer.parseInt(m.group(1));
                        free = i; // the slot of the old stack upgrade is replaced by the better one
                    }
                }
            }
            out.add(new Barrel(p, tier, level, free));
        }
        return out;
    }

    // ------------------------------------------------------------------ barrel tiers

    /** The lowest tier among the barrels that can still go up (below what the camp allows), or -1. */
    static int lowestTier(List<Barrel> all, int campTier) {
        int lowest = -1;
        for (Barrel b : all) {
            if (b.tier() < allowed(campTier) && (lowest < 0 || b.tier() < lowest)) {
                lowest = b.tier();
            }
        }
        return lowest;
    }

    static int countAtTier(List<Barrel> all, int tier) {
        int n = 0;
        for (Barrel b : all) {
            n += b.tier() == tier ? 1 : 0;
        }
        return n;
    }

    /** Puts up to {@code max} barrels of the given tier one tier higher (what is inside stays). Returns how many went up. */
    static int upgradeTier(ServerPlayer p, ServerLevel camp, RogueData d, int fromTier, int max) {
        Item item = Hall.item(Hall.SS, TIER_ITEMS[fromTier + 1]);
        if (item == null) {
            return 0;
        }
        Method m;
        try {
            m = item.getClass().getMethod("tryUpgradeStorage", ItemStack.class, Level.class, BlockPos.class, BlockState.class, Player.class);
        } catch (ReflectiveOperationException e) {
            DeutschQuest.LOGGER.warn("[rogue] the tier upgrade of Sophisticated Storage could not be reached: {}", e.toString());
            return 0;
        }
        Player who = p != null ? p : FakePlayerFactory.getMinecraft(camp);
        int done = 0;
        for (Barrel b : scan(camp, d)) {
            if (done >= max) {
                break;
            }
            if (b.tier() != fromTier) {
                continue;
            }
            ItemStack use = new ItemStack(item, 1);
            try {
                Object r = m.invoke(item, use, camp, b.pos(), camp.getBlockState(b.pos()), who);
                boolean ok = use.isEmpty() || (r instanceof InteractionResult ir && ir.consumesAction() && tierOfBlock(camp.getBlockState(b.pos())) == fromTier + 1);
                if (ok && tierOfBlock(camp.getBlockState(b.pos())) == fromTier + 1) {
                    done++;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                DeutschQuest.LOGGER.warn("[rogue] barrel at {} could not be upgraded: {}", b.pos(), e.toString());
            }
        }
        return done;
    }

    // ------------------------------------------------------------------ stack upgrades

    /** The lowest stack level among the barrels that can take a better one (below what the camp allows), or -1. */
    static int lowestStack(List<Barrel> all, int campTier) {
        int lowest = -1;
        for (Barrel b : all) {
            if (b.freeSlot() >= 0 && b.stack() < allowed(campTier) && (lowest < 0 || b.stack() < lowest)) {
                lowest = b.stack();
            }
        }
        return lowest;
    }

    static int countAtStack(List<Barrel> all, int level) {
        int n = 0;
        for (Barrel b : all) {
            n += b.freeSlot() >= 0 && b.stack() == level ? 1 : 0;
        }
        return n;
    }

    /** Puts the next stack upgrade into up to {@code max} barrels that have the given level. Returns how many got it. */
    static int upgradeStack(ServerLevel camp, RogueData d, int fromLevel, int max) {
        Item item = Hall.item(Hall.SS, "stack_upgrade_tier_" + (fromLevel + 1));
        if (item == null) {
            return 0;
        }
        int done = 0;
        for (Barrel b : scan(camp, d)) {
            if (done >= max) {
                break;
            }
            if (b.freeSlot() < 0 || b.stack() != fromLevel) {
                continue;
            }
            BlockEntity be = camp.getBlockEntity(b.pos());
            IItemHandlerModifiable ups = be == null ? null : upgradeSlots(be);
            if (ups == null) {
                continue;
            }
            try {
                ups.setStackInSlot(b.freeSlot(), new ItemStack(item));
                try {
                    Object wrapper = be.getClass().getMethod("getStorageWrapper").invoke(be);
                    Object handler = wrapper.getClass().getMethod("getUpgradeHandler").invoke(wrapper);
                    handler.getClass().getMethod("refreshUpgradeWrappers").invoke(handler);
                } catch (ReflectiveOperationException ignored) {
                    // the handler refreshes itself when its contents change
                }
                be.setChanged();
                camp.sendBlockUpdated(b.pos(), camp.getBlockState(b.pos()), camp.getBlockState(b.pos()), 3);
                done++;
            } catch (RuntimeException e) {
                DeutschQuest.LOGGER.warn("[rogue] stack upgrade for the barrel at {} failed: {}", b.pos(), e.toString());
            }
        }
        return done;
    }

    /** How many slots (all barrels together), for the menu. */
    static int capacity(ServerLevel camp, RogueData d) {
        int n = 0;
        for (BlockPos p : Stash.blocks(camp, d)) {
            BlockEntity be = camp.getBlockEntity(p);
            if (be != null) {
                IItemHandler h = be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
                n += h == null ? 0 : h.getSlots();
            }
        }
        return n;
    }
}
