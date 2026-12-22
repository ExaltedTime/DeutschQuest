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
import net.minecraft.util.Mth;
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
            "Je öfter du Spuren einer Art verfolgst, desto mehr weißt du vorher über Gegner und Gelände.",
            "Mit J öffnest du das Journal: was du gerade tust, was dem Lager fehlt und was bisher geschah.",
            "Die Karte am Kartentisch zeigt, wie die Spuren zusammenhängen: Eine Linie führt von einer zur nächsten.",
            "Verkauf beim Händler, was du nicht brauchst, und kauf, was fehlt.",
            "In der Lagerhalle liegt alles, was du sammelst. Neue Fässer stellst du einfach dazu.",
            "Erforsche eine Verzauberung am Forschungstisch, dann kannst du ihren Namen lesen."
    };

    private final PanoramaRenderer panorama = new PanoramaRenderer(CUBE_MAP);
    private final String tip = TIPS[new Random().nextInt(TIPS.length)];
    private CompletableFuture<List<LevelSummary>> worlds;
    private volatile LevelSummary last;
    private Flat continueButton;
    /** The look of the menu: "dusk" (the camp at dusk), "grimoire" (an open book) or "classic" (the first design). */
    private final String style = Settings.titleStyle == null ? "dusk" : Settings.titleStyle;
    private int colX;
    private int colW;
    private int bookX;
    private int bookY;
    private int bookW;
    private int bookH;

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
        if (!style.equals("classic")) {
            initStyled(mc);
        } else {
            int bw = 220;
            int x = this.width / 2 - bw / 2;
            layout();
            int y = buttonsY;
            continueButton = addRenderableWidget(new Flat(x, y, bw, mainH, Component.literal("Neue Welt"), b -> continueOrNew(), true, 0));
            y += mainStep;
            addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Einzelspieler"), b -> mc.setScreen(new SelectWorldScreen(this)), false, 0));
            y += step;
            addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Mehrspieler"), b -> mc.setScreen(mc.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)), false, 0));
            y += step;
            addRenderableWidget(new Flat(x, y, bw / 2 - 2, rowH, Component.literal("Optionen"), b -> mc.setScreen(new OptionsScreen(this, mc.options)), false, 0));
            addRenderableWidget(new Flat(x + bw / 2 + 2, y, bw / 2 - 2, rowH, Component.literal("Mods"), b -> mc.setScreen(new net.minecraftforge.client.gui.ModListScreen(this)), false, 0));
            y += step;
            addRenderableWidget(new Flat(x, y, bw, rowH, Component.literal("Beenden"), b -> mc.stop(), false, 0));
        }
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

    /** The buttons of the two newer menus: one column, six rows; the column's place depends on the style. */
    private void initStyled(Minecraft mc) {
        boolean book = style.equals("grimoire");
        int rows = 6;
        int rh;
        int x;
        int y;
        int w;
        if (book) {
            bookW = Math.min(this.width - 24, 460);
            bookH = Math.min(this.height - 40, 262);
            bookX = (this.width - bookW) / 2;
            bookY = Math.max(10, (this.height - bookH) / 2 - 6);
            rh = Mth.clamp((bookH - 78) / rows, 13, 22);
            w = bookW / 2 - 40;
            x = bookX + bookW / 2 + 22;
            y = bookY + 46 + Math.max(0, (bookH - 78 - rh * rows) / 2);
        } else {
            colW = Math.min(this.width < 520 ? 190 : 230, this.width - 32);
            colX = this.width < 470 ? (this.width - colW) / 2 : Math.max(22, this.width / 11);
            scale = this.width < 420 || this.height < 250 ? 2.2f : 3.2f;
            int head = (int) (9 * scale) + 4 + 1 + 6 + 20;
            rh = this.height < 240 ? 17 : 21;
            int total = head + 14 + rh * rows + 4 * rows;
            top = Math.max(6, (this.height - total) / 2 - 8);
            x = colX;
            y = top + head + 14;
            w = colW;
        }
        int look = book ? 1 : 2;
        int gap = book ? 0 : 4;
        String[] labels = {"Neue Welt", "Einzelspieler", "Mehrspieler", "Optionen", "Mods", "Beenden"};
        for (int i = 0; i < rows; i++) {
            final int n = i;
            Flat b = new Flat(x, y + i * (rh + gap), w, rh, Component.literal(labels[i]), bt -> pressed(n, mc), i == 0, look);
            b.number = i + 1;
            addRenderableWidget(b);
            if (i == 0) {
                continueButton = b;
            }
        }
    }

    private void pressed(int n, Minecraft mc) {
        switch (n) {
            case 0 -> continueOrNew();
            case 1 -> mc.setScreen(new SelectWorldScreen(this));
            case 2 -> mc.setScreen(mc.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this));
            case 3 -> mc.setScreen(new OptionsScreen(this, mc.options));
            case 4 -> mc.setScreen(new net.minecraftforge.client.gui.ModListScreen(this));
            default -> mc.stop();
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
        switch (style) {
            case "dusk" -> renderDusk(g, mx, my, pt);
            case "grimoire" -> renderBook(g, mx, my, pt);
            default -> renderClassic(g, mx, my, pt);
        }
    }

    private void renderClassic(GuiGraphics g, int mx, int my, float pt) {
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


    // ------------------------------------------------------------------ drawing helpers

    /** A filled circle, row by row. */
    private static void disc(GuiGraphics g, int cx, int cy, int r, int argb) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, argb);
        }
    }

    /** A soft glow: discs of falling opacity, one inside the other. */
    private static void glow(GuiGraphics g, int cx, int cy, int r, int rgb, int maxAlpha) {
        int steps = 8;
        for (int i = steps; i >= 1; i--) {
            int a = maxAlpha * (steps - i + 1) / (steps * 3);
            disc(g, cx, cy, r * i / steps, (a << 24) | rgb);
        }
    }

    /** The height of a ridge of hills at x: a few sines laid over each other. */
    private static int ridge(int x, int base, double a1, double f1, double a2, double f2, double ph) {
        return (int) (base + Math.sin(x * f1 + ph) * a1 + Math.sin(x * f2 + ph * 2.3) * a2);
    }

    // ------------------------------------------------------------------ dusk

    private void renderDusk(GuiGraphics g, int mx, int my, float pt) {
        long ms = net.minecraft.Util.getMillis();
        int w = this.width;
        int h = this.height;
        boolean picture = false; // this style paints its own scene (the picture folder is for the classic style)
        int horizon = (int) (h * 0.68);
        int panelEnd = Math.max(8, colX - 16) + Math.min(colW + 32, w - 16);
        if (!picture) {
            g.fillGradient(0, 0, w, (int) (h * 0.42), 0xFF070818, 0xFF1D1440);
            g.fillGradient(0, (int) (h * 0.42), w, horizon, 0xFF1D1440, 0xFFC4592B);
            // stars
            for (int i = 0; i < 80; i++) {
                float sx = frac((float) Math.sin(i * 7.31f) * 4375.5f) * w;
                float sy = frac((float) Math.sin(i * 3.17f) * 9731.1f) * h * 0.42f;
                int tw = (int) (110 + 90 * Math.sin(ms / (500.0 + i * 13) + i));
                g.fill((int) sx, (int) sy, (int) sx + 1, (int) sy + 1, (Math.max(30, tw) << 24) | 0xFFF2D0);
            }
            // the moon with its halo
            int mxn = Math.min(w - 20, Math.max((int) (w * 0.8), panelEnd + 40));
            int myn = (int) (h * 0.2);
            glow(g, mxn, myn, Math.max(18, h / 7), 0xFFE8B0, 90);
            disc(g, mxn, myn, Math.max(7, h / 24), 0xFFF4E6C8);
            disc(g, mxn - Math.max(2, h / 70), myn - 1, Math.max(6, h / 26), 0xFFEFD9AE);
            // far and near hills, black against the glow
            for (int x = 0; x < w; x++) {
                int y1 = ridge(x, horizon - 10, 14, 0.013, 6, 0.041, 1.0);
                g.fill(x, y1, x + 1, h, 0xFF2A1A3A);
            }
            for (int x = 0; x < w; x++) {
                int y2 = ridge(x, horizon + 12, 10, 0.021, 5, 0.057, 3.0);
                g.fill(x, y2, x + 1, h, 0xFF120C1E);
            }
        } else {
            g.fillGradient(0, 0, w, h, 0x66100820, 0xCC080410);
        }
        // the camp: a palisade, a watch tower with a lantern, two tents and the fire in front
        int campX = w < 330 ? (int) (w * 0.5) : Math.min(w - 90, Math.max((int) (w * 0.66), panelEnd + 80));
        int gy = horizon + 26;
        int ink = 0xFF0A0710;
        for (int i = -7; i <= 7; i++) { // the palisade
            int px = campX + i * 7;
            int ph = 16 + (Math.abs(i * 7919) % 5);
            g.fill(px, gy - ph, px + 4, gy, ink);
            g.fill(px + 1, gy - ph - 2, px + 3, gy - ph, ink);
        }
        g.fill(campX - 52, gy - 8, campX + 56, gy, ink);
        int tx = campX + 66; // the tower
        g.fill(tx, gy - 46, tx + 10, gy, ink);
        g.fill(tx - 3, gy - 52, tx + 13, gy - 46, ink);
        for (int r = 0; r < 6; r++) {
            g.fill(tx - 3 + r + 1, gy - 58 + r, tx + 13 - r - 1, gy - 57 + r, ink);
        }
        float flick = 0.75f + 0.25f * (float) Math.sin(ms / 130.0 + Math.sin(ms / 53.0));
        g.fill(tx + 3, gy - 42, tx + 7, gy - 37, ((int) (255 * flick) << 24) | 0xFFC060);
        glow(g, tx + 5, gy - 40, 12, 0xFFB050, (int) (70 * flick));
        for (int t = 0; t < 2; t++) { // the tents
            int cx0 = campX - 30 + t * 40;
            int th = 22 - t * 4;
            for (int r = 0; r < th; r++) {
                int half = (int) ((th - r) * 0.9) + 1;
                g.fill(cx0 - half, gy - 8 - th + r + 8, cx0 + half, gy - 8 - th + r + 9, ink);
            }
            g.fill(cx0 - 1, gy - 8 - th + 12, cx0 + 1, gy - 4, 0xFF3A2410); // the opening, lit from inside
        }
        // the fire
        int fx = campX - 4;
        int fy = gy + 12;
        glow(g, fx, fy - 4, 46, 0xFF8A30, (int) (110 * flick));
        g.fill(fx - 7, fy, fx + 7, fy + 3, ink);
        for (int i = 0; i < 5; i++) {
            float fl = (float) Math.sin(ms / 90.0 + i * 1.9);
            int fh = 8 + (int) (5 * fl) + (i == 2 ? 6 : 0);
            int fxx = fx - 5 + i * 2 + (int) (fl * 1.2f);
            g.fill(fxx, fy - fh, fxx + 2, fy, i == 2 ? 0xFFFFE08A : 0xFFFF9A2A);
        }
        for (int i = 0; i < 26; i++) { // sparks and the embers of the whole screen
            float seed = i * 12.9898f;
            float life = ((ms * (0.012f + 0.02f * frac((float) Math.sin(seed) * 431.7f)) + i * 37f) % 90f) / 90f;
            float sx = fx + (frac((float) Math.sin(seed * 2.1f) * 971.3f) - 0.5f) * 26f + (float) Math.sin(ms / 400.0 + seed) * 6f * life;
            float sy = fy - 8 - life * (60f + 40f * frac((float) Math.sin(seed * 1.3f) * 313.9f));
            int a = (int) (230 * (1f - life));
            g.fill((int) sx, (int) sy, (int) sx + 2, (int) sy + 2, (a << 24) | (i % 3 == 0 ? 0xFFE080 : 0xFF8A30));
        }
        // the panel for the buttons: dark glass, name, rule, line, tip
        int panelX = Math.max(8, colX - 16);
        int panelW = Math.min(colW + 32, w - 16);
        g.fillGradient(panelX, 0, panelX + panelW, h, 0xAA080612, 0xCC080612);
        g.fill(panelX + panelW, 0, panelX + panelW + 1, h, 0x44FFB347);
        float sc = scale;
        g.pose().pushPose();
        g.pose().translate(colX, top, 0);
        g.pose().scale(sc, sc, 1f);
        g.drawString(this.font, "Deutsch", 0, 0, GOLD, true);
        g.drawString(this.font, "Quest", this.font.width("Deutsch"), 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        int ruleY = top + (int) (9 * sc) + 4;
        g.fillGradient(colX, ruleY, colX + colW, ruleY + 1, GOLD, 0x00E0B040);
        int sy = ruleY + 6;
        for (FormattedCharSequence l : this.font.split(Component.literal("Expeditionen überleben. Verzauberungen erforschen."), colW)) {
            g.drawString(this.font, l, colX, sy, 0xFFB0A8C0, false);
            sy += 10;
        }
        for (var r : this.renderables) {
            r.render(g, mx, my, pt);
        }
        int ty = h - 12 - tipLinesFor(colW).size() * 10;
        for (FormattedCharSequence l : tipLinesFor(colW)) {
            g.drawString(this.font, l, colX, ty, 0xFF8E88A0, false);
            ty += 10;
        }
        String ver = ModList.get().getModContainerById(DeutschQuest.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
        g.drawString(this.font, "DeutschQuest " + ver + " · Minecraft 1.20.1", colX, h - 11, 0xFF6C6C7C, false);
    }

    private List<FormattedCharSequence> tipLinesFor(int width) {
        return this.height < 250 ? List.of() : this.font.split(Component.literal(tip), width);
    }

    // ------------------------------------------------------------------ grimoire

    private void renderBook(GuiGraphics g, int mx, int my, float pt) {
        long ms = net.minecraft.Util.getMillis();
        int w = this.width;
        int h = this.height;
        // the table: dark wood with a candle's glow, and the dust that drifts through the light
        g.fillGradient(0, 0, w, h, 0xFF22150C, 0xFF0B0704);
        for (int y = 3; y < h; y += 7) {
            g.fill(0, y, w, y + 1, 0x14000000);
        }
        float flick = 0.8f + 0.2f * (float) Math.sin(ms / 170.0 + Math.sin(ms / 61.0));
        glow(g, bookX + bookW + 6, bookY + 20, 90, 0xE09030, (int) (60 * flick));
        // the book: shadow, cover, pages
        g.fill(bookX - 2, bookY + 4, bookX + bookW + 4, bookY + bookH + 6, 0x66000000);
        g.fill(bookX - 6, bookY - 4, bookX + bookW + 6, bookY + bookH + 4, 0xFF3B2314);
        g.fill(bookX - 6, bookY - 4, bookX + bookW + 6, bookY - 2, 0xFF55341C);
        g.fill(bookX - 4, bookY - 2, bookX + bookW + 4, bookY + bookH + 2, 0xFF2A180C);
        int mid = bookX + bookW / 2;
        g.fill(bookX, bookY, mid, bookY + bookH, 0xFFE9DBB4);
        g.fill(mid, bookY, bookX + bookW, bookY + bookH, 0xFFE9DBB4);
        for (int i = 0; i < 26; i++) { // the pages darken towards the spine
            int a = 70 * (26 - i) / 26;
            g.fill(mid - 1 - i, bookY, mid - i, bookY + bookH, (a << 24) | 0x3A2208);
            g.fill(mid + i, bookY, mid + i + 1, bookY + bookH, (a << 24) | 0x3A2208);
        }
        g.fill(mid - 1, bookY, mid + 1, bookY + bookH, 0xAA2A1808);
        for (int i = 0; i < 4; i++) { // the edges of the leaves
            g.fill(bookX + i, bookY + bookH + 1 + i, mid, bookY + bookH + 2 + i, 0xFFC9B88C);
            g.fill(mid, bookY + bookH + 1 + i, bookX + bookW - i, bookY + bookH + 2 + i, 0xFFC9B88C);
        }
        // a ribbon from the top of the right page
        int rx = bookX + bookW - 24;
        g.fill(rx, bookY - 4, rx + 9, bookY + 36, 0xFF8E1C22);
        g.fill(rx, bookY + 36, rx + 4, bookY + 42, 0xFF8E1C22);
        g.fill(rx + 5, bookY + 36, rx + 9, bookY + 42, 0xFF8E1C22);
        g.fill(rx + 4, bookY + 36, rx + 5, bookY + 38, 0xFFE9DBB4);
        // left page: the name, an ornament, the subtitle, a tip
        int lx = bookX + 22;
        int lw = bookW / 2 - 44;
        float sc = this.width < 420 || this.height < 250 ? 2f : 3f;
        int tw = (int) ((this.font.width("Deutsch") + this.font.width("Quest")) * sc);
        int ny = bookY + 28;
        g.pose().pushPose();
        g.pose().translate(lx + (lw - tw) / 2f, ny, 0);
        g.pose().scale(sc, sc, 1f);
        g.drawString(this.font, "Deutsch", 0, 0, 0xFF8A6418, false);
        g.drawString(this.font, "Quest", this.font.width("Deutsch"), 0, 0xFF2A1A0E, false);
        g.pose().popPose();
        int oy = ny + (int) (9 * sc) + 8;
        g.fillGradient(lx + 8, oy, lx + lw / 2, oy + 1, 0x00B08A30, 0xFFB08A30);
        g.fillGradient(lx + lw / 2, oy, lx + lw - 8, oy + 1, 0xFFB08A30, 0x00B08A30);
        int ocx = lx + lw / 2;
        g.fill(ocx - 1, oy - 3, ocx + 1, oy + 4, 0xFFB08A30);
        g.fill(ocx - 3, oy - 1, ocx + 4, oy + 2, 0xFFB08A30);
        for (FormattedCharSequence l : this.font.split(Component.literal("Expeditionen überleben. Verzauberungen erforschen."), lw)) {
            oy += 10;
            g.drawString(this.font, l, lx + (lw - this.font.width(l)) / 2, oy + 6, 0xFF5A4630, false);
        }
        if (bookH > 190) {
            List<FormattedCharSequence> tl = this.font.split(Component.literal(tip), lw - 6);
            int ty = bookY + bookH - 24 - tl.size() * 10;
            g.fill(lx + 20, ty - 6, lx + lw - 20, ty - 5, 0x44000000 | 0x3A2A1A);
            for (FormattedCharSequence l : tl) {
                g.drawString(this.font, l, lx + (lw - this.font.width(l)) / 2, ty, 0xFF6A5640, false);
                ty += 10;
            }
        }
        // right page: its heading, then the entries (the buttons)
        g.drawString(this.font, "Inhalt", mid + 22, bookY + 24, 0xFF8A6418, false);
        g.fillGradient(mid + 22, bookY + 36, bookX + bookW - 40, bookY + 37, 0xFFB08A30, 0x00B08A30);
        for (var r : this.renderables) {
            r.render(g, mx, my, pt);
        }
        // dust in the candle light
        for (int i = 0; i < 22; i++) {
            float seed = i * 5.7f;
            float x = bookX + bookW + 6 + (frac((float) Math.sin(seed) * 713.3f) - 0.5f) * 220f + (float) Math.sin(ms / 1900.0 + seed) * 12f;
            float y = bookY + 20 + (frac((float) Math.sin(seed * 1.9f) * 331.1f) - 0.3f) * 200f - (ms * 0.006f * (1 + i % 3)) % 40f;
            g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, 0x66FFD890);
        }
        String ver = ModList.get().getModContainerById(DeutschQuest.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
        g.drawString(this.font, "DeutschQuest " + ver, 4, h - 11, 0xFF6C5C48, false);
        String mcv = "Minecraft 1.20.1 · Forge";
        g.drawString(this.font, mcv, w - this.font.width(mcv) - 4, h - 11, 0xFF6C5C48, false);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    /** A flat dark button with a gold edge when it is hovered (or the main one). */
    private static final class Flat extends Button {
        private final boolean main;
        /** 0 = the first design, 1 = a line of ink on a page, 2 = a dark glass bar for the dusk menu. */
        private final int look;
        int number;

        Flat(int x, int y, int w, int h, Component label, OnPress press, boolean main, int look) {
            super(x, y, w, h, label, press, DEFAULT_NARRATION);
            this.main = main;
            this.look = look;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hot = isHoveredOrFocused() && this.active;
            if (look == 1) {
                renderInk(g, hot);
                return;
            }
            if (look == 2) {
                renderGlass(g, hot);
                return;
            }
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

        /** An entry in the table of contents: roman number, the name in dark ink, a gold diamond and an underline when hovered. */
        private void renderInk(GuiGraphics g, boolean hot) {
            var font = Minecraft.getInstance().font;
            int ink = hot ? 0xFF6B3A12 : 0xFF3A2A1A;
            int ty = getY() + (height - 8) / 2;
            String[] roman = {"I", "II", "III", "IV", "V", "VI"};
            g.drawString(font, roman[Math.min(5, Math.max(0, number - 1))], getX() + 2, ty, 0xFF9A7A28, false);
            g.drawString(font, getMessage(), getX() + 26, ty, ink, false);
            if (hot) {
                g.fillGradient(getX() + 24, getY() + height - 2, getX() + width, getY() + height - 1, 0xFFB08A30, 0x00B08A30);
                int dx = getX() + width - 10;
                int dy = getY() + height / 2;
                g.fill(dx - 1, dy - 3, dx + 1, dy + 3, 0xFFB08A30);
                g.fill(dx - 3, dy - 1, dx + 3, dy + 1, 0xFFB08A30);
            } else {
                g.fill(getX() + 24, getY() + height - 1, getX() + width, getY() + height, 0x33000000 | 0x3A2A1A);
            }
        }

        /** A bar of dark glass with an amber edge that grows on hover. */
        private void renderGlass(GuiGraphics g, boolean hot) {
            int a = hot ? 0xCC1C1426 : 0x9910091A;
            g.fill(getX(), getY(), getX() + width, getY() + height, a);
            g.fill(getX(), getY(), getX() + (hot ? 4 : 2), getY() + height, hot ? 0xFFFFB347 : main ? 0xFFE0A040 : 0x88C08030);
            if (hot) {
                g.fillGradient(getX() + 4, getY(), getX() + width, getY() + height, 0x33FFB347, 0x00FFB347);
            }
            var font = Minecraft.getInstance().font;
            g.drawString(font, getMessage(), getX() + 12 + (hot ? 3 : 0), getY() + (height - 8) / 2, !this.active ? 0xFF7A7A86 : hot || main ? 0xFFFFE9B8 : 0xFFE8E2F0, hot);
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
