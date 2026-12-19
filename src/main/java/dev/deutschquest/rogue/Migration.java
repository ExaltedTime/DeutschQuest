package dev.deutschquest.rogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Platform;

/** The old FTB quest chapters of the learning layer are moved aside once. Nothing is deleted without a copy. */
public final class Migration {
    private Migration() {}

    private static Path backup() {
        return Platform.configDir().resolve("deutschquest").resolve("backup_pre_roguelite");
    }

    /** Moves the old chapters aside once. */
    public static void retireQuestBook() {
        if (!Platform.isModLoaded("ftbquests")) {
            return;
        }
        Path root = Platform.configDir().resolve("ftbquests").resolve("quests");
        Path marker = root.resolve("deutschquest.retired");
        Path chapters = root.resolve("chapters");
        try {
            if (Files.exists(marker)) {
                return;
            }
            if (Files.isDirectory(chapters)) {
                Path to = backup().resolve("ftbquests_chapters");
                Files.createDirectories(backup());
                if (Files.exists(to)) {
                    to = backup().resolve("ftbquests_chapters_" + System.currentTimeMillis());
                }
                Files.move(chapters, to);
                Files.createDirectories(chapters);
            }
            Files.createDirectories(root);
            Files.writeString(marker, "retired by the roguelite layer; the old chapters are in " + backup() + "\n");
            DeutschQuest.LOGGER.info("[rogue] the old quest chapters were moved to {}", backup());
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("[rogue] could not retire the old quest book: {}", e.toString());
        }
    }
}
