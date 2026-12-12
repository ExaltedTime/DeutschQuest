package dev.deutschquest.rogue;

import java.util.List;

import dev.deutschquest.DqConfig;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The test mode: creative game mode, free upgrades and purchases, nothing is lost on an expedition, and a few shortcuts (more Wissen and Münzen, any camp tier, new jobs).
 * It is off until someone turns it on (at the research table, in settings.toml or with /deutsch rogue test), and what it does is switched off again with it.
 */
public final class TestMode {
    private TestMode() {}

    public static boolean on() {
        return Settings.testMode;
    }

    /** Who may switch it: the owner of a single-player world, or an operator. */
    public static boolean may(ServerPlayer p) {
        return p.hasPermissions(2) || p.server.isSingleplayerOwner(p.getGameProfile());
    }

    public static void set(MinecraftServer server, boolean on) {
        DqConfig.setTestMode(on);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            apply(p);
        }
    }

    /** Puts a player in the game mode that fits the mode (also at login). */
    public static void apply(ServerPlayer p) {
        if (Settings.testMode) {
            if (p.gameMode.getGameModeForPlayer() != GameType.CREATIVE) {
                p.setGameMode(GameType.CREATIVE);
            }
        } else if (p.gameMode.getGameModeForPlayer() == GameType.CREATIVE && !p.hasPermissions(2)) {
            p.setGameMode(GameType.SURVIVAL);
        } else if (p.gameMode.getGameModeForPlayer() == GameType.CREATIVE && p.server.isSingleplayerOwner(p.getGameProfile())) {
            p.setGameMode(GameType.SURVIVAL);
        }
    }

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        if (!may(p)) {
            Ui.result(p, Component.literal("Testmodus").withStyle(ChatFormatting.YELLOW), List.of(Ui.white("Den Testmodus darf nur der Besitzer der Welt oder ein Operator ändern.")), () -> { });
            return;
        }
        Panel.Builder b = Panel.of(Component.literal("Testmodus"))
                .sub(on() ? Ui.green("an: Kreativmodus, alles kostenlos, nichts geht verloren") : Ui.gray("aus"))
                .text(Ui.gray("Zum Ausprobieren, ohne dafür zu arbeiten. Ein Spiel im Testmodus ist kein echtes Spiel: Er lässt sich jederzeit wieder ausschalten."));
        if (on()) {
            b.card(Ui.icon(Items.ANVIL), Ui.white("Lagerstufe erhöhen"), Ui.aqua("Stufe " + d.tier + " von " + Camp.MAX_TIER), d.tier < Camp.MAX_TIER,
                    Ui.gray("Baut die nächste Stufe sofort, ohne Kosten."))
                    .card(Ui.icon(Items.EXPERIENCE_BOTTLE), Ui.white("+200 Wissen"), Ui.aqua("jetzt " + r.wissen), Ui.gray("Für Ausbau und Forschung."))
                    .card(Ui.icon(Items.GOLD_NUGGET), Ui.white("+500 Münzen"), Component.literal("jetzt " + r.coins).withStyle(ChatFormatting.GOLD), Ui.gray("Beim Händler zum Einkaufen."))
                    .card(Ui.icon(Items.FILLED_MAP), Ui.white("Neue Aufträge"), Ui.aqua("würfeln"), Ui.gray("Lässt die Einsatztafel neue Ziele aushängen."))
                    .card(Ui.icon(Items.BRICKS), Ui.white("Lager neu bauen"), Ui.yellow("Vorsicht"), Ui.gray("Reißt den Kern des Lagers ab und baut ihn neu, mit allen Stufen."))
                    .button("Testmodus ausschalten", 2);
        } else {
            b.button("Testmodus einschalten", 1);
        }
        b.button("Zurück", 0);
        boolean was = on();
        Net.panel(p, b.build(), i -> {
            if (!was) {
                if (i == 0) {
                    set(p.server, true);
                    open(p, d);
                } else if (i == 1) {
                    RogueUi.openResearch(p, d);
                }
                return;
            }
            switch (i) {
                case 0 -> {
                    if (d.tier < Camp.MAX_TIER) {
                        d.tier++;
                        d.setDirty();
                        Camp.build(Camp.level(p.server), d);
                        dev.deutschquest.rogue.Dims.border(Camp.level(p.server), 0, 0, 2 * (Camp.plotRadius(d.tier) + 8));
                    }
                    open(p, d);
                }
                case 1 -> {
                    r.wissen += 200;
                    d.setDirty();
                    open(p, d);
                }
                case 2 -> {
                    r.coins += 500;
                    d.setDirty();
                    open(p, d);
                }
                case 3 -> {
                    d.offerSeed++;
                    d.setDirty();
                    open(p, d);
                }
                case 4 -> {
                    d.campVersion = 0;
                    d.setDirty();
                    Camp.build(Camp.level(p.server), d);
                    open(p, d);
                }
                case 5 -> {
                    set(p.server, false);
                    open(p, d);
                }
                case 6 -> RogueUi.openResearch(p, d);
                default -> { }
            }
        });
    }
}
