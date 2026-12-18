package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.campaign.LeadGraph;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the camp asks for before it grows. The second tier is the first real step of the campaign: ordinary materials from the hall, contact with survivors, a
 * successful stand against the raiders and the settlement blueprint (a physical item that is used up). Later tiers still ask for materials only. Nothing here asks for
 * German: Wissen is for research and facilities, not for the camp's tier.
 */
final class Gate {
    private Gate() {}

    /** One requirement as shown to the player: a picture, a title, what the hall holds, what is needed. */
    record Line(ItemStack icon, String title, int have, int need, String note) {
        boolean ok() {
            return have >= need;
        }
    }

    static Item blueprintItem() {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(DeutschQuest.MOD_ID, "blueprint"));
    }

    private static boolean isBlueprint(ItemStack s) {
        return !s.isEmpty() && s.getItem() == blueprintItem() && s.hasTag() && "settlement".equals(s.getTag().getString("dq_plan"));
    }

    static List<Line> lines(MinecraftServer server, RogueData d, int to) {
        List<Line> out = new ArrayList<>();
        if (to == 2) {
            List<ItemStack> hall = Stash.contents(server);
            int iron = 0;
            int logs = 0;
            int planks = 0;
            int stone = 0;
            int plans = 0;
            for (ItemStack s : hall) {
                if (s.is(Items.IRON_INGOT)) {
                    iron += s.getCount();
                }
                if (s.is(ItemTags.LOGS)) {
                    logs += s.getCount();
                }
                if (s.is(ItemTags.PLANKS)) {
                    planks += s.getCount();
                }
                if (s.is(Items.COBBLESTONE) || s.is(Items.STONE_BRICKS)) {
                    stone += s.getCount();
                }
                if (isBlueprint(s)) {
                    plans += s.getCount();
                }
            }
            out.add(new Line(new ItemStack(Items.IRON_INGOT, 32), "32 Eisenbarren", iron, 32, "aus den Fässern der Lagerhalle"));
            // logs or planks: the better of the two shows
            boolean viaLogs = logs * 4 >= planks;
            out.add(new Line(new ItemStack(viaLogs ? Items.OAK_LOG : Items.OAK_PLANKS, 64), viaLogs ? "64 Baumstämme (oder 256 Bretter)" : "256 Bretter (oder 64 Baumstämme)", viaLogs ? logs : planks, viaLogs ? 64 : 256, "beliebige Holzart"));
            out.add(new Line(new ItemStack(Items.COBBLESTONE, 16), "16 Bruchstein oder Steinziegel", stone, 16, ""));
            out.add(new Line(new ItemStack(Items.PLAYER_HEAD), "Kontakt zu Überlebenden", d.campaign.has(LeadGraph.CONTACT) ? 1 : 0, 1, "Rette jemanden oder triff ein Dorf."));
            out.add(new Line(new ItemStack(Items.CROSSBOW), "Plünderer zurückgeschlagen", d.campaign.has(LeadGraph.SECURITY) ? 1 : 0, 1, "Außenposten, Gefängnis oder ein besetztes Dorf."));
            out.add(new Line(new ItemStack(blueprintItem()), "Siedlungsbauplan", plans, 1, "als Gegenstand in der Lagerhalle; er wird beim Ausbau verbraucht"));
            return out;
        }
        if (to == 3) {
            for (Object[] m : new Object[][] {{Items.IRON_INGOT, 48}, {Items.GOLD_INGOT, 24}, {Items.STONE_BRICKS, 32}, {Items.OBSIDIAN, 8}}) {
                Item it = (Item) m[0];
                int n = (Integer) m[1];
                out.add(new Line(new ItemStack(it, Math.min(n, 64)), n + " × " + Component_name(it), Stash.count(server, it), n, "aus den Fässern der Lagerhalle"));
            }
            out.add(new Line(new ItemStack(Items.CRYING_OBSIDIAN), "Nether-Kammer in der Dimensionsstation", d.campaign.has(LeadGraph.NETHER_ROOM) ? 1 : 0, 1, "Baue sie am Lesepult unter Werkstätten."));
            out.add(new Line(new ItemStack(Items.NETHERRACK), "Erste Nether-Expedition", d.campaign.has(LeadGraph.NETHER_EXTRACTION) ? 1 : 0, 1, "Eine Erkundung im Nether, mit Rückkehr."));
            out.add(new Line(new ItemStack(Items.COMPASS), "Vermessungskern", d.campaign.has(LeadGraph.SURVEY) ? 1 : 0, 1, "Aus einer großen Operation; mehrere Wege führen dorthin."));
            out.add(new Line(new ItemStack(Items.CROSSBOW), "Zwei verschiedene große Operationen", Math.min(2, LeadGraph.majors(d.campaign)), 2, "Außenposten, Anwesen, Ausgrabung, Monument, Festung oder Bastion."));
            return out;
        }
        for (RogueUi.Cost c : RogueUi.costs(to)) {
            out.add(new Line(new ItemStack(c.item(), Math.min(c.n(), 64)), c.n() + " × " + Component_name(c.item()), Stash.count(server, c.item()), c.n(), "aus den Fässern der Lagerhalle"));
        }
        return out;
    }

    private static String Component_name(Item item) {
        return new ItemStack(item).getHoverName().getString();
    }

    static boolean can(MinecraftServer server, RogueData d, int to) {
        for (Line l : lines(server, d, to)) {
            if (!l.ok()) {
                return false;
            }
        }
        return true;
    }

    /** Takes the price out of the hall, all or nothing. The caller has checked {@link #can}. */
    static boolean pay(MinecraftServer server, RogueData d, int to) {
        if (!can(server, d, to)) {
            return false;
        }
        if (to == 2) {
            Stash.take(server, Items.IRON_INGOT, 32);
            takeTag(server, true);
            takeStone(server, 16);
            for (ItemStack s : Stash.contents(server)) {
                if (isBlueprint(s)) {
                    Stash.takeSame(server, s, 1);
                    break;
                }
            }
            d.campaign.flags.add("blueprint_used");
            d.setDirty();
            return true;
        }
        if (to == 3) {
            Stash.take(server, Items.IRON_INGOT, 48);
            Stash.take(server, Items.GOLD_INGOT, 24);
            Stash.take(server, Items.STONE_BRICKS, 32);
            Stash.take(server, Items.OBSIDIAN, 8);
            return true;
        }
        for (RogueUi.Cost c : RogueUi.costs(to)) {
            Stash.take(server, c.item(), c.n());
        }
        return true;
    }

    /** Wood: 64 logs, or 256 planks if there are not enough logs. */
    private static void takeTag(MinecraftServer server, boolean prefer) {
        int logs = 0;
        int planks = 0;
        for (ItemStack s : Stash.contents(server)) {
            logs += s.is(ItemTags.LOGS) ? s.getCount() : 0;
            planks += s.is(ItemTags.PLANKS) ? s.getCount() : 0;
        }
        boolean viaLogs = logs * 4 >= planks;
        int left = viaLogs ? 64 : 256;
        for (ItemStack s : Stash.contents(server)) {
            if (left <= 0) {
                break;
            }
            if (viaLogs ? s.is(ItemTags.LOGS) : s.is(ItemTags.PLANKS)) {
                left -= Stash.takeSame(server, s, Math.min(left, s.getCount()));
            }
        }
    }

    private static void takeStone(MinecraftServer server, int n) {
        int left = n;
        for (ItemStack s : Stash.contents(server)) {
            if (left <= 0) {
                break;
            }
            if (s.is(Items.COBBLESTONE) || s.is(Items.STONE_BRICKS)) {
                left -= Stash.takeSame(server, s, Math.min(left, s.getCount()));
            }
        }
    }
}
