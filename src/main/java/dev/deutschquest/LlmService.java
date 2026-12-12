package dev.deutschquest;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.deutschquest.learning.Skills;
import dev.deutschquest.llm.GroqProvider;
import dev.deutschquest.llm.LanguageProvider;
import dev.deutschquest.llm.TestProvider;
import dev.deutschquest.llm.LlmGateway;
import dev.deutschquest.llm.PlayClock;
import dev.deutschquest.llm.PlayPacer;
import dev.deutschquest.llm.QuotaLedger;
import dev.deutschquest.llm.ResponseValidator;
import dev.deutschquest.llm.SecretSource;

/**
 * Builds the LLM gateway from the settings and the environment, once. {@code gateway()} is null when the feature is off or no key exists: callers then use the
 * local fallback. The key comes from {@code GROQ_API_KEY} or {@code config/deutschquest/groq.key}; it is never in settings, packets or logs.
 */
public final class LlmService {
    /** Tags the model may use. Scenarios add their own skill tags. */
    private static final Set<String> TAGS = new HashSet<>();
    private static LlmGateway gateway;
    private static SecretSource secrets;
    private static boolean built;

    private LlmService() {}

    public static synchronized SecretSource secrets() {
        if (secrets == null) {
            secrets = SecretSource.system(Platform.configDir().resolve("deutschquest").resolve("groq.key"));
        }
        return secrets;
    }

    public static Set<String> allowedTags() {
        synchronized (TAGS) {
            if (TAGS.isEmpty()) {
                TAGS.addAll(Skills.allMapped());
                TAGS.addAll(List.of("discourse.argumentation", "discourse.register", "grammar.mood.subjunctive2", "grammar.case.dative", "grammar.case.accusative", "grammar.case.genitive",
                        "grammar.syntax.subordinate", "lexis.collocation", "mediation.summary"));
            }
            return Set.copyOf(TAGS);
        }
    }

    /** The gateway, or null if the feature is switched off or there is no key. */
    public static synchronized LlmGateway gateway() {
        String backend = Settings.llmBackend;
        if ("OFF".equals(backend) || ("CLOUD".equals(backend) && secrets().key().isEmpty())) {
            return null;
        }
        if (!built) {
            built = true;
            Path dir = Platform.configDir().resolve("deutschquest");
            boolean cloud = "CLOUD".equals(backend);
            // a local or test backend costs nothing, so the daily allowance and the pacing are out of the way
            int dailyTokens = cloud ? Settings.llmDailyTokens : 100_000_000;
            QuotaLedger ledger = new QuotaLedger(cloud ? new QuotaLedger.Limits(Settings.llmDailyRequests, dailyTokens, 20, 6000)
                    : new QuotaLedger.Limits(1_000_000, dailyTokens, 600, 10_000_000), dir.resolve(cloud ? "llm_usage.json" : "llm_usage_" + backend.toLowerCase(java.util.Locale.ROOT) + ".json"), System::currentTimeMillis);
            PlayPacer pacer = new PlayPacer(new PlayPacer.Policy(cloud ? Settings.llmHoursToExhaust : 0.5, dailyTokens, cloud ? (System.getProperty("dq.test") != null ? 40 : 4) : 400, 1000), PlayClock::activeMillis);
            LanguageProvider provider;
            if ("TEST".equals(backend)) {
                provider = new TestProvider();
            } else if ("LOCAL".equals(backend)) {
                provider = new GroqProvider(GroqProvider.newClient(), Settings.llmBaseUrl, () -> secrets().key().orElse("local"), Settings.llmModel, "whisper-large-v3-turbo", Duration.ofSeconds(60));
            } else {
                provider = new GroqProvider(GroqProvider.newClient(), GroqProvider.DEFAULT_BASE, () -> secrets().key().orElse(""), Settings.llmModel, "whisper-large-v3-turbo", Duration.ofSeconds(15));
            }
            gateway = new LlmGateway(provider, ledger, new ResponseValidator(allowedTags()), LlmGateway.Config.defaults(), List.copyOf(allowedTags()), System::currentTimeMillis, pacer);
            DeutschQuest.LOGGER.info("LLM feedback is on ({}){}", provider.name(), cloud ? "; the daily budget is paced over about " + Settings.llmHoursToExhaust + " hours of play" : "");
        }
        return gateway;
    }

    /** One line for the menu: whether the service is on, the key found, the remaining budget and the pace. Never shows the key. */
    public static String statusLine() {
        if ("OFF".equals(Settings.llmBackend)) {
            return "KI-Feedback ist aus (Einstellung llm.backend). Alles läuft offline.";
        }
        if ("TEST".equals(Settings.llmBackend)) {
            return "KI-Feedback: Testmodus (eingebauter Ersatz ohne Netz, keine echte Sprachprüfung).";
        }
        if ("LOCAL".equals(Settings.llmBackend)) {
            return "KI-Feedback: lokales Modell " + Settings.llmModel + " unter " + Settings.llmBaseUrl;
        }
        if (secrets().key().isEmpty()) {
            return "KI-Feedback ist an, aber kein Schlüssel gefunden (GROQ_API_KEY oder config/deutschquest/groq.key). Es wird lokal geprüft.";
        }
        LlmGateway g = gateway();
        QuotaLedger.Status b = g.budget();
        long wait = g.pacer() == null ? 0 : g.pacer().millisUntilNext(g.estimatedTokens()) / 1000;
        return "KI-Feedback: Modell " + Settings.llmModel + " · heute " + b.requestsToday() + " Anfragen, " + b.tokensToday() + " von " + b.limits().tokensPerDay() + " Tokens"
                + " · " + (wait <= 0 ? "bereit" : "nächste Anfrage in etwa " + (wait / 60) + " Min Spielzeit");
    }

    public static synchronized void shutdown() {
        if (gateway != null) {
            gateway.shutdown();
            gateway = null;
            built = false;
        }
    }
}
