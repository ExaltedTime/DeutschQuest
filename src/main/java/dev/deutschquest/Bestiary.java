package dev.deutschquest;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;

/**
 * The bestiary (Bestiarium) in the notebook: every living creature of every installed mod, found by reading the registries, so modded creatures need no
 * list. Like in Terraria, an entry fills up as you play: seen = name and kind, defeated = values and loot. The texts are German with the key words
 * explained, so reading the bestiary is itself practice. A few dozen creatures have a hand-written description ({@code bestiary.tsv}), the rest get one
 * built from their values.
 */
public final class Bestiary {
    /** Selected-chapter ids of the notebook: "~b" = the list of mods, "~b:mod" = the creatures of one mod. */
    public static final String ROOT = "~b";
    private static final int MAX_DROPS = 14;

    public record Beast(String id, String ns, MobCategory category, double health, double damage, double armor, double speed, float width, float height) {
        public boolean boss() {
            return health >= 150;
        }
    }

    /** Hand-written texts: description, habitat, tip. */
    public record Text(String description, String habitat, String tip) {}

    public static final Map<String, Beast> ALL = new LinkedHashMap<>();
    public static final Map<String, Text> TEXTS = new LinkedHashMap<>();
    /** Facts read from the mod jars at build time (tools/content/beast_facts.py): where a creature spawns and what its loot table can hold. */
    public record Facts(List<String> biomes, List<String> loot) {}
    public static final Map<String, Facts> FACTS = new LinkedHashMap<>();

    /** Entities that are projectiles, effects or helpers rather than creatures (names like beam, bomb, ring, shockwave). */
    private static final java.util.regex.Pattern NOT_A_CREATURE = java.util.regex.Pattern.compile(
            "(^|_)(beam|bomb|ring|projectile|shockwave|black_hole|supernova|visual|blast|kamehameha|galick|seat|summon|dormant|winch|dummy|marker|hand|turret|"
                    + "copy|assistant|minion|controlled|not_despawn|head|laser|puzzle|statue|book|debug|cloud|vortex|entity)($|_)");

    private Bestiary() {}

    // ------------------------------------------------------------------ setup

    public static void init(MinecraftServer server) {
        loadTexts();
        loadFacts();
        ALL.clear();
        List<EntityType<?>> types = new ArrayList<>();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            types.add(t);
        }
        for (EntityType<?> t : types) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            String id = key.toString();
            try {
                @SuppressWarnings("unchecked")
                EntityType<? extends LivingEntity> lt = (EntityType<? extends LivingEntity>) t;
                if (id.equals("minecraft:player") || id.equals("minecraft:armor_stand") || !DefaultAttributes.hasSupplier(lt)
                        || NOT_A_CREATURE.matcher(key.getPath()).find()) {
                    continue;
                }
                AttributeSupplier a = DefaultAttributes.getSupplier(lt);
                double hp = a.hasAttribute(Attributes.MAX_HEALTH) ? a.getBaseValue(Attributes.MAX_HEALTH) : 0;
                double dmg = a.hasAttribute(Attributes.ATTACK_DAMAGE) ? a.getBaseValue(Attributes.ATTACK_DAMAGE) : -1;
                double armor = a.hasAttribute(Attributes.ARMOR) ? a.getBaseValue(Attributes.ARMOR) : 0;
                double speed = a.hasAttribute(Attributes.MOVEMENT_SPEED) ? a.getBaseValue(Attributes.MOVEMENT_SPEED) : 0;
                if (hp <= 0 || (t.getCategory() == MobCategory.MISC && hp < 100)) {
                    continue; // helpers and effects
                }
                ALL.put(id, new Beast(id, key.getNamespace(), t.getCategory(), hp, dmg, armor, speed, t.getWidth(), t.getHeight()));
            } catch (Throwable ex) {
                DeutschQuest.LOGGER.debug("Bestiary: skipped {} ({})", id, ex.toString());
            }
        }
        if (System.getProperty("dq.test") != null) {
            for (Beast b : ALL.values()) {
                DeutschQuest.LOGGER.info("[test:beast] {} {} hp={} dmg={} {}", b.id(), b.category(), b.health(), b.damage(), Vocab.BY_MC.containsKey(b.id()) ? "vocab" : "-");
            }
        }
        int known = 0;
        for (String id : TEXTS.keySet()) {
            if (ALL.containsKey(id)) {
                known++;
            }
        }
        DeutschQuest.LOGGER.info("Bestiary: {} creatures from {} mods, {} with a written description", ALL.size(), byMod().size(), known);
    }

    private static void loadTexts() {
        TEXTS.clear();
        try (InputStream in = Bestiary.class.getResourceAsStream("/data/deutschquest/deutschquest/bestiary.tsv")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\\|", -1);
                if (p.length == 4) {
                    TEXTS.put(p[0].trim(), new Text(p[1].trim(), p[2].trim(), p[3].trim()));
                }
            }
        } catch (Exception ex) {
            DeutschQuest.LOGGER.warn("Bestiary texts could not be read: {}", ex.toString());
        }
    }

    private static void loadFacts() {
        FACTS.clear();
        try (InputStream in = Bestiary.class.getResourceAsStream("/data/deutschquest/deutschquest/bestiary_facts.tsv")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\\|", -1);
                if (p.length == 3) {
                    FACTS.put(p[0].trim(), new Facts(split(p[1]), split(p[2])));
                }
            }
        } catch (Exception ex) {
            DeutschQuest.LOGGER.warn("Bestiary facts could not be read: {}", ex.toString());
        }
    }

    private static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        for (String x : s.split(";")) {
            if (!x.isBlank()) {
                out.add(x.trim());
            }
        }
        return out;
    }

    /** "{@key}" is translated by the client inside a text; the key of a biome is biome.namespace.path. */
    private static String biomeToken(String biomeId) {
        int c = biomeId.indexOf(':');
        return "{@biome." + biomeId.substring(0, c) + "." + biomeId.substring(c + 1) + "}";
    }

    private static Map<String, List<Beast>> byMod() {
        Map<String, List<Beast>> out = new TreeMap<>();
        for (Beast b : ALL.values()) {
            out.computeIfAbsent(b.ns(), k -> new ArrayList<>()).add(b);
        }
        return out;
    }

    public static int seenCount(PlayerData d) {
        int n = 0;
        for (String id : d.beastSeen) {
            if (ALL.containsKey(id)) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ discovery

    /** About every two seconds: creatures in sight that you have not met yet are entered. */
    public static void tick(ServerPlayer p, PlayerData d) {
        if (ALL.isEmpty() || p.isSpectator()) {
            return;
        }
        List<LivingEntity> near = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), e -> e != p && e.isAlive());
        int added = 0;
        for (LivingEntity e : near) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
            if (ALL.containsKey(id) && !d.beastSeen.contains(id) && p.hasLineOfSight(e)) {
                see(p, d, id);
                if (++added >= 2) {
                    break; // the action bar stays readable
                }
            }
        }
    }

    /** Marks a creature as seen. Returns true when it was new. */
    public static boolean see(ServerPlayer p, PlayerData d, String id) {
        if (!ALL.containsKey(id) || !d.beastSeen.add(id)) {
            return false;
        }
        Msg.actionbar(p, Msg.bi("Bestiarium: neuer Eintrag – ", "Bestiary: new entry – ", ChatFormatting.GOLD)
                .append(net.minecraft.network.chat.Component.literal(displayName(id)).withStyle(ChatFormatting.YELLOW)));
        return true;
    }

    public static void onKill(ServerPlayer p, LivingEntity victim) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        if (!ALL.containsKey(id)) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        d.beastSeen.add(id);
        d.beastKills.merge(id, 1, Integer::sum);
    }

    /** Loot seen dropping from a creature this player defeated. */
    public static void onDrops(ServerPlayer p, LivingEntity victim, java.util.Collection<net.minecraft.world.entity.item.ItemEntity> drops) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        if (!ALL.containsKey(id) || drops.isEmpty()) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        Set<String> set = d.beastDrops.computeIfAbsent(id, k -> new LinkedHashSet<>());
        for (net.minecraft.world.entity.item.ItemEntity it : drops) {
            ItemStack s = it.getItem();
            if (!s.isEmpty() && set.size() < MAX_DROPS) {
                set.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
            }
        }
    }

    // ------------------------------------------------------------------ names and words

    /** German name with article when the vocabulary knows it, else "@translation.key" for the client to translate. */
    public static String nameToken(String id) {
        Word w = Vocab.BY_MC.get(id);
        if (w != null) {
            return w.full();
        }
        EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(id));
        return "@" + t.getDescriptionId();
    }

    /** A readable name on the server side (chat/action bar): the German word, else the registry name made readable. */
    public static String displayName(String id) {
        Word w = Vocab.BY_MC.get(id);
        if (w != null) {
            return w.full();
        }
        String path = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    /** The German word if the vocabulary has the item, else "@translation.key" for the client to translate. */
    private static String itemName(String itemId) {
        Word w = Vocab.BY_MC.get(itemId);
        if (w != null) {
            return w.full();
        }
        var item = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId));
        return "@" + item.getDescriptionId();
    }

    static String kindName(Beast b) {
        if (b.boss()) {
            return "Boss";
        }
        return switch (b.category()) {
            case MONSTER -> "Monster";
            case CREATURE -> "Tier";
            case AMBIENT -> "Umgebungstier";
            case AXOLOTLS -> "Axolotl";
            case UNDERGROUND_WATER_CREATURE -> "Höhlen-Wassertier";
            case WATER_CREATURE -> "Wassertier";
            case WATER_AMBIENT -> "Fisch";
            default -> "Wesen";
        };
    }

    private static String num(double v) {
        return Math.abs(v - Math.rint(v)) < 0.05 ? String.valueOf((int) Math.rint(v)) : String.format(Locale.GERMAN, "%.1f", v);
    }

    private static String toughness(double hp) {
        if (hp <= 8) {
            return "zerbrechlich";
        }
        if (hp <= 22) {
            return "mittelstark";
        }
        if (hp <= 60) {
            return "zäh";
        }
        if (hp <= 150) {
            return "sehr zäh";
        }
        return "ein gewaltiger Gegner";
    }

    // ------------------------------------------------------------------ the notebook pages

    /** The chapter list ("~b") or the creatures of one mod ("~b:mod"). */
    public static Net.NotebookData page(ServerPlayer p, String selected) {
        PlayerData d = DeutschQuest.data(p);
        Map<String, List<Beast>> mods = byMod();
        List<Net.NbSection> sections = new ArrayList<>();
        List<Map.Entry<String, List<Beast>>> order = new ArrayList<>(mods.entrySet());
        order.sort(Comparator.comparing((Map.Entry<String, List<Beast>> e) -> !e.getKey().equals("minecraft"))
                .thenComparing(e -> Platform.modName(e.getKey()).toLowerCase(Locale.ROOT)));
        for (Map.Entry<String, List<Beast>> e : order) {
            int seen = 0;
            for (Beast b : e.getValue()) {
                if (d.beastSeen.contains(b.id())) {
                    seen++;
                }
            }
            sections.add(new Net.NbSection(ROOT + ":" + e.getKey(), Platform.modName(e.getKey()), seen, e.getValue().size()));
        }
        int killed = 0;
        for (String id : d.beastKills.keySet()) {
            if (ALL.containsKey(id)) {
                killed++;
            }
        }
        String stats = "Gesichtet: " + seenCount(d) + " von " + ALL.size() + "  ·  Besiegt: " + killed;
        List<Net.NbEntry> entries = new ArrayList<>();
        if (selected.startsWith(ROOT + ":")) {
            String ns = selected.substring(ROOT.length() + 1);
            List<Beast> list = mods.getOrDefault(ns, List.of());
            List<Beast> seen = new ArrayList<>();
            List<Beast> unseen = new ArrayList<>();
            for (Beast b : list) {
                (d.beastSeen.contains(b.id()) ? seen : unseen).add(b);
            }
            seen.sort(Comparator.comparing(b -> displayName(b.id()).toLowerCase(Locale.ROOT)));
            unseen.sort(Comparator.comparing(Beast::id));
            for (Beast b : seen) {
                entries.add(entry(d, b));
            }
            for (Beast b : unseen) {
                entries.add(new Net.NbEntry("???", "Unbekannt", "Dieses Wesen hast du noch nicht gesehen. Erkunde die Welt, dann trägt das Notizbuch es von selbst ein.", "", ""));
            }
        }
        return new Net.NotebookData(selected, stats, sections, entries);
    }

    private static Net.NbEntry entry(PlayerData d, Beast b) {
        int kills = d.beastKills.getOrDefault(b.id(), 0);
        Text t = TEXTS.get(b.id());
        Word w = Vocab.BY_MC.get(b.id());
        String modName = Platform.modName(b.ns());
        StringBuilder text = new StringBuilder();
        Facts f = FACTS.get(b.id());
        if (t != null) {
            text.append(t.description());
            if (f != null && !f.biomes().isEmpty() && !f.biomes().contains("*")) {
                List<String> names = new ArrayList<>();
                for (String biome : f.biomes()) {
                    names.add(biomeToken(biome));
                }
                text.append("\n\nLebensraum (laut Spieldaten): ").append(String.join(", ", names));
            } else if (!t.habitat().isEmpty()) {
                text.append("\n\nLebensraum: ").append(t.habitat());
            }
        } else if (kills > 0) {
            text.append("Dieses Wesen stammt aus ").append(modName).append(" und gehört zu den Wesen der Art „").append(kindName(b)).append("“. ")
                    .append("Es ist ").append(toughness(b.health())).append(".");
        } else {
            text.append("Dieses Wesen stammt aus ").append(modName).append(". Besiege es, dann trägt das Notizbuch seine Werte ein.");
        }
        text.append("\n");
        if (kills > 0) {
            text.append("\nLebenspunkte: ").append(num(b.health())).append("  (").append(num(b.health() / 2)).append(" Herzen)");
            text.append("\nSchaden: ").append(b.damage() >= 0 ? num(b.damage()) : "greift nicht an");
            if (b.armor() > 0) {
                text.append("\nRüstung: ").append(num(b.armor()));
            }
            text.append("\nTempo: ").append(speedWord(b.speed()));
            text.append("\nGröße: ").append(num(b.width())).append(" × ").append(num(b.height())).append(" Blöcke");
            text.append("\nBesiegt: ").append(kills).append(" Mal");
        } else {
            text.append("\nWerte: noch unbekannt – besiege dieses Wesen einmal.");
        }
        if (t != null && !t.tip().isEmpty() && kills > 0) {
            text.append("\n\nTipp: ").append(t.tip());
        }
        if (f != null && !f.loot().isEmpty() && kills > 0) {
            List<String> names = new ArrayList<>();
            for (String item : f.loot()) {
                if (!item.equals("minecraft:air") && BuiltInRegistries.ITEM.containsKey(new ResourceLocation(item))) {
                    String n = itemName(item);
                    names.add(n.startsWith("@") ? "{" + n + "}" : n);
                }
            }
            if (!names.isEmpty()) {
                text.append("\n\nMögliche Beute (laut Spieldaten): ").append(String.join(", ", names));
            }
        }
        String drops = "";
        if (kills > 0) {
            Set<String> set = d.beastDrops.getOrDefault(b.id(), Set.of());
            if (set.isEmpty()) {
                drops = "Bisher fiel nichts heraus.";
            } else {
                List<String> names = new ArrayList<>();
                for (String s : set) {
                    names.add(itemName(s));
                }
                drops = String.join("|", names); // the client translates the "@key" parts and joins them
            }
        }
        List<String> vocab = new ArrayList<>();
        if (w != null) {
            vocab.add(w.full() + " = " + w.en());
        }
        if (kills > 0) {
            vocab.add("die Lebenspunkte = health points");
            vocab.add("der Schaden = damage");
            vocab.add("die Beute = loot");
        } else {
            vocab.add("das Wesen = creature");
        }
        String level = kindName(b) + " · " + modName;
        return new Net.NbEntry(nameToken(b.id()), level, text.toString(), drops, "Wörter: " + String.join(" · ", vocab));
    }

    private static String speedWord(double s) {
        if (s <= 0) {
            return "bewegt sich nicht";
        }
        if (s < 0.2) {
            return "langsam";
        }
        if (s < 0.3) {
            return "normal";
        }
        if (s < 0.4) {
            return "schnell";
        }
        return "sehr schnell";
    }
}
