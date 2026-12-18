package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Two event handlers in classes of the same simple name (every nested "ModBus", "ForgeBus", "Hook", "Events") with the same method name and event type
 * are one handler to Forge's event bus: only one of them runs. In 4.9.0 a second {@code ModBus.setup(FMLClientSetupEvent)} silently switched off the first,
 * so no menu, question screen or chest style ever opened on the client. Every handler must be unique in (class name, method name, event type).
 */
class EventHandlerNamesTest {
    private static final Pattern CLASS = Pattern.compile("\\bclass\\s+(\\w+)");
    private static final Pattern HANDLER = Pattern.compile("@SubscribeEvent[^\\n]*\\n\\s*(?:public\\s+|private\\s+|protected\\s+)?(?:static\\s+)?void\\s+(\\w+)\\(\\s*(?:final\\s+)?([\\w.<>?,]+)\\s+\\w+\\)");

    @Test
    void noTwoHandlersShareClassMethodAndEventName() throws Exception {
        Map<String, List<String>> seen = new HashMap<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String t = Files.readString(f);
                List<int[]> classes = new ArrayList<>();
                List<String> names = new ArrayList<>();
                Matcher c = CLASS.matcher(t);
                while (c.find()) {
                    classes.add(new int[] {c.start()});
                    names.add(c.group(1));
                }
                Matcher m = HANDLER.matcher(t);
                while (m.find()) {
                    String cur = "";
                    for (int i = 0; i < classes.size(); i++) {
                        if (classes.get(i)[0] < m.start()) {
                            cur = names.get(i);
                        }
                    }
                    String event = m.group(2).substring(m.group(2).lastIndexOf('.') + 1).replaceAll("<.*", "");
                    seen.computeIfAbsent(cur + "." + m.group(1) + "(" + event + ")", k -> new ArrayList<>()).add(f.getFileName().toString());
                }
            }
        }
        List<String> clashes = new ArrayList<>();
        seen.forEach((k, v) -> {
            if (v.size() > 1) {
                clashes.add(k + " in " + v);
            }
        });
        assertTrue(clashes.isEmpty(), "event handlers with the same class name, method name and event type: " + clashes);
    }
}
