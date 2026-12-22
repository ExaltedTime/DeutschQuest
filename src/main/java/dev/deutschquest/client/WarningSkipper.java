package dev.deutschquest.client;

import java.lang.reflect.Field;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The "Experimental settings" question that the game asks when a world is created (and when one is opened that uses something the game counts as experimental, which modded
 * data packs and dimensions can cause): it is answered "yes" at once and never shown. The question is the game's own ConfirmScreen whose title is one of the
 * {@code selectWorld.warning.*} texts; its answer function is found by type, not by name. If anything about that fails the screen is simply shown as usual.
 * {@code [rogue] skipExperimentalWarning = false} turns this off.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class WarningSkipper {
    private WarningSkipper() {}

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening e) {
        if (!Settings.skipExperimentalWarning || !(e.getNewScreen() instanceof ConfirmScreen cs)) {
            return;
        }
        if (!(cs.getTitle().getContents() instanceof TranslatableContents t) || !t.getKey().startsWith("selectWorld.warning.")) {
            return;
        }
        try {
            for (Field f : ConfirmScreen.class.getDeclaredFields()) {
                if (BooleanConsumer.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    BooleanConsumer answer = (BooleanConsumer) f.get(cs);
                    e.setCanceled(true);
                    DeutschQuest.LOGGER.info("[client] the world warning '{}' was answered with yes", t.getKey());
                    answer.accept(true);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            DeutschQuest.LOGGER.warn("[client] the world warning could not be skipped ({})", ex.toString());
        }
    }
}
