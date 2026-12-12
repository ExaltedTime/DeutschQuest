package dev.deutschquest.rogue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.LlmService;
import dev.deutschquest.Panel;
import dev.deutschquest.Net;
import dev.deutschquest.Platform;
import dev.deutschquest.Settings;
import dev.deutschquest.llm.Verdict;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Prüfstand: a hut in the camp for trying out the language model. You can judge your own explanation of a sample enchantment and see the verdict of the model
 * next to the keyword check, or run the whole set of known answers (rogue/bench.tsv) and see how often the active backend agrees with the expected verdict.
 */
public final class Bench {
    record Sample(String id, Verdict expected, String text) {}

    private static final List<Sample> SAMPLES = new ArrayList<>();
    private static boolean loaded;

    private Bench() {}

    static synchronized List<Sample> samples() {
        if (!loaded) {
            loaded = true;
            try (InputStream in = Bench.class.getResourceAsStream("/data/deutschquest/deutschquest/rogue/bench.tsv")) {
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (line.isBlank() || line.startsWith("#")) {
                            continue;
                        }
                        String[] f = line.split("\\|", 3);
                        if (f.length == 3) {
                            SAMPLES.add(new Sample(f[0].strip(), Verdict.parse(f[1]), f[2].strip()));
                        }
                    }
                }
            } catch (java.io.IOException e) {
                DeutschQuest.LOGGER.warn("[rogue] bench answers not read: {}", e.toString());
            }
        }
        return SAMPLES;
    }

    public static void open(ServerPlayer p, RogueData d) {
        Panel pn = Panel.of(Component.literal("Prüfstand")).sub(Ui.gray(LlmService.statusLine()))
                .text(Ui.gray("Hier siehst du, wie gut die Prüfung deutscher Texte arbeitet. Das Sprachmodell richtest du unten ein."))
                .card(Ui.icon(net.minecraft.world.item.Items.WRITABLE_BOOK), Ui.white("Eigene Erklärung prüfen lassen"), Ui.aqua("Probe"),
                        Ui.gray("Beschreibe eine Verzauberung und sieh, was das Sprachmodell und die Stichwort-Prüfung dazu sagen."))
                .card(Ui.icon(net.minecraft.world.item.Items.COMPARATOR), Ui.white("Testlauf mit bekannten Antworten"), Ui.aqua(samples().size() + " Antworten"),
                        Ui.gray("Lässt alle Beispielantworten prüfen und zeigt, wie oft das Urteil mit dem erwarteten übereinstimmt."))
                .card(Ui.icon(net.minecraft.world.item.Items.ENDER_EYE), Ui.white("Sprachmodell einrichten"), Ui.aqua("KI"),
                        Ui.gray("Backend wählen, Schlüssel eingeben, Verbindung testen."))
                .button("Schließen", 0).build();
        Net.panel(p, pn, i -> {
            switch (i) {
                case 0 -> pickEnchant(p, d);
                case 1 -> run(p, d);
                case 2 -> AiSetup.open(p, () -> open(p, d));
                default -> { }
            }
        });
    }

    private static List<String> sampleEnchants() {
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (Sample s : samples()) {
            seen.put(s.id(), true);
        }
        return new ArrayList<>(seen.keySet());
    }

    private static void pickEnchant(ServerPlayer p, RogueData d) {
        List<String> ids = sampleEnchants();
        Panel.Builder pb = Panel.of(Component.literal("Welche Verzauberung beschreibst du?")).sub(Ui.gray("Du beschreibst, das Ergebnis siehst du danach"));
        for (String id : ids) {
            pb.card(Ui.icon(net.minecraft.world.item.Items.ENCHANTED_BOOK), Ui.white(Enchants.name(id)), Component.empty());
        }
        pb.button("Zurück", 0);
        Net.panel(p, pb.build(), i -> {
            if (i < 0) {
                return;
            }
            if (i >= ids.size()) {
                open(p, d);
                return;
            }
            String id = ids.get(i);
            Net.write(p, "Prüfstand", List.of(Component.literal("Beschreibe auf Deutsch, was „" + Enchants.name(id) + "“ bewirkt.").withStyle(ChatFormatting.GOLD)), 1, 80, "", (action, text) -> {
                if (action != 0 || text == null) {
                    open(p, d);
                    return;
                }
                Enchants.Info info = Enchants.info(id);
                List<String> kw = info == null ? List.of() : info.keywords();
                Judge.judge(p, "bench:" + id, "Der Spieler beschreibt auf Deutsch, was die Verzauberung bewirkt.", Enchants.name(id) + ": " + (info == null ? "" : info.description()), text, kw, res -> {
                    Judge.Result loc = Judge.local(text, kw, "");
                    List<Component> out = new ArrayList<>();
                    out.add(Component.literal("Ergebnis").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    out.add(Component.literal("Dein Text: " + text).withStyle(ChatFormatting.WHITE));
                    out.add(line("Geprüft von", res.backend() + (res.model() ? " · " + res.millis() + " ms · " + res.tokens() + " Tokens" : "")));
                    out.add(line("Urteil", verdict(res.verdict()) + " (Aufgabe " + res.score() + "/4)" + (res.accepted() ? " – würde die Verzauberung freischalten" : "")));
                    if (!res.explanation().isBlank()) {
                        out.add(Component.literal(res.explanation()).withStyle(ChatFormatting.GRAY));
                    }
                    if (!res.corrected().isBlank()) {
                        out.add(line("Korrekturvorschlag", res.corrected()));
                    }
                    out.add(line("Stichwort-Prüfung zum Vergleich", verdict(loc.verdict()) + (loc.verdict() == res.verdict() ? " (gleich)" : " (anders)")));
                    Ui.result(p, out.get(0), out.subList(1, out.size()), () -> open(p, d));
                });
            });
        });
    }

    private static Component line(String k, String v) {
        return Component.literal(k + ": ").withStyle(ChatFormatting.AQUA).append(Component.literal(v).withStyle(ChatFormatting.WHITE));
    }

    static String verdict(Verdict v) {
        return switch (v) {
            case CORRECT -> "richtig";
            case PARTIAL -> "teilweise";
            case INCORRECT -> "falsch";
            case UNCERTAIN -> "unsicher";
        };
    }

    // ------------------------------------------------------------------ the whole set

    private static final class Tally {
        int n;
        int agree;
        int model;
        int fallback;
        int accepted;
        long ms;
        int tokens;
        final List<String> misses = new ArrayList<>();
    }

    private static void run(ServerPlayer p, RogueData d) {
        List<Sample> all = samples();
        if (all.isEmpty()) {
            Ui.result(p, Component.literal("Keine Antworten"), List.of(Ui.white("Keine bekannten Antworten gefunden.")), () -> open(p, d));
            return;
        }
        Msg(p, "Testlauf läuft: 0 von " + all.size());
        step(p, d, all, 0, new Tally());
    }

    private static void Msg(ServerPlayer p, String s) {
        dev.deutschquest.Msg.actionbar(p, Component.literal(s).withStyle(ChatFormatting.AQUA));
    }

    private static void step(ServerPlayer p, RogueData d, List<Sample> all, int i, Tally t) {
        if (i >= all.size()) {
            report(p, d, all, t);
            return;
        }
        Sample s = all.get(i);
        Enchants.Info info = Enchants.info(s.id());
        List<String> kw = info == null ? List.of() : info.keywords();
        Judge.judge(p, "bench:" + s.id(), "Der Spieler beschreibt auf Deutsch, was die Verzauberung bewirkt.", Enchants.name(s.id()) + ": " + (info == null ? "" : info.description()),
                s.text(), kw, res -> {
                    t.n++;
                    if (res.model()) {
                        t.model++;
                    } else {
                        t.fallback++;
                    }
                    t.ms += res.millis();
                    t.tokens += res.tokens();
                    if (res.verdict() == s.expected()) {
                        t.agree++;
                    } else if (t.misses.size() < 40) {
                        t.misses.add(Enchants.name(s.id()) + ": erwartet " + verdict(s.expected()) + ", bekommen " + verdict(res.verdict()) + " – „" + s.text() + "“");
                    }
                    Msg(p, "Testlauf läuft: " + (i + 1) + " von " + all.size());
                    step(p, d, all, i + 1, t);
                });
    }

    private static void report(ServerPlayer p, RogueData d, List<Sample> all, Tally t) {
        String backend = Settings.llmBackend;
        int pct = t.n == 0 ? 0 : Math.round(100f * t.agree / t.n);
        List<Component> out = new ArrayList<>();
        out.add(Component.literal("Testlauf: " + t.agree + " von " + t.n + " Urteilen wie erwartet (" + pct + " %)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        out.add(line("Backend", backend + " · vom Sprachmodell beurteilt: " + t.model + " · Stichwort-Prüfung (Ersatz): " + t.fallback));
        if (t.model > 0) {
            out.add(line("Mittlere Antwortzeit", (t.ms / t.model) + " ms · " + t.tokens + " Tokens insgesamt"));
        } else {
            out.add(Component.literal("Es hat kein Sprachmodell geantwortet: Das Ergebnis zeigt nur die Stichwort-Prüfung.").withStyle(ChatFormatting.YELLOW));
        }
        out.add(Component.literal("Die erwarteten Urteile stammen aus rogue/bench.tsv und sind eine erste Einschätzung, keine Muttersprachler-Prüfung.").withStyle(ChatFormatting.GRAY));
        int shown = 0;
        for (String m : t.misses) {
            if (shown++ >= 4) {
                break;
            }
            out.add(Component.literal("• " + m).withStyle(ChatFormatting.RED));
        }
        if (t.misses.size() > 4) {
            out.add(Component.literal("… und " + (t.misses.size() - 4) + " weitere (alle in bench-report.txt)").withStyle(ChatFormatting.GRAY));
        }
        try {
            Path f = Platform.configDir().resolve("deutschquest").resolve("bench-report.txt");
            List<String> lines = new ArrayList<>();
            lines.add("Prüfstand-Testlauf, Backend " + backend.toLowerCase(Locale.ROOT) + ": " + t.agree + " von " + t.n + " wie erwartet (" + pct + " %)");
            lines.add("vom Sprachmodell beurteilt: " + t.model + ", Ersatz-Prüfung: " + t.fallback + ", Tokens: " + t.tokens);
            lines.addAll(t.misses);
            Files.createDirectories(f.getParent());
            Files.write(f, lines, StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            DeutschQuest.LOGGER.warn("[rogue] could not write bench-report.txt: {}", e.toString());
        }
        Ui.result(p, out.get(0), out.subList(1, out.size()), () -> open(p, d));
    }
}
