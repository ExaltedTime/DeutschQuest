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
        mapH = map == null ? 0 : Math.min(230, 40 + map.rows() * 34);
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

    /** The map's node under the pointer, or -1. */
    private int nodeAt(double mx, double my) {
        Panel.MapView map = panel.map();
        if (map == null || my < listTop || my > listBottom) {
            return -1;
        }
        for (int i = 0; i < map.nodes().size(); i++) {
            int[] b = nodeBox(map, i);
            if (mx >= b[0] - 4 && mx < b[0] + b[2] + 4 && my >= b[1] - 4 && my < b[1] + b[3] + 14) {
                return i;
            }
        }
        return -1;
    }

    /** x, y, w, h of a node's picture on the screen (scrolled). */
    private int[] nodeBox(Panel.MapView map, int i) {
        Panel.MapNode n = map.nodes().get(i);
        int mw = pw - 28;
        int x0 = px + 14;
        int y0 = (int) (listTop + mapTop - scroll);
        int cx = x0 + 10 + (int) (n.x() * (mw - 20));
        int cy = y0 + 26 + (int) (n.y() * (mapH - 26 - 30));
        return new int[] {cx - 11, cy - 11, 22, 22};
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
            int nd = nodeAt(mx, my);
            if (nd >= 0) {
                int card = panel.map().nodes().get(nd).card();
                if (card >= 0 && card < panel.cards().size() && panel.cards().get(card).enabled()) {
                    send(card);
                }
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

    /** The route map: a parchment-dark field with a title for each column, dashed lines between places that lead to each other, and a picture for each place. */
    private void drawMap(GuiGraphics g, int mx, int my) {
        Panel.MapView map = panel.map();
        Font f = font;
        int x0 = px + 14;
        int y0 = (int) (listTop + mapTop - scroll);
        int w = pw - 28;
        if (y0 + mapH < listTop || y0 > listBottom) {
            return;
        }
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + mapH + 1, 0xFF4A3C22);
        g.fillGradient(x0, y0, x0 + w, y0 + mapH, 0xFF2A2417, 0xFF1B1810);
        int cols = Math.max(1, map.columns().size());
        for (int i = 0; i < cols; i++) {
            int cx0 = x0 + i * w / cols;
            if (i > 0) {
                for (int yy = y0 + 20; yy < y0 + mapH - 6; yy += 4) {
                    g.fill(cx0, yy, cx0 + 1, yy + 2, 0x44E0B040);
                }
            }
            if (i < map.columns().size()) {
                Component h = map.columns().get(i);
                g.drawString(f, h, cx0 + (w / cols - f.width(h)) / 2, y0 + 6, 0xFFE0B040, false);
            }
        }
        g.fill(x0 + 6, y0 + 17, x0 + w - 6, y0 + 18, 0x55E0B040);
        for (int[] e : map.edges()) {
            int[] a = nodeBox(map, e[0]);
            int[] b = nodeBox(map, e[1]);
            double ax = a[0] + 11;
            double ay = a[1] + 11;
            double dx = b[0] + 11 - ax;
            double dy = b[1] + 11 - ay;
            int steps = (int) Math.max(1, Math.hypot(dx, dy) / 3);
            boolean lit = map.nodes().get(e[0]).state() == 2;
            for (int s = 0; s < steps; s += 2) {
                int lx = (int) (ax + dx * s / steps);
                int ly = (int) (ay + dy * s / steps);
                g.fill(lx, ly, lx + 2, ly + 2, lit ? 0xAA58C878 : 0x88B09040);
            }
        }
        int hover = nodeAt(mx, my);
        for (int i = 0; i < map.nodes().size(); i++) {
            Panel.MapNode n = map.nodes().get(i);
            int[] b = nodeBox(map, i);
            int ring = switch (n.state()) {
                case 2 -> 0xFF58C878;
                case 3 -> 0xFFE8C040;
                case 0 -> 0xFF5A5A68;
                default -> n.tint();
            };
            boolean hot = i == hover && n.card() >= 0;
            g.fill(b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, ring);
            g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, hot ? 0xFF3A3A4E : 0xFF11111A);
            if (!n.icon().isEmpty()) {
                g.renderItem(n.icon(), b[0] + 3, b[1] + 3);
            }
            if (n.state() == 0) { // not reachable yet: veiled
                g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, 0x99101018);
            }
            if (n.state() == 2) {
                g.drawString(f, "✔", b[0] + b[2] - 6, b[1] - 3, 0xFF58C878, true);
            }
            // the name wraps onto up to two lines under the picture (the whole name is in the tooltip)
            var lines = f.split(n.label(), 78);
            g.pose().pushPose();
            g.pose().translate(b[0] + b[2] / 2f, b[1] + b[3] + 3, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            for (int li = 0; li < Math.min(2, lines.size()); li++) {
                g.drawString(f, lines.get(li), -f.width(lines.get(li)) / 2, li * 9, n.state() == 0 ? 0xFF8A8A98 : 0xFFE6E6EE, false);
            }
            g.pose().popPose();
        }
        mapHover = hover;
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
            default -> "offen: anklicken";
        };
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
