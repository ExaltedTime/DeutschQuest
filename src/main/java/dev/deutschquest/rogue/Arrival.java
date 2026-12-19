package dev.deutschquest.rogue;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import dev.deutschquest.Net;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The loading screen that covers a player while the mod is still working on them: at a login (the camp is checked, other mods' handbooks are taken out of the inventory,
 * the research list is sent) and when an expedition starts (the arena is built around them). The client shows a screen with a bar; the world is not paused, so the player is
 * made safe instead. When the work is done the screen is taken away and the next thing (the welcome menu, the briefing) may open.
 */
public final class Arrival {
    /** A job that has not finished by then ends anyway (ticks). */
    private static final int LIMIT = 20 * 15;

    private static final class Job {
        final int start;
        final int minTicks;
        final String[] steps;
        final Runnable done;
        boolean stripped;
        int shownStep = -1;

        Job(int start, int minTicks, String[] steps, Runnable done) {
            this.start = start;
            this.minTicks = minTicks;
            this.steps = steps;
            this.done = done;
        }
    }

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    private Arrival() {}

    /** True while this player is behind a loading screen: they cannot be hurt. */
    public static boolean loading(UUID id) {
        return JOBS.containsKey(id);
    }

    /** Puts the loading screen up for a login. {@code done} runs when it is taken away. */
    public static void atLogin(ServerPlayer p, Runnable done) {
        begin(p, 60, new String[] {"Lager wird geladen", "Mitgebrachtes wird geprüft", "Dein Empfang wird vorbereitet"}, done);
    }

    /** Puts the loading screen up for the start of an expedition. */
    public static void atDeparture(ServerPlayer p, Runnable done) {
        begin(p, 50, new String[] {"Das Gelände entsteht", "Ausrüstung wird geprüft", "Aufbruch"}, done);
    }

    /** Puts the loading screen up for the way home from an expedition. */
    public static void atReturn(ServerPlayer p, Runnable done) {
        begin(p, 30, new String[] {"Zurück ins Lager", "Beute wird eingelagert", "Das Lager öffnet"}, done);
    }

    private static void begin(ServerPlayer p, int minTicks, String[] steps, Runnable done) {
        if (p instanceof net.minecraftforge.common.util.FakePlayer) {
            done.run();
            return;
        }
        JOBS.put(p.getUUID(), new Job(p.server.getTickCount(), minTicks, steps, done));
        Net.loading(p, steps[0], 4);
    }

    public static void forget(UUID id) {
        JOBS.remove(id);
    }

    public static void clear() {
        JOBS.clear();
    }

    /** Every tick: moves the bar, does the work of each step and ends the jobs that are done. */
    public static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, Job>> it = JOBS.entrySet().iterator(); it.hasNext();) {
            var en = it.next();
            Job j = en.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            int elapsed = now - j.start;
            int step = Math.min(j.steps.length - 1, elapsed * j.steps.length / Math.max(1, j.minTicks));
            if (step >= 1 && !j.stripped) {
                j.stripped = true;
                Gifts.strip(p); // the handbooks of other mods are given in the first moments of a session
            }
            boolean ground = p.level().hasChunkAt(p.blockPosition());
            if (elapsed >= j.minTicks && ground || elapsed >= LIMIT) {
                it.remove();
                Gifts.strip(p);
                Net.loading(p, "", -1);
                j.done.run();
            } else if (step != j.shownStep || elapsed % 10 == 0) {
                j.shownStep = step;
                int percent = Math.min(96, 4 + elapsed * 92 / Math.max(1, j.minTicks));
                Net.loading(p, !ground && elapsed >= j.minTicks ? "Das Gelände wird geladen" : j.steps[step], percent);
            }
        }
    }
}
