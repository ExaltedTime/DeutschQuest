package dev.deutschquest.client;

import dev.deutschquest.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The screen that covers the game while the mod is still setting things up (the camp is checked, other mods' handbooks are taken out of the inventory, the welcome menu
 * is prepared): the world keeps running behind it, but nothing can be clicked. It closes when the server says it is done, and by itself if the server goes quiet.
 */
final class LoadingScreen extends Screen {
    /** Without news from the server for this long (milliseconds) the screen gives up, so nobody is ever stuck behind it. */
    private static final long SILENCE_MS = 20_000L;
    private static final int GOLD = 0xFFD9A441;

    private String text;
    private float shown;
    private int target;
    private long lastNews = System.currentTimeMillis();
    private final long since = System.currentTimeMillis();

    LoadingScreen(String text, int percent) {
        super(Component.literal("DeutschQuest"));
        this.text = text;
        this.target = Mth.clamp(percent, 0, 100);
    }

    /** Called for every packet: shows the screen, or updates it, or closes it. */
    static void news(Net.Loading m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.percent() < 0) {
            if (mc.screen instanceof LoadingScreen) {
                mc.setScreen(null);
            }
            return;
        }
        if (mc.screen instanceof LoadingScreen s) {
            s.text = m.text();
            s.target = Mth.clamp(m.percent(), 0, 100);
            s.lastNews = System.currentTimeMillis();
        } else if (mc.level != null) {
            mc.setScreen(new LoadingScreen(m.text(), m.percent()));
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false; // the server keeps ticking: it is the server that is doing the work
    }

    @Override
    public void tick() {
        if (System.currentTimeMillis() - lastNews > SILENCE_MS) {
            this.minecraft.setScreen(null);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (!ImageSlots.draw(g, ImageSlots.LOADING, 1f)) {
            g.fill(0, 0, this.width, this.height, 0xFF0B0A12);
        }
        g.fillGradient(0, 0, this.width, this.height, 0xAA050510, 0xEE050510);
        shown += (target - shown) * 0.12f;
        int cx = this.width / 2;
        int cy = this.height / 2;
        g.drawCenteredString(this.font, Component.literal("DEUTSCHQUEST"), cx, cy - 34, GOLD);
        g.drawCenteredString(this.font, Component.literal(text), cx, cy - 14, 0xFFFFFFFF);
        int w = Math.min(200, this.width - 40);
        int x0 = cx - w / 2;
        g.fill(x0 - 1, cy + 2, x0 + w + 1, cy + 10, 0xFF3A3A44);
        g.fill(x0, cy + 3, x0 + w, cy + 9, 0xFF14141C);
        g.fill(x0, cy + 3, x0 + (int) (w * shown / 100f), cy + 9, GOLD);
        int dots = (int) ((System.currentTimeMillis() - since) / 400 % 4);
        g.drawCenteredString(this.font, Component.literal(".".repeat(dots)), cx, cy + 16, 0xFF888899);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return true; // nothing reaches the game while it is up
    }
}
