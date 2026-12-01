package dev.deutschquest.llm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Groq's OpenAI-compatible endpoint with {@link HttpClient}. Chat uses strict JSON-schema output; transcription posts multipart audio.
 * The key is read through a supplier at call time and only placed in the Authorization header. Bodies and keys are never logged.
 */
public final class GroqProvider implements LanguageProvider {
    public static final String DEFAULT_BASE = "https://api.groq.com/openai/v1";

    private final HttpClient http;
    private final String base;
    private final Supplier<String> key;
    private final String chatModel;
    private final String sttModel;
    private final Duration timeout;

    public GroqProvider(HttpClient http, String base, Supplier<String> key, String chatModel, String sttModel, Duration timeout) {
        this.http = http;
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.key = key;
        this.chatModel = chatModel;
        this.sttModel = sttModel;
        this.timeout = timeout;
    }

    public static HttpClient newClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Override
    public String name() {
        return "groq:" + chatModel;
    }

    @Override
    public CompletableFuture<RawResponse> chat(List<Message> messages, String schemaName, String schemaJson, int maxCompletionTokens) {
        String k = key.get();
        if (k == null || k.isBlank()) {
            return CompletableFuture.failedFuture(new LlmException(LlmException.Kind.AUTH, "no API key configured"));
        }
        JsonObject body = new JsonObject();
        body.addProperty("model", chatModel);
        body.addProperty("max_completion_tokens", maxCompletionTokens);
        body.addProperty("temperature", 0.2);
        if (chatModel.startsWith("openai/gpt-oss")) {
            body.addProperty("reasoning_effort", "low"); // the hidden reasoning counts against max_completion_tokens
        }
        JsonArray msgs = new JsonArray();
        for (Message m : messages) {
            JsonObject o = new JsonObject();
            o.addProperty("role", m.role());
            o.addProperty("content", m.content());
            msgs.add(o);
        }
        body.add("messages", msgs);
        if (schemaJson != null) {
            JsonObject js = new JsonObject();
            js.addProperty("name", schemaName);
            js.addProperty("strict", true);
            js.add("schema", JsonParser.parseString(schemaJson));
            JsonObject rf = new JsonObject();
            rf.addProperty("type", "json_schema");
            rf.add("json_schema", js);
            body.add("response_format", rf);
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + "/chat/completions"))
                .timeout(timeout)
                .header("Authorization", "Bearer " + k)
                .header("Content-Type", "application/json")
                .header("User-Agent", "DeutschQuest")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).handle((resp, err) -> {
            if (err != null) {
                throw wrap(err);
            }
            return parseChat(resp);
        });
    }

    @Override
    public CompletableFuture<RawResponse> transcribe(byte[] audio, String filename, String languageHint) {
        String k = key.get();
        if (k == null || k.isBlank()) {
            return CompletableFuture.failedFuture(new LlmException(LlmException.Kind.AUTH, "no API key configured"));
        }
        String boundary = "dq" + Long.toHexString(System.nanoTime());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            part(out, boundary, "model", sttModel);
            part(out, boundary, "language", languageHint == null ? "de" : languageHint);
            part(out, boundary, "response_format", "json");
            part(out, boundary, "temperature", "0");
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename.replaceAll("[^A-Za-z0-9._-]", "_")
                    + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(audio);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            return CompletableFuture.failedFuture(new LlmException(LlmException.Kind.BAD_REQUEST, "could not build the upload"));
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + "/audio/transcriptions"))
                .timeout(timeout.multipliedBy(2))
                .header("Authorization", "Bearer " + k)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("User-Agent", "DeutschQuest")
                .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                .build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).handle((resp, err) -> {
            if (err != null) {
                throw wrap(err);
            }
            failIfError(resp);
            JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
            return new RawResponse(o.has("text") ? o.get("text").getAsString() : "", Usage.NONE, sttModel);
        });
    }

    private static void part(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private RawResponse parseChat(HttpResponse<String> resp) {
        failIfError(resp);
        try {
            JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
            String content = o.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
            Usage usage = Usage.NONE;
            if (o.has("usage") && o.get("usage").isJsonObject()) {
                JsonObject u = o.getAsJsonObject("usage");
                usage = new Usage(num(u, "prompt_tokens"), num(u, "completion_tokens"), num(u, "total_tokens"));
            }
            return new RawResponse(content, usage, chatModel);
        } catch (RuntimeException e) {
            throw new CompletionExceptionHolder(new LlmException(LlmException.Kind.SERVER_ERROR, "unreadable response"));
        }
    }

    private static int num(JsonObject o, String f) {
        JsonElement e = o.get(f);
        return e != null && e.isJsonPrimitive() ? e.getAsInt() : 0;
    }

    private static void failIfError(HttpResponse<String> resp) {
        int s = resp.statusCode();
        if (s >= 200 && s < 300) {
            return;
        }
        LlmException.Kind kind;
        if (s == 429) {
            kind = LlmException.Kind.RATE_LIMITED;
        } else if (s == 401 || s == 403) {
            kind = LlmException.Kind.AUTH;
        } else if (s >= 500) {
            kind = LlmException.Kind.SERVER_ERROR;
        } else if (s == 400 && "json_validate_failed".equals(errorCode(resp.body()))) {
            kind = LlmException.Kind.OUTPUT_INVALID; // the model's strict JSON was cut off or did not fit the schema (often: reasoning used up the token cap)
        } else {
            kind = LlmException.Kind.BAD_REQUEST;
        }
        throw new CompletionExceptionHolder(new LlmException(kind, "HTTP " + s, retryAfter(resp)));
    }

    /** Only the short machine code of an error body (never its text, which may echo the prompt). */
    static String errorCode(String body) {
        try {
            JsonObject e = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("error");
            String c = e.has("code") ? e.get("code").getAsString() : "";
            return c.matches("[a-z0-9_]{1,40}") ? c : "";
        } catch (RuntimeException ex) {
            return "";
        }
    }

    /** Retry-After in seconds (possibly fractional) -> millis; 0 if absent or an HTTP date. */
    static long retryAfter(HttpResponse<String> resp) {
        return resp.headers().firstValue("retry-after").map(v -> {
            try {
                return (long) (Double.parseDouble(v.strip()) * 1000);
            } catch (NumberFormatException e) {
                return 0L;
            }
        }).orElse(0L);
    }

    private static RuntimeException wrap(Throwable t) {
        Throwable c = t instanceof java.util.concurrent.CompletionException && t.getCause() != null ? t.getCause() : t;
        if (c instanceof CompletionExceptionHolder h) {
            return h;
        }
        if (c instanceof HttpTimeoutException) {
            return new CompletionExceptionHolder(new LlmException(LlmException.Kind.TIMEOUT, "request timed out"));
        }
        if (c instanceof LlmException le) {
            return new CompletionExceptionHolder(le);
        }
        return new CompletionExceptionHolder(new LlmException(LlmException.Kind.NETWORK, c.getClass().getSimpleName()));
    }

    /** Carries a checked {@link LlmException} through the unchecked future pipeline. */
    static final class CompletionExceptionHolder extends RuntimeException {
        CompletionExceptionHolder(LlmException cause) {
            super(cause.getMessage(), cause, false, false);
        }

        LlmException llm() {
            return (LlmException) getCause();
        }
    }

    /** Unwraps whatever a future failed with into an {@link LlmException}. */
    public static LlmException unwrap(Throwable t) {
        Throwable c = t;
        while (c != null) {
            if (c instanceof LlmException le) {
                return le;
            }
            if (c instanceof CompletionExceptionHolder h) {
                return h.llm();
            }
            if (c instanceof java.util.concurrent.TimeoutException) {
                return new LlmException(LlmException.Kind.TIMEOUT, "deadline passed");
            }
            c = c.getCause();
        }
        return new LlmException(LlmException.Kind.NETWORK, t == null ? "unknown" : t.getClass().getSimpleName());
    }
}
