package dev.deutschquest.api;

/**
 * Implement this and list the class in {@code META-INF/services/dev.deutschquest.api.DeutschQuestPlugin} of your mod (the standard Java ServiceLoader file)
 * to add content from code. DeutschQuest calls {@link #register} once on startup.
 * For plain content you do not need code at all: see config/deutschquest/README.txt.
 */
public interface DeutschQuestPlugin {
    void register(DeutschQuestApi api);
}
