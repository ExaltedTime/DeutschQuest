package dev.deutschquest;

import dev.deutschquest.api.DeutschQuestApi;
import dev.deutschquest.api.DeutschQuestPlugin;

/** Registers a few words through the public API (this also exercises the API on every start). */
public final class BuiltinPlugin implements DeutschQuestPlugin {
    @Override
    public void register(DeutschQuestApi api) {
        api.addWord("", "das", "Zertifikat", "Zertifikate", "certificate", "alltag",
                "Er hat das [[Zertifikat]] mit Auszeichnung bestanden.", "He passed the certificate with distinction.", "B2");
        api.addWord("", "das", "Niveau", "Niveaus", "level/standard", "alltag",
                "Sie spricht Deutsch auf hohem [[Niveau]].", "She speaks German at a high level.", "B2");
    }
}
