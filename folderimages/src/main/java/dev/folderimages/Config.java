package dev.folderimages;

import java.util.List;

import net.minecraftforge.common.ForgeConfigSpec;

/** The two settings, in {@code config/folderimages-client.toml} (the Configured mod shows them in game). */
final class Config {
    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.ConfigValue<String> FOLDER;
    private static final ForgeConfigSpec.ConfigValue<String> FIT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        FOLDER = b.comment("A folder with pictures (png, jpg, bmp). The file names do not matter: any picture can show on any place (the start-up overlay, not the Forge screen while mods load;",
                "the main menu; the other menus outside a world; the screens that load or leave a world). Every visit of a place picks again. Empty = off. A relative path starts at the game folder.")
                .define("imageFolder", "");
        FIT = b.comment("How a picture fills the screen. COVER = fill and crop the overflow from the middle, CONTAIN = show the whole picture with black bars, STRETCH = fill and distort.")
                .defineInList("imageFit", "COVER", List.of("COVER", "CONTAIN", "STRETCH"));
        SPEC = b.build();
    }

    private Config() {}

    /** The folder, or "" while the file is not loaded yet. */
    static String folder() {
        try {
            return FOLDER.get();
        } catch (IllegalStateException e) {
            return "";
        }
    }

    static String fit() {
        try {
            return FIT.get();
        } catch (IllegalStateException e) {
            return "COVER";
        }
    }
}
