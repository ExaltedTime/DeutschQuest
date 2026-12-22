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
        } else if (mc.level != null && !(mc.screen instanceof IntroScreen)) { // the film covers everything already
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
        shown += (target - shown) * 0.12f;
        LoadingLook.draw(g, this.font, this.width, this.height, text, shown, System.currentTimeMillis() - since);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return true; // nothing reaches the game while it is up
    }
}
