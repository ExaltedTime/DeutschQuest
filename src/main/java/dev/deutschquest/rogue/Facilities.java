package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The camp's workshops, built once the right survivor lives in the camp: the smithy (repairs gear), the alchemy lab (sells potions) and the enchanting library
 * (a second research table that works faster, and the survey dossier). Each has two levels. Material comes from the hall; no German is asked.
 * Housing and the dimension station belong to later tiers and are not built yet.
 */
final class Facilities {
    private Facilities() {}

    static final String SMITHY = "schmiede";
    static final String LAB = "alchemie";
    static final String LIBRARY = "bibliothek";
    /** The dimension station: level 1 is the Nether room, level 2 the End room. */
    static final String DIMENSION = "dimensionsstation";
    /** The research institute (tier 3): comparative analysis of the evidence from the three realms. */
    static final String INSTITUTE = "forschungsinstitut";
    /** Housing: a place for the companions' keepers, one more wolf per level. */
    static final String HOUSING = "wohnraum";
    /** The market's specialist stalls (built on the waiting plots of the Marktplatz). */
    static final String STALL_GEAR = "markt_ausruester";
    static final String STALL_RARE = "markt_raritaeten";
    static final List<String> ALL = List.of(SMITHY, LAB, LIBRARY, DIMENSION, INSTITUTE, HOUSING, STALL_GEAR, STALL_RARE);

    // ------------------------------------------------------------------ plans: every workshop is first built from a plan that an expedition brings home

    /** Which families bring home the plan of a facility (the first time one of them succeeds once the facility can be built). */
    private static final java.util.Map<String, List<String>> PLAN_FROM = java.util.Map.of(
            SMITHY, List.of("fort_outpost", "border_patrol", "convoy", "mine"),
            LAB, List.of("archaeology", "excavation", "witch"),
            LIBRARY, List.of("mansion", "ancient_city_hint", "deep_trace", "sunken_archives"),
            DIMENSION, List.of("explore_portal", "fortress", "bastion"),
            INSTITUTE, List.of("ancient_city", "stronghold", "anomaly_echo"),
            HOUSING, List.of("occupied_village", "village", "explore_plains"),
            STALL_GEAR, List.of("convoy", "lost_fleet", "explore_coast"),
            STALL_RARE, List.of("bastion", "monument", "explore_sea"));
    /** After this many successful expeditions without any plan, the next one that can be given is handed over whichever family it was. */
    static final int PLAN_WAIT = 2;

    static boolean isPlan(ItemStack s, String f) {
        return !s.isEmpty() && s.getItem() == Gate.blueprintItem() && s.hasTag() && f.equals(s.getTag().getString("dq_plan"));
    }

    static ItemStack plan(String f) {
        ItemStack bp = new ItemStack(Gate.blueprintItem());
        bp.setHoverName(Component.literal("Bauplan: " + title(f)).withStyle(ChatFormatting.GOLD));
        bp.getOrCreateTag().putString("dq_plan", f);
        return bp;
    }

    static int plans(net.minecraft.server.MinecraftServer server, String f) {
        int n = 0;
        for (ItemStack s : Stash.contents(server)) {
            if (isPlan(s, f)) {
                n += s.getCount();
            }
        }
        return n;
    }

    /**
     * The plan that a successful expedition of {@code family} brings home, or null. A plan comes from the families that suit it, and otherwise after
     * {@link #PLAN_WAIT} expeditions without one, so a plan can never stay out of reach. At most one per expedition.
     */
    static ItemStack planAfter(RogueData d, String family) {
        var c = d.campaign;
        String pick = null;
        for (String f : ALL) {
            if (!c.flags.contains("plan_given:" + f) && d.tier >= minTier(f, 1) && PLAN_FROM.getOrDefault(f, List.of()).contains(family)) {
                pick = f;
                break;
            }
        }
        int waited = 0;
        for (String x : new ArrayList<>(c.facts)) {
            if (x.startsWith("plan_wait:")) {
                waited = Integer.parseInt(x.substring(10));
                c.facts.remove(x);
            }
        }
        if (pick == null && waited + 1 >= PLAN_WAIT) {
            for (String f : ALL) {
                if (!c.flags.contains("plan_given:" + f) && d.tier >= minTier(f, 1)) {
                    pick = f;
                    break;
                }
            }
        }
        if (pick == null) {
            c.facts.add("plan_wait:" + (waited + 1));
            return null;
        }
        c.flags.add("plan_given:" + pick);
        return plan(pick);
    }

    static boolean isStall(String f) {
        return f.equals(STALL_GEAR) || f.equals(STALL_RARE);
    }

    record Need(Item item, int n) {}

    static String title(String f) {
        return switch (f) {
            case SMITHY -> "Schmiede";
            case LAB -> "Alchemielabor";
            case DIMENSION -> "Dimensionsstation";
            case INSTITUTE -> "Forschungsinstitut";
            case HOUSING -> "Wohnraum";
            case STALL_GEAR -> "Stand: Ausrüster";
            case STALL_RARE -> "Stand: Raritäten";
            default -> "Verzauberungsbibliothek";
        };
    }

    /** Who has to live in the camp (empty: nobody; the station is built from what the expeditions brought). */
    static String resident(String f) {
        return switch (f) {
            case SMITHY -> "smith";
            case LAB -> "alchemist";
            case DIMENSION, HOUSING -> "";
            case STALL_GEAR, STALL_RARE -> "trader";
            default -> "scholar";
        };
    }

    static String residentName(String f) {
        return switch (f) {
            case SMITHY -> "Schmied";
            case LAB -> "Alchemist";
            case STALL_GEAR, STALL_RARE -> "Händler";
            default -> "Gelehrter";
        };
    }

    /** The campaign flag a level needs before it can be built ("" for none). */
    static String flagNeeded(String f, int level) {
        return switch (f) {
            case DIMENSION -> level <= 1 ? dev.deutschquest.campaign.LeadGraph.PORTAL_COMPONENT : dev.deutschquest.campaign.LeadGraph.PORTAL_ACCESS;
            case INSTITUTE -> dev.deutschquest.campaign.LeadGraph.P_OVERWORLD;
            default -> "";
        };
    }

    static String flagName(String flag) {
        return switch (flag) {
            case dev.deutschquest.campaign.LeadGraph.PORTAL_COMPONENT -> "Portalbauteil (aus einer Expedition)";
            case dev.deutschquest.campaign.LeadGraph.PORTAL_ACCESS -> "Zugang zum Portalraum einer Festung";
            case dev.deutschquest.campaign.LeadGraph.P_OVERWORLD -> "Beleg aus der Oberwelt";
            default -> flag;
        };
    }

    static Item icon(String f) {
        return switch (f) {
            case SMITHY -> Items.ANVIL;
            case LAB -> Items.BREWING_STAND;
            case DIMENSION -> Items.CRYING_OBSIDIAN;
            case INSTITUTE -> Items.SPYGLASS;
            case HOUSING -> Items.RED_BED;
            case STALL_GEAR -> Items.SHIELD;
            case STALL_RARE -> Items.EMERALD;
            default -> Items.ENCHANTING_TABLE;
        };
    }

    static Block block(String f) {
        return switch (f) {
            case SMITHY -> Blocks.ANVIL;
            case LAB -> Blocks.BREWING_STAND;
            case DIMENSION -> Blocks.CRYING_OBSIDIAN;
            case INSTITUTE -> Blocks.LECTERN;
            case HOUSING -> Blocks.RED_BED;
            default -> Blocks.ENCHANTING_TABLE;
        };
    }

    static int minTier(String f, int level) {
        return switch (f) {
            case INSTITUTE, STALL_RARE -> 3;
            case STALL_GEAR -> 2;
            case HOUSING -> 3;
            case DIMENSION -> level <= 1 ? 2 : 3;
            default -> level <= 1 ? 2 : 3;
        };
    }

    static List<Need> needs(String f, int level) {
        boolean one = level <= 1;
        return switch (f) {
            case SMITHY -> one ? List.of(new Need(Items.IRON_INGOT, 24), new Need(Items.STONE_BRICKS, 32)) : List.of(new Need(Items.DIAMOND, 8), new Need(Items.IRON_INGOT, 24), new Need(Items.STONE_BRICKS, 32));
            case LAB -> one ? List.of(new Need(Items.GLASS, 12), new Need(Items.GOLD_INGOT, 8)) : List.of(new Need(Items.GLASS, 16), new Need(Items.BLAZE_ROD, 4), new Need(Items.NETHER_WART, 8));
            case DIMENSION -> one ? List.of(new Need(Items.OBSIDIAN, 8), new Need(Items.GOLD_INGOT, 8), new Need(Items.STONE_BRICKS, 16))
                    : List.of(new Need(Items.ENDER_EYE, 12), new Need(Items.OBSIDIAN, 8), new Need(Items.STONE_BRICKS, 16));
            case INSTITUTE -> List.of(new Need(Items.STONE_BRICKS, 32), new Need(Items.BOOK, 16), new Need(Items.GLASS, 8));
            case STALL_GEAR -> List.of(new Need(Items.SPRUCE_PLANKS, 32), new Need(Items.IRON_INGOT, 8), new Need(Items.RED_WOOL, 4));
            case STALL_RARE -> List.of(new Need(Items.SPRUCE_PLANKS, 48), new Need(Items.GOLD_INGOT, 16), new Need(Items.EMERALD, 8));
            case HOUSING -> one ? List.of(new Need(Items.SPRUCE_PLANKS, 48), new Need(Items.WHITE_WOOL, 12), new Need(Items.COBBLESTONE, 16)) : List.of(new Need(Items.SPRUCE_PLANKS, 64), new Need(Items.WHITE_WOOL, 16), new Need(Items.STONE_BRICKS, 16));
            default -> one ? List.of(new Need(Items.BOOK, 16), new Need(Items.OBSIDIAN, 4), new Need(Items.DIAMOND, 2)) : List.of(new Need(Items.BOOK, 16), new Need(Items.LAPIS_LAZULI, 32), new Need(Items.DIAMOND, 4));
        };
    }

    static String effect(String f, int level) {
        return switch (f) {
            case SMITHY -> level <= 1 ? "Der Schmied repariert alles, was du trägst, gegen Münzen." : "Reparatur zum halben Preis.";
            case LAB -> level <= 1 ? "Der Alchemist verkauft Heiltränke." : "Dazu starke Heiltränke und Tränke der Schnelligkeit.";
            case DIMENSION -> level <= 1 ? "Die Nether-Kammer: Nether-Expeditionen stehen auf der Einsatzkarte." : "Die Ende-Kammer: Der Weg zum Enderdrachen steht offen.";
            case STALL_GEAR -> "Ein Stand auf dem Marktplatz: Rüstung, Schilde, Armbrüste und Pfeile gegen Münzen.";
            case STALL_RARE -> "Ein Stand auf dem Marktplatz: Enderperlen, Diamanten, Blazestäbe und Seltenes gegen Münzen.";
            case HOUSING -> level <= 1 ? "Schlafplätze für Hilfskräfte: Der Zwinger hat einen Platz mehr." : "Noch ein Platz im Zwinger (nach dem ersten Wolf).";
            case INSTITUTE -> "Am Pult siehst du das Vermessungsdossier: was fehlt, wer im Lager lebt, was du über die Ziele weißt.";
            default -> level <= 1 ? "Ein zweiter Forschungstisch: Verzauberungen erforschst du hier ein Viertel schneller." : "Die Forschung dauert nur noch halb so lang.";
        };
    }

    static int maxLevel(String f) {
        return f.equals(INSTITUTE) || isStall(f) ? 1 : 2;
    }

    /** The share of its normal time a research project takes: the library makes it faster (level 1: three quarters, level 2: half). */
    static double researchTimeFactor(RogueData d) {
        return switch (d.campaign.level(LIBRARY)) {
            case 0 -> 1.0;
            case 1 -> 0.75;
            default -> 0.5;
        };
    }

    // ------------------------------------------------------------------ where they stand

    /** Plot centre and the way the door looks (towards the plaza). */
    private static int[] plot(String f) {
        return switch (f) {
            case SMITHY -> new int[] {-20, 12};
            case LAB -> new int[] {-20, 24};
            case DIMENSION -> new int[] {20, 26};
            case INSTITUTE -> new int[] {-20, -14};
            case HOUSING -> new int[] {-20, 36 - 8};
            default -> new int[] {0, 26};
        };
    }

    private static Direction front(String f) {
        return f.equals(LIBRARY) ? Direction.NORTH : f.equals(DIMENSION) ? Direction.WEST : Direction.EAST;
    }

    /** Builds (or rebuilds) one workshop and its station; a level change only needs the caption again. */
    static void build(ServerLevel l, RogueData d, String f) {
        if (isStall(f)) { // no hut: the stall goes on its waiting plot of the market
            Market.addStall(l, d, Stalls.slotOf(f));
            return;
        }
        int[] c = plot(f);
        Camp.workshop(l, d, f, c[0], c[1], front(f), block(f), new String[] {title(f), "Rechtsklick am Werkstück"}, "Stufe " + d.campaign.level(f));
    }

    /** After the camp was rebuilt: every owned workshop stands again. */
    static void restore(ServerLevel l, RogueData d) {
        for (String f : ALL) {
            if (d.campaign.level(f) > 0) {
                build(l, d, f);
            }
        }
    }

    // ------------------------------------------------------------------ the planning panel

    static void openBuild(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<String> shown = new ArrayList<>(ALL);
        Panel.Builder b = Panel.of(Component.literal("Werkstätten"))
                .sub(Ui.aqua("Münzen " + r.coins))
                .text(Ui.gray("Werkstätten ziehen ein, wenn die passende Person im Lager lebt. Sie brauchen Material aus der Lagerhalle. Wohnraum und Dimensionsstation kommen mit höheren Lagerstufen."));
        for (String f : shown) {
            int lv = d.campaign.level(f);
            boolean maxed = lv >= maxLevel(f);
            String why = maxed ? "ausgebaut" : blocker(p, d, f, lv + 1);
            // always pickable: the detail page lists what is still missing (a card that cannot be clicked would hide the reason)
            Component effect = Ui.gray(lv == 0 ? effect(f, 1) : maxed ? effect(f, lv) : effect(f, lv + 1));
            b.card(new ItemStack(icon(f)), Ui.white(title(f)), Component.literal(Ui.stars(lv, maxLevel(f))).withStyle(maxed ? ChatFormatting.GREEN : ChatFormatting.AQUA), true,
                    why == null ? new Component[] {effect} : new Component[] {effect, Ui.red(why)});
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < shown.size()) {
                detail(p, d, shown.get(i));
            }
        });
    }

    /** Why the next level cannot be built right now (null if it can). */
    private static String blocker(ServerPlayer p, RogueData d, String f, int level) {
        if (!resident(f).isEmpty() && !d.campaign.residents.contains(resident(f)) && !TestMode.on()) {
            return residentName(f) + " fehlt: rette ihn auf einer Expedition";
        }
        if (level == 1 && !TestMode.on() && plans(p.server, f) < 1) {
            return "Bauplan fehlt: Expeditionen bringen ihn heim";
        }
        String flag = flagNeeded(f, level);
        if (!flag.isEmpty() && !d.campaign.has(flag) && !TestMode.on()) {
            return "es fehlt: " + flagName(flag);
        }
        if (f.equals(DIMENSION) && level >= 2 && !d.campaign.has(dev.deutschquest.campaign.LeadGraph.NETHER_ROOM) && !TestMode.on()) {
            return "zuerst die Nether-Kammer";
        }
        if (d.tier < minTier(f, level) && !TestMode.on()) {
            return "ab Lagerstufe " + minTier(f, level);
        }
        if (!TestMode.on()) {
            for (Need n : needs(f, level)) {
                if (Stash.count(p.server, n.item()) < n.n()) {
                    return "Material fehlt";
                }
            }
        }
        return null;
    }

    private static void detail(ServerPlayer p, RogueData d, String f) {
        int lv = d.campaign.level(f);
        if (lv >= maxLevel(f)) {
            Ui.result(p, Ui.white(title(f)), List.of(Ui.green("Voll ausgebaut."), Ui.gray(effect(f, lv))), () -> openBuild(p, d));
            return;
        }
        int next = lv + 1;
        String why = blocker(p, d, f, next);
        Panel.Builder b = Panel.of(Component.literal(title(f) + " · Stufe " + next))
                .sub(why == null ? Ui.aqua("Alles ist da") : Ui.red(why))
                .text(Ui.white(effect(f, next)))
                .text(Ui.gray("Material wird den Fässern der Lagerhalle entnommen."));
        if (next == 1) {
            boolean has = plans(p.server, f) >= 1;
            b.card(new ItemStack(Gate.blueprintItem()), Ui.white("Bauplan: " + title(f)), Component.literal(has ? "1 / 1" : "0 / 1").withStyle(has ? ChatFormatting.GREEN : ChatFormatting.RED), false,
                    Ui.gray("als Gegenstand in der Lagerhalle; er wird beim Bau verbraucht"));
        }
        for (Need n : needs(f, next)) {
            int have = Stash.count(p.server, n.item());
            b.card(new ItemStack(n.item(), Math.min(n.n(), 64)), Component.literal(n.n() + " × ").append(Component.translatable(n.item().getDescriptionId())).withStyle(ChatFormatting.WHITE),
                    Component.literal(Math.min(have, n.n()) + " / " + n.n()).withStyle(have >= n.n() ? ChatFormatting.GREEN : ChatFormatting.RED), false, Ui.gray(""));
        }
        if (why == null) {
            b.button("Bauen", 1);
        }
        b.button("Zurück", 0);
        int build = needs(f, next).size() + (next == 1 ? 1 : 0);
        Net.panel(p, b.build(), i -> {
            if (i == build && why == null) {
                construct(p, d, f, next);
            } else if (i >= build) {
                openBuild(p, d);
            }
        });
    }

    private static void construct(ServerPlayer p, RogueData d, String f, int level) {
        if (d.campaign.level(f) != level - 1 || blocker(p, d, f, level) != null) {
            return;
        }
        if (!TestMode.on()) {
            for (Need n : needs(f, level)) {
                Stash.take(p.server, n.item(), n.n());
            }
            if (level == 1) {
                for (ItemStack s : Stash.contents(p.server)) {
                    if (isPlan(s, f)) {
                        Stash.takeSame(p.server, s, 1);
                        break;
                    }
                }
            }
        }
        d.campaign.facilities.put(f, level);
        if (f.equals(DIMENSION)) {
            d.campaign.flags.add(level <= 1 ? dev.deutschquest.campaign.LeadGraph.NETHER_ROOM : dev.deutschquest.campaign.LeadGraph.END_ROOM);
            dev.deutschquest.campaign.LeadGraph.ensureProgress(d.campaign, d.tier, new java.util.Random(d.runCounter + 77));
        }
        d.setDirty();
        build(Camp.level(p.server), d, f);
        Ui.result(p, Component.literal(title(f) + " Stufe " + level).withStyle(ChatFormatting.GREEN), List.of(Ui.white(effect(f, level)), Ui.gray("Du findest es im Lager; der Ort trägt seinen Namen über der Tür.")), () -> openBuild(p, d));
    }

    // ------------------------------------------------------------------ what each one does

    static void use(ServerPlayer p, RogueData d, String f) {
        switch (f) {
            case SMITHY -> smithy(p, d);
            case LAB -> lab(p, d);
            case DIMENSION -> dimension(p, d);
            case HOUSING -> Companions.open(p, d);
            case INSTITUTE -> CampaignUi.openJournal(p, d);
            default -> Enchants.open(p, d);
        }
    }

    private static void dimension(ServerPlayer p, RogueData d) {
        int lv = d.campaign.level(DIMENSION);
        Panel.Builder b = Panel.of(Component.literal("Dimensionsstation"))
                .sub(Ui.aqua(lv >= 2 ? "Nether-Kammer und Ende-Kammer stehen" : lv == 1 ? "Nether-Kammer steht" : "Noch keine Kammer"))
                .text(Ui.gray("Hier beginnen die Expeditionen in andere Dimensionen: Sie stehen auf der Einsatzkarte, sobald die Kammer gebaut ist. Ein Portal führt nie aus dem Expeditionsgebiet hinaus."));
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> { });
    }

    private static int repairCost(ServerPlayer p, RogueData d) {
        int dmg = 0;
        for (ItemStack s : p.getInventory().items) {
            dmg += s.isDamaged() ? s.getDamageValue() : 0;
        }
        for (ItemStack s : p.getInventory().armor) {
            dmg += s.isDamaged() ? s.getDamageValue() : 0;
        }
        for (ItemStack s : p.getInventory().offhand) {
            dmg += s.isDamaged() ? s.getDamageValue() : 0;
        }
        int full = (dmg + 19) / 20;
        return d.campaign.level(SMITHY) >= 2 ? (full + 1) / 2 : full;
    }

    private static void smithy(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int price = repairCost(p, d);
        boolean can = price > 0 && (TestMode.on() || r.coins >= price);
        Panel.Builder b = Panel.of(Component.literal("Schmiede"))
                .sub(Ui.aqua("Münzen " + r.coins))
                .text(Ui.white(price == 0 ? "Nichts, was du trägst, ist beschädigt." : "Alles, was du trägst, wird wie neu."))
                .card(new ItemStack(Items.ANVIL), Ui.white("Alles reparieren"), price == 0 ? Ui.gray("nichts zu tun") : Component.literal(price + " Münzen").withStyle(r.coins >= price ? ChatFormatting.GOLD : ChatFormatting.RED), can,
                        Ui.gray(TestMode.on() ? "Testmodus: kostenlos." : "Preis nach dem Schaden."));
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0 && can) {
                if (!TestMode.on()) {
                    r.coins -= price;
                }
                for (ItemStack s : p.getInventory().items) {
                    s.setDamageValue(0);
                }
                for (ItemStack s : p.getInventory().armor) {
                    s.setDamageValue(0);
                }
                for (ItemStack s : p.getInventory().offhand) {
                    s.setDamageValue(0);
                }
                d.setDirty();
                smithy(p, d);
            }
        });
    }

    private record Brew(Potion potion, int price, int minLevel, String name) {}

    private static final List<Brew> BREWS = List.of(new Brew(Potions.HEALING, 6, 1, "Heiltrank"), new Brew(Potions.STRONG_HEALING, 14, 2, "Starker Heiltrank"),
            new Brew(Potions.SWIFTNESS, 8, 2, "Trank der Schnelligkeit"));

    private static void lab(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int lv = d.campaign.level(LAB);
        List<Brew> offer = new ArrayList<>();
        for (Brew k : BREWS) {
            if (lv >= k.minLevel()) {
                offer.add(k);
            }
        }
        Panel.Builder b = Panel.of(Component.literal("Alchemielabor")).sub(Ui.aqua("Münzen " + r.coins)).text(Ui.white("Was der Alchemist dir verkauft:"));
        for (Brew k : offer) {
            boolean can = TestMode.on() || r.coins >= k.price();
            ItemStack show = PotionUtils.setPotion(new ItemStack(Items.POTION), k.potion());
            b.card(show, Ui.white(k.name()), Component.literal(k.price() + " Münzen").withStyle(r.coins >= k.price() ? ChatFormatting.GOLD : ChatFormatting.RED), can, Ui.gray(TestMode.on() ? "Testmodus: kostenlos." : ""));
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < offer.size()) {
                Brew k = offer.get(i);
                if (TestMode.on() || r.coins >= k.price()) {
                    if (!TestMode.on()) {
                        r.coins -= k.price();
                    }
                    ItemStack s = PotionUtils.setPotion(new ItemStack(Items.POTION), k.potion());
                    if (!p.getInventory().add(s)) {
                        p.drop(s, false);
                    }
                    d.setDirty();
                }
                lab(p, d);
            }
        });
    }
}
