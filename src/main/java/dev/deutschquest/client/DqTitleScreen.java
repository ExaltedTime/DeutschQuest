package dev.deutschquest.client;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * DeutschQuest's main menu: the game's panorama under a dark veil, the name big and gold, a column of flat buttons in the style of the camp's menus, a way straight back
 * into the last world, and a tip. It is a TitleScreen (so other mods keep working with it) that draws everything itself.
 */
public final class DqTitleScreen extends TitleScreen {
    private static final int GOLD = 0xFFE0B040;
    private static final String[] TIPS = {
            "Kehre immer über den Rückholstein zurück: Erst dort ist die Beute sicher.",
            "Nur was im Ausrüstungsraum liegt, geht auf die Expedition mit. Was du heil heimbringst, liegt dort wieder bereit.",
            "Eine Akte am Lesepult verrät dir vorher, wer dich erwartet. Nötig ist sie nicht.",
            "Mit J öffnest du das Journal: was du gerade tust, was dem Lager fehlt und was bisher geschah.",
            "Die Karte am Kartentisch zeigt, wie die Spuren zusammenhängen: Gestrichelte Linien führen von einer zur nächsten.",
            "Verkauf beim Händler, was du nicht brauchst, und kauf, was fehlt.",
            "In der Lagerhalle liegt alles, was du sammelst. Neue Fässer stellst du einfach dazu.",
            "Erforsche eine Verzauberung am Forschungstisch, dann kannst du ihren Namen lesen."
    };

    private final PanoramaRenderer panorama = new PanoramaRenderer(CUBE_MAP);
    private final String tip = TIPS[new Random().nextInt(TIPS.length)];
    private CompletableFuture<List<LevelSummary>> worlds;
    private volatile LevelSummary last;
    private Flat continueButton;

    public DqTitleScreen() {
        super(false);
    }

    // layout, worked out for the size of the window in layout()
    private int top;
    private int buttonsY;
    private int tipY;
    private float scale = 4f;
    private boolean compact;
    private int mainH = 26;
    private int rowH = 22;
    private int step = 26;
    private int mainStep = 30;
    private List<FormattedCharSequence> tipLines = List.of();

    /**
     * Fits title, buttons, tip and footer into the window: the tip is left out when there is no room for it, the title gets smaller in a small window,
     * and what is left over is spread above the title and between the parts (an earlier version put the tip on top of the last button at gui scale 3 and 4).
     */
    private void layout() {
        int tw = Math.min(this.width - 40, 340);
        List<FormattedCharSequence> lines = this.font.split(Component.literal(tip), tw);
        scale = this.width < 420 || this.height < 250 ? 2.5f : 4f;
        int head = (int) (9 * scale) + 4 + 1 + 6 + 10; // title, rule, gap, subtitle
        int footer = 16;
        int tipH = lines.size() * 10 + 6;
        int roomy = head + 10 + 130 + footer; // regular buttons
        compact = this.height < roomy;
        mainH = compact ? 22 : 26;
        rowH = compact ? 20 : 22;
        step = compact ? 22 : 26;
        mainStep = compact ? 24 : 30;
        int buttons = mainStep + step * 3 + rowH;
        boolean showTip = this.height - (head + 10 + buttons + footer + tipH) >= 6;
        int free = this.height - (head + 10 + buttons + footer + (showTip ? tipH : 0));
        top = Math.max(2, Math.min(free / 3, 44));
        buttonsY = top + head + 10;
        tipLines = showTip ? lines : List.of();
        tipY = this.height - footer - tipH + 3;
    }

    @Override
    protected void init() {
        Minecraft mc = this.minecraft;
        int bw = 220;
        int x = this.width / 2 - bw / 2;
        layout();
        int y = buttonsY;
        continueButton = addRenderableWidget(new Flat(x, y, bw, mainH, Component.literal("Neue Welt"), b -> continueOrNew(), true));
        y += mainStep;
        addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Einzelspieler"), b -> mc.setScreen(new SelectWorldScreen(this)), false));
        y += step;
        addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Mehrspieler"), b -> mc.setScreen(mc.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)), false));
        y += step;
        addRenderableWidget(new Flat(x, y, bw / 2 - 2, rowH, Component.literal("Optionen"), b -> mc.setScreen(new OptionsScreen(this, mc.options)), false));
        addRenderableWidget(new Flat(x + bw / 2 + 2, y, bw / 2 - 2, rowH, Component.literal("Mods"), b -> mc.setScreen(new net.minecraftforge.client.gui.ModListScreen(this)), false));
        y += step;
        addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Beenden"), b -> mc.stop(), false));
        if (worlds == null) {
            try {
                var src = mc.getLevelSource();
                worlds = src.loadLevelSummaries(src.findLevelCandidates());
                worlds.thenAccept(list -> {
                    if (!list.isEmpty()) {
                        last = list.get(0); // the list is sorted by the time of the last game, newest first
                    }
                }).exceptionally(t -> null);
            } catch (Exception e) {
                DeutschQuest.LOGGER.debug("worlds not listed for the title screen: {}", e.toString());
            }
        }
    }

    /** A world that opens at one click: not locked, not from a newer version, no question to ask first. */
    private static boolean playable(LevelSummary s) {
        return s != null && !s.isDisabled() && !s.isLocked() && !s.askToOpenWorld() && !s.requiresManualConversion() && s.isCompatible();
    }

    private void continueOrNew() {
        LevelSummary s = last;
        Minecraft mc = this.minecraft;
        if (playable(s)) {
            mc.createWorldOpenFlows().loadLevel(this, s.getLevelId());
        } else {
            mc.setScreen(new SelectWorldScreen(this));
        }
    }

    @Override
    public void tick() {
        super.tick();
        LevelSummary s = last;
        if (continueButton != null) {
            if (playable(s)) {
                continueButton.setMessage(Component.literal("Weiterspielen").append(Component.literal("  ·  " + s.getLevelName()).withStyle(net.minecraft.ChatFormatting.GRAY)));
            } else {
                continueButton.setMessage(Component.literal(worlds != null && !worlds.isDone() ? "…" : "Neue Welt"));
            }
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (!Pictures.draw(g, Pictures.TITLE, 1f)) {
            panorama.render(pt, 1.0f);
        }
        g.fillGradient(0, 0, this.width, this.height, 0x88050510, 0xDD050510);
        int cx = this.width / 2;
        long ms = net.minecraft.Util.getMillis();
        // a warm glow behind the name that breathes, and embers rising through the whole screen
        int glowA = (int) (34 + 14 * Math.sin(ms / 1400.0));
        int gy0 = Math.max(0, top - 14);
        int gy1 = top + (int) (9 * scale) + 40;
        g.fillGradient(0, gy0, this.width, (gy0 + gy1) / 2, 0x00E0A030, (glowA << 24) | 0xE0A030);
        g.fillGradient(0, (gy0 + gy1) / 2, this.width, gy1, (glowA << 24) | 0xE0A030, 0x00E0A030);
        for (int i = 0; i < 38; i++) {
            float seed = i * 12.9898f;
            float fx = frac((float) Math.sin(seed) * 43758.547f);
            float sp = 0.012f + 0.028f * frac((float) Math.sin(seed * 1.7f) * 9137.1f);
            float y = this.height + 10 - ((ms * sp + fx * this.height * 3f) % (this.height + 20f));
            float x = fx * this.width + (float) Math.sin(ms / 900.0 + seed) * 9f;
            int a = (int) Math.max(0, Math.min(190, 210 * (1f - Math.abs(y / this.height - 0.55f) * 1.5f)));
            int sz = i % 5 == 0 ? 3 : 2;
            g.fill((int) x, (int) y, (int) x + sz, (int) y + sz, (a << 24) | (i % 3 == 0 ? 0xFFD060 : 0xE08030));
        }
        // the name
        String a = "Deutsch";
        String b = "Quest";
        int wa = this.font.width(a);
        int wb = this.font.width(b);
        float total = (wa + wb) * scale;
        g.pose().pushPose();
        g.pose().translate(cx - total / 2f, top, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawString(this.font, a, 0, 0, GOLD, true);
        g.drawString(this.font, b, wa, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        // a band of light passing over the name every few seconds
        float sweep = (ms % 6500L) / 6500f;
        int shineX = (int) (cx - total / 2f - 30 + (total + 60) * sweep);
        g.enableScissor((int) (cx - total / 2f), top, (int) (cx + total / 2f), top + (int) (9 * scale));
        g.fillGradient(shineX, top, shineX + 10, top + (int) (9 * scale), 0x00FFFFFF, 0x55FFFFFF);
        g.fillGradient(shineX + 10, top, shineX + 20, top + (int) (9 * scale), 0x55FFFFFF, 0x00FFFFFF);
        g.disableScissor();
        // the compass that always points home, and the book of research, on either side
        int iy = top + (int) (9 * scale) / 2 - 8;
        float bob = (float) Math.sin(ms / 700.0) * 2f;
        g.pose().pushPose();
        g.pose().translate(cx - total / 2f - 44, iy + bob, 0);
        g.pose().scale(2f, 2f, 1f);
        g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS), 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(cx + total / 2f + 12, iy - bob, 0);
        g.pose().scale(2f, 2f, 1f);
        g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK), 0, 0);
        g.pose().popPose();
        int ruleY = top + (int) (9 * scale) + 4;
        g.fillGradient(cx - 120, ruleY, cx, ruleY + 1, 0x00E0B040, GOLD);
        g.fillGradient(cx, ruleY, cx + 120, ruleY + 1, GOLD, 0x00E0B040);
        g.fill(cx - 2, ruleY - 1, cx + 2, ruleY + 3, GOLD);
        Component sub = Component.literal("Expeditionen überleben. Verzauberungen erforschen.").withStyle(net.minecraft.ChatFormatting.GRAY);
        g.drawCenteredString(this.font, sub, cx, ruleY + 6, 0xFFAAAAAA);
        for (var r : this.renderables) {
            r.render(g, mx, my, pt);
        }
        // a tip, the version
        int ty = tipY;
        for (FormattedCharSequence l : tipLines) {
            g.drawCenteredString(this.font, l, cx, ty, 0xFF9A9AA8);
            ty += 10;
        }
        String ver = ModList.get().getModContainerById(DeutschQuest.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
        g.drawString(this.font, "DeutschQuest " + ver, 4, this.height - 11, 0xFF6C6C7C, false);
        String mcv = "Minecraft 1.20.1 · Forge";
        g.drawString(this.font, mcv, this.width - this.font.width(mcv) - 4, this.height - 11, 0xFF6C6C7C, false);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    /** A flat dark button with a gold edge when it is hovered (or the main one). */
    private static final class Flat extends Button {
        private final boolean main;

        Flat(int x, int y, int w, int h, Component label, OnPress press, boolean main) {
            super(x, y, w, h, label, press, DEFAULT_NARRATION);
            this.main = main;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hot = isHoveredOrFocused() && this.active;
            int bg = hot ? 0xF02A2A3C : 0xF0181824;
            int edge = hot ? GOLD : main ? 0xFF9A7A28 : 0xFF3C3C4E;
            g.fill(getX(), getY(), getX() + width, getY() + height, edge);
            g.fillGradient(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, bg, hot ? 0xF03A3040 : 0xF00E0E18);
            if (hot) {
                g.fill(getX() + 1, getY() + 1, getX() + 4, getY() + height - 1, GOLD);
            }
            if (main) {
                g.fill(getX() + 1, getY() + height - 3, getX() + width - 1, getY() + height - 1, 0x66E0B040);
            }
            int color = !this.active ? 0xFF7A7A86 : hot || main ? 0xFFFFE9A8 : 0xFFE6E6EE;
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, color);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }

    /** Puts this screen in the place of the vanilla title screen (and only of that one: other mods' subclasses are left alone). */
    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Hook {
        private Hook() {}

        @SubscribeEvent
        public static void replaceTitleScreen(ScreenEvent.Opening e) {
            if (Settings.customTitleScreen && e.getNewScreen() != null && e.getNewScreen().getClass() == TitleScreen.class) {
                e.setNewScreen(new DqTitleScreen());
            }
        }
    }
}
