package dev.deutschquest.client;

import java.util.List;

import dev.deutschquest.Net;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A screen for writing a paragraph (a proposal, a reply, a summary). It pauses the game, shows the task, counts words live and only allows "Abgeben" inside the word limits.
 * "Später" (or Esc) saves the draft and leaves the scenario where it is; nothing is lost.
 */
public class WritingScreen extends Screen {
    private final List<Component> lines;
    private final int min;
    private final int max;
    private final String initial;
    private MultiLineEditBox box;
    private Button submit;
    private boolean sent;
    private final boolean voice;
    private final Mic mic = new Mic();
    private Button micButton;
    private String micStatus = "";
    private boolean waiting;
    private boolean wasRecording;
    private long waitingSince;

    public WritingScreen(String title, List<Component> lines, int min, int max, String initial, boolean voice) {
        super(Component.literal(title));
        this.lines = lines;
        this.min = min;
        this.max = max;
        this.initial = initial == null ? "" : initial;
        this.voice = voice;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    private int textHeight() {
        int w = Math.min(width - 40, 460);
        int y = 22;
        for (Component t : lines) {
            if (t.getString().isBlank()) {
                continue;
            }
            y += font.split(t, w).size() * 10 + 2;
        }
        return y;
    }

    @Override
    protected void init() {
        CursorKeeper.restore();
        int w = Math.min(width - 40, 460);
        int top = textHeight() + 4;
        int h = Math.max(60, height - top - 50);
        box = new MultiLineEditBox(font, width / 2 - w / 2, top, w, h, Component.literal("Schreiben Sie hier …"), Component.literal("Text"));
        box.setCharacterLimit(1800);
        box.setValue(initial);
        addRenderableWidget(box);
        setInitialFocus(box);
        submit = addRenderableWidget(Button.builder(Component.literal("Abgeben"), b -> send(0)).bounds(width / 2 - w / 2, height - 36, w / 2 - 3, 20).build());
        if (voice) {
            micButton = addRenderableWidget(Button.builder(Component.literal("● Sprechen"), b -> toggleMic()).bounds(width / 2 + w / 2 - 110, height - 60, 110, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Später weiterschreiben"), b -> send(1)).bounds(width / 2 + 3, height - 36, w / 2 - 3, 20).build());
    }

    private void toggleMic() {
        if (waiting) {
            return;
        }
        if (!mic.running()) {
            String err = mic.start();
            micStatus = err == null ? "" : err;
            return;
        }
        micRunningStop();
    }

    private void micRunningStop() {
        byte[] wav = mic.stop();
        if (wav == null) {
            micStatus = "Die Aufnahme war zu kurz.";
            return;
        }
        int total = (wav.length + dev.deutschquest.voice.ChunkAssembler.CHUNK - 1) / dev.deutschquest.voice.ChunkAssembler.CHUNK;
        for (int i = 0; i < total; i++) {
            int from = i * dev.deutschquest.voice.ChunkAssembler.CHUNK;
            Net.CHANNEL.sendToServer(new Net.Voice(i, total, java.util.Arrays.copyOfRange(wav, from, Math.min(wav.length, from + dev.deutschquest.voice.ChunkAssembler.CHUNK))));
        }
        waiting = true;
        waitingSince = System.currentTimeMillis();
        micStatus = "Wird erkannt …";
    }

    /** The server's transcript arrives here: it is appended to the text, where the player can read and correct it before submitting. */
    public void onTranscript(String text, String message) {
        waiting = false;
        micStatus = message == null ? "" : message;
        if (text != null && !text.isBlank() && box != null) {
            String old = box.getValue();
            box.setValue(old.isBlank() ? text : old.stripTrailing() + " " + text);
            micStatus = "Erkannt. Bitte lesen und korrigieren, bevor Sie abgeben.";
        }
    }

    private int words() {
        String t = box == null ? "" : box.getValue().strip();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    private void send(int action) {
        if (sent) {
            return;
        }
        if (action == 0 && (words() < min || words() > max + 20)) {
            return;
        }
        sent = true;
        Net.CHANNEL.sendToServer(new Net.Submit(action, box.getValue()));
        CursorKeeper.remember();
        onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (micButton != null) {
            boolean now = mic.running();
            if (now) {
                micButton.setMessage(Component.literal("■ Stopp (" + mic.seconds() + " s)"));
            } else if (waiting) {
                micButton.setMessage(Component.literal("… erkenne"));
            } else {
                micButton.setMessage(Component.literal("● Sprechen"));
            }
            if (waiting && System.currentTimeMillis() - waitingSince > 45_000) {
                waiting = false;
                micStatus = "Keine Antwort erhalten. Tippen Sie den Text oder versuchen Sie es noch einmal.";
            }
            micButton.active = !waiting;
            if (wasRecording && !now && !waiting) { // the clip ended by itself at the maximum length: send it as if the player had pressed stop
                wasRecording = false;
                micRunningStop();
            }
            wasRecording = now;
        }
        if (submit != null) {
            submit.active = words() >= min && words() <= max + 20;
        }
    }

    @Override
    public void removed() {
        mic.cancel();
        super.removed();
    }

    @Override
    public void onClose() {
        mic.cancel();
        if (!sent) { // Esc: keep the draft
            sent = true;
            Net.CHANNEL.sendToServer(new Net.Submit(1, box == null ? "" : box.getValue()));
        }
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g);
        Font f = font;
        int w = Math.min(width - 40, 460);
        g.drawCenteredString(f, title, width / 2, 8, 0xFFFFD700);
        int y = 22;
        for (Component t : lines) {
            if (t.getString().isBlank()) {
                continue;
            }
            for (FormattedCharSequence o : f.split(t, w)) {
                g.drawString(f, o, width / 2 - w / 2, y, 0xFFFFFFFF, true);
                y += 10;
            }
            y += 2;
        }
        super.render(g, mouseX, mouseY, delta);
        int n = words();
        int color = n >= min && n <= max + 20 ? 0xFF55FF55 : 0xFFFF5555;
        g.drawString(f, n + " Wörter (" + min + "–" + max + ")", width / 2 - w / 2, height - 48, color, true);
        if (voice) {
            if (mic.running()) {
                int bar = (int) (mic.level() * 100);
                g.fill(width / 2 - w / 2, height - 58, width / 2 - w / 2 + bar, height - 54, 0xFFFF5555);
                g.drawString(f, "Aufnahme läuft …", width / 2 - w / 2, height - 70, 0xFFFF5555, true);
            } else if (!micStatus.isEmpty()) {
                g.drawString(f, micStatus, width / 2 - w / 2, height - 70, 0xFFFFFF55, true);
            }
        }
    }
}
