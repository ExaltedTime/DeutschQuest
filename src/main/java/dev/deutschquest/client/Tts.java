package dev.deutschquest.client;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import dev.deutschquest.voice.SpeechCommand;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Reads German text aloud with the computer's own voice (nothing is uploaded). Windows: the installed System.Speech voice with a German culture, through PowerShell;
 * macOS: the "Anna" voice through {@code say}. If no German voice exists the player gets a clear message in the chat and can use the text transcript instead.
 */
final class Tts {
    private static Process current;

    private Tts() {}

    static synchronized void speak(String text, int rate) {
        stop();
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String> cmd;
        String stdin;
        if (os.contains("win")) {
            cmd = SpeechCommand.command();
            stdin = SpeechCommand.stdin(text, rate);
        } else if (os.contains("mac")) {
            cmd = List.of("say", "-v", "Anna", "-r", String.valueOf(170 + rate * 8));
            stdin = text.length() > SpeechCommand.MAX_CHARS ? text.substring(0, SpeechCommand.MAX_CHARS) : text;
        } else {
            say("Vorlesen ist nur unter Windows und macOS eingerichtet. Wählen Sie „Text lesen (Hilfe)“.");
            return;
        }
        boolean windows = os.contains("win");
        Thread t = new Thread(() -> {
            try {
                Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                synchronized (Tts.class) {
                    current = p;
                }
                try (OutputStream out = p.getOutputStream()) {
                    out.write(stdin.getBytes(StandardCharsets.UTF_8));
                }
                p.getInputStream().readAllBytes();
                int code = p.waitFor();
                if (code != 0 && p == current) {
                    say(windows ? SpeechCommand.explain(code) : "Die deutsche Stimme „Anna“ ist nicht installiert (Systemeinstellungen > Bedienungshilfen > Gesprochene Inhalte).");
                }
            } catch (Exception e) {
                say("Das Vorlesen ist auf diesem Computer nicht möglich. Wählen Sie „Text lesen (Hilfe)“.");
            }
        }, "DeutschQuest-Tts");
        t.setDaemon(true);
        t.start();
    }

    static synchronized void stop() {
        if (current != null) {
            current.destroy();
            current = null;
        }
    }

    private static void say(String msg) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.YELLOW), false);
            }
        });
    }
}
