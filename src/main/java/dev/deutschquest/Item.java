package dev.deutschquest;

/** Something that can be studied: a vocabulary word or a grammar exercise. */
public interface Item {
    String id();

    /** CEFR level: A1, A2, B1, B2 or C1. */
    String level();

    default int levelIndex() {
        return Levels.index(level());
    }
}
