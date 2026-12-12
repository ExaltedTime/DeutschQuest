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

    // ------------------------------------------------------------------ the research table

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<String> ids = new ArrayList<>(r.experienced.keySet());
        ids.removeAll(r.known);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Verzauberungen erforschen").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (ids.isEmpty()) {
            lines.add(Component.literal("Nichts zu erforschen. Nimm verzauberte Ausrüstung auf eine Expedition mit: Was du dort erlebst, kannst du hier beschreiben."));
            lines.add(Component.literal("Bereits erforscht: " + r.known.size()).withStyle(ChatFormatting.GRAY));
            Net.dialog(p, lines, List.of("Zurück"), i -> RogueUi.openResearch(p, d));
            return;
        }
        lines.add(Component.literal("Diese Verzauberungen hast du auf einer Expedition getragen. Beschreibe auf Deutsch, was eine davon bewirkt: dann kennst du ihren Namen und ihre Beschreibung."));
        List<String> options = new ArrayList<>();
        int shown = Math.min(5, ids.size());
        for (int i = 0; i < shown; i++) {
            options.add("Unbekannte Verzauberung " + (i + 1));
        }
        options.add("Zurück");
        Net.dialog(p, lines, options, i -> {
            if (i >= 0 && i < shown) {
                ask(p, d, ids.get(i));
            } else {
                RogueUi.openResearch(p, d);
            }
        });
    }

    private static void ask(ServerPlayer p, RogueData d, String id) {
        Info info = info(id);
        if (info == null && dev.deutschquest.LlmService.gateway() == null) {
            Net.result(p, List.of(Component.literal("Keine Vergleichsbeschreibung").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("Für diese Verzauberung gibt es keine Beschreibung zum Vergleichen. Ohne Sprachmodell kann deine Erklärung nicht geprüft werden (Einstellung llm.backend).")), () -> open(p, d));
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
        if (res.accepted()) {
            r.known.add(id);
            r.experienced.remove(id);
            int w = res.verdict() == dev.deutschquest.llm.Verdict.CORRECT ? 15 : 8;
            r.wissen += w;
            d.setDirty();
            sync(p, d);
            lines.add(Component.literal("Erforscht: " + name(id)).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            if (info != null) {
                lines.add(Component.literal(info.description()).withStyle(ChatFormatting.WHITE));
            }
            lines.add(Component.literal("+" + w + " Wissen").withStyle(ChatFormatting.AQUA));
        } else {
            lines.add(Component.literal("Noch nicht erforscht").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            lines.add(Component.literal("Das trifft es noch nicht. Beobachte die Verzauberung auf der nächsten Expedition genauer; du kannst es jederzeit wieder versuchen."));
        }
        if (!res.explanation().isBlank()) {
            lines.add(Component.literal(res.explanation()).withStyle(ChatFormatting.GRAY));
        }
        if (!res.corrected().isBlank() && res.verdict() != dev.deutschquest.llm.Verdict.CORRECT) {
            lines.add(Component.literal("Korrekturvorschlag: " + res.corrected()).withStyle(ChatFormatting.GREEN));
        }
        lines.add(Component.literal("Geprüft von: " + res.backend()).withStyle(ChatFormatting.DARK_GRAY));
        Net.result(p, lines, () -> open(p, d));
    }

    /** Tells the client which enchantments are known (everything else is shown in glyphs). */
    public static void sync(ServerPlayer p, RogueData d) {
        Net.sendKnown(p, new ArrayList<>(d.of(p.getUUID()).known));
    }
}
