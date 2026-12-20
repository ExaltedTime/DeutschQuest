package dev.deutschquest.client;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Toggle;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The world-creation screen's own checkbox for the game of DeutschQuest. It writes the game rule {@code deutschquestEnabled} of the new world (the same rule is also
 * in More > Game Rules, and {@code /gamerule} changes it later).
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class WorldToggle {
    private WorldToggle() {}

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof CreateWorldScreen screen)) {
            return;
        }
        boolean on = screen.getUiState().getGameRules().getBoolean(Toggle.KEY);
        int w = 214;
        e.addListener(new Checkbox(screen.width / 2 - 155, screen.height - 54, w, 20, Component.translatable("deutschquest.world.enabled"), on) {
            @Override
            public void onPress() {
                super.onPress();
                screen.getUiState().getGameRules().getRule(Toggle.KEY).set(selected(), null);
            }
        });
    }
}
