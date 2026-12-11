package dev.deutschquest.client;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Net;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A question. It pauses the game (the integrated server stops ticking while it is open) and cannot be closed with Esc:
 * you answer it. There is no skip.
 */
public class QuestionScreen extends Screen {
    private final List<Component> lines;
    private final List<String> options;
    private final boolean canHint;
    private Component hint;
    private EditBox field;
    private boolean sent;
    /** Real time at which the answer was sent; until the server's next screen replaces this one (or this runs out) the screen stays, so the game does not run in between. */
    private long waitingSince;
    private static final long WAIT_MS = 700;
    private final List<int[]> optionBoxes = new ArrayList<>(); // x, y, w, h
    /** Result or message screen (one "Weiter" button): centred, in a framed panel, no skip button; Enter, Space or 1 continue. */
    private final boolean single;
    private int top = 8;

    public QuestionScreen(List<Component> lines, List<String> options, boolean canHint) {
        super(Component.literal("Frage"));
        this.lines = lines;
        this.options = options;
        this.canHint = canHint;
        this.single = (options.size() == 1 || options.size() == 2) && options.get(0).equals("Weiter") && !canHint; // an answer screen: "Weiter", sometimes with one more button
    }

    public void setHint(Component hint) {
        this.hint = hint;
    }

    /** Set when the server replaces this screen with its next one: that is not a loss. */
    boolean replaced;

    /**
     * If this screen goes away without an answer and without a successor, something else closed it (a container closing packet, another mod's screen, ...): tell the
     * server, which is still waiting for the answer, to show it again.
     */
    @Override
    public void removed() {
        super.removed();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (!sent && !replaced && mc.level != null && mc.player != null && mc.getConnection() != null) {
            Net.CHANNEL.sendToServer(new Net.Action(3));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** True when a pausing screen really stops the game: only in a single-player world that is not opened to LAN (Minecraft's own rule). */
    private static boolean gameStops() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }

    private int textHeight() {
        int w = Math.min(width - 40, 420);
        int y = 0;
        for (Component t : lines) {
            if (t.getString().isBlank()) {
                continue;
            }
            y += font.split(t, w).size() * 10 + 2;
        }
        return y;
    }

    private int textBottom() {
        int w = Math.min(width - 40, 420);
        int y = top;
        for (Component t : lines) {
            if (t.getString().isBlank()) {
                continue;
            }
            y += font.split(t, w).size() * 10 + 2;
        }
        return y;
    }

    private int optionWidth() {
        return Math.min(width - 24, 460);
    }

    private int optionHeight(String text) {
        return font.split(Component.literal(text), optionWidth() - 16).size() * 10 + 7;
    }

    @Override
    protected void init() {
        CursorKeeper.restore();
        optionBoxes.clear();
        top = 8;
        if (single) {
            top = Math.max(8, (height - (textHeight() + 6 + 24 * options.size() + 8)) / 2);
        }
        int ow = optionWidth();
        int y = textBottom() + 6;
        int cx = width / 2;
        if (!options.isEmpty()) {
            for (int i = 0; i < options.size(); i++) {
                final int n = i + 1;
                int h = optionHeight(n + "   " + options.get(i));
                Button ob = Button.builder(Component.empty(), b -> answer(String.valueOf(n))).bounds(cx - ow / 2, y, ow, h).build();
                ob.active = !options.get(i).startsWith(Net.USED_PREFIX); // a word of the sentence builder that is already placed
                addRenderableWidget(ob);
                optionBoxes.add(new int[] {cx - ow / 2, y, ow, h});
                y += h + 3;
            }
        } else {
            field = new EditBox(font, cx - 130, y, 260, 20, Component.literal("Antwort"));
            field.setMaxLength(300);
            addRenderableWidget(field);
            setInitialFocus(field);
            y += 26;
            addRenderableWidget(Button.builder(Component.literal("Antworten"), b -> submitField())
                    .bounds(cx - 130, y, 260, 20).build());
            y += 24;
        }
        int bx = cx - 130;
        if (canHint) {
            addRenderableWidget(Button.builder(Component.literal("Hinweis"), b -> action(0)).bounds(bx, y, 260, 20).build());
        }
    }

    private void submitField() {
        if (field != null && !field.getValue().isBlank()) {
            answer(field.getValue());
        }
    }

    private void answer(String text) {
        if (sent) {
            return;
        }
        sent = true;
        Net.CHANNEL.sendToServer(new Net.Answer(text));
        CursorKeeper.remember();
        closeOrWait(text);
    }

    /**
     * Closing at once would unpause the game for the time the next screen needs to arrive (and for good if none comes). A question therefore stays open, greyed out, until the
     * server's next screen replaces it, and closes by itself after a short real-time wait if none does. A result screen ("Weiter") closes at once.
     */
    private void closeOrWait(String given) {
        if (single && !"2".equals(given.trim())) { // "Weiter" ends here; the second button of an answer screen starts the next screen, which replaces this one
            onClose();
            return;
        }
        waitingSince = System.currentTimeMillis();
        for (var child : children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget w) {
                w.active = false;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (waitingSince > 0 && System.currentTimeMillis() - waitingSince > WAIT_MS) {
            onClose();
        }
    }

    private void action(int a) {
        if (a == 1) {
            if (sent) {
                return;
            }
            sent = true;
        }
        Net.CHANNEL.sendToServer(new Net.Action(a));
        if (a == 1) {
            CursorKeeper.remember();
            closeOrWait("");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == 257 || keyCode == 335) && field != null) { // Enter
            submitField();
            return true;
        }
        if (single && (keyCode == 257 || keyCode == 335 || keyCode == 32)) { // Enter, keypad Enter, Space
            answer("1");
            return true;
        }
        if (!options.isEmpty() && keyCode >= 49 && keyCode < 49 + Math.min(options.size(), 9)) { // 1..9
            if (!options.get(keyCode - 49).startsWith(Net.USED_PREFIX)) {
                answer(String.valueOf(keyCode - 48));
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void centered(GuiGraphics g, FormattedCharSequence o, int cx, int y) {
        g.drawString(font, o, cx - font.width(o) / 2, y, 0xFFFFFFFF, true);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        Font tr = font;
        int w = Math.min(width - 40, 420);
        int y = top;
        if (single) { // framed panel; the border takes the colour of the first headline (green = right, red = wrong)
            Integer rgb = null;
            for (Component t : lines) {
                if (!t.getString().isBlank() && t.getStyle().getColor() != null) {
                    rgb = t.getStyle().getColor().getValue();
                    break;
                }
            }
            int border = 0xFF000000 | (rgb != null ? rgb : 0x888888);
            int x0 = width / 2 - w / 2 - 12;
            int x1 = width / 2 + w / 2 + 12;
            int y0 = top - 10;
            int y1 = top + textHeight() + 6 + 24 * options.size() + 6;
            ctx.fill(x0, y0, x1, y1, 0xCC101010);
            ctx.renderOutline(x0, y0, x1 - x0, y1 - y0, border);
        }
        for (Component t : lines) {
            if (t.getString().isBlank()) {
                continue;
            }
            for (FormattedCharSequence o : tr.split(t, w)) {
                centered(ctx, o, width / 2, y);
                y += 10;
            }
            y += 2;
        }
        if (!gameStops()) {
            Component note = Component.literal("Hinweis: Auf einem Server oder in einer für LAN geöffneten Welt kann das Spiel nicht angehalten werden.").withStyle(net.minecraft.ChatFormatting.YELLOW);
            int ny = height - 10;
            for (FormattedCharSequence o : tr.split(note, w)) {
                centered(ctx, o, width / 2, ny - 10);
            }
        }
        if (hint != null) {
            List<FormattedCharSequence> hl = new ArrayList<>(tr.split(hint, w));
            int hy = height - 20 - hl.size() * 11;
            for (FormattedCharSequence o : hl) {
                centered(ctx, o, width / 2, hy);
                hy += 11;
            }
        }
        super.render(ctx, mouseX, mouseY, delta);
        for (int i = 0; i < optionBoxes.size(); i++) {
            int[] b = optionBoxes.get(i);
            boolean taken = options.get(i).startsWith(Net.USED_PREFIX);
            List<FormattedCharSequence> wrapped = tr.split(Component.literal((i + 1) + "   " + options.get(i)), b[2] - 16);
            int ty = b[1] + 4;
            for (FormattedCharSequence o : wrapped) {
                if (taken) {
                    ctx.drawString(font, o, b[0] + b[2] / 2 - font.width(o) / 2, ty, 0xFF6F9F6F, false); // dimmed green: placed
                } else {
                    centered(ctx, o, b[0] + b[2] / 2, ty);
                }
                ty += 10;
            }
        }
    }
}
