package dev.deutschquest.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.server.level.ServerPlayer;

/** Events other mods can listen to, e.g. to give their own rewards. */
public final class DeutschQuestEvents {
    private DeutschQuestEvents() {}

    public static final Event<Answered> ANSWERED = new Event<>();
    public static final Event<ExamPassed> EXAM_PASSED = new Event<>();

    /** Minimal listener list. */
    public static final class Event<T> {
        private final List<T> listeners = new CopyOnWriteArrayList<>();
        public void register(T l) { listeners.add(l); }
        public List<T> listeners() { return listeners; }
    }

    /** Fired after every answered question. {@code verdict} is "CORRECT", "ALMOST" or "WRONG". */
    @FunctionalInterface
    public interface Answered {
        void onAnswered(ServerPlayer player, String itemId, String verdict, boolean exam);
    }

    /** Fired when a player passes a level exam. {@code level} is "B2", "C1", ... */
    @FunctionalInterface
    public interface ExamPassed {
        void onExamPassed(ServerPlayer player, String level);
    }

    public static void fireAnswered(ServerPlayer p, String id, String verdict, boolean exam) {
        ANSWERED.listeners().forEach(l -> l.onAnswered(p, id, verdict, exam));
    }

    public static void fireExamPassed(ServerPlayer p, String level) {
        EXAM_PASSED.listeners().forEach(l -> l.onExamPassed(p, level));
    }
}
