package dev.deutschquest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.server.level.ServerPlayer;

/** A player's right to see and delete their own learning data. */
final class LearningExport {
    private LearningExport() {}

    /** Writes the skill model and scenario progress as JSON next to the world; returns the relative path, or null on failure. */
    static String write(ServerPlayer p) {
        PlayerData d = DeutschQuest.data(p);
        try {
            Path dir = p.getServer().getServerDirectory().toPath().resolve("deutschquest-export");
            Files.createDirectories(dir);
            Path f = dir.resolve(p.getGameProfile().getName().replaceAll("[^A-Za-z0-9_]", "_") + "-" + java.time.LocalDate.now() + ".json");
            com.google.gson.JsonObject o = new com.google.gson.JsonObject();
            o.addProperty("exported", java.time.Instant.now().toString());
            o.add("learning", com.google.gson.JsonParser.parseString(d.learning.toJson()));
            com.google.gson.JsonArray done = new com.google.gson.JsonArray();
            d.scenariosDone.forEach(done::add);
            o.add("scenariosDone", done);
            o.addProperty("scenarioInProgress", d.scenarioState != null && !d.scenarioState.isEmpty());
            Files.writeString(f, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(o), StandardCharsets.UTF_8);
            return "deutschquest-export/" + f.getFileName();
        } catch (Exception e) {
            DeutschQuest.LOGGER.warn("Export failed: {}", e.toString());
            return null;
        }
    }

    /** Resets the skill model and scenario progress. Cards, experience and items are not touched. */
    static void wipe(PlayerData d) {
        d.learning = new dev.deutschquest.learning.LearningData();
        d.scenarioState = "";
        d.scenariosDone.clear();
        d.scenarioRewardDay.clear();
        CrossWorld.forget(d.owner);
    }
}
