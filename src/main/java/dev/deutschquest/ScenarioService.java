package dev.deutschquest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.deutschquest.learning.Attempt;
import dev.deutschquest.learning.Modality;
import dev.deutschquest.learning.Skills;
import dev.deutschquest.llm.EvalRequest;
import dev.deutschquest.llm.Feedback;
import dev.deutschquest.llm.LlmGateway;
import dev.deutschquest.llm.PlayPacer;
import dev.deutschquest.scenario.LocalRubric;
import dev.deutschquest.scenario.RewardPolicy;
import dev.deutschquest.scenario.Scenario;
import dev.deutschquest.scenario.ScenarioSession;
import dev.deutschquest.scenario.ScenarioValidator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Runs multi-stage scenarios (the first is "Der Rat der Grenzstadt") on the server. A scenario is data; the state machine ({@link ScenarioSession}) decides what happens next;
 * written answers are judged by the LLM gateway when it is available and by the local rubric otherwise. A failed or paced model call is never a penalty: the stage is judged
 * locally and the player continues. The game hops back onto the server thread before touching any state, and drops an answer that is no longer current.
 */
public final class ScenarioService {
    private static final Map<String, Scenario> SCENARIOS = new HashMap<>();
    private static final Map<UUID, ScenarioSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, String> DRAFTS = new HashMap<>();
    private static final Set<String> SEEN = new HashSet<>();
    private static final String LESEHALLE = "deutschquest:lesehalle";

    private ScenarioService() {}

    // ------------------------------------------------------------------ loading

    public static void load() {
        SCENARIOS.clear();
        for (String file : new String[] {"council"}) {
            try (var in = ScenarioService.class.getResourceAsStream("/data/deutschquest/deutschquest/scenarios/" + file + ".json")) {
                Scenario sc = Scenario.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                List<String> problems = ScenarioValidator.validate(sc, LlmService.allowedTags());
                if (problems.isEmpty()) {
                    SCENARIOS.put(sc.id, sc);
                } else {
                    DeutschQuest.LOGGER.warn("Scenario {} rejected: {}", file, problems);
                }
            } catch (Exception e) {
                DeutschQuest.LOGGER.warn("Could not load scenario {}: {}", file, e.toString());
            }
        }
        DeutschQuest.LOGGER.info("Scenarios loaded: {}", SCENARIOS.keySet());
    }

    private static Scenario council() {
        return SCENARIOS.get("rat-der-grenzstadt");
    }

    public static void forget(UUID id) {
        SESSIONS.remove(id);
        DRAFTS.remove(id);
        SEEN.removeIf(k -> k.startsWith(id.toString()));
    }

    // ------------------------------------------------------------------ entry points

    /** The lectern in the Lesehalle holds the council protocol. Returns a result if the click was handled. */
    public static InteractionResult onLectern(ServerPlayer p, Level world, BlockPos pos) {
        if (council() == null || p.isShiftKeyDown() || !world.getBlockState(pos).is(Blocks.LECTERN) || !Lore.insideStructure(p, LESEHALLE)) {
            return null;
        }
        if (Quiz.hasPending(p.getUUID()) || Net.hasDialog(p.getUUID())) {
            return InteractionResult.SUCCESS;
        }
        offer(p);
        return InteractionResult.SUCCESS;
    }

    public static boolean active(ServerPlayer p) {
        return session(p) != null;
    }

    private static ScenarioSession session(ServerPlayer p) {
        ScenarioSession s = SESSIONS.get(p.getUUID());
        if (s == null && council() != null) {
            String saved = DeutschQuest.data(p).scenarioState;
            if (saved != null && !saved.isEmpty()) {
                s = ScenarioSession.fromJson(saved, council());
                if (s != null && !s.finished()) {
                    SESSIONS.put(p.getUUID(), s);
                } else {
                    s = null;
                }
            }
        }
        return s;
    }

    private static void save(ServerPlayer p, ScenarioSession s) {
        DeutschQuest.data(p).scenarioState = s.finished() ? "" : s.toJson();
    }

    public static void offer(ServerPlayer p) {
        Scenario sc = council();
        PlayerData d = DeutschQuest.data(p);
        if (sc == null || d.ghost) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(sc.title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Auf dem Lesepult liegt das Ratsprotokoll der Grenzstadt Eisenhain. Der Rat bittet um ein Gutachten: Soll die Siedlung ihre Vorräte teilen, während die Nachbarn hungern? "
                + "Sie lesen, entscheiden, begründen schriftlich, antworten auf einen Einwand und fassen am Ende beide Standpunkte zusammen. Das dauert etwa eine Viertelstunde und lässt sich jederzeit unterbrechen.").withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(LlmService.statusLine()).withStyle(ChatFormatting.DARK_GRAY));
        ScenarioSession active = session(p);
        List<String> opts = new ArrayList<>();
        if (active != null) {
            opts.add("Weiterspielen");
            opts.add("Von vorn beginnen");
        } else {
            opts.add(d.scenariosDone.contains(sc.id) ? "Noch einmal spielen (ohne neue Belohnung)" : "Beginnen");
        }
        opts.add("Später");
        Net.dialog(p, lines, opts, idx -> {
            if (idx < 0 || idx == opts.size() - 1) {
                return;
            }
            if (active != null && idx == 0) {
                step(p);
                return;
            }
            ScenarioSession fresh = new ScenarioSession(sc);
            SESSIONS.put(p.getUUID(), fresh);
            DRAFTS.remove(p.getUUID());
            save(p, fresh);
            step(p);
        });
    }

    // ------------------------------------------------------------------ the state machine, one stage at a time

    private static void pause(ServerPlayer p) {
        ScenarioSession s = SESSIONS.get(p.getUUID());
        if (s != null) {
            save(p, s);
        }
        p.sendSystemMessage(Msg.bi("Der Rat wartet. Fortsetzen: Taste K > Szenario, oder das Lesepult in der Lesehalle.", "The council waits. Continue with K > scenario, or the lectern.", ChatFormatting.YELLOW));
    }

    public static void resume(ServerPlayer p) {
        if (session(p) != null) {
            step(p);
        } else {
            p.sendSystemMessage(Msg.bi("Kein Szenario läuft. Das Ratsprotokoll liegt in der Lesehalle.", "No scenario running. The protocol is in the Lesehalle.", ChatFormatting.YELLOW));
        }
    }

    private static void step(ServerPlayer p) {
        ScenarioSession s = session(p);
        if (s == null || Quiz.hasPending(p.getUUID())) {
            return;
        }
        save(p, s);
        if (s.finished()) {
            return;
        }
        String ev = s.lastEventText();
        String evKey = p.getUUID() + ":" + s.stageIndex();
        if (ev != null && SEEN.add(evKey)) {
            info(p, List.of(Component.literal("Eilmeldung").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), Component.literal(ev).withStyle(ChatFormatting.WHITE)), () -> step(p));
            return;
        }
        Scenario.Stage st = s.stage();
        switch (st.type()) {
            case READ -> readStage(p, s, st);
            case DECIDE -> decideStage(p, s, st);
            case WRITE -> writeStage(p, s, st);
            case RESOLVE -> resolveStage(p, s);
            default -> pause(p);
        }
    }

    private static void info(ServerPlayer p, List<Component> lines, Runnable then) {
        if (!Net.dialog(p, lines, List.of("Weiter"), idx -> {
            if (idx >= 0) {
                then.run();
            } else {
                pause(p);
            }
        })) {
            lines.forEach(p::sendSystemMessage);
            then.run();
        }
    }

    private static void readStage(ServerPlayer p, ScenarioSession s, Scenario.Stage st) {
        String key = p.getUUID() + ":text:" + s.stageIndex();
        if (s.readDone()) {
            s.finishRead();
            step(p);
            return;
        }
        if (SEEN.add(key)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(s.scenario().title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            st.textDe().forEach(t -> lines.add(Component.literal(t).withStyle(ChatFormatting.WHITE)));
            lines.add(Component.literal("Lesen Sie genau: Gleich folgen drei kurze Rechenfragen zum Protokoll.").withStyle(ChatFormatting.AQUA));
            info(p, lines, () -> step(p));
            return;
        }
        Scenario.Question q = s.currentQuestion();
        List<Component> lines = List.of(Component.literal("Frage zum Protokoll").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.literal(q.text()).withStyle(ChatFormatting.WHITE),
                Component.literal("Tippen Sie eine Zahl.").withStyle(ChatFormatting.GRAY));
        boolean ok = Net.textDialog(p, lines, text -> {
            if (text == null) {
                pause(p);
                return;
            }
            String digits = text.replaceAll("[^0-9-]", "");
            int v;
            try {
                v = Integer.parseInt(digits);
            } catch (NumberFormatException e) {
                v = Integer.MIN_VALUE;
            }
            ScenarioSession.Answer a = s.answerNumber(v);
            String hint = q.hintDe();
            String msg = switch (a) {
                case CORRECT -> "Richtig.";
                case WRONG -> "Nicht ganz. " + hint;
                case REVEALED -> "Die Antwort lautet " + q.answer() + ". " + hint;
            };
            ChatFormatting col = a == ScenarioSession.Answer.CORRECT ? ChatFormatting.GREEN : ChatFormatting.YELLOW;
            info(p, List.of(Component.literal(msg).withStyle(col)), () -> step(p));
        });
        if (!ok) {
            needClient(p);
        }
    }

    private static String situation(ScenarioSession s) {
        Map<String, Integer> v = s.variables();
        return "Vorrat " + v.get("stock") + " · Wochenbedarf " + v.get("need") + " · Hilfe " + v.get("aid") + " · Zukauf " + v.get("import") + " · Rationierung " + v.get("ration")
                + " → verfügbar " + v.get("food") + ", gebraucht " + v.get("need_eff") + ", Saldo " + (v.get("margin") >= 0 ? "+" : "") + v.get("margin");
    }

    private static void decideStage(ServerPlayer p, ScenarioSession s, Scenario.Stage st) {
        List<Component> lines = List.of(Component.literal(st.promptDe()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.literal(situation(s)).withStyle(ChatFormatting.GRAY));
        List<String> labels = st.options().stream().map(Scenario.Option::label).toList();
        boolean ok = Net.dialog(p, lines, labels, idx -> {
            if (idx < 0 || idx >= st.options().size()) {
                pause(p);
                return;
            }
            s.decide(st.options().get(idx).value());
            step(p);
        });
        if (!ok) {
            needClient(p);
        }
    }

    private static void needClient(ServerPlayer p) {
        p.sendSystemMessage(Msg.bi("Dieses Szenario braucht die DeutschQuest-Mod auf Ihrem Spiel (Bildschirm zum Schreiben).", "This scenario needs the DeutschQuest mod on your client (a writing screen).", ChatFormatting.RED));
    }

    private static void writeStage(ServerPlayer p, ScenarioSession s, Scenario.Stage st) {
        Scenario.Challenge ch = s.challenge();
        List<Component> lines = new ArrayList<>();
        if (ch != null) {
            lines.add(Component.literal(ch.textDe()).withStyle(ChatFormatting.RED));
        }
        lines.add(Component.literal(st.promptDe()).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(situation(s)).withStyle(ChatFormatting.DARK_GRAY));
        boolean ok = Net.write(p, s.scenario().title, lines, st.minWords(), st.maxWords(), DRAFTS.getOrDefault(p.getUUID(), ""), (action, text) -> {
            if (action == 1) {
                DRAFTS.put(p.getUUID(), text);
                pause(p);
                return;
            }
            if (!s.wordsInBounds(text)) {
                p.sendSystemMessage(Msg.bi("Der Text liegt nicht in den Wortgrenzen.", "The text is outside the word limits.", ChatFormatting.RED));
                DRAFTS.put(p.getUUID(), text);
                step(p);
                return;
            }
            DRAFTS.remove(p.getUUID());
            s.submitText(text);
            evaluate(p, s, st, ch, text);
        });
        if (!ok) {
            needClient(p);
        }
    }

    // ------------------------------------------------------------------ judging a written answer

    private static String facts(ScenarioSession s, Scenario.Stage st, Scenario.Challenge ch) {
        StringBuilder f = new StringBuilder();
        s.scenario().stages.get(0).textDe().forEach(t -> f.append(t).append('\n'));
        Map<String, Integer> v = s.variables();
        f.append("Entscheidungen im Rat: Hilfe an die Nachbarsiedlung ").append(v.get("aid")).append(" Einheiten, Zukauf ").append(v.get("import")).append(" Einheiten, Rationierung um ")
                .append(v.get("ration")).append(" Einheiten. Verfügbar ").append(v.get("food")).append(", benötigt ").append(v.get("need_eff")).append(".\n");
        if (v.get("import") == 0 && s.stageIndex() > s.scenario().stageIndex("event_road")) {
            f.append("Ein Erdrutsch hat die Handelsstraße verschüttet; kein Zukauf ist möglich.\n");
        }
        if (ch != null) {
            f.append("Einwand: ").append(ch.textDe()).append('\n');
        }
        return f.toString();
    }

    private static void evaluate(ServerPlayer p, ScenarioSession s, Scenario.Stage st, Scenario.Challenge ch, String text) {
        List<String> keywords = ch == null ? List.of() : ch.keywords();
        LlmGateway gw = LlmService.gateway();
        if (gw == null) {
            String why = !Settings.llmEnabled ? "KI-Feedback ist aus." : "Kein Schlüssel gefunden.";
            local(p, s, st, text, keywords, why);
            return;
        }
        Msg.actionbar(p, Component.literal("Ihr Text wird geprüft …").withStyle(ChatFormatting.AQUA));
        EvalRequest req = new EvalRequest(s.scenario().id + ":" + st.id() + ":" + UUID.randomUUID().toString().substring(0, 8), s.scenario().cefr, s.scenario().skills,
                st.promptDe() + (ch != null ? " Der Spieler soll auf diesen Einwand antworten: " + ch.textDe() : ""), facts(s, st, ch), st.rubric(), text);
        LlmGateway.Handle h = gw.evaluate(p.getUUID(), req, PlayPacer.Priority.HIGH);
        int idx = s.stageIndex();
        h.result().thenAccept(outcome -> p.getServer().execute(() -> {
            ServerPlayer now = p.getServer().getPlayerList().getPlayer(p.getUUID());
            if (now == null && p instanceof net.minecraftforge.common.util.FakePlayer) {
                now = p; // the test harness uses a fake player
            }
            if (now == null || SESSIONS.get(p.getUUID()) != s || s.stageIndex() != idx || gw.isStale(h)) {
                return; // the player left, restarted or moved on: this answer is no longer current
            }
            if (outcome instanceof LlmGateway.Success ok) {
                model(now, s, st, text, ok.feedback());
            } else {
                LlmGateway.Fallback fb = (LlmGateway.Fallback) outcome;
                if (fb.reason() == LlmGateway.Reason.CANCELLED) {
                    return;
                }
                DeutschQuest.LOGGER.info("LLM feedback unavailable for stage {}: {} ({})", st.id(), fb.reason(), fb.detail());
                local(now, s, st, text, keywords, reason(fb.reason()));
            }
        }));
    }

    private static String reason(LlmGateway.Reason r) {
        return switch (r) {
            case DISABLED -> "KI-Feedback ist aus.";
            case NO_KEY -> "Kein Schlüssel gefunden.";
            case BUDGET -> "Das Tagesbudget für KI-Feedback ist aufgebraucht.";
            case PACED -> "KI-Anfragen sind über die Spielzeit verteilt; gerade ist keine frei.";
            case BUSY -> "Eine andere Prüfung läuft noch.";
            case RATE_LIMITED -> "Der Dienst bittet um eine Pause.";
            case TIMEOUT -> "Der Dienst hat nicht rechtzeitig geantwortet.";
            case SERVER_ERROR, NETWORK -> "Der Dienst ist gerade nicht erreichbar.";
            case AUTH -> "Der Schlüssel wurde abgelehnt.";
            case INVALID -> "Die Antwort des Sprachmodells war nicht brauchbar.";
            case CANCELLED -> "";
        };
    }

    private static void model(ServerPlayer p, ScenarioSession s, Scenario.Stage st, String text, Feedback f) {
        double score;
        if (!f.rubricScores().isEmpty()) {
            score = f.rubricScores().values().stream().mapToInt(Integer::intValue).average().orElse(0) / 4.0;
        } else {
            score = switch (f.verdict()) {
                case CORRECT -> 1.0;
                case PARTIAL -> 0.6;
                case INCORRECT -> 0.3;
                case UNCERTAIN -> 0.5;
            };
        }
        boolean uncertain = f.verdict() == dev.deutschquest.llm.Verdict.UNCERTAIN;
        ScenarioSession.Source src = uncertain ? ScenarioSession.Source.LOCAL : ScenarioSession.Source.LLM;
        int xp = RewardPolicy.writeXp(st, score, src);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Rückmeldung").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal(switch (f.verdict()) {
            case CORRECT -> "Überzeugend.";
            case PARTIAL -> "Gut, mit einigen Schwächen.";
            case INCORRECT -> "Hier gibt es deutliche Probleme.";
            case UNCERTAIN -> "Das Sprachmodell war sich nicht sicher; deshalb zählt diese Bewertung nur zur Hälfte.";
        }).withStyle(ChatFormatting.WHITE));
        if (!f.correctedText().isBlank() && f.verdict() != dev.deutschquest.llm.Verdict.CORRECT) {
            lines.add(Component.literal("Korrekturvorschlag: " + f.correctedText()).withStyle(ChatFormatting.GREEN));
        }
        if (!f.explanationDe().isBlank()) {
            lines.add(Component.literal(f.explanationDe()).withStyle(ChatFormatting.GRAY));
        }
        if (!f.rubricScores().isEmpty()) {
            lines.add(Component.literal(rubricLine(f.rubricScores())).withStyle(ChatFormatting.AQUA));
        }
        if (!f.nextPrompt().isBlank()) {
            lines.add(Component.literal("Übung: " + f.nextPrompt()).withStyle(ChatFormatting.YELLOW));
        }
        finish(p, s, st, score, src, f.verdict().name().toLowerCase(java.util.Locale.ROOT), xp, uncertain, f.errorTags().isEmpty() ? null : f.errorTags().get(0), lines);
    }

    private static void local(ServerPlayer p, ScenarioSession s, Scenario.Stage st, String text, List<String> keywords, String why) {
        LocalRubric.Result r = LocalRubric.evaluate(text, st, keywords);
        double score = r.normalised(st.rubric());
        int xp = RewardPolicy.writeXp(st, score, ScenarioSession.Source.LOCAL);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Rückmeldung (lokale Prüfung)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (!why.isEmpty()) {
            lines.add(Component.literal(why + " Ihr Text wurde deshalb offline geprüft; das zählt zur Hälfte, und nichts geht verloren.").withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.literal(st.fallbackDe()).withStyle(ChatFormatting.GRAY));
        r.notesDe().forEach(n -> lines.add(Component.literal("• " + n).withStyle(ChatFormatting.WHITE)));
        if (!r.scores().isEmpty()) {
            lines.add(Component.literal(rubricLine(r.scores())).withStyle(ChatFormatting.AQUA));
        }
        finish(p, s, st, score, ScenarioSession.Source.LOCAL, "uncertain", xp, true, null, lines);
    }

    private static String rubricLine(Map<String, Integer> scores) {
        Map<String, String> label = Map.of("task", "Aufgabe", "grammar", "Grammatik", "lexis", "Wortschatz", "coherence", "Zusammenhang", "register", "Register",
                "evidence", "Belege", "consistency", "Stimmigkeit", "alternatives", "Alternativen", "responsiveness", "Eingehen auf den Einwand");
        List<String> parts = new ArrayList<>();
        scores.forEach((k, v) -> parts.add(label.getOrDefault(k, k) + " " + v + "/4"));
        return String.join(" · ", parts);
    }

    private static void finish(ServerPlayer p, ScenarioSession s, Scenario.Stage st, double score, ScenarioSession.Source src, String verdict, int xp, boolean uncertain, String errorTag, List<Component> lines) {
        PlayerData d = DeutschQuest.data(p);
        s.recordEvaluation(score, src, verdict, xp);
        if (xp > 0 && !d.scenariosDone.contains(s.scenario().id)) {
            p.giveExperiencePoints(xp);
            lines.add(Component.literal("+" + xp + " Erfahrung").withStyle(ChatFormatting.GREEN));
        }
        long now = System.currentTimeMillis();
        d.learning.record(new Attempt(s.scenario().id + ":" + st.id(), s.scenario().skills, 5, score, 0, Modality.TRANSFER, "scenario", uncertain, now), errorTag, now);
        save(p, s);
        info(p, lines, () -> step(p));
    }

    private static void resolveStage(ServerPlayer p, ScenarioSession s) {
        PlayerData d = DeutschQuest.data(p);
        boolean first = !d.scenariosDone.contains(s.scenario().id);
        ScenarioSession.Outcome o = s.resolve();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Der Rat hat entschieden").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Verfügbar " + o.variables().get("food") + " Einheiten, benötigt " + o.variables().get("need_eff") + ". Saldo " + (o.variables().get("margin") >= 0 ? "+" : "") + o.variables().get("margin") + ".").withStyle(ChatFormatting.WHITE));
        if (o.objectiveMet()) {
            lines.add(Component.literal("Die Versorgung der Siedlung ist gesichert, auch ohne den Händler. Eisenhain bleibt handlungsfähig.").withStyle(ChatFormatting.GREEN));
        } else {
            lines.add(Component.literal("Die Vorräte reichen diese Woche nicht. Der Rat muss improvisieren; Ihre Überlegungen waren trotzdem hilfreich. Beim nächsten Mal hilft ein Blick auf den Saldo.").withStyle(ChatFormatting.YELLOW));
        }
        if (first) {
            if (o.xp() > 0) {
                p.giveExperiencePoints(o.xp());
                lines.add(Component.literal("+" + o.xp() + " Erfahrung").withStyle(ChatFormatting.GREEN));
            }
            if (o.emeralds() > 0) {
                Quiz.give(p, new ItemStack(Items.EMERALD, o.emeralds()));
                lines.add(Component.literal("+" + o.emeralds() + " Smaragde vom Rat").withStyle(ChatFormatting.GREEN));
            }
            d.scenariosDone.add(s.scenario().id);
        } else {
            lines.add(Component.literal("Wiederholung: keine neue Belohnung, aber Übung zählt.").withStyle(ChatFormatting.GRAY));
        }
        if (s.assistedNumbers()) {
            lines.add(Component.literal("Zwei Rechenfragen wurden mit Hilfe beantwortet.").withStyle(ChatFormatting.DARK_GRAY));
        }
        SESSIONS.remove(p.getUUID());
        d.scenarioState = "";
        SEEN.removeIf(k -> k.startsWith(p.getUUID().toString()));
        info(p, lines, () -> { });
    }
}
