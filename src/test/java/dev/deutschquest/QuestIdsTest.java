package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** FTB Quests parses ids as signed hex: an id that does not parse is replaced by a random one, which breaks dependencies and progress. */
class QuestIdsTest {
    @Test
    void idsWithTheTopBitSetAreClearedAndOthersStay() {
        assertEquals("\"203EC2BA535EDDB0\"", QuestInstaller.safeIds("\"A03EC2BA535EDDB0\""));
        assertEquals("\"7FFFFFFFFFFFFFFF\"", QuestInstaller.safeIds("\"FFFFFFFFFFFFFFFF\""));
        assertEquals("\"0123456789ABCDEF\"", QuestInstaller.safeIds("\"0123456789ABCDEF\""));
        assertEquals("\"7123456789ABCDEF\"", QuestInstaller.safeIds("\"7123456789ABCDEF\""));
        assertEquals("\"0000000000000000\"", QuestInstaller.safeIds("\"8000000000000000\""));
        assertEquals("title: \"Hallo\", id: \"1A\"", QuestInstaller.safeIds("title: \"Hallo\", id: \"1A\""));
    }

    @Test
    void everyIdOfTheBookParsesIsUniqueAndEveryDependencyExists() throws Exception {
        JsonObject parts = JsonParser.parseReader(new InputStreamReader(QuestIdsTest.class.getResourceAsStream("/ftbquests/parts.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Pattern id = Pattern.compile("\\bid: \"([0-9A-Fa-f]+)\"");
        Pattern deps = Pattern.compile("dependencies: \\[(.*?)\\]");
        Set<String> all = new HashSet<>();
        Set<String> quests = new HashSet<>();
        List<String> wanted = new ArrayList<>();
        int checked = 0;
        for (JsonElement c : parts.getAsJsonArray("chapters")) {
            String key = c.getAsJsonObject().get("key").getAsString();
            List<String> qs = new ArrayList<>();
            for (JsonElement g : parts.getAsJsonArray("groups")) {
                if (g.getAsJsonObject().get("chapter").getAsString().equals(key)) {
                    g.getAsJsonObject().getAsJsonArray("quests").forEach(q -> qs.add(q.getAsString()));
                }
            }
            String snbt = QuestInstaller.safeIds(QuestInstaller.chapter(key, "t", "minecraft:bread", 0, qs, ""));
            Matcher m = id.matcher(snbt);
            while (m.find()) {
                Long.parseLong(m.group(1), 16); // throws for an id that FTB Quests would replace
                assertTrue(all.add(m.group(1).toUpperCase()), "id used twice: " + m.group(1));
                checked++;
            }
            Matcher q = Pattern.compile("\\{ id: \"(\\w+)\", title").matcher(snbt);
            while (q.find()) {
                quests.add(q.group(1));
            }
            Matcher d = deps.matcher(snbt);
            while (d.find()) {
                Matcher one = Pattern.compile("\"(\\w+)\"").matcher(d.group(1));
                while (one.find()) {
                    wanted.add(one.group(1));
                }
            }
        }
        for (String dep : wanted) {
            assertTrue(quests.contains(dep) || all.contains(dep), "dependency " + dep + " does not exist");
            Long.parseLong(dep, 16);
        }
        assertTrue(checked > 3000, "ids checked: " + checked);
        // the groups of the chapters use the same rewriting
        for (JsonElement g : parts.getAsJsonArray("chapter_groups")) {
            String gid = QuestInstaller.safeIds("\"" + g.getAsJsonObject().get("id").getAsString() + "\"").replace("\"", "");
            Long.parseLong(gid, 16);
        }
    }
}
