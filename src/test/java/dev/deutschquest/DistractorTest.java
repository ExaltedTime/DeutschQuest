package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Vocabulary choices: in hard mode the wrong options look like the right one, and they are still never a second right answer. */
class DistractorTest {
    @BeforeAll
    static void load() {
        Vocab.ensureLoaded();
    }

    @Test
    void resemblanceCountsStartEndAndWordCount() {
        assertTrue(Quiz.resemblance("Verhandlung", "Verwandlung") > Quiz.resemblance("Verhandlung", "Wasser"));
        assertTrue(Quiz.resemblance("Zeitung", "Rechnung") > Quiz.resemblance("Zeitung", "Tisch"));
        assertEquals(Quiz.resemblance("Haus", "Haus"), Quiz.resemblance("haus", "HAUS"));
    }

    @Test
    void hardOptionsAreMoreAlikeThanEasyOnesAndStillDistinct() {
        PlayerData hard = new PlayerData();
        hard.hardQuestions = true;
        PlayerData easy = new PlayerData();
        easy.hardQuestions = false;
        long hardScore = 0;
        long easyScore = 0;
        int n = 0;
        for (Word w : Vocab.ALL) {
            if (++n > 600) {
                break;
            }
            for (PlayerData d : new PlayerData[] {hard, easy}) {
                Quiz.Question q = Quiz.build(d, w, 1, true);
                if (q.kind != Quiz.Kind.MC_TO_DE) {
                    continue;
                }
                assertEquals(q.options.size(), new HashSet<>(q.options).size(), "distinct options for " + w.id());
                assertEquals(w.full(), q.options.get(q.correct));
                assertEquals(d.hardQuestions ? 5 : 4, q.options.size(), w.id());
                long s = 0;
                for (String o : q.options) {
                    if (!o.equals(w.full())) {
                        s += Quiz.resemblance(w.de(), o.replaceFirst("^(der|die|das) ", ""));
                    }
                }
                if (d.hardQuestions) {
                    hardScore += s;
                } else {
                    easyScore += s;
                }
            }
        }
        // hard mode has four wrong options, easy mode three: compare the average per wrong option
        double hardAvg = hardScore / 4.0;
        double easyAvg = easyScore / 3.0;
        assertTrue(hardAvg > easyAvg * 1.3, "per wrong option: hard " + hardAvg + " vs easy " + easyAvg);
    }
}
