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
    void anOwnerOnlyFileIsUsedAndAWorldReadableOneIsTightenedThenUsed(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("key");
        Files.writeString(f, "file-key\n");
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-------"));
        assertEquals("file-key", new SecretSource(k -> null, f).key().orElseThrow());
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-r--r--"));
        assertEquals("file-key", new SecretSource(k -> null, f).key().orElseThrow(), "a key file made with an editor (mode 644) is used");
        assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(f), "and made owner-only");
    }

    @Test
    void saveWritesAnOwnerOnlyFile(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("sub").resolve("groq.key");
        SecretSource.save(f, "  gsk_abc  ");
        assertEquals("gsk_abc", new SecretSource(k -> null, f).key().orElseThrow());
        assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(f));
    }

    @Test
    void noKeyAnywhereIsFineAndDescribeNeverShowsTheKey(@TempDir Path dir) {
        SecretSource s = new SecretSource(k -> null, dir.resolve("none"));
        assertTrue(s.key().isEmpty());
        assertFalse(new SecretSource(Map.of("GROQ_API_KEY", "abc123")::get, null).describe().contains("abc123"));
    }
}
