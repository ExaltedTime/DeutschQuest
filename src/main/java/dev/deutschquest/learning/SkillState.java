package dev.deutschquest.learning;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the model knows about one skill of one player. Plain data, saved as JSON by {@link LearningData}. */
public final class SkillState {
    public static final long DAY = 24L * 3600_000L;
    /** Review spacing after 1, 3, 7, 14 and 30 days of independent success. */
    public static final int[] INTERVAL_DAYS = {1, 3, 7, 14, 30};
    public static final int MAX_RECENT_ERRORS = 5;
    public static final int MAX_CONTEXTS = 6;

    public final String skillId;
    public double mastery = 0.0;
    public int evidenceCount;
    public long lastSeen;
    public long dueAt;
    public int step = -1;
    public int independentSuccesses;
    public int delayedSuccesses;
    public long lastSuccess;
    public final Set<String> contexts = new LinkedHashSet<>();
    public final ArrayDeque<String> recentErrors = new ArrayDeque<>();
    public final Map<Modality, Integer> successes = new EnumMap<>(Modality.class);
    public final Map<Modality, Integer> attempts = new EnumMap<>(Modality.class);

    public SkillState(String skillId) {
        this.skillId = skillId;
        for (Modality m : Modality.values()) {
            successes.put(m, 0);
            attempts.put(m, 0);
        }
    }

    public boolean seen() {
        return evidenceCount > 0;
    }

    /** Needs at least three independent successes across two contexts and one after a delay, at a high mastery. */
    public boolean secure() {
        return mastery >= 0.8 && independentSuccesses >= 3 && contexts.size() >= 2 && delayedSuccesses >= 1;
    }

    /** Share of attempts of one modality that succeeded; -1 if never tried. */
    public double rate(Modality m) {
        int a = attempts.get(m);
        return a == 0 ? -1 : successes.get(m) / (double) a;
    }

    public List<String> recentErrorList() {
        return new ArrayList<>(recentErrors);
    }
}
