package dev.deutschquest.rogue;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.LlmService;
import dev.deutschquest.Settings;
import dev.deutschquest.llm.EvalRequest;
import dev.deutschquest.llm.Feedback;
import dev.deutschquest.llm.LlmGateway;
import dev.deutschquest.llm.PlayPacer;
import dev.deutschquest.llm.Verdict;
import net.minecraft.server.level.ServerPlayer;

/**
 * Judges a free-text German answer: with the configured language model when there is one, otherwise (or when the model fails, or is unsure) with a keyword check
 * that only looks at content words and says so. The result always tells which one judged.
 */
public final class Judge {
    public static final List<String> RUBRIC = List.of("task", "grammar", "lexis");

    /** {@code score} is 0..4 (task, as the model scored it, or 4/2/0 from the keyword check). */
    public record Result(Verdict verdict, int score, String explanation, String corrected, String backend, boolean model, long millis, int tokens) {
        /** Accepted as "told it in mostly correct German". */
        public boolean accepted() {
            return verdict == Verdict.CORRECT || verdict == Verdict.PARTIAL && score >= 2;
        }
    }

    private Judge() {}

    /** Asynchronous; the callback runs on the server thread. */
    public static void judge(ServerPlayer p, String taskId, String instructions, String facts, String text, List<String> keywords, Consumer<Result> cb) {
        LlmGateway gw = LlmService.gateway();
        if (gw == null) {
            cb.accept(local(text, keywords, Settings.llmBackend.equals("OFF") ? "Kein Sprachmodell eingestellt." : "Das Sprachmodell ist nicht erreichbar."));
            return;
        }
        long t0 = System.currentTimeMillis();
        EvalRequest req = new EvalRequest(taskId, "C1", List.of("lexis.collocation"), instructions, facts, RUBRIC, text);
        LlmGateway.Handle h = gw.evaluate(p.getUUID(), req, PlayPacer.Priority.HIGH);
        h.result().thenAccept(outcome -> p.getServer().execute(() -> {
            long ms = System.currentTimeMillis() - t0;
            if (outcome instanceof LlmGateway.Success ok) {
                Feedback f = ok.feedback();
                if (f.verdict() == Verdict.UNCERTAIN) {
                    cb.accept(local(text, keywords, "Das Sprachmodell war sich nicht sicher."));
                    return;
                }
                int task = f.score("task");
                if (task < 0) {
                    task = switch (f.verdict()) {
                        case CORRECT -> 4;
                        case PARTIAL -> 2;
                        default -> 0;
                    };
                }
                cb.accept(new Result(f.verdict(), task, f.explanationDe(), f.correctedText(), gw.provider().name(), true, ms, f.usage() == null ? 0 : f.usage().totalTokens()));
            } else {
                LlmGateway.Fallback fb = (LlmGateway.Fallback) outcome;
                DeutschQuest.LOGGER.info("[rogue] language model unavailable: {} ({})", fb.reason(), fb.detail());
                cb.accept(local(text, keywords, "Das Sprachmodell hat nicht geantwortet (" + fb.reason().name().toLowerCase(Locale.ROOT) + ")."));
            }
        }));
    }

    /** The keyword check: enough of the content words of the true description must occur (a keyword can list alternatives with a slash). It does not check grammar. */
    public static Result local(String text, List<String> keywords, String why) {
        Set<String> have = stems(text);
        int hits = 0;
        List<String> missing = new ArrayList<>();
        for (String k : keywords) { // a keyword may list alternatives with a slash (brand/brenn/feuer)
            boolean hit = false;
            for (String alt : k.split("/")) {
                hit |= have.contains(stem(alt));
            }
            if (hit) {
                hits++;
            } else {
                missing.add(k);
            }
        }
        int words = text.strip().isEmpty() ? 0 : text.strip().split("\\s+").length;
        int need = Math.max(2, (int) Math.ceil(keywords.size() * 0.4));
        Verdict v;
        int score;
        if (words < 4 || hits == 0) {
            v = Verdict.INCORRECT;
            score = 0;
        } else if (hits >= need) {
            v = Verdict.CORRECT;
            score = 4;
        } else {
            v = Verdict.PARTIAL;
            score = 2;
        }
        String ex = (why.isEmpty() ? "" : why + " ") + "Geprüft wurde nur, ob die wichtigen Wörter vorkommen (" + hits + " von " + keywords.size() + "), nicht die Grammatik.";
        return new Result(v, score, ex, "", "Stichwort-Prüfung", false, 0, 0);
    }

    static Set<String> stems(String s) {
        Set<String> out = new java.util.LinkedHashSet<>();
        for (String w : fold(s).split("[^a-z]+")) {
            if (w.length() >= 3) {
                out.add(stem(w));
            }
        }
        return out;
    }

    static String stem(String w) {
        String f = fold(w).replaceAll("[^a-z]", "");
        return f.length() > 5 ? f.substring(0, f.length() - 2) : f.length() > 3 ? f.substring(0, f.length() - 1) : f;
    }

    private static String fold(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
        return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
