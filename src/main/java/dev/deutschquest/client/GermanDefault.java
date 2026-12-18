package dev.deutschquest.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Platform;
import dev.deutschquest.Settings;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * German is the language of the pack: the first time the game reaches a screen, the language is switched to German (once; a player who picks another language later
 * keeps it). A marker file in the config folder remembers that it was done.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class GermanDefault {
    private static boolean checked;

    private GermanDefault() {}

    @SubscribeEvent
    public static void switchToGerman(TickEvent.ClientTickEvent e) {
        if (checked || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.level != null) {
            return; // wait for the title screen
        }
        checked = true;
        if (!Settings.defaultGerman) {
            return;
        }
        Path marker = Platform.configDir().resolve("deutschquest").resolve("german-default.done");
        if (Files.exists(marker)) {
            return;
        }
        try {
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, "The game language was set to German once. Change it in Options > Language; this file stops it from happening again.\n");
        } catch (IOException ex) {
            DeutschQuest.LOGGER.warn("[lang] could not write the marker: {}", ex.toString());
            return;
        }
        if ("de_de".equals(mc.options.languageCode)) {
            return;
        }
        mc.options.languageCode = "de_de";
        mc.options.save();
        mc.getLanguageManager().setSelected("de_de");
        mc.reloadResourcePacks();
        DeutschQuest.LOGGER.info("[lang] the game language is now German");
    }
}
