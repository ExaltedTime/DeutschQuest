package dev.deutschquest.compat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import dev.deutschquest.Answers.Verdict;
import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Minigames;
import dev.deutschquest.Msg;
import dev.deutschquest.PlayerData;
import dev.deutschquest.Quiz;
import dev.deutschquest.Settings;
import dev.deutschquest.Word;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.api.WaystoneActivatedEvent;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Waystones: no teleport without a right answer. A right answer makes the trip free (no XP, no cooldown); anything else cancels it.
 * Finding a new waystone asks a short question for a bit of XP.
 */
public final class WaystonesCompat {
    /** Players whose teleport has just been answered: their next event passes through untouched. */
    private static final Set<UUID> PASS = new HashSet<>();

    private WaystonesCompat() {}

    public static void init() {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesCompat::onTeleport);
        Balm.getEvents().onEvent(WaystoneActivatedEvent.class, WaystonesCompat::onActivated);
        DeutschQuest.LOGGER.info("Waystones integration active: teleports are normal in the camp (no questions), blocked on expeditions");
    }

    /** Test hook (-Ddq.test=true): runs two teleports with a fake player and logs the XP before and after. */
    public static int test(net.minecraft.server.MinecraftServer server) {
        try {
            return test0(server);
        } catch (Throwable t) {
            DeutschQuest.LOGGER.error("[test] failed", t);
            return 0;
        }
    }

    private static int test0(net.minecraft.server.MinecraftServer server) {
        var ws = WaystonesAPI.getAllWaystones(server).findFirst();
        if (ws.isEmpty()) {
            DeutschQuest.LOGGER.info("[test] no waystone known");
            return 0;
        }
        var level = server.overworld();
        var fp = net.minecraftforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(UUID.nameUUIDFromBytes("dqtest".getBytes()), "DqTest"));
        for (String mode : new String[] {"right", "wrong"}) {
            fp.setPos(0.5, 90, 0.5);
            fp.setExperienceLevels(20);
            int before = fp.experienceLevel;
            var r = WaystonesAPI.tryTeleportToWaystone(fp, ws.get(), net.blay09.mods.waystones.core.WarpMode.WAYSTONE_TO_WAYSTONE, null);
            DeutschQuest.LOGGER.info("[test] {}: asked={} result={}", mode, Quiz.hasPending(fp.getUUID()), r.right().map(e -> e.getTranslationKey()).orElse("ok"));
            if (Quiz.hasPending(fp.getUUID())) {
                Quiz.answer(fp, Quiz.testAnswer(fp.getUUID(), mode.equals("right")));
            }
            DeutschQuest.LOGGER.info("[test] {}: xp levels {} -> {}, position {}", mode, before, fp.experienceLevel, fp.blockPosition());
            Quiz.forget(fp.getUUID());
        }
        return 1;
    }

    private static void onTeleport(WaystoneTeleportEvent.Pre e) {
        if (e.getContext().getEntity() instanceof ServerPlayer rp && dev.deutschquest.rogue.Dims.isRun(rp.level().dimension())) {
            e.setCanceled(true); // no waystone travel on an expedition
            rp.sendSystemMessage(Component.literal("Auf einer Expedition funktionieren Wegpunkte nicht.").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!Settings.waystoneQuestions || !(e.getContext().getEntity() instanceof ServerPlayer p)) {
            return;
        }
        if (PASS.remove(p.getUUID())) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        if (p.isCreative() || p.isSpectator() || Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID())) {
            return; // the normal Waystones rules apply
        }
        if (!(Quiz.randomItem(d, true, null) instanceof Word w)) {
            return;
        }
        IWaystoneTeleportContext ctx = e.getContext();
        int cost = e.getXpCost();
        Component intro = Msg.bi("Wegpunkt! Nur bei einer richtigen Antwort reist du, und zwar kostenlos.",
                "Waystone! Right = you travel, and it is free. Anything else = no trip this time.", ChatFormatting.AQUA);
        boolean asked = Quiz.ask(p, w, false, intro, v -> {
            DeutschQuest.LOGGER.debug("waystone answer {} cost {}", v, cost);
            if (v == Verdict.CORRECT) {
                ctx.setXpCost(0);
                ctx.setCooldown(0);
                WaystonesAPI.forceTeleport(ctx);
                p.sendSystemMessage(Msg.bi("✔ Kostenlos gereist.", "Traveled for free.", ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Msg.bi("✘ Keine Reise ohne richtige Antwort. Wähle den Wegpunkt noch einmal.",
                        "No trip without a right answer. Pick the waystone again.", ChatFormatting.RED));
                if (v == Verdict.WRONG) {
                    dev.deutschquest.Punish.onWrong(p, d, w.full());
                }
            }
        });
        if (asked) {
            e.setCanceled(true); // the teleport continues once the question is answered
        }
    }

    private static void onActivated(WaystoneActivatedEvent e) {
        if (!Settings.waystoneQuestions || !(e.getPlayer() instanceof ServerPlayer p)) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        if (p.isCreative() || p.isSpectator() || Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID())) {
            return;
        }
        if (!(Quiz.randomItem(d, true, null) instanceof Word w)) {
            return;
        }
        Component intro = Msg.bi("Ein neuer Wegpunkt! Eine schnelle Frage dazu.", "A new waystone! A quick question.", ChatFormatting.AQUA);
        Quiz.ask(p, w, false, intro, v -> {
            if (v == Verdict.CORRECT) {
                p.giveExperiencePoints(15);
            }
        });
    }
}
