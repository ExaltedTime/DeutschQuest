package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Lore;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Quiz;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The camp's stations: what happens when a player uses the lectern, the smithing table and the others. */
public final class RogueUi {
    private RogueUi() {}

    /** Called for a right click on a block of the camp; true if the block is a station (the click is then ours). */
    public static boolean use(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        RogueData d = RogueData.get(p.server);
        String st = Camp.stationAt(d, pos);
        if (st == null) {
            return false;
        }
        if (Net.hasDialog(p.getUUID())) {
            return true;
        }
        if (d.tier < Camp.minTier(st)) {
            p.sendSystemMessage(Component.literal("Das gibt es erst ab Lagerstufe " + Camp.minTier(st) + ". Bau das Lager am Ausbau aus.").withStyle(ChatFormatting.YELLOW));
            return true;
        }
        switch (st) {
            case Camp.RESEARCH -> openResearch(p, d);
            case Camp.ARMORY -> Loadout.openArmory(p, d);
            case Camp.STASH -> Loadout.openStash(p, d);
            case Camp.BOARD -> openBoard(p, d);
            case Camp.UPGRADE -> openUpgrade(p, d);
            case Camp.HALL -> Hall.open(p, d);
            case Camp.SHOP -> Shop.open(p, d);
            case Camp.INFIRMARY -> {
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(20);
                p.removeAllEffects();
                p.sendSystemMessage(Component.literal("Das Lazarett versorgt dich: Leben und Hunger sind wieder voll.").withStyle(ChatFormatting.GREEN));
            }
            case Camp.WORKSHOP -> {
                int n = repair(d.of(p.getUUID()).loadout);
                for (ItemStack s : p.getInventory().items) {
                    n += s.isDamaged() ? fix(s) : 0;
                }
                for (ItemStack s : p.getInventory().armor) {
                    n += s.isDamaged() ? fix(s) : 0;
                }
                p.sendSystemMessage(Component.literal(n == 0 ? "Nichts zu reparieren." : "Die Werkstatt hat " + n + " Gegenstände instandgesetzt.").withStyle(ChatFormatting.GREEN));
            }
            case Camp.BEACON -> p.sendSystemMessage(Component.literal("Die Peilstation gibt jedem Einsatz einen Kompass zum Ziel.").withStyle(ChatFormatting.AQUA));
            default -> {
                return false;
            }
        }
        return true;
    }

    private static int fix(ItemStack s) {
        s.setDamageValue(0);
        return 1;
    }

    private static int repair(ListTag list) {
        int n = 0;
        for (Tag t : list) {
            CompoundTag c = (CompoundTag) t;
            ItemStack s = ItemStack.of(c);
            if (s.isDamaged()) {
                s.setDamageValue(0);
                CompoundTag fresh = new CompoundTag();
                fresh.putInt("Slot", c.getInt("Slot"));
                s.save(fresh);
                c.merge(fresh);
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ research

    public static void openResearch(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int fresh = 0;
        for (String id : r.experienced.keySet()) {
            if (!r.known.contains(id)) {
                fresh++;
            }
        }
        Panel pn = Panel.of(Component.literal("Forschungstisch"))
                .sub(Ui.aqua("Wissen " + r.wissen + "  ·  " + r.known.size() + (r.known.size() == 1 ? " Verzauberung" : " Verzauberungen") + " erforscht"))
                .text(Ui.gray("Hier bereitest du dich vor und wertest aus, was du erlebt hast. Alles geschieht auf Deutsch, und unterwegs stört dich nichts davon."))
                .card(Ui.icon(Items.FILLED_MAP), Ui.white("Einsatzaufklärung"), Ui.aqua("Akten"),
                        Ui.gray("Lies die Akte zu einem Ziel und beantworte die Frage. Mehr Aufklärung heißt: Kompass, Vorräte, bessere Belohnung."))
                .card(Ui.icon(Items.ENCHANTED_BOOK), Ui.white("Verzauberungen erforschen"), fresh > 0 ? Ui.green(fresh + " neu") : Ui.gray("nichts neu"),
                        Ui.gray("Beschreibe auf Deutsch, was eine Verzauberung bewirkt, die du auf einer Expedition getragen hast."))
                .card(Ui.icon(Items.ENDER_EYE), Ui.white("Sprachmodell (KI)"), "OFF".equals(dev.deutschquest.Settings.llmBackend) ? Ui.gray("aus") : Ui.green("an"),
                        Ui.gray("Die KI beurteilt deine Beschreibungen. Hier richtest du sie ein und testest sie."))
                .card(Ui.icon(Items.COMMAND_BLOCK), Ui.white("Testmodus"), dev.deutschquest.Settings.testMode ? Ui.green("an") : Ui.gray("aus"),
                        TestMode.may(p), Ui.gray("Kreativmodus, alles kostenlos, nichts geht verloren: zum Ausprobieren."))
                .button("Schließen", 0).build();
        Net.panel(p, pn, i -> {
            switch (i) {
                case 0 -> intelMenu(p, d);
                case 1 -> Enchants.open(p, d);
                case 2 -> AiSetup.open(p, () -> openResearch(p, d));
                case 3 -> TestMode.open(p, d);
                default -> { }
            }
        });
    }

    private static void intelMenu(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Missions.Offer> offers = Missions.offers(p.server, d);
        Panel.Builder b = Panel.of(Component.literal("Einsatzaufklärung"))
                .sub(Ui.aqua("Stufe 1: Kompass  ·  2: Vorratskiste am Rückholstein  ·  3: Ziel leuchtet, mehr Wissen"))
                .text(Ui.gray("Wähle ein Ziel von der Einsatztafel, lies seine Akte und beantworte die Frage dazu. Jede richtige Antwort erhöht die Aufklärung um eine Stufe."));
        for (Missions.Offer o : offers) {
            int lv = r.intel.getOrDefault(o.site(), 0);
            b.card(Missions.iconOf(o), Ui.white(o.title()), Component.literal(Ui.stars(lv, 3)).withStyle(lv >= 3 ? ChatFormatting.GREEN : ChatFormatting.AQUA), lv < 3,
                    Ui.gray(o.type().label + " · Stufe " + o.tier() + (lv >= 3 ? " · vollständig aufgeklärt" : "")));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < offers.size()) {
                dossier(p, d, offers.get(i));
            } else if (i >= 0) {
                openResearch(p, d);
            }
        });
    }

    private static void dossier(ServerPlayer p, RogueData d, Missions.Offer o) {
        RogueData.Rec r = d.of(p.getUUID());
        int level = r.intel.getOrDefault(o.site(), 0);
        if (level >= 3) {
            Ui.result(p, Component.literal("Schon vollständig").withStyle(ChatFormatting.GREEN), List.of(Ui.white("Die Aufklärung zu „" + o.title() + "“ ist vollständig.")), () -> intelMenu(p, d));
            return;
        }
        List<Lore.Entry> entries = Lore.BY_TRIGGER.getOrDefault("structure:" + o.site(), List.of());
        if (entries.isEmpty()) {
            intelMenu(p, d);
            return;
        }
        // level 0: the dossier of the structure itself; later levels: another file of the same mod
        Lore.Entry e = entries.get(0);
        if (level > 0) {
            List<Lore.Entry> more = new ArrayList<>();
            for (Lore.Entry x : Lore.BY_ID.values()) {
                if (x.mod().equals(o.mod()) && !x.key().equals(e.key())) {
                    more.add(x);
                }
            }
            if (!more.isEmpty()) {
                e = more.get(Math.floorMod((o.site().hashCode() + level * 7919), more.size()));
            }
        }
        Component intro = Component.literal("Akte · " + e.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("   (Ziel: " + o.title() + ")").withStyle(ChatFormatting.GRAY));
        final String site = o.site();
        boolean ok = Quiz.askResearch(p, e.item(), false, intro, v -> {
            int now = r.intel.getOrDefault(site, 0);
            if (v == dev.deutschquest.Answers.Verdict.CORRECT && now == level) {
                r.intel.put(site, Math.min(3, level + 1));
                r.wissen += 3;
                d.setDirty();
                p.sendSystemMessage(Component.literal("✔ Aufklärung zu „" + o.title() + "“: Stufe " + Math.min(3, level + 1) + " von 3 (+3 Wissen).").withStyle(ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Component.literal("Die Akte bleibt unvollständig. Lies sie noch einmal und versuche es erneut.").withStyle(ChatFormatting.YELLOW));
            }
        });
        if (!ok) {
            p.sendSystemMessage(Component.literal("Eine andere Frage ist noch offen.").withStyle(ChatFormatting.YELLOW));
        }
    }

    // ------------------------------------------------------------------ board

    public static void openBoard(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Missions.Offer> offers = Missions.offers(p.server, d);
        Panel.Builder b = Panel.of(Component.literal("Einsatztafel"))
                .sub(Ui.aqua("Lagerstufe " + d.tier + "  ·  Wissen " + r.wissen));
        if (offers.isEmpty()) {
            b.text(Ui.gray("Zurzeit hängt kein Auftrag aus."));
        } else {
            b.text(Ui.gray("Drei Aufträge hängen aus. Nach jeder Expedition kommen neue."));
        }
        for (Missions.Offer o : offers) {
            int lv = r.intel.getOrDefault(o.site(), 0);
            b.card(Missions.iconOf(o), Ui.white(o.title()), Component.literal("Stufe " + o.tier()).withStyle(Ui.tierColor(o.tier())),
                    Ui.yellow(o.type().label),
                    Ui.gray("Aufklärung " + Ui.stars(lv, 3) + (o.mod().isBlank() ? "" : "  ·  " + Missions.modName(o.mod()))));
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < offers.size()) {
                detail(p, d, offers.get(i));
            }
        });
    }

    private static void detail(ServerPlayer p, RogueData d, Missions.Offer o) {
        RogueData.Rec r = d.of(p.getUUID());
        int intel = r.intel.getOrDefault(o.site(), 0);
        int carried = r.loadout.size();
        int need = 1 + o.tier() / 2 + (o.tier() >= 4 ? 1 : 0);
        Panel.Builder b = Panel.of(Component.literal(o.title()))
                .sub(Component.literal(o.type().label + "  ·  Stufe " + o.tier()).withStyle(Ui.tierColor(o.tier())));
        b.text(Ui.white(o.type() == Missions.Type.LOOT
                ? "Finde die Anlage und öffne " + need + (need == 1 ? " Behälter" : " Behälter") + " darin. Kehre dann zum Rückholstein zurück."
                : "Finde und besiege das Jagdziel in der Anlage. Kehre dann zum Rückholstein zurück."));
        b.text(Ui.gray("Aufklärung " + Ui.stars(intel, 3) + (intel == 0 ? "  –  kein Kompass, du suchst die Anlage selbst." : intel == 1 ? "  –  Kompass zur Anlage." : intel == 2 ? "  –  Kompass und Vorratskiste am Rückholstein." : "  –  Kompass, Vorratskiste, das Ziel leuchtet.")));
        if (d.tier >= 4) {
            b.text(Ui.gray("Die Peilstation gibt dir immer einen Kompass."));
        }
        b.text(carried == 0
                ? Ui.red("Deine Rüstkammer ist leer: Du würdest ohne Ausrüstung aufbrechen.")
                : Ui.green("Du nimmst " + carried + " Gegenstände aus der Rüstkammer mit."));
        b.text(Ui.red("Wer stirbt, verliert alles Mitgenommene und alles Gefundene. Beute ist erst am Rückholstein sicher."));
        b.button(carried == 0 ? "Trotzdem aufbrechen" : "Aufbrechen", carried == 0 ? 2 : 1);
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0) {
                dev.deutschquest.Msg.actionbar(p, Component.literal("Die Expedition wird vorbereitet …").withStyle(ChatFormatting.AQUA));
                String err = Missions.start(p, o);
                if (err != null) {
                    Ui.result(p, Component.literal("Aufbruch nicht möglich").withStyle(ChatFormatting.RED), List.of(Ui.white(err)), () -> openBoard(p, d));
                }
            } else if (i == 1) {
                openBoard(p, d);
            }
        });
    }

    // ------------------------------------------------------------------ upgrades

    record Cost(Item item, int n) {}

    static List<Cost> costs(int toTier) {
        return switch (toTier) {
            case 2 -> List.of(new Cost(Items.IRON_INGOT, 32), new Cost(Items.GOLD_INGOT, 12));
            case 3 -> List.of(new Cost(Items.DIAMOND, 8), new Cost(Items.EMERALD, 24));
            case 4 -> List.of(new Cost(Items.NETHERITE_INGOT, 2), new Cost(Items.DIAMOND, 16));
            case 5 -> List.of(new Cost(Items.NETHERITE_INGOT, 4), new Cost(Items.DIAMOND, 32), new Cost(Items.EMERALD, 64));
            default -> List.of();
        };
    }

    static int wissenCost(int toTier) {
        return switch (toTier) {
            case 2 -> 40;
            case 3 -> 120;
            case 4 -> 300;
            case 5 -> 600;
            default -> 0;
        };
    }

    public static void openUpgrade(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        if (d.tier >= Camp.MAX_TIER) {
            Net.panel(p, Panel.of(Component.literal("Ausbau")).sub(Ui.green("Das Lager ist voll ausgebaut."))
                    .text(Ui.gray("Rüstkammer 36 Plätze, Lager 54 Plätze, Lazarett, Werkstatt, Peilstation und die Lagerhalle mit Fernterminal stehen bereit.")).button("Schließen", 1).build(), i -> { });
            return;
        }
        int to = d.tier + 1;
        boolean test = dev.deutschquest.Settings.testMode;
        boolean can = test || r.wissen >= wissenCost(to);
        for (Cost c : costs(to)) {
            can &= test || Loadout.countInStash(r, c.item()) >= c.n();
        }
        Panel.Builder b = Panel.of(Component.literal("Ausbau auf Stufe " + to)).sub(can ? Ui.aqua("Alles ist da, du kannst ausbauen") : Ui.red("Dir fehlt noch etwas: Material ins Lager legen oder Wissen sammeln"));
        b.text(Ui.white(switch (to) {
            case 2 -> "14 Plätze in der Rüstkammer, 36 im Lager. Neu: Lazarett (heilt vor dem Aufbruch). Aufträge der Stufe 3 erscheinen.";
            case 3 -> "18 Plätze in der Rüstkammer, 45 im Lager, mehr Bauland. Neu: Werkstatt (repariert Ausrüstung), Handwerksterminal in der Lagerhalle.";
            case 4 -> "27 Plätze in der Rüstkammer, 54 im Lager, mehr Bauland. Neu: Peilstation (jeder Einsatz bekommt einen Kompass), Funkterminal.";
            default -> "36 Plätze in der Rüstkammer, mehr Bauland. Neu: Fernterminal und Leuchtfeuer an der Lagerhalle. Die Gefahrenstufen der Aufträge bleiben bei 4.";
        }));
        b.text(Ui.gray("Kosten (das Material wird dem Lager entnommen):"));
        for (Cost c : costs(to)) {
            int have = Loadout.countInStash(r, c.item());
            boolean ok = have >= c.n();
            b.card(new ItemStack(c.item(), Math.min(c.n(), 64)), Component.literal(c.n() + " × ").append(Component.translatable(c.item().getDescriptionId())).withStyle(ChatFormatting.WHITE),
                    Component.literal(ok ? "✔ " + have : "✘ " + have + "/" + c.n()).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED), false, Ui.gray("im Lager: " + have));
        }
        boolean wok = test || r.wissen >= wissenCost(to);
        b.card(Ui.icon(Items.EXPERIENCE_BOTTLE), Component.literal(wissenCost(to) + " Wissen").withStyle(ChatFormatting.WHITE),
                Component.literal(wok ? "✔ " + r.wissen : "✘ " + r.wissen + "/" + wissenCost(to)).withStyle(wok ? ChatFormatting.GREEN : ChatFormatting.RED), false,
                Ui.gray("Wissen bekommst du durch Expeditionen und Forschung."));
        boolean affordable = can;
        if (affordable) {
            b.button("Ausbauen", 1);
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0 && affordable) {
                if (!test) {
                    for (Cost c : costs(to)) {
                        Loadout.takeFromStash(r, c.item(), c.n());
                    }
                    r.wissen -= wissenCost(to);
                }
                d.tier = to;
                d.setDirty();
                ServerLevel camp = Camp.level(p.server);
                Camp.build(camp, d);
                Dims.border(camp, 0, 0, 2 * (Camp.plotRadius(d.tier) + 8));
                Ui.result(p, Component.literal("Lager ausgebaut: Stufe " + to).withStyle(ChatFormatting.GREEN), List.of(Ui.white("Das Lager ist gewachsen. Neue Plätze und Einrichtungen stehen bereit.")), () -> { });
            }
        });
    }
}
