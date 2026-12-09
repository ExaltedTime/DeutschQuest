package dev.deutschquest.perf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import dev.deutschquest.Platform;

/**
 * At start-up, in the background, looks at the performance mods that are installed and writes down what could be wrong with how they work together:
 * <ul>
 *   <li>which known performance mods are loaded and what each one does;</li>
 *   <li>two mods that do the same exclusive job (two renderers);</li>
 *   <li>places where two mods change the same method of the game in a way that cannot both apply, counting only the changes that the mods' own plug-ins
 *       leave switched on ({@link MixinOverlap});</li>
 *   <li>memory-saving settings of ModernFix and FerriteCore that are off, with what each one costs.</li>
 * </ul>
 * Nothing is changed: the result goes to the log (a few lines) and to {@code config/deutschquest/optimization-report.txt}. Failure of any step only shortens
 * the report.
 */
public final class OptimizationCheck {
    private static final Logger LOGGER = LogManager.getLogger("deutschquest/perf");
    private OptimizationCheck() {}

    /** Mod id to what the mod does. The ids are the ones in each mod's mods.toml. */
    static final Map<String, String> KNOWN = new LinkedHashMap<>();
    /** Jobs only one mod should do: the mods that do them, listed together. */
    static final Map<String, List<String>> EXCLUSIVE = new LinkedHashMap<>();
    static {
        KNOWN.put("embeddium", "chunk renderer (client)");
        KNOWN.put("immediatelyfast", "draw batching for the GUI and entities (client)");
        KNOWN.put("entityculling", "does not draw what is hidden (client)");
        KNOWN.put("dynamic_fps", "lowers the frame rate while the window is idle (client)");
        KNOWN.put("fastpaintings", "faster painting rendering (client)");
        KNOWN.put("smoothboot", "loads on better thread priorities (start-up)");
        KNOWN.put("ferritecore", "block-state and model memory");
        KNOWN.put("modernfix", "loading time and memory, many switchable parts");
        KNOWN.put("saturn", "memory and allocation savings");
        KNOWN.put("radium", "game logic speed-ups (a port of Lithium)");
        KNOWN.put("lithium", "game logic speed-ups");
        KNOWN.put("memoryleakfix", "fixes known memory leaks");
        KNOWN.put("dimension_leak_fix", "fixes a leak when changing dimension");
        KNOWN.put("alltheleaks", "finds and reports leaks (the 90% memory message)");
        KNOWN.put("neruina", "catches errors in ticking entities and blocks instead of crashing");
        KNOWN.put("spark", "profiler");
        EXCLUSIVE.put("chunk renderer", List.of("embeddium", "sodium"));
        EXCLUSIVE.put("game logic (Lithium family)", List.of("radium", "lithium", "canary"));
    }

    /** A setting that saves memory, is off unless the player turned it on, and what turning it on costs. */
    record Advice(String mod, String file, String key, boolean defaultValue, String effect, String caution) {}

    static final List<Advice> ADVICE = List.of(
            new Advice("modernfix", "modernfix-mixins.properties", "mixin.perf.dynamic_resources", false,
                    "loads block and item models when they are first needed instead of all at start; the largest memory saving of the mod in a pack with this many models (client)",
                    "marked experimental by its author: look at the creative inventory and a few modded blocks after switching it on"),
            new Advice("modernfix", "modernfix-mixins.properties", "mixin.perf.remove_spawn_chunks", false,
                    "stops keeping the 23 x 23 chunks around the world spawn loaded (529 chunks: counted on a server of this pack with nobody online)",
                    "mobs, farms and machines at the spawn point only run while someone is near them"),
            new Advice("modernfix", "modernfix-mixins.properties", "mixin.perf.dynamic_entity_renderers", false,
                    "builds entity models when an entity is first seen instead of all at start (client; this pack has several mods with many mobs)",
                    "marked experimental: check that mobs of the larger mods render"),
            new Advice("modernfix", "modernfix-mixins.properties", "mixin.perf.clear_mixin_classinfo", false,
                    "frees the class information the Mixin library keeps after start-up",
                    "can cause errors in mods that apply mixins late: play the pack once after switching it on"),
            new Advice("ferritecore", "ferritecore-mixin.toml", "compactFastMap", false,
                    "a more compact block-state representation",
                    "slightly slower, according to FerriteCore's own description"));

    /** The result of the last run, for the in-game summary. */
    private static volatile String lastSummary = "The optimization check has not run yet.";
    private static volatile Path lastReport;
    /** How many mixin plug-ins the last live check could ask (-1: not a live check). */
    private static volatile int pluginsConsulted = -1;

    public static String summary() {
        return lastSummary;
    }

    public static Path reportPath() {
        return lastReport;
    }

    /** Starts the check on a background thread (after all mods are loaded); never blocks start-up. */
    public static void start(boolean client) {
        Thread t = new Thread(() -> {
            try {
                Path dir = Platform.configDir();
                Map<String, Path> mods = installed();
                Path log = dir.getParent().resolve("logs").resolve("latest.log");
                Path out = dir.resolve("deutschquest").resolve("optimization-report.txt");
                Files.createDirectories(out.getParent());
                MixinOverlap.Gate gate = liveGate();
                // twice: Mixin applies most changes while classes load, so the log has more to say a little later
                for (int pass = 0; pass < 2; pass++) {
                    Files.writeString(out, run(mods, gate, client ? "client" : "server", dir, log));
                    lastReport = out;
                    LOGGER.info("Optimization check: {} (full report: {})", lastSummary, out);
                    if (pass == 0) {
                        Thread.sleep(180_000);
                    }
                }
            } catch (Exception | LinkageError e) {
                LOGGER.warn("Optimization check could not finish: {}", e.toString());
            }
        }, "DeutschQuest-optimization-check");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** The mod jars of this installation, by mod id (the first mod of each file). */
    private static Map<String, Path> installed() {
        Map<String, Path> out = new LinkedHashMap<>();
        for (var file : net.minecraftforge.fml.ModList.get().getModFiles()) {
            if (file.getMods().isEmpty()) {
                continue;
            }
            String id = file.getMods().get(0).getModId();
            if (!id.equals("minecraft") && !id.equals("forge")) {
                out.put(id, file.getFile().getFilePath());
            }
        }
        return out;
    }

    /** Asks each mixin config's own plug-in whether it applies a mixin, as the game does. */
    static MixinOverlap.Gate liveGate() {
        Map<String, org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin> plugins = new java.util.HashMap<>();
        java.util.Collection<org.spongepowered.asm.mixin.transformer.Config> configs = new java.util.ArrayList<>();
        try {
            // Mixin keeps the configs it has processed in a private map; the public list only holds the ones not yet processed
            java.lang.reflect.Field f = org.spongepowered.asm.mixin.transformer.Config.class.getDeclaredField("allConfigs");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, org.spongepowered.asm.mixin.transformer.Config> all = (Map<String, org.spongepowered.asm.mixin.transformer.Config>) f.get(null);
            configs.addAll(all.values());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.debug("processed mixin configs not readable: {}", e.toString());
        }
        try {
            configs.addAll(org.spongepowered.asm.mixin.Mixins.getConfigs());
        } catch (RuntimeException | LinkageError e) {
            LOGGER.debug("mixin configs not readable: {}", e.toString());
        }
        for (var c : configs) {
            try {
                var cfg = c.getConfig();
                if (cfg.getPlugin() != null) {
                    plugins.put(cfg.getName(), cfg.getPlugin());
                }
            } catch (RuntimeException | LinkageError e) {
                // one config that cannot be read is left out
            }
        }
        pluginsConsulted = plugins.size();
        return (config, target, mixin) -> {
            var p = plugins.get(config);
            boolean applies = p == null || p.shouldApplyMixin(target, mixin);
            return applies;
        };
    }

    /** Builds the report. Separate from {@link #start} so that it can be tested with jars and a config folder of its own. */
    static String run(Map<String, Path> mods, MixinOverlap.Gate gate, String side, Path configDir) {
        return run(mods, gate, side, configDir, null);
    }

    static String run(Map<String, Path> mods, MixinOverlap.Gate gate, String side, Path configDir, Path gameLog) {
        StringBuilder sb = new StringBuilder();
        List<String> problems = new ArrayList<>();
        sb.append("DeutschQuest optimization check (").append(side).append(")\n\n");

        sb.append("Performance mods found:\n");
        Set<String> found = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : KNOWN.entrySet()) {
            if (mods.containsKey(e.getKey())) {
                found.add(e.getKey());
                sb.append("  ").append(e.getKey()).append(" - ").append(e.getValue()).append('\n');
            }
        }
        if (found.isEmpty()) {
            sb.append("  none of the mods this check knows\n");
        }

        for (Map.Entry<String, List<String>> e : EXCLUSIVE.entrySet()) {
            List<String> same = e.getValue().stream().filter(mods::containsKey).toList();
            if (same.size() > 1) {
                problems.add(e.getKey() + ": " + String.join(" and ", same) + " are both installed");
                sb.append("\nTwo mods do the same job (").append(e.getKey()).append("): ").append(String.join(", ", same)).append(". Keep one.\n");
            }
        }

        List<MixinOverlap.Finding> findings = MixinOverlap.scan(mods, gate, side);
        long high = findings.stream().filter(f -> f.severity().equals(MixinOverlap.HIGH)).count();
        long mid = findings.stream().filter(f -> f.severity().equals(MixinOverlap.MEDIUM)).count();
        if (high + mid > 0) {
            problems.add(high + mid + " method(s) changed by two mods in a way that cannot both apply");
        }
        sb.append('\n');
        if (pluginsConsulted == 0) {
            sb.append("NOTE: the mixin plug-ins could not be asked in this game version, so the list below may include changes that a plug-in switches off.\n");
        } else if (pluginsConsulted > 0) {
            sb.append("Mixin plug-ins asked whether each change is really applied: ").append(pluginsConsulted).append(".\n");
        }
        sb.append(MixinOverlap.report(findings, found));

        List<String> logged = loggedConflicts(gameLog, 30);
        if (!logged.isEmpty()) {
            problems.add(logged.size() + " collision(s) logged by Mixin");
            sb.append("\nCollisions the Mixin library itself reported in this run's log (the first change is kept, the colliding one is skipped, so the feature of the skipped mod is missing):\n");
            logged.forEach(l -> sb.append("    ").append(l).append('\n'));
        }

        List<String> advice = advise(mods.keySet(), configDir);
        if (!advice.isEmpty()) {
            sb.append("\nMemory-saving settings that are off (nothing was changed; edit the file, restart the game):\n");
            advice.forEach(a -> sb.append(a).append('\n'));
        }
        sb.append("\nWhat this cannot see: changes a mod makes at run time with other means than mixins, and anything about the speed of the result. ")
                .append("A listed overlap is where to look when something breaks, not a proven fault.\n");

        lastSummary = (found.size() + " performance mods; "
                + (problems.isEmpty() ? "no conflicts found" : String.join("; ", problems))
                + (advice.isEmpty() ? "" : "; " + advice.size() + " memory-saving setting(s) are off"));
        return sb.toString();
    }

    private static final java.util.regex.Pattern MIXIN_TROUBLE = java.util.regex.Pattern.compile(
            "overwrite conflict|Redirect conflict|Critical injection failure|InjectionError|Mixin apply for mod .* failed|InvalidInjectionException|InvalidMixinException|Mixin transformation of .* failed");

    /** The lines of the game log where the Mixin library itself reported that two changes collided (each distinct line once, up to {@code limit}). */
    static List<String> loggedConflicts(Path log, int limit) {
        List<String> out = new ArrayList<>();
        if (log == null || !Files.isRegularFile(log)) {
            return out;
        }
        Set<String> seen = new LinkedHashSet<>();
        try (var lines = Files.lines(log, java.nio.charset.StandardCharsets.ISO_8859_1)) {
            lines.filter(l -> !l.startsWith("\t") && !l.startsWith("at ") && MIXIN_TROUBLE.matcher(l).find()).forEach(l -> {
                int bracket = l.indexOf("]: ");
                String text = bracket >= 0 ? l.substring(bracket + 3) : l;
                if (seen.size() < limit) {
                    seen.add(text.length() > 400 ? text.substring(0, 400) : text);
                }
            });
        } catch (IOException | RuntimeException e) {
            // an unreadable log is no log
        }
        out.addAll(seen);
        return out;
    }

    /** The advice lines for the settings of the installed mods that are off. */
    static List<String> advise(Set<String> installed, Path configDir) {
        List<String> out = new ArrayList<>();
        Map<String, Properties> files = new LinkedHashMap<>();
        for (Advice a : ADVICE) {
            if (!installed.contains(a.mod())) {
                continue;
            }
            Properties p = files.computeIfAbsent(a.file(), f -> read(configDir.resolve(f)));
            if (isOn(a, p)) {
                continue;
            }
            out.add("  " + a.file() + ": " + a.key() + " = true\n      effect: " + a.effect() + "\n      cost: " + a.caution());
        }
        return out;
    }

    private static boolean isOn(Advice a, Properties p) {
        String v = p.getProperty(a.key());
        return v == null ? a.defaultValue() : Boolean.parseBoolean(v.trim());
    }

    /** Reads a properties file or a flat toml file (key = value lines); the comment lines are ignored. */
    private static Properties read(Path file) {
        Properties p = new Properties();
        if (!Files.isRegularFile(file)) {
            return p;
        }
        try {
            for (String line : Files.readAllLines(file)) {
                String t = line.strip();
                if (t.isEmpty() || t.startsWith("#") || t.startsWith("[")) {
                    continue;
                }
                int eq = t.indexOf('=');
                if (eq > 0) {
                    String value = t.substring(eq + 1).strip();
                    int hash = value.indexOf('#');
                    p.setProperty(t.substring(0, eq).strip(), (hash >= 0 ? value.substring(0, hash) : value).strip());
                }
            }
        } catch (IOException | RuntimeException e) {
            // an unreadable file counts as defaults
        }
        return p;
    }
}
