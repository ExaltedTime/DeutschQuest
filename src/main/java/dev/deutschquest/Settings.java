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
    /** Keeps a copy of each player's cards and skill model in the config folder, so a new world starts where the last one stopped. */
    public static boolean crossWorldProfile = true;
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

    /**
     * Cancels a structure only when its real pieces would touch another structure's (see worldgen.StructureGuard). The rarer kind wins.
     * Off automatically when "No Structure Overlap" is installed (which it replaces).
     */
    public static boolean structureGuard = true;
    /** A kind of which fewer than this many have been kept in a dimension is scarce, and never cancelled for touching a more common one. */
    public static int structureGuardProtect = 5;
    /** Blocks of clearance kept around the pieces of a structure. */
    public static int structureGuardMargin = 1;
    /** A landmark that is due within this many blocks of a new structure is worked out ahead of time, so the new one can give way if it would touch it. */
    public static int structureGuardReach = 160;
    /** A kind that has one placement point per this many chunks squared (spacing squared over frequency) or more counts as a landmark. 900 = one per 30 x 30 chunks. */
    public static int structureGuardLandmarkArea = 900;
    /** Kinds that always count as landmarks, whatever their spacing ({@code *} is a wildcard). */
    public static java.util.List<String> structureGuardLandmarks = new java.util.ArrayList<>(java.util.List.of(
            "minecraft:village_*", "minecraft:ancient_city", "minecraft:mansion", "minecraft:monument", "minecraft:stronghold", "minecraft:pillager_outpost",
            "minecraft:fortress", "minecraft:bastion_remnant", "minecraft:end_city", "minecraft:trail_ruins", "deutschquest:*", "cataclysm:*"));
    /** Kinds that always count as common, however far apart they are placed. */
    public static java.util.List<String> structureGuardCommon = new java.util.ArrayList<>();

    /** At start-up, look at the installed performance mods for conflicts and memory-saving settings that are off (report in config/deutschquest/optimization-report.txt). */
    public static boolean optimizationCheck = true;
    /** Take a memory census (what is in memory, by class and mod) when memory stays high and after leaving a world; written to logs/deutschquest-memory-*.txt. */
    public static boolean memoryWatch = true;
    /** Percent of the memory limit still in use after the last garbage collection at which the census is taken. */
    public static int memoryWatchPercent = 80;
    /** Also take a census 25 seconds after leaving a world (client), to see whether the world was really released. */
    public static boolean memoryWatchAfterLeaving = true;

    /** Where the notebook button goes on the inventory screen: "auto" (against the inventory panel, clear of other widgets), "corner" (top left of the screen, beside the FTB sidebar) or "hidden" (the K menu still has the notebook). */
    public static String notebookButton = "auto";

    private Settings() {}

    public static void load() {
        Path file = Platform.configDir().resolve("deutschquest").resolve("settings.json");
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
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
                    crossWorldProfile = o.has("crossWorldProfile") ? o.get("crossWorldProfile").getAsBoolean() : crossWorldProfile;
                    structureBooks = o.has("structureBooks") ? o.get("structureBooks").getAsBoolean() : structureBooks;
                    structureBookChance = o.has("structureBookChance") ? o.get("structureBookChance").getAsDouble() : structureBookChance;
                    structureGuard = o.has("structureGuard") ? o.get("structureGuard").getAsBoolean() : structureGuard;
                    structureGuardMargin = o.has("structureGuardMargin") ? Math.max(0, o.get("structureGuardMargin").getAsInt()) : structureGuardMargin;
                    structureGuardProtect = o.has("structureGuardProtect") ? Math.max(0, o.get("structureGuardProtect").getAsInt()) : structureGuardProtect;
                    structureGuardReach = o.has("structureGuardReach") ? Math.max(0, o.get("structureGuardReach").getAsInt()) : structureGuardReach;
                    structureGuardLandmarkArea = o.has("structureGuardLandmarkArea") ? Math.max(150, o.get("structureGuardLandmarkArea").getAsInt()) : structureGuardLandmarkArea;
                    if (o.has("structureGuardLandmarks")) {
                        structureGuardLandmarks = new java.util.ArrayList<>();
                        o.getAsJsonArray("structureGuardLandmarks").forEach(e -> structureGuardLandmarks.add(e.getAsString()));
                    }
                    if (o.has("structureGuardCommon")) {
                        structureGuardCommon = new java.util.ArrayList<>();
                        o.getAsJsonArray("structureGuardCommon").forEach(e -> structureGuardCommon.add(e.getAsString()));
                    }
                    notebookButton = o.has("notebookButton") ? o.get("notebookButton").getAsString().toLowerCase(java.util.Locale.ROOT) : notebookButton;
                    if (!java.util.List.of("auto", "corner", "hidden").contains(notebookButton)) {
                        notebookButton = "auto";
                    }
                    optimizationCheck = o.has("optimizationCheck") ? o.get("optimizationCheck").getAsBoolean() : optimizationCheck;
                    memoryWatch = o.has("memoryWatch") ? o.get("memoryWatch").getAsBoolean() : memoryWatch;
                    memoryWatchPercent = o.has("memoryWatchPercent") ? Math.max(50, Math.min(98, o.get("memoryWatchPercent").getAsInt())) : memoryWatchPercent;
                    memoryWatchAfterLeaving = o.has("memoryWatchAfterLeaving") ? o.get("memoryWatchAfterLeaving").getAsBoolean() : memoryWatchAfterLeaving;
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
                          "crossWorldProfile": true,
                          "structureBooks": true,
                          "structureBookChance": 0.35,
                          "structureGuard": true,
                          "structureGuardMargin": 1,
                          "structureGuardProtect": 5,
                          "structureGuardReach": 160,
                          "structureGuardLandmarkArea": 900,
                          "structureGuardLandmarks": ["minecraft:village_*", "minecraft:ancient_city", "minecraft:mansion", "minecraft:monument", "minecraft:stronghold", "minecraft:pillager_outpost", "minecraft:fortress", "minecraft:bastion_remnant", "minecraft:end_city", "minecraft:trail_ruins", "deutschquest:*", "cataclysm:*"],
                          "structureGuardCommon": [],
                          "notebookButton": "auto",
                          "optimizationCheck": true,
                          "memoryWatch": true,
                          "memoryWatchPercent": 80,
                          "memoryWatchAfterLeaving": true,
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
