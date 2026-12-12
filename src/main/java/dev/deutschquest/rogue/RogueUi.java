package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Lore;
import dev.deutschquest.Net;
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
        switch (st) {
            case Camp.RESEARCH -> openResearch(p, d);
            case Camp.ARMORY -> Loadout.openArmory(p, d);
            case Camp.STASH -> Loadout.openStash(p, d);
            case Camp.BOARD -> openBoard(p, d);
            case Camp.UPGRADE -> openUpgrade(p, d);
            case Camp.BENCH_DESK -> Bench.open(p, d);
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
        List<Component> lines = List.of(
                Component.literal("Forschungstisch").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Wissen: " + r.wissen + " · Verzauberungen erforscht: " + r.known.size() + " · Expeditionen: " + r.runs + " (gelungen " + r.wins + ", gescheitert " + r.deaths + ")").withStyle(ChatFormatting.AQUA),
                Component.literal("Hier bereitest du dich auf Einsätze vor und erforschst, was du erlebt hast. Alles geschieht auf Deutsch, und nichts davon stört dich unterwegs."));
        Net.dialog(p, lines, List.of("Einsatzaufklärung", "Verzauberungen erforschen"), i -> {
            switch (i) {
                case 0 -> intelMenu(p, d);
                case 1 -> Enchants.open(p, d);
                default -> { }
            }
        });
    }

    private static void intelMenu(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Missions.Offer> offers = Missions.offers(p.server, d);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Einsatzaufklärung").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Lies die Akte zu einem Ziel und beantworte die Frage dazu. Jede richtig beantwortete Akte erhöht die Aufklärung (bis 3): 1 Kompass zum Ziel · 2 Vorratskiste am Rückholstein · 3 Ziel leuchtet, mehr Wissen als Belohnung."));
        List<String> opts = new ArrayList<>();
        for (Missions.Offer o : offers) {
            opts.add(o.title() + " · Aufklärung " + r.intel.getOrDefault(o.site(), 0) + "/3");
        }
        opts.add("Zurück");
        Net.dialog(p, lines, opts, i -> {
            if (i >= 0 && i < offers.size()) {
                dossier(p, d, offers.get(i));
            } else {
                openResearch(p, d);
            }
        });
    }

    private static void dossier(ServerPlayer p, RogueData d, Missions.Offer o) {
        RogueData.Rec r = d.of(p.getUUID());
        int level = r.intel.getOrDefault(o.site(), 0);
        if (level >= 3) {
            Net.result(p, List.of(Component.literal("Die Aufklärung zu „" + o.title() + "“ ist vollständig.").withStyle(ChatFormatting.GREEN)), () -> intelMenu(p, d));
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
        boolean ok = Quiz.ask(p, e.item(), false, intro, v -> {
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
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Einsatztafel").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal("Lagerstufe " + d.tier + " · Wissen " + r.wissen).withStyle(ChatFormatting.AQUA));
        if (offers.isEmpty()) {
            lines.add(Component.literal("Zurzeit hängt kein Auftrag aus."));
            Net.dialog(p, lines, List.of("Zurück"), i -> { });
            return;
        }
        List<String> opts = new ArrayList<>();
        for (Missions.Offer o : offers) {
            opts.add(o.title() + " · " + o.type().label + " · Stufe " + o.tier());
        }
        Net.dialog(p, lines, opts, i -> {
            if (i >= 0 && i < offers.size()) {
                detail(p, d, offers.get(i));
            }
        });
    }

    private static void detail(ServerPlayer p, RogueData d, Missions.Offer o) {
        RogueData.Rec r = d.of(p.getUUID());
        int intel = r.intel.getOrDefault(o.site(), 0);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(o.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal(o.type().label + " · Stufe " + o.tier() + " · Aufklärung " + intel + "/3").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal("Du nimmst nur mit, was in der Rüstkammer liegt (" + r.loadout.size() + " Gegenstände). Wer stirbt, verliert alles Mitgenommene und alles Gefundene. Beute ist erst am Rückholstein sicher."));
        if (intel == 0 && d.tier < 4) {
            lines.add(Component.literal("Ohne Aufklärung bekommst du keinen Kompass.").withStyle(ChatFormatting.GRAY));
        }
        Net.dialog(p, lines, List.of("Aufbrechen", "Zurück"), i -> {
            if (i == 0) {
                String err = Missions.start(p, o);
                if (err != null) {
                    p.sendSystemMessage(Component.literal(err).withStyle(ChatFormatting.RED));
                }
            } else {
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
            default -> List.of();
        };
    }

    static int wissenCost(int toTier) {
        return switch (toTier) {
            case 2 -> 40;
            case 3 -> 120;
            case 4 -> 300;
            default -> 0;
        };
    }

    public static void openUpgrade(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        if (d.tier >= 4) {
            Net.result(p, List.of(Component.literal("Das Lager ist voll ausgebaut.").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)), () -> { });
            return;
        }
        int to = d.tier + 1;
        boolean can = r.wissen >= wissenCost(to);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Ausbau auf Stufe " + to).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal(switch (to) {
            case 2 -> "Mehr Platz: 14 Plätze in der Rüstkammer, 36 im Lager. Neu: Lazarett (heilt vor dem Aufbruch), Aufträge der Stufe 3.";
            case 3 -> "18 Plätze in der Rüstkammer, 45 im Lager, mehr Bauland. Neu: Werkstatt (repariert Ausrüstung).";
            default -> "27 Plätze in der Rüstkammer, 54 im Lager, mehr Bauland. Neu: Peilstation (jeder Einsatz bekommt einen Kompass).";
        }));
        for (Cost c : costs(to)) {
            int have = Loadout.countInStash(r, c.item());
            can &= have >= c.n();
            lines.add(Component.literal((have >= c.n() ? "✔ " : "✘ ") + c.n() + " × ").append(Component.translatable(c.item().getDescriptionId())).append(" (im Lager: " + have + ")")
                    .withStyle(have >= c.n() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        lines.add(Component.literal((r.wissen >= wissenCost(to) ? "✔ " : "✘ ") + wissenCost(to) + " Wissen (du hast " + r.wissen + ")")
                .withStyle(r.wissen >= wissenCost(to) ? ChatFormatting.GREEN : ChatFormatting.RED));
        boolean affordable = can;
        Net.dialog(p, lines, affordable ? List.of("Ausbauen", "Zurück") : List.of("Zurück"), i -> {
            if (i == 0 && affordable) {
                for (Cost c : costs(to)) {
                    Loadout.takeFromStash(r, c.item(), c.n());
                }
                r.wissen -= wissenCost(to);
                d.tier = to;
                d.setDirty();
                ServerLevel camp = Camp.level(p.server);
                Camp.build(camp, d);
                Dims.border(camp, 0, 0, 2 * (Camp.plotRadius(d.tier) + 8));
                p.sendSystemMessage(Component.literal("Das Lager wurde auf Stufe " + to + " ausgebaut.").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            }
        });
    }
}
