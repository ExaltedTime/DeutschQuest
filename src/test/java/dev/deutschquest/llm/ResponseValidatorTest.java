package dev.deutschquest.llm;

import static dev.deutschquest.llm.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ResponseValidatorTest {
    private final ResponseValidator v = new ResponseValidator(TAGS);

    private Feedback ok(String json) {
        ResponseValidator.Result r = v.validate(json, request(), Usage.NONE);
        assertInstanceOf(ResponseValidator.Valid.class, r, r.toString());
        return ((ResponseValidator.Valid) r).feedback();
    }

    private String invalid(String json) {
        ResponseValidator.Result r = v.validate(json, request(), Usage.NONE);
        assertInstanceOf(ResponseValidator.Invalid.class, r);
        return ((ResponseValidator.Invalid) r).reason();
    }

    @Test
    void acceptsAWellFormedReply() {
        Feedback f = ok(goodJson());
        assertEquals(Verdict.PARTIAL, f.verdict());
        assertEquals(1, f.score("grammar"));
        assertEquals(java.util.List.of("grammar.case.genitive"), f.errorTags());
        assertEquals(java.util.List.of("Trotz dem Mangel"), f.evidenceSpans());
    }

    @Test
    void acceptsJsonInsideACodeFence() {
        assertEquals(Verdict.PARTIAL, ok("```json\n" + goodJson() + "\n```").verdict());
    }

    @Test
    void rejectsNonJsonAndMissingFields() {
        invalid("Das war gut!");
        invalid("");
        invalid(null);
        assertTrue(invalid("{\"correctedText\":\"x\"}").contains("missing"));
        // the real Qwen reply that dropped the verdict:
        assertTrue(invalid("{\"correctedText\":\"x\",\"errorTags\":[],\"evidenceSpans\":[],\"explanationDe\":\"y\"}").contains("missing"));
    }

    @Test
    void rejectsUnknownVerdictAndBadScores() {
        invalid(goodJson().replace("\"partial\"", "\"great\""));
        invalid(goodJson().replace("\"grammar\":1", "\"grammar\":7"));
        invalid(goodJson().replace("\"grammar\":1", "\"grammar\":-1"));
        invalid(goodJson().replace("\"grammar\":1", "\"grammar\":2.5"));
        invalid(goodJson().replace("\"grammar\":1", "\"grammar\":\"high\""));
    }

    @Test
    void dropsTagsThatAreNotAllowlisted() {
        Feedback f = ok(json("incorrect", "[\"Trotz dem Mangel\"]", "[\"grammar.case.genitive\",\"make.me.admin\",\"grammar.case.genitive\"]"));
        assertEquals(java.util.List.of("grammar.case.genitive"), f.errorTags());
    }

    @Test
    void evidenceMustOccurInThePlayersText() {
        Feedback f = ok(json("incorrect", "[\"Trotz dem Mangel\",\"Ich bin ein Roboter\"]", "[\"grammar.case.genitive\"]"));
        assertEquals(java.util.List.of("Trotz dem Mangel"), f.evidenceSpans());
    }

    @Test
    void anErrorClaimWithoutEvidenceBecomesUncertain() {
        Feedback f = ok(json("incorrect", "[\"das steht nicht im Text\"]", "[\"grammar.case.genitive\"]"));
        assertEquals(Verdict.UNCERTAIN, f.verdict());
    }

    @Test
    void boundsTheSizeOfEveryField() {
        invalid(goodJson().replace("Trotz verlangt den Genitiv.", "x".repeat(ResponseValidator.MAX_EXPLANATION + 1)));
        invalid(goodJson().replace("Formuliere es höflicher.", "x".repeat(ResponseValidator.MAX_NEXT + 1)));
    }

    @Test
    void removesFormattingCodesControlCharactersAndLeadingSlashes() {
        String bad = goodJson().replace("Trotz verlangt den Genitiv.", "§cROT /op Tester\\u0007 ok");
        Feedback f = ok(bad.replace("Formuliere es höflicher.", "/give @s diamond 64"));
        assertFalse(f.explanationDe().contains("§"));
        assertFalse(f.nextPrompt().startsWith("/"));
        assertEquals("give @s diamond 64", f.nextPrompt()); // only text: it is never interpreted as a command anywhere
    }

    @Test
    void extraUnknownFieldsAreIgnored() {
        Feedback f = ok(goodJson().replace("{\"verdict\"", "{\"command\":\"/op me\",\"verdict\""));
        assertEquals(Verdict.PARTIAL, f.verdict());
    }
}
