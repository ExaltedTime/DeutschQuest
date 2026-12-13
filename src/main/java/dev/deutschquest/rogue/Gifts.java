package dev.deutschquest.rogue;

import java.util.List;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The handbooks that other mods hand every new player (Terramity's guidebook comes with an advancement, other mods give theirs at the first login): in this game
 * the camp is where everything is explained, so they only get in the way. They are taken out of the inventory again within a second, during the first minute after a login (a book found or made later is the player's). Nothing is
 * patched in the other mods: they hand the book out, we take it away.
 */
public final class Gifts {
    /** Exactly these item ids are gifts (any NBT: Patchouli's one item is every Patchouli book, among them Terramity's and Iron's Spells 'n Spellbooks'). */
    private static final List<String> EXACT = List.of(
            "patchouli:guide_book",
            "netherman:azazel_guide_book",
            "hexerei:book_of_shadows");

    private Gifts() {}

    /** True for an item id that is a mod's handbook: the exact ids above, and names that say so ("guide_book", "guidebook", "handbook", "book_of_shadows"). */
    public static boolean isHandbook(String id) {
        if (id == null) {
            return false;
        }
        if (EXACT.contains(id)) {
            return true;
        }
        String path = id.substring(id.indexOf(':') + 1);
        return path.contains("guide_book") || path.contains("guidebook") || path.contains("handbook") || path.contains("book_of_shadows") || path.equals("starter_book") || path.equals("welcome_book");
    }

    /** How long after a login the handbooks are taken (ticks): the mods give them in the first seconds; a book found or made later is the player's. */
    static final int WINDOW = 20 * 60;

    private static final java.util.Map<java.util.UUID, Integer> UNTIL = new java.util.HashMap<>();

    /** Called when a player has logged in: for the next minute the handbooks the other mods hand out are taken away again. */
    public static void watch(ServerPlayer p) {
        UNTIL.put(p.getUUID(), p.server.getTickCount() + WINDOW);
        strip(p);
    }

    /** Once a second: takes the handbooks out of everybody who has logged in within the last minute. */
    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Integer until = UNTIL.get(p.getUUID());
            if (until != null) {
                if (now > until) {
                    UNTIL.remove(p.getUUID());
                } else {
                    strip(p);
                }
            }
        }
    }

    /** Removes the handbooks from a player's inventory (main, armour and off hand); returns how many stacks went. */
    public static int strip(ServerPlayer p) {
        int n = 0;
        for (List<ItemStack> part : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (int i = 0; i < part.size(); i++) {
                ItemStack s = part.get(i);
                if (!s.isEmpty()) {
                    ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
                    if (id != null && isHandbook(id.toString())) {
                        part.set(i, ItemStack.EMPTY);
                        n++;
                    }
                }
            }
        }
        if (n > 0) {
            p.inventoryMenu.broadcastChanges();
            DeutschQuest.LOGGER.info("[rogue] {} handbook(s) of other mods taken out of {}'s inventory", n, p.getGameProfile().getName());
        }
        return n;
    }
}
