package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
 * (more Wissen from every successful expedition, and the shortcut to enchantment research). Each has two levels. Material comes from the hall; no German is asked.
 * Housing and the dimension station belong to later tiers and are not built yet.
 */
final class Facilities {
    private Facilities() {}

    static final String SMITHY = "schmiede";
    static final String LAB = "alchemie";
    static final String LIBRARY = "bibliothek";
    static final List<String> ALL = List.of(SMITHY, LAB, LIBRARY);

    record Need(Item item, int n) {}

    static String title(String f) {
        return switch (f) {
            case SMITHY -> "Schmiede";
            case LAB -> "Alchemielabor";
            default -> "Verzauberungsbibliothek";
        };
    }

    static String resident(String f) {
        return switch (f) {
            case SMITHY -> "smith";
            case LAB -> "alchemist";
            default -> "scholar";
        };
    }

    static String residentName(String f) {
        return switch (f) {
            case SMITHY -> "Schmied";
            case LAB -> "Alchemist";
            default -> "Gelehrter";
        };
    }

    static Item icon(String f) {
        return switch (f) {
            case SMITHY -> Items.ANVIL;
            case LAB -> Items.BREWING_STAND;
            default -> Items.ENCHANTING_TABLE;
        };
    }

    static Block block(String f) {
        return switch (f) {
            case SMITHY -> Blocks.ANVIL;
            case LAB -> Blocks.BREWING_STAND;
            default -> Blocks.ENCHANTING_TABLE;
        };
    }

    static int minTier(String f, int level) {
        return level <= 1 ? 2 : 3;
    }

    static List<Need> needs(String f, int level) {
        return switch (f) {
            case SMITHY -> level <= 1 ? List.of(new Need(Items.IRON_INGOT, 24), new Need(Items.COBBLESTONE, 16)) : List.of(new Need(Items.IRON_INGOT, 48), new Need(Items.DIAMOND, 4));
            case LAB -> level <= 1 ? List.of(new Need(Items.GOLD_INGOT, 8), new Need(Items.GLASS, 16)) : List.of(new Need(Items.GOLD_INGOT, 24), new Need(Items.EMERALD, 8));
            default -> level <= 1 ? List.of(new Need(Items.BOOK, 12), new Need(Items.LAPIS_LAZULI, 16)) : List.of(new Need(Items.BOOK, 24), new Need(Items.DIAMOND, 4), new Need(Items.LAPIS_LAZULI, 32));
        };
    }

    static String effect(String f, int level) {
        return switch (f) {
            case SMITHY -> level <= 1 ? "Der Schmied repariert alles, was du trägst, gegen Münzen." : "Reparatur zum halben Preis.";
            case LAB -> level <= 1 ? "Der Alchemist verkauft Heiltränke." : "Dazu starke Heiltränke und Tränke der Schnelligkeit.";
            default -> level <= 1 ? "Jede erfolgreiche Expedition bringt 2 Wissen mehr. Am Tisch erforschst du Verzauberungen." : "4 Wissen mehr pro erfolgreicher Expedition.";
        };
    }

    static int maxLevel() {
        return 2;
    }

    /** Extra Wissen a successful expedition brings. */
    static int wissenBonus(RogueData d) {
        return 2 * d.campaign.level(LIBRARY);
    }

    // ------------------------------------------------------------------ where they stand

    /** Plot centre and the way the door looks (towards the plaza). */
    private static int[] plot(String f) {
        return switch (f) {
            case SMITHY -> new int[] {-20, 12};
            case LAB -> new int[] {-20, 24};
            default -> new int[] {0, 26};
        };
    }

    private static Direction front(String f) {
        return f.equals(LIBRARY) ? Direction.NORTH : Direction.EAST;
    }

    /** Builds (or rebuilds) one workshop and its station; a level change only needs the caption again. */
    static void build(ServerLevel l, RogueData d, String f) {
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
                .text(Ui.gray("Werkstätten ziehen ein, wenn die passende Person im Lager lebt. Sie brauchen Material aus der Lagerhalle und kein Deutsch. Wohnraum und Dimensionsstation kommen mit höheren Lagerstufen."));
        for (String f : shown) {
            int lv = d.campaign.level(f);
            boolean maxed = lv >= maxLevel();
            String why = maxed ? "ausgebaut" : blocker(p, d, f, lv + 1);
            b.card(new ItemStack(icon(f)), Ui.white(title(f)), Component.literal(Ui.stars(lv, maxLevel())).withStyle(maxed ? ChatFormatting.GREEN : ChatFormatting.AQUA), why == null,
                    Ui.gray(lv == 0 ? effect(f, 1) : maxed ? effect(f, lv) : effect(f, lv + 1)));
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
        if (!d.campaign.residents.contains(resident(f)) && !TestMode.on()) {
            return residentName(f) + " fehlt: rette ihn auf einer Expedition";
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
        if (lv >= maxLevel()) {
            Ui.result(p, Ui.white(title(f)), List.of(Ui.green("Voll ausgebaut."), Ui.gray(effect(f, lv))), () -> openBuild(p, d));
            return;
        }
        int next = lv + 1;
        String why = blocker(p, d, f, next);
        Panel.Builder b = Panel.of(Component.literal(title(f) + " · Stufe " + next))
                .sub(why == null ? Ui.aqua("Alles ist da") : Ui.red(why))
                .text(Ui.white(effect(f, next)))
                .text(Ui.gray("Material wird den Fässern der Lagerhalle entnommen."));
        for (Need n : needs(f, next)) {
            int have = Stash.count(p.server, n.item());
            b.card(new ItemStack(n.item(), Math.min(n.n(), 64)), Component.literal(n.n() + " × ").append(Component.translatable(n.item().getDescriptionId())).withStyle(ChatFormatting.WHITE),
                    Component.literal(Math.min(have, n.n()) + " / " + n.n()).withStyle(have >= n.n() ? ChatFormatting.GREEN : ChatFormatting.RED), false, Ui.gray(""));
        }
        if (why == null) {
            b.button("Bauen", 1);
        }
        b.button("Zurück", 0);
        int build = needs(f, next).size();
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
        }
        d.campaign.facilities.put(f, level);
        d.setDirty();
        build(Camp.level(p.server), d, f);
        Ui.result(p, Component.literal(title(f) + " Stufe " + level).withStyle(ChatFormatting.GREEN), List.of(Ui.white(effect(f, level)), Ui.gray("Du findest es im Lager; der Ort trägt seinen Namen über der Tür.")), () -> openBuild(p, d));
    }

    // ------------------------------------------------------------------ what each one does

    static void use(ServerPlayer p, RogueData d, String f) {
        switch (f) {
            case SMITHY -> smithy(p, d);
            case LAB -> lab(p, d);
            default -> Enchants.open(p, d);
        }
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
