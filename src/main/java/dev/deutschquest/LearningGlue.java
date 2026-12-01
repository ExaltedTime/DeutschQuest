package dev.deutschquest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import dev.deutschquest.Answers.Verdict;
import dev.deutschquest.learning.Attempt;
import dev.deutschquest.learning.LearningData;
import dev.deutschquest.learning.Modality;
import dev.deutschquest.learning.Skills;
import dev.deutschquest.learning.TaskSelector;

/** Connects the pure learning model to the game's items, questions and saved data. */
public final class LearningGlue {
    private static final Map<java.util.UUID, ArrayDeque<String>> RECENT = new HashMap<>();
    private static final Random RNG = new Random();

    private LearningGlue() {}

    /** Skills a stored item tests. */
    public static List<String> skillsOf(Item it, boolean articleQuestion) {
        if (it instanceof GrammarItem g) {
            return Skills.forTopic(g.topic());
        }
        Word w = (Word) it;
        return Skills.forWord(w.category(), w.isNoun(), articleQuestion);
    }

    /** Level A1..C1 becomes a difficulty 1..5. */
    public static int difficultyOf(Item it) {
        String level = it instanceof GrammarItem g ? g.level() : ((Word) it).level();
        return Math.max(1, Math.min(5, Levels.index(level) + 1));
    }

    /** Called after every graded answer. {@code given} is what the player answered (never sent anywhere by this code). */
    public static void record(PlayerData d, Quiz.Question q, Verdict v, long now) {
        boolean article = q.kind == Quiz.Kind.ARTICLE;
        double score = v == Verdict.CORRECT ? 1.0 : v == Verdict.ALMOST ? 0.6 : 0.0;
        Modality m = q.isChoice() ? Modality.RECOGNITION : Modality.PRODUCTION;
        String context = q.callback != null ? "event" : "quiz";
        String label = v == Verdict.WRONG ? (q.gram != null ? Grammar.TOPICS.getOrDefault(q.gram.topic(), q.gram.topic()) : q.word.full()) : null;
        d.learning.record(new Attempt(q.item.id(), skillsOf(q.item, article), difficultyOf(q.item), score, q.hinted ? 1 : 0, m, context, false, now), label, now);
        ArrayDeque<String> recent = RECENT.computeIfAbsent(d.owner, k -> new ArrayDeque<>());
        recent.addAll(skillsOf(q.item, article));
        while (recent.size() > 4) {
            recent.pollFirst();
        }
    }

    /** Picks among candidate items with the adaptive priority (weakness, review urgency, transfer gap, novelty); falls back to a random item. */
    public static Item choose(PlayerData d, List<Item> candidates, long now) {
        if (!Settings.adaptiveSelection || candidates.size() < 2) {
            return candidates.get(RNG.nextInt(candidates.size()));
        }
        List<Item> pool = candidates;
        if (pool.size() > 80) { // the candidate list can hold thousands of unseen words: a random sample is enough
            pool = new ArrayList<>(candidates);
            java.util.Collections.shuffle(pool, RNG);
            pool = pool.subList(0, 80);
        }
        Map<String, Item> byId = new HashMap<>();
        List<TaskSelector.Candidate> cs = new ArrayList<>();
        for (Item it : pool) {
            byId.put(it.id(), it);
            cs.add(new TaskSelector.Candidate(it.id(), skillsOf(it, false), difficultyOf(it)));
        }
        ArrayDeque<String> recent = RECENT.getOrDefault(d.owner, new ArrayDeque<>());
        TaskSelector.Candidate c = TaskSelector.select(cs, d.learning, recent, now, RNG);
        return c == null ? pool.get(0) : byId.get(c.taskId());
    }

    /** Version 1 to 2: old per-item results become a cautious starting estimate per skill. */
    public static LearningData migrate(PlayerData d, long now) {
        Map<String, int[]> legacy = new HashMap<>();
        for (Map.Entry<String, PlayerData.Card> e : d.cards.entrySet()) {
            Item it = Catalog.get(e.getKey());
            if (it == null) {
                continue;
            }
            for (String skill : skillsOf(it, false)) {
                int[] t = legacy.computeIfAbsent(skill, k -> new int[2]);
                t[0] += e.getValue().right;
                t[1] += e.getValue().wrong;
            }
        }
        return LearningData.migrate(legacy, now);
    }
}
