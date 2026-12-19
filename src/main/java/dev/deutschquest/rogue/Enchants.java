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

    /** The research table: the costs of studying an enchantment are in {@link Research}. */
    public static void open(ServerPlayer p, RogueData d) {
        Research.open(p, d);
    }

    /** Tells the client which enchantments are known (everything else is shown in glyphs). */
    public static void sync(ServerPlayer p, RogueData d) {
        Net.sendKnown(p, new ArrayList<>(d.of(p.getUUID()).known));
    }
}
