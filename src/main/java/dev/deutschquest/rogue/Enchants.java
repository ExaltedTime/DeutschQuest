package dev.deutschquest.rogue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Enchantment research. Every enchantment works from the start, but its name and description are hidden (a glitching glyph font on the client) until the player
 * has carried it on an expedition and then described, in mostly correct German, what it does. The true descriptions live in rogue/enchants.tsv; for enchantments
 * of other mods the mod's own description text is used when it has one.
 */
public final class Enchants {
    public record Info(String id, String name, String description, List<String> keywords) {}

    private static final Map<String, Info> TABLE = new LinkedHashMap<>();
    private static boolean loaded;

    private Enchants() {}

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (InputStream in = Enchants.class.getResourceAsStream("/data/deutschquest/deutschquest/rogue/enchants.tsv")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\\|", -1);
                if (f.length >= 4) {
                    TABLE.put(f[0].strip(), new Info(f[0].strip(), f[1].strip(), f[2].strip(), List.of(f[3].strip().split(","))));
                }
            }
        } catch (java.io.IOException e) {
            DeutschQuest.LOGGER.warn("[rogue] enchantments table not read: {}", e.toString());
        }
    }

    public static Map<String, Info> table() {
        load();
        return TABLE;
    }

    /** The reference description of an enchantment (table, else the mod's own text), or null if there is none. */
    public static Info info(String id) {
        load();
        Info t = TABLE.get(id);
        if (t != null) {
            return t;
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return null;
        }
        String key = "enchantment." + rl.getNamespace() + "." + rl.getPath() + ".desc";
        Language lang = Language.getInstance();
        if (!lang.has(key)) {
            return null;
        }
        String text = lang.getOrDefault(key);
        List<String> kw = new ArrayList<>();
        for (String w : text.split("[^\\p{L}]+")) {
            if (w.length() >= 5 && kw.size() < 6) {
                kw.add(w.toLowerCase(Locale.ROOT));
            }
        }
        return new Info(id, name(id), text, kw);
    }

    public static String name(String id) {
        Info t = TABLE.get(id);
        if (t != null) {
            return t.name();
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Enchantment e = rl == null ? null : BuiltInRegistries.ENCHANTMENT.get(rl);
        return e == null ? id : Component.translatable(e.getDescriptionId()).getString();
    }

    /** Development: writes every registered enchantment (vanilla and from other mods) with its properties to config/deutschquest/enchant-dump.tsv; returns the number. */
    public static int dump() {
        List<String> lines = new ArrayList<>();
        lines.add("id\tdescriptionId\tname\trarity\tminLevel\tmaxLevel\tcategory\ttreasure\tcurse\ttradeable\tdiscoverable\tbooks\tmodDesc");
        Language lang = Language.getInstance();
        for (var en : BuiltInRegistries.ENCHANTMENT.entrySet()) {
            Enchantment e = en.getValue();
            ResourceLocation id = en.getKey().location();
            String descKey = "enchantment." + id.getNamespace() + "." + id.getPath() + ".desc";
            lines.add(String.join("\t", id.toString(), e.getDescriptionId(), Component.translatable(e.getDescriptionId()).getString(), e.getRarity().name(), String.valueOf(e.getMinLevel()),
                    String.valueOf(e.getMaxLevel()), e.category.name(), String.valueOf(e.isTreasureOnly()), String.valueOf(e.isCurse()), String.valueOf(e.isTradeable()),
                    String.valueOf(e.isDiscoverable()), String.valueOf(e.isAllowedOnBooks()), lang.has(descKey) ? lang.getOrDefault(descKey).replace('\t', ' ').replace('\n', ' ') : ""));
        }
        try {
            java.nio.file.Path f = dev.deutschquest.Platform.configDir().resolve("deutschquest").resolve("enchant-dump.tsv");
            java.nio.file.Files.createDirectories(f.getParent());
            java.nio.file.Files.write(f, lines, StandardCharsets.UTF_8);
        } catch (java.io.IOException ex) {
            DeutschQuest.LOGGER.warn("[rogue] could not write the enchantment dump: {}", ex.toString());
        }
        return lines.size() - 1;
    }

    // ------------------------------------------------------------------ the research table

    public static void open(ServerPlayer p, RogueData d) {
        if (!dev.deutschquest.Settings.germanResearch) {
            Research.open(p, d);
            return;
        }
        RogueData.Rec r = d.of(p.getUUID());
        List<String> ids = new ArrayList<>(r.experienced.keySet());
        ids.removeAll(r.known);
        Panel.Builder b = Panel.of(Component.literal("Verzauberungen erforschen")).sub(Ui.aqua(r.known.size() + " erforscht"));
        if (ids.isEmpty()) {
            b.text(Ui.white("Nichts zu erforschen. Nimm verzauberte Ausrüstung auf eine Expedition mit: Was du dort erlebst, kannst du hier beschreiben."));
        } else {
            b.text(Ui.gray("Diese Verzauberungen hast du auf einer Expedition getragen. Beschreibe auf Deutsch, was eine davon bewirkt, dann kennst du ihren Namen und ihre Beschreibung."));
        }
        int shown = Math.min(40, ids.size());
        for (int i = 0; i < shown; i++) {
            String item = r.experienced.get(ids.get(i));
            net.minecraft.world.item.Item it = item == null ? null : itemOfDescription(item);
            b.card(new net.minecraft.world.item.ItemStack(it == null ? net.minecraft.world.item.Items.ENCHANTED_BOOK : it),
                    Component.literal("xxxxxxxxxx xxx").withStyle(net.minecraft.network.chat.Style.EMPTY.withFont(new ResourceLocation("minecraft", "alt")).withObfuscated(true).withColor(ChatFormatting.DARK_PURPLE)),
                    Component.literal("unbekannt").withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.literal("Getragen auf: ").append(Component.translatable(item == null ? "item.minecraft.air" : item)).withStyle(ChatFormatting.GRAY));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < shown) {
                ask(p, d, ids.get(i));
            } else if (i >= 0) {
                RogueUi.openResearch(p, d);
            }
        });
    }

    private static net.minecraft.world.item.Item itemOfDescription(String descriptionId) {
        for (net.minecraft.world.item.Item it : BuiltInRegistries.ITEM) {
            if (descriptionId.equals(it.getDescriptionId())) {
                return it;
            }
        }
        return null;
    }

    private static void ask(ServerPlayer p, RogueData d, String id) {
        Info info = info(id);
        if (info == null && dev.deutschquest.LlmService.gateway() == null) {
            Ui.result(p, Component.literal("Keine Vergleichsbeschreibung").withStyle(ChatFormatting.GOLD),
                    List.of(Ui.white("Für diese Verzauberung gibt es keine Beschreibung zum Vergleichen. Ohne Sprachmodell kann deine Erklärung nicht geprüft werden (Einstellung llm.backend).")), () -> open(p, d));
            return;
        }
        RogueData.Rec r = d.of(p.getUUID());
        String item = r.experienced.get(id);
        List<Component> lines = List.of(
                Component.literal("Was bewirkt diese Verzauberung?").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Sie war auf: ").append(Component.translatable(item == null ? "item.minecraft.air" : item)),
                Component.literal("Beschreibe in ein bis drei Sätzen auf Deutsch, was du von ihr erlebt hast."));
        boolean ok = Net.write(p, "Verzauberung erforschen", lines, 4, 80, "", (action, text) -> {
            if (action != 0 || text == null) {
                open(p, d);
                return;
            }
            submit(p, d, id, text);
        });
        if (!ok) {
            p.sendSystemMessage(Component.literal("Das Schreibfenster konnte nicht geöffnet werden.").withStyle(ChatFormatting.RED));
        }
    }

    /** Judges the player's description of an enchantment and unlocks it if it is right (also used by the self test). */
    public static void submit(ServerPlayer p, RogueData d, String id, String text) {
        Info info = info(id);
        Msg("Deine Erklärung wird geprüft …", p);
        String facts = info == null ? "Unbekannt (nur das Sprachmodell kann hier urteilen)." : name(id) + ": " + info.description();
        Judge.judge(p, "ench:" + id, "Der Spieler beschreibt auf Deutsch, was die Verzauberung bewirkt. Akzeptiere jede sinngemäß richtige Beschreibung.",
                facts, text, info == null ? List.of() : info.keywords(), res -> finish(p, d, id, text, res));
    }

    private static void Msg(String s, ServerPlayer p) {
        dev.deutschquest.Msg.actionbar(p, Component.literal(s).withStyle(ChatFormatting.AQUA));
    }

    private static void finish(ServerPlayer p, RogueData d, String id, String text, Judge.Result res) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Component> lines = new ArrayList<>();
        Info info = info(id);
        Component title;
        if (res.accepted()) {
            r.known.add(id);
            r.experienced.remove(id);
            int w = res.verdict() == dev.deutschquest.llm.Verdict.CORRECT ? 15 : 8;
            r.wissen += w;
            d.setDirty();
            sync(p, d);
            title = Component.literal("Erforscht: " + name(id)).withStyle(ChatFormatting.GREEN);
            if (info != null) {
                lines.add(Ui.white(info.description()));
            }
            lines.add(Ui.aqua("+" + w + " Wissen"));
        } else {
            title = Component.literal("Noch nicht erforscht").withStyle(ChatFormatting.YELLOW);
            lines.add(Ui.white("Das trifft es noch nicht. Beobachte die Verzauberung auf der nächsten Expedition genauer; du kannst es jederzeit wieder versuchen."));
        }
        if (!res.explanation().isBlank()) {
            lines.add(Ui.gray(res.explanation()));
        }
        if (!res.corrected().isBlank() && res.verdict() != dev.deutschquest.llm.Verdict.CORRECT) {
            lines.add(Ui.green("Korrekturvorschlag: " + res.corrected()));
        }
        lines.add(Component.literal("Geprüft von: " + res.backend()).withStyle(ChatFormatting.DARK_GRAY));
        Ui.result(p, title, lines, () -> open(p, d));
    }

    /** Tells the client which enchantments are known (everything else is shown in glyphs). */
    public static void sync(ServerPlayer p, RogueData d) {
        Net.sendKnown(p, new ArrayList<>(d.of(p.getUUID()).known));
    }
}
