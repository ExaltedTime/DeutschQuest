package dev.deutschquest;

import java.nio.file.Path;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

/** The few loader-specific lookups (mod list, config folder). */
public final class Platform {
    private Platform() {}

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static boolean isModLoaded(String id) {
        return ModList.get() != null ? ModList.get().isLoaded(id) : net.minecraftforge.fml.loading.LoadingModList.get().getModFileById(id) != null;
    }

    public static String modName(String id) {
        if (ModList.get() == null) {
            return id;
        }
        return ModList.get().getModContainerById(id).map(c -> c.getModInfo().getDisplayName()).orElse(id);
    }
}
