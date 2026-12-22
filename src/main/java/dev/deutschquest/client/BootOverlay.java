package dev.deutschquest.client;

import java.io.InputStream;
import java.lang.reflect.Field;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ForgeHooksClient;

/**
 * The start-up screen while the game loads its resources (the long one with the progress bar), in the mod's look: the picture folder's picture (through Folder Images)
 * or a dark ground, the name, a line, and the bar. The game's own overlay (Forge's, with the Mojang logo) keeps doing all of its work, deciding when it is finished and
 * fading out; this is drawn over it by {@link dev.deutschquest.mixin.GameRendererMixin} and fades with it. The very first window, while mods are being found, is Forge's
 * and cannot be changed from a mod. The letters come from the game's own font picture, read straight from the game's files, because the font is not ready yet at this point.
 * {@code [rogue] customLoading = false} leaves the game's own overlay alone.
 */
public final class BootOverlay {
    private static final int GOLD = 0xD9A441;
    private static final ResourceLocation FONT = new ResourceLocation(DeutschQuest.MOD_ID, "boot_font");

    private static boolean fontTried;
    private static boolean fontOk;
    private static final int[] WIDTH = new int[256];
    private static float shown;
    private static long first;
    private static boolean failed;

    private BootOverlay() {}

    /** The overlay that does the work: unwrapped if another mod (Folder Images) has put its own around it. Null if it is not a loading overlay. */
    private static LoadingOverlay inner(Overlay o) {
        for (int depth = 0; depth < 3 && o != null; depth++) {
            if (o instanceof LoadingOverlay l) {
                return l;
            }
            Overlay next = null;
            for (Field f : o.getClass().getDeclaredFields()) {
                if (Overlay.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    try {
                        f.setAccessible(true);
                        next = (Overlay) f.get(o);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        return null;
                    }
                    break;
                }
            }
            o = next;
        }
        return null;
    }

    private static Field field(Class<?> c, String name, Class<?> type) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() == type && (name == null || f.getName().equals(name))) {
                    f.setAccessible(true);
                    return f;
                }
            }
        }
        return null;
    }

    public static void draw() {
        if (failed || !Settings.customLoading) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LoadingOverlay lo = inner(mc.getOverlay());
        if (lo == null) {
            return;
        }
        try {
            // only Forge's overlay (it has its own fadeOutStart); the plain game overlay of a later F3+T reload is left alone
            Field fo = field(lo.getClass(), "fadeOutStart", long.class);
            Field rf = field(lo.getClass(), "reload", ReloadInstance.class);
            if (fo == null || rf == null || lo.getClass() == LoadingOverlay.class) {
                return;
            }
            long fadeOutStart = fo.getLong(lo);
            float t = fadeOutStart > -1L ? (Util.getMillis() - fadeOutStart) / 1000f : -1f;
            float alpha = 1f - Mth.clamp(t - 1f, 0f, 1f);
            float progress = ((ReloadInstance) rf.get(lo)).getActualProgress();
            if (first == 0) {
                first = Util.getMillis();
            }
            shown += (progress - shown) * 0.1f;
            render(mc, alpha, fadeOutStart > -1L ? 1f : shown, Util.getMillis() - first);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            DeutschQuest.LOGGER.warn("[client] the start-up screen could not be drawn; the game's own stays ({})", e.toString());
        }
    }

    private static void render(Minecraft mc, float alpha, float progress, long since) {
        Window w = mc.getWindow();
        int width = w.getGuiScaledWidth();
        int height = w.getGuiScaledHeight();
        // the game's overlay has left its own projection behind: put the one of the interface back
        float far = ForgeHooksClient.getGuiFarPlane();
        RenderSystem.setProjectionMatrix(new org.joml.Matrix4f().setOrtho(0f, (float) (w.getWidth() / w.getGuiScale()), (float) (w.getHeight() / w.getGuiScale()), 0f, 1000f, far), VertexSorting.ORTHOGRAPHIC_Z);
        var mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        mv.translate(0.0, 0.0, 1000.0f - far);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        try {
            int a = (int) (255 * alpha) << 24;
            g.fill(0, 0, width, height, a | 0x0B0A12);
            if (alpha > 0.99f) {
                Pictures.draw(g, Pictures.LOADING, 1f);
            }
            g.fillGradient(0, 0, width, height, ((int) (0xAA * alpha) << 24) | 0x050510, ((int) (0xEE * alpha) << 24) | 0x050510);
            int cx = width / 2;
            int cy = height / 2;
            text(g, "DEUTSCHQUEST", cx, cy - 40, 3f, GOLD, alpha);
            text(g, "Spiel wird geladen", cx, cy - 12, 1f, 0xFFFFFF, alpha);
            int bw = Math.min(220, width - 40);
            int x0 = cx - bw / 2;
            g.fill(x0 - 1, cy + 4, x0 + bw + 1, cy + 12, a | 0x3A3A44);
            g.fill(x0, cy + 5, x0 + bw, cy + 11, a | 0x14141C);
            g.fill(x0, cy + 5, x0 + (int) (bw * Mth.clamp(progress, 0f, 1f)), cy + 11, a | GOLD);
            text(g, Math.round(Mth.clamp(progress, 0f, 1f) * 100) + "%", cx, cy + 18, 1f, 0x888899, alpha);
            g.flush();
        } finally {
            mv.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
        if (System.getProperty("dq.probe.boot") != null && since > shots * 1500L + 300) {
            shots++;
            DeutschQuest.LOGGER.info("[boot] frame {} alpha {} progress {} level {} screen {}", shots, alpha, progress, mc.level != null, mc.screen);
            net.minecraft.client.Screenshot.grab(new java.io.File(System.getProperty("dq.probe.boot")), "boot_" + shots + "_" + (int) (progress * 100) + ".png", mc.getMainRenderTarget(), c -> { });
        }
    }

    private static int shots;

    // ---- text from the game's own font picture ----

    /** Reads the game's ascii font picture from the game's files (the font is not loaded yet) and measures every letter. */
    private static void loadFont(Minecraft mc) {
        fontTried = true;
        try (InputStream in = mc.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, new ResourceLocation("textures/font/ascii.png")).get()) {
            NativeImage img = NativeImage.read(in);
            for (int ch = 0; ch < 256; ch++) {
                int cx = (ch % 16) * 8;
                int cy = (ch / 16) * 8;
                int wd = 0;
                for (int x = 0; x < 8; x++) {
                    for (int y = 0; y < 8; y++) {
                        if (((img.getPixelRGBA(cx + x, cy + y) >>> 24) & 0xFF) > 0) {
                            wd = x + 1;
                        }
                    }
                }
                WIDTH[ch] = ch == ' ' ? 3 : wd;
            }
            mc.getTextureManager().register(FONT, new DynamicTexture(img));
            fontOk = true;
        } catch (Exception | LinkageError e) {
            DeutschQuest.LOGGER.warn("[client] the start-up font could not be read ({}); only the bar is drawn", e.toString());
        }
    }

    private static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) {
            w += WIDTH[c & 0xFF] + 1;
        }
        return w - 1;
    }

    /** Centred text at x, scaled, with colour (rgb) and opacity. Letters outside plain ASCII are left out. */
    private static void text(GuiGraphics g, String s, int cx, int y, float scale, int rgb, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        if (!fontTried) {
            loadFont(mc);
        }
        if (!fontOk) {
            return;
        }
        int x = Math.round(cx - width(s) * scale / 2f);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
        int px = 0;
        for (char c : s.toCharArray()) {
            int ch = c & 0xFF;
            int w = WIDTH[ch];
            if (w > 0) {
                g.blit(FONT, px, 0, (ch % 16) * 8, (ch / 16) * 8, w, 8, 128, 128);
            }
            px += w + 1;
        }
        g.setColor(1f, 1f, 1f, 1f);
        g.pose().popPose();
    }
}
