package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/**
 * The "Aufgabenstempel": a named sheet of paper you carry (no new item is registered, so it works everywhere). Right-click it to report
 * a finished real task (an English presentation) or to start a work session. This replaces the supervisor villager.
 */
public final class Stempel {
    public static final String KEY = "dq_stamp";

    private Stempel() {}

    public static ItemStack create() {
        ItemStack s = new ItemStack(Items.PAPER);
        s.setHoverName(Component.literal("Aufgabenstempel").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        CompoundTag tag = s.getOrCreateTag();
        tag.putBoolean(KEY, true);
        CompoundTag display = tag.getCompound("display");
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("Rechtsklick: Menü (Aufgaben, Fokus, Fortschritt)").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GRAY)))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("Taste K öffnet das Menü auch ohne Stempel.").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GRAY)))));
        display.put("Lore", lore);
        tag.put("display", display);
        return s;
    }

    public static boolean is(ItemStack s) {
        return s.is(Items.PAPER) && s.hasTag() && s.getTag().getBoolean(KEY);
    }

    public static void giveIfNeeded(ServerPlayer p, PlayerData d) {
        if (d.stampGiven) {
            return;
        }
        d.stampGiven = true;
        Quiz.give(p, create());
        Milestones.welcome(p);
        p.sendSystemMessage(Msg.bi("Du hast einen Aufgabenstempel bekommen: Rechtsklick (oder die Taste K) öffnet dein Menü mit Aufgaben, Fokus und Fortschritt.",
                "You received a task stamp: right-click (or press K) for your menu with tasks, focus and progress.", ChatFormatting.GOLD));
    }

    /** The in-game menu (stamp right-click, or the menu key: it also works as a ghost). */
    public static void use(ServerPlayer p) {
        if (Quiz.hasPending(p.getUUID()) || Net.hasDialog(p.getUUID())) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        PlayerData.Task open = d.firstOpenTask();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("DeutschQuest").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (d.ghost) {
            lines.add(Msg.bi("Du bist ein Geist. Eine echte Aufgabe fertigzustellen bringt dich zurück.", "You are a ghost. Finishing a real task brings you back.", ChatFormatting.RED));
        }
        if (open == null) {
            lines.add(Msg.bi("Du hast keine offene Aufgabe. Gut gemacht!", "You have no open task. Well done!", ChatFormatting.GREEN));
        } else {
            lines.add(Msg.bi("Offene Aufgabe: " + open.name + " (" + open.done + "/" + open.total + "). Insgesamt noch " + d.openTaskUnits() + ".",
                    "Open task: " + open.name + " (" + open.done + "/" + open.total + "). " + d.openTaskUnits() + " left in total.", ChatFormatting.WHITE));
        }
        lines.add(Msg.bi("Revive-Marken: " + d.lives + " · Serie: " + d.streak + " Tage · heute " + d.todayRight + "/" + d.dailyGoal,
                "Revive tokens: " + d.lives + " · streak " + d.streak + " days · today " + d.todayRight + "/" + d.dailyGoal, ChatFormatting.GRAY));
        boolean focusing = d.phase != 0;
        List<String> options = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        options.add("Ich habe wirklich etwas fertiggestellt (Aufgabe abhaken)");
        actions.add(() -> Work.markDone(p, d, 0));
        options.add(focusing ? "Fokus beenden" : "Ich arbeite jetzt: Fokus 25 Minuten starten");
        actions.add(() -> {
            if (focusing) {
                Work.stopFocus(p, d);
            } else {
                Work.startFocus(p, d, 25, 5, false);
            }
        });
        options.add("Fortschritt anzeigen");
        actions.add(() -> progress(p));
        options.add("Fähigkeiten und Trends");
        actions.add(() -> skills(p));
        if (Net.supportsScreen(p)) {
            options.add("Notizbuch: gefundene Geschichten");
            actions.add(() -> Journal.sendNotebook(p, ""));
        }
        if (ScenarioService.active(p)) {
            options.add("Szenario fortsetzen: Der Rat der Grenzstadt");
            actions.add(() -> ScenarioService.resume(p));
        }
        options.add("Szenarien");
        actions.add(() -> ScenarioService.menu(p));
        options.add("Hörübung: Der Funkspruch");
        actions.add(() -> ScenarioService.offerListening(p));
        options.add("KI-Status und Budget");
        actions.add(() -> status(p));
        options.add("Einstellungen");
        actions.add(() -> settings(p));
        options.add("Schließen");
        actions.add(() -> { });
        Net.dialog(p, lines, options, idx -> {
            if (idx >= 0 && idx < actions.size()) {
                actions.get(idx).run();
            }
        });
    }

    private static void status(ServerPlayer p) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("KI-Status").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal(LlmService.statusLine()).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal("Das Sprachmodell wird sparsam genutzt: nur für längere Texte im Szenario, und das Tagesbudget ist so verteilt, dass es nach etwa "
                + Settings.llmHoursToExhaust + " Stunden Spielzeit aufgebraucht wäre. Fällt der Dienst aus oder ist das Budget leer, prüft das Spiel lokal; nichts geht dadurch verloren.").withStyle(ChatFormatting.GRAY));
        Net.dialog(p, lines, List.of("Zurück", "Schließen"), idx -> {
            if (idx == 0) {
                use(p);
            }
        });
    }

    private static void progress(ServerPlayer p) {
        PlayerData d = DeutschQuest.data(p);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Fortschritt").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Heute: " + Msg.bar(d.todayRight, Math.max(1, d.dailyGoal), 20) + " " + d.todayRight + "/" + d.dailyGoal).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("Lernbereich " + Levels.name(d.levelMin) + "–" + Levels.name(d.levelMax) + " · Serie " + d.streak + " Tage (Rekord " + d.bestStreak + ")").withStyle(ChatFormatting.WHITE));
        for (int lv = Math.max(0, d.levelMin); lv <= d.levelMax && lv < Levels.NAMES.length; lv++) {
            int[] pr = Levels.progress(d, lv);
            lines.add(Component.literal(Levels.name(lv) + "  " + Msg.bar(pr[0], Math.max(1, pr[1]), 20) + " " + pr[0] + "/" + pr[1] + " gelernt").withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.literal("Wörter im Deck: " + d.cards.size() + " / " + Vocab.ALL.size() + " · fällig " + d.dueCount()
                + " · richtig " + d.totalRight + " / falsch " + d.totalWrong).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Minispiele gewonnen: " + d.wins + " · Fokus heute: " + d.todayFocusMin + " Min").withStyle(ChatFormatting.GRAY));
        Net.dialog(p, lines, List.of("Zurück", "Schließen"), idx -> {
            if (idx == 0) {
                use(p);
            }
        });
    }

    private static void skills(ServerPlayer p) {
        PlayerData d = DeutschQuest.data(p);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Fähigkeiten und Trends").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (String l : dev.deutschquest.learning.Dashboard.lines(d.learning)) {
            lines.add(Component.literal(l).withStyle(l.startsWith("   ") ? ChatFormatting.GRAY : l.startsWith("Das sind") ? ChatFormatting.DARK_GRAY : ChatFormatting.AQUA));
        }
        Net.dialog(p, lines, List.of("Zurück", "Schließen"), idx -> {
            if (idx == 0) {
                use(p);
            }
        });
    }

    private static void settings(ServerPlayer p) {
        PlayerData d = DeutschQuest.data(p);
        int pun = d.punishLevel < 0 ? Settings.punishLevel : d.punishLevel;
        String[] punNames = {"aus", "mild", "normal", "hart"};
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Einstellungen").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Lernbereich: " + Levels.name(d.levelMin) + "–" + Levels.name(d.levelMax) + " · Strafmonster: "
                + punNames[Math.max(0, Math.min(3, pun))]).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal("Fragen: " + (d.hardQuestions ? "schwer (Texte verschwinden, mehr Antworten, früher tippen)" : "normal")).withStyle(ChatFormatting.WHITE));
        boolean voiceOffered = Settings.voiceUpload && Settings.llmEnabled;
        if (voiceOffered) {
            lines.add(Component.literal("Sprachaufnahme: " + (d.voiceConsent ? "erlaubt" : "aus") + " (nur beim Schreiben, nur auf Knopfdruck; die Aufnahme wird zur Texterkennung an den KI-Dienst gesendet und nicht gespeichert)")
                    .withStyle(ChatFormatting.WHITE));
        }
        List<String> options = new ArrayList<>(List.of("Lernbereich B2 bis C1", "Nur B2", "Nur C1", "Strafmonster: aus", "Strafmonster: mild", "Strafmonster: normal",
                "Strafmonster: hart", d.hardQuestions ? "Fragen: auf normal stellen" : "Fragen: auf schwer stellen"));
        int voiceIdx = voiceOffered ? options.size() : -1;
        if (voiceOffered) {
            options.add(d.voiceConsent ? "Sprachaufnahme: ausschalten" : "Sprachaufnahme: erlauben");
        }
        int dataIdx = options.size();
        options.add("Meine Lerndaten: exportieren oder löschen");
        options.add("Zurück");
        Net.dialog(p, lines, options, idx -> {
            if (idx == voiceIdx) {
                d.voiceConsent = !d.voiceConsent;
            } else if (idx == dataIdx) {
                dataMenu(p);
                return;
            } else {
                switch (idx) {
                    case 0 -> setRange(d, "B2", "C1");
                    case 1 -> setRange(d, "B2", "B2");
                    case 2 -> setRange(d, "C1", "C1");
                    case 3, 4, 5, 6 -> d.punishLevel = idx - 3;
                    case 7 -> d.hardQuestions = !d.hardQuestions;
                    default -> {
                        use(p);
                        return;
                    }
                }
            }
            p.sendSystemMessage(Msg.bi("Gespeichert.", "Saved.", ChatFormatting.GREEN));
            settings(p);
        });
    }

    /** Export and deletion of the player's own learning data (the skill model and scenario progress). */
    private static void dataMenu(ServerPlayer p) {
        List<Component> lines = List.of(Component.literal("Meine Lerndaten").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Die Daten liegen nur in diesem Spielstand. Exportieren schreibt sie als lesbare Datei in den Ordner deutschquest-export im Spielordner. "
                        + "Löschen setzt das Fähigkeitsmodell und den Szenariofortschritt zurück; Wortkarten, Erfahrung und Gegenstände bleiben.").withStyle(ChatFormatting.WHITE));
        Net.dialog(p, lines, List.of("Exportieren", "Löschen …", "Zurück"), idx -> {
            switch (idx) {
                case 0 -> {
                    String where = LearningExport.write(p);
                    p.sendSystemMessage(where == null ? Msg.bi("Der Export ist fehlgeschlagen.", "Export failed.", ChatFormatting.RED)
                            : Msg.bi("Exportiert: " + where, "Exported: " + where, ChatFormatting.GREEN));
                    dataMenu(p);
                }
                case 1 -> Net.dialog(p, List.of(Component.literal("Wirklich löschen?").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("Das Fähigkeitsmodell und der Szenariofortschritt werden zurückgesetzt. Das lässt sich nicht rückgängig machen.").withStyle(ChatFormatting.WHITE)),
                        List.of("Nein, behalten", "Ja, löschen"), j -> {
                            if (j == 1) {
                                LearningExport.wipe(DeutschQuest.data(p));
                                ScenarioService.forget(p.getUUID());
                                p.sendSystemMessage(Msg.bi("Lerndaten gelöscht.", "Learning data deleted.", ChatFormatting.YELLOW));
                            }
                            settings(p);
                        });
                default -> settings(p);
            }
        });
    }

    private static void setRange(PlayerData d, String from, String to) {
        d.levelMin = Levels.index(from);
        d.levelMax = Levels.index(to);
    }
}
