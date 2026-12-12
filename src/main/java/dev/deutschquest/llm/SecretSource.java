package dev.deutschquest.llm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Where the API key comes from: the environment variable {@code GROQ_API_KEY} of the server process, or an owner-only file. The key is never put into
 * settings, jars, resource packs, packets or logs, and this class never logs it.
 */
public final class SecretSource {
    private final Function<String, String> env;
    private final Path file;

    public SecretSource(Function<String, String> env, Path file) {
        this.env = env;
        this.file = file;
    }

    public static SecretSource system(Path file) {
        return new SecretSource(System::getenv, file);
    }

    public Path file() {
        return file;
    }

    /** True if the key comes from the environment variable (which wins over the file). */
    public boolean fromEnv() {
        String v = env.apply("GROQ_API_KEY");
        return v != null && !v.isBlank();
    }

    public Optional<String> key() {
        String v = env.apply("GROQ_API_KEY");
        if (v != null && !v.isBlank()) {
            return Optional.of(v.strip());
        }
        if (file != null && Files.isRegularFile(file) && (ownerOnly(file) || tighten(file))) {
            try {
                String s = Files.readString(file, StandardCharsets.UTF_8).strip();
                return s.isEmpty() ? Optional.empty() : Optional.of(s);
            } catch (IOException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** True where the file system has no POSIX permissions (Windows: rely on the user profile) or when no group/other bits are set. */
    static boolean ownerOnly(Path f) {
        try {
            Set<PosixFilePermission> p = Files.getPosixFilePermissions(f);
            return !p.contains(PosixFilePermission.GROUP_READ) && !p.contains(PosixFilePermission.OTHERS_READ)
                    && !p.contains(PosixFilePermission.GROUP_WRITE) && !p.contains(PosixFilePermission.OTHERS_WRITE);
        } catch (UnsupportedOperationException | IOException e) {
            return true;
        }
    }

    /** A key file made with a text editor is usually readable by others (mode 644). Instead of silently ignoring it, make it owner-only; false if that is not possible. */
    static boolean tighten(Path f) {
        try {
            Files.setPosixFilePermissions(f, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
            return ownerOnly(f);
        } catch (UnsupportedOperationException | IOException e) {
            return false;
        }
    }

    /** Writes the key to the file (owner-only) and nothing else; used by the in-game key field on a single-player machine. */
    public static void save(Path file, String key) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, key.strip() + "\n", StandardCharsets.UTF_8);
        try {
            Files.setPosixFilePermissions(file, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        } catch (UnsupportedOperationException e) {
            // Windows: the user profile is the protection
        }
    }

    /** Where the key was found, or why not (never the key itself). */
    public String where() {
        String v = env.apply("GROQ_API_KEY");
        if (v != null && !v.isBlank()) {
            return "Umgebungsvariable GROQ_API_KEY";
        }
        if (file == null || !Files.exists(file)) {
            return "keine Schlüsseldatei (" + (file == null ? "?" : file.toString()) + ")";
        }
        if (key().isPresent()) {
            return "Schlüsseldatei " + file;
        }
        return "Schlüsseldatei " + file + " ist leer oder nicht lesbar";
    }

    /** A status line for the player's menu: says only whether a key exists. */
    public String describe() {
        return key().isPresent() ? "key found" : "no key (set GROQ_API_KEY or create an owner-only key file)";
    }
}
