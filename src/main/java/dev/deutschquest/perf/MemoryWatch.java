package dev.deutschquest.perf;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.management.MBeanServer;
import javax.management.ObjectName;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import dev.deutschquest.Platform;
import dev.deutschquest.Settings;

/**
 * Tells where the memory goes, on the machine where it is a problem. Two triggers, both rare:
 * <ul>
 *   <li>the memory still in use after the last garbage collection is at or above {@code memoryWatchPercent} of the limit (checked every 30 seconds,
 *       at most three times per run, 30 minutes apart);</li>
 *   <li>25 seconds after the player left a world (client): there should now be no world in memory, so a {@code ClientLevel} or {@code ServerLevel}
 *       that is still counted means a mod keeps a finished world alive, which is what fills memory after several visits.</li>
 * </ul>
 * The census is the JVM's own class histogram ({@code GC.class_histogram}, read in the same process, no tools needed): instance count and size per class and
 * per module (mod). It costs one full garbage collection, a pause of a second or two. The result is written to {@code logs/deutschquest-memory-*.txt}
 * (the five newest are kept) and summarised in the log.
 */
public final class MemoryWatch {
    private static final Logger LOGGER = LogManager.getLogger("deutschquest/perf");
    private MemoryWatch() {}

    public record Row(String cls, long instances, long bytes, String module) {}

    private static final Pattern LINE = Pattern.compile("^\\s*\\d+:\\s+(\\d+)\\s+(\\d+)\\s+(\\S+)(?:\\s+\\(([^)]*)\\))?\\s*$");
    private static final long COOLDOWN_MS = 30L * 60 * 1000;
    private static final int MAX_CENSUS = 3;

    private static final AtomicLong LAST = new AtomicLong();
    private static final AtomicLong LAST_LEAVE = new AtomicLong();
    private static final AtomicBoolean RUNNING = new AtomicBoolean();
    private static volatile int census = 0;
    private static volatile int worldsLoaded = 0;
    private static volatile String lastSummary = "No memory census has been taken in this run.";

    public static String summary() {
        return lastSummary;
    }

    // ------------------------------------------------------------------ parsing and judging (pure, tested)

    /** Reads the text of a class histogram. Array classes are counted under their element class. */
    public static List<Row> parse(String histogram) {
        List<Row> rows = new ArrayList<>();
        for (String line : histogram.split("\n")) {
            Matcher m = LINE.matcher(line);
            if (!m.matches()) {
                continue;
            }
            String cls = m.group(3);
            while (cls.startsWith("[")) {
                cls = cls.substring(1);
            }
            if (cls.startsWith("L") && cls.endsWith(";")) {
                cls = cls.substring(1, cls.length() - 1);
            }
            String module = m.group(4) == null ? "" : m.group(4);
            int at = module.indexOf('@');
            rows.add(new Row(cls, Long.parseLong(m.group(1)), Long.parseLong(m.group(2)), at >= 0 ? module.substring(0, at) : module));
        }
        return rows;
    }

    static long count(List<Row> rows, String cls) {
        long n = 0;
        for (Row r : rows) {
            if (r.cls().equals(cls)) {
                n += r.instances();
            }
        }
        return n;
    }

    /** What is still in memory that should not be, given whether a world is loaded right now. */
    static List<String> retained(List<Row> rows, boolean worldLoaded, boolean client) {
        List<String> out = new ArrayList<>();
        long cl = count(rows, "net.minecraft.client.multiplayer.ClientLevel");
        long lp = count(rows, "net.minecraft.client.player.LocalPlayer");
        long sl = count(rows, "net.minecraft.server.level.ServerLevel");
        long sp = count(rows, "net.minecraft.server.level.ServerPlayer");
        if (client && !worldLoaded) {
            if (cl > 0 || lp > 0) {
                out.add(cl + " ClientLevel and " + lp + " LocalPlayer are still in memory after leaving the world (expected 0).");
            }
            if (sl > 0 || sp > 0) {
                out.add(sl + " ServerLevel and " + sp + " ServerPlayer are still in memory after leaving the world (expected 0).");
            }
        } else if (client && (cl > 1 || lp > 1)) {
            out.add(cl + " ClientLevel and " + lp + " LocalPlayer are in memory while one world is open (expected 1 each): an earlier world was kept.");
        }
        return out;
    }

    /** The text of a census: key counts, the biggest classes and the biggest mods. */
    static String format(List<Row> rows, String reason, List<String> findings) {
        StringBuilder sb = new StringBuilder();
        long total = rows.stream().mapToLong(Row::bytes).sum();
        sb.append("DeutschQuest memory census: ").append(reason).append('\n');
        sb.append("Live objects: ").append(total >> 20).append(" MB in ").append(rows.stream().mapToLong(Row::instances).sum()).append(" objects\n");
        sb.append("Key counts: ");
        String[][] keys = {{"ClientLevel", "net.minecraft.client.multiplayer.ClientLevel"}, {"LocalPlayer", "net.minecraft.client.player.LocalPlayer"},
                {"ServerLevel", "net.minecraft.server.level.ServerLevel"}, {"ServerPlayer", "net.minecraft.server.level.ServerPlayer"},
                {"LevelChunk", "net.minecraft.world.level.chunk.LevelChunk"}, {"StructureTemplate", "net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate"},
                {"BakedModel-ish (SimpleBakedModel)", "net.minecraft.client.resources.model.SimpleBakedModel"}};
        for (String[] k : keys) {
            sb.append(k[0]).append('=').append(count(rows, k[1])).append("  ");
        }
        sb.append('\n');
        if (!findings.isEmpty()) {
            sb.append("\nPROBLEM:\n");
            findings.forEach(f -> sb.append("  ").append(f).append('\n'));
        }
        sb.append("\nBiggest classes (size of the objects themselves):\n");
        rows.stream().sorted(Comparator.comparingLong(Row::bytes).reversed()).limit(25)
                .forEach(r -> sb.append(String.format("  %7d MB %10d  %s (%s)%n", r.bytes() >> 20, r.instances(), r.cls(), r.module())));
        Map<String, Long> byModule = new LinkedHashMap<>();
        Map<String, Long> countByModule = new LinkedHashMap<>();
        for (Row r : rows) {
            byModule.merge(r.module(), r.bytes(), Long::sum);
            countByModule.merge(r.module(), r.instances(), Long::sum);
        }
        sb.append("\nBiggest modules (objects of the classes that module owns; shared containers such as byte[] and HashMap count under java.base):\n");
        byModule.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(20)
                .forEach(e -> sb.append(String.format("  %7d MB %10d  %s%n", e.getValue() >> 20, countByModule.get(e.getKey()), e.getKey().isEmpty() ? "(unnamed)" : e.getKey())));
        return sb.toString();
    }

    // ------------------------------------------------------------------ taking one

    /** The class histogram of the live objects, taken inside this JVM (runs a full collection first). */
    public static String histogram() throws Exception {
        MBeanServer mbs = ManagementFactory.getPlatformMBeanServer();
        ObjectName name = new ObjectName("com.sun.management:type=DiagnosticCommand");
        return (String) mbs.invoke(name, "gcClassHistogram", new Object[] {new String[0]}, new String[] {String[].class.getName()});
    }

    /** Takes a census now and writes it; returns the text. Only one at a time. */
    public static String takeCensus(String reason, boolean client) {
        if (!RUNNING.compareAndSet(false, true)) {
            return null;
        }
        try {
            long t0 = System.currentTimeMillis();
            List<Row> rows = parse(histogram());
            List<String> findings = retained(rows, worldsLoaded > 0, client);
            String text = format(rows, reason, findings);
            Path dir = Platform.configDir().getParent().resolve("logs");
            Files.createDirectories(dir);
            Path file = dir.resolve("deutschquest-memory-" + System.currentTimeMillis() + ".txt");
            Files.writeString(file, text);
            prune(dir);
            long cl = count(rows, "net.minecraft.client.multiplayer.ClientLevel");
            long sl = count(rows, "net.minecraft.server.level.ServerLevel");
            lastSummary = reason + ": " + (rows.stream().mapToLong(Row::bytes).sum() >> 20) + " MB live, " + cl + " ClientLevel, " + sl + " ServerLevel"
                    + (findings.isEmpty() ? "" : "; " + String.join(" ", findings)) + " (" + file.getFileName() + ")";
            if (findings.isEmpty()) {
                LOGGER.info("Memory census ({} ms): {}", System.currentTimeMillis() - t0, lastSummary);
            } else {
                LOGGER.warn("Memory census ({} ms): {}", System.currentTimeMillis() - t0, lastSummary);
            }
            return text;
        } catch (Exception | LinkageError e) {
            LOGGER.debug("Memory census failed: {}", e.toString());
            return null;
        } finally {
            RUNNING.set(false);
        }
    }

    private static void prune(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            List<Path> old = s.filter(p -> p.getFileName().toString().startsWith("deutschquest-memory-")).sorted(Comparator.comparing(Path::getFileName).reversed()).skip(5).toList();
            for (Path p : old) {
                Files.deleteIfExists(p);
            }
        }
    }

    // ------------------------------------------------------------------ triggers

    /** Starts the 30-second check of the memory in use after the last collection. */
    public static void start(boolean client) {
        if (!Settings.memoryWatch) {
            return;
        }
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30_000);
                    double pct = liveAfterGcPercent();
                    long now = System.currentTimeMillis();
                    if (pct >= Settings.memoryWatchPercent && census < MAX_CENSUS && now - LAST.get() > COOLDOWN_MS) {
                        LAST.set(now);
                        census++;
                        takeCensus(String.format("memory in use after the last collection is %.0f%% of the limit", pct), client);
                    }
                } catch (InterruptedException e) {
                    return;
                } catch (RuntimeException e) {
                    // keep watching
                }
            }
        }, "DeutschQuest-memory-watch");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Percent of the heap limit that was still in use after the last collection of the old generation (or of the whole heap when that is not known). */
    static double liveAfterGcPercent() {
        long max = Runtime.getRuntime().maxMemory();
        long used = -1;
        for (MemoryPoolMXBean p : ManagementFactory.getMemoryPoolMXBeans()) {
            if (p.getName().contains("Old") || p.getName().contains("Tenured")) {
                var u = p.getCollectionUsage();
                if (u != null) {
                    used = u.getUsed();
                }
            }
        }
        if (used < 0) {
            used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        }
        return 100.0 * used / Math.max(1, max);
    }

    public static void worldEntered() {
        worldsLoaded++;
    }

    /** Client: the player left a world. After a pause (the saving of the world takes a few seconds) nothing of it should be left. */
    public static void worldLeft() {
        worldsLoaded = Math.max(0, worldsLoaded - 1);
        if (!Settings.memoryWatch || !Settings.memoryWatchAfterLeaving) {
            return;
        }
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(25_000);
                long now = System.currentTimeMillis();
                if (worldsLoaded == 0 && now - LAST_LEAVE.get() > 10L * 60 * 1000) {
                    LAST_LEAVE.set(now);
                    takeCensus("25 seconds after leaving a world", true);
                }
            } catch (InterruptedException e) {
                // ignore
            }
        }, "DeutschQuest-memory-after-leaving");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }
}
