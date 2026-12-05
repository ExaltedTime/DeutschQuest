package dev.deutschquest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * FTB Quests reads its quests from config/ftbquests/quests. When FTB Quests is installed, the chapters are written there:
 * the vanilla storyline always, and the quests of every other mod only when that mod is installed (so nothing in the book
 * can never be completed). Rebuilt whenever the mod list or the DeutschQuest version changes; quest ids are stable, so progress is kept.
 */
public final class QuestInstaller {
    private static final String VERSION = "7";
    private static final Pattern ID = Pattern.compile("^\\{ id: \"(\\w+)\"");
    private static final Pattern DEPS = Pattern.compile("dependencies: \\[(.*?)\\]");

    private QuestInstaller() {}

    public static void install() {
        if (!Platform.isModLoaded("ftbquests")) {
            return;
        }
        Path root = Platform.configDir().resolve("ftbquests").resolve("quests");
        try (InputStream in = QuestInstaller.class.getResourceAsStream("/ftbquests/parts.json")) {
            if (in == null) {
                return;
            }
            JsonObject parts = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            TreeSet<String> mods = new TreeSet<>();
            for (JsonElement g : parts.getAsJsonArray("groups")) {
                String mod = g.getAsJsonObject().get("mod").getAsString();
                if (mod.equals("minecraft") || mod.equals("deutschquest") || Platform.isModLoaded(mod)) {
                    mods.add(mod);
                }
            }
            String stamp = VERSION + ":" + String.join(",", mods);
            Path marker = root.resolve("deutschquest.version");
            Files.createDirectories(root.resolve("chapters"));
            if (Files.exists(marker) && Files.readString(marker, StandardCharsets.UTF_8).trim().equals(stamp)) {
                return;
            }
            if (!Files.exists(root.resolve("data.snbt"))) {
                Files.writeString(root.resolve("data.snbt"), "{\n version: 13,\n}\n", StandardCharsets.UTF_8);
            }
            int order = 0;
            int total = 0;
            for (JsonElement c : parts.getAsJsonArray("chapters")) {
                JsonObject ch = c.getAsJsonObject();
                String key = ch.get("key").getAsString();
                List<String> quests = new ArrayList<>();
                for (JsonElement g : parts.getAsJsonArray("groups")) {
                    JsonObject go = g.getAsJsonObject();
                    if (go.get("chapter").getAsString().equals(key) && mods.contains(go.get("mod").getAsString())) {
                        for (JsonElement q : (JsonArray) go.get("quests")) {
                            quests.add(q.getAsString());
                        }
                    }
                }
                Path file = root.resolve("chapters").resolve(key + ".snbt");
                if (quests.isEmpty()) {
                    Files.deleteIfExists(file);
                    continue;
                }
                total += quests.size();
                Files.writeString(file, chapter(key, ch.get("title").getAsString(), ch.get("icon").getAsString(), order++, quests), StandardCharsets.UTF_8);
            }
            Files.writeString(marker, stamp, StandardCharsets.UTF_8);
            DeutschQuest.LOGGER.info("Wrote {} quests for FTB Quests into {} (mods: {})", total, root, mods);
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not install the FTB Quests chapters: {}", e.toString());
        }
    }

    private static Map<Integer, Integer> colCounts(List<String> ids, Map<String, Integer> depth) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (String id : ids) {
            counts.merge(depth.getOrDefault(id, 0), 1, Integer::sum);
        }
        return counts;
    }

    /** Lays the quests out as a tree: the column is the distance from the chapter's first quest, the row the position within that column. */
    static String chapter(String key, String title, String icon, int order, List<String> quests) {
        Map<String, Integer> depth = new HashMap<>();
        Map<String, List<String>> deps = new HashMap<>();
        List<String> ids = new ArrayList<>();
        for (String q : quests) {
            Matcher m = ID.matcher(q);
            String id = m.find() ? m.group(1) : "";
            ids.add(id);
            List<String> d = new ArrayList<>();
            Matcher dm = DEPS.matcher(q);
            if (dm.find()) {
                Matcher one = Pattern.compile("\"(\\w+)\"").matcher(dm.group(1));
                while (one.find()) {
                    d.add(one.group(1));
                }
            }
            deps.put(id, d);
        }
        for (int pass = 0; pass < quests.size(); pass++) { // longest path, in file order (parents come first)
            for (String id : ids) {
                int best = 0;
                for (String p : deps.get(id)) {
                    if (depth.containsKey(p)) {
                        best = Math.max(best, depth.get(p) + 1);
                    }
                }
                depth.merge(id, best, Math::max);
            }
        }
        Map<Integer, Integer> rows = new HashMap<>();
        StringBuilder sb = new StringBuilder();
        sb.append("{\n id: \"").append(Long.toHexString(Math.abs(("chapter" + key).hashCode() * 0x9E3779B97F4A7C15L)).toUpperCase()).append("\",\n");
        sb.append(" group: \"\",\n order_index: ").append(order).append(",\n filename: \"").append(key).append("\",\n title: \"").append(title).append("\",\n");
        sb.append(" icon: \"").append(icon).append("\",\n");
        int maxCol = 0;
        int maxRow = 0;
        for (String id : ids) {
            int col = depth.getOrDefault(id, 0);
            maxCol = Math.max(maxCol, col);
        }
        for (int count : colCounts(ids, depth).values()) {
            maxRow = Math.max(maxRow, count);
        }
        // a big backdrop behind the whole tree (centred on it, with a margin); the picture ships with the mod
        double bw = Math.max(16.0, maxCol * 2.0 + 10.0);
        double bh = Math.max(10.0, maxRow * 2.0 + 8.0);
        double ratio = 1.6; // the pictures are 1024 x 640
        if (bw / bh < ratio) {
            bw = bh * ratio;
        } else {
            bh = bw / ratio;
        }
        sb.append(" images: [\n  { x: ").append(maxCol).append(".0d, y: ").append(Math.max(0, maxRow - 1)).append(".0d, width: ").append(bw).append("d, height: ").append(bh)
                .append("d, rotation: 0.0d, image: \"deutschquest:textures/quests/bg_").append(key).append(".png\" }\n ],\n quests: [\n");
        for (int i = 0; i < quests.size(); i++) {
            int col = depth.getOrDefault(ids.get(i), 0);
            int row = rows.merge(col, 1, Integer::sum) - 1;
            String q = quests.get(i).replace("@X@", String.valueOf(col * 2.0)).replace("@Y@", String.valueOf(row * 2.0));
            sb.append("  ").append(q).append(i + 1 < quests.size() ? ",\n" : "\n");
        }
        sb.append(" ]\n}\n");
        return sb.toString();
    }
}
