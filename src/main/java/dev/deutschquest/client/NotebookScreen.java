package dev.deutschquest.client;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The notebook: an open book on screen. Left page: the chapters (one per mod) or, inside a chapter, the story entries you have found;
 * right page: the entry text with the answer and the grammar note. Drawn with plain rectangles, no texture files.
 */
public class NotebookScreen extends Screen {
    private static final int PAPER = 0xFFF3E7C9;
    private static final int PAPER_SHADE = 0xFFE4D3A8;
    private static final int LEATHER = 0xFF5A3A22;
    private static final int LEATHER_LIGHT = 0xFF7A5232;
    private static final int INK = 0xFF3B2A1A;
    private static final int INK_SOFT = 0xFF7B6A55;
    private static final int GOLD = 0xFFB8860B;

    private Net.NotebookData data;
    private int listPage;
    private int selectedEntry = -1;
    private int scroll;
    private int bookW;
    private int bookH;
    private int left;
    private int top;

    public NotebookScreen(Net.NotebookData data) {
        super(Component.literal("Notizbuch"));
        this.data = data;
    }

    /** New data from the server for the open book (a chapter was opened). */
    public void update(Net.NotebookData d) {
        boolean sameChapter = d.selected().equals(data.selected());
        data = d;
        if (!sameChapter) {
            listPage = 0;
            selectedEntry = d.entries().isEmpty() ? -1 : 0;
            scroll = 0;
        }
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int pageW() {
        return bookW / 2 - 18;
    }

    /** The list pages of the notebook (chapters or mods) as opposed to a chapter's entries. */
    private boolean listMode() {
        return data.selected().isEmpty() || data.selected().equals("~b");
    }

    private boolean bestiary() {
        return data.selected().startsWith("~b");
    }

    /** "@key" = a translatable creature name; otherwise the text as it is. */
    private String shown(String s) {
        return s.startsWith("@") ? Component.translatable(s.substring(1)).getString() : s;
    }

    /** Replaces inline "{@translation.key}" parts of a text by their translation; a key without a translation falls back to its readable last part. */
    private static String expand(String text) {
        if (!text.contains("{@")) {
            return text;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{@([^}]+)\\}").matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String key = m.group(1);
            String shown = Component.translatable(key).getString();
            if (shown.equals(key)) {
                String last = key.substring(key.lastIndexOf('.') + 1).replace('_', ' ');
                shown = last.isEmpty() ? key : Character.toUpperCase(last.charAt(0)) + last.substring(1);
            }
            m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(shown));
        }
        m.appendTail(out);
        return out.toString();
    }

    private int rows() {
        return Math.max(3, (bookH - 74) / 15);
    }

    @Override
    protected void init() {
        bookW = Math.min(width - 16, 360);
        bookH = Math.min(height - 16, 220);
        left = (width - bookW) / 2;
        top = (height - bookH) / 2;
        int pw = pageW();
        int lx = left + 14;
        int rowsN = rows();
        boolean cover = listMode();
        int count = cover ? data.sections().size() : data.entries().size();
        int pages = Math.max(1, (count + rowsN - 1) / rowsN);
        listPage = Math.min(listPage, pages - 1);
        for (int i = 0; i < rowsN; i++) {
            int idx = listPage * rowsN + i;
            if (idx >= count) {
                break;
            }
            final int n = idx;
            String label;
            if (cover) {
                Net.NbSection s = data.sections().get(idx);
                label = s.name() + "  " + s.found() + "/" + s.total();
            } else {
                label = shown(data.entries().get(idx).title());
            }
            int y = top + 38 + i * 15;
            Button b = Button.builder(Component.literal(clip(label, pw - 8)), btn -> {
                if (cover) {
                    Net.CHANNEL.sendToServer(new Net.NotebookReq(data.sections().get(n).id()));
                } else {
                    selectedEntry = n;
                    scroll = 0;
                }
            }).bounds(lx, y, pw, 13).build();
            addRenderableWidget(b);
        }
        int by = top + bookH - 22;
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                listPage = Math.max(0, listPage - 1);
                rebuildWidgets();
            }).bounds(lx, by, 20, 14).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                listPage = Math.min(pages - 1, listPage + 1);
                rebuildWidgets();
            }).bounds(lx + 24, by, 20, 14).build());
        }
        if (!cover) {
            String back = data.selected().startsWith("~b:") ? "~b" : "";
            addRenderableWidget(Button.builder(Component.literal(back.isEmpty() ? "Inhalt" : "Zurück"), b -> Net.CHANNEL.sendToServer(new Net.NotebookReq(back)))
                    .bounds(lx + pw - 50, by, 50, 14).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Schließen"), b -> onClose())
                .bounds(left + bookW - 14 - 60, by, 60, 14).build());
    }

    private String clip(String s, int maxPx) {
        if (font.width(s) <= maxPx) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && font.width(t + "…") > maxPx) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta) * 12);
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g);
        // cover, pages and the spine in the middle
        g.fill(left - 4, top - 4, left + bookW + 4, top + bookH + 4, LEATHER);
        g.fill(left - 2, top - 2, left + bookW + 2, top + bookH + 2, LEATHER_LIGHT);
        g.fill(left, top, left + bookW / 2 - 1, top + bookH, PAPER);
        g.fill(left + bookW / 2 + 1, top, left + bookW, top + bookH, PAPER);
        g.fill(left + bookW / 2 - 6, top, left + bookW / 2 - 1, top + bookH, PAPER_SHADE);
        g.fill(left + bookW / 2 + 1, top, left + bookW / 2 + 6, top + bookH, PAPER_SHADE);
        g.fill(left + bookW / 2 - 1, top, left + bookW / 2 + 1, top + bookH, LEATHER);
        // a gold ribbon at the top of the spine
        g.fill(left + bookW / 2 + 8, top - 4, left + bookW / 2 + 16, top + 22, GOLD);

        int pw = pageW();
        int lx = left + 14;
        boolean cover = listMode();
        boolean bestiaryList = data.selected().equals("~b");
        String heading = bestiaryList ? "Bestiarium" : cover ? "Notizbuch" : chapterName();
        g.drawString(font, heading, lx, top + 10, INK, false);
        g.fill(lx, top + 21, lx + pw, top + 22, GOLD);
        String sub = bestiaryList ? "Wähle eine Welt" : cover ? "Gefundene Geschichten" : bestiary() ? data.entries().size() + " Wesen" : data.entries().size() + " Einträge gesammelt";
        g.drawString(font, sub, lx, top + 25, INK_SOFT, false);

        int rx = left + bookW / 2 + 14;
        int rw = pw;
        if (bestiaryList) {
            renderBestiaryRight(g, rx, rw);
        } else if (cover) {
            renderCoverRight(g, rx, rw);
        } else if (selectedEntry >= 0 && selectedEntry < data.entries().size()) {
            renderEntry(g, data.entries().get(selectedEntry), rx, rw);
        } else {
            wrapped(g, "In diesem Kapitel hast du noch nichts gefunden. Geschichten findest du beim Spielen: an Bauwerken, bei Kämpfen und bei Entdeckungen.", rx, top + 12, rw, INK_SOFT);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private String chapterName() {
        for (Net.NbSection s : data.sections()) {
            if (s.id().equals(data.selected())) {
                return s.name();
            }
        }
        return data.selected();
    }

    private void renderBestiaryRight(GuiGraphics g, int rx, int rw) {
        g.drawString(font, "Dein Bestiarium", rx, top + 10, INK, false);
        g.fill(rx, top + 21, rx + rw, top + 22, GOLD);
        int y = wrapped(g, data.stats(), rx, top + 28, rw, INK);
        y = wrapped(g, "Jedes Wesen, das du siehst, wird hier eingetragen. Wer ein Wesen besiegt, erfährt seine Werte und seine Beute.", rx, y + 8, rw, INK_SOFT);
        wrapped(g, "Wähle links eine Welt (ein Mod) und sieh dir die Wesen an. Die Beschreibungen sind auf Deutsch; die wichtigen Wörter stehen unten.", rx, y + 8, rw, INK_SOFT);
    }

    private void renderCoverRight(GuiGraphics g, int rx, int rw) {
        g.drawString(font, "Dein Weg", rx, top + 10, INK, false);
        g.fill(rx, top + 21, rx + rw, top + 22, GOLD);
        int y = wrapped(g, data.stats(), rx, top + 28, rw, INK);
        y = wrapped(g, "Jede Geschichte, die du beim Spielen findest, wird hier gesammelt. Wähle links ein Kapitel und lies sie noch einmal, ganz ohne Frage.", rx, y + 8, rw, INK_SOFT);
        y = wrapped(g, "Das Bestiarium sammelt alle Wesen, die du gesehen hast – mit Werten und Beute.", rx, y + 8, rw, INK_SOFT);
        wrapped(g, "Mit der Taste K öffnest du das Menü mit Aufgaben, Fokus und Fortschritt.", rx, y + 8, rw, INK_SOFT);
    }

    private void renderEntry(GuiGraphics g, Net.NbEntry e, int rx, int rw) {
        int y = top + 10 - scroll;
        int clipTop = top + 8;
        int clipBottom = top + bookH - 8;
        g.enableScissor(rx - 2, clipTop, rx + rw + 2, clipBottom);
        for (FormattedCharSequence line : font.split(Component.literal(shown(e.title())), rw)) {
            g.drawString(font, line, rx, y, INK, false);
            y += 10;
        }
        if (!e.level().matches("[ABC][12]")) { // the CEFR level of an entry is not shown to the player (bestiary entries carry their kind here)
            g.drawString(font, e.level(), rx, y, GOLD, false);
        }
        y += 12;
        y = wrapped(g, e.text(), rx, y, rw, INK);
        y += 6;
        g.fill(rx, y, rx + rw, y + 1, PAPER_SHADE);
        y += 5;
        if (bestiary()) {
            if (!e.answer().isEmpty()) {
                g.drawString(font, "Beute (gesehen):", rx, y, INK_SOFT, false);
                y += 10;
                List<String> names = new ArrayList<>();
                for (String part : e.answer().split("\\|")) {
                    names.add(shown(part));
                }
                y = wrapped(g, String.join(", ", names), rx, y, rw, INK);
            }
        } else {
            g.drawString(font, "Richtig war:", rx, y, INK_SOFT, false);
            y += 10;
            y = wrapped(g, e.answer(), rx, y, rw, INK);
        }
        if (!e.rule().isBlank()) {
            y += 5;
            wrapped(g, e.rule(), rx, y, rw, INK_SOFT);
        }
        g.disableScissor();
    }

    /** Draws wrapped text and returns the y position under it. */
    private int wrapped(GuiGraphics g, String text, int x, int y, int w, int color) {
        int yy = y;
        for (FormattedCharSequence line : font.split(Component.literal(expand(text)), w)) {
            g.drawString(font, line, x, yy, color, false);
            yy += 10;
        }
        return yy;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}
