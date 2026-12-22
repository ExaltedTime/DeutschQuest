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
 * The notebook: an open book on screen. Left page: the chapters (one per mod) or, inside a chapter, the creatures you have met;
 * right page: the entry text with stats and loot. Drawn with plain rectangles, no texture files.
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
        lastMouseX = mouseX;
        lastMouseY = mouseY;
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
        wrapped(g, "Wähle links eine Welt (ein Mod) und sieh dir die Wesen an. Die Beschreibungen sind auf Deutsch.", rx, y + 8, rw, INK_SOFT);
    }

    private void renderCoverRight(GuiGraphics g, int rx, int rw) {
        g.drawString(font, "Dein Weg", rx, top + 10, INK, false);
        g.fill(rx, top + 21, rx + rw, top + 22, GOLD);
        int y = wrapped(g, data.stats(), rx, top + 28, rw, INK);
        y = wrapped(g, "Das Bestiarium sammelt alle Wesen, die du gesehen hast – mit Werten und Beute.", rx, y + 8, rw, INK_SOFT);
        wrapped(g, "Wähle links ein Kapitel. Mit der Taste K öffnest du das Bestiarium jederzeit wieder.", rx, y + 8, rw, INK_SOFT);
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
        if (bestiary() && !e.entity().isEmpty()) {
            y = model(g, e.entity(), rx, y, rw);
        }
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

    /** Creatures that could not be built or drawn (a mod's model that needs something we do not have): they get no picture instead of a crash. */
    private static final java.util.Set<String> NO_MODEL = new java.util.HashSet<>();
    private static final java.util.Map<String, net.minecraft.world.entity.LivingEntity> MODELS = new java.util.HashMap<>();
    private static net.minecraft.world.level.Level modelsLevel;

    /** The creature itself, drawn live on a pale field (it turns to follow the pointer); returns the y position under the field. */
    private int model(GuiGraphics g, String id, int rx, int y, int rw) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || NO_MODEL.contains(id)) {
            return y;
        }
        if (modelsLevel != mc.level) { // a new world: the creatures of the old one are of no use
            MODELS.clear();
            modelsLevel = mc.level;
        }
        int fieldH = 86;
        net.minecraft.world.entity.LivingEntity e = MODELS.get(id);
        try {
            if (e == null) {
                var type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(id));
                if (type == null || !(type.create(mc.level) instanceof net.minecraft.world.entity.LivingEntity le)) {
                    NO_MODEL.add(id);
                    return y;
                }
                e = le;
                MODELS.put(id, e);
            }
            g.fill(rx, y, rx + rw, y + fieldH, 0x33FFFFFF);
            g.fill(rx, y + fieldH - 1, rx + rw, y + fieldH, PAPER_SHADE);
            float size = Math.max(0.3f, Math.max(e.getBbHeight(), e.getBbWidth() * 0.8f));
            int scale = Math.max(4, Math.min(48, (int) (76f / size)));
            e.tickCount = mc.player == null ? 0 : mc.player.tickCount;
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, rx + rw / 2, y + fieldH - 8, scale, rx + rw / 2f - lastMouseX, y + fieldH / 2f - lastMouseY, e);
        } catch (RuntimeException | LinkageError ex) {
            NO_MODEL.add(id);
            MODELS.remove(id);
            while (!g.pose().clear()) { // the failed drawing may have left transforms on the stack
                g.pose().popPose();
            }
            dev.deutschquest.DeutschQuest.LOGGER.warn("[bestiary] no model for {}: {}", id, ex.toString());
            return y;
        }
        return y + fieldH + 6;
    }

    private int lastMouseX;
    private int lastMouseY;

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
