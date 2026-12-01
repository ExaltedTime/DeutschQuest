package dev.deutschquest.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The skill taxonomy. A skill id is "category.area[.detail]"; the first part is the dashboard category. Existing content is mapped onto it
 * by its grammar topic or vocabulary category, so every old exercise already feeds the new model.
 */
public final class Skills {
    public static final List<String> CATEGORIES = List.of("grammar", "lexis", "reading", "discourse", "writing", "speaking", "listening", "mediation");

    /** German label of each dashboard category. */
    public static final Map<String, String> LABELS = Map.of(
            "grammar", "Grammatik und Syntax", "lexis", "Wortschatz", "reading", "Leseverstehen", "discourse", "Register und Diskurs",
            "writing", "Schreiben", "speaking", "Sprechen", "listening", "Hören", "mediation", "Sprachmittlung");

    private static final Map<String, String> TOPIC = new LinkedHashMap<>();

    static {
        String[][] t = {
            {"artikel", "grammar.article"}, {"kasus", "grammar.case"}, {"praeposition", "grammar.prepositions"}, {"pronomen", "grammar.pronouns"},
            {"plural", "grammar.plural"}, {"praesens", "grammar.tense"}, {"praeteritum", "grammar.tense"}, {"perfekt", "grammar.tense"},
            {"zeitform", "grammar.tense"}, {"futur", "grammar.tense"}, {"modal", "grammar.modal"}, {"trennbar", "grammar.verbs.separable"},
            {"vermutung", "grammar.modality.assumption"}, {"imperativ", "grammar.imperative"}, {"negation", "grammar.negation"},
            {"adjektivendung", "grammar.adjective.endings"}, {"komparativ", "grammar.comparison"}, {"reflexiv", "grammar.verbs.reflexive"},
            {"verbpraep", "lexis.verb.preposition"}, {"genitiv", "grammar.case.genitive"}, {"ndeklination", "grammar.noun.n-declension"},
            {"wortstellung", "grammar.syntax.wordorder"}, {"nebensatz", "grammar.syntax.subordinate"}, {"relativ", "grammar.syntax.relative"},
            {"konnektor", "grammar.connectors"}, {"konjunktiv2", "grammar.mood.subjunctive2"}, {"konjunktiv1", "grammar.mood.subjunctive1"},
            {"passiv", "grammar.passive"}, {"partizip", "grammar.participle"}, {"nominal", "grammar.nominalisation"},
            {"funktionsverb", "lexis.collocation"}, {"nomenpraep", "lexis.collocation"}, {"wortbildung", "lexis.wordformation"},
            {"szenario", "discourse.register"}, {"text", "reading.comprehension"}, {"umformung", "grammar.transformation"},
            {"fehler", "grammar.error-correction"}, {"gesetz", "reading.legal"}, {"synonym", "lexis.synonymy"}, {"chronik", "reading.comprehension"},
        };
        for (String[] r : t) {
            TOPIC.put(r[0], r[1]);
        }
    }

    private Skills() {}

    /** Skills exercised by a grammar or practice exercise of this topic. */
    public static List<String> forTopic(String topic) {
        String s = TOPIC.get(topic);
        return List.of(s != null ? s : "grammar.general");
    }

    /** Skills exercised by a vocabulary word: its category, and the grammatical gender for nouns. */
    public static List<String> forWord(String category, boolean noun, boolean articleQuestion) {
        String c = "lexis.vocab." + (category == null || category.isBlank() ? "general" : category);
        return noun && articleQuestion ? List.of(c, "grammar.gender") : List.of(c);
    }

    public static String category(String skillId) {
        int i = skillId.indexOf('.');
        return i < 0 ? skillId : skillId.substring(0, i);
    }

    /** All skill ids mentioned by the topic map (for the dashboard's "not yet practised" list). */
    public static java.util.Collection<String> allMapped() {
        return new java.util.LinkedHashSet<>(TOPIC.values());
    }
}
