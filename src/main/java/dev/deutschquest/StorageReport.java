package dev.deutschquest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

/**
 * Reads what is really inside a container so a scenario can be built from <b>verified</b> facts. Works with any block that exposes an item handler or is a vanilla container
 * (chests, barrels, and the storage mods: Sophisticated Storage, Tom's Simple Storage, Create vaults, ...), so no mod-specific code is needed.
 */
public final class StorageReport {
    public static final int MINIMUM = 64;

    /** Either two under-stocked items with their counts, or a {@code problem} message for the player. {@code null} from {@link #scan} means: not a container. */
    public record Facts(String name1, int count1, String name2, int count2, String problem) {}

    private StorageReport() {}

    public static Facts scan(Level world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be == null) {
            return null;
        }
        Map<String, Integer> counts = new HashMap<>();
        Map<String, ItemStack> sample = new HashMap<>();
        var cap = be.getCapability(ForgeCapabilities.ITEM_HANDLER);
        if (cap.isPresent()) {
            IItemHandler h = cap.orElseThrow(IllegalStateException::new);
            for (int i = 0; i < h.getSlots(); i++) {
                add(counts, sample, h.getStackInSlot(i));
            }
        } else if (be instanceof Container c) {
            for (int i = 0; i < c.getContainerSize(); i++) {
                add(counts, sample, c.getItem(i));
            }
        } else {
            return null;
        }
        if (counts.size() < 2) {
            return new Facts("", 0, "", 0, "Dieses Lager enthält weniger als zwei verschiedene Artikel; für einen Bericht braucht es mindestens zwei.");
        }
        List<Map.Entry<String, Integer>> low = new ArrayList<>(counts.entrySet().stream().filter(e -> e.getValue() < MINIMUM).toList());
        low.sort(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()));
        if (low.size() < 2) {
            return new Facts("", 0, "", 0, "Hier liegt von fast allem mindestens ein voller Stapel (" + MINIMUM + "); es gibt nichts anzufordern.");
        }
        Map.Entry<String, Integer> a = low.get(0);
        Map.Entry<String, Integer> b = low.get(1);
        return new Facts(label(a.getKey(), sample.get(a.getKey())), a.getValue(), label(b.getKey(), sample.get(b.getKey())), b.getValue(), null);
    }

    private static void add(Map<String, Integer> counts, Map<String, ItemStack> sample, ItemStack s) {
        if (s.isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        counts.merge(id, s.getCount(), Integer::sum);
        sample.putIfAbsent(id, s);
    }

    /** The German name from the vocabulary if there is one, else the item's own name; control characters removed, length bounded (it can be a name the player typed). */
    static String label(String id, ItemStack s) {
        Word w = Vocab.BY_MC.get(id);
        String n = w != null ? w.full() : s.getItem().getDescription().getString();
        n = n.replaceAll("[\\p{Cntrl}§]", " ").strip();
        return n.length() > 40 ? n.substring(0, 40) : n;
    }
}
