package dev.folderimages;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Folder Images: shows pictures from a folder the player chooses (png, jpg, bmp) on the start-up overlay, the main menu, the other menus outside a world and the
 * screens that load or leave a world. Client only: a server without it, and a server that has it, both work with every client.
 */
@Mod(FolderImages.MOD_ID)
public final class FolderImages {
    public static final String MOD_ID = "folderimages";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FolderImages() {
        // nothing is needed from the server, and a server does not need this mod from the client
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY, (remote, isServer) -> true));
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
    }
}
