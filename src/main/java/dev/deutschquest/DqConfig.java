package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * The settings as a Forge config file (config/deutschquest/settings.toml), so the Configured mod can show and edit them in game.
 * {@link Settings} keeps the current values as plain fields; this class defines each entry (the defaults come from those fields) and copies the file's values over them whenever the file is loaded or changed.
 */
public final class DqConfig {
    private static final List<Runnable> SYNC = new ArrayList<>();
    private static ForgeConfigSpec spec;

    private DqConfig() {}

    /** Builds the spec and registers it. Call once from the mod constructor. */
    public static void register() {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("The roguelite layer (camp, expeditions, research).").push("rogue");
        bool(b, "retireQuestBook", Settings.rogueRetireQuestBook, "Move the old FTB quest chapters of the learning layer to the backup folder (once)", v -> Settings.rogueRetireQuestBook = v);
        bool(b, "enchantBrowserAll", Settings.enchantBrowserAll, "The enchantment catalogue in the research building shows every enchantment with its name and description from the start. Off = only what was researched is readable", v -> Settings.enchantBrowserAll = v);
        str(b, "imageFolder", Settings.imageFolder, "Client: a folder with pictures (png, jpg, bmp). The file names do not matter: any picture can show on the loading overlay (not the Forge screen while mods load), the main menu, the other menus outside a world and the screens that load or leave a world. Each of those places picks one at random. Empty = off. A relative path starts at the game folder", null, v -> Settings.imageFolder = v);
        str(b, "imageFit", Settings.imageFit, "Client: how a picture fills the screen. COVER = fill and crop the overflow from the middle, CONTAIN = show the whole picture with black bars, STRETCH = fill and distort", List.of("COVER", "CONTAIN", "STRETCH"), v -> Settings.imageFit = v);
        bool(b, "defaultGerman", Settings.defaultGerman, "Client: switch the game language to German the first time the game starts (once; later changes in Options stay)", v -> Settings.defaultGerman = v);
        bool(b, "customTitleScreen", Settings.customTitleScreen, "Client: show DeutschQuest's own main menu instead of the vanilla title screen", v -> Settings.customTitleScreen = v);
        bool(b, "lockStorageRecipes", Settings.lockStorageRecipes, "Remove the crafting recipes of Tom's Storage terminals and of Sophisticated Storage tier and stack upgrades; the camp hands them out as it grows (needs a restart or /reload)", v -> Settings.lockStorageRecipes = v);
        b.pop();

        b.comment("The bestiary.").push("bestiary");
        str(b, "notebookButton", Settings.notebookButton, "Where the bestiary button goes on the inventory screen: auto, corner or hidden (the K key always opens it)", List.of("auto", "corner", "hidden"), v -> Settings.notebookButton = v);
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

    /** Copies every value of the file into {@link Settings}. */
    public static void sync() {
        for (Runnable r : SYNC) {
            r.run();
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
