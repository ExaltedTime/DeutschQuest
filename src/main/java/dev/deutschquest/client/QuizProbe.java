package dev.deutschquest.client;

import java.lang.reflect.Method;
import java.io.File;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import dev.deutschquest.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Development aid, off unless the game is started with {@code -Ddq.probe=true}: asks one question, answers it and writes to the log whether the game stayed
 * paused while the next screen was on its way. Not used in normal play.
 */
@Mod.EventBusSubscriber(modid = "deutschquest", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class QuizProbe {
    private static final boolean ON = Boolean.getBoolean("dq.probe") || System.getProperty("dq.probe.layout") != null;
    private static int ticks = 0;
    private static int phase = 0;
    private static int since = 0;
    private static Screen last;

    private QuizProbe() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (!ON || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        ticks++;
        String shotDir = System.getProperty("dq.probe.layout");
        if (shotDir != null) { // layout check: an answer screen with a second button, photographed
            if (ticks == 250) {
                Net.clientQuestion.accept(new Net.Question(List.of(Component.literal(" "), Component.literal("✔ Richtig!").withStyle(net.minecraft.ChatFormatting.GREEN, net.minecraft.ChatFormatting.BOLD),
                        Component.literal("Regel: Nach \"dass\" steht das Verb am Ende."), Component.literal(" ")), List.of("Weiter", "Alle 3 wartenden Fundstücke jetzt durchgehen"), false));
            } else if (ticks == 330) {
                Screenshot.grab(new File(shotDir), "answer_two_buttons.png", mc.getMainRenderTarget(), c -> {});
            } else if (ticks == 380) {
                mc.stop();
            }
            return;
        }
        if (ticks == 240 && mc.getSingleplayerServer() != null) {
            var srv = mc.getSingleplayerServer();
            var profile = mc.player.getGameProfile();
            srv.execute(() -> srv.getPlayerList().op(profile)); // the test world has no cheats: make the player an operator so the quiz command is allowed
        }
        if (phase == 0 && ticks == 290) {
            mc.player.connection.sendCommand("deutsch quiz");
            System.out.println("[dq-probe] asked for a question");
            phase = 1;
        } else if (phase == 1 && mc.screen instanceof QuestionScreen qs) {
            System.out.println("[dq-probe] question open, paused=" + mc.isPaused() + " single=" + mc.hasSingleplayerServer());
            last = qs;
            if (Boolean.getBoolean("dq.probe.lose")) { // as if a container closing packet had closed it
                mc.setScreen(null);
                System.out.println("[dq-probe] screen closed from outside");
                phase = 2;
                return;
            }
            try {
                Method m = QuestionScreen.class.getDeclaredMethod("answer", String.class);
                m.setAccessible(true);
                m.invoke(qs, "1");
            } catch (ReflectiveOperationException ex) {
                ex.printStackTrace();
            }
            phase = 2;
        } else if (phase == 2) {
            since++;
            String name = mc.screen == null ? "none" : mc.screen.getClass().getSimpleName() + (mc.screen == last ? "(same)" : "(new)");
            System.out.println("[dq-probe] t+" + since + " screen=" + name + " paused=" + mc.isPaused());
            if (since >= 60) {
                mc.stop();
            }
        }
    }
}
