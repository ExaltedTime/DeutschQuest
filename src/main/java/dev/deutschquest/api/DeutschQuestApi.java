package dev.deutschquest.api;

import java.util.List;

/** What a plugin can add. All methods may be called during {@link DeutschQuestPlugin#register}. */
public interface DeutschQuestApi {
    /**
     * Adds a vocabulary word. {@code mcId} may be empty, or the registry id of an item, block or entity
     * (also from other mods) to show the word on its tooltip and under the crosshair.
     * Returns false (and logs) if the word could not be added, e.g. because it already exists.
     */
    boolean addWord(String mcId, String article, String german, String plural, String english,
                    String category, String example, String exampleTranslation, String level);

    /** Adds a typed grammar exercise: {@code prompt} contains "____". */
    boolean addGrammar(String level, String topic, String prompt, List<String> answers, String ruleDe, String ruleEn);

    /** Locks game content until the player has passed the exam for {@code level} (A1..C1). */
    void addGate(String id, String name, String level, List<String> blocks, List<String> entities, List<String> dimensions);
}
