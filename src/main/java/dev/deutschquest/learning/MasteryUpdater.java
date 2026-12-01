package dev.deutschquest.learning;

/**
 * mastery := (1 - a) * mastery + a * score, with a = 0.15 for an unassisted, reliable attempt; a hint-assisted attempt or an uncertain judgement counts half.
 * Evidence, contexts, delayed retrieval and the review schedule are updated alongside. Pure logic with an explicit clock.
 */
public final class MasteryUpdater {
    public static final double ALPHA = 0.15;
    public static final long DELAY_FOR_RETRIEVAL = 20L * 3600_000L;

    private MasteryUpdater() {}

    public static void apply(SkillState s, Attempt a, String errorLabel, long now) {
        double weight = 1.0;
        if (a.hints() > 0) {
            weight *= 0.5;
        }
        if (a.uncertain()) {
            weight *= 0.5;
        }
        double alpha = ALPHA * weight;
        s.mastery = (1 - alpha) * s.mastery + alpha * a.score();
        s.evidenceCount++;
        s.lastSeen = now;
        Modality m = a.modality();
        s.attempts.merge(m, 1, Integer::sum);
        if (a.context() != null && !a.context().isBlank() && s.contexts.size() < SkillState.MAX_CONTEXTS) {
            s.contexts.add(a.context());
        }
        if (a.independentSuccess()) {
            if (s.lastSuccess > 0 && now - s.lastSuccess >= DELAY_FOR_RETRIEVAL) {
                s.delayedSuccesses++;
            }
            s.independentSuccesses++;
            s.successes.merge(m, 1, Integer::sum);
            s.lastSuccess = now;
            s.step = Math.min(SkillState.INTERVAL_DAYS.length - 1, s.step + 1);
        } else if (a.failure()) {
            s.step = Math.max(-1, s.step - 2);
            if (errorLabel != null && !errorLabel.isBlank()) {
                s.recentErrors.addLast(errorLabel);
                while (s.recentErrors.size() > SkillState.MAX_RECENT_ERRORS) {
                    s.recentErrors.pollFirst();
                }
            }
        }
        // hints and uncertain results move the mastery estimate a little but never advance or reset the review schedule
        s.dueAt = now + (s.step < 0 ? SkillState.DAY / 4 : SkillState.INTERVAL_DAYS[s.step] * SkillState.DAY);
    }
}
