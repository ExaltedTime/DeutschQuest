package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The enchantment catalogue in the research building: every enchantment of every installed mod, grouped by mod. What the player has researched is shown with its German
 * name and description; the rest only as a hidden entry with its rarity and what researching it would cost, so the catalogue fills up with the research. In test mode, or
 * with {@code [rogue] enchantBrowserAll}, everything is readable.
 */
public final class EnchantBrowser {
    private static final int PAGE = 12;

    private EnchantBrowser() {}

    /** Whether the player may read the name and description of this enchantment. */
    static boolean visible(RogueData.Rec r, String id) {
        return r.known.contains(id) || Settings.enchantBrowserAll || TestMode.on();
    }

    /** All registered enchantments, by namespace (Minecraft first, then the other mods by name). */
    static Map<String, List<String>> byMod() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        List<String> all = new ArrayList<>();
        for (ResourceLocation k : BuiltInRegistries.ENCHANTMENT.keySet()) {
            all.add(k.toString());
        }
        all.sort(Comparator.comparing((String s) -> !s.startsWith("minecraft:")).thenComparing(EnchantBrowser::modName, String.CASE_INSENSITIVE_ORDER).thenComparing(s -> s));
        for (String id : all) {
            out.computeIfAbsent(id.substring(0, id.indexOf(':')), k -> new ArrayList<>()).add(id);
        }
        return out;
    }

    static String modName(String id) {
        String ns = id.substring(0, id.indexOf(':'));
        if ("minecraft".equals(ns)) {
            return "Minecraft";
        }
        return net.minecraftforge.fml.ModList.get().getModContainerById(ns).map(c -> c.getModInfo().getDisplayName()).orElse(ns);
    }

    /** The enchantments of one mod in display order: researched (or readable) ones by name first, then the hidden ones from common to very rare. */
    static List<String> listOf(RogueData.Rec r, String ns) {
        List<String> ids = new ArrayList<>(byMod().getOrDefault(ns, List.of()));
        ids.sort(Comparator.comparing((String s) -> !visible(r, s))
                .thenComparing(s -> visible(r, s) ? Enchants.name(s).toLowerCase(java.util.Locale.ROOT) : String.format("%d", rarityOf(s)))
                .thenComparing(s -> s));
        return ids;
    }

    private static int rarityOf(String id) {
        Enchantment e = BuiltInRegistries.ENCHANTMENT.get(ResourceLocation.tryParse(id));
        return e == null ? 0 : e.getRarity().ordinal();
    }

    private static String rarityLabel(Enchantment e) {
        return switch (e.getRarity()) {
            case COMMON -> "gewöhnlich";
            case UNCOMMON -> "ungewöhnlich";
            case RARE -> "selten";
            case VERY_RARE -> "sehr selten";
        };
    }

    private static Component glyphs() {
        return Component.literal("xxxxxxxxxx xxx").withStyle(Style.EMPTY.withFont(new ResourceLocation("minecraft", "alt")).withObfuscated(true).withColor(ChatFormatting.DARK_PURPLE));
    }

    private static String levels(Enchantment e) {
        return e.getMaxLevel() <= 1 ? "eine Stufe" : "bis Stufe " + e.getMaxLevel();
    }

    // ------------------------------------------------------------------ panels

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        Map<String, List<String>> mods = byMod();
        List<String> keys = new ArrayList<>(mods.keySet());
        int known = 0;
        int all = 0;
        Panel.Builder b = Panel.of(Component.literal("Verzauberungskatalog"));
        for (String ns : keys) {
            List<String> ids = mods.get(ns);
            int k = 0;
            for (String id : ids) {
                k += r.known.contains(id) ? 1 : 0;
            }
            known += k;
            all += ids.size();
            b.card(Ui.icon(Items.ENCHANTED_BOOK), Ui.white(modName(ids.get(0))), k == ids.size() ? Ui.green(k + "/" + ids.size()) : Ui.aqua(k + "/" + ids.size()),
                    Ui.gray(ids.size() + (ids.size() == 1 ? " Verzauberung" : " Verzauberungen")));
        }
        b.sub(Ui.aqua(known + " von " + all + " erforscht"));
        b.text(Ui.gray(Settings.enchantBrowserAll || TestMode.on()
                ? "Alles ist lesbar" + (TestMode.on() ? " (Testmodus)." : " (in der Konfiguration eingestellt).")
                : "Was du erforscht hast, steht hier mit Namen und Beschreibung. Der Rest bleibt verborgen: Du siehst nur, wie selten er ist und was die Forschung kostet."));
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < keys.size()) {
                openMod(p, d, keys.get(i), 0);
            } else if (i >= 0) {
                RogueUi.openResearch(p, d);
            }
        });
    }

    static void openMod(ServerPlayer p, RogueData d, String ns, int page) {
        RogueData.Rec r = d.of(p.getUUID());
        List<String> ids = listOf(r, ns);
        if (ids.isEmpty()) {
            open(p, d);
            return;
        }
        int pages = (ids.size() + PAGE - 1) / PAGE;
        int pg = Math.max(0, Math.min(page, pages - 1));
        int from = pg * PAGE;
        int to = Math.min(ids.size(), from + PAGE);
        Panel.Builder b = Panel.of(Component.literal(modName(ids.get(0)))).sub(Ui.aqua(ids.size() + " Verzauberungen" + (pages > 1 ? "  ·  Seite " + (pg + 1) + "/" + pages : "")));
        for (int i = from; i < to; i++) {
            String id = ids.get(i);
            Enchantment e = BuiltInRegistries.ENCHANTMENT.get(ResourceLocation.tryParse(id));
            boolean vis = visible(r, id);
            Component tag = r.known.contains(id) ? Ui.green("erforscht") : vis ? Ui.yellow("lesbar") : r.experienced.containsKey(id) ? Ui.yellow("getragen") : Ui.gray("verborgen");
            b.card(Ui.icon(Items.ENCHANTED_BOOK), vis ? Ui.white(Enchants.name(id)) : glyphs(), tag,
                    Ui.gray((e == null ? "?" : rarityLabel(e) + " · " + levels(e) + (e.isCurse() ? " · Fluch" : e.isTreasureOnly() ? " · nur als Fund" : ""))));
        }
        int shown = to - from;
        final boolean more = pg + 1 < pages;
        final boolean less = pg > 0;
        if (more) {
            b.button("Weiter", 0);
        }
        if (less) {
            b.button("Vorherige", 0);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < shown) {
                detail(p, d, ns, pg, ids.get(from + i));
                return;
            }
            int k = i - shown;
            if (i < 0) {
                return;
            }
            if (more && k == 0) {
                openMod(p, d, ns, pg + 1);
            } else if (less && k == (more ? 1 : 0)) {
                openMod(p, d, ns, pg - 1);
            } else {
                open(p, d);
            }
        });
    }

    private static void detail(ServerPlayer p, RogueData d, String ns, int page, String id) {
        RogueData.Rec r = d.of(p.getUUID());
        Enchantment e = BuiltInRegistries.ENCHANTMENT.get(ResourceLocation.tryParse(id));
        boolean vis = visible(r, id);
        Panel.Builder b = Panel.of(vis ? Component.literal(Enchants.name(id)) : glyphs()).sub(Ui.aqua(modName(id)));
        if (e != null) {
            String flags = (e.isCurse() ? "  ·  Fluch" : "") + (e.isTreasureOnly() ? "  ·  nur als Fund" : "") + (!e.isTradeable() && !e.isTreasureOnly() ? "  ·  nicht handelbar" : "");
            b.text(Ui.white(rarityLabel(e).substring(0, 1).toUpperCase(java.util.Locale.ROOT) + rarityLabel(e).substring(1) + "  ·  " + levels(e) + flags));
        }
        if (vis) {
            Enchants.Info info = Enchants.info(id);
            b.text(Ui.white(info != null ? info.description() : "Für diese Verzauberung ist noch keine Beschreibung hinterlegt."));
            if (!r.known.contains(id)) {
                b.text(Ui.gray("Noch nicht erforscht; du siehst sie, weil der Katalog alles zeigt."));
            }
        } else {
            b.text(Ui.gray("Noch nicht erforscht. Bring sie von einer Expedition heim, indem du sie dort trägst oder erbeutest, und erforsche sie am Forschungstisch."));
            b.text(Ui.gray("Die Forschung würde kosten: " + Research.costLine(id)));
            if (r.experienced.containsKey(id)) {
                b.text(Ui.yellow("Du hast sie schon auf einer Expedition erlebt."));
            }
        }
        boolean research = r.experienced.containsKey(id) && !r.known.contains(id) && !Settings.germanResearch;
        if (research) {
            b.button("Erforschen", 1);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (research && i == 0) {
                Research.openDetail(p, d, id);
            } else if (i >= 0) {
                openMod(p, d, ns, page);
            }
        });
    }
}
