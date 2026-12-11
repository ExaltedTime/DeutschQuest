package dev.deutschquest.client;

import net.minecraft.client.Screenshot;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Development aid, off unless the game is started with {@code -Ddq.shot.dir=<folder>}: once a world is loaded it opens the FTB quest book, selects
 * each chapter named in {@code -Ddq.shot.chapters=a,b,c} (or "all"), saves a picture of the screen to the folder and quits. Used to look at the
 * quest book on a machine with a software renderer. Uses reflection, so FTB Quests is not needed to compile the mod.
 */
@Mod.EventBusSubscriber(modid = "deutschquest", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShotHook {
    private static final String DIR = System.getProperty("dq.shot.dir");
    private static int ticks = 0;
    private static int step = -1;
    private static int wait = 0;
    private static boolean grabNow = false;
    private static int frames = 0;
    private static List<Object> chapters;
    private static Object screen;

    private ShotHook() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (DIR == null || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (++ticks < Integer.getInteger("dq.shot.start", 250)) {
            return;
        }
        try {
            if (step == -1) {
                Class<?> qf = Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile");
                Object inst = qf.getField("INSTANCE").get(null);
                if (inst == null) {
                    return;
                }
                List<?> all = (List<?>) inst.getClass().getMethod("getAllChapters").invoke(inst);
                String want = System.getProperty("dq.shot.chapters", "all");
                chapters = new ArrayList<>();
                for (Object c : all) {
                    String fn = (String) c.getClass().getMethod("getFilename").invoke(c);
                    if (want.equals("all") || List.of(want.split(",")).contains(fn)) {
                        chapters.add(c);
                    }
                }
                screen = qf.getMethod("openGui").invoke(null);
                long win = mc.getWindow().getWindow();
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(win, mc.getWindow().getWidth() - 4, mc.getWindow().getHeight() - 4); // park the mouse in a corner: no tooltip
                step = 0;
                wait = 30;
                return;
            }
            if (wait-- > 0) {
                return;
            }
            if (step >= chapters.size()) {
                mc.stop();
                return;
            }
            Object ch = chapters.get(step);
            Class<?> qfc = Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile");
            Object qfi = qfc.getField("INSTANCE").get(null);
            java.util.Optional<?> cur0 = (java.util.Optional<?>) qfc.getMethod("getQuestScreen").invoke(qfi);
            if (cur0.isPresent() && mc.screen != null) {
                screen = cur0.get(); // the screen that is open now: never open a second one (its start-up would reset the chapter)
            } else {
                screen = qfc.getMethod("openGui").invoke(null);
                wait = 40;
                return;
            }
            Method sel = screen.getClass().getMethod("selectChapter", ch.getClass());
            sel.invoke(screen, ch);
            Integer zoom = Integer.getInteger("dq.shot.zoom");
            if (zoom != null) {
                java.lang.reflect.Field zf = screen.getClass().getDeclaredField("zoom");
                zf.setAccessible(true);
                zf.setInt(screen, zoom);
                Object panel = screen.getClass().getField("questPanel").get(screen);
                panel.getClass().getMethod("refreshWidgets").invoke(panel);
                panel.getClass().getMethod("resetScroll").invoke(panel);
            }
            java.lang.reflect.Field sc = screen.getClass().getDeclaredField("selectedChapter");
            sc.setAccessible(true);
            Object cur = sc.get(screen);
            System.out.println("[dq-shot] chapter " + ch.getClass().getMethod("getFilename").invoke(ch) + " selected=" + (cur == ch) + " zoom=" + screen.getClass().getMethod("getZoom").invoke(screen));
            wait = 1_000_000; // the picture is taken by the render hook after enough frames
            frames = 0;
            grabNow = true;
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), mc.getWindow().getWidth() - 4, mc.getWindow().getHeight() - 4);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            System.err.println("[dq-shot] " + ex);
            ex.printStackTrace();
            mc.stop();
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent e) {
        if (DIR == null || e.phase != TickEvent.Phase.END || !grabNow) {
            return;
        }
        if (++frames < Integer.getInteger("dq.shot.frames", 15)) {
            return;
        }
        grabNow = false;
        try {
            Object ch = chapters.get(step);
            String fn = (String) ch.getClass().getMethod("getFilename").invoke(ch);
            Minecraft mc = Minecraft.getInstance();
            File dir = new File(DIR);
            dir.mkdirs();
            Screenshot.grab(dir, String.format("%02d_%s.png", step, fn), mc.getMainRenderTarget(), c -> {});
            step++;
            wait = 2;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            ex.printStackTrace();
        }
    }
}
