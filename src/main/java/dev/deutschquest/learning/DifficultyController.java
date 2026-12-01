package dev.deutschquest.learning;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps each category's success rate (hint-free) between 70 % and 85 %: above, the difficulty level goes up (more complexity, not time pressure);
 * below, it comes down. Level 1..5; B2 scaffolding stays available while the C1 target is retained.
 */
public final class DifficultyController {
    public static final int WINDOW = 20;
    public static final int MIN_ATTEMPTS = 10;
    public static final double LOW = 0.70;
    public static final double HIGH = 0.85;

    public static final class State {
        public int level = 3;
        public final ArrayDeque<Boolean> recent = new ArrayDeque<>();
        public int sinceChange;
    }

    private final Map<String, State> states = new HashMap<>();

    public State state(String category) {
        return states.computeIfAbsent(category, k -> new State());
    }

    public Map<String, State> all() {
        return states;
    }

    public void record(String category, boolean success) {
        State s = state(category);
        s.recent.addLast(success);
        while (s.recent.size() > WINDOW) {
            s.recent.pollFirst();
        }
        s.sinceChange++;
        if (s.recent.size() >= MIN_ATTEMPTS && s.sinceChange >= MIN_ATTEMPTS) {
            double r = rate(s);
            if (r > HIGH && s.level < 5) {
                s.level++;
                s.sinceChange = 0;
            } else if (r < LOW && s.level > 1) {
                s.level--;
                s.sinceChange = 0;
            }
        }
    }

    public static double rate(State s) {
        if (s.recent.isEmpty()) {
            return -1;
        }
        long ok = s.recent.stream().filter(b -> b).count();
        return ok / (double) s.recent.size();
    }

    public int level(String category) {
        return state(category).level;
    }
}
