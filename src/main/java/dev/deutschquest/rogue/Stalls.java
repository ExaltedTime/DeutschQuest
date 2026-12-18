package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import dev.deutschquest.Msg;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/**
 * The specialist stalls of the market (built at the research lectern's "Werkstätten", they need the Händler to live in the camp). Each has its own keeper and a finite
 * list of wares for coins: no reputation, no wages, no daily income.
 */
final class Stalls {
    private Stalls() {}

    static final String TAG = "dq_stall";

    private record Ware(Supplier<ItemStack> item, int price) {}

    static int slotOf(String stall) {
        return stall.equals(Facilities.STALL_GEAR) ? 1 : 2;
    }

    static String name(String stall) {
        return stall.equals(Facilities.STALL_GEAR) ? "Ausrüster" : "Raritätenhändler";
    }

    private static List<Ware> wares(String stall) {
        if (stall.equals(Facilities.STALL_GEAR)) {
            return List.of(new Ware(() -> new ItemStack(Items.SHIELD), 70), new Ware(() -> new ItemStack(Items.CROSSBOW), 80), new Ware(() -> new ItemStack(Items.IRON_HELMET), 90),
                    new Ware(() -> new ItemStack(Items.IRON_CHESTPLATE), 150), new Ware(() -> new ItemStack(Items.IRON_LEGGINGS), 130), new Ware(() -> new ItemStack(Items.IRON_BOOTS), 80),
                    new Ware(() -> new ItemStack(Items.ARROW, 32), 18), new Ware(() -> new ItemStack(Items.IRON_SWORD), 60));
        }
        return List.of(new Ware(() -> new ItemStack(Items.ENDER_PEARL, 2), 70), new Ware(() -> new ItemStack(Items.DIAMOND), 150), new Ware(() -> new ItemStack(Items.BLAZE_ROD), 80),
                new Ware(() -> new ItemStack(Items.NETHER_WART, 8), 40), new Ware(() -> new ItemStack(Items.OBSIDIAN, 4), 60), new Ware(() -> new ItemStack(Items.EXPERIENCE_BOTTLE, 4), 90));
    }

    /** Keeps one keeper at every built stall (called now and then while someone is in the camp). */
    static void keep(MinecraftServer server) {
        ServerLevel camp = Camp.level(server);
        if (camp == null || camp.players().isEmpty()) {
            return;
        }
        RogueData d = RogueData.get(server);
        for (String stall : List.of(Facilities.STALL_GEAR, Facilities.STALL_RARE)) {
            if (d.campaign.level(stall) < 1) {
                continue;
            }
            BlockPos at = Market.keeperAt(slotOf(stall));
            if (!camp.isLoaded(at)) {
                continue;
            }
            List<Villager> there = camp.getEntitiesOfClass(Villager.class, new AABB(at).inflate(3), e -> e.getTags().contains(TAG) && e.getTags().contains(TAG + ":" + stall));
            for (int i = 1; i < there.size(); i++) {
                there.get(i).discard();
            }
            if (!there.isEmpty()) {
                continue;
            }
            Villager v = EntityType.VILLAGER.create(camp);
            if (v == null) {
                continue;
            }
            v.setVillagerData(v.getVillagerData().setProfession(stall.equals(Facilities.STALL_GEAR) ? VillagerProfession.ARMORER : VillagerProfession.LIBRARIAN));
            v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90f, 0f);
            v.setYHeadRot(90f);
            v.setNoAi(true);
            v.setInvulnerable(true);
            v.setPersistenceRequired();
            v.setCustomName(Component.literal(name(stall)).withStyle(ChatFormatting.GOLD));
            v.setCustomNameVisible(true);
            v.addTag(TAG);
            v.addTag(TAG + ":" + stall);
            camp.addFreshEntity(v);
        }
    }

    static void open(ServerPlayer p, RogueData d, String stall) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Ware> wares = new ArrayList<>(wares(stall));
        Panel.Builder b = Panel.of(Component.literal(name(stall))).sub(Component.literal("Münzen: " + r.coins).withStyle(ChatFormatting.GOLD))
                .text(Ui.gray("Gekauftes kommt in die Lagerhalle."));
        for (Ware w : wares) {
            ItemStack s = w.item().get();
            boolean afford = r.coins >= w.price();
            b.card(s, Component.literal(s.getCount() + " × ").append(s.getHoverName()).withStyle(ChatFormatting.WHITE), Component.literal(w.price() + " Münzen").withStyle(afford ? ChatFormatting.GOLD : ChatFormatting.RED), afford || TestMode.on());
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < wares.size()) {
                Ware w = wares.get(i);
                if (TestMode.on() || r.coins >= w.price()) {
                    if (!TestMode.on()) {
                        r.coins -= w.price();
                    }
                    ItemStack s = w.item().get();
                    Stash.give(p, Stash.add(p.server, s));
                    d.setDirty();
                    Msg.actionbarAlways(p, Component.literal("Gekauft: " + s.getCount() + " × ").append(s.getHoverName()).withStyle(ChatFormatting.GREEN));
                }
                open(p, d, stall);
            }
        });
    }
}
