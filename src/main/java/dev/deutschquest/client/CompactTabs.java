package dev.deutschquest.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.deutschquest.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;

/**
 * Creative inventory: a mod that adds several creative tabs gets ONE tab (its first), and the others become subtabs in a vertical strip at the left of the screen,
 * above them an "Alle" subtab with everything of the mod. Vanilla's tabs and mods with a single tab are left alone. Search still finds everything (it does not use the tabs),
 * and nothing is removed: the other tabs still exist, they are only not shown as tabs. {@code [rogue] compactCreativeTabs = false} turns it off.
 * The screen is changed by {@link dev.deutschquest.mixin.CreativeScreenMixin}.
 */
public final class CompactTabs {
    static final int BTN = 24;
    static final int GAP = 2;

    /** One mod's tabs: the shown tab, and what stands behind it (the first entry of {@code subs} is the shown tab itself). */
    public static final class Group {
        final String namespace;
        final CreativeModeTab rep;
        final List<CreativeModeTab> subs = new ArrayList<>();

        Group(String ns, CreativeModeTab rep) {
            this.namespace = ns;
            this.rep = rep;
        }

        String modName() {
            return ModList.get().getModContainerById(namespace).map(c -> c.getModInfo().getDisplayName()).orElse(namespace);
        }
    }

    private static final Map<CreativeModeTab, Group> GROUPS = new HashMap<>();
    private static final Set<CreativeModeTab> HIDDEN = new HashSet<>();
    /** Which subtab each mod has open: 0 = Alle, n = the n-th tab of the mod. */
    private static final Map<String, Integer> OPEN = new HashMap<>();

    /** For the test client: the tab that the screen should open on next time. */
    public static CreativeModeTab wanted;

    private CompactTabs() {}

    /** The tabs the screen should show: the given list without the tabs that are folded into a mod's first tab. Called by the screen when it is set up. */
    public static List<CreativeModeTab> visible(List<CreativeModeTab> all) {
        GROUPS.clear();
        HIDDEN.clear();
        if (!Settings.compactCreativeTabs) {
            return all;
        }
        try {
            Map<String, List<CreativeModeTab>> byMod = new LinkedHashMap<>();
            for (CreativeModeTab t : all) {
                ResourceLocation key = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(t);
                if (key == null || key.getNamespace().equals("minecraft") || t.getType() != CreativeModeTab.Type.CATEGORY || !t.shouldDisplay()) {
                    continue;
                }
                byMod.computeIfAbsent(key.getNamespace(), k -> new ArrayList<>()).add(t);
            }
            for (Map.Entry<String, List<CreativeModeTab>> e : byMod.entrySet()) {
                if (e.getValue().size() < 2) {
                    continue;
                }
                Group g = new Group(e.getKey(), e.getValue().get(0));
                g.subs.addAll(e.getValue());
                GROUPS.put(g.rep, g);
                HIDDEN.addAll(e.getValue().subList(1, e.getValue().size()));
            }
            if (HIDDEN.isEmpty()) {
                return all;
            }
            List<CreativeModeTab> out = new ArrayList<>(all);
            out.removeAll(HIDDEN);
            return out;
        } catch (RuntimeException | LinkageError ex) {
            dev.deutschquest.DeutschQuest.LOGGER.warn("[client] the creative tabs could not be compacted ({})", ex.toString());
            GROUPS.clear();
            HIDDEN.clear();
            return all;
        }
    }

    /** The group that this tab stands for, or null. */
    public static Group group(CreativeModeTab tab) {
        return tab == null ? null : GROUPS.get(tab);
    }

    /** True for a tab that is folded into another one (it is not on the screen any more). */
    public static boolean hidden(CreativeModeTab tab) {
        return HIDDEN.contains(tab);
    }

    static int open(Group g) {
        return Math.min(OPEN.getOrDefault(g.namespace, 0), g.subs.size());
    }

    public static void choose(Group g, int sub) {
        OPEN.put(g.namespace, Math.max(0, Math.min(sub, g.subs.size())));
    }

    /** What the shown tab holds right now: the whole mod ("Alle", every item once) or one of its tabs. */
    public static Collection<ItemStack> items(CreativeModeTab tab, Collection<ItemStack> own) {
        Group g = group(tab);
        if (g == null) {
            return own;
        }
        int o = open(g);
        if (o > 0) {
            return g.subs.get(o - 1).getDisplayItems();
        }
        List<ItemStack> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CreativeModeTab t : g.subs) {
            for (ItemStack s : t.getDisplayItems()) {
                String k = BuiltInRegistries.ITEM.getKey(s.getItem()) + (s.hasTag() ? s.getTag().toString() : "");
                if (seen.add(k)) {
                    all.add(s);
                }
            }
        }
        return all;
    }

    /** The name of a folded tab on the tab bar: the mod's name ("Alex's Caves"), not the name of the mod's first tab. Other tabs keep theirs. */
    public static Component tabName(CreativeModeTab tab, Component own) {
        Group g = group(tab);
        return g == null ? own : Component.literal(g.modName());
    }

    /** The name over the item grid: the mod's name for "Alle", else the proper name of the open subtab. */
    public static Component title(CreativeModeTab tab, Component own) {
        Group g = group(tab);
        if (g == null) {
            return own;
        }
        int o = open(g);
        return o == 0 ? tabName(tab, own) : g.subs.get(o - 1).getDisplayName();
    }

    private static Component subName(Group g, int i) {
        return i == 0 ? Component.literal("Alle") : g.subs.get(i - 1).getDisplayName();
    }

    private static ItemStack icon(Group g, int i) {
        return i == 0 ? new ItemStack(Items.ENDER_CHEST) : g.subs.get(i - 1).getIconItem();
    }

    // ---- the strip ----

    /** How many buttons fit under each other on this window (the rest go into a further column to the left). */
    private static int perColumn(int top) {
        int free = Minecraft.getInstance().getWindow().getGuiScaledHeight() - 8;
        return Math.max(1, Math.min((free - 4) / (BTN + GAP), 12));
    }

    private static int slotX(int left, int top, int i) {
        return left - BTN - 3 - (i / perColumn(top)) * (BTN + GAP);
    }

    /** The first column starts level with the screen's top and is moved up only as far as needed to stay on the window. */
    private static int slotY(int top, int count, int i) {
        int per = perColumn(top);
        int rows = Math.min(count, per);
        int start = Math.max(4, Math.min(top + 4, Minecraft.getInstance().getWindow().getGuiScaledHeight() - 4 - rows * (BTN + GAP)));
        return start + (i % per) * (BTN + GAP);
    }

    /** Which button is at the point (-1 for none). left and top are the screen's own corner. */
    static int hit(Group g, int left, int top, double mx, double my) {
        for (int i = 0; i <= g.subs.size(); i++) {
            int x = slotX(left, top, i);
            int y = slotY(top, g.subs.size() + 1, i);
            if (mx >= x && mx < x + BTN && my >= y && my < y + BTN) {
                return i;
            }
        }
        return -1;
    }

    public static void draw(GuiGraphics g, CreativeModeTab tab, int left, int top, int mx, int my) {
        Group gr = group(tab);
        if (gr == null) {
            return;
        }
        int sel = open(gr);
        int hover = hit(gr, left, top, mx, my);
        for (int i = 0; i <= gr.subs.size(); i++) {
            int x = slotX(left, top, i);
            int y = slotY(top, gr.subs.size() + 1, i);
            int border = i == sel ? 0xFFD9A441 : 0xFF000000;
            g.fill(x - 1, y - 1, x + BTN + 1, y + BTN + 1, border);
            g.fill(x, y, x + BTN, y + BTN, i == sel ? 0xFF4A4A56 : (i == hover ? 0xFF55555F : 0xFF3A3A44));
            g.renderItem(icon(gr, i), x + (BTN - 16) / 2, y + (BTN - 16) / 2);
        }
        if (hover >= 0) {
            g.renderTooltip(Minecraft.getInstance().font, subName(gr, hover), mx, my);
        }
    }

    /** A click on the strip: true if it was one (the screen then does nothing else). */
    public static boolean click(CreativeModeTab tab, int left, int top, double mx, double my) {
        Group gr = group(tab);
        if (gr == null) {
            return false;
        }
        int i = hit(gr, left, top, mx, my);
        if (i < 0) {
            return false;
        }
        choose(gr, i);
        return true;
    }

    /** For the test client: the mods that have a folded tab. */
    public static List<String> namespaces() {
        List<String> l = new ArrayList<>();
        for (Group g : GROUPS.values()) {
            l.add(g.namespace + "=" + g.subs.size());
        }
        return l;
    }

    /** For the test client: the shown tab of the mod with this namespace, or null. */
    public static CreativeModeTab repOf(String ns) {
        for (Group g : GROUPS.values()) {
            if (g.namespace.equals(ns)) {
                return g.rep;
            }
        }
        return null;
    }
}
