package dev.deutschquest.compat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import dev.deutschquest.DeutschQuest;

/** The German article and name of blocks and creatures (data/deutschquest/deutschquest/articles.tsv), for the Jade tooltip. */
public final class Articles {
    /** One entry: der/die/das, the German name and the English one. */
    public record Entry(String article, String german, String english) {}

    private static final Map<String, Entry> BY_ID = new HashMap<>();
    private static boolean loaded;

    private Articles() {}

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (InputStream in = Articles.class.getResourceAsStream("/data/deutschquest/deutschquest/articles.tsv")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\\|", -1);
                if (f.length >= 3 && (f[1].equals("der") || f[1].equals("die") || f[1].equals("das"))) {
                    BY_ID.putIfAbsent(f[0], new Entry(f[1], f[2], f.length > 3 ? f[3] : ""));
                }
            }
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("[articles] could not read the article list", e);
        }
    }

    /** The entry of a registry id, or null. */
    public static Entry get(String id) {
        ensureLoaded();
        return BY_ID.get(id);
    }
}
