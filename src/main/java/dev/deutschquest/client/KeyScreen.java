package dev.deutschquest.client;

import java.io.IOException;

import dev.deutschquest.LlmService;
import dev.deutschquest.Platform;
import dev.deutschquest.llm.SecretSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * A small field for the API key. The text is hidden while typing and is written to config/deutschquest/groq.key on this computer (owner-only), nothing else:
 * it is not sent to the server, not put in settings.toml and not logged. Only offered in single-player, where this computer is also the server.
 */
public class KeyScreen extends Screen {
    private final Runnable done;
    private EditBox field;
    private String message = "";
    private boolean finished;

    public KeyScreen(Runnable done) {
        super(Component.literal("Schlüssel eingeben"));
        this.done = done;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        field = new EditBox(font, cx - 150, height / 2 - 10, 300, 20, Component.literal("Schlüssel"));
        field.setMaxLength(300);
        field.setFormatter((s, i) -> FormattedCharSequence.forward("•".repeat(s.length()), Style.EMPTY));
        addRenderableWidget(field);
        setInitialFocus(field);
        addRenderableWidget(Button.builder(Component.literal("Speichern"), b -> save()).bounds(cx - 150, height / 2 + 22, 146, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Abbrechen"), b -> finish()).bounds(cx + 4, height / 2 + 22, 146, 20).build());
    }

    private void save() {
        String k = field.getValue().strip();
        if (k.isEmpty()) {
            message = "Das Feld ist leer.";
            return;
        }
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            message = "Der Schlüssel kann nur im Einzelspieler eingegeben werden.";
            return;
        }
        try {
            SecretSource.save(LlmService.secrets().file(), k);
        } catch (IOException e) {
            message = "Konnte die Datei nicht schreiben: " + e.getClass().getSimpleName();
            return;
        }
        finish();
    }

    private void finish() {
        if (!finished) {
            finished = true;
            done.run();
        }
    }

    @Override
    public void onClose() {
        finish();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int cx = width / 2;
        g.drawCenteredString(font, Component.literal("Schlüssel für Groq").withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), cx, height / 2 - 62, 0xFFFFFF);
        int y = height / 2 - 46;
        for (net.minecraft.util.FormattedCharSequence l : font.split(Component.literal("Einfügen mit Strg+V. Der Schlüssel bleibt auf diesem Rechner (config/deutschquest/groq.key) und wird nur an Groq gesendet, nie an andere."), Math.min(width - 30, 380))) {
            g.drawString(font, l, cx - font.width(l) / 2, y, 0xAAAAAA, false);
            y += 11;
        }
        if (!message.isEmpty()) {
            g.drawCenteredString(font, Component.literal(message), cx, height / 2 + 50, 0xFF5555);
        }
        super.render(g, mx, my, pt);
    }
}
