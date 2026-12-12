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
import dev.deutschquest.llm.LlmException;
import dev.deutschquest.llm.LlmGateway;
import dev.deutschquest.llm.Message;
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

    /**
     * A single tiny request to the chosen backend that says, in German, what works or exactly what does not (no key, key refused, no network, unknown model ...).
     * The reply never contains the key. {@code done} runs on a worker thread.
     */
    public static void check(java.util.function.Consumer<String> done) {
        String backend = Settings.llmBackend;
        if ("OFF".equals(backend)) {
            done.accept("Das Sprachmodell ist ausgeschaltet. Wähle Groq, Lokal oder Test.");
            return;
        }
        if ("TEST".equals(backend)) {
            done.accept("Testmodus: der eingebaute Ersatz antwortet ohne Netz. Er prüft nur Wortübereinstimmung, keine echte Sprache.");
            return;
        }
        boolean cloud = "CLOUD".equals(backend);
        if (cloud && secrets().key().isEmpty()) {
            done.accept("Kein Schlüssel gefunden: " + secrets().where() + ". Gib den Schlüssel im Menü ein (nur im Einzelspieler) oder setze GROQ_API_KEY auf dem Rechner, auf dem das Spiel läuft.");
            return;
        }
        LanguageProvider provider = cloud
                ? new GroqProvider(GroqProvider.newClient(), GroqProvider.DEFAULT_BASE, () -> secrets().key().orElse(""), Settings.llmModel, "whisper-large-v3-turbo", Duration.ofSeconds(15))
                : new GroqProvider(GroqProvider.newClient(), Settings.llmBaseUrl, () -> secrets().key().orElse("local"), Settings.llmModel, "whisper-large-v3-turbo", Duration.ofSeconds(30));
        String where = cloud ? "api.groq.com" : Settings.llmBaseUrl;
        long t0 = System.currentTimeMillis();
        provider.chat(List.of(new Message("user", "Antworte nur mit dem Wort OK.")), null, null, 200).whenComplete((r, err) -> {
            long ms = System.currentTimeMillis() - t0;
            if (err == null) {
                done.accept("Verbindung steht: " + Settings.llmModel + " hat in " + ms + " ms geantwortet. Schlüssel: " + (cloud ? secrets().where() : "nicht nötig") + ".");
                return;
            }
            LlmException e = GroqProvider.unwrap(err);
            String http = e.getMessage() == null ? "" : e.getMessage();
            done.accept(switch (e.kind()) {
                case AUTH -> "Der Schlüssel wurde abgelehnt (" + http + "). Er ist falsch kopiert, abgelaufen oder gelöscht: Erzeuge auf console.groq.com einen neuen und gib ihn noch einmal ein.";
                case NETWORK -> "Keine Verbindung zu " + where + " (" + http + "). Läuft das Internet? Blockieren Firewall, VPN oder Proxy den Zugriff? Bei LOCAL: läuft der Server (zum Beispiel Ollama)?";
                case TIMEOUT -> "Keine Antwort von " + where + " innerhalb von " + (cloud ? 15 : 30) + " Sekunden.";
                case RATE_LIMITED -> "Verbindung und Schlüssel sind in Ordnung, aber das Anfragelimit ist gerade erreicht (" + http + "). Später noch einmal.";
                case SERVER_ERROR -> where + " meldet einen Fehler (" + http + "). Später noch einmal versuchen.";
                case BAD_REQUEST, OUTPUT_INVALID -> "Der Anbieter hat die Anfrage abgelehnt (" + http + "). Meist stimmt der Modellname nicht: llm.model ist „" + Settings.llmModel + "“.";
                default -> "Fehlgeschlagen: " + e.kind() + " " + http;
            });
        });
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
