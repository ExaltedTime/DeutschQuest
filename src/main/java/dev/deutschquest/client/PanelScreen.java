package dev.deutschquest.client;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * The look of the camp's menus: a dark panel with a gold rule under the title, cards with an item as their picture, flat buttons. Esc always closes it (the server gets
 * -1); the arrow keys and Enter work, so do the number keys 1 to 9 and the mouse wheel. The game pauses in a single-player world while it is open.
 */
public class PanelScreen extends Screen {
    private static final int BG = 0xF2121218;
    private static final int EDGE = 0xFF3C3C4E;
    private static final int GOLD = 0xFFE0B040;
    private static final int HEAD = 0xFF1C1C28;
    private static final int CARD = 0xFF1E1E2B;
    private static final int CARD_HOVER = 0xFF2A2A3C;
    private static final int CARD_OFF = 0xFF17171F;
    private static final int ICON_BG = 0xFF0E0E14;

    private final Panel panel;
    private boolean sent;
    /** Set when the server's next menu takes this one's place: not a close. */
    boolean replaced;
    private int selected = -1;
    private double scroll;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int headH;
    private int bodyTop;
    private int listTop;
    private int listBottom;
    private int contentH;
    private final List<int[]> cardBox = new ArrayList<>(); // x, y (unscrolled, relative to list top), w, h
    private final List<int[]> buttonBox = new ArrayList<>(); // x, y, w, h (screen)
    private List<FormattedCharSequence> bodyLines = List.of();
    private int mapHover = -1;
    private int mapShift; // what the map pushes the text and the cards down by
    private int mapTop; // relative to the list top, unscrolled
    private int mapH;

    public PanelScreen(Panel panel) {
        super(panel.title());
        this.panel = panel;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    /** For the development probe: picks entry {@code index} (cards first, then buttons) as a click would. */
    void pick(int index) {
        send(index);
    }

    private void send(int index) {
        if (sent) {
            return;
        }
        sent = true;
        if (index < 0) {
            Net.CHANNEL.sendToServer(new Net.Action(1));
        } else {
            Net.CHANNEL.sendToServer(new Net.Answer(String.valueOf(index + 1)));
        }
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public void onClose() {
        send(-1);
    }

    /** A screen taken away by something else counts as closed: the server must not keep waiting for it. */
    @Override
    public void removed() {
        super.removed();
        Minecraft mc = Minecraft.getInstance();
        if (!sent && !replaced && mc.getConnection() != null && mc.player != null) {
            sent = true;
            Net.CHANNEL.sendToServer(new Net.Action(1));
        }
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 400);
        int inner = pw - 28;
        bodyLines = new ArrayList<>();
        for (Component c : panel.body()) {
            bodyLines.addAll(font.split(c, inner));
        }
        // header: title (scaled 1.5) and subtitle
        headH = 8 + 14 + (panel.subtitle().getString().isBlank() ? 0 : 12) + 8;
        int bodyH = bodyLines.isEmpty() ? 0 : bodyLines.size() * 10 + 6;
        // the text and the cards form one scrolling column: on a small window a long text no longer pushes the list out of the panel (and the buttons stay in view)
        cardBox.clear();
        Panel.MapView map = panel.map();
        mapTop = 0; // the map comes first: it is what the screen is for
        mapH = map == null ? 0 : Math.max(110, Math.min(300, this.height / 2));
        if (map != null) {
            fitMap(map, inner);
        }
        mapShift = mapH > 0 ? mapH + 6 : 0;
        int y = mapShift + bodyH;
        for (Panel.Card c : panel.cards()) {
            int textW = inner - 12 - 44 - tagWidth(c) - (tagWidth(c) > 0 ? 8 : 0);
            int lines = 0;
            for (Component l : c.lines()) {
                lines += font.split(l, Math.max(60, textW)).size();
            }
            int titleLines = font.split(c.title(), Math.max(60, textW)).size();
            int h = Math.max(38, 8 + titleLines * 10 + lines * 10 + 4);
            cardBox.add(new int[] {0, y, inner, h});
            y += h + 5;
        }
        contentH = y;
        int btnH = panel.buttons().isEmpty() ? 0 : 28;
        int footH = 14;
        int[] frame = PanelMath.frame(height, headH, contentH, btnH, footH);
        ph = frame[0];
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        bodyTop = py + headH;
        listTop = bodyTop;
        listBottom = listTop + frame[1];
        // buttons
        buttonBox.clear();
        int n = panel.buttons().size();
        if (n > 0) {
            int gap = 6;
            int bw = (inner - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                buttonBox.add(new int[] {px + 14 + i * (bw + gap), py + ph - footH - btnH - 2, bw, 22});
            }
        }
        if (selected < 0 && !panel.cards().isEmpty()) {
            selected = firstEnabled();
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private int firstEnabled() {
        for (int i = 0; i < panel.cards().size(); i++) {
            if (panel.cards().get(i).enabled()) {
                return i;
            }
        }
        return -1;
    }

    private int tagWidth(Panel.Card c) {
        return c.tag().getString().isBlank() ? 0 : font.width(c.tag()) + 10;
    }

    private int maxScroll() {
        return PanelMath.maxScroll(contentH, listBottom - listTop);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (inMap(mx, my)) {
            float before = zoom;
            zoom = Math.max(0.2f, Math.min(2.2f, zoom * (delta > 0 ? 1.15f : 1f / 1.15f)));
            // zoom towards the pointer: the map point under it stays under it
            int mw = pw - 28;
            double ox = mx - (mapX0() + mw / 2.0);
            double oy = my - (mapY0() + mapH / 2.0);
            panX += (float) (ox / (UNIT * STRETCH * before) - ox / (UNIT * STRETCH * zoom));
            panY += (float) (oy / (UNIT * before) - oy / (UNIT * zoom));
            return true;
        }
        scroll = Math.max(0, Math.min(maxScroll(), scroll - delta * 18));
        return true;
    }

    private int cardAt(double mx, double my) {
        if (my < listTop || my > listBottom) {
            return -1;
        }
        for (int i = 0; i < cardBox.size(); i++) {
            int[] b = cardBox.get(i);
            int x = px + 14 + b[0];
            int y = (int) (listTop + b[1] - scroll);
            if (mx >= x && mx < x + b[2] && my >= y && my < y + b[3]) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ the web map (pan with the mouse, zoom with the wheel)

    private static final float UNIT = 96f; // pixels per map unit at zoom 1
    private static final float STRETCH = 1.75f; // the field is wider than it is high: the web is laid out wider too
    private float zoom = 1f;
    private float panX; // in map units: the map point at the middle of the field
    private float panY;
    private boolean dragging;
    private boolean dragMoved;
    private int pressedNode = -1;
    private double pressX;
    private double pressY;

    /** Sets the first view so that every place is in sight. */
    private void fitMap(Panel.MapView map, int w) {
        float minX = 0;
        float maxX = 0;
        float minY = 0;
        float maxY = 0;
        for (Panel.MapNode n : map.nodes()) {
            minX = Math.min(minX, n.x());
            maxX = Math.max(maxX, n.x());
            minY = Math.min(minY, n.y());
            maxY = Math.max(maxY, n.y());
        }
        float spanX = (maxX - minX) * UNIT * STRETCH + 120;
        float spanY = (maxY - minY) * UNIT + 90;
        zoom = Math.max(0.2f, Math.min(1.5f, Math.min(w / spanX, mapH / spanY)));
        panX = (minX + maxX) / 2;
        panY = (minY + maxY) / 2;
    }

    private int mapX0() {
        return px + 14;
    }

    private int mapY0() {
        return (int) (listTop + mapTop - scroll);
    }

    private boolean inMap(double mx, double my) {
        if (panel.map() == null || my < listTop || my > listBottom) {
            return false;
        }
        int y0 = mapY0();
        return mx >= mapX0() && mx < mapX0() + pw - 28 && my >= Math.max(y0, listTop) && my < Math.min(y0 + mapH, listBottom);
    }

    /** The screen position of the middle of a place. */
    private int[] nodePos(Panel.MapNode n) {
        int mw = pw - 28;
        int cx = mapX0() + mw / 2 + Math.round((n.x() - panX) * UNIT * STRETCH * zoom);
        int cy = mapY0() + mapH / 2 + Math.round((n.y() - panY) * UNIT * zoom);
        return new int[] {cx, cy};
    }

    /** The map's node under the pointer, or -1. */
    private int nodeAt(double mx, double my) {
        Panel.MapView map = panel.map();
        if (map == null || !inMap(mx, my)) {
            return -1;
        }
        for (int i = map.nodes().size() - 1; i >= 0; i--) {
            int[] c = nodePos(map.nodes().get(i));
            int r = map.nodes().get(i).state() == 5 ? 15 : 13;
            if (Math.abs(mx - c[0]) <= r && Math.abs(my - c[1]) <= r) {
                return i;
            }
        }
        return -1;
    }

    private int buttonAt(double mx, double my) {
        for (int i = 0; i < buttonBox.size(); i++) {
            int[] b = buttonBox.get(i);
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (inMap(mx, my)) { // a press on the map starts a drag; whether it was a click is decided on release
                dragging = true;
                dragMoved = false;
                pressedNode = nodeAt(mx, my);
                pressX = mx;
                pressY = my;
                return true;
            }
            int c = cardAt(mx, my);
            if (c >= 0 && panel.cards().get(c).enabled()) {
                send(c);
                return true;
            }
            int b = buttonAt(mx, my);
            if (b >= 0) {
                send(panel.cards().size() + b);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging && button == 0) {
            if (dragMoved || Math.hypot(mx - pressX, my - pressY) > 3) {
                dragMoved = true;
                panX -= (float) (dx / (UNIT * STRETCH * zoom));
                panY -= (float) (dy / (UNIT * zoom));
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging && button == 0) {
            dragging = false;
            if (!dragMoved && pressedNode >= 0 && pressedNode == nodeAt(mx, my)) {
                int card = panel.map().nodes().get(pressedNode).card();
                if (card >= 0 && card < panel.cards().size() && panel.cards().get(card).enabled()) {
                    send(card);
                }
            }
            pressedNode = -1;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int nc = panel.cards().size();
        if (key >= 49 && key <= 57) { // 1..9: cards first, then buttons
            int i = key - 49;
            if (i < nc && panel.cards().get(i).enabled()) {
                send(i);
                return true;
            }
            if (i >= nc && i - nc < panel.buttons().size()) {
                send(i);
                return true;
            }
        }
        if (key == 264 || key == 265) { // down, up
            if (nc == 0) { // a text-only panel: the arrows scroll the text
                scroll = Math.max(0, Math.min(maxScroll(), scroll + (key == 264 ? 1 : -1) * 40));
            } else {
                int dir = key == 264 ? 1 : -1;
                int i = selected;
                boolean picked = false;
                for (int k = 0; k < nc; k++) {
                    i = Math.floorMod(i + dir, nc);
                    if (panel.cards().get(i).enabled()) {
                        selected = i;
                        picked = true;
                        break;
                    }
                }
                if (picked) {
                    ensureVisible(selected);
                } else { // nothing to choose in the list (only information): the arrows scroll it
                    scroll = Math.max(0, Math.min(maxScroll(), scroll + dir * 40));
                }
            }
            return true;
        }
        if (key == 257 || key == 335) { // Enter
            if (selected >= 0 && selected < nc) {
                send(selected);
            } else {
                for (int i = 0; i < panel.buttons().size(); i++) {
                    if (panel.buttons().get(i).style() == 1) {
                        send(nc + i);
                        return true;
                    }
                }
                if (panel.buttons().size() == 1) {
                    send(nc);
                }
            }
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void ensureVisible(int i) {
        if (i < 0 || i >= cardBox.size()) {
            return;
        }
        int[] b = cardBox.get(i);
        int view = listBottom - listTop;
        if (i == 0 && b[1] < scroll) { // back to the first entry: the text above it comes into view again
            scroll = 0;
        } else if (b[1] < scroll) {
            scroll = b[1];
        } else if (b[1] + b[3] > scroll + view) {
            scroll = b[1] + b[3] - view;
        }
        scroll = Math.max(0, Math.min(maxScroll(), scroll));
    }

    /** The web map: a dark field of stars, rings around the camp, lines from each place to what it reveals, and a picture with a name for each place. */
    private void drawMap(GuiGraphics g, int mx, int my) {
        Panel.MapView map = panel.map();
        Font f = font;
        int x0 = mapX0();
        int y0 = mapY0();
        int w = pw - 28;
        if (y0 + mapH < listTop || y0 > listBottom) {
            mapHover = -1;
            return;
        }
        long ms = net.minecraft.Util.getMillis();
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + mapH + 1, 0xFF4A3C22);
        g.fillGradient(x0, y0, x0 + w, y0 + mapH, 0xFF14121F, 0xFF0B0A12);
        g.enableScissor(x0, Math.max(y0, listTop), x0 + w, Math.min(y0 + mapH, listBottom));
        int[] camp = nodePos(map.nodes().get(0));
        // stars that drift a little slower than the map, so that it has depth
        // the field covers the whole box whatever its size (about one star per 1400 pixels) and wraps around at the edges, so panning never runs out of stars
        int stars = Math.max(50, w * mapH / 1400);
        float offX = panX * UNIT * STRETCH * zoom * 0.6f;
        float offY = panY * UNIT * zoom * 0.6f;
        for (int i = 0; i < stars; i++) {
            float u = frac((float) Math.sin(i * 12.9898) * 43758.547f);
            float v = frac((float) Math.sin(i * 78.233) * 9137.1f);
            int px0 = x0 + Math.floorMod(Math.round(u * w - offX), w);
            int py0 = y0 + Math.floorMod(Math.round(v * mapH - offY), mapH);
            int a = (int) (70 + 60 * Math.sin(ms / (700.0 + i * 31) + i));
            int size = i % 9 == 0 ? 2 : 1; // a few larger ones
            g.fill(px0, py0, px0 + size, py0 + size, (a << 24) | 0xE8E0FF);
        }
        // rings around the camp
        for (int ring = 1; ring <= 4; ring++) {
            float rr = (1.3f * ring + 0.15f * Math.max(0, ring - 1)) * UNIT * zoom;
            int steps = Math.max(24, (int) (rr * 1.2f));
            for (int k = 0; k < steps; k += 2) {
                double ang = Math.PI * 2 * k / steps;
                int rx = camp[0] + (int) (Math.cos(ang) * rr * STRETCH);
                int ry = camp[1] + (int) (Math.sin(ang) * rr);
                g.fill(rx, ry, rx + 1, ry + 1, 0x33E0B040);
            }
        }
        // the lines
        for (int[] e : map.edges()) {
            Panel.MapNode na = map.nodes().get(e[0]);
            Panel.MapNode nb = map.nodes().get(e[1]);
            int[] a = nodePos(na);
            int[] b = nodePos(nb);
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double len = Math.max(1, Math.hypot(dx, dy));
            boolean faint = nb.state() == 4;
            boolean lit = nb.state() == 2 || (na.state() == 2 && nb.state() != 0);
            int step = faint ? 6 : 3;
            for (int sdist = 12; sdist < len - 12; sdist += step) {
                int lx = (int) (a[0] + dx * sdist / len);
                int ly = (int) (a[1] + dy * sdist / len);
                int col = faint ? 0x445A5A70 : lit ? 0xCC58C878 : 0x99C09848;
                g.fill(lx, ly, lx + (faint ? 1 : 2), ly + (faint ? 1 : 2), col);
            }
        }
        int hover = nodeAt(mx, my);
        for (int i = 0; i < map.nodes().size(); i++) {
            Panel.MapNode n = map.nodes().get(i);
            int[] c = nodePos(n);
            int half = n.state() == 5 ? 13 : 11;
            int nx = c[0] - half;
            int ny = c[1] - half;
            int size = half * 2;
            boolean hot = i == hover && n.card() >= 0;
            if (n.state() == 4) { // not known yet: a faint glow and a question mark
                int pulse = (int) (40 + 24 * Math.sin(ms / 600.0 + i));
                g.fill(c[0] - 9, c[1] - 9, c[0] + 9, c[1] + 9, (pulse << 24) | 0x8080A0);
                g.drawCenteredString(f, "?", c[0], c[1] - 4, 0xAAB0B0C8);
                continue;
            }
            int ring = switch (n.state()) {
                case 2 -> 0xFF58C878;
                case 3 -> 0xFFE8C040;
                case 0 -> 0xFF5A5A68;
                case 5 -> 0xFFE0B040;
                default -> n.tint();
            };
            if (n.state() == 1 || n.state() == 3 || n.state() == 5) { // open places glow
                int pulse = (int) (30 + 18 * Math.sin(ms / 500.0 + i * 1.7));
                g.fill(nx - 4, ny - 4, nx + size + 4, ny + size + 4, (pulse << 24) | (ring & 0xFFFFFF));
            }
            g.fill(nx - 2, ny - 2, nx + size + 2, ny + size + 2, ring);
            g.fill(nx - 1, ny - 1, nx + size + 1, ny + size + 1, hot ? 0xFF3A3A4E : 0xFF11111A);
            if (!n.icon().isEmpty()) {
                int off = (size - 16) / 2;
                g.renderItem(n.icon(), nx + off, ny + off);
            }
            if (n.state() == 0) { // not reachable yet: veiled
                g.fill(nx - 1, ny - 1, nx + size + 1, ny + size + 1, 0x99101018);
            }
            if (n.state() == 2) {
                g.drawString(f, "✔", nx + size - 6, ny - 3, 0xFF58C878, true);
            }
            var lines = f.split(n.label(), 84);
            g.pose().pushPose();
            g.pose().translate(c[0], ny + size + 4, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            for (int li = 0; li < Math.min(2, lines.size()); li++) {
                g.drawString(f, lines.get(li), -f.width(lines.get(li)) / 2, li * 9, n.state() == 0 ? 0xFF8A8A98 : n.state() == 5 ? 0xFFE0B040 : 0xFFE6E6EE, false);
            }
            g.pose().popPose();
        }
        g.disableScissor();
        mapHover = hover;
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    private void drawMapTooltip(GuiGraphics g, int mx, int my) {
        Panel.MapView map = panel.map();
        if (map == null || mapHover < 0 || mapHover >= map.nodes().size()) {
            return;
        }
        Panel.MapNode n = map.nodes().get(mapHover);
        String st = switch (n.state()) {
            case 2 -> "erledigt";
            case 3 -> "Bergung";
            case 0 -> "noch nicht erreichbar";
            case 4 -> "noch unbekannt: eine Spur führt hierher weiter";
            case 5 -> "dein Lager";
            default -> "offen: anklicken";
        };
        if (n.state() == 4 || n.state() == 5) {
            g.renderComponentTooltip(font, List.of(Component.literal(st).withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
            return;
        }
        g.renderComponentTooltip(font, List.of(n.label(), Component.literal(st).withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
    }

    private static int shade(int argb, double f) {
        int r = (int) Math.min(255, ((argb >> 16) & 255) * f);
        int g = (int) Math.min(255, ((argb >> 8) & 255) * f);
        int b = (int) Math.min(255, (argb & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        renderBackground(g);
        Font f = font;
        // panel
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, EDGE);
        g.fill(px, py, px + pw, py + ph, BG);
        g.fill(px, py, px + pw, py + headH, HEAD);
        g.fill(px, py + headH - 2, px + pw, py + headH, GOLD);
        // title
        g.pose().pushPose();
        g.pose().translate(px + 14, py + 8, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        Component t = panel.title().copy().withStyle(s -> s.withBold(true));
        g.drawString(f, t, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        if (!panel.subtitle().getString().isBlank()) {
            g.drawString(f, panel.subtitle(), px + 14, py + 8 + 17, 0xFF9FD8E8, false);
        }
        // text and cards scroll together
        int hover = cardAt(mx, my);
        g.enableScissor(px, listTop, px + pw, listBottom);
        int y = (int) (listTop + 4 - scroll) + mapShift;
        for (FormattedCharSequence l : bodyLines) {
            if (y + 10 >= listTop && y <= listBottom) {
                g.drawString(f, l, px + 14, y, 0xFFC8C8D0, false);
            }
            y += 10;
        }
        if (mapH > 0) {
            drawMap(g, mx, my);
        }
        for (int i = 0; i < cardBox.size(); i++) {
            int[] b = cardBox.get(i);
            Panel.Card c = panel.cards().get(i);
            int x = px + 14 + b[0];
            int cy = (int) (listTop + b[1] - scroll);
            if (cy + b[3] < listTop || cy > listBottom) {
                continue;
            }
            boolean on = c.enabled();
            boolean hot = on && (i == hover || (hover < 0 && i == selected));
            g.fill(x, cy, x + b[2], cy + b[3], on ? (hot ? CARD_HOVER : CARD) : CARD_OFF);
            if (hot) {
                g.fill(x, cy, x + 2, cy + b[3], GOLD);
                g.renderOutline(x, cy, b[2], b[3], 0xFF55556E);
            }
            // picture
            int ix = x + 8;
            int iy = cy + (b[3] - 32) / 2;
            g.fill(ix - 2, iy - 2, ix + 34, iy + 34, ICON_BG);
            if (!c.icon().isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(ix, iy, 0);
                g.pose().scale(2f, 2f, 1f);
                g.renderItem(c.icon(), 0, 0);
                g.pose().popPose();
            }
            // number
            if (i < 9 && on) {
                g.drawString(f, String.valueOf(i + 1), x + 3, cy + 3, 0xFF6C6C80, false);
            }
            // tag (right)
            int tw = tagWidth(c);
            if (tw > 0) {
                int tx = x + b[2] - tw - 6;
                int tcol = c.tag().getStyle().getColor() != null ? 0xFF000000 | c.tag().getStyle().getColor().getValue() : 0xFFB0B0C0;
                g.fill(tx, cy + 6, tx + tw, cy + 18, shade(tcol, 0.28));
                g.renderOutline(tx, cy + 6, tw, 12, shade(tcol, 0.7));
                g.drawString(f, c.tag(), tx + 5, cy + 8, tcol, false);
            }
            int textX = x + 8 + 40;
            int textW = b[2] - 8 - 40 - 6 - tw - (tw > 0 ? 8 : 0);
            int ty = cy + 6;
            for (FormattedCharSequence o : f.split(c.title().copy().withStyle(s -> s.getColor() == null ? s.withColor(0xFFFFFF).withBold(true) : s.withBold(true)), Math.max(60, textW))) {
                g.drawString(f, o, textX, ty, 0xFFFFFFFF, false);
                ty += 10;
            }
            for (Component l : c.lines()) {
                for (FormattedCharSequence o : f.split(l, Math.max(60, textW))) {
                    g.drawString(f, o, textX, ty, 0xFFA8A8B8, false);
                    ty += 10;
                }
            }
        }
        g.disableScissor();
        drawMapTooltip(g, mx, my);
        // scroll bar
        if (maxScroll() > 0) {
            int[] th = PanelMath.thumb(listBottom - listTop, contentH, scroll, maxScroll());
            g.fill(px + pw - 6, listTop, px + pw - 3, listBottom, 0xFF16161E);
            g.fill(px + pw - 6, listTop + th[1], px + pw - 3, listTop + th[1] + th[0], 0xFF6A6A80);
        }
        // buttons
        int hb = buttonAt(mx, my);
        for (int i = 0; i < buttonBox.size(); i++) {
            int[] b = buttonBox.get(i);
            Panel.Btn btn = panel.buttons().get(i);
            int base = switch (btn.style()) {
                case 1 -> 0xFF2E7040;
                case 2 -> 0xFF8A2E2E;
                case 3 -> 0xFF2E5A7A;
                default -> 0xFF3A3A4C;
            };
            int col = i == hb ? shade(base, 1.35) : base;
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], col);
            g.renderOutline(b[0], b[1], b[2], b[3], shade(base, 1.7));
            Component label = btn.label();
            int lw = f.width(label);
            g.drawString(f, label, b[0] + (b[2] - lw) / 2, b[1] + 7, 0xFFFFFFFF, true);
            int idx = panel.cards().size() + i;
            if (idx < 9) {
                g.drawString(f, String.valueOf(idx + 1), b[0] + 4, b[1] + 3, 0x99FFFFFF, false);
            }
        }
        // footer
        String more = panel.cards().size() > 1 ? "  ·  ↑ ↓ Enter  ·  Zahl wählt" : maxScroll() > 0 ? "  ·  ↑ ↓ Mausrad blättert" : "";
        Component foot = Component.literal("Esc schließen" + more).withStyle(Style.EMPTY.withColor(0x707086));
        g.drawString(f, foot, px + pw / 2 - f.width(foot) / 2, py + ph - 12, 0xFF707086, false);
        // item tooltip of the hovered card's picture
        if (hover >= 0 && !panel.cards().get(hover).icon().isEmpty()) {
            int[] b = cardBox.get(hover);
            int ix = px + 14 + b[0] + 8;
            int iy = (int) (listTop + b[1] - scroll) + (b[3] - 32) / 2;
            if (mx >= ix && mx < ix + 32 && my >= iy && my < iy + 32 && my >= listTop && my <= listBottom) {
                g.renderTooltip(f, panel.cards().get(hover).icon(), mx, my);
            }
        }
    }
}
