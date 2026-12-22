package dev.deutschquest;

/**
 * Tunable rules. They live in config/deutschquest/settings.toml (see {@link DqConfig}), which the Configured mod edits in game; this class only holds the current values.
 */
public final class Settings {
    /**
     * Cancels a structure only when its real pieces would touch another structure's (see worldgen.StructureGuard). The rarer kind wins.
     * Off automatically when "No Structure Overlap" is installed (which it replaces).
     */
    public static boolean structureGuard = true;
    /** Mowzie's Mobs: a boulder thrown with the Earthrend Gauntlet flies until it hits something instead of exploding after three seconds. */
    public static boolean mowzieGauntletFix = true;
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
            "minecraft:fortress", "minecraft:bastion_remnant", "minecraft:end_city", "minecraft:trail_ruins", "cataclysm:*"));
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

    /** The enchantment catalogue in the research building shows every enchantment with name and description from the start. Off by default: only what was researched is readable (test mode shows everything). */
    public static boolean enchantBrowserAll = false;
    /** Test mode: no costs and no losses, every mission can be chosen. Not a setting: it is on only in a world that was created in creative mode (see rogue.TestMode) and is set when the server starts. */
    public static boolean testMode = false;
    /** Client: DeutschQuest's own main menu instead of the vanilla title screen. */
    public static boolean customTitleScreen = true;
    /** Client: the look of DeutschQuest's main menu: "dusk" (the camp at dusk), "grimoire" (an open book) or "classic". */
    public static String titleStyle = "dusk";
    /** Client: strength of the enchanted books' glint, in percent of the game's own (8.4.0 used 28, which was too faint). */
    public static int bookGlint = 55;
    /** Client: draw the game's own loading screens (world, terrain, dimension change) in the mod's look. */
    public static boolean customLoading = true;
    /** Client: answer the game's "Experimental settings" question for a world with yes, without showing it. */
    public static boolean skipExperimentalWarning = true;
    /** Client: a mod with several creative tabs gets one tab, the others become subtabs in a strip at the left. */
    public static boolean compactCreativeTabs = true;
    /** Client: the first time the game starts, the language is switched to German (once). */
    public static boolean defaultGerman = true;
    /** The key recipes of the storage mods (Tom's Storage terminals, Sophisticated Storage tier and stack upgrades) are removed, so the camp's progression cannot be bypassed. */
    public static boolean lockStorageRecipes = true;

    /** Where the bestiary button goes on the inventory screen: "auto" (against the inventory panel, clear of other widgets), "corner" (top left of the screen, beside the FTB sidebar) or "hidden" (the K key still opens it). */
    public static String notebookButton = "auto";

    private Settings() {}
}
