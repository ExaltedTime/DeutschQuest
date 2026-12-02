package dev.deutschquest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;

/** Everything the mod remembers about one player. Saved with the world. */
public final class PlayerData {
    /** Leitner box intervals in minutes, index = box (1..6). */
    public static final int[] INTERVAL_MIN = {0, 0, 10, 60, 1440, 4320, 10080};
    public static final int MAX_BOX = 6;

    public static final class Card {
        public int box = 1;
        public long due;
        public int right;
        public int wrong;
    }

    public static final class Task {
        public String name = "";
        public int total = 1;
        public int done = 0;

        public boolean finished() {
            return done >= total;
        }
    }

    public final Map<String, Card> cards = new LinkedHashMap<>();
    public final List<Task> tasks = new ArrayList<>();

    // learning stats
    public int streak;
    public int bestStreak;
    public int totalRight;
    public int totalWrong;
    public int dailyGoal = 20;
    public String lastStudyDay = "";
    public String today = "";
    public int todayRight;
    public int todayNew;
    public boolean goalRewarded;
    public String lastGreetDay = "";

    // level / study range (indexes into Levels.NAMES: 0=A1 ... 4=C1)
    public int levelMin = 3;
    public int levelMax = 4;
    /** Share of questions that are grammar, in percent. */
    public int grammarShare = 40;
    public long bonusUntil = 0;

    // revive tokens (earned by finishing tasks) and the ghost state after dying without one
    public int lives = Settings.startLives;
    public boolean ghost = false;
    public int wins = 0;
    public int winsToday = 0;
    public int losses = 0;
    public long sleepOkUntil = 0;
    /** -1 = use the server setting. 0 off, 1 mild, 2 normal, 3 hard. */
    public int punishLevel = -1;
    /** Hard questions: passages vanish before the question, more options with matched distractors, typed answers earlier. */
    public boolean hardQuestions = true;
    /** The player allowed their recordings to be sent to the speech-to-text service (off until they turn it on). */
    public boolean voiceConsent;
    /** A scenario run in progress (JSON, see scenario/ScenarioSession) and the scenarios completed. */
    public String scenarioState = "";
    public final java.util.Set<String> scenariosDone = new java.util.HashSet<>();
    /** Scenarios that reward once per real day (built from the world's facts): scenario id to the date of the last reward. */
    public final java.util.Map<String, String> scenarioRewardDay = new java.util.HashMap<>();
    /** Adaptive learning model (skills, mastery, difficulty). Saved as JSON; see learning/LearningData. */
    public dev.deutschquest.learning.LearningData learning = new dev.deutschquest.learning.LearningData();
    /** Set by DataStore so the model can keep per-player short-term state. */
    public java.util.UUID owner = new java.util.UUID(0, 0);
    /** Modded items/mobs whose German name the player has already been asked about. */
    public final java.util.Set<String> seenMods = new java.util.HashSet<>();
    /** Story entries (Fundstücke) already read. */
    public final java.util.Set<String> lore = new java.util.HashSet<>();
    /** Structure instances (id@chunk) already visited; each new one tells a new story. Insertion-ordered so the oldest can be dropped. */
    public final java.util.Set<String> structuresSeen = new java.util.LinkedHashSet<>();
    /** The supervisor villager has been placed for this player. */
    public boolean supervisorSpawned = false;
    /** The task stamp has been handed out. */
    public boolean stampGiven = false;

    // settings
    public int autoMinutes = 15;
    public boolean strict = false;
    public int strictBudgetMin = 30;
    public boolean taskBar = true;
    public boolean seeded = false;

    // focus timer (phase: 0 = idle, 1 = work, 2 = break)
    public int phase = 0;
    public long phaseEnd = 0;
    public boolean hard = false;
    public int workMin = 25;
    public int breakMin = 5;
    public int todayFocusMin;
    public int focusSessions;

    // tasks / strict mode
    public long lastTaskDone = 0;
    public int playSecondsSinceWork = 0;

    // ---------------------------------------------------------------- helpers

    /** Resets the per-day counters when the real-world date changes. */
    public void rollDay() {
        String t = LocalDate.now().toString();
        if (!t.equals(today)) {
            today = t;
            todayRight = 0;
            todayNew = 0;
            todayFocusMin = 0;
            winsToday = 0;
            goalRewarded = false;
        }
    }

    public Card card(Item it) {
        return card(it.id());
    }

    public Card card(String id) {
        return cards.computeIfAbsent(id, k -> {
            Card c = new Card();
            c.due = System.currentTimeMillis();
            return c;
        });
    }

    /** Applies the spaced-repetition rules. */
    public void grade(Item it, Answers.Verdict v) {
        Card c = card(it);
        long now = System.currentTimeMillis();
        switch (v) {
            case CORRECT -> {
                c.right++;
                c.box = Math.min(MAX_BOX, c.box + 1);
                c.due = now + INTERVAL_MIN[c.box] * 60_000L;
                totalRight++;
                todayRight++;
            }
            case ALMOST -> c.due = now + 3 * 60_000L;
            case WRONG -> {
                c.wrong++;
                c.box = 1;
                c.due = now + 60_000L;
                totalWrong++;
            }
        }
    }

    /** Updates the day streak; returns true if this was the first study of the day. */
    public boolean noteStudy() {
        String t = LocalDate.now().toString();
        if (t.equals(lastStudyDay)) {
            return false;
        }
        if (LocalDate.now().minusDays(1).toString().equals(lastStudyDay)) {
            streak++;
        } else {
            streak = 1;
        }
        bestStreak = Math.max(bestStreak, streak);
        lastStudyDay = t;
        return true;
    }

    public int dueCount() {
        long now = System.currentTimeMillis();
        int n = 0;
        for (Card c : cards.values()) {
            if (c.due <= now) {
                n++;
            }
        }
        return n;
    }

    public int[] boxCounts() {
        int[] counts = new int[MAX_BOX + 1];
        for (Card c : cards.values()) {
            counts[c.box]++;
        }
        return counts;
    }

    public boolean hasOpenTasks() {
        return tasks.stream().anyMatch(t -> !t.finished());
    }

    public Task firstOpenTask() {
        return tasks.stream().filter(t -> !t.finished()).findFirst().orElse(null);
    }

    public int openTaskUnits() {
        return tasks.stream().mapToInt(t -> Math.max(0, t.total - t.done)).sum();
    }

    // ---------------------------------------------------------------- NBT

    public CompoundTag toNbt() {
        CompoundTag n = new CompoundTag();
        ListTag cardList = new ListTag();
        for (Map.Entry<String, Card> e : cards.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putString("id", e.getKey());
            c.putInt("box", e.getValue().box);
            c.putLong("due", e.getValue().due);
            c.putInt("right", e.getValue().right);
            c.putInt("wrong", e.getValue().wrong);
            cardList.add(c);
        }
        n.put("cards", cardList);
        ListTag taskList = new ListTag();
        for (Task t : tasks) {
            CompoundTag c = new CompoundTag();
            c.putString("name", t.name);
            c.putInt("total", t.total);
            c.putInt("done", t.done);
            taskList.add(c);
        }
        n.put("tasks", taskList);
        n.putInt("streak", streak);
        n.putInt("bestStreak", bestStreak);
        n.putInt("totalRight", totalRight);
        n.putInt("totalWrong", totalWrong);
        n.putInt("dailyGoal", dailyGoal);
        n.putString("lastStudyDay", lastStudyDay);
        n.putString("today", today);
        n.putInt("todayRight", todayRight);
        n.putInt("todayNew", todayNew);
        n.putBoolean("goalRewarded", goalRewarded);
        n.putString("lastGreetDay", lastGreetDay);
        n.putInt("autoMinutes", autoMinutes);
        n.putBoolean("strict", strict);
        n.putInt("strictBudgetMin", strictBudgetMin);
        n.putBoolean("taskBar", taskBar);
        n.putBoolean("seeded", seeded);
        n.putInt("phase", phase);
        n.putLong("phaseEnd", phaseEnd);
        n.putBoolean("hard", hard);
        n.putInt("workMin", workMin);
        n.putInt("breakMin", breakMin);
        n.putInt("todayFocusMin", todayFocusMin);
        n.putInt("focusSessions", focusSessions);
        n.putLong("lastTaskDone", lastTaskDone);
        n.putInt("playSecondsSinceWork", playSecondsSinceWork);
        n.putInt("levelMin", levelMin);
        n.putInt("levelMax", levelMax);
        n.putInt("grammarShare", grammarShare);
        n.putLong("bonusUntil", bonusUntil);
        n.putInt("lives", lives);
        n.putBoolean("ghost", ghost);
        n.putInt("wins", wins);
        n.putInt("winsToday", winsToday);
        n.putInt("losses", losses);
        n.putLong("sleepOkUntil", sleepOkUntil);
        n.putInt("punishLevel", punishLevel);
        n.putBoolean("hardQuestions", hardQuestions);
        n.putBoolean("voiceConsent", voiceConsent);
        n.putString("scenarioState", scenarioState);
        ListTag doneList = new ListTag();
        for (String x : scenariosDone) {
            doneList.add(net.minecraft.nbt.StringTag.valueOf(x));
        }
        n.put("scenariosDone", doneList);
        CompoundTag days = new CompoundTag();
        scenarioRewardDay.forEach(days::putString);
        n.put("scenarioRewardDay", days);
        n.putInt("learningVersion", dev.deutschquest.learning.LearningData.VERSION);
        n.putString("learning", learning.toJson());
        ListTag seen = new ListTag();
        for (String x : seenMods) {
            seen.add(net.minecraft.nbt.StringTag.valueOf(x));
        }
        n.put("seenMods", seen);
        ListTag loreList = new ListTag();
        for (String x : lore) {
            loreList.add(net.minecraft.nbt.StringTag.valueOf(x));
        }
        n.put("lore", loreList);
        ListTag seenList = new ListTag();
        for (String x : structuresSeen) {
            seenList.add(net.minecraft.nbt.StringTag.valueOf(x));
        }
        n.put("structuresSeen", seenList);
        n.putBoolean("supervisorSpawned", supervisorSpawned);
        n.putBoolean("stampGiven", stampGiven);
        return n;
    }

    public static PlayerData fromNbt(CompoundTag n) {
        PlayerData d = new PlayerData();
        for (Tag el : n.getList("cards", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) el;
            Card card = new Card();
            card.box = Math.max(1, Math.min(MAX_BOX, c.getInt("box")));
            card.due = c.getLong("due");
            card.right = c.getInt("right");
            card.wrong = c.getInt("wrong");
            if (Catalog.exists(c.getString("id"))) {
                d.cards.put(c.getString("id"), card);
            }
        }
        for (Tag el : n.getList("tasks", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) el;
            Task t = new Task();
            t.name = c.getString("name");
            t.total = Math.max(1, c.getInt("total"));
            t.done = c.getInt("done");
            d.tasks.add(t);
        }
        d.streak = n.getInt("streak");
        d.bestStreak = n.getInt("bestStreak");
        d.totalRight = n.getInt("totalRight");
        d.totalWrong = n.getInt("totalWrong");
        d.dailyGoal = n.contains("dailyGoal") ? n.getInt("dailyGoal") : 20;
        d.lastStudyDay = n.getString("lastStudyDay");
        d.today = n.getString("today");
        d.todayRight = n.getInt("todayRight");
        d.todayNew = n.getInt("todayNew");
        d.goalRewarded = n.getBoolean("goalRewarded");
        d.lastGreetDay = n.getString("lastGreetDay");
        d.autoMinutes = n.contains("autoMinutes") ? n.getInt("autoMinutes") : 15;
        d.strict = n.getBoolean("strict");
        d.strictBudgetMin = n.contains("strictBudgetMin") ? n.getInt("strictBudgetMin") : 30;
        d.taskBar = !n.contains("taskBar") || n.getBoolean("taskBar");
        d.seeded = n.getBoolean("seeded");
        d.phase = n.getInt("phase");
        d.phaseEnd = n.getLong("phaseEnd");
        d.hard = n.getBoolean("hard");
        d.workMin = n.contains("workMin") ? n.getInt("workMin") : 25;
        d.breakMin = n.contains("breakMin") ? n.getInt("breakMin") : 5;
        d.todayFocusMin = n.getInt("todayFocusMin");
        d.focusSessions = n.getInt("focusSessions");
        d.lastTaskDone = n.getLong("lastTaskDone");
        d.playSecondsSinceWork = n.getInt("playSecondsSinceWork");
        d.levelMin = n.contains("levelMin") ? n.getInt("levelMin") : 3;
        d.levelMax = n.contains("levelMax") ? n.getInt("levelMax") : 4;
        d.grammarShare = n.contains("grammarShare") ? n.getInt("grammarShare") : 40;
        d.bonusUntil = n.getLong("bonusUntil");
        d.lives = n.contains("lives") ? n.getInt("lives") : Settings.startLives;
        d.ghost = n.getBoolean("ghost");
        d.wins = n.getInt("wins");
        d.winsToday = n.getInt("winsToday");
        d.losses = n.getInt("losses");
        d.sleepOkUntil = n.getLong("sleepOkUntil");
        d.punishLevel = n.contains("punishLevel") ? n.getInt("punishLevel") : -1;
        d.hardQuestions = !n.contains("hardQuestions") || n.getBoolean("hardQuestions");
        d.voiceConsent = n.getBoolean("voiceConsent");
        d.scenarioState = n.getString("scenarioState");
        CompoundTag rd = n.getCompound("scenarioRewardDay");
        for (String k : rd.getAllKeys()) {
            d.scenarioRewardDay.put(k, rd.getString(k));
        }
        for (Tag el : n.getList("scenariosDone", Tag.TAG_STRING)) {
            d.scenariosDone.add(el.getAsString());
        }
        // saves from before the adaptive model have no "learning": migrate the old deck into a cautious estimate (the deck itself is untouched)
        d.learning = n.contains("learning") ? dev.deutschquest.learning.LearningData.fromJson(n.getString("learning")) : null;
        for (Tag el : n.getList("seenMods", Tag.TAG_STRING)) {
            d.seenMods.add(el.getAsString());
        }
        d.supervisorSpawned = n.getBoolean("supervisorSpawned");
        d.stampGiven = n.getBoolean("stampGiven");
        for (Tag el : n.getList("lore", Tag.TAG_STRING)) {
            d.lore.add(el.getAsString());
        }
        for (Tag el : n.getList("structuresSeen", Tag.TAG_STRING)) {
            d.structuresSeen.add(el.getAsString());
        }
        if (d.learning == null) {
            d.learning = LearningGlue.migrate(d, System.currentTimeMillis());
        }
        return d;
    }
}
