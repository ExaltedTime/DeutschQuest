package dev.deutschquest.rogue;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The test mode: free upgrades and purchases, nothing is lost on an expedition, every mission can be chosen, and a few shortcuts (more Wissen and Münzen, any
 * camp tier). It is not a setting: a world is a test world if and only if it was created in creative mode, and that is decided once, when the mod first meets
 * the world. A survival world never has it, and nothing in the game can turn it on there.
 */
public final class TestMode {
    private static final String RECALL = "dq_recall";

    private TestMode() {}

    public static boolean on() {
        return Settings.testMode;
    }

    /**
     * The rule, as a function of what is known: {@code saved} is 0 for "not decided", 1 for a test world and 2 for a world that is not; {@code creative} is whether
     * the world's game mode is creative now; {@code forced} is the developer switch ({@code -Ddq.testworld=on|off}, otherwise null or empty). Returns 1 or 2.
     */
    public static int decide(int saved, boolean creative, String forced) {
        if ("on".equalsIgnoreCase(forced)) {
            return 1;
        }
        if ("off".equalsIgnoreCase(forced)) {
            return 2;
        }
        if (saved == 1 || saved == 2) {
            return saved;
        }
        return creative ? 1 : 2;
    }

    /** Called when the server has started: remembers whether this is a test world and sets the runtime flag. */
    public static void init(MinecraftServer server, RogueData d) {
        String forced = System.getProperty("dq.testworld");
        boolean forcedNow = forced != null && !forced.isBlank();
        int now = decide(d.testWorld, server.getWorldData().getGameType() == GameType.CREATIVE, forced);
        if (d.testWorld == 0 && !forcedNow) {
            d.testWorld = now; // decided for good
            d.setDirty();
            DeutschQuest.LOGGER.info("[rogue] this world was created in {} mode: test mode is {}", now == 1 ? "creative" : "survival or adventure", now == 1 ? "on" : "not available");
        }
        Settings.testMode = now == 1;
        if (forcedNow) {
            DeutschQuest.LOGGER.info("[rogue] test mode forced {} by -Ddq.testworld", Settings.testMode ? "on" : "off");
        }
    }

    // ------------------------------------------------------------------ the way back

    /** The item that takes a test player back to the camp at once (given when an expedition starts in test mode). */
    public static ItemStack recallItem() {
        ItemStack s = new ItemStack(Items.ECHO_SHARD);
        CompoundTag t = s.getOrCreateTag();
        t.putBoolean(RECALL, true);
        s.setHoverName(Component.literal("Rückruf (Testmodus)").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        net.minecraft.nbt.ListTag lore = new net.minecraft.nbt.ListTag();
        lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal("Rechtsklick: sofort zurück ins Lager.").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        s.getOrCreateTagElement("display").put("Lore", lore);
        return s;
    }

    public static boolean isRecall(ItemStack s) {
        return !s.isEmpty() && s.hasTag() && s.getTag().getBoolean(RECALL);
    }

    // ------------------------------------------------------------------ the menu

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        if (!on()) {
            return;
        }
        Panel.Builder b = Panel.of(Component.literal("Testmodus"))
                .sub(Ui.green("Diese Welt wurde im Kreativmodus angelegt"))
                .text(Ui.gray("Zum Ausprobieren, ohne dafür zu arbeiten: Ausbau und Einkäufe zeigen ihre echten Preise, gehen aber auch ohne genug Mittel durch und kosten dann nichts; auf Expeditionen geht nichts verloren, und du kannst jeden Auftrag wählen. In einer Überlebenswelt gibt es das nicht."));
        b.card(Ui.icon(Items.ANVIL), Ui.white("Lagerstufe erhöhen"), Ui.aqua("Stufe " + d.tier + " von " + Camp.MAX_TIER), d.tier < Camp.MAX_TIER,
                        Ui.gray("Baut die nächste Stufe sofort, ohne Kosten. Das geht auch am Lagerfeuer."))
                .card(Ui.icon(Items.EXPERIENCE_BOTTLE), Ui.white("+200 Wissen"), Ui.aqua("jetzt " + r.wissen), Ui.gray("Für Ausbau und Forschung."))
                .card(Ui.icon(Items.GOLD_NUGGET), Ui.white("+500 Münzen"), Component.literal("jetzt " + r.coins).withStyle(ChatFormatting.GOLD), Ui.gray("Beim Händler und im Lagerbuch zum Einkaufen."))
                .card(Ui.icon(Items.FILLED_MAP), Ui.white("Alle Aufträge"), Ui.aqua(Missions.vanillaSites().size() + " Ziele"), Ui.gray("Jedes Ziel von Minecraft, nicht nur die drei, die aushängen."))
                .card(Ui.icon(Items.BRICKS), Ui.white("Lager neu bauen"), Ui.yellow("Vorsicht"), Ui.gray("Reißt den Kern des Lagers ab und baut ihn neu, mit allen Stufen."))
                .card(Ui.icon(Items.JIGSAW), Ui.white("Strukturgalerie"), Ui.aqua("Mods"), Ui.gray("Alle Strukturen und Vorlagen eines Mods in Reihen, mit Namen: zum Aussuchen für das Lager."))
                .button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            switch (i) {
                case 0 -> {
                    if (d.tier < Camp.MAX_TIER) {
                        d.tier++;
                        d.setDirty();
                        Camp.build(Camp.level(p.server), d);
                        Dims.border(Camp.level(p.server), 0, 0, 2 * (Camp.plotRadius(d.tier) + 8));
                        Dims.resend(p);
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
                case 3 -> RogueUi.openAllMissions(p, d);
                case 4 -> {
                    d.campVersion = 0;
                    d.setDirty();
                    Camp.build(Camp.level(p.server), d);
                    open(p, d);
                }
                case 5 -> Gallery.menu(p, d);
                case 6 -> RogueUi.openResearch(p, d);
                default -> { }
            }
        });
    }
}
