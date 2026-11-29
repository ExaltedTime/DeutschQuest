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
 * you answer it or skip it.
 */
public class QuestionScreen extends Screen {
    private final List<Component> lines;
    private final List<String> options;
    private final boolean canHint;
    private Component hint;
    private EditBox field;
    private boolean sent;
    private final List<int[]> optionBoxes = new ArrayList<>(); // x, y, w, h

    public QuestionScreen(List<Component> lines, List<String> options, boolean canHint) {
        super(Component.literal("Frage"));
        this.lines = lines;
        this.options = options;
        this.canHint = canHint;
    }

    public void setHint(Component hint) {
        this.hint = hint;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private int textBottom() {
        int w = Math.min(width - 40, 420);
        int y = 8;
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
        optionBoxes.clear();
        int ow = optionWidth();
        int y = textBottom() + 6;
        int cx = width / 2;
        if (!options.isEmpty()) {
            for (int i = 0; i < options.size(); i++) {
                final int n = i + 1;
                int h = optionHeight(n + "   " + options.get(i));
                addRenderableWidget(Button.builder(Component.empty(), b -> answer(String.valueOf(n)))
                        .bounds(cx - ow / 2, y, ow, h).build());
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
            addRenderableWidget(Button.builder(Component.literal("Hinweis"), b -> action(0)).bounds(bx, y, 128, 20).build());
            bx += 132;
        }
        addRenderableWidget(Button.builder(Component.literal("Überspringen"), b -> action(1))
                .bounds(bx, y, canHint ? 128 : 260, 20).build());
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
        onClose();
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
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == 257 || keyCode == 335) && field != null) { // Enter
            submitField();
            return true;
        }
        if (!options.isEmpty() && keyCode >= 49 && keyCode < 49 + Math.min(options.size(), 9)) { // 1..9
            answer(String.valueOf(keyCode - 48));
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
        int y = 8;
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
            List<FormattedCharSequence> wrapped = tr.split(Component.literal((i + 1) + "   " + options.get(i)), b[2] - 16);
            int ty = b[1] + 4;
            for (FormattedCharSequence o : wrapped) {
                centered(ctx, o, b[0] + b[2] / 2, ty);
                ty += 10;
            }
        }
    }
}
