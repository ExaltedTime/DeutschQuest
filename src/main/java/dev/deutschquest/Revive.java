package dev.deutschquest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;

/**
 * Death has a price: you only come back if you have a revive token, and tokens are earned by finishing
 * real tasks (your English presentations). Without one you stay a spectator ("Geist") until you do.
 */
public final class Revive {
    private Revive() {}

    /** Called after a player respawned (alive == false means they died). */
    public static void onRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
        if (alive || !Settings.deathLock) {
            return;
        }
        PlayerData d = DeutschQuest.data(newPlayer);
        BlockPos where = oldPlayer.blockPosition();
        if (d.lives > 0) {
            d.lives--;
            newPlayer.sendSystemMessage(Msg.bi("Du wurdest wiederbelebt. Übrige Leben: " + d.lives, "You were revived. Lives left: " + d.lives, ChatFormatting.YELLOW));
            return;
        }
        d.ghost = true;
        newPlayer.setGameMode(GameType.SPECTATOR);
        Msg.title(newPlayer, Msg.bi("Du bist ein Geist", "You are a ghost", ChatFormatting.GRAY),
                Msg.bi("Wiederbeleben: eine Präsentation fertig machen", "To revive: finish a presentation", ChatFormatting.YELLOW));
        newPlayer.sendSystemMessage(Msg.bi("Du bist gestorben und hast kein Leben übrig. ", "You died and have no lives left. ", ChatFormatting.RED)
                .append(Component.literal("Wiederbelebung: eine echte Aufgabe erledigen und im Menü (Taste K) melden. ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("Deine Sachen liegen bei " + where.getX() + " " + where.getY() + " " + where.getZ() + ".").withStyle(ChatFormatting.GRAY)));
    }

    /** Brings a ghost back (called when a task is finished). */
    public static void revive(ServerPlayer p, PlayerData d) {
        if (!d.ghost) {
            return;
        }
        if (d.lives > 0) {
            d.lives--;
        }
        d.ghost = false;
        p.setGameMode(GameType.SURVIVAL);
        Msg.title(p, Msg.bi("Wiederbelebt!", "Revived!", ChatFormatting.GREEN), Msg.bi("Danke für die Arbeit", "Thanks for the work", ChatFormatting.GRAY));
        Msg.sound(p, SoundEvents.TOTEM_USE, 1.0f);
        p.sendSystemMessage(Msg.bi("Du lebst wieder. Hol dir deine Sachen zurück!", "You are alive again.", ChatFormatting.GREEN));
    }

    /** Called every second. Keeps ghosts in spectator mode and reminds them how to come back. */
    public static void tick(ServerPlayer p, PlayerData d) {
        if (!d.ghost) {
            return;
        }
        if (!p.isSpectator()) {
            p.setGameMode(GameType.SPECTATOR);
        }
        if (p.tickCount % 1200 == 0) {
            p.sendSystemMessage(Msg.bi("Geist: Mach eine Präsentation fertig und tippe /aufgabe fertig.", "Ghost: finish a presentation, then /aufgabe fertig.", ChatFormatting.GRAY));
        }
    }
}
