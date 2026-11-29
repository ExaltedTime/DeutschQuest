package dev.deutschquest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import dev.deutschquest.PlayerData.Task;
import net.minecraft.world.BossEvent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** Real-life productivity: task tracker, focus timer (pomodoro), strict mode. */
public final class Work {
    /** Minimum real time between two "task done" confirmations (honor-system guard). */
    public static final int TASK_COOLDOWN_SEC = 10 * 60;

    private static final Map<UUID, ServerBossEvent> TASK_BARS = new HashMap<>();
    private static final Map<UUID, ServerBossEvent> FOCUS_BARS = new HashMap<>();

    private Work() {}

    // ================================================================== tasks

    public static void addTask(ServerPlayer p, PlayerData d, int total, String name) {
        Task t = new Task();
        t.name = name.trim();
        t.total = total;
        d.tasks.add(t);
        p.sendSystemMessage(Msg.bi("Neue Aufgabe: ", "New task: ", ChatFormatting.GREEN)
                .append(Component.literal(t.name + " (0/" + total + ")").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        updateTaskBar(p, d);
    }

    public static void listTasks(ServerPlayer p, PlayerData d) {
        p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Msg.bi("Aufgaben", "Tasks", ChatFormatting.GOLD)));
        if (d.tasks.isEmpty()) {
            p.sendSystemMessage(Msg.bi("Keine Aufgaben. Neu: /aufgabe neu 10 Englisch-Präsentationen",
                    "No tasks. New: /aufgabe neu 10 English presentations", ChatFormatting.GRAY));
            return;
        }
        for (int i = 0; i < d.tasks.size(); i++) {
            Task t = d.tasks.get(i);
            MutableComponent row = Component.literal(" " + (i + 1) + ". ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(t.name).withStyle(t.finished() ? ChatFormatting.DARK_GREEN : ChatFormatting.WHITE))
                    .append(Component.literal("  " + Msg.bar(t.done, t.total, Math.min(t.total, 20)) + " " + t.done + "/" + t.total)
                            .withStyle(t.finished() ? ChatFormatting.GREEN : ChatFormatting.AQUA));
            if (!t.finished()) {
                row.append(Component.literal("  ")).append(Msg.button("✔ erledigt", "/aufgabe fertig " + (i + 1),
                        "Mark one as done (honor system!)", ChatFormatting.GREEN));
            }
            row.append(Component.literal(" ")).append(Msg.button("✘", "/aufgabe loeschen " + (i + 1), "Delete this task", ChatFormatting.DARK_RED));
            p.sendSystemMessage(row);
        }
        p.sendSystemMessage(Msg.bi("Noch offen: " + d.openTaskUnits(), "Still open: " + d.openTaskUnits(), ChatFormatting.YELLOW));
    }

    /** Marks one unit of a task done. {@code index} is 1-based, 0 means the first open task. */
    public static void markDone(ServerPlayer p, PlayerData d, int index) {
        Task t = pick(p, d, index, true);
        if (t == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long wait = TASK_COOLDOWN_SEC * 1000L - (now - d.lastTaskDone);
        if (wait > 0) {
            p.sendSystemMessage(Msg.bi("Nicht so schnell! Noch " + Msg.mmss(wait / 1000) + " bis zur nächsten Bestätigung. "
                    + "Mach erst wirklich etwas fertig.",
                    "Not so fast! " + Msg.mmss(wait / 1000) + " until the next confirmation. Finish something for real first.",
                    ChatFormatting.RED));
            return;
        }
        t.done++;
        d.lives++; // every finished unit of work is one revive token
        d.lastTaskDone = now;
        d.playSecondsSinceWork = 0;
        clearNag(p);
        Quiz.give(p, new ItemStack(Items.DIAMOND, 1));
        p.giveExperienceLevels(5);
        Msg.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        Msg.title(p, Msg.bi("Geschafft!", "Done!", ChatFormatting.GREEN),
                Component.literal(t.name + "  " + t.done + "/" + t.total).withStyle(ChatFormatting.YELLOW));
        if (t.finished()) {
            Quiz.give(p, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
            p.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.4);
            p.sendSystemMessage(Msg.bi("Aufgabe komplett: " + t.name + "! Bonus: verzauberter goldener Apfel.",
                    "Task complete! Bonus: enchanted golden apple.", ChatFormatting.GOLD));
        } else {
            p.sendSystemMessage(Msg.bi("Super! Noch " + (t.total - t.done) + " übrig bei „" + t.name + "“.",
                    "Great! " + (t.total - t.done) + " left for this task.", ChatFormatting.GREEN));
        }
        p.sendSystemMessage(Msg.bi("Revive-Marken: " + d.lives, "Revive tokens: " + d.lives, ChatFormatting.AQUA));
        Revive.revive(p, d);
        updateTaskBar(p, d);
    }

    public static void undo(ServerPlayer p, PlayerData d, int index) {
        Task t = pick(p, d, index, false);
        if (t == null) {
            return;
        }
        if (t.done <= 0) {
            p.sendSystemMessage(Msg.bi("Da ist nichts zum Zurücknehmen.", "Nothing to undo.", ChatFormatting.YELLOW));
            return;
        }
        t.done--;
        p.sendSystemMessage(Msg.bi("Zurückgenommen: " + t.name + " " + t.done + "/" + t.total, "Undone.", ChatFormatting.YELLOW));
        updateTaskBar(p, d);
    }

    public static void remove(ServerPlayer p, PlayerData d, int index) {
        if (index < 1 || index > d.tasks.size()) {
            p.sendSystemMessage(Msg.bi("Diese Nummer gibt es nicht. /aufgabe", "No such number. /aufgabe", ChatFormatting.RED));
            return;
        }
        Task t = d.tasks.remove(index - 1);
        p.sendSystemMessage(Msg.bi("Gelöscht: " + t.name, "Deleted.", ChatFormatting.YELLOW));
        updateTaskBar(p, d);
    }

    private static Task pick(ServerPlayer p, PlayerData d, int index, boolean needOpen) {
        Task t;
        if (index == 0) {
            t = d.firstOpenTask();
            if (t == null) {
                p.sendSystemMessage(Msg.bi("Keine offene Aufgabe. Neu: /aufgabe neu <anzahl> <name>",
                        "No open task. New: /aufgabe neu <count> <name>", ChatFormatting.YELLOW));
                return null;
            }
            return t;
        }
        if (index < 1 || index > d.tasks.size()) {
            p.sendSystemMessage(Msg.bi("Diese Nummer gibt es nicht. /aufgabe", "No such number. /aufgabe", ChatFormatting.RED));
            return null;
        }
        t = d.tasks.get(index - 1);
        if (needOpen && t.finished()) {
            p.sendSystemMessage(Msg.bi("Diese Aufgabe ist schon fertig.", "That task is already finished.", ChatFormatting.YELLOW));
            return null;
        }
        return t;
    }

    public static void updateTaskBar(ServerPlayer p, PlayerData d) {
        UUID id = p.getUUID();
        Task t = d.taskBar ? d.firstOpenTask() : null;
        ServerBossEvent bar = TASK_BARS.get(id);
        if (t == null) {
            if (bar != null) {
                bar.removeAllPlayers();
                TASK_BARS.remove(id);
            }
            return;
        }
        if (bar == null) {
            bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
            TASK_BARS.put(id, bar);
        }
        bar.addPlayer(p);
        int others = (int) d.tasks.stream().filter(x -> !x.finished()).count() - 1;
        bar.setName(Component.literal((d.ghost ? "GEIST · " : "") + "Aufgabe: " + t.name + "   " + t.done + "/" + t.total
                + (others > 0 ? "   (+" + others + " weitere)" : "") + "   ·   Leben " + d.lives));
        bar.setProgress(Math.max(0f, Math.min(1f, t.done / (float) t.total)));
    }

    // ================================================================== focus timer

    public static boolean isHardWorking(PlayerData d) {
        return d.phase == 1 && d.hard;
    }

    public static void startFocus(ServerPlayer p, PlayerData d, int workMin, int breakMin, boolean hard) {
        if (d.phase != 0) {
            p.sendSystemMessage(Msg.bi("Es läuft schon eine Fokus-Runde. /fokus status oder /fokus stopp",
                    "A focus session is already running.", ChatFormatting.YELLOW));
            return;
        }
        d.workMin = workMin;
        d.breakMin = breakMin;
        d.phase = 1;
        d.hard = hard;
        d.phaseEnd = System.currentTimeMillis() + workMin * 60_000L;
        d.playSecondsSinceWork = 0;
        clearNag(p);
        Task t = d.firstOpenTask();
        Msg.title(p, Msg.bi("Fokus!", "Focus!", ChatFormatting.RED),
                Component.literal(workMin + " Minuten" + (t != null ? " · " + t.name : "")).withStyle(ChatFormatting.YELLOW));
        Msg.sound(p, SoundEvents.BELL_BLOCK, 1.0f);
        p.sendSystemMessage(Msg.bi("Fokus-Runde gestartet: " + workMin + " Min Arbeit, danach " + breakMin + " Min Pause."
                + (hard ? " Harter Modus: du kannst dich nicht bewegen oder bauen." : " Arbeite jetzt an deiner echten Aufgabe!"),
                "Focus session started. Work on your real task now!", ChatFormatting.RED));
        tickFocus(p, d);
    }

    public static void stopFocus(ServerPlayer p, PlayerData d) {
        if (d.phase == 0) {
            p.sendSystemMessage(Msg.bi("Keine Fokus-Runde aktiv.", "No focus session active.", ChatFormatting.YELLOW));
            return;
        }
        boolean wasWork = d.phase == 1;
        d.phase = 0;
        d.hard = false;
        clearHardEffects(p);
        removeFocusBar(p.getUUID());
        p.sendSystemMessage(Msg.bi(wasWork ? "Fokus-Runde abgebrochen — keine Belohnung." : "Pause beendet.",
                wasWork ? "Focus session cancelled — no reward." : "Break ended.", ChatFormatting.YELLOW));
    }

    public static void status(ServerPlayer p, PlayerData d) {
        if (d.phase == 0) {
            p.sendSystemMessage(Msg.bi("Kein Fokus aktiv. Heute fokussiert: " + d.todayFocusMin + " Min (" + d.focusSessions + " Runden insgesamt).",
                    "No focus session. Focused today: " + d.todayFocusMin + " min.", ChatFormatting.GRAY));
            return;
        }
        long remain = (d.phaseEnd - System.currentTimeMillis()) / 1000;
        p.sendSystemMessage(Msg.bi(d.phase == 1 ? "Arbeit: noch " : "Pause: noch ", d.phase == 1 ? "Work: " : "Break: ", ChatFormatting.YELLOW)
                .append(Component.literal(Msg.mmss(remain)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
    }

    /** Called once per second. */
    public static void tickFocus(ServerPlayer p, PlayerData d) {
        UUID id = p.getUUID();
        if (d.phase == 0) {
            removeFocusBar(id);
            return;
        }
        long now = System.currentTimeMillis();
        long remain = (d.phaseEnd - now) / 1000;
        if (remain <= 0) {
            if (d.phase == 1) {
                endWork(p, d);
            } else {
                endBreak(p, d);
            }
            return;
        }
        boolean work = d.phase == 1;
        int totalSec = (work ? d.workMin : d.breakMin) * 60;
        ServerBossEvent bar = FOCUS_BARS.get(id);
        if (bar == null) {
            bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
            FOCUS_BARS.put(id, bar);
        }
        bar.addPlayer(p);
        bar.setColor(work ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
        Task t = d.firstOpenTask();
        bar.setName(Component.literal((work ? "Fokus " : "Pause ") + Msg.mmss(remain)
                + (work && t != null ? "  ·  " + t.name : "") + (work && d.hard ? "  [hart]" : "")));
        bar.setProgress(Math.max(0f, Math.min(1f, remain / (float) totalSec)));
        if (work && d.hard) {
            applyHardEffects(p);
        }
    }

    private static void endWork(ServerPlayer p, PlayerData d) {
        d.todayFocusMin += d.workMin;
        d.focusSessions++;
        d.playSecondsSinceWork = 0;
        d.hard = false;
        clearHardEffects(p);
        d.phase = 2;
        d.phaseEnd = System.currentTimeMillis() + d.breakMin * 60_000L;
        p.giveExperienceLevels(Math.max(1, d.workMin / 5));
        Quiz.give(p, new ItemStack(Items.GOLD_INGOT, Math.max(1, d.workMin / 25)));
        Msg.title(p, Msg.bi("Pause!", "Break!", ChatFormatting.GREEN),
                Component.literal(d.workMin + " Minuten geschafft").withStyle(ChatFormatting.YELLOW));
        Msg.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        p.sendSystemMessage(Msg.bi("Fokus-Runde geschafft! Heute: " + d.todayFocusMin + " Min. Belohnung erhalten. In der Pause: drei Vokabeln.",
                "Focus session done! Reward received. During the break: three words.", ChatFormatting.GREEN));
        Quiz.startRound(p, 3, null);
        tickFocus(p, d);
    }

    private static void endBreak(ServerPlayer p, PlayerData d) {
        d.phase = 0;
        removeFocusBar(p.getUUID());
        Msg.title(p, Msg.bi("Pause vorbei", "Break over", ChatFormatting.YELLOW),
                Msg.bi("Nächste Runde?", "Next round?", ChatFormatting.GRAY));
        Msg.sound(p, SoundEvents.BELL_BLOCK, 0.8f);
        p.sendSystemMessage(Msg.bi("Die Pause ist vorbei. Eine neue Runde startest du im Menü (Taste K).", "The break is over. Start another round in the menu (key K).", ChatFormatting.YELLOW));
    }

    private static void removeFocusBar(UUID id) {
        ServerBossEvent bar = FOCUS_BARS.remove(id);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    private static void applyHardEffects(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, false, false, false));
    }

    private static void clearHardEffects(ServerPlayer p) {
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        p.removeEffect(MobEffects.FIRE_RESISTANCE);
        p.removeEffect(MobEffects.WATER_BREATHING);
    }

    // ================================================================== strict mode / reminders

    private static void clearNag(ServerPlayer p) {
        p.removeEffect(MobEffects.DIG_SLOWDOWN);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    /** Called once per second while the player is online. */
    public static void tickNag(ServerPlayer p, PlayerData d) {
        if (d.phase == 1 || !d.hasOpenTasks()) {
            d.playSecondsSinceWork = 0;
            return;
        }
        d.playSecondsSinceWork++;
        int budget = Math.max(5, d.strictBudgetMin) * 60;
        if (d.playSecondsSinceWork < budget) {
            return;
        }
        int over = d.playSecondsSinceWork - budget;
        if (d.strict) {
            // gentle at first, then the world slows down until you do something real
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 1, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false, true));
            if (over % 60 == 0) {
                nagMessage(p, d, true);
            }
        } else if (over == 0) {
            nagMessage(p, d, false);
            d.playSecondsSinceWork = 0; // remind again after another budget
        }
    }

    private static void nagMessage(ServerPlayer p, PlayerData d, boolean strict) {
        Task t = d.firstOpenTask();
        Msg.title(p, Msg.bi("Zeit zu arbeiten!", "Time to work!", ChatFormatting.RED),
                Component.literal(d.openTaskUnits() + " offen" + (t != null ? " · " + t.name : "")).withStyle(ChatFormatting.YELLOW));
        Msg.sound(p, SoundEvents.NOTE_BLOCK_BELL, 0.7f);
        p.sendSystemMessage(Msg.bi(strict ? "Strikter Modus: Die Welt bleibt langsam, bis du arbeitest. "
                : "Du spielst schon " + d.strictBudgetMin + " Minuten. ",
                strict ? "Strict mode: the world stays slow until you work. " : "You have been playing a while. ", ChatFormatting.RED)
                .append(Component.literal("Menü: Taste K oder Rechtsklick mit dem Aufgabenstempel.").withStyle(ChatFormatting.AQUA)));
    }

    // ================================================================== cleanup

    public static void forget(UUID id) {
        ServerBossEvent a = TASK_BARS.remove(id);
        if (a != null) {
            a.removeAllPlayers();
        }
        removeFocusBar(id);
    }
}
