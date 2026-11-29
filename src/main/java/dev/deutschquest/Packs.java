package dev.deutschquest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import dev.deutschquest.api.DeutschQuestPlugin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceLocation;

/**
 * Loads content from other mods and from the config folder, without any code:
 * <pre>
 *   data/&lt;modid&gt;/deutschquest/vocab/*.tsv     vocabulary (also for modded items, blocks, mobs)
 *   data/&lt;modid&gt;/deutschquest/grammar/*.tsv   grammar exercises
 *   data/&lt;modid&gt;/deutschquest/gates/*.json    progress gates
 *   config/deutschquest/{vocab,grammar,gates}/    the same, for you or a modpack
 * </pre>
 * and runs plugins registered under the "deutschquest" entrypoint.
 */
public final class Packs {
    private static boolean done = false;

    private Packs() {}

    public static synchronized void loadExternal() {
        if (done) {
            return;
        }
        done = true;
        Vocab.ensureLoaded();
        Gates.ensureLoaded();
        int words = 0;
        int grammar = 0;
        int gates = Gates.GATES.size();

        // 1. other mods
        for (String id : Platform.allModIds()) {
            if (id.equals(DeutschQuest.MOD_ID)) {
                continue; // built-in content is loaded straight from our jar
            }
            Path modRoot = Platform.modPath(id);
            for (Path root : modRoot == null ? java.util.List.<Path>of() : java.util.List.of(modRoot)) {
                Path base = root.resolve("data").resolve(id).resolve("deutschquest");
                words += loadDir(base.resolve("vocab"), ".tsv", "vocab");
                grammar += loadDir(base.resolve("grammar"), ".tsv", "grammar");
                loadDir(base.resolve("gates"), ".json", "gates");
            }
        }

        // 2. config folder (created on first start, with a short readme)
        Path cfg = Platform.configDir().resolve("deutschquest");
        try {
            Files.createDirectories(cfg.resolve("vocab"));
            Files.createDirectories(cfg.resolve("grammar"));
            Files.createDirectories(cfg.resolve("gates"));
            Path readme = cfg.resolve("README.txt");
            if (!Files.exists(readme)) {
                Files.writeString(readme, README, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("Could not create config folder {}: {}", cfg, e.toString());
        }
        words += loadDir(cfg.resolve("vocab"), ".tsv", "vocab");
        grammar += loadDir(cfg.resolve("grammar"), ".tsv", "grammar");
        loadDir(cfg.resolve("gates"), ".json", "gates");

        // 2b. packs bundled in our jar for popular mods: only loaded if that mod is installed
        List<String> compat = new ArrayList<>();
        try (java.io.InputStream idx = Packs.class.getResourceAsStream("/data/deutschquest/deutschquest/compat/index.txt")) {
            if (idx != null) {
                for (String modId : new String(idx.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    modId = modId.trim();
                    if (modId.isEmpty() || !Platform.isModLoaded(modId)) {
                        continue;
                    }
                    try (java.io.InputStream in = Packs.class.getResourceAsStream("/data/deutschquest/deutschquest/compat/" + modId + ".tsv")) {
                        if (in != null) {
                            int n = Vocab.load(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), "compat/" + modId, false);
                            words += n;
                            compat.add(modId + " (" + n + ")");
                        }
                    }
                }
            }
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("Could not read compat packs: {}", e.toString());
        }
        DeutschQuest.LOGGER.info("Mod compatibility packs loaded: {}", compat.isEmpty() ? "none (no supported mods installed)" : String.join(", ", compat));

        // 3. plugins
        int plugins = 0;
        for (DeutschQuestPlugin plugin : java.util.ServiceLoader.load(DeutschQuestPlugin.class)) {
            try {
                plugin.register(new Api());
                plugins++;
            } catch (RuntimeException e) {
                DeutschQuest.LOGGER.warn("DeutschQuest plugin {} failed: {}", plugin.getClass().getName(), e.toString());
            }
        }
        DeutschQuest.LOGGER.info("External content: +{} words, +{} grammar exercises, {} gates total, {} plugin(s)",
                words, grammar, Gates.GATES.size(), plugins);
        if (gates < 0) {
            DeutschQuest.LOGGER.debug("unreachable");
        }
    }

    private static int loadDir(Path dir, String ext, String kind) {
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(p -> p.getFileName().toString().endsWith(ext)).sorted().forEach(files::add);
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("Could not list {}: {}", dir, e.toString());
            return 0;
        }
        int added = 0;
        for (Path f : files) {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(Files.newInputStream(f), StandardCharsets.UTF_8))) {
                switch (kind) {
                    case "vocab" -> added += Vocab.load(r, f.toString(), false);
                    case "grammar" -> added += Grammar.load(r, f.toString(), false);
                    default -> Gates.loadJson(r, f.toString());
                }
            } catch (IOException | RuntimeException e) {
                DeutschQuest.LOGGER.warn("Could not load {}: {}", f, e.toString());
            }
        }
        return added;
    }

    private static final String README = """
            DeutschQuest content folder
            ===========================
            Drop plain text files here. They are read when the game starts.

            vocab/*.tsv    one word per line, fields separated by |
                           mc_id | article | German | plural | English | category | example with [[blank]] | example translation | level
                           Example (a modded item gets a German word, shown in tooltips and under the crosshair):
                           create:cogwheel|das|Zahnrad|Zahnräder|cogwheel|bloecke|Das [[Zahnrad]] dreht sich.|The cogwheel turns.|B2
                           Categories: bloecke werkzeuge essen tiere monster natur farben zahlen verben adjektive phrasen arbeit
                                       alltag gesellschaft wissenschaft gefuehle konnektoren ausdruecke
                           Levels: A1 A2 B1 B2 C1 (the default study range is B2 to C1)

            grammar/*.tsv  one exercise per line:
                           level | topic | prompt with ____ | answer (alternatives with /) | options a/b/c (optional) | rule (German) | rule (English)

            gates/*.json   lock parts of the game until a German exam is passed (works for modded ids too):
                           {
                             "disable": ["leuchtfeuer"],
                             "gates": [
                               { "id": "maschinen", "name": "Maschinen", "level": "B2",
                                 "blocks": ["create:mechanical_press"],
                                 "useEntities": ["minecraft:villager"],
                                 "dimensions": ["minecraft:the_nether"],
                                 "itemOnBlock": [ { "item": "minecraft:flint_and_steel", "block": "minecraft:obsidian" } ],
                                 "needFocusMinutes": 25, "needDailyGoal": false }
                             ]
                           }
                           "blocks" locks both breaking and using; "breakBlocks" / "useBlocks" lock only one of them.
                           A gate with the same id replaces an earlier one. "disable" removes gates by id.
            """;

    /**
     * Once all registries are complete, checks that every item/block/mob/biome id used by a word really exists in this
     * installation, and logs the result per mod. Missing ids are harmless (they simply never match) but worth knowing.
     */
    public static void validate(MinecraftServer server) {
        java.util.Map<String, int[]> per = new java.util.TreeMap<>();
        java.util.Map<String, List<String>> missing = new java.util.TreeMap<>();
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        for (String raw : Vocab.BY_MC.keySet()) {
            boolean biome = raw.startsWith("biome:");
            ResourceLocation id = ResourceLocation.tryParse(biome ? raw.substring(6) : raw);
            boolean ok = id != null && (biome ? biomes.containsKey(id)
                    : BuiltInRegistries.ITEM.containsKey(id) || BuiltInRegistries.BLOCK.containsKey(id) || BuiltInRegistries.ENTITY_TYPE.containsKey(id));
            String ns = (id == null ? "?" : id.getNamespace()) + (biome ? " (biomes)" : "");
            int[] c = per.computeIfAbsent(ns, k -> new int[2]);
            c[ok ? 0 : 1]++;
            if (!ok) {
                missing.computeIfAbsent(ns, k -> new ArrayList<>()).add(raw);
            }
        }
        String dump = System.getProperty("deutschquest.dump");
        if (dump != null) { // development aid: write every id without a registry entry to a file (used to prune the packs)
            try {
                Files.write(Path.of(dump), missing.values().stream().flatMap(List::stream).sorted().toList(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                DeutschQuest.LOGGER.warn("Could not write {}: {}", dump, e.toString());
            }
        }
        StringBuilder sb = new StringBuilder();
        per.forEach((ns, c) -> sb.append(ns).append(' ').append(c[0]).append('/').append(c[0] + c[1]).append(", "));
        DeutschQuest.LOGGER.info("Word ids found in this installation: {}", sb.length() > 2 ? sb.substring(0, sb.length() - 2) : "none");
        missing.forEach((ns, l) -> DeutschQuest.LOGGER.warn("Ids from the {} pack that this installation does not have (harmless): {}{}",
                ns, String.join(", ", l.subList(0, Math.min(6, l.size()))), l.size() > 6 ? " … +" + (l.size() - 6) : ""));
    }
}
