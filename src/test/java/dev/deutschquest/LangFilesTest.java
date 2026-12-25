package dev.deutschquest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** The German strings for other mods (assets/<mod>/lang/de_de.json) must be valid JSON with real text in every entry. */
class LangFilesTest {
    @Test
    void everyGermanFileIsValidAndHasNoEmptyValues() throws IOException {
        Path assets = Paths.get("src/main/resources/assets");
        int files = 0;
        try (DirectoryStream<Path> mods = Files.newDirectoryStream(assets)) {
            for (Path mod : mods) {
                Path f = mod.resolve("lang/de_de.json");
                if (!Files.exists(f)) continue;
                files++;
                JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    String v = e.getValue().getAsString();
                    assertFalse(v.isBlank(), f + ": empty value for " + e.getKey());
                    assertFalse(v.contains("\uFFFD"), f + ": broken character in " + e.getKey());
                }
            }
        }
        assertTrue(files > 40, "German files for the mod list are present");
    }
}
