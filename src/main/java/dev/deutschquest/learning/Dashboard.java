package dev.deutschquest.learning;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The progress view: skills shown separately for recognition, production and transfer, with evidence counts, recent mistakes and a rolling trend.
 * It deliberately does not report a CEFR level: these are tendencies from this player's own attempts, not a certified assessment.
 */
public final class Dashboard {
    public record CategoryView(String category, int skillsSeen, int secure, double recognition, double production, double transfer,
                               int evidence, List<String> recentErrors, double trendNow, double trendBefore, int level) {}

    private Dashboard() {}

    public static List<CategoryView> view(LearningData d) {
        List<CategoryView> out = new ArrayList<>();
        for (String cat : Skills.CATEGORIES) {
            int seen = 0;
            int secure = 0;
            int evidence = 0;
            double[] sum = new double[3];
            int[] cnt = new int[3];
            List<String> errors = new ArrayList<>();
            for (Map.Entry<String, SkillState> e : d.skills().entrySet()) {
                if (!Skills.category(e.getKey()).equals(cat) || !e.getValue().seen()) {
                    continue;
                }
                SkillState s = e.getValue();
                seen++;
                evidence += s.evidenceCount;
                if (s.secure()) {
                    secure++;
                }
                for (Modality m : Modality.values()) {
                    double r = s.rate(m);
                    if (r >= 0) {
                        sum[m.ordinal()] += r;
                        cnt[m.ordinal()]++;
                    }
                }
                for (String er : s.recentErrors) {
                    if (!errors.contains(er) && errors.size() < 3) {
                        errors.add(er);
                    }
                }
            }
            if (seen == 0) {
                continue;
            }
            List<Boolean> rows = new ArrayList<>();
            for (LearningData.Entry en : d.log()) {
                if (en.category().equals(cat)) {
                    rows.add(en.success());
                }
            }
            double now = rate(rows, Math.max(0, rows.size() - 20), rows.size());
            double before = rate(rows, Math.max(0, rows.size() - 40), Math.max(0, rows.size() - 20));
            out.add(new CategoryView(cat, seen, secure, avg(sum[0], cnt[0]), avg(sum[1], cnt[1]), avg(sum[2], cnt[2]), evidence, errors, now, before, d.difficulty().level(cat)));
        }
        return out;
    }

    private static double avg(double s, int n) {
        return n == 0 ? -1 : s / n;
    }

    private static double rate(List<Boolean> rows, int from, int to) {
        if (to - from < 3) {
            return -1;
        }
        long ok = rows.subList(from, to).stream().filter(b -> b).count();
        return ok / (double) (to - from);
    }

    /** German text lines for a screen. Percent values are the player's own success rates, "–" when there is no evidence yet. */
    public static List<String> lines(LearningData d) {
        List<CategoryView> v = view(d);
        List<String> out = new ArrayList<>();
        if (v.isEmpty()) {
            out.add("Noch keine Daten. Beantworte ein paar Fragen, dann erscheinen hier deine Fähigkeiten.");
            return out;
        }
        for (CategoryView c : v) {
            out.add(Skills.LABELS.getOrDefault(c.category(), c.category()) + "  ·  " + c.skillsSeen() + " Fähigkeiten, " + c.secure() + " gefestigt, " + c.evidence() + " Belege");
            out.add("   Erkennen " + pct(c.recognition()) + "   Anwenden " + pct(c.production()) + "   Transfer " + pct(c.transfer())
                    + "   Stufe " + c.level() + "/5" + trend(c));
            if (!c.recentErrors().isEmpty()) {
                out.add("   Zuletzt unsicher: " + String.join(", ", c.recentErrors()));
            }
        }
        out.add("Das sind Tendenzen aus deinen eigenen Antworten, keine Prüfung und kein GER-Zertifikat.");
        return out;
    }

    private static String pct(double r) {
        return r < 0 ? "–" : Math.round(r * 100) + " %";
    }

    private static String trend(CategoryView c) {
        if (c.trendNow() < 0 || c.trendBefore() < 0) {
            return "";
        }
        double diff = c.trendNow() - c.trendBefore();
        return diff > 0.05 ? "   Trend ↑" : diff < -0.05 ? "   Trend ↓" : "   Trend →";
    }
}
