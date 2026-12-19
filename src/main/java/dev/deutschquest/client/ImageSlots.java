package dev.deutschquest.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Pictures from a folder the player points the mod at ({@code [rogue] imageFolder}): {@code loading*} for the start-up screen, {@code title*} for the main menu,
 * {@code menu*} for the other menus outside a world, {@code world*} for the screens that load or leave a world. A slot may have several files
 * (loading_1.png, loading_2.jpg ...); one of them is picked at random per slot and start. Files are read once, on the render thread, and a bad file is skipped with a log line.
 */
final class ImageSlots {
    static final String LOADING = "loading";
    static final String TITLE = "title";
    static final String MENU = "menu";
    static final String WORLD = "world";
    private static final List<String> EXT = List.of(".png", ".jpg", ".jpeg", ".bmp");
    private static final long MAX_BYTES = 64L << 20;
    private static final int MAX_SIDE = 8192;

    record Img(ResourceLocation texture, int w, int h) {}

    private static final Map<String, Img> LOADED = new HashMap<>();
    private static final Map<String, Boolean> TRIED = new HashMap<>();
    private static final Random RND = new Random();
    private static String folderOfLoaded = "";
    private static int serial;

    private ImageSlots() {}

    /** Forget everything that was read (the folder or the fit changed); the next use reads the folder again. */
    static void reset() {
        Minecraft mc = Minecraft.getInstance();
        for (Img i : LOADED.values()) {
            mc.getTextureManager().release(i.texture());
        }
        LOADED.clear();
        TRIED.clear();
    }

    static boolean enabled() {
        return !Settings.imageFolder.isBlank();
    }

    /** The picture of this slot, or null if the folder has none (or is not set). */
    static Img get(String slot) {
        if (!enabled()) {
            return null;
        }
        if (!folderOfLoaded.equals(Settings.imageFolder)) {
            reset();
            folderOfLoaded = Settings.imageFolder;
        }
        if (TRIED.put(slot, Boolean.TRUE) == null) {
            Img i = load(slot);
            if (i != null) {
                LOADED.put(slot, i);
            }
        }
        return LOADED.get(slot);
    }

    private static Path folder() {
        Path p = Path.of(Settings.imageFolder.trim());
        return p.isAbsolute() ? p : FMLPaths.GAMEDIR.get().resolve(p);
    }

    private static Img load(String slot) {
        Path dir = folder();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(Files::isRegularFile).forEach(f -> {
                String n = f.getFileName().toString().toLowerCase(Locale.ROOT);
                if (n.startsWith(slot) && EXT.stream().anyMatch(n::endsWith)) {
                    files.add(f);
                }
            });
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("[images] cannot read the folder {}: {}", dir, e.toString());
            return null;
        }
        files.sort(null);
        while (!files.isEmpty()) {
            Path f = files.remove(RND.nextInt(files.size()));
            Img i = read(slot, f);
            if (i != null) {
                DeutschQuest.LOGGER.info("[images] {}: {} ({}x{})", slot, f.getFileName(), i.w(), i.h());
                return i;
            }
        }
        return null;
    }

    private static Img read(String slot, Path f) {
        try {
            if (Files.size(f) > MAX_BYTES) {
                DeutschQuest.LOGGER.warn("[images] {} is larger than 64 MB and is skipped", f.getFileName());
                return null;
            }
            try (InputStream in = Files.newInputStream(f)) {
                NativeImage img = NativeImage.read(in);
                if (img.getWidth() > MAX_SIDE || img.getHeight() > MAX_SIDE) {
                    DeutschQuest.LOGGER.warn("[images] {} is larger than {} pixels on a side and is skipped", f.getFileName(), MAX_SIDE);
                    img.close();
                    return null;
                }
                int w = img.getWidth();
                int h = img.getHeight();
                DynamicTexture tex = new DynamicTexture(img);
                ResourceLocation id = new ResourceLocation(DeutschQuest.MOD_ID, "userimage/" + slot + "_" + (serial++));
                Minecraft.getInstance().getTextureManager().register(id, tex);
                tex.setFilter(true, false);
                return new Img(id, w, h);
            }
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("[images] {} could not be read and is skipped: {}", f.getFileName(), e.toString());
            return null;
        }
    }

    /** Draws the picture over the whole screen (the gui's width and height) with the configured fit; false if the slot has no picture. */
    static boolean draw(GuiGraphics g, String slot, float alpha) {
        Img i = get(slot);
        if (i == null) {
            return false;
        }
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        ImageFit.Mode mode = ImageFit.Mode.parse(Settings.imageFit);
        if (mode == ImageFit.Mode.CONTAIN) {
            g.fill(0, 0, sw, sh, 0xFF000000);
        }
        ImageFit.Region r = ImageFit.compute(mode, i.w(), i.h(), sw, sh);
        RenderSystem.enableBlend();
        g.setColor(1f, 1f, 1f, Math.max(0f, Math.min(1f, alpha)));
        g.blit(i.texture(), r.x(), r.y(), r.w(), r.h(), r.u(), r.v(), r.uw(), r.vh(), i.w(), i.h());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        return true;
    }
}
