package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The generated FTB quest book: every chapter has its backdrop picture, the ids are unique, every dependency exists, and the icons are not all the same. */
class QuestBookTest {
    private static JsonObject parts() throws Exception {
        try (InputStream in = QuestBookTest.class.getResourceAsStream("/ftbquests/parts.json")) {
            assertNotNull(in);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void everyChapterHasABackdropThatShips() throws Exception {
        JsonObject parts = parts();
        int order = 0;
        for (JsonElement c : parts.getAsJsonArray("chapters")) {
            JsonObject ch = c.getAsJsonObject();
            String key = ch.get("key").getAsString();
            assertNotNull(QuestBookTest.class.getResourceAsStream("/assets/deutschquest/textures/quests/bg_" + key + ".png"), "backdrop for " + key);
            List<String> quests = new ArrayList<>();
            for (JsonElement g : parts.getAsJsonArray("groups")) {
                JsonObject go = g.getAsJsonObject();
                if (go.get("chapter").getAsString().equals(key)) {
                    go.getAsJsonArray("quests").forEach(q -> quests.add(q.getAsString()));
                }
            }
            assertTrue(!quests.isEmpty(), key);
            String snbt = QuestInstaller.chapter(key, ch.get("title").getAsString(), ch.get("icon").getAsString(), order++, quests, "");
            assertTrue(snbt.contains("bg_" + key + ".png"), key);
            assertEquals(snbt.chars().filter(x -> x == '{').count(), snbt.chars().filter(x -> x == '}').count(), "braces in " + key);
            // no two quests on the same spot, and no marker or placeholder is left in the file
            assertTrue(!snbt.contains("@@") && !snbt.contains("@X@") && !snbt.contains("@Y@"), "markers in " + key);
            Matcher pos = Pattern.compile("x: ([\\d.]+)d, y: ([\\d.]+)d, description").matcher(snbt);
            Set<String> spots = new HashSet<>();
            int n = 0;
            while (pos.find()) {
                n++;
                assertTrue(spots.add(pos.group(1) + "/" + pos.group(2)), "two quests on one spot in " + key + " at " + pos.group(1) + "/" + pos.group(2));
            }
            assertEquals(quests.size(), n, "positions in " + key);
        }
    }

    @Test
    void everyChapterBelongsToAGroupThatIsDefined() throws Exception {
        JsonObject parts = parts();
        Set<String> groups = new HashSet<>();
        parts.getAsJsonArray("chapter_groups").forEach(g -> groups.add(g.getAsJsonObject().get("id").getAsString()));
        assertTrue(groups.size() >= 6);
        for (JsonElement c : parts.getAsJsonArray("chapters")) {
            JsonObject ch = c.getAsJsonObject();
            assertTrue(groups.contains(ch.get("group").getAsString()), "group of " + ch.get("key").getAsString());
            assertTrue(!ch.get("icon").getAsString().isEmpty() && ch.get("icon").getAsString().contains(":"), "icon of " + ch.get("key").getAsString());
        }
    }

    @Test
    void idsAreUniqueDependenciesExistAndIconsVary() throws Exception {
        JsonObject parts = parts();
        Pattern id = Pattern.compile("^(?:@@[^@]+@@)?\\{ id: \"(\\w+)\", title: \"(.*?)\", icon: \"([^\"]+)\"");
        Pattern deps = Pattern.compile("dependencies: \\[(.*?)\\]");
        Set<String> ids = new HashSet<>();
        Set<String> icons = new HashSet<>();
        List<String> all = new ArrayList<>();
        java.util.Map<String, Set<String>> perChapter = new java.util.HashMap<>();
        java.util.Map<String, Integer> perChapterCount = new java.util.HashMap<>();
        for (JsonElement g : parts.getAsJsonArray("groups")) {
            String chapter = g.getAsJsonObject().get("chapter").getAsString();
            for (JsonElement q : g.getAsJsonObject().getAsJsonArray("quests")) {
                String s = q.getAsString();
                all.add(s);
                Matcher m = id.matcher(s);
                assertTrue(m.find(), s);
                assertTrue(ids.add(m.group(1)), "duplicate quest id " + m.group(1));
                icons.add(m.group(3));
                perChapter.computeIfAbsent(chapter, k -> new HashSet<>()).add(m.group(3));
                perChapterCount.merge(chapter, 1, Integer::sum);
            }
        }
        for (var e : perChapter.entrySet()) {
            assertTrue(e.getValue().size() * 10 >= perChapterCount.get(e.getKey()) * 9, "icons within " + e.getKey() + ": " + e.getValue().size() + " for " + perChapterCount.get(e.getKey()));
        }
        for (String s : all) {
            Matcher d = deps.matcher(s);
            if (d.find()) {
                Matcher one = Pattern.compile("\"(\\w+)\"").matcher(d.group(1));
                while (one.find()) {
                    assertTrue(ids.contains(one.group(1)), "missing dependency " + one.group(1));
                }
            }
        }
        assertTrue(icons.size() >= 400, "icons should be diverse: " + icons.size() + " different for " + all.size() + " quests");
    }
}
