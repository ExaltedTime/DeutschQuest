package dev.deutschquest.client;

import dev.deutschquest.DeutschQuest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The player's coins in the top right corner of the screen (below the status effect icons, if there are any). */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class CoinsHud {
    /** The figure the server sent last; -1 until it has (and in worlds without the camp). */
    static volatile int coins = -1;

    private CoinsHud() {}

    /** The top of the free space in the top right corner: below the status effect icons, if there are any. */
    static int belowY(Minecraft mc) {
        int y = 4;
        boolean good = false;
        boolean bad = false;
        for (MobEffectInstance m : mc.player.getActiveEffects()) {
            if (m.isVisible()) {
                if (m.getEffect().isBeneficial()) {
                    good = true;
                } else {
                    bad = true;
                }
            }
        }
        return y + (bad ? 54 : good ? 28 : 0);
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post e) {
        if (coins < 0 || e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) {
            return;
        }
        int y = belowY(mc);
        GuiGraphics g = e.getGuiGraphics();
        String text = Integer.toString(coins);
        int w = mc.font.width(text);
        int right = e.getWindow().getGuiScaledWidth() - 6;
        g.fill(right - w - 24, y - 2, right + 2, y + 16, 0x80000000);
        g.renderItem(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("deutschquest", "coin"))), right - w - 22, y - 1);
        g.drawString(mc.font, text, right - w, y + 4, 0xFFFFD75E, true);
    }
}
