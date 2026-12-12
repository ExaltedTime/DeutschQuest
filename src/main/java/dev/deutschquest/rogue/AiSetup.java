package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DqConfig;
import dev.deutschquest.LlmService;
import dev.deutschquest.Msg;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * The menu for the language model, so nobody has to edit files: choose the backend, type the key (single-player only, the key goes straight into an owner-only file on this
 * computer and is never sent anywhere but to the provider), and test the connection with a plain-language result.
 */
public final class AiSetup {
    private AiSetup() {}

    private static final String[] IDS = {"OFF", "CLOUD", "LOCAL", "TEST"};

    public static void open(ServerPlayer p, Runnable back) {
        boolean single = p.getServer().isSingleplayer();
        String cur = Settings.llmBackend;
        Panel.Builder b = Panel.of(Component.literal("Sprachmodell (KI)")).sub(status(cur))
                .text(Ui.gray("Die KI beurteilt deine deutschen Texte. Ohne sie zählt nur, ob die wichtigen Wörter vorkommen."))
                .card(Ui.icon(Items.BARRIER), Ui.white("Aus"), tag(cur, "OFF"), Ui.gray("Nur Stichwort-Prüfung, nichts wird gesendet."))
                .card(Ui.icon(Items.ENDER_EYE), Ui.white("Groq (online)"), tag(cur, "CLOUD"), Ui.gray("Braucht einen Schlüssel von console.groq.com."))
                .card(Ui.icon(Items.COMMAND_BLOCK), Ui.white("Lokal (zum Beispiel Ollama)"), tag(cur, "LOCAL"), Ui.gray("Ein Modell auf diesem Rechner."))
                .card(Ui.icon(Items.REDSTONE_TORCH), Ui.white("Test"), tag(cur, "TEST"), Ui.gray("Ersatz ohne Netz, nur zum Ausprobieren."));
        List<Runnable> actions = new ArrayList<>();
        if ("CLOUD".equals(cur) && LlmService.secrets().fromEnv()) {
            b.text(Ui.green("Der Schlüssel kommt aus der Umgebungsvariable GROQ_API_KEY. Mehr ist nicht nötig."));
        } else if (single && "CLOUD".equals(cur)) {
            b.button(LlmService.secrets().key().isPresent() ? "Schlüssel ersetzen" : "Schlüssel eingeben", 3);
            actions.add(() -> open(p, back)); // the client has stored the key; show the new state
        } else if (!single && "CLOUD".equals(cur)) {
            b.text(Ui.yellow("Auf einem Server wird der Schlüssel nicht im Spiel eingegeben: Setze GROQ_API_KEY auf dem Server oder lege config/deutschquest/groq.key dort an."));
        }
        b.button("Verbindung testen", 1);
        actions.add(() -> test(p, back));
        b.button("Zurück", 0);
        actions.add(back);
        Net.panel(p, b.build(), i -> {
            if (i < 0) {
                return;
            }
            if (i < IDS.length) {
                DqConfig.setBackend(IDS[i]);
                open(p, back);
                return;
            }
            int k = i - IDS.length;
            if (k < actions.size()) {
                actions.get(k).run();
            }
        });
    }

    private static Component status(String cur) {
        return switch (cur) {
            case "CLOUD" -> LlmService.secrets().key().isPresent() ? Ui.green("Groq · Schlüssel aus " + (LlmService.secrets().fromEnv() ? "GROQ_API_KEY" : "groq.key")) : Ui.red("Groq · Schlüssel fehlt");
            case "LOCAL" -> Ui.aqua("Lokal · " + Settings.llmModel);
            case "TEST" -> Ui.yellow("Testmodus");
            default -> Ui.gray("Aus · nur Stichwort-Prüfung");
        };
    }

    private static Component tag(String cur, String me) {
        return cur.equals(me) ? Ui.green("gewählt ✔") : Ui.gray("wählen");
    }

    private static void test(ServerPlayer p, Runnable back) {
        Msg.actionbarAlways(p, Component.literal("Verbindung wird getestet …").withStyle(ChatFormatting.AQUA));
        var server = p.getServer();
        LlmService.check(text -> server.execute(() -> {
            boolean ok = text.startsWith("Verbindung steht") || text.startsWith("Testmodus");
            Ui.result(p, Component.literal(ok ? "Das funktioniert" : "Das funktioniert noch nicht").withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED),
                    List.of(Ui.white(text)), () -> open(p, back));
        }));
    }
}
