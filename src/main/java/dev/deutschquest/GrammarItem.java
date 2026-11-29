package dev.deutschquest;

import java.util.List;

/** One grammar exercise: a sentence with a blank (typed) or a "which is correct?" choice. */
public record GrammarItem(
        String id,
        String level,
        String topic,
        String prompt,
        List<String> answers,
        List<String> options,
        String ruleDe,
        String ruleEn,
        /** Optional real-life text shown before the question (a situation, an e-mail, a law). */
        String context) implements Item {

    public boolean hasBlank() {
        return prompt.contains("____");
    }

    /** Choice exercises without a blank can only be asked as multiple choice. */
    public boolean choiceOnly() {
        return !hasBlank() && hasOptions();
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }

    public String firstAnswer() {
        return answers.get(0);
    }
}
