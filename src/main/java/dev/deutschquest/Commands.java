package dev.deutschquest;

import net.minecraft.world.level.Level;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;

import dev.deutschquest.PlayerData.Card;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** /deutsch */
public final class Commands {
    private static final SuggestionProvider<CommandSourceStack> CATEGORY_SUGGESTIONS = (ctx, builder) -> {
        List<String> keys = new ArrayList<>();
        keys.add("grammatik");
        keys.add("alle");
        keys.addAll(Grammar.TOPICS.keySet());
        keys.addAll(Vocab.CATEGORIES.keySet());
        return SharedSuggestionProvider.suggest(keys, builder);
    };
    private static final SuggestionProvider<CommandSourceStack> LEVEL_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(List.of(Levels.NAMES), builder);

    private Commands() {}

    /** Everything except the chat fallback of questions is a tool for operators; players use the in-game menu (key K or the stamp). */
    private static final java.util.function.Predicate<CommandSourceStack> OP = src -> src.hasPermission(2);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerDeutsch(dispatcher);
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getSource().getPlayerOrException();
    }

    private static PlayerData data(ServerPlayer p) {
        return DeutschQuest.data(p);
    }

    // ================================================================== /deutsch

    private static void registerDeutsch(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("deutsch")
                .executes(ctx -> help(player(ctx)))
                .then(literal("hilfe").requires(OP).executes(ctx -> help(player(ctx))))
                .then(literal("quiz").requires(OP)
                        .executes(ctx -> quiz(player(ctx), null))
                        .then(argument("kategorie", StringArgumentType.word()).suggests(CATEGORY_SUGGESTIONS)
                                .executes(ctx -> quiz(player(ctx), StringArgumentType.getString(ctx, "kategorie")))))
                .then(literal("runde").requires(OP)
                        .executes(ctx -> round(player(ctx), null))
                        .then(argument("kategorie", StringArgumentType.word()).suggests(CATEGORY_SUGGESTIONS)
                                .executes(ctx -> round(player(ctx), StringArgumentType.getString(ctx, "kategorie")))))
                .then(literal("pick")
                        .then(argument("nummer", IntegerArgumentType.integer(1, 9))
                                .executes(ctx -> answer(player(ctx), String.valueOf(IntegerArgumentType.getInteger(ctx, "nummer"))))))
                .then(literal("wahl")
                        .then(argument("nummer", IntegerArgumentType.integer(1, 9))
                                .executes(ctx -> {
                                    Net.chatChoice(player(ctx), IntegerArgumentType.getInteger(ctx, "nummer") - 1);
                                    return 1;
                                })))
                .then(literal("antwort")
                        .then(argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> answer(player(ctx), StringArgumentType.getString(ctx, "text")))))
                .then(literal("hinweis").executes(ctx -> {
                    Quiz.hint(player(ctx));
                    return 1;
                }))
                .then(literal("lernen").requires(OP)
                        .executes(ctx -> learn(player(ctx), null, 5))
                        .then(argument("kategorie", StringArgumentType.word()).suggests(CATEGORY_SUGGESTIONS)
                                .executes(ctx -> learn(player(ctx), StringArgumentType.getString(ctx, "kategorie"), 5))
                                .then(argument("anzahl", IntegerArgumentType.integer(1, 20))
                                        .executes(ctx -> learn(player(ctx), StringArgumentType.getString(ctx, "kategorie"),
                                                IntegerArgumentType.getInteger(ctx, "anzahl"))))))
                .then(literal("wort").requires(OP).executes(ctx -> randomWord(player(ctx))))
                .then(literal("liste").requires(OP)
                        .executes(ctx -> list(player(ctx), null))
                        .then(argument("kategorie", StringArgumentType.word()).suggests(CATEGORY_SUGGESTIONS)
                                .executes(ctx -> list(player(ctx), StringArgumentType.getString(ctx, "kategorie")))))
                .then(literal("kategorien").requires(OP).executes(ctx -> categories(player(ctx))))
                .then(literal("stats").requires(OP).executes(ctx -> stats(player(ctx))))
                .then(literal("speicher").requires(OP).executes(ctx -> {
                    ctx.getSource().sendSystemMessage(Component.literal("Optimization: " + dev.deutschquest.perf.OptimizationCheck.summary()).withStyle(ChatFormatting.AQUA));
                    var report = dev.deutschquest.perf.OptimizationCheck.reportPath();
                    if (report != null) {
                        ctx.getSource().sendSystemMessage(Component.literal("Report: " + report).withStyle(ChatFormatting.GRAY));
                    }
                    ctx.getSource().sendSystemMessage(Component.literal("Memory: " + dev.deutschquest.perf.MemoryWatch.summary()).withStyle(ChatFormatting.AQUA));
                    return 1;
                }))
                .then(literal("auto").requires(OP)
                        .then(argument("minuten", IntegerArgumentType.integer(0, 240)).executes(ctx -> {
                            ServerPlayer p = player(ctx);
                            int m = IntegerArgumentType.getInteger(ctx, "minuten");
                            data(p).autoMinutes = m;
                            p.sendSystemMessage(m == 0
                                    ? Msg.bi("Automatische Vokabeln aus.", "Automatic pop-up questions off.", ChatFormatting.YELLOW)
                                    : Msg.bi("Alle " + m + " Minuten kommt eine Vokabel.", "A word every " + m + " minutes.", ChatFormatting.GREEN));
                            return 1;
                        })))
                .then(literal("ziel").requires(OP)
                        .then(argument("anzahl", IntegerArgumentType.integer(1, 500)).executes(ctx -> {
                            ServerPlayer p = player(ctx);
                            data(p).dailyGoal = IntegerArgumentType.getInteger(ctx, "anzahl");
                            p.sendSystemMessage(Msg.bi("Tagesziel: " + data(p).dailyGoal + " richtige Antworten.",
                                    "Daily goal updated.", ChatFormatting.GREEN));
                            return 1;
                        })))
                .then(literal("buch").requires(OP).executes(ctx -> book(player(ctx))))
                .then(literal("lehrer").requires(OP).executes(ctx -> {
                    ServerPlayer p = player(ctx);
                    if (Events.spawnTeacher(p) != null) {
                        p.sendSystemMessage(Msg.bi("Herr Müller ist da! Rechtsklick für fünf Fragen.", "Mr. Müller is here! Right-click for five questions.", ChatFormatting.GOLD));
                    }
                    return 1;
                }))
                .then(literal("strafe").requires(OP)
                        .executes(ctx -> {
                            ServerPlayer p = player(ctx);
                            int l = data(p).punishLevel < 0 ? Settings.punishLevel : data(p).punishLevel;
                            p.sendSystemMessage(Msg.bi("Strafen bei falschen Antworten: " + new String[] {"aus", "mild", "normal", "hart"}[Math.max(0, Math.min(3, l))]
                                    + ". Ändern: /deutsch strafe aus|mild|normal|hart", "Punishment level.", ChatFormatting.YELLOW));
                            return 1;
                        })
                        .then(argument("stufe", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("aus", "mild", "normal", "hart"), b))
                                .executes(ctx -> {
                                    ServerPlayer p = player(ctx);
                                    int l = List.of("aus", "mild", "normal", "hart").indexOf(StringArgumentType.getString(ctx, "stufe"));
                                    if (l < 0) {
                                        p.sendSystemMessage(Msg.bi("Stufen: aus, mild, normal, hart", "Levels: off, mild, normal, hard", ChatFormatting.RED));
                                        return 0;
                                    }
                                    data(p).punishLevel = l;
                                    p.sendSystemMessage(Msg.bi("Strafstufe gesetzt.", "Punishment level set.", ChatFormatting.GREEN));
                                    return 1;
                                })))
                .then(literal("minispiel").requires(OP)
                        .executes(ctx -> {
                            ServerPlayer p = player(ctx);
                            String[] all = {"tor", "jagd", "satz"};
                            boolean ok = Minigames.start(p, data(p), all[new java.util.Random().nextInt(all.length)]) || Minigames.start(p, data(p), "satz");
                            if (!ok) {
                                p.sendSystemMessage(Msg.bi("Gerade nicht möglich (offene Frage oder kein freier Platz).", "Not possible right now.", ChatFormatting.YELLOW));
                            }
                            return ok ? 1 : 0;
                        })
                        .then(argument("spiel", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("tor", "jagd", "satz"), b))
                                .executes(ctx -> {
                                    ServerPlayer p = player(ctx);
                                    boolean ok = Minigames.start(p, data(p), StringArgumentType.getString(ctx, "spiel"));
                                    if (!ok) {
                                        p.sendSystemMessage(Msg.bi("Gerade nicht möglich (offene Frage, kein freier Platz oder unbekanntes Spiel).", "Not possible right now.", ChatFormatting.YELLOW));
                                    }
                                    return ok ? 1 : 0;
                                })))
                .then(literal("satz").then(argument("nr", IntegerArgumentType.integer(1, 20)).executes(ctx -> {
                    Minigames.satzClick(player(ctx), IntegerArgumentType.getInteger(ctx, "nr"));
                    return 1;
                })))
                .then(literal("niveau").requires(OP)
                        .executes(ctx -> level(player(ctx)))
                        .then(argument("von", StringArgumentType.word()).suggests(LEVEL_SUGGESTIONS)
                                .executes(ctx -> setRange(player(ctx), StringArgumentType.getString(ctx, "von"), null))
                                .then(argument("bis", StringArgumentType.word()).suggests(LEVEL_SUGGESTIONS)
                                        .executes(ctx -> setRange(player(ctx), StringArgumentType.getString(ctx, "von"),
                                                StringArgumentType.getString(ctx, "bis"))))))
                .then(literal("tore").requires(OP).executes(ctx -> gates(player(ctx))))
                .then(literal("grammatikanteil").requires(OP)
                        .then(argument("prozent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                            ServerPlayer p = player(ctx);
                            data(p).grammarShare = IntegerArgumentType.getInteger(ctx, "prozent");
                            p.sendSystemMessage(Msg.bi("Grammatik-Anteil: " + data(p).grammarShare + " %", "Grammar share updated.", ChatFormatting.GREEN));
                            return 1;
                        })))
                .then(literal("reset").requires(src -> src.hasPermission(2)).executes(ctx -> {
                    ServerPlayer p = player(ctx);
                    PlayerData d = data(p);
                    d.cards.clear();
                    d.streak = 0;
                    d.totalRight = 0;
                    d.totalWrong = 0;
                    d.todayRight = 0;
                    d.todayNew = 0;
                    p.sendSystemMessage(Msg.bi("Vokabel-Fortschritt zurückgesetzt.", "Vocabulary progress reset.", ChatFormatting.RED));
                    return 1;
                }));
        root.then(literal("unscrew").executes(ctx -> unscrew(player(ctx))));
        root.then(literal("rogue").requires(OP)
                .then(literal("probe").then(net.minecraft.commands.Commands.argument("structure", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> {
                    String r = dev.deutschquest.rogue.Missions.probe(ctx.getSource().getServer(), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "structure"));
                    ctx.getSource().sendSuccess(() -> Component.literal(r), false);
                    DeutschQuest.LOGGER.info(r);
                    return 1;
                })))
                .then(literal("selftest").executes(ctx -> {
                    if (System.getProperty("dq.test") == null) {
                        ctx.getSource().sendFailure(Component.literal("Only with -Ddq.test=true"));
                        return 0;
                    }
                    String r = dev.deutschquest.rogue.RogueSelfTest.run(player(ctx));
                    ctx.getSource().sendSuccess(() -> Component.literal(r), false);
                    return 1;
                }))
                .then(literal("wall").then(net.minecraft.commands.Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(ctx -> {
                    if (System.getProperty("dq.test") == null) {
                        ctx.getSource().sendFailure(Component.literal("Only with -Ddq.test=true"));
                        return 0;
                    }
                    dev.deutschquest.rogue.Wall.enabled = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "on");
                    ctx.getSource().sendSuccess(() -> Component.literal("[rogue] wall " + (dev.deutschquest.rogue.Wall.enabled ? "on" : "off")), false);
                    return 1;
                })))
                .then(literal("trial").then(net.minecraft.commands.Commands.argument("structure", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> {
                    if (System.getProperty("dq.test") == null) {
                        ctx.getSource().sendFailure(Component.literal("Only with -Ddq.test=true"));
                        return 0;
                    }
                    String arg = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "structure");
                    boolean hunt = arg.endsWith(" hunt");
                    String r = dev.deutschquest.rogue.RogueSelfTest.trial(player(ctx), hunt ? arg.substring(0, arg.length() - 5) : arg, hunt);
                    ctx.getSource().sendSuccess(() -> Component.literal(r), false);
                    DeutschQuest.LOGGER.info(r);
                    return 1;
                })))
                .then(literal("lab").then(net.minecraft.commands.Commands.argument("step", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                    if (System.getProperty("dq.test") == null) {
                        ctx.getSource().sendFailure(Component.literal("Only with -Ddq.test=true"));
                        return 0;
                    }
                    var p = player(ctx);
                    String r = switch (com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "step")) {
                        case "start" -> dev.deutschquest.rogue.RogueLab.start(p);
                        case "poke" -> dev.deutschquest.rogue.RogueLab.poke(p);
                        case "check" -> dev.deutschquest.rogue.RogueLab.check(p);
                        case "kill" -> dev.deutschquest.rogue.RogueLab.kill();
                        case "check2" -> dev.deutschquest.rogue.RogueLab.check2();
                        case "clean" -> dev.deutschquest.rogue.RogueLab.clean(p);
                        case "resume_nether" -> dev.deutschquest.rogue.RogueLab.resume(p, "minecraft:fortress");
                        case "resume_end" -> dev.deutschquest.rogue.RogueLab.resume(p, "minecraft:end_city");
                        case "void" -> dev.deutschquest.rogue.RogueLab.voidStart(p);
                        case "voidcheck" -> dev.deutschquest.rogue.RogueLab.voidCheck(p);
                        default -> "[rogue-lab] steps: start, poke, check, kill, check2, clean, resume_nether, resume_end, void, voidcheck";
                    };
                    ctx.getSource().sendSuccess(() -> Component.literal(r), false);
                    DeutschQuest.LOGGER.info(r);
                    return 1;
                })))
                .then(literal("gallery").then(net.minecraft.commands.Commands.argument("mod", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                    if (!dev.deutschquest.rogue.TestMode.on()) {
                        ctx.getSource().sendFailure(Component.literal("Nur in einer Testwelt"));
                        return 0;
                    }
                    java.util.Optional<dev.deutschquest.rogue.Gallery.Mod> m;
                    try {
                        m = dev.deutschquest.rogue.Gallery.find(ctx.getSource().getServer(), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "mod"));
                    } catch (RuntimeException ex) {
                        DeutschQuest.LOGGER.error("[gallery] the list of mods could not be made", ex);
                        ctx.getSource().sendFailure(Component.literal("Fehler: " + ex));
                        return 0;
                    }
                    if (m.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("Kein Mod mit Bauten: " + com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "mod")));
                        return 0;
                    }
                    return dev.deutschquest.rogue.Gallery.go(player(ctx), m.get()) ? 1 : 0;
                })))
                .then(literal("ui").then(net.minecraft.commands.Commands.argument("what", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                    var p = player(ctx);
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    switch (com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "what")) {
                        case "board" -> dev.deutschquest.rogue.RogueUi.openBoard(p, d);
                        case "research" -> dev.deutschquest.rogue.RogueUi.openResearch(p, d);
                        case "upgrade" -> dev.deutschquest.rogue.RogueUi.openUpgrade(p, d);
                        case "bench" -> dev.deutschquest.rogue.Bench.open(p, d);
                        case "shop" -> dev.deutschquest.rogue.Shop.open(p, d);
                        case "hall" -> dev.deutschquest.rogue.Hall.open(p, d);
                        case "test" -> dev.deutschquest.rogue.TestMode.open(p, d);
                        case "enchants" -> dev.deutschquest.rogue.Enchants.open(p, d);
                        case "armory" -> dev.deutschquest.rogue.Loadout.openArmory(p, d);
                        case "kennel" -> dev.deutschquest.rogue.Companions.open(p, d);
                        case "missions" -> dev.deutschquest.rogue.RogueUi.openAllMissions(p, d);
                        default -> { return 0; }
                    }
                    return 1;
                })))
                .then(literal("enchantdump").executes(ctx -> {
                    int n = dev.deutschquest.rogue.Enchants.dump();
                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("[rogue] " + n + " enchantments written to config/deutschquest/enchant-dump.tsv"), false);
                    return n;
                }))
                .then(literal("camp").executes(ctx -> {
                    dev.deutschquest.rogue.Camp.teleportHome(player(ctx));
                    return 1;
                }))
                .then(literal("go").then(net.minecraft.commands.Commands.argument("job", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 3)).executes(ctx -> {
                    // operator shortcut: leave on job 1-3 of the board at once (testing)
                    var p = player(ctx);
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    var offers = dev.deutschquest.rogue.Missions.offers(ctx.getSource().getServer(), d);
                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "job");
                    if (n > offers.size()) {
                        ctx.getSource().sendFailure(Component.literal("Es gibt nur " + offers.size() + " Aufträge."));
                        return 0;
                    }
                    String err = dev.deutschquest.rogue.Missions.start(p, offers.get(n - 1));
                    if (err != null) {
                        ctx.getSource().sendFailure(Component.literal(err));
                        return 0;
                    }
                    return 1;
                })))
                .then(literal("endrun").executes(ctx -> {
                    var p = player(ctx);
                    dev.deutschquest.rogue.Missions.end(p, dev.deutschquest.rogue.Missions.End.RECOVER);
                    ctx.getSource().sendSuccess(() -> Component.literal("Expedition beendet (Mitgenommenes verloren)."), false);
                    return 1;
                }))
                .then(literal("tier").then(net.minecraft.commands.Commands.argument("tier", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, dev.deutschquest.rogue.Camp.MAX_TIER)).executes(ctx -> {
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    d.tier = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tier");
                    d.setDirty();
                    dev.deutschquest.rogue.Camp.ensure(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Lagerstufe " + d.tier), false);
                    return 1;
                })))
                .then(literal("test").executes(ctx -> testMode(ctx.getSource())))
                .then(literal("rebuild").executes(ctx -> {
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    d.campVersion = 0;
                    d.setDirty();
                    dev.deutschquest.rogue.Camp.ensure(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Lager neu gebaut"), false);
                    return 1;
                }))
                .then(literal("coins").then(net.minecraft.commands.Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 100000)).executes(ctx -> {
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    d.of(player(ctx).getUUID()).coins = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                    d.setDirty();
                    return 1;
                })))
                .then(literal("give").then(net.minecraft.commands.Commands.argument("wissen", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 100000)).executes(ctx -> {
                    var d = dev.deutschquest.rogue.RogueData.get(ctx.getSource().getServer());
                    d.of(player(ctx).getUUID()).wissen += com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "wissen");
                    return 1;
                }))));
        dispatcher.register(literal("unscrew").executes(ctx -> unscrew(player(ctx))));
        LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
        dispatcher.register(literal("dq").requires(OP).executes(ctx -> help(player(ctx))).redirect(node));
    }

    /** Only says whether this world is a test world; there is no way to switch it (a world is a test world if it was created in creative mode). */
    private static int testMode(CommandSourceStack src) {
        src.sendSuccess(() -> Component.literal("Testmodus " + (Settings.testMode ? "an (Welt im Kreativmodus angelegt)" : "nicht verfügbar (Welt nicht im Kreativmodus angelegt)")), false);
        return 1;
    }

    /** Emergency exit: if a question, dialog or minigame ever hangs (no more questions load), this clears all of it. Open to everyone on purpose. */
    private static int unscrew(ServerPlayer p) {
        Quiz.unstick(p.getUUID());
        Minigames.forget(p);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerClosePacket(0)); // closes any screen of ours that is still open on the client
        p.sendSystemMessage(Msg.bi("Alles zurückgesetzt: offene Fragen, Dialoge und Minispiele sind beendet. Die nächste Frage kommt wie gewohnt.",
                "Everything cleared: open questions, dialogs and minigames are ended. The next question comes as usual.", ChatFormatting.GREEN));
        return 1;
    }

    private static int help(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("\n═══ DeutschQuest ═══").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        String[][] rows = {
            {"/deutsch quiz [kategorie]", "eine Frage", "one question"},
            {"/deutsch runde [kategorie|grammatik|thema]", "fünf Fragen (Wörter und Grammatik)", "five questions in a row"},
            {"/deutsch minispiel [tor|jagd|satz]", "Minispiel jetzt starten", "start a minigame now"},
            {"/deutsch strafe [aus|mild|normal|hart]", "Nachhilfe-Monster nach falschen Antworten", "tutoring monsters after wrong answers"},
            {"/deutsch niveau [von] [bis]", "Lernbereich anzeigen/ändern (Standard B2–C1)", "study range (default B2-C1)"},
            {"/deutsch tore", "gesperrte Spielbereiche", "locked parts of the game"},
            {"/deutsch grammatikanteil <%>", "Anteil Grammatik", "grammar share"},
            {"/deutsch hinweis", "Tipp", "hint"},
            {"/deutsch lernen [kategorie] [n]", "neue Wörter lernen", "learn new words"},
            {"/deutsch wort", "zufälliges Wort mit Beispiel", "random word with example"},
            {"/deutsch liste [kategorie]", "deine Wörter + Box", "your words + box"},
            {"/deutsch kategorien", "alle Themen", "all topics"},
            {"/deutsch stats", "Statistik und Serie", "statistics and streak"},
            {"/deutsch buch", "Vokabelheft als Buch", "vocabulary notebook"},
            {"/deutsch lehrer", "Lehrer-Dorfbewohner (5 Fragen)", "teacher villager"},
            {"/deutsch auto <min>", "automatische Vokabel (0 = aus)", "pop-up interval"},
            {"/deutsch ziel <n>", "Tagesziel", "daily goal"},
        };
        for (String[] r : rows) {
            p.sendSystemMessage(Component.literal(" " + r[0]).withStyle(ChatFormatting.AQUA)
                    .append(Msg.bi("  " + r[1], r[2], ChatFormatting.GRAY)));
        }
        p.sendSystemMessage(Msg.bi("Während einer Frage einfach die Antwort in den Chat tippen. Mit ! am Anfang chattest du normal.",
                "While a question is open just type the answer in chat. Start with ! for normal chat.", ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static int quiz(ServerPlayer p, String category) {
        if (!validCategory(p, category)) {
            return 0;
        }
        if (Quiz.hasPending(p.getUUID())) {
            p.sendSystemMessage(Msg.bi("Du hast schon eine offene Frage. Antworte zuerst darauf.",
                    "You already have an open question. Answer it first.", ChatFormatting.YELLOW));
            return 0;
        }
        return Quiz.next(p, normalize(category)) ? 1 : 0;
    }

    private static int round(ServerPlayer p, String category) {
        if (!validCategory(p, category)) {
            return 0;
        }
        if (Quiz.hasPending(p.getUUID())) { // an open question cannot be dropped by starting another round
            p.sendSystemMessage(Msg.bi("Du hast schon eine offene Frage. Antworte zuerst darauf.", "You already have an open question. Answer it first.", ChatFormatting.YELLOW));
            return 0;
        }
        Quiz.startRound(p, 5, normalize(category));
        return 1;
    }

    private static int answer(ServerPlayer p, String text) {
        if (!Quiz.answer(p, text)) {
            p.sendSystemMessage(Msg.bi("Keine offene Frage. /deutsch quiz", "No open question. /deutsch quiz", ChatFormatting.YELLOW));
            return 0;
        }
        return 1;
    }

    private static String normalize(String category) {
        return category == null || category.equalsIgnoreCase("alle") ? null : category.toLowerCase();
    }

    private static boolean validCategory(ServerPlayer p, String category) {
        if (category == null || category.equalsIgnoreCase("alle") || Catalog.validCategory(category.toLowerCase())) {
            return true;
        }
        p.sendSystemMessage(Msg.bi("Unbekannte Kategorie. /deutsch kategorien", "Unknown category. /deutsch kategorien", ChatFormatting.RED));
        return false;
    }

    private static int learn(ServerPlayer p, String category, int n) {
        if (!validCategory(p, category)) {
            return 0;
        }
        PlayerData d = data(p);
        String cat = normalize(category);
        if (cat != null && !Vocab.CATEGORIES.containsKey(cat)) {
            p.sendSystemMessage(Msg.bi("Zum Lernen neuer Wörter bitte eine Wort-Kategorie wählen (/deutsch kategorien).",
                    "Pick a vocabulary category.", ChatFormatting.YELLOW));
            return 0;
        }
        List<Word> fresh = Vocab.inCategory(cat).stream()
                .filter(w -> !d.cards.containsKey(w.id()) && (cat != null || Levels.inRange(d, w)))
                .collect(Collectors.toCollection(ArrayList::new));
        if (fresh.isEmpty()) {
            p.sendSystemMessage(Msg.bi("Du kennst schon alle Wörter hier! Probiere eine andere Kategorie.",
                    "You already know every word here! Try another category.", ChatFormatting.GREEN));
            return 0;
        }
        java.util.Collections.shuffle(fresh);
        p.sendSystemMessage(Msg.bi("Neue Wörter:", "New words:", ChatFormatting.LIGHT_PURPLE));
        for (Word w : fresh.subList(0, Math.min(n, fresh.size()))) {
            d.card(w);
            d.todayNew++;
            p.sendSystemMessage(Component.literal(" • ").withStyle(ChatFormatting.DARK_GRAY).append(Quiz.card(w)));
        }
        p.sendSystemMessage(Component.literal(" ").append(Msg.button("Jetzt üben", "/deutsch runde", "Practice now", ChatFormatting.GREEN)));
        return 1;
    }

    private static int randomWord(ServerPlayer p) {
        PlayerData d = data(p);
        List<Word> pool = Vocab.ALL.stream().filter(x -> Levels.inRange(d, x)).collect(Collectors.toList());
        if (pool.isEmpty()) {
            pool = Vocab.ALL;
        }
        p.sendSystemMessage(Quiz.card(pool.get(new java.util.Random().nextInt(pool.size()))));
        return 1;
    }

    private static int categories(ServerPlayer p) {
        PlayerData d = data(p);
        p.sendSystemMessage(Msg.bi("Kategorien (Befehl /deutsch quiz <name>):", "Categories:", ChatFormatting.GOLD));
        for (Map.Entry<String, String> e : Vocab.CATEGORIES.entrySet()) {
            int total = Vocab.inCategory(e.getKey()).size();
            long known = d.cards.keySet().stream().filter(id -> Vocab.BY_ID.get(id).category().equals(e.getKey())).count();
            p.sendSystemMessage(Component.literal(" " + e.getKey()).withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("  " + e.getValue() + "  " + known + "/" + total).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" ")).append(Msg.button("üben", "/deutsch runde " + e.getKey(), "Practice", ChatFormatting.GREEN)));
        }
        p.sendSystemMessage(Msg.bi("Grammatik-Themen (/deutsch runde <thema>):", "Grammar topics:", ChatFormatting.GOLD));
        StringBuilder sb = new StringBuilder(" ");
        for (Map.Entry<String, String> e : Grammar.TOPICS.entrySet()) {
            sb.append(e.getKey()).append(" · ");
        }
        p.sendSystemMessage(Component.literal(sb.toString()).withStyle(ChatFormatting.AQUA));
        p.sendSystemMessage(Component.literal(" ").append(Msg.button("Nur Grammatik", "/deutsch runde grammatik", "Grammar round", ChatFormatting.LIGHT_PURPLE)));
        return 1;
    }

    private static int list(ServerPlayer p, String category) {
        if (!validCategory(p, category)) {
            return 0;
        }
        if (normalize(category) == null) {
            return categories(p);
        }
        PlayerData d = data(p);
        List<Map.Entry<String, Card>> entries = d.cards.entrySet().stream()
                .filter(e -> Vocab.BY_ID.get(e.getKey()).category().equals(category.toLowerCase()))
                .sorted(Comparator.comparing(e -> Vocab.BY_ID.get(e.getKey()).de()))
                .collect(Collectors.toList());
        p.sendSystemMessage(Msg.bi(Vocab.CATEGORIES.get(category.toLowerCase()) + ": " + entries.size() + " Wörter",
                "Words you know in this category", ChatFormatting.GOLD));
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Card> e : entries) {
            Word w = Vocab.BY_ID.get(e.getKey());
            Card c = e.getValue();
            boolean due = c.due <= now;
            p.sendSystemMessage(Component.literal(" " + Msg.bar(c.box, PlayerData.MAX_BOX, PlayerData.MAX_BOX) + " ").withStyle(due ? ChatFormatting.YELLOW : ChatFormatting.DARK_AQUA)
                    .append(Msg.word(w))
                    .append(Component.literal("  " + w.primaryEn() + (due ? "  (fällig)" : "")).withStyle(ChatFormatting.GRAY)));
        }
        return 1;
    }

    private static int stats(ServerPlayer p) {
        PlayerData d = data(p);
        int[] boxes = d.boxCounts();
        int total = d.totalRight + d.totalWrong;
        p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY).append(Msg.bi("Statistik", "Statistics", ChatFormatting.GOLD)));
        p.sendSystemMessage(Msg.bi("Heute: ", "Today: ", ChatFormatting.YELLOW)
                .append(Component.literal(Msg.bar(d.todayRight, d.dailyGoal, 20) + " " + d.todayRight + "/" + d.dailyGoal).withStyle(d.goalRewarded ? ChatFormatting.GREEN : ChatFormatting.AQUA)));
        p.sendSystemMessage(Msg.bi("Serie: ", "Streak: ", ChatFormatting.YELLOW)
                .append(Component.literal(d.streak + " Tage (Rekord " + d.bestStreak + ")").withStyle(ChatFormatting.WHITE)));
        p.sendSystemMessage(Msg.bi("Wörter im Deck: ", "Words in deck: ", ChatFormatting.YELLOW)
                .append(Component.literal(d.cards.size() + " / " + Vocab.ALL.size() + "   fällig: " + d.dueCount()).withStyle(ChatFormatting.WHITE)));
        StringBuilder sb = new StringBuilder();
        for (int b = 1; b <= PlayerData.MAX_BOX; b++) {
            sb.append("Box ").append(b).append(": ").append(boxes[b]).append(b < PlayerData.MAX_BOX ? "  " : "");
        }
        p.sendSystemMessage(Component.literal(sb.toString()).withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Msg.bi("Antworten: ", "Answers: ", ChatFormatting.YELLOW)
                .append(Component.literal(d.totalRight + " richtig / " + d.totalWrong + " falsch"
                        + (total > 0 ? " (" + (100 * d.totalRight / total) + " %)" : "")).withStyle(ChatFormatting.WHITE)));
        return 1;
    }

    private static int book(ServerPlayer p) {
        PlayerData d = data(p);
        List<Word> words = d.cards.keySet().stream().map(Vocab.BY_ID::get)
                .sorted(Comparator.comparing(Word::category).thenComparing(Word::de)).collect(Collectors.toList());
        if (words.isEmpty()) {
            p.sendSystemMessage(Msg.bi("Du hast noch keine Wörter. /deutsch lernen", "No words yet. /deutsch lernen", ChatFormatting.YELLOW));
            return 0;
        }
        ListTag pages = new ListTag();
        MutableComponent page = Component.empty();
        int onPage = 0;
        String lastCat = "";
        for (Word w : words) {
            if (onPage >= 6 || (!w.category().equals(lastCat) && onPage >= 4)) {
                pages.add(StringTag.valueOf(Component.Serializer.toJson(page)));
                page = Component.empty();
                onPage = 0;
            }
            if (!w.category().equals(lastCat)) {
                page.append(Component.literal(Vocab.CATEGORIES.get(w.category()) + "\n").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                lastCat = w.category();
                onPage++;
            }
            page.append(Component.literal(w.full() + "\n").withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD));
            page.append(Component.literal("  " + w.primaryEn() + (w.plural().isEmpty() ? "" : " · Pl. " + w.plural()) + "\n").withStyle(ChatFormatting.DARK_GRAY));
            onPage++;
            if (pages.size() >= 99) {
                break;
            }
        }
        pages.add(StringTag.valueOf(Component.Serializer.toJson(page)));
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("title", "Vokabelheft");
        tag.putString("author", p.getName().getString());
        tag.put("pages", pages);
        Quiz.give(p, stack);
        p.sendSystemMessage(Msg.bi("Vokabelheft mit " + words.size() + " Wörtern erhalten.", "Vocabulary notebook received.", ChatFormatting.GREEN));
        return 1;
    }

    // ================================================================== level, gates, exam

    private static int level(ServerPlayer p) {
        PlayerData d = data(p);
        p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY).append(Msg.bi("Lernbereich", "Study range", ChatFormatting.GOLD)));
        p.sendSystemMessage(Component.literal(" " + Levels.name(d.levelMin) + "–" + Levels.name(d.levelMax)).withStyle(ChatFormatting.WHITE));
        for (int lv = d.levelMin; lv <= d.levelMax && lv < Levels.NAMES.length; lv++) {
            int[] pr = Levels.progress(d, lv);
            p.sendSystemMessage(Component.literal("  " + Levels.name(lv) + " ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(Msg.bar(pr[0], Math.max(1, pr[1]), 20) + " " + pr[0] + "/" + pr[1] + " gelernt").withStyle(ChatFormatting.AQUA)));
        }
        p.sendSystemMessage(Msg.bi("Ändern: /deutsch niveau B1 C1  (zum Beispiel, um tiefere Stufen mitzuüben)",
                "Change: /deutsch niveau B1 C1", ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static int setRange(ServerPlayer p, String von, String bis) {
        if (!Levels.valid(von) || (bis != null && !Levels.valid(bis))) {
            p.sendSystemMessage(Msg.bi("Niveaus: A1, A2, B1, B2, C1", "Levels: A1 A2 B1 B2 C1", ChatFormatting.RED));
            return 0;
        }
        PlayerData d = data(p);
        int a = Levels.index(von);
        int b = bis == null ? Math.max(a, d.levelMax) : Levels.index(bis);
        d.levelMin = Math.min(a, b);
        d.levelMax = Math.max(a, b);
        p.sendSystemMessage(Msg.bi("Lernbereich: " + Levels.name(d.levelMin) + "–" + Levels.name(d.levelMax), "Study range updated.", ChatFormatting.GREEN));
        return 1;
    }

    private static int gates(ServerPlayer p) {
        PlayerData d = data(p);
        p.sendSystemMessage(Component.literal("\n── ").withStyle(ChatFormatting.DARK_GRAY).append(Msg.bi("Spielbereiche", "Game areas", ChatFormatting.GOLD)));
        if (Gates.GATES.isEmpty()) {
            p.sendSystemMessage(Msg.bi("Keine Sperren aktiv.", "No gates active.", ChatFormatting.GRAY));
            return 1;
        }
        for (Gates.Gate g : Gates.GATES.values()) {
            boolean locked = Gates.locked(d, g);
            p.sendSystemMessage(Component.literal(locked ? " ✘ " : " ✔ ").withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN)
                    .append(Component.literal(g.name()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("  " + (g.needWins() > 0 ? g.needWins() + " Minispiele " : "")
                            + (g.needDailyGoal() ? "Tagesziel" : "")).withStyle(ChatFormatting.GRAY)));
        }
        return 1;
    }

}
