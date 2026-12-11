package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The built-in exercise files are loaded strictly at game start: one duplicate or malformed line stops the whole mod, so it must fail here first. */
class GrammarLoadTest {
    @Test
    void allBuiltInExerciseFilesLoadWithoutDuplicatesOrErrors() {
        assertDoesNotThrow(Grammar::ensureLoaded);
        assertFalse(Grammar.ALL.isEmpty());
    }
}
