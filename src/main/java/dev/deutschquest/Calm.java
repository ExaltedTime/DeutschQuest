package dev.deutschquest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps the first minutes in a world calm. Questions that nobody asked for (story entries, "new find" bonus questions, the periodic vocabulary pop-up)
 * wait until the player has settled in, and afterwards come at most once every {@link #GAP_MS}.
 *
 * <ul>
 *   <li><b>Baseline</b> (first {@link #BASELINE_MS} after login): things that are already true on arrival (advancements a mod hands out at once, the biome
 *       and dimension you stand in, items in the starting kit) are noted and never become story entries in this session.</li>
 *   <li><b>Quiet time</b>: {@link #QUIET_FIRST_MS} in a brand new character, {@link #QUIET_BACK_MS} when coming back. Nothing unasked happens.</li>
 *   <li><b>Pacing</b>: after one unasked question the next waits {@link #GAP_MS}.</li>
 * </ul>
 * Questions the player starts (teacher, lectern, chest, scenario, mining, fishing) and safety moments (near death, boss fights) are not affected.
 */
public final class Calm {
    public static final long BASELINE_MS = 20_000L;
    public static final long QUIET_FIRST_MS = 5 * 60_000L;
    public static final long QUIET_BACK_MS = 90_000L;
    public static final long GAP_MS = 90_000L;

    private static final Map<UUID, Long> JOINED = new HashMap<>();
    private static final Map<UUID, Long> QUIET_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> LAST_ASKED = new HashMap<>();

    private Calm() {}

    public static synchronized void onJoin(UUID id, boolean newCharacter, long now) {
        JOINED.put(id, now);
        QUIET_UNTIL.put(id, now + (newCharacter ? QUIET_FIRST_MS : QUIET_BACK_MS));
        LAST_ASKED.remove(id);
    }

    public static synchronized void forget(UUID id) {
        JOINED.remove(id);
        QUIET_UNTIL.remove(id);
        LAST_ASKED.remove(id);
    }

    /** True in the first seconds after login: whatever is already true now counts as "already there". */
    public static synchronized boolean baselining(UUID id, long now) {
        Long j = JOINED.get(id);
        return j != null && now - j < BASELINE_MS;
    }

    /** True when an unasked question may start now: the quiet time is over and the last one was long enough ago. */
    public static synchronized boolean ready(UUID id, long now) {
        Long q = QUIET_UNTIL.get(id);
        if (q != null && now < q) {
            return false;
        }
        Long last = LAST_ASKED.get(id);
        return last == null || now - last >= GAP_MS;
    }

    public static synchronized void asked(UUID id, long now) {
        LAST_ASKED.put(id, now);
    }
}
