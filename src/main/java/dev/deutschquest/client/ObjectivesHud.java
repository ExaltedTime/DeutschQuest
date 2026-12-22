package dev.deutschquest.client;

import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The jobs of the expedition you are on, as a small panel in the top right corner (below the coins): done, open, failed, optional ones marked, and "Zum Rückholstein"
 * lit once the way home is open. The server sends the list about once a second when it changes; the key (O by default) hides or shows it, and it only shows in an
 * expedition's dimension.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class ObjectivesHud {
    private static volatile Net.Hud data;
    /** The player's own switch (the O key). */
    static boolean visible = true;

    private ObjectivesHud() {}

    static void news(Net.Hud h) {
        data = h.lines().isEmpty() ? null : h;
    }

    /** Only in an expedition's dimension of this mod (not the camp, not the world's own dimensions). */
    private static boolean inExpedition(Minecraft mc) {
        if (mc.level == null) {
            return false;
        }
        var key = mc.level.dimension().location();
        return key.getNamespace().equals(DeutschQuest.MOD_ID) && !key.getPath().equals("camp");
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post e) {
        Net.Hud h = data;
        if (h == null || !visible || e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug || !inExpedition(mc)) {
            return;
        }
        Font font = mc.font;
        GuiGraphics g = e.getGuiGraphics();
        int screenW = e.getWindow().getGuiScaledWidth();
        int maxW = Math.max(120, Math.min(210, screenW / 3));
        int right = screenW - 6;
        int y = CoinsHud.belowY(mc) + (CoinsHud.coins >= 0 ? 22 : 0);
        // wrap every line first, to know the height
        int textW = maxW - 18;
        int total = 14;
        List<List<FormattedCharSequence>> wrapped = new java.util.ArrayList<>();
        for (Net.HudLine l : h.lines()) {
            String text = l.text() + (l.count() > 1 && l.state() != 1 ? "  " + l.progress() + "/" + l.count() : "");
            var lines = font.split(Component.literal(text), textW - (l.optional() ? 0 : 0));
            wrapped.add(lines);
            total += lines.size() * 10 + 2;
        }
        g.fill(right - maxW, y, right + 2, y + total + 4, 0x90000000);
        g.fill(right - maxW, y, right - maxW + 2, y + total + 4, 0xFFD9A441);
        g.drawString(font, h.title(), right - maxW + 8, y + 4, 0xFFD9A441, true);
        int yy = y + 16;
        for (int i = 0; i < h.lines().size(); i++) {
            Net.HudLine l = h.lines().get(i);
            int color;
            String mark;
            switch (l.state()) {
                case 1 -> {
                    color = 0xFF6FD66F;
                    mark = "✔";
                }
                case 2 -> {
                    color = 0xFFE05A5A;
                    mark = "✘";
                }
                case 3 -> {
                    color = 0xFF7CE8FF;
                    mark = "➜";
                }
                default -> {
                    color = l.optional() ? 0xFFB8B8C8 : 0xFFFFFFFF;
                    mark = l.optional() ? "◇" : "○";
                }
            }
            g.drawString(font, mark, right - maxW + 8, yy, color, true);
            for (FormattedCharSequence seq : wrapped.get(i)) {
                g.drawString(font, seq, right - maxW + 18, yy, color, true);
                yy += 10;
            }
            yy += 2;
        }
        if (h.lines().stream().anyMatch(Net.HudLine::optional)) {
            // nothing more: the diamond marks the optional jobs
        }
    }
}
