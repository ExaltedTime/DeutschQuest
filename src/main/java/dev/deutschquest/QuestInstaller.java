package dev.deutschquest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private static final String VERSION = "18";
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
                if (enabled(g.getAsJsonObject())) {
                    mods.add(g.getAsJsonObject().get("mod").getAsString());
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
            Map<String, String> groupTitles = new LinkedHashMap<>();
            if (parts.has("chapter_groups")) {
                for (JsonElement g : parts.getAsJsonArray("chapter_groups")) {
                    groupTitles.put(g.getAsJsonObject().get("id").getAsString(), g.getAsJsonObject().get("title").getAsString());
                }
            }
            Set<String> usedGroups = new LinkedHashSet<>();
            for (JsonElement c : parts.getAsJsonArray("chapters")) {
                JsonObject ch = c.getAsJsonObject();
                String key = ch.get("key").getAsString();
                List<String> quests = new ArrayList<>();
                for (JsonElement g : parts.getAsJsonArray("groups")) {
                    JsonObject go = g.getAsJsonObject();
                    if (go.get("chapter").getAsString().equals(key) && enabled(go)) {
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
                String group = ch.has("group") ? ch.get("group").getAsString() : "";
                if (!groupTitles.containsKey(group)) {
                    group = "";
                } else {
                    usedGroups.add(group);
                }
                Files.writeString(file, safeIds(chapter(key, ch.get("title").getAsString(), ch.get("icon").getAsString(), order++, quests, group)), StandardCharsets.UTF_8);
            }
            StringBuilder gs = new StringBuilder("{\n\tchapter_groups: [\n");
            for (String id : usedGroups) {
                gs.append("\t\t{ id: \"").append(id).append("\", title: \"").append(groupTitles.get(id)).append("\" }\n");
            }
            gs.append("\t]\n}\n");
            Files.writeString(root.resolve("chapter_groups.snbt"), safeIds(gs.toString()), StandardCharsets.UTF_8);
            Files.writeString(marker, stamp, StandardCharsets.UTF_8);
            DeutschQuest.LOGGER.info("Wrote {} quests for FTB Quests into {} (mods: {})", total, root, mods);
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not install the FTB Quests chapters: {}", e.toString());
        }
    }

    /** A group is written when its mod is installed: by mod id ("modid" when it differs from the namespace), or for mods that share one id by a part of the jar name ("jar"). */
    static boolean enabled(JsonObject go) {
        String mod = go.get("mod").getAsString();
        if (mod.equals("minecraft") || mod.equals("deutschquest")) {
            return true;
        }
        if (go.has("jar")) {
            String hint = go.get("jar").getAsString().toLowerCase(java.util.Locale.ROOT);
            try (var files = Files.list(Platform.configDir().getParent().resolve("mods"))) {
                return files.anyMatch(f -> f.getFileName().toString().toLowerCase(java.util.Locale.ROOT).contains(hint));
            } catch (IOException | RuntimeException e) {
                return false;
            }
        }
        return Platform.isModLoaded(go.has("modid") ? go.get("modid").getAsString() : mod);
    }

    private static final Pattern HEX_ID = Pattern.compile("\"([0-9A-F]{16})\"");

    /**
     * FTB Quests reads an id with {@code Long.parseLong(text, 16)}, which is signed: an id whose first hex digit is 8 to F does not parse, and FTB then
     * gives the object a random id instead. A quest with such an id lost every dependency that pointed at it and its progress at every rewrite of the
     * files. Ids are therefore written with the top bit cleared (ids that already began with 0 to 7 are not changed, so existing progress keeps working).
     */
    static String safeIds(String snbt) {
        Matcher m = HEX_ID.matcher(snbt);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String id = m.group(1);
            char first = id.charAt(0);
            if (first >= '8') {
                id = Character.toUpperCase(Character.forDigit(Character.digit(first, 16) - 8, 16)) + id.substring(1);
            }
            m.appendReplacement(out, "\"" + id + "\"");
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Distance between two quests (a button is 1 to 1.5 wide), the gap between two sections, and the most quests in one column. */
    static final double STEP = 1.6;
    static final double GAP = 1.2;
    static final int MAX_ROWS = 6;

    private static final Pattern MARK = Pattern.compile("^@@(tree|grid(\\d+)):(\\w+)@@");

    /**
     * Lays the quests out in sections that are stacked from top to bottom. A quest string may start with a marker
     * "@@tree:name@@" (a tree: the column is the distance from the section's first quest) or "@@grid8:name@@" (free quests in rows of 8);
     * a quest without a marker belongs to one tree section. Quests that are not installed leave no gaps behind, because the layout is made here.
     */
    static String chapter(String key, String title, String icon, int order, List<String> quests, String group) {
        List<String> ids = new ArrayList<>();
        List<String> sections = new ArrayList<>();
        List<String> modes = new ArrayList<>();
        List<String> bodies = new ArrayList<>();
        Map<String, List<String>> deps = new HashMap<>();
        for (String raw : quests) {
            String sec = "main";
            String mode = "tree";
            String q = raw;
            Matcher mm = MARK.matcher(raw);
            if (mm.find()) {
                mode = mm.group(1);
                sec = mm.group(3);
                q = raw.substring(mm.end());
            }
            Matcher m = ID.matcher(q);
            String id = m.find() ? m.group(1) : "";
            ids.add(id);
            sections.add(sec);
            modes.add(mode);
            bodies.add(q);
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
        Map<String, Double> px = new HashMap<>();
        Map<String, Double> py = new HashMap<>();
        Set<String> starts = new HashSet<>();
        Set<String> ends = new HashSet<>();
        Set<String> hasKids = new HashSet<>();
        for (List<String> d : deps.values()) {
            hasKids.addAll(d);
        }
        List<String> order2 = new ArrayList<>(new LinkedHashSet<>(sections));
        double top = 0;
        double maxW = 0;
        for (String sec : order2) {
            List<String> sid = new ArrayList<>();
            String mode = "tree";
            for (int i = 0; i < ids.size(); i++) {
                if (sections.get(i).equals(sec)) {
                    sid.add(ids.get(i));
                    mode = modes.get(i);
                }
            }
            double height;
            double width;
            if (mode.startsWith("grid")) {
                int cols = Math.max(1, Integer.parseInt(mode.substring(4)));
                for (int i = 0; i < sid.size(); i++) {
                    px.put(sid.get(i), (i % cols) * STEP);
                    py.put(sid.get(i), top + (i / cols) * STEP);
                }
                width = Math.min(cols, sid.size()) * STEP;
                height = ((sid.size() + cols - 1) / cols) * STEP;
            } else {
                Map<String, Integer> depth = new HashMap<>();
                for (int pass = 0; pass < sid.size(); pass++) { // longest path, in file order (parents come first)
                    for (String id : sid) {
                        int best = 0;
                        for (String p : deps.get(id)) {
                            if (sid.contains(p) && depth.containsKey(p)) {
                                best = Math.max(best, depth.get(p) + 1);
                            }
                        }
                        depth.merge(id, best, Math::max);
                    }
                }
                // one column per depth, but a depth with many quests is wrapped into several columns side by side, so a chapter never becomes a tower
                Map<Integer, Integer> perDepth = new HashMap<>();
                int maxDepth = 0;
                for (String id : sid) {
                    perDepth.merge(depth.getOrDefault(id, 0), 1, Integer::sum);
                    maxDepth = Math.max(maxDepth, depth.getOrDefault(id, 0));
                }
                int[] offset = new int[maxDepth + 2];
                for (int dp = 0; dp <= maxDepth; dp++) {
                    int subs = Math.max(1, (perDepth.getOrDefault(dp, 0) + MAX_ROWS - 1) / MAX_ROWS);
                    offset[dp + 1] = offset[dp] + subs;
                }
                Map<Integer, Integer> seen = new HashMap<>();
                int maxCol = Math.max(0, offset[maxDepth + 1] - 1);
                int maxRow = 0;
                for (String id : sid) {
                    int dp = depth.getOrDefault(id, 0);
                    int k = seen.merge(dp, 1, Integer::sum) - 1;
                    px.put(id, (offset[dp] + k / MAX_ROWS) * STEP);
                    py.put(id, top + (k % MAX_ROWS) * STEP);
                    maxRow = Math.max(maxRow, k % MAX_ROWS);
                }
                for (String id : sid) {
                    boolean root = deps.get(id).stream().noneMatch(sid::contains);
                    if (root && hasKids.contains(id) && sid.size() >= 3) {
                        starts.add(id);
                    }
                    if (!hasKids.contains(id) && depth.getOrDefault(id, 0) == maxDepth && maxDepth >= 2 && sid.size() >= 4) {
                        ends.add(id);
                    }
                }
                width = (maxCol + 1) * STEP;
                height = (maxRow + 1) * STEP;
            }
            maxW = Math.max(maxW, width);
            top += height + GAP;
        }
        double totalH = Math.max(STEP, top - GAP);
        StringBuilder sb = new StringBuilder();
        sb.append("{\n id: \"").append(Long.toHexString(Math.abs(("chapter" + key).hashCode() * 0x9E3779B97F4A7C15L)).toUpperCase()).append("\",\n");
        sb.append(" group: \"").append(group).append("\",\n order_index: ").append(order).append(",\n filename: \"").append(key).append("\",\n title: \"").append(title).append("\",\n");
        sb.append(" icon: \"").append(icon).append("\",\n");
        // a big backdrop behind the whole layout (centred on it, with a margin); the picture ships with the mod
        double bw = Math.max(16.0, maxW + 10.0);
        double bh = Math.max(10.0, totalH + 8.0);
        double ratio = 1.6; // the pictures are 1024 x 640
        if (bw / bh < ratio) {
            bw = bh * ratio;
        } else {
            bh = bw / ratio;
        }
        sb.append(" images: [\n  { x: ").append((maxW - STEP) / 2.0).append("d, y: ").append((totalH - STEP) / 2.0).append("d, width: ").append(bw).append("d, height: ").append(bh)
                .append("d, rotation: 0.0d, image: \"deutschquest:textures/quests/bg_").append(key).append(".png\" }\n ],\n quests: [\n");
        for (int i = 0; i < bodies.size(); i++) {
            String q = QuestStyle.apply(bodies.get(i), starts.contains(ids.get(i)), ends.contains(ids.get(i))).replace("@X@", String.valueOf(px.get(ids.get(i)))).replace("@Y@", String.valueOf(py.get(ids.get(i))));
            sb.append("  ").append(q).append(i + 1 < bodies.size() ? ",\n" : "\n");
        }
        sb.append(" ]\n}\n");
        return sb.toString();
    }
}
