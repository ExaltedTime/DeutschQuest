package dev.deutschquest;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;


/**
 * Tunable rules, read from config/deutschquest/settings.json (written with defaults on first start).
 * Edit the file and restart to change them.
 */
public final class Settings {
    /** Revive tokens a new player starts with. 0 = the first death already needs a finished presentation. */
    public static int startLives = 0;
    /** Dying turns you into a spectator until you have a revive token (earned by finishing a task). */
    public static boolean deathLock = true;
    /** A minigame pops up every so many minutes of play (random between min and max). */
    public static int minigameMinMinutes = 7;
    public static int minigameMaxMinutes = 14;
    /** Chance (0..1) that mining an ore or killing a mob asks a bonus question. */
    public static double lootQuestionChance = 0.25;
    public static int lootQuestionCooldownSeconds = 90;
    /** Going to bed needs a correct answer to a "good night" riddle. */
    public static boolean sleepChallenge = true;
    /** Opening a loot chest (dungeons, strongholds, ...) asks a question that decides the loot. */
    public static boolean chestQuestions = true;
    /** Opening a villager or wandering trader window starts a haggling question (a good answer gives a discount). */
    public static boolean tradeQuestions = true;
    /** A biting fish asks a question: right = extra treasure chance, wrong = the fish escapes. */
    public static boolean fishingQuestions = true;
    /** Waystones: a teleport asks a question instead of costing XP (right = free, wrong = the normal cost). */
    public static boolean waystoneQuestions = true;
    /** Vanilla structure chests sometimes hold a German book about that structure. */
    public static boolean structureBooks = true;
    /** Choose the next question by weakness, review urgency, transfer gap and novelty instead of at random. */
    public static boolean adaptiveSelection = true;
    /** Optional LLM feedback (Groq). Off by default; needs the key in the environment variable GROQ_API_KEY of the server. */
    public static boolean llmEnabled = false;
    public static String llmModel = "openai/gpt-oss-20b";
    /** The daily token allowance is spread over this many hours of active play. */
    public static double llmHoursToExhaust = 5.0;
    public static int llmDailyTokens = 160_000;
    public static int llmDailyRequests = 800;
    /** Server-wide switch for speech-to-text. Off by default; each player must also opt in (menu > Einstellungen). */
    public static boolean voiceUpload = false;
    /** People and pets live in the Akademie ruins (Lesehalle, Wortturm, Sprachbrunnen) and offer scenarios, stories and questions. */
    public static boolean inhabitants = true;
    /** After an emergency-call question (near death) the next one cannot come for this many seconds. */
    public static int emergencyCooldownSeconds = 900;
    public static double structureBookChance = 0.35;
    /** A killed mob with at least this much max health triggers a victory-speech minigame. */
    public static float bossHealth = 100f;

    /** Punishment monsters after a wrong answer: 0 off, 1 mild only, 2 up to medium (default), 3 up to strong. */
    public static int punishLevel = 2;
    /** Monsters stronger than this (max health) are never used. */
    public static float punishMaxHealth = 40f;
    public static int punishSeconds = 90;
    /** Use hostile mobs from installed mods too. */
    public static boolean punishModMobs = true;
    public static java.util.Set<String> punishBlocklist = new java.util.HashSet<>(java.util.List.of(
            "minecraft:vex", "minecraft:guardian", "minecraft:blaze", "minecraft:evoker"));

    /** Mobs that are always used, even if the name filter, the blocklist, the class check or the strength limit would exclude them. */
    public static java.util.Set<String> punishAllow = new java.util.HashSet<>(java.util.List.of(
            "minecraft:slime", "minecraft:magma_cube", "minecraft:hoglin", "minecraft:wither_skeleton", "minecraft:giant", "minecraft:endermite", "minecraft:silverfish"));

    private Settings() {}

    public static void load() {
        Path file = Platform.configDir().resolve("deutschquest").resolve("settings.json");
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                    startLives = o.has("startLives") ? o.get("startLives").getAsInt() : startLives;
                    deathLock = o.has("deathLock") ? o.get("deathLock").getAsBoolean() : deathLock;
                    minigameMinMinutes = o.has("minigameMinMinutes") ? o.get("minigameMinMinutes").getAsInt() : minigameMinMinutes;
                    minigameMaxMinutes = o.has("minigameMaxMinutes") ? o.get("minigameMaxMinutes").getAsInt() : minigameMaxMinutes;
                    lootQuestionChance = o.has("lootQuestionChance") ? o.get("lootQuestionChance").getAsDouble() : lootQuestionChance;
                    lootQuestionCooldownSeconds = o.has("lootQuestionCooldownSeconds") ? o.get("lootQuestionCooldownSeconds").getAsInt() : lootQuestionCooldownSeconds;
                    sleepChallenge = o.has("sleepChallenge") ? o.get("sleepChallenge").getAsBoolean() : sleepChallenge;
                    chestQuestions = o.has("chestQuestions") ? o.get("chestQuestions").getAsBoolean() : chestQuestions;
                    tradeQuestions = o.has("tradeQuestions") ? o.get("tradeQuestions").getAsBoolean() : tradeQuestions;
                    fishingQuestions = o.has("fishingQuestions") ? o.get("fishingQuestions").getAsBoolean() : fishingQuestions;
                    waystoneQuestions = o.has("waystoneQuestions") ? o.get("waystoneQuestions").getAsBoolean() : waystoneQuestions;
                    emergencyCooldownSeconds = o.has("emergencyCooldownSeconds") ? o.get("emergencyCooldownSeconds").getAsInt() : emergencyCooldownSeconds;
                    adaptiveSelection = o.has("adaptiveSelection") ? o.get("adaptiveSelection").getAsBoolean() : adaptiveSelection;
                    llmEnabled = o.has("llmEnabled") ? o.get("llmEnabled").getAsBoolean() : llmEnabled;
                    llmModel = o.has("llmModel") ? o.get("llmModel").getAsString() : llmModel;
                    llmHoursToExhaust = o.has("llmHoursToExhaust") ? Math.max(0.5, o.get("llmHoursToExhaust").getAsDouble()) : llmHoursToExhaust;
                    llmDailyTokens = o.has("llmDailyTokens") ? o.get("llmDailyTokens").getAsInt() : llmDailyTokens;
                    llmDailyRequests = o.has("llmDailyRequests") ? o.get("llmDailyRequests").getAsInt() : llmDailyRequests;
                    voiceUpload = o.has("voiceUpload") ? o.get("voiceUpload").getAsBoolean() : voiceUpload;
                    inhabitants = o.has("inhabitants") ? o.get("inhabitants").getAsBoolean() : inhabitants;
                    structureBooks = o.has("structureBooks") ? o.get("structureBooks").getAsBoolean() : structureBooks;
                    structureBookChance = o.has("structureBookChance") ? o.get("structureBookChance").getAsDouble() : structureBookChance;
                    bossHealth = o.has("bossHealth") ? o.get("bossHealth").getAsFloat() : bossHealth;
                    punishLevel = o.has("punishLevel") ? o.get("punishLevel").getAsInt() : punishLevel;
                    punishMaxHealth = o.has("punishMaxHealth") ? o.get("punishMaxHealth").getAsFloat() : punishMaxHealth;
                    punishSeconds = o.has("punishSeconds") ? o.get("punishSeconds").getAsInt() : punishSeconds;
                    punishModMobs = o.has("punishModMobs") ? o.get("punishModMobs").getAsBoolean() : punishModMobs;
                    if (o.has("punishAllow")) {
                        punishAllow = new java.util.HashSet<>();
                        o.getAsJsonArray("punishAllow").forEach(e -> punishAllow.add(e.getAsString()));
                    }
                    if (o.has("punishBlocklist")) {
                        punishBlocklist = new java.util.HashSet<>();
                        o.getAsJsonArray("punishBlocklist").forEach(e -> punishBlocklist.add(e.getAsString()));
                    }
                }
            } else {
                Files.writeString(file, """
                        {
                          "startLives": 0,
                          "deathLock": true,
                          "minigameMinMinutes": 7,
                          "minigameMaxMinutes": 14,
                          "lootQuestionChance": 0.25,
                          "lootQuestionCooldownSeconds": 90,
                          "sleepChallenge": true,
                          "chestQuestions": true,
                          "tradeQuestions": true,
                          "fishingQuestions": true,
                          "waystoneQuestions": true,
                          "emergencyCooldownSeconds": 900,
                          "adaptiveSelection": true,
                          "llmEnabled": false,
                          "llmModel": "openai/gpt-oss-20b",
                          "llmHoursToExhaust": 5.0,
                          "llmDailyTokens": 160000,
                          "llmDailyRequests": 800,
                          "voiceUpload": false,
                          "inhabitants": true,
                          "structureBooks": true,
                          "structureBookChance": 0.35,
                          "bossHealth": 100,
                          "punishLevel": 2,
                          "punishMaxHealth": 40,
                          "punishSeconds": 90,
                          "punishModMobs": true,
                          "punishBlocklist": ["minecraft:vex", "minecraft:guardian", "minecraft:blaze", "minecraft:evoker"],
                          "punishAllow": ["minecraft:slime", "minecraft:magma_cube", "minecraft:hoglin", "minecraft:wither_skeleton", "minecraft:giant", "minecraft:endermite", "minecraft:silverfish"]
                        }
                        """, StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not read settings.json, using defaults: {}", e.toString());
        }
        minigameMinMinutes = Math.max(1, minigameMinMinutes);
        minigameMaxMinutes = Math.max(minigameMinMinutes, minigameMaxMinutes);
    }
}
