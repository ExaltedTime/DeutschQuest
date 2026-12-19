package dev.deutschquest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * The settings as a Forge config file (config/deutschquest/settings.toml), so the Configured mod can show and edit them in game.
 * {@link Settings} keeps the current values as plain fields; this class defines each entry (the defaults come from those fields, after an old
 * settings.json has been read once) and copies the file's values over them whenever the file is loaded or changed.
 * The API key is deliberately not here: it stays in the environment or in groq.key, so it never lands in a file that is shown on a screen.
 */
public final class DqConfig {
    private static final List<Runnable> SYNC = new ArrayList<>();
    private static ForgeConfigSpec spec;
    private static ForgeConfigSpec.ConfigValue<String> backendValue;

    private DqConfig() {}

    /** Builds the spec and registers it. Call once from the mod constructor. */
    public static void register() {
        Settings.loadLegacy();
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Language model that judges free-text answers (research, scenarios).").push("llm");
        backendValue = str(b, "backend", Settings.llmBackend, "OFF = rules only, CLOUD = Groq (key in GROQ_API_KEY or config/deutschquest/groq.key), LOCAL = an OpenAI-compatible server on this machine, TEST = built-in offline stand-in",
                List.of("OFF", "CLOUD", "LOCAL", "TEST"), v -> Settings.llmBackend = v);
        str(b, "model", Settings.llmModel, "Model name sent to the backend", null, v -> Settings.llmModel = v);
        str(b, "localUrl", Settings.llmBaseUrl, "Base URL of the LOCAL backend, e.g. http://localhost:11434/v1 for Ollama", null, v -> Settings.llmBaseUrl = v);
        dbl(b, "hoursToExhaust", Settings.llmHoursToExhaust, 0.5, 100, "The daily token allowance is spread over this many hours of active play", v -> Settings.llmHoursToExhaust = v);
        num(b, "dailyTokens", Settings.llmDailyTokens, 0, 100_000_000, "Daily token allowance (CLOUD)", v -> Settings.llmDailyTokens = v);
        num(b, "dailyRequests", Settings.llmDailyRequests, 0, 1_000_000, "Daily request allowance (CLOUD)", v -> Settings.llmDailyRequests = v);
        bool(b, "voiceUpload", Settings.voiceUpload, "Allow speech-to-text (each player must also opt in)", v -> Settings.voiceUpload = v);
        b.pop();

        b.comment("Questions and pop-ups outside missions.").push("questions");
        num(b, "minigameMinMinutes", Settings.minigameMinMinutes, 1, 600, "A minigame pops up every so many minutes of play (random between min and max)", v -> Settings.minigameMinMinutes = v);
        num(b, "minigameMaxMinutes", Settings.minigameMaxMinutes, 1, 600, "See minigameMinMinutes", v -> Settings.minigameMaxMinutes = v);
        dbl(b, "lootQuestionChance", Settings.lootQuestionChance, 0, 1, "Chance that mining an ore or killing a mob asks a bonus question", v -> Settings.lootQuestionChance = v);
        num(b, "lootQuestionCooldownSeconds", Settings.lootQuestionCooldownSeconds, 0, 86_400, "Seconds between bonus questions", v -> Settings.lootQuestionCooldownSeconds = v);
        bool(b, "sleepChallenge", Settings.sleepChallenge, "Going to bed needs a correct answer", v -> Settings.sleepChallenge = v);
        bool(b, "chestQuestions", Settings.chestQuestions, "Loot chests ask a question that decides the loot", v -> Settings.chestQuestions = v);
        bool(b, "tradeQuestions", Settings.tradeQuestions, "Trading starts a haggling question", v -> Settings.tradeQuestions = v);
        bool(b, "fishingQuestions", Settings.fishingQuestions, "A biting fish asks a question", v -> Settings.fishingQuestions = v);
        num(b, "emergencyCooldownSeconds", Settings.emergencyCooldownSeconds, 0, 86_400, "After an emergency-call question the next one cannot come for this many seconds", v -> Settings.emergencyCooldownSeconds = v);
        bool(b, "adaptiveSelection", Settings.adaptiveSelection, "Choose the next question by weakness, review urgency and novelty instead of at random", v -> Settings.adaptiveSelection = v);
        dbl(b, "bossHealth", Settings.bossHealth, 1, 100_000, "A killed mob with at least this much max health triggers a victory-speech minigame", v -> Settings.bossHealth = (float) (double) v);
        b.pop();

        b.comment("The roguelite layer (camp, expeditions, research).").push("rogue");
        bool(b, "cleanBreak", Settings.rogueCleanBreak, "On the first login after the change, back up and reset learning progress (once per player)", v -> Settings.rogueCleanBreak = v);
        bool(b, "retireQuestBook", Settings.rogueRetireQuestBook, "Move the old FTB quest chapters to the backup folder (once) and stop installing them", v -> Settings.rogueRetireQuestBook = v);
        bool(b, "classicFeatures", Settings.classicFeatures, "Switch the original DeutschQuest back on: pop-up questions, minigames, punishment monsters, bonus questions, progress gates, the Akademie people. Off = only the roguelite", v -> Settings.classicFeatures = v);
        bool(b, "germanResearch", Settings.germanResearch, "The camp's research asks German questions again (dossiers, describing enchantments in German, language model). Off = research costs a sample, experience levels, time and materials", v -> Settings.germanResearch = v);
        bool(b, "enchantBrowserAll", Settings.enchantBrowserAll, "The enchantment catalogue in the research building shows every enchantment with its name and description from the start. Off = only what was researched is readable", v -> Settings.enchantBrowserAll = v);
        bool(b, "defaultGerman", Settings.defaultGerman, "Client: switch the game language to German the first time the game starts (once; later changes in Options stay)", v -> Settings.defaultGerman = v);
        bool(b, "customTitleScreen", Settings.customTitleScreen, "Client: show DeutschQuest's own main menu instead of the vanilla title screen", v -> Settings.customTitleScreen = v);
        bool(b, "lockStorageRecipes", Settings.lockStorageRecipes, "Remove the crafting recipes of Tom's Storage terminals and of Sophisticated Storage tier and stack upgrades; the camp hands them out as it grows (needs a restart or /reload)", v -> Settings.lockStorageRecipes = v);
        b.pop();

        b.comment("The world and its people.").push("world");
        bool(b, "inhabitants", Settings.inhabitants, "People and pets live in the Akademie ruins", v -> Settings.inhabitants = v);
        bool(b, "crossWorldProfile", Settings.crossWorldProfile, "Keep a copy of each player's cards and skill model so a new world starts where the last stopped", v -> Settings.crossWorldProfile = v);
        bool(b, "structureBooks", Settings.structureBooks, "Vanilla structure chests sometimes hold a German book about that structure", v -> Settings.structureBooks = v);
        dbl(b, "structureBookChance", Settings.structureBookChance, 0, 1, "Chance of such a book", v -> Settings.structureBookChance = v);
        str(b, "notebookButton", Settings.notebookButton, "Where the notebook button goes: auto, corner or hidden", List.of("auto", "corner", "hidden"), v -> Settings.notebookButton = v);
        b.pop();

        b.comment("Punishment monsters after a wrong answer.").push("punish");
        num(b, "level", Settings.punishLevel, 0, 3, "0 off, 1 mild only, 2 up to medium, 3 up to strong", v -> Settings.punishLevel = v);
        dbl(b, "maxHealth", Settings.punishMaxHealth, 1, 100_000, "Monsters stronger than this (max health) are never used", v -> Settings.punishMaxHealth = (float) (double) v);
        num(b, "seconds", Settings.punishSeconds, 1, 3600, "How long they stay", v -> Settings.punishSeconds = v);
        bool(b, "modMobs", Settings.punishModMobs, "Use hostile mobs from installed mods too", v -> Settings.punishModMobs = v);
        list(b, "blocklist", new ArrayList<>(Settings.punishBlocklist), "Mobs never used", v -> Settings.punishBlocklist = new HashSet<>(v));
        list(b, "allow", new ArrayList<>(Settings.punishAllow), "Mobs always used, whatever the filters say", v -> Settings.punishAllow = new HashSet<>(v));
        b.pop();

        b.comment("Structure overlap guard (cancels structures whose pieces really touch).").push("structureGuard");
        bool(b, "enabled", Settings.structureGuard, "Turn the guard on", v -> Settings.structureGuard = v);
        num(b, "margin", Settings.structureGuardMargin, 0, 64, "Blocks of clearance around the pieces of a structure", v -> Settings.structureGuardMargin = v);
        num(b, "protect", Settings.structureGuardProtect, 0, 1000, "A kind with fewer than this many kept in a dimension is never cancelled for touching a more common one", v -> Settings.structureGuardProtect = v);
        num(b, "reach", Settings.structureGuardReach, 0, 2000, "A landmark due within this many blocks of a new structure is worked out ahead of time", v -> Settings.structureGuardReach = v);
        num(b, "landmarkArea", Settings.structureGuardLandmarkArea, 150, 1_000_000, "A kind with one placement point per this many chunks squared or more counts as a landmark", v -> Settings.structureGuardLandmarkArea = v);
        list(b, "landmarks", new ArrayList<>(Settings.structureGuardLandmarks), "Kinds that always count as landmarks (* is a wildcard)", v -> Settings.structureGuardLandmarks = new ArrayList<>(v));
        list(b, "common", new ArrayList<>(Settings.structureGuardCommon), "Kinds that always count as common", v -> Settings.structureGuardCommon = new ArrayList<>(v));
        b.pop();

        b.comment("Start-up checks and memory.").push("diagnostics");
        bool(b, "optimizationCheck", Settings.optimizationCheck, "Look at the installed performance mods for conflicts at start-up", v -> Settings.optimizationCheck = v);
        bool(b, "memoryWatch", Settings.memoryWatch, "Take a memory census when memory stays high", v -> Settings.memoryWatch = v);
        num(b, "memoryWatchPercent", Settings.memoryWatchPercent, 50, 98, "Percent of the memory limit still in use after a garbage collection at which the census is taken", v -> Settings.memoryWatchPercent = v);
        bool(b, "memoryWatchAfterLeaving", Settings.memoryWatchAfterLeaving, "Also take a census after leaving a world (client)", v -> Settings.memoryWatchAfterLeaving = v);
        b.pop();

        spec = b.build();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, spec, "deutschquest/settings.toml");
    }

    /** Copies every value of the file into {@link Settings}, then keeps the old settings.json out of the way (its values are in the new file now). */
    public static void sync() {
        for (Runnable r : SYNC) {
            r.run();
        }
        Settings.waystoneQuestions = false; // waystones teleport normally; the question feature is retired
        Settings.llmEnabled = !"OFF".equals(Settings.llmBackend);
        Settings.minigameMinMinutes = Math.max(1, Settings.minigameMinMinutes);
        Settings.minigameMaxMinutes = Math.max(Settings.minigameMinMinutes, Settings.minigameMaxMinutes);
        Path old = Settings.legacyFile();
        if (Files.exists(old)) {
            try {
                Files.move(old, old.resolveSibling("settings.json.imported"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                DeutschQuest.LOGGER.info("The old settings.json was imported into settings.toml and renamed to settings.json.imported");
            } catch (java.io.IOException e) {
                DeutschQuest.LOGGER.warn("Could not rename the old settings.json: {}", e.toString());
            }
        }
    }

    public static final class Events {
        @SubscribeEvent
        public void onLoad(ModConfigEvent.Loading e) {
            if (e.getConfig().getSpec() == spec) {
                sync();
            }
        }

        @SubscribeEvent
        public void onReload(ModConfigEvent.Reloading e) {
            if (e.getConfig().getSpec() == spec) {
                sync();
                LlmService.shutdown(); // rebuilt with the new backend on the next use
            }
        }
    }

    private static ForgeConfigSpec.BooleanValue bool(ForgeConfigSpec.Builder b, String path, boolean def, String comment, Consumer<Boolean> set) {
        ForgeConfigSpec.BooleanValue v = b.comment(comment).define(path, def);
        SYNC.add(() -> set.accept(v.get()));
        return v;
    }

    private static void num(ForgeConfigSpec.Builder b, String path, int def, int min, int max, String comment, Consumer<Integer> set) {
        ForgeConfigSpec.IntValue v = b.comment(comment).defineInRange(path, Math.max(min, Math.min(max, def)), min, max);
        SYNC.add(() -> set.accept(v.get()));
    }

    private static void dbl(ForgeConfigSpec.Builder b, String path, double def, double min, double max, String comment, Consumer<Double> set) {
        ForgeConfigSpec.DoubleValue v = b.comment(comment).defineInRange(path, Math.max(min, Math.min(max, def)), min, max);
        SYNC.add(() -> set.accept(v.get()));
    }

    /** Picks the language-model backend from the in-game menu and writes it to settings.toml. */
    public static void setBackend(String backend) {
        Settings.llmBackend = backend;
        Settings.llmEnabled = !"OFF".equals(backend);
        LlmService.shutdown();
        try {
            if (backendValue != null) {
                backendValue.set(backend);
                backendValue.save();
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not save llm.backend to settings.toml: {}", e.toString());
        }
    }

    private static ForgeConfigSpec.ConfigValue<String> str(ForgeConfigSpec.Builder b, String path, String def, String comment, List<String> allowed, Consumer<String> set) {
        ForgeConfigSpec.ConfigValue<String> v = allowed == null
                ? b.comment(comment).define(path, def)
                : b.comment(comment + " (" + String.join(", ", allowed) + ")").define(path, def, o -> o instanceof String s && allowed.contains(s.toUpperCase(java.util.Locale.ROOT)) || o instanceof String s2 && allowed.contains(s2));
        SYNC.add(() -> {
            String s = v.get();
            set.accept(allowed != null && !allowed.contains(s) ? allowed.stream().filter(a -> a.equalsIgnoreCase(s)).findFirst().orElse(def) : s);
        });
            return v;
    }

    private static void list(ForgeConfigSpec.Builder b, String path, List<String> def, String comment, Consumer<List<String>> set) {
        ForgeConfigSpec.ConfigValue<List<? extends String>> v = b.comment(comment).defineListAllowEmpty(path, def, o -> o instanceof String);
        SYNC.add(() -> set.accept(new ArrayList<>(v.get())));
    }
}
