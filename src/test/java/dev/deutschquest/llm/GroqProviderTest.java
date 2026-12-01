package dev.deutschquest.llm;

import static dev.deutschquest.llm.TestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;

/** Talks to a local HTTP server that imitates Groq, so the request shape and the error handling are tested without the network. */
class GroqProviderTest {
    private HttpServer server;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> auth = new AtomicReference<>();
    private final AtomicReference<String> path = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String retryAfter;
    private volatile String reply = "{\"choices\":[{\"message\":{\"content\":\"{}\"}}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":20,\"total_tokens\":30}}";

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            body.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1));
            auth.set(ex.getRequestHeaders().getFirst("Authorization"));
            path.set(ex.getRequestURI().getPath());
            if (retryAfter != null) {
                ex.getResponseHeaders().add("Retry-After", retryAfter);
            }
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private GroqProvider provider(String model, String key) {
        return new GroqProvider(GroqProvider.newClient(), "http://127.0.0.1:" + server.getAddress().getPort() + "/openai/v1", () -> key, model, "whisper-large-v3-turbo", Duration.ofSeconds(5));
    }

    private LlmException failure(GroqProvider p) {
        ExecutionException e = assertThrows(ExecutionException.class, () -> p.chat(List.of(Message.user("x")), "s", null, 100).get(5, TimeUnit.SECONDS));
        return GroqProvider.unwrap(e);
    }

    @Test
    void sendsAStrictSchemaRequestWithTheKeyOnlyInTheHeader() throws Exception {
        RawResponse r = provider("openai/gpt-oss-20b", "SECRET-KEY-123").chat(List.of(Message.system("s"), Message.user("u")), "dq_feedback", PromptFactory.schema(DIMS), 900).get(5, TimeUnit.SECONDS);
        assertEquals("/openai/v1/chat/completions", path.get());
        assertEquals("Bearer SECRET-KEY-123", auth.get());
        assertFalse(body.get().contains("SECRET-KEY-123"), "the key is never in the body");
        JsonObject b = JsonParser.parseString(body.get()).getAsJsonObject();
        assertEquals("openai/gpt-oss-20b", b.get("model").getAsString());
        assertEquals(900, b.get("max_completion_tokens").getAsInt());
        assertEquals("low", b.get("reasoning_effort").getAsString());
        JsonObject js = b.getAsJsonObject("response_format").getAsJsonObject("json_schema");
        assertTrue(js.get("strict").getAsBoolean());
        assertEquals("dq_feedback", js.get("name").getAsString());
        assertEquals(30, r.usage().totalTokens());
        assertEquals(20, r.usage().completionTokens());
    }

    @Test
    void reasoningEffortIsOnlySentToGptOss() throws Exception {
        provider("qwen/qwen3.8-27b", "k").chat(List.of(Message.user("u")), "s", "{}", 100).get(5, TimeUnit.SECONDS);
        assertFalse(JsonParser.parseString(body.get()).getAsJsonObject().has("reasoning_effort"));
    }

    @Test
    void rateLimitCarriesRetryAfter() {
        status = 429;
        retryAfter = "2";
        LlmException e = failure(provider("m", "k"));
        assertEquals(LlmException.Kind.RATE_LIMITED, e.kind());
        assertEquals(2000, e.retryAfterMillis());
    }

    @Test
    void mapsStatusCodes() {
        status = 500;
        assertEquals(LlmException.Kind.SERVER_ERROR, failure(provider("m", "k")).kind());
        status = 401;
        assertEquals(LlmException.Kind.AUTH, failure(provider("m", "k")).kind());
        status = 400;
        assertEquals(LlmException.Kind.BAD_REQUEST, failure(provider("m", "k")).kind());
    }

    @Test
    void errorsNeverContainTheKeyOrTheBody() {
        status = 500;
        reply = "{\"error\":\"leaked SECRET-KEY-123 and the prompt\"}";
        LlmException e = failure(provider("m", "SECRET-KEY-123"));
        assertFalse(e.getMessage().contains("SECRET-KEY-123"));
        assertFalse(e.getMessage().contains("prompt"));
    }

    @Test
    void aCutOffStrictJsonReplyIsRecognisedWithoutLeakingTheBody() {
        status = 400;
        reply = "{\"error\":{\"message\":\"Failed to generate JSON for the prompt: SECRET-PROMPT-TEXT\",\"type\":\"invalid_request_error\",\"code\":\"json_validate_failed\"}}";
        LlmException e = failure(provider("m", "k"));
        assertEquals(LlmException.Kind.OUTPUT_INVALID, e.kind());
        assertFalse(e.getMessage().contains("SECRET-PROMPT-TEXT"));
        status = 400;
        reply = "{\"error\":{\"code\":\"something-else\"}}";
        assertEquals(LlmException.Kind.BAD_REQUEST, failure(provider("m", "k")).kind());
    }

    @Test
    void aMissingKeyFailsBeforeAnyRequest() {
        LlmException e = failure(provider("m", ""));
        assertEquals(LlmException.Kind.AUTH, e.kind());
        assertNull(body.get(), "nothing was sent");
    }

    @Test
    void timeoutBecomesATimeoutError() {
        server.removeContext("/");
        server.createContext("/", ex -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            ex.close();
        });
        GroqProvider p = new GroqProvider(GroqProvider.newClient(), "http://127.0.0.1:" + server.getAddress().getPort() + "/v1", () -> "k", "m", "w", Duration.ofMillis(300));
        assertEquals(LlmException.Kind.TIMEOUT, failure(p).kind());
    }

    @Test
    void transcriptionPostsMultipartWithTheGermanHint() throws Exception {
        reply = "{\"text\":\"Hallo Welt\"}";
        RawResponse r = provider("m", "k").transcribe(new byte[] {1, 2, 3}, "clip.wav", "de").get(5, TimeUnit.SECONDS);
        assertEquals("Hallo Welt", r.content());
        assertEquals("/openai/v1/audio/transcriptions", path.get());
        String b = body.get();
        assertTrue(b.contains("name=\"model\"") && b.contains("whisper-large-v3-turbo"));
        assertTrue(b.contains("name=\"language\"") && b.contains("\r\n\r\nde\r\n"));
        assertTrue(b.contains("filename=\"clip.wav\""));
    }
}
