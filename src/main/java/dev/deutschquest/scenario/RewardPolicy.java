package dev.deutschquest.scenario;

/**
 * Rewards are bounded and server-decided. A model's judgement only scales a stage's small XP amount (half weight when it came from the local fallback); it never grants
 * items, and nothing here can be negative. The real rewards (XP for resolving, emeralds) depend on the deterministic objective.
 */
public final class RewardPolicy {
    private RewardPolicy() {}

    public static int writeXp(Scenario.Stage st, double score, ScenarioSession.Source source) {
        double w = source == ScenarioSession.Source.LLM ? 1.0 : source == ScenarioSession.Source.LOCAL ? 0.5 : 0.0;
        int xp = (int) Math.round(st.xp() * Math.max(0, Math.min(1, score)) * w);
        return Math.max(0, Math.min(st.xp(), xp));
    }

    /** Full XP when the objective is met, a third as a participation reward when not. Never negative, never more than the stage allows. */
    public static int resolveXp(Scenario.Stage st, boolean met) {
        return Math.max(0, met ? st.xpSuccess() : st.xpSuccess() / 3);
    }
}
