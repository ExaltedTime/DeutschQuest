package dev.deutschquest;

import java.util.HashSet;
import java.util.List;

import dev.deutschquest.api.DeutschQuestApi;

/** Implementation handed to plugins. */
final class Api implements DeutschQuestApi {
    @Override
    public boolean addWord(String mcId, String article, String german, String plural, String english,
                           String category, String example, String exampleTranslation, String level) {
        try {
            String line = String.join("|", mcId == null ? "" : mcId, article == null ? "" : article, german,
                    plural == null ? "" : plural, english, category, example == null ? "" : example,
                    exampleTranslation == null ? "" : exampleTranslation, level == null ? "B2" : level);
            return Vocab.add(Vocab.parse(line));
        } catch (IllegalArgumentException e) {
            DeutschQuest.LOGGER.warn("Plugin word rejected: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public boolean addGrammar(String level, String topic, String prompt, List<String> answers, String ruleDe, String ruleEn) {
        try {
            String line = String.join("|", level, topic, prompt, String.join("/", answers), "", ruleDe == null ? "" : ruleDe,
                    ruleEn == null ? "" : ruleEn);
            return Grammar.addExternal(Grammar.parse(line));
        } catch (IllegalArgumentException e) {
            DeutschQuest.LOGGER.warn("Plugin grammar exercise rejected: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void addGate(String id, String name, String level, List<String> blocks, List<String> entities, List<String> dimensions) {
        Gates.register(new Gates.Gate(id, name, new HashSet<>(blocks), new HashSet<>(blocks),
                new HashSet<>(entities), new HashSet<>(dimensions), List.of(), 0, false, 0));
    }
}
