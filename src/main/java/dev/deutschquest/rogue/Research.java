package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Research without a language test: an enchantment that was brought home from an expedition is researched at the research table with a sample (an enchanted item or
 * book that carries it), experience levels, time, and for the rarer ones materials from the hall. One project at a time. The rules are pure arithmetic ({@link #cost}).
 */
public final class Research {
    private Research() {}

    /** One material of a project. */
    public record Need(Item item, int n) {}

    /** What a project costs: experience levels, time in game ticks, materials. */
    public record Cost(int levels, int ticks, List<Need> needs) {}

    public enum Tier { COMMON, UNCOMMON, RARE, VERY_RARE }

    /** The cost of researching an enchantment of this rarity (a treasure enchantment costs more, a curse is cheap and quick). Pure, for tests. */
    public static Cost cost(Tier rarity, int maxLevel, boolean treasure, boolean curse) {
        if (curse) {
            return new Cost(1, 600, List.of());
        }
        int levels = switch (rarity) {
            case COMMON -> 2;
            case UNCOMMON -> 3;
            case RARE -> 5;
            case VERY_RARE -> 8;
        } + Math.max(0, Math.min(maxLevel, 5) - 1) + (treasure ? 2 : 0);
        int ticks = switch (rarity) {
            case COMMON -> 1200;
            case UNCOMMON -> 2400;
            case RARE -> 6000;
            case VERY_RARE -> 12000;
        };
        if (treasure) {
            ticks = ticks * 3 / 2;
        }
        List<Need> needs = new ArrayList<>();
        if (rarity == Tier.RARE || rarity == Tier.VERY_RARE) {
            needs.add(new Need(Items.LAPIS_LAZULI, rarity == Tier.RARE ? 8 : 16));
            needs.add(new Need(Items.DIAMOND, rarity == Tier.RARE ? 1 : 3));
        }
        if (rarity == Tier.VERY_RARE || treasure) {
            needs.add(new Need(Items.ENDER_PEARL, rarity == Tier.VERY_RARE && treasure ? 3 : rarity == Tier.VERY_RARE ? 2 : 1));
        }
        return new Cost(levels, ticks, List.copyOf(needs));
    }

    /** The cost of a registered enchantment (an unknown one is treated as a common one). */
    public static Cost cost(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Enchantment e = rl == null ? null : BuiltInRegistries.ENCHANTMENT.get(rl);
        if (e == null) {
            return cost(Tier.COMMON, 1, false, false);
        }
        Tier t = switch (e.getRarity()) {
            case COMMON -> Tier.COMMON;
            case UNCOMMON -> Tier.UNCOMMON;
            case RARE -> Tier.RARE;
            case VERY_RARE -> Tier.VERY_RARE;
        };
        return cost(t, e.getMaxLevel(), e.isTreasureOnly(), e.isCurse());
    }

    // ------------------------------------------------------------------ samples

    /** True if the stack carries the enchantment (on the item or as a book). */
    static boolean carries(ItemStack s, String id) {
        if (s.isEmpty()) {
            return false;
        }
        Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(s);
        if (m.isEmpty() && s.is(Items.ENCHANTED_BOOK)) {
            m = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s));
        }
        for (Enchantment e : m.keySet()) {
            ResourceLocation k = BuiltInRegistries.ENCHANTMENT.getKey(e);
            if (k != null && k.toString().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Where a sample of the enchantment is, as a German phrase, or null: in the player's pockets or in the hall's barrels. */
    static String sampleAt(ServerPlayer p, String id) {
        for (List<ItemStack> part : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : part) {
                if (carries(s, id)) {
                    return "bei dir";
                }
            }
        }
        for (ItemStack s : Stash.contents(p.server)) {
            if (carries(s, id)) {
                return "in der Lagerhalle";
            }
        }
        return null;
    }

    /** The enchantments of these stacks, noted as brought home (so they can be researched). */
    static void noteBroughtHome(RogueData.Rec r, List<ItemStack> stacks) {
        for (ItemStack s : stacks) {
            Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(s);
            if (m.isEmpty() && s.is(Items.ENCHANTED_BOOK)) {
                m = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s));
            }
            for (Enchantment e : m.keySet()) {
                ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(e);
                if (id != null && !r.known.contains(id.toString())) {
                    r.experienced.putIfAbsent(id.toString(), s.getDescriptionId());
                }
            }
        }
    }

    // ------------------------------------------------------------------ the table

    private static Component glyphs() {
        return Component.literal("xxxxxxxxxx xxx").withStyle(net.minecraft.network.chat.Style.EMPTY.withFont(new ResourceLocation("minecraft", "alt")).withObfuscated(true).withColor(ChatFormatting.DARK_PURPLE));
    }

    static String time(int ticks) {
        int s = Math.max(0, (ticks + 19) / 20);
        return s >= 60 ? (s / 60) + " min" + (s % 60 == 0 ? "" : " " + (s % 60) + " s") : s + " s";
    }

    private static boolean free() {
        return TestMode.on();
    }

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        long now = p.server.overworld().getGameTime();
        List<String> ids = new ArrayList<>(r.experienced.keySet());
        ids.removeAll(r.known);
        boolean active = !r.researching.isEmpty();
        Panel.Builder b = Panel.of(Component.literal("Verzauberungen erforschen")).sub(Ui.aqua(r.known.size() + " erforscht  ·  " + p.experienceLevel + " Erfahrungslevel"));
        b.text(Ui.gray("Bring eine Verzauberung von einer Expedition mit nach Hause und leg eine Probe bereit (ein Gegenstand oder Buch mit dieser Verzauberung, bei dir oder in der Halle). Die Forschung kostet Erfahrung und Zeit, seltene dazu Material aus der Halle. Es läuft immer nur eine."));
        if (active) {
            boolean ready = now >= r.researchReady;
            b.card(Ui.icon(Items.ENCHANTED_BOOK), ready ? Ui.white(Enchants.name(r.researching)) : glyphs(), ready ? Ui.green("fertig") : Ui.yellow("läuft"),
                    ready ? Ui.gray("Die Forschung ist abgeschlossen. Hier abholen.") : Ui.gray("Noch " + time((int) (r.researchReady - now)) + "."));
        }
        int shown = Math.min(40, ids.size());
        for (int i = 0; i < shown; i++) {
            String id = ids.get(i);
            String item = r.experienced.get(id);
            Item it = item == null ? null : itemOfDescription(item);
            Cost c = cost(id);
            boolean sample = sampleAt(p, id) != null;
            b.card(new ItemStack(it == null ? Items.ENCHANTED_BOOK : it), glyphs(), sample ? Ui.green("Probe da") : Ui.yellow("Probe fehlt"),
                    Ui.gray(c.levels() + " Level  ·  " + time(ticks(d, c)) + (c.needs().isEmpty() ? "" : "  ·  Material")),
                    Ui.gray("Gesehen auf: ").copy().append(Component.translatable(item == null ? "item.minecraft.air" : item).withStyle(ChatFormatting.GRAY)));
        }
        if (ids.isEmpty() && !active) {
            b.text(Ui.white("Nichts zu erforschen. Nimm verzauberte Ausrüstung mit auf Expeditionen oder bring Verzaubertes von dort heim."));
        }
        b.button("Zurück", 0);
        final int offset = active ? 1 : 0;
        Net.panel(p, b.build(), i -> {
            if (active && i == 0) {
                if (p.server.overworld().getGameTime() >= r.researchReady) {
                    finish(p, d);
                } else {
                    Ui.result(p, Component.literal("Die Forschung läuft").withStyle(ChatFormatting.YELLOW),
                            List.of(Ui.white("Noch " + time((int) (r.researchReady - p.server.overworld().getGameTime())) + ". Du kannst unterdessen auf Expedition gehen; das Ergebnis wartet hier.")), () -> open(p, d));
                }
            } else if (i - offset >= 0 && i - offset < shown) {
                detail(p, d, ids.get(i - offset));
            } else if (i >= 0) {
                RogueUi.openResearch(p, d);
            }
        });
    }

    private static Item itemOfDescription(String descriptionId) {
        for (Item it : BuiltInRegistries.ITEM) {
            if (descriptionId.equals(it.getDescriptionId())) {
                return it;
            }
        }
        return null;
    }

    static void openDetail(ServerPlayer p, RogueData d, String id) {
        detail(p, d, id);
    }

    /** The time a project really takes in this camp: the library (a workshop) shortens it. */
    static int ticks(RogueData d, Cost c) {
        return Math.max(20, (int) Math.round(c.ticks() * Facilities.researchTimeFactor(d)));
    }

    /** One line for the catalogue: what researching this enchantment costs. */
    static String costLine(String id) {
        Cost c = cost(id);
        StringBuilder sb = new StringBuilder(c.levels() + " Erfahrungslevel, " + time(c.ticks()));
        for (Need n : c.needs()) {
            sb.append(", ").append(n.n()).append(" × ").append(new ItemStack(n.item()).getHoverName().getString());
        }
        return sb.toString();
    }

    private static void detail(ServerPlayer p, RogueData d, String id) {
        RogueData.Rec r = d.of(p.getUUID());
        Cost c = cost(id);
        String at = sampleAt(p, id);
        boolean levels = free() || p.experienceLevel >= c.levels();
        List<String> missing = new ArrayList<>();
        Panel.Builder b = Panel.of(glyphs()).sub(Ui.aqua("Verzauberung erforschen"));
        b.text(at != null ? Ui.green("✔ Probe " + at) : Ui.red("✘ Keine Probe: Du brauchst einen Gegenstand oder ein Buch mit dieser Verzauberung, bei dir oder in der Halle."));
        b.text(levels ? Ui.green("✔ Erfahrung: " + c.levels() + " Level (du hast " + p.experienceLevel + ")") : Ui.red("✘ Erfahrung: " + c.levels() + " Level (du hast " + p.experienceLevel + ")"));
        for (Need n : c.needs()) {
            int have = Stash.count(p.server, n.item());
            boolean ok = free() || have >= n.n();
            b.text(ok ? Ui.green("✔ " + n.n() + " × " + new ItemStack(n.item()).getHoverName().getString() + " aus der Halle (" + have + " da)")
                    : Ui.red("✘ " + n.n() + " × " + new ItemStack(n.item()).getHoverName().getString() + " aus der Halle (" + have + " da)"));
            if (!ok) {
                missing.add(new ItemStack(n.item()).getHoverName().getString());
            }
        }
        b.text(Ui.gray("Dauer: " + (free() ? time(100) + " (Testmodus)" : time(ticks(d, c))) + ". Die Probe bleibt dir; Level und Material werden verbraucht, sobald du beginnst."));
        if (!r.researching.isEmpty()) {
            b.text(Ui.yellow("Es läuft schon eine Forschung. Warte, bis sie fertig ist."));
        }
        b.button("Forschung beginnen", 1).button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0) {
                start(p, d, id);
            } else if (i >= 0) {
                open(p, d);
            }
        });
    }

    /** Checks everything again on the server and starts the project. */
    static void start(ServerPlayer p, RogueData d, String id) {
        RogueData.Rec r = d.of(p.getUUID());
        Cost c = cost(id);
        List<String> why = new ArrayList<>();
        if (!r.researching.isEmpty()) {
            why.add("Es läuft schon eine Forschung.");
        }
        if (!r.experienced.containsKey(id) || r.known.contains(id)) {
            why.add("Diese Verzauberung ist nicht zu erforschen.");
        }
        if (sampleAt(p, id) == null) {
            why.add("Es fehlt die Probe.");
        }
        if (!free() && p.experienceLevel < c.levels()) {
            why.add("Es fehlen " + (c.levels() - p.experienceLevel) + " Erfahrungslevel.");
        }
        if (!free()) {
            for (Need n : c.needs()) {
                int have = Stash.count(p.server, n.item());
                if (have < n.n()) {
                    why.add("Es fehlen " + (n.n() - have) + " × " + new ItemStack(n.item()).getHoverName().getString() + " in der Halle.");
                }
            }
        }
        if (!why.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            why.forEach(w -> lines.add(Ui.white(w)));
            Ui.result(p, Component.literal("Noch nicht möglich").withStyle(ChatFormatting.YELLOW), lines, () -> detail(p, d, id));
            return;
        }
        if (!free()) {
            p.giveExperienceLevels(-c.levels());
            for (Need n : c.needs()) {
                Stash.take(p.server, n.item(), n.n());
            }
        }
        r.researching = id;
        r.researchReady = p.server.overworld().getGameTime() + (free() ? 100 : ticks(d, c));
        d.setDirty();
        notified.remove(p.getUUID());
        Ui.result(p, Component.literal("Forschung begonnen").withStyle(ChatFormatting.GREEN),
                List.of(Ui.white("Das Ergebnis liegt in " + time(free() ? 100 : ticks(d, c)) + " bereit. Du kannst unterdessen auf Expedition gehen.")), () -> open(p, d));
    }

    /** The project is done: the enchantment is known from now on, with its true description. */
    static void finish(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        String id = r.researching;
        if (id.isEmpty() || p.server.overworld().getGameTime() < r.researchReady) {
            open(p, d);
            return;
        }
        r.known.add(id);
        r.experienced.remove(id);
        r.researching = "";
        r.researchReady = 0;
        d.setDirty();
        Enchants.sync(p, d);
        Enchants.Info info = Enchants.info(id);
        List<Component> lines = new ArrayList<>();
        lines.add(Ui.white(info != null ? info.description() : "Für diese Verzauberung ist noch keine Beschreibung hinterlegt."));
        Ui.result(p, Component.literal("Erforscht: " + Enchants.name(id)).withStyle(ChatFormatting.GREEN), lines, () -> open(p, d));
    }

    private static final Set<UUID> notified = new HashSet<>();

    /** Now and then: tells a player in the camp that a project is done (once). */
    static void tick(MinecraftServer server) {
        RogueData d = RogueData.get(server);
        long now = server.overworld().getGameTime();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            RogueData.Rec r = d.players.get(p.getUUID());
            if (r == null || r.researching.isEmpty() || now < r.researchReady || notified.contains(p.getUUID()) || !Camp.inCamp(p.level())) {
                continue;
            }
            notified.add(p.getUUID());
            p.sendSystemMessage(Component.literal("Die Forschung ist abgeschlossen: Am Forschungstisch wartet das Ergebnis.").withStyle(ChatFormatting.GREEN));
        }
    }

    // ------------------------------------------------------------------ dossiers for experience instead of a question

    /** What a step of intel costs in experience levels when no German question is asked: 2, then 3, 4 ... */
    public static int intelLevels(int step) {
        return 2 + Math.max(0, step);
    }

    /** Asks the player to pay experience levels for a step of intel; {@code onPaid} runs once they did. */
    static void buyIntel(ServerPlayer p, String title, int levels, Runnable onPaid, Runnable back) {
        Panel.Builder b = Panel.of(Component.literal(title)).sub(Ui.aqua("Aufklärung"))
                .text(Ui.white("Du wertest die Akte aus und fragst dich durch. Das kostet " + levels + " Erfahrungslevel" + (free() ? " (im Testmodus nichts)" : "") + ". Du hast " + p.experienceLevel + "."))
                .text(Ui.gray("Es ändert nichts am Kampf, nur was du vorher weißt."));
        b.button("Auswerten", 1).button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i != 0) {
                back.run();
                return;
            }
            if (!(free() || p.experienceLevel >= levels)) {
                Ui.result(p, Component.literal("Zu wenig Erfahrung").withStyle(ChatFormatting.YELLOW), List.of(Ui.white("Dir fehlen " + (levels - p.experienceLevel) + " Erfahrungslevel.")), back);
                return;
            }
            if (!free()) {
                p.giveExperienceLevels(-levels);
            }
            onPaid.run();
        });
    }
}
