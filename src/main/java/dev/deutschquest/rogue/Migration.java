package dev.deutschquest.rogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import dev.deutschquest.CrossWorld;
import dev.deutschquest.DataStore;
import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Platform;
import dev.deutschquest.Settings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerPlayer;

/** The clean break: old learning progress and the old quest book are backed up once and then started afresh. Nothing is deleted without a copy. */
public final class Migration {
    private Migration() {}

    private static Path backup() {
        return Platform.configDir().resolve("deutschquest").resolve("backup_pre_roguelite");
    }

    /** Backs up and resets one player's learning data, once. */
    public static void player(ServerPlayer p, RogueData.Rec r) {
        if (r.migrated) {
            return;
        }
        r.migrated = true;
        if (!Settings.rogueCleanBreak) {
            return;
        }
        DataStore ds = DataStore.get(p.server);
        if (!ds.has(p.getUUID())) {
            return;
        }
        try {
            Files.createDirectories(backup());
            CompoundTag nbt = ds.of(p.getUUID()).toNbt();
            NbtIo.writeCompressed(nbt, backup().resolve(p.getUUID() + ".nbt").toFile());
            Path profile = CrossWorld.file(p.getUUID());
            if (Files.exists(profile)) {
                Files.move(profile, backup().resolve(p.getUUID() + "-profile.json"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            DeutschQuest.LOGGER.error("[rogue] the backup of the old progress failed; it is kept as it is: {}", e.toString());
            r.migrated = false;
            return;
        }
        ds.reset(p.getUUID());
        DeutschQuest.LOGGER.info("[rogue] learning progress of {} was backed up to {} and reset", p.getGameProfile().getName(), backup());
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
