package dev.deutschquest.client;

import java.util.List;

import dev.deutschquest.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The first arrival, as a short film: black bars slide in, the camera turns slowly once around the camp, five lines of text come and go, and the name of the game closes it.
 * The world keeps running behind it (nothing here pauses it) and the player's own view is what turns, so there is nothing to build and nothing to load. Esc, Space or Enter
 * skips it. Every line has a place for a voice: a sound event {@code deutschquest:intro.line1} to {@code line5} in a resource pack's sounds.json is played when its line
 * appears (nothing is played, and nothing is logged, if the pack has none).
 */
public final class IntroScreen extends Screen {
    private static final int GOLD = 0xFFE0B040;

    /** One line of the film: its text and how long it stays (milliseconds). */
    private record Scene(String text, int ms) {}

    private static final List<Scene> SCENES = List.of(
            new Scene("Es gibt Orte, die man nicht findet. Man wird zu ihnen geführt.", 6500),
            new Scene("Dies ist dein Lager. Was du hier baust, überdauert jeden Fehler, den du draußen machst.", 7500),
            new Scene("Draußen liegt die alte Welt: Dörfer, Minen, Festungen und eine Stadt unter dem Stein. Jeder Ort ist eine Spur, und jede Spur ein Wagnis.", 9000),
            new Scene("Wer aufbricht, nimmt nur mit, was er trägt. Wer zurückkehrt, bringt Wissen mit, und manchmal auch Beute.", 8000),
            new Scene("Kehre zum Rückholstein zurück. Immer. Erst dort ist alles sicher.", 6500));
    /** Time after the last line in which the title stands alone. */
    private static final int TITLE_MS = 6500;

    private long start;
    private long[] begins;
    private long total;
    private int line = -1;
    private float yaw0;
    private float pitch0;
    private boolean hideGui;
    private boolean done;
    private MusicInstance music;

    /** The film's music: fades in, fades out before its end, and stops with the film. Its volume follows the music slider (sound category music). */
    private final class MusicInstance extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private boolean fadeOutNow;
        private final long t0 = System.currentTimeMillis();

        MusicInstance() {
            super(SoundEvent.createVariableRangeEvent(new ResourceLocation("deutschquest", "intro.music")), net.minecraft.sounds.SoundSource.MUSIC, net.minecraft.util.RandomSource.create());
            this.looping = false;
            this.relative = true;
            this.attenuation = net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;
            this.volume = 0.01f;
        }

        void fadeOut() {
            fadeOutNow = true;
        }

        @Override
        public void tick() {
            float ms = System.currentTimeMillis() - t0;
            float v = Math.min(1f, ms / 2500f); // in
            v = Math.min(v, Mth.clamp((34_000f - ms) / 3000f, 0f, 1f)); // out before the recording ends
            if (fadeOutNow) {
                v = 0f;
            }
            this.volume = Math.max(0.0001f, v * 0.85f);
            if (fadeOutNow && ms > 0) {
                this.stop();
            }
        }
    }

    public IntroScreen() {
        super(Component.literal("Intro"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        if (start != 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        start = System.currentTimeMillis();
        begins = new long[SCENES.size()];
        long t = 1500;
        for (int i = 0; i < SCENES.size(); i++) {
            begins[i] = t;
            t += SCENES.get(i).ms();
        }
        total = t + TITLE_MS;
        if (mc.player != null) {
            yaw0 = mc.player.getYRot();
            pitch0 = mc.player.getXRot();
        }
        hideGui = mc.options.hideGui;
        mc.options.hideGui = true;
        if (mc.getSoundManager().getSoundEvent(new ResourceLocation("deutschquest", "intro.music")) != null) {
            mc.getMusicManager().stopPlaying();
            music = new MusicInstance();
            mc.getSoundManager().play(music);
        }
    }

    private void stopMusic() {
        if (music != null) {
            music.fadeOut();
            music = null;
        }
    }

    private void finish() {
        if (done) {
            return;
        }
        done = true;
        stopMusic();
        Minecraft mc = Minecraft.getInstance();
        mc.options.hideGui = hideGui;
        Net.CHANNEL.sendToServer(new Net.Answer("1"));
        mc.setScreen(null);
    }

    /** Whatever takes the screen away (a disconnect, another mod's screen): the server must not wait for it, and the view must come back. */
    @Override
    public void removed() {
        super.removed();
        Minecraft mc = Minecraft.getInstance();
        if (!done) {
            done = true;
            stopMusic();
            mc.options.hideGui = hideGui;
            if (mc.getConnection() != null && mc.player != null) {
                Net.CHANNEL.sendToServer(new Net.Action(1));
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256 || key == 32 || key == 257 || key == 335) {
            finish();
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (System.currentTimeMillis() - start > 1200) {
            finish();
        }
        return true;
    }

    private void voice(int i) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation id = new ResourceLocation("deutschquest", "intro.line" + (i + 1));
        if (mc.getSoundManager().getSoundEvent(id) != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id), 1f));
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f + 0.1f * i, 0.6f));
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis() - start;
        if (now >= total) {
            finish();
            return;
        }
        // the camera: one slow turn, the head coming up from a low look
        if (mc.player != null) {
            float k = (float) now / total;
            float yaw = yaw0 + 360f * ease(k) * 0.92f;
            float pitch = Mth.lerp(ease(k * 1.4f), pitch0, -6f);
            mc.player.setYRot(yaw);
            mc.player.yRotO = yaw;
            mc.player.setYHeadRot(yaw);
            mc.player.yHeadRotO = yaw;
            mc.player.setXRot(pitch);
            mc.player.xRotO = pitch;
        }
        // black at first, then the world; black again at the very end of the title
        float fadeIn = 1f - ease(now / 1400f);
        float fadeOut = ease((now - (total - 1200)) / 1200f);
        float black = Math.max(fadeIn, fadeOut);
        // the bars slide in
        int bar = (int) (this.height * 0.14f * ease(now / 1600f));
        g.fill(0, 0, this.width, bar, 0xFF000000);
        g.fill(0, this.height - bar, this.width, this.height, 0xFF000000);
        g.fillGradient(0, bar, this.width, bar + 30, 0x99000000, 0x00000000);
        g.fillGradient(0, this.height - bar - 30, this.width, this.height - bar, 0x00000000, 0xAA000000);
        // the lines
        int idx = -1;
        for (int i = 0; i < begins.length; i++) {
            if (now >= begins[i]) {
                idx = i;
            }
        }
        if (idx != line) {
            line = idx;
            if (idx >= 0) {
                voice(idx);
            }
        }
        if (idx >= 0 && now < begins[SCENES.size() - 1] + SCENES.get(SCENES.size() - 1).ms()) {
            long local = now - begins[idx];
            int ms = SCENES.get(idx).ms();
            float a = Math.min(ease(local / 900f), 1f - ease((local - (ms - 900)) / 900f));
            if (a > 0.02f) {
                List<FormattedCharSequence> lines = this.font.split(Component.literal(SCENES.get(idx).text()), Math.min(this.width - 60, 360));
                int y = this.height - bar - 16 - lines.size() * 12;
                int alpha = (int) (255 * a) << 24;
                for (FormattedCharSequence l : lines) {
                    g.drawString(this.font, l, this.width / 2 - this.font.width(l) / 2, y, 0xFFFFFF | alpha, true);
                    y += 12;
                }
            }
        }
        // the title
        long titleAt = begins[SCENES.size() - 1] + SCENES.get(SCENES.size() - 1).ms();
        if (now >= titleAt) {
            if (line != SCENES.size()) {
                line = SCENES.size();
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.7f));
            }
            float a = ease((now - titleAt) / 1500f);
            int alpha = (int) (255 * a) << 24;
            float scale = 5f + 0.4f * ease((now - titleAt) / (float) TITLE_MS);
            String s1 = "Deutsch";
            String s2 = "Quest";
            int w1 = this.font.width(s1);
            int w2 = this.font.width(s2);
            g.pose().pushPose();
            g.pose().translate(this.width / 2f - (w1 + w2) * scale / 2f, this.height / 2f - 9 * scale / 2f - 6, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(this.font, s1, 0, 0, (GOLD & 0xFFFFFF) | alpha, true);
            g.drawString(this.font, s2, w1, 0, 0xFFFFFF | alpha, true);
            g.pose().popPose();
            int ry = (int) (this.height / 2f + 9 * scale / 2f);
            int rw = (int) (110 * a);
            g.fill(this.width / 2 - rw, ry, this.width / 2 + rw, ry + 1, (GOLD & 0xFFFFFF) | alpha);
            Component sub = Component.literal("Expeditionen überleben. Verzauberungen erforschen.");
            g.drawString(this.font, sub, this.width / 2 - this.font.width(sub) / 2, ry + 8, 0xAAAAAA | alpha, false);
        }
        if (black > 0.01f) {
            g.fill(0, 0, this.width, this.height, (int) (255 * black) << 24);
        }
        if (now > 2500 && now < total - 2000) {
            Component hint = Component.literal("Leertaste: überspringen");
            g.drawString(this.font, hint, this.width - this.font.width(hint) - 6, this.height - 12, 0x66FFFFFF, false);
        }
    }
}
