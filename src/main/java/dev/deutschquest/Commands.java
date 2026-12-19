package dev.deutschquest;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;


import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** /deutsch */
public final class Commands {
    private Commands() {}

    /** Everything except the chat fallback of menus is a tool for operators; players use the in-game menus (key K opens the bestiary). */
    private static final java.util.function.Predicate<CommandSourceStack> OP = src -> src.hasPermission(2);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerDeutsch(dispatcher);
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getSource().getPlayerOrException();
    }

    // ================================================================== /deutsch

    private static void registerDeutsch(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = literal("deutsch")
                .executes(ctx -> help(player(ctx)))
                .then(literal("hilfe").requires(OP).executes(ctx -> help(player(ctx))))
                .then(literal("wahl")
                        .then(argument("nummer", IntegerArgumentType.integer(1, 9))
                                .executes(ctx -> {
                                    Net.chatChoice(player(ctx), IntegerArgumentType.getInteger(ctx, "nummer") - 1);
                                    return 1;
                                })))
                .then(literal("speicher").requires(OP).executes(ctx -> {
                    ctx.getSource().sendSystemMessage(Component.literal("Optimization: " + dev.deutschquest.perf.OptimizationCheck.summary()).withStyle(ChatFormatting.AQUA));
                    var report = dev.deutschquest.perf.OptimizationCheck.reportPath();
                    if (report != null) {
                        ctx.getSource().sendSystemMessage(Component.literal("Report: " + report).withStyle(ChatFormatting.GRAY));
                    }
                    ctx.getSource().sendSystemMessage(Component.literal("Memory: " + dev.deutschquest.perf.MemoryWatch.summary()).withStyle(ChatFormatting.AQUA));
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
                .then(literal("start").then(net.minecraft.commands.Commands.argument("structure", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> {
                    // operator shortcut: leave for one chosen structure at once, e.g. "minecraft:village_plains" (testing)
                    var site = dev.deutschquest.rogue.Vanilla.byId(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "structure").trim());
                    if (site == null) {
                        ctx.getSource().sendFailure(Component.literal("Keine solche Struktur (zum Beispiel minecraft:village_plains)."));
                        return 0;
                    }
                    String err = dev.deutschquest.rogue.Missions.start(player(ctx), new dev.deutschquest.rogue.Missions.Offer(site.id(), site.title(), dev.deutschquest.rogue.Missions.Type.LOOT, site.tier(), "minecraft"));
                    if (err != null) {
                        ctx.getSource().sendFailure(Component.literal(err));
                        return 0;
                    }
                    return 1;
                })))
                .then(literal("loading").executes(ctx -> {
                    dev.deutschquest.rogue.Arrival.atLogin(player(ctx), () -> { });
                    return 1;
                }))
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

    /** Emergency exit: if a menu ever hangs, this clears it. Open to everyone on purpose. */
    private static int unscrew(ServerPlayer p) {
        Net.forget(p.getUUID());
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerClosePacket(0)); // closes any screen of ours that is still open on the client
        p.sendSystemMessage(Msg.bi("Alles zurückgesetzt: offene Menüs sind geschlossen.", "Everything cleared: open menus are closed.", ChatFormatting.GREEN));
        return 1;
    }

    private static int help(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("\n═══ DeutschQuest ═══").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        String[][] rows = {
            {"/deutsch unscrew", "ein hängendes Menü schließen", "close a stuck menu"},
            {"/deutsch rogue camp", "zurück ins Lager", "back to the camp"},
            {"/deutsch speicher", "Speicher- und Optimierungsbericht", "memory and optimisation report"},
        };
        for (String[] r : rows) {
            p.sendSystemMessage(Component.literal(" " + r[0]).withStyle(ChatFormatting.AQUA)
                    .append(Msg.bi("  " + r[1], r[2], ChatFormatting.GRAY)));
        }
        return 1;
    }
}
