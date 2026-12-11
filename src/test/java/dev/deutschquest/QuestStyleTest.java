package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class QuestStyleTest {
    private static String quest(String task) {
        return "{ id: \"A1\", title: \"T\", icon: \"minecraft:bread\", x: @X@d, y: @Y@d, description: [\"d\"], tasks: [" + task + "], rewards: [{ id: \"R\", type: \"xp\", xp: 5 }] }";
    }

    @Test
    void kindsAndShapesFollowTheTask() {
        assertEquals("structure", QuestStyle.kind(quest("{ id: \"t\", type: \"structure\", structure: \"minecraft:mineshaft\" }")));
        assertEquals("kill", QuestStyle.kind(quest("{ id: \"t\", type: \"kill\", entity: \"minecraft:zombie\", value: 8L }")));
        assertEquals("advance", QuestStyle.kind(quest("{ id: \"t\", type: \"advancement\", advancement: \"x:y\" }")));
        assertEquals("item", QuestStyle.kind(quest("{ id: \"t\", type: \"item\", item: \"minecraft:bread\" }")));
        // a reward of type "item" does not decide the kind, the tasks do
        assertEquals("kill", QuestStyle.kind(quest("{ id: \"t\", type: \"kill\", entity: \"minecraft:zombie\" }").replace("type: \"xp\"", "type: \"item\"")));
        assertEquals("octagon", QuestStyle.shape("structure"));
        assertEquals("square", QuestStyle.shape("item"));
    }

    @Test
    void iconStaysASingleItemAndShapeAndSizeAreAdded() {
        String out = QuestStyle.apply(quest("{ id: \"t\", type: \"item\", item: \"minecraft:bread\" }"), false, false);
        // FTB Library draws layered "plate + item" icons far too large and upside down in the quest book: the icon must stay one plain item
        assertTrue(out.contains("icon: \"minecraft:bread\", shape: \"square\", size: 1.0d"), out);
        assertFalse(out.contains("custom_icon") || out.contains(".png"), out);
        assertTrue(out.contains("x: @X@d, y: @Y@d, description"), "position placeholders stay intact");
        String start = QuestStyle.apply(quest("{ id: \"t\", type: \"item\", item: \"minecraft:bread\" }"), true, false);
        assertTrue(start.contains("shape: \"hexagon\"") && start.contains("size: 1.25d"), start);
        String end = QuestStyle.apply(quest("{ id: \"t\", type: \"item\", item: \"minecraft:bread\" }"), false, true);
        assertTrue(end.contains("shape: \"gear\""), end);
        String dragon = QuestStyle.apply(quest("{ id: \"t\", type: \"kill\", entity: \"minecraft:ender_dragon\" }"), false, false);
        assertTrue(dragon.contains("shape: \"gear\""), dragon);
    }

    @Test
    void theRealBookGetsVariedShapesAndNoLayeredIcons() throws Exception {
        JsonObject parts = JsonParser.parseReader(new InputStreamReader(QuestStyleTest.class.getResourceAsStream("/ftbquests/parts.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, Integer> shapes = new HashMap<>();
        int n = 0;
        for (JsonElement c : parts.getAsJsonArray("chapters")) {
            String key = c.getAsJsonObject().get("key").getAsString();
            List<String> quests = new ArrayList<>();
            for (JsonElement g : parts.getAsJsonArray("groups")) {
                if (g.getAsJsonObject().get("chapter").getAsString().equals(key)) {
                    g.getAsJsonObject().getAsJsonArray("quests").forEach(q -> quests.add(q.getAsString()));
                }
            }
            String snbt = QuestInstaller.chapter(key, "t", "minecraft:bread", 0, quests, "");
            Matcher m = Pattern.compile("shape: \"(\\w+)\"").matcher(snbt);
            while (m.find()) {
                shapes.merge(m.group(1), 1, Integer::sum);
                n++;
            }
            assertFalse(snbt.contains("custom_icon") || snbt.contains(" + item:"), "layered icons draw far too large in " + key);
            assertEquals(snbt.chars().filter(x -> x == '{').count(), snbt.chars().filter(x -> x == '}').count(), "braces in " + key);
        }
        System.out.println("quest shapes: " + shapes);
        assertTrue(n > 100, "styled quests: " + n);
        assertTrue(shapes.size() >= 6, shapes.toString());
        assertTrue(shapes.getOrDefault("gear", 0) > 5 && shapes.getOrDefault("hexagon", 0) > 5, shapes.toString());
    }
}
