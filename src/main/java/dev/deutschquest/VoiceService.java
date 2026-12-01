package dev.deutschquest;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import dev.deutschquest.llm.LlmGateway;
import dev.deutschquest.voice.ChunkAssembler;
import dev.deutschquest.voice.Wav;
import net.minecraft.server.level.ServerPlayer;

/**
 * Speech to text for the writing screen. A clip is only accepted while that player has a writing screen open, only if the server allows voice upload AND the player
 * turned it on themselves, and only in the one audio format the client records. The audio is held in memory just for the call; it is never written to disk or logged.
 * The transcript goes back to the player to read and correct before anything is submitted.
 */
final class VoiceService {
    private static final ChunkAssembler ASSEMBLER = new ChunkAssembler();
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    private static final long MIN_GAP_MS = 3000;

    private VoiceService() {}

    /** Whether the microphone button is offered to this player: server switch on, a model service with a key, and the player's own opt-in. */
    static boolean allowed(ServerPlayer p) {
        return Settings.voiceUpload && Settings.llmEnabled && DeutschQuest.data(p).voiceConsent && LlmService.gateway() != null;
    }

    static void forget(UUID id) {
        ASSEMBLER.forget(id);
        LAST.remove(id);
    }

    static void onChunk(ServerPlayer p, int seq, int total, byte[] data) {
        if (p == null) {
            return;
        }
        if (!allowed(p) || !Net.isWriting(p.getUUID())) {
            ASSEMBLER.forget(p.getUUID());
            Net.sendTranscript(p, "", "Sprachaufnahme ist nicht eingeschaltet (Menü > Einstellungen).");
            return;
        }
        byte[] wav;
        try {
            wav = ASSEMBLER.add(p.getUUID(), seq, total, data);
        } catch (IllegalArgumentException e) {
            Net.sendTranscript(p, "", "Die Aufnahme konnte nicht übertragen werden. Bitte noch einmal versuchen.");
            return;
        }
        if (wav == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST.get(p.getUUID());
        if (last != null && now - last < MIN_GAP_MS) {
            Net.sendTranscript(p, "", "Bitte einen Moment warten, bevor Sie wieder aufnehmen.");
            return;
        }
        LAST.put(p.getUUID(), now);
        int millis;
        try {
            millis = Wav.validate(wav);
        } catch (IllegalArgumentException e) {
            Net.sendTranscript(p, "", "Die Aufnahme war zu kurz oder hatte ein falsches Format.");
            return;
        }
        LlmGateway gw = LlmService.gateway();
        if (gw == null) {
            Net.sendTranscript(p, "", "Spracherkennung ist nicht verfügbar.");
            return;
        }
        var server = p.getServer();
        UUID id = p.getUUID();
        gw.transcribe(id, wav, (millis + 999) / 1000).thenAccept(t -> server.execute(() -> {
            ServerPlayer again = server.getPlayerList().getPlayer(id);
            if (again == null || !Net.isWriting(id)) {
                return;
            }
            if (t.ok()) {
                Net.sendTranscript(again, t.text(), t.text().isBlank() ? "Es wurde nichts erkannt. Bitte deutlicher oder näher am Mikrofon sprechen." : "");
            } else {
                Net.sendTranscript(again, "", describe(t.reason()));
            }
        }));
    }

    private static String describe(LlmGateway.Reason r) {
        return switch (r) {
            case BUDGET -> "Das Tagesbudget für KI-Dienste ist aufgebraucht. Tippen Sie den Text.";
            case PACED -> "Spracherkennung ist über die Spielzeit verteilt; gerade ist keine frei. Tippen Sie den Text oder versuchen Sie es später.";
            case BUSY -> "Eine andere Aufnahme wird noch verarbeitet.";
            case RATE_LIMITED -> "Der Dienst bittet um eine Pause.";
            case AUTH -> "Der Schlüssel wurde abgelehnt.";
            case TIMEOUT -> "Der Dienst hat nicht rechtzeitig geantwortet.";
            case CANCELLED -> "";
            default -> "Der Dienst ist gerade nicht erreichbar. Tippen Sie den Text.";
        };
    }
}
