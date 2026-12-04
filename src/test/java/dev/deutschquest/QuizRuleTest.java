package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The first time an item is asked it is a multiple choice; every later time it is typed, whatever the box or the mode. */
class QuizRuleTest {
    @BeforeAll
    static void load() {
        Vocab.ensureLoaded();
    }

    @Test
    void newWordsAreMultipleChoiceAndKnownWordsAreTyped() {
        PlayerData d = new PlayerData();
        int checked = 0;
        for (Word w : Vocab.ALL) {
            if (++checked > 400) {
                break;
            }
            for (boolean hard : new boolean[] {false, true}) {
                d.hardQuestions = hard;
                Quiz.Question first = Quiz.build(d, w, 1, true);
                assertTrue(first.kind == Quiz.Kind.MC_TO_DE || first.kind == Quiz.Kind.MC_TO_EN, "first time: " + first.kind + " for " + w.id());
                for (int box = 1; box <= PlayerData.MAX_BOX; box++) {
                    Quiz.Question later = Quiz.build(d, w, box, false);
                    assertTrue(later.kind == Quiz.Kind.TYPE_TO_DE || later.kind == Quiz.Kind.TYPE_TO_EN || later.kind == Quiz.Kind.CLOZE,
                            "later (box " + box + ", hard " + hard + "): " + later.kind + " for " + w.id());
                }
            }
        }
    }

    @Test
    void grammarWithOptionsIsChoiceTheFirstTimeAndTypedAfterwards() {
        PlayerData d = new PlayerData();
        int typedLater = 0;
        for (GrammarItem g : Grammar.ALL) {
            Quiz.Question first = Quiz.build(d, g, 1, true);
            Quiz.Question later = Quiz.build(d, g, 3, false);
            if (g.hasOptions()) {
                assertEquals(Quiz.Kind.G_MC, first.kind, g.id());
            }
            if (g.choiceOnly()) {
                assertEquals(Quiz.Kind.G_MC, later.kind, g.id() + " cannot be typed");
            } else {
                assertEquals(Quiz.Kind.G_TYPE, later.kind, g.id());
                typedLater++;
            }
        }
        assertTrue(typedLater > 0);
    }
}
