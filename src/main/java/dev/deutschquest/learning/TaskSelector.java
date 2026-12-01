package dev.deutschquest.learning;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Chooses the next task. Priority = 0.4 review urgency + 0.3 weakness + 0.2 transfer gap + 0.1 novelty. The session mix is about 50 % weakness practice,
 * 30 % interleaved review and 20 % stretch tasks. Skills of the last two picks are avoided while alternatives exist, and ties are broken by a seeded random.
 */
public final class TaskSelector {
    public record Candidate(String taskId, List<String> skills, int difficulty) {}

    public static final double W_URGENCY = 0.4;
    public static final double W_WEAKNESS = 0.3;
    public static final double W_TRANSFER = 0.2;
    public static final double W_NOVELTY = 0.1;

    private TaskSelector() {}

    public static double urgency(Candidate c, LearningData d, long now) {
        double best = 0;
        for (String id : c.skills()) {
            SkillState s = d.skills().get(id);
            if (s != null && s.seen() && now >= s.dueAt) {
                best = Math.max(best, Math.min(1.0, 0.5 + (now - s.dueAt) / (4.0 * SkillState.DAY)));
            }
        }
        return best;
    }

    public static double weakness(Candidate c, LearningData d) {
        double sum = 0;
        for (String id : c.skills()) {
            SkillState s = d.skills().get(id);
            sum += s != null && s.seen() ? 1 - s.mastery : 0.5;
        }
        return sum / c.skills().size();
    }

    public static double transferGap(Candidate c, LearningData d) {
        double best = 0;
        for (String id : c.skills()) {
            SkillState s = d.skills().get(id);
            if (s != null && s.seen()) {
                double t = Math.max(0, s.rate(Modality.TRANSFER));
                best = Math.max(best, Math.max(0, s.mastery - t));
            }
        }
        return best;
    }

    public static double novelty(Candidate c, LearningData d) {
        long fresh = c.skills().stream().filter(id -> {
            SkillState s = d.skills().get(id);
            return s == null || !s.seen();
        }).count();
        return fresh / (double) c.skills().size();
    }

    public static double priority(Candidate c, LearningData d, long now) {
        return W_URGENCY * urgency(c, d, now) + W_WEAKNESS * weakness(c, d) + W_TRANSFER * transferGap(c, d) + W_NOVELTY * novelty(c, d);
    }

    /** @param recentSkills skills of the most recent picks, newest last; may be empty */
    public static Candidate select(List<Candidate> candidates, LearningData d, ArrayDeque<String> recentSkills, long now, Random rng) {
        if (candidates.isEmpty()) {
            return null;
        }
        List<Candidate> pool = new ArrayList<>(candidates);
        List<Candidate> fresh = pool.stream().filter(c -> c.skills().stream().noneMatch(recentSkills::contains)).toList();
        if (!fresh.isEmpty()) {
            pool = new ArrayList<>(fresh);
        }
        double roll = rng.nextDouble();
        Comparator<Candidate> order;
        if (roll < 0.5) {
            order = Comparator.comparingDouble((Candidate c) -> weakness(c, d)).thenComparingDouble(c -> priority(c, d, now));
        } else if (roll < 0.8) {
            order = Comparator.comparingDouble((Candidate c) -> urgency(c, d, now)).thenComparingDouble(c -> priority(c, d, now));
        } else {
            String cat = c0(pool);
            order = Comparator.comparingDouble((Candidate c) -> stretch(c, d, cat)).thenComparingDouble(c -> priority(c, d, now));
        }
        pool.sort(order.reversed());
        int top = Math.min(5, pool.size());
        // a seeded weighted pick among the best few keeps the order from being fully predictable
        double total = 0;
        double[] w = new double[top];
        for (int i = 0; i < top; i++) {
            w[i] = top - i;
            total += w[i];
        }
        double r = rng.nextDouble() * total;
        for (int i = 0; i < top; i++) {
            r -= w[i];
            if (r <= 0) {
                return pool.get(i);
            }
        }
        return pool.get(0);
    }

    private static String c0(List<Candidate> pool) {
        return Skills.category(pool.get(0).skills().get(0));
    }

    /** A stretch task is one above the player's current difficulty level in its category. */
    private static double stretch(Candidate c, LearningData d, String ignored) {
        int level = d.difficulty().level(Skills.category(c.skills().get(0)));
        return c.difficulty() > level ? 1.0 + (c.difficulty() - level) * 0.1 : 0.0;
    }
}
