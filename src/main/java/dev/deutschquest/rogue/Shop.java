package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;

/**
 * The Händler: a shopkeeper in the camp who buys what you do not need for Münzen and sells supplies for them. The prices are worked out from what an item is
 * (an explicit list for the common finds, tools and armour by material and wear, enchantments on top, a guess by rarity for things from other mods), so any loot
 * from any mod can be sold. Nothing that carries contents (shulker boxes, backpacks) and nothing the camp needs for its progress can be sold.
 */
public final class Shop {
    public static final String TAG = "dq_shop";

    private Shop() {}

    // ------------------------------------------------------------------ the shopkeeper

    /** Remembers where the shopkeeper stands when their building came from a template. */
    static void setNpc(RogueData d, Prefab.Placed p, ServerLevel l) {
        d.shopNpc = p.world(new BlockPos(6, 2, 6));
        d.shopYaw = p.front().toYRot();
    }

    /** After the camp is built: finds a spot beside the shop's station if the building did not give one, and brings the shopkeeper. */
    static void place(ServerLevel l, RogueData d) {
        if (d.shopNpc == null) {
            BlockPos st = d.stations.get(Camp.SHOP);
            if (st != null) {
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos q = st.relative(dir);
                    if (l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir()) {
                        d.shopNpc = q;
                        d.shopYaw = dir.getOpposite().toYRot();
                        break;
                    }
                }
            }
        }
        d.setDirty();
        spawn(l, d);
    }

    /** Keeps exactly one shopkeeper in the camp (called now and then while someone is there). */
    public static void keep(MinecraftServer server) {
        ServerLevel camp = Camp.level(server);
        if (camp == null || camp.players().isEmpty()) {
            return;
        }
        RogueData d = RogueData.get(server);
        if (d.shopNpc != null && camp.isLoaded(d.shopNpc)) {
            spawn(camp, d);
        }
    }

    private static void spawn(ServerLevel l, RogueData d) {
        if (d.shopNpc == null) {
            return;
        }
        List<WanderingTrader> there = l.getEntitiesOfClass(WanderingTrader.class, new AABB(d.shopNpc).inflate(8), e -> e.getTags().contains(TAG));
        for (int i = 1; i < there.size(); i++) {
            there.get(i).discard();
        }
        if (!there.isEmpty()) {
            return;
        }
        WanderingTrader t = EntityType.WANDERING_TRADER.create(l);
        if (t == null) {
            return;
        }
        t.moveTo(d.shopNpc.getX() + 0.5, d.shopNpc.getY(), d.shopNpc.getZ() + 0.5, d.shopYaw, 0f);
        t.setYHeadRot(d.shopYaw);
        t.setNoAi(true);
        t.setInvulnerable(true);
        t.setPersistenceRequired();
        t.setCustomName(Component.literal("Händler").withStyle(ChatFormatting.GOLD));
        t.setCustomNameVisible(true);
        t.addTag(TAG);
        t.getOffers().clear();
        l.addFreshEntity(t);
        DeutschQuest.LOGGER.info("[rogue] the shopkeeper stands at {}", d.shopNpc);
    }

    // ------------------------------------------------------------------ what things are worth

    private static final Map<String, Double> BASE = new HashMap<>();

    private static void price(double v, String... ids) {
        for (String id : ids) {
            BASE.put("minecraft:" + id, v);
        }
    }

    static {
        price(0.1, "cobblestone", "dirt", "gravel", "sand", "red_sand", "netherrack", "cobbled_deepslate", "stone", "andesite", "diorite", "granite", "tuff", "deepslate", "cobweb", "flint",
                "oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log", "oak_planks", "spruce_planks", "birch_planks", "dripstone_block",
                "pointed_dripstone", "calcite", "basalt", "blackstone", "soul_sand", "soul_soil", "clay", "sandstone", "red_sandstone", "terracotta", "kelp", "seagrass", "vine", "moss_block", "snowball");
        price(0.02, "stick", "wheat_seeds", "beetroot_seeds", "melon_seeds", "pumpkin_seeds", "bone_meal", "paper", "oak_sapling", "spruce_sapling", "birch_sapling");
        price(0.25, "rotten_flesh", "arrow", "feather", "bowl", "poisonous_potato", "spider_eye", "egg", "wheat", "carrot", "potato", "beetroot", "apple", "sweet_berries", "glow_berries",
                "cactus", "sugar_cane", "bamboo", "lily_pad", "fern", "dead_bush");
        price(0.3, "bone", "string", "ink_sac", "leather", "tropical_fish", "cod", "salmon", "pufferfish", "melon_slice", "pumpkin", "dried_kelp");
        price(0.3, "coal", "charcoal", "redstone", "glowstone_dust", "lapis_lazuli", "copper_ingot", "raw_copper", "raw_iron", "gunpowder", "iron_nugget", "glow_ink_sac", "honeycomb",
                "sugar", "cooked_cod", "cooked_salmon", "cooked_chicken", "cooked_mutton", "cooked_porkchop", "baked_potato", "mushroom_stew");
        price(0.5, "bread", "cookie", "slime_ball", "prismarine_shard", "quartz", "amethyst_shard", "rabbit_hide", "rabbit_foot", "cooked_beef", "cooked_rabbit", "pumpkin_pie", "honey_bottle", "magma_cream", "bucket");
        price(0.8, "prismarine_crystals", "gold_nugget", "raw_gold", "clay_ball", "snow_block", "ice", "packed_ice", "blue_ice", "obsidian", "crying_obsidian");
        price(1.0, "iron_ingot", "dried_kelp_block", "hay_block", "phantom_membrane", "bundle");
        price(2.0, "gold_ingot", "ender_pearl", "blaze_rod", "scute", "experience_bottle", "glistering_melon_slice", "golden_carrot", "rabbit_stew", "suspicious_stew");
        price(3.0, "ghast_tear", "turtle_helmet", "name_tag", "compass", "clock", "spyglass", "saddle", "echo_shard", "sculk_catalyst", "nether_wart");
        price(5.0, "emerald", "golden_apple", "lead", "shulker_shell", "nautilus_shell", "disc_fragment_5", "dragon_breath", "iron_horse_armor", "gold_horse_armor", "recovery_compass");
        price(9.0, "diamond_horse_armor", "enchanted_book");
        price(10.0, "diamond", "music_disc_13", "music_disc_cat", "music_disc_blocks", "music_disc_chirp", "music_disc_far", "music_disc_mall", "music_disc_mellohi", "music_disc_stal",
                "music_disc_strad", "music_disc_ward", "music_disc_11", "music_disc_wait", "music_disc_otherside", "music_disc_5", "music_disc_pigstep", "music_disc_relic");
        price(15.0, "netherite_scrap", "trident", "wither_skeleton_skull", "skeleton_skull", "zombie_head", "creeper_head", "piglin_head", "player_head");
        price(40.0, "ancient_debris", "totem_of_undying", "heart_of_the_sea", "enchanted_golden_apple", "elytra", "nether_star", "beacon");
        price(120.0, "netherite_ingot", "dragon_egg");
        // blocks made of nine: nine times the price of what they are made of
        BASE.put("minecraft:iron_block", 9.0);
        BASE.put("minecraft:gold_block", 18.0);
        BASE.put("minecraft:diamond_block", 90.0);
        BASE.put("minecraft:emerald_block", 45.0);
        BASE.put("minecraft:coal_block", 2.7);
        BASE.put("minecraft:copper_block", 2.7);
        BASE.put("minecraft:lapis_block", 2.7);
        BASE.put("minecraft:redstone_block", 2.7);
        BASE.put("minecraft:netherite_block", 1080.0);
    }

    /** Things that must never be sold: the camp's own items and the storage mods' progress items. */
    private static boolean unsellable(ItemStack s) {
        Item i = s.getItem();
        String ns = BuiltInRegistries.ITEM.getKey(i).getNamespace();
        if (ns.equals("deutschquest") || ns.equals("toms_storage") || ns.equals("sophisticatedstorage") || ns.equals("sophisticatedcore") || ns.equals("sophisticatedbackpacks")
                || ns.equals("waystones")) {
            return true;
        }
        if (i == Items.BARRIER || i == Items.AIR || i == Items.COMMAND_BLOCK || i == Items.DEBUG_STICK || i == Items.STRUCTURE_BLOCK || i == Items.JIGSAW || i == Items.BEDROCK
                || i == Items.KNOWLEDGE_BOOK || i == Items.LIGHT) {
            return true;
        }
        CompoundTag t = s.getTag();
        if (t != null) {
            if (t.getBoolean("dq_compass") || t.getBoolean("dq_lock") || hasContents(t)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasContents(CompoundTag t) {
        for (String k : t.getAllKeys()) {
            Tag v = t.get(k);
            if ((k.equals("Items") || k.equals("contents") || k.equals("Inventory") || k.equals("storageWrapper")) && v != null && !v.toString().equals("[]") && !v.toString().equals("{}")) {
                return true;
            }
            if (v instanceof CompoundTag c && hasContents(c)) {
                return true;
            }
        }
        return false;
    }

    /** The price of one of this item in Münzen (0 if it cannot be sold). */
    public static double worth(ItemStack s) {
        if (s.isEmpty() || unsellable(s)) {
            return 0;
        }
        Item i = s.getItem();
        String id = BuiltInRegistries.ITEM.getKey(i).toString();
        double v;
        Double base = BASE.get(id);
        if (base != null) {
            v = base;
        } else if (i instanceof ArmorItem a) {
            v = (a.getDefense() * 2.0 + a.getToughness() * 6.0 + (a.getMaterial().getKnockbackResistance() > 0 ? 8 : 0)) * 1.2;
            if (a.getMaterial() == net.minecraft.world.item.ArmorMaterials.LEATHER) {
                v = Math.max(0.5, v * 0.5);
            }
            v *= wear(s);
        } else if (i instanceof TieredItem t) {
            v = tierValue(t.getTier()) * toolFactor(i) * wear(s);
        } else if (s.isDamageableItem()) {
            v = (0.5 + s.getMaxDamage() / 120.0) * wear(s);
        } else if (i.isEdible()) {
            var f = i.getFoodProperties(s, null);
            v = f == null ? 0.2 : 0.1 + f.getNutrition() * 0.1;
        } else if (i instanceof net.minecraft.world.item.BlockItem) {
            v = 0.1;
        } else {
            v = switch (s.getRarity()) {
                case COMMON -> s.getMaxStackSize() >= 16 ? 0.15 : 0.6;
                case UNCOMMON -> 3;
                case RARE -> 8;
                case EPIC -> 25;
            };
        }
        // enchantments are worth something on their own
        double extra = 0;
        if (s.getItem() instanceof EnchantedBookItem) {
            for (var e : EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s)).entrySet()) {
                extra += enchantValue(e.getKey(), e.getValue());
            }
            v = 0;
        } else if (s.isEnchanted()) {
            for (var e : EnchantmentHelper.getEnchantments(s).entrySet()) {
                extra += enchantValue(e.getKey(), e.getValue());
            }
        }
        if (i == Items.POTION || i == Items.SPLASH_POTION || i == Items.LINGERING_POTION) {
            var p = PotionUtils.getPotion(s);
            v = p == Potions.EMPTY || p == Potions.WATER || p == Potions.AWKWARD || p == Potions.MUNDANE || p == Potions.THICK ? 0.2 : 2.5;
        }
        double total = v + extra;
        return total < 0.01 ? 0 : total;
    }

    private static double enchantValue(Enchantment e, int level) {
        if (e.isCurse()) {
            return 0;
        }
        double w = switch (e.getRarity()) {
            case COMMON -> 2;
            case UNCOMMON -> 4;
            case RARE -> 7;
            case VERY_RARE -> 12;
        };
        return w * level * (e.isTreasureOnly() ? 2 : 1);
    }

    private static double wear(ItemStack s) {
        if (!s.isDamageableItem() || s.getMaxDamage() <= 0) {
            return 1;
        }
        double left = 1 - s.getDamageValue() / (double) s.getMaxDamage();
        return Math.max(0.3, left);
    }

    private static double tierValue(Tier t) {
        if (t == Tiers.WOOD) {
            return 0.5;
        }
        if (t == Tiers.GOLD) {
            return 6;
        }
        if (t == Tiers.STONE) {
            return 1;
        }
        if (t == Tiers.IRON) {
            return 4;
        }
        if (t == Tiers.DIAMOND) {
            return 30;
        }
        if (t == Tiers.NETHERITE) {
            return 150;
        }
        return Math.max(1, t.getLevel() * 8 + t.getUses() / 100.0);
    }

    private static double toolFactor(Item i) {
        if (i instanceof net.minecraft.world.item.SwordItem) {
            return 1.4;
        }
        if (i instanceof net.minecraft.world.item.PickaxeItem || i instanceof net.minecraft.world.item.AxeItem) {
            return 1.6;
        }
        if (i instanceof net.minecraft.world.item.HoeItem) {
            return 0.8;
        }
        return 1.0; // shovels and the rest
    }

    // ------------------------------------------------------------------ groups of items to sell

    record Group(String key, ItemStack sample, int count, int total, double each) {}

    private static String keyOf(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()) + (s.hasTag() ? s.getTag().toString() : "");
    }

    /** The sellable items of a list of stacks, grouped by item (and tag), the most valuable first. */
    static List<Group> groups(List<ItemStack> stacks) {
        Map<String, ItemStack> sample = new LinkedHashMap<>();
        Map<String, Integer> count = new LinkedHashMap<>();
        for (ItemStack s : stacks) {
            if (s.isEmpty() || worth(s) <= 0) {
                continue;
            }
            String k = keyOf(s);
            sample.putIfAbsent(k, s);
            count.merge(k, s.getCount(), Integer::sum);
        }
        List<Group> out = new ArrayList<>();
        for (var e : sample.entrySet()) {
            double each = worth(e.getValue());
            int n = count.get(e.getKey());
            int total = (int) Math.floor(each * n + 1e-9);
            if (total >= 1) {
                out.add(new Group(e.getKey(), e.getValue(), n, total, each));
            }
        }
        out.sort((a, b) -> Integer.compare(b.total(), a.total()));
        return out;
    }

    private static List<ItemStack> inventoryStacks(ServerPlayer p) {
        return new ArrayList<>(p.getInventory().items);
    }

    private static List<ItemStack> stashStacks(RogueData.Rec r) {
        List<ItemStack> out = new ArrayList<>();
        for (Tag t : r.stash) {
            out.add(ItemStack.of((CompoundTag) t));
        }
        return out;
    }

    /** Takes everything of this group out of the inventory or the stash; returns how many items went. */
    private static int take(ServerPlayer p, RogueData.Rec r, boolean stash, String key) {
        int n = 0;
        if (!stash) {
            for (int i = 0; i < p.getInventory().items.size(); i++) {
                ItemStack s = p.getInventory().items.get(i);
                if (!s.isEmpty() && keyOf(s).equals(key)) {
                    n += s.getCount();
                    p.getInventory().items.set(i, ItemStack.EMPTY);
                }
            }
            p.inventoryMenu.broadcastChanges();
        } else {
            ListTag out = new ListTag();
            for (Tag t : r.stash) {
                CompoundTag c = (CompoundTag) t;
                ItemStack s = ItemStack.of(c);
                if (keyOf(s).equals(key)) {
                    n += s.getCount();
                } else {
                    out.add(c);
                }
            }
            r.stash = out;
        }
        return n;
    }

    // ------------------------------------------------------------------ menus

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int invValue = groups(inventoryStacks(p)).stream().mapToInt(Group::total).sum();
        int stashValue = groups(stashStacks(r)).stream().mapToInt(Group::total).sum();
        Panel pn = Panel.of(Component.literal("Händler"))
                .sub(Component.literal("Münzen: " + r.coins).withStyle(ChatFormatting.GOLD))
                .text(Ui.white("„Was du nicht brauchst, nehme ich dir ab. Was dir fehlt, verkaufe ich dir.“"))
                .text(Ui.gray("Nicht gekauft werden gefüllte Behälter, die Geräte der Lagerhalle und alles, was das Lager selbst braucht."))
                .card(Ui.icon(Items.CHEST), Ui.white("Aus dem Rucksack verkaufen"), Component.literal(invValue > 0 ? "≈ " + invValue + " Münzen" : "nichts").withStyle(invValue > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY),
                        invValue > 0, Ui.gray("Alles, was du bei dir trägst und nicht anhast."))
                .card(Ui.icon(Items.BARREL), Ui.white("Aus dem Lager verkaufen"), Component.literal(stashValue > 0 ? "≈ " + stashValue + " Münzen" : "nichts").withStyle(stashValue > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY),
                        stashValue > 0, Ui.gray("Beute und Reste aus deinem sicheren Lager."))
                .card(Ui.icon(Items.EMERALD), Ui.white("Einkaufen"), Component.literal("Vorräte").withStyle(ChatFormatting.AQUA), Ui.gray("Essen, Pfeile, Fackeln, Barren. Die Ware kommt ins Lager."))
                .button("Schließen", 0).build();
        Net.panel(p, pn, i -> {
            switch (i) {
                case 0 -> sellMenu(p, d, false);
                case 1 -> sellMenu(p, d, true);
                case 2 -> buyMenu(p, d);
                default -> { }
            }
        });
    }

    private static void sellMenu(ServerPlayer p, RogueData d, boolean stash) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Group> gs = groups(stash ? stashStacks(r) : inventoryStacks(p));
        if (gs.size() > 60) {
            gs = gs.subList(0, 60);
        }
        final List<Group> list = gs;
        int sum = list.stream().mapToInt(Group::total).sum();
        Panel.Builder b = Panel.of(Component.literal(stash ? "Aus dem Lager verkaufen" : "Aus dem Rucksack verkaufen"))
                .sub(Component.literal("Münzen: " + r.coins).withStyle(ChatFormatting.GOLD));
        if (list.isEmpty()) {
            b.text(Ui.gray("Hier gibt es nichts, was ich dir abkaufen würde."));
        } else {
            b.text(Ui.gray("Wähle, was weg soll. Es wird alles dieser Sorte verkauft. Ausrüstung und Werkzeuge zählen mit: Wähle mit Bedacht."));
        }
        for (Group g : list) {
            ItemStack show = g.sample().copy();
            show.setCount(1);
            b.card(show, Component.literal(g.count() + " × ").append(g.sample().getHoverName()).withStyle(ChatFormatting.WHITE),
                    Component.literal("+" + g.total() + " Münzen").withStyle(ChatFormatting.GOLD), Ui.gray(fmt(g.each()) + " pro Stück"));
        }
        if (!list.isEmpty()) {
            b.button("Alles hier verkaufen (" + sum + ")", 2);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < list.size()) {
                Group g = list.get(i);
                int n = take(p, r, stash, g.key());
                int got = (int) Math.floor(g.each() * n + 1e-9);
                r.coins += got;
                d.setDirty();
                dev.deutschquest.Msg.actionbarAlways(p, Component.literal("+" + got + " Münzen").withStyle(ChatFormatting.GOLD));
                sellMenu(p, d, stash);
            } else if (i == list.size() && !list.isEmpty()) {
                int got = 0;
                for (Group g : list) {
                    int n = take(p, r, stash, g.key());
                    got += (int) Math.floor(g.each() * n + 1e-9);
                }
                r.coins += got;
                d.setDirty();
                final int total = got;
                Ui.result(p, Component.literal("Verkauft").withStyle(ChatFormatting.GREEN), List.of(Ui.white("Der Händler zahlt dir " + total + " Münzen.")), () -> open(p, d));
            } else if (i >= 0) {
                open(p, d);
            }
        });
    }

    private static String fmt(double v) {
        return v >= 1 ? String.format(java.util.Locale.ROOT, "%.1f", v).replace(".0", "").replace('.', ',') + " Münzen" : String.format(java.util.Locale.ROOT, "%.2f", v).replace('.', ',') + " Münzen";
    }

    // ------------------------------------------------------------------ buying

    private record Ware(java.util.function.Supplier<ItemStack> item, int price, int minTier) {}

    private static final List<Ware> STOCK = List.of(
            new Ware(() -> new ItemStack(Items.BREAD, 8), 6, 1),
            new Ware(() -> new ItemStack(Items.COOKED_BEEF, 6), 14, 1),
            new Ware(() -> new ItemStack(Items.ARROW, 16), 10, 1),
            new Ware(() -> new ItemStack(Items.TORCH, 16), 4, 1),
            new Ware(() -> new ItemStack(Items.IRON_INGOT, 4), 24, 1),
            new Ware(() -> new ItemStack(Items.GOLD_INGOT, 2), 24, 2),
            new Ware(() -> new ItemStack(Items.GOLDEN_APPLE), 60, 2),
            new Ware(() -> PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.HEALING), 45, 2),
            new Ware(() -> new ItemStack(Items.ENDER_PEARL), 40, 3),
            new Ware(() -> new ItemStack(Items.DIAMOND), 150, 3),
            new Ware(() -> new ItemStack(Items.EMERALD, 2), 60, 3),
            new Ware(() -> new ItemStack(Items.NETHERITE_SCRAP), 400, 4));

    private static void buyMenu(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Ware> wares = new ArrayList<>();
        for (Ware w : STOCK) {
            if (w.minTier() <= d.tier) {
                wares.add(w);
            }
        }
        Panel.Builder b = Panel.of(Component.literal("Einkaufen")).sub(Component.literal("Münzen: " + r.coins).withStyle(ChatFormatting.GOLD))
                .text(Ui.gray("Gekauftes kommt in dein Lager. Mit dem Ausbau führt der Händler mehr."));
        for (Ware w : wares) {
            ItemStack s = w.item().get();
            boolean ok = Settings.testMode || r.coins >= w.price();
            b.card(s, Component.literal(s.getCount() + " × ").append(s.getHoverName()).withStyle(ChatFormatting.WHITE),
                    Component.literal(Settings.testMode ? "gratis" : w.price() + " Münzen").withStyle(ok ? ChatFormatting.GOLD : ChatFormatting.RED), ok);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < wares.size()) {
                Ware w = wares.get(i);
                if (!Settings.testMode && r.coins < w.price()) {
                    buyMenu(p, d);
                    return;
                }
                ItemStack s = w.item().get();
                if (!Settings.testMode) {
                    r.coins -= w.price();
                }
                ItemStack left = Loadout.addToStash(r, d.tier, s);
                if (!left.isEmpty() && !p.getInventory().add(left)) {
                    p.drop(left, false);
                }
                d.setDirty();
                dev.deutschquest.Msg.actionbarAlways(p, Component.literal("Gekauft: " + s.getCount() + " × ").append(s.getHoverName()).withStyle(ChatFormatting.GREEN));
                buyMenu(p, d);
            } else if (i >= 0) {
                open(p, d);
            }
        });
    }
}
