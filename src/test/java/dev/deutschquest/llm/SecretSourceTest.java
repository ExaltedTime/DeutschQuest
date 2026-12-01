package dev.deutschquest.llm;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SecretSourceTest {
    @Test
    void theEnvironmentVariableWins(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("key");
        Files.writeString(f, "file-key");
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-------"));
        assertEquals("env-key", new SecretSource(Map.of("GROQ_API_KEY", " env-key ")::get, f).key().orElseThrow());
    }

    @Test
    void anOwnerOnlyFileIsUsedAndAWorldReadableOneIsRefused(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("key");
        Files.writeString(f, "file-key\n");
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-------"));
        assertEquals("file-key", new SecretSource(k -> null, f).key().orElseThrow());
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-r--r--"));
        assertTrue(new SecretSource(k -> null, f).key().isEmpty(), "a key that others can read is not used");
    }

    @Test
    void noKeyAnywhereIsFineAndDescribeNeverShowsTheKey(@TempDir Path dir) {
        SecretSource s = new SecretSource(k -> null, dir.resolve("none"));
        assertTrue(s.key().isEmpty());
        assertFalse(new SecretSource(Map.of("GROQ_API_KEY", "abc123")::get, null).describe().contains("abc123"));
    }
}
