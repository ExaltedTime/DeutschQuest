package dev.deutschquest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import dev.deutschquest.Answers.Verdict;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;

/**
 * Before the trade window opens, the merchant puts you in a real situation (a haggling or shop scenario). A good answer gives a
 * temporary Hero-of-the-Village discount, a good-enough one a small discount, a wrong one normal prices.
 */
public final class Trading {
    private static final Random RNG = new Random();
    private static final long RECENT_MS = 10 * 60_000L;
    /** player + merchant -> when they last haggled (so re-opening the window does not ask again). */
    private static final Map<String, Long> LAST = new HashMap<>();

    private Trading() {}

    /** Returns FAIL if the use was swallowed by a question, or null to let the trade window open normally. */
    public static InteractionResult onUse(ServerPlayer p, Entity entity) {
        if (!Settings.tradeQuestions || !(entity instanceof AbstractVillager merchant) || p.isCreative() || p.isSpectator() || p.isShiftKeyDown()) {
            return null;
        }
        if (entity instanceof Villager v && (v.getVillagerData().getProfession().name().equals("none")
                || v.getVillagerData().getProfession().name().equals("nitwit") || v.isBaby())) {
            return null;
        }
        if (!(entity instanceof Villager) && !(entity instanceof WanderingTrader)) {
            return null;
        }
        PlayerData d = DeutschQuest.data(p);
        if (Quiz.hasPending(p.getUUID())) {
            return InteractionResult.FAIL; // the client sends two interact packets per click; the second must not open the window
        }
        if (d.ghost || d.phase == 1 || Minigames.active(p.getUUID())) {
            return null;
        }
        String key = p.getUUID() + "/" + entity.getUUID();
        long now = System.currentTimeMillis();
        Long last = LAST.get(key);
        if (last != null && now - last < RECENT_MS) {
            return null;
        }
        List<dev.deutschquest.Item> pool = Catalog.all().stream()
                .filter(i -> i instanceof GrammarItem g && g.topic().equals("szenario") && g.hasOptions() && Levels.inRange(d, i))
                .collect(Collectors.toList());
        if (pool.isEmpty()) {
            return null;
        }
        dev.deutschquest.Item pick = pool.get(RNG.nextInt(pool.size()));
        Component intro = Msg.bi("Du feilschst mit " + entity.getName().getString() + ". Gute Antwort = Rabatt.",
                "You haggle with " + entity.getName().getString() + ". A good answer = a discount.", ChatFormatting.GOLD);
        boolean asked = Quiz.ask(p, pick, false, intro, v -> {
            LAST.put(key, System.currentTimeMillis());
            if (!entity.isAlive()) {
                return;
            }
            if (v == Verdict.CORRECT) {
                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 10 * 60 * 20, 1, false, true, true));
                p.sendSystemMessage(Msg.bi("✔ Gut verhandelt! Zehn Minuten Rabatt.", "Well negotiated! Ten minutes of discount.", ChatFormatting.GREEN));
            } else if (v == Verdict.ALMOST) {
                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 5 * 60 * 20, 0, false, true, true));
                p.sendSystemMessage(Msg.bi("Fast: ein kleiner Rabatt.", "Almost: a small discount.", ChatFormatting.YELLOW));
            } else {
                p.sendSystemMessage(Msg.bi("Der Händler bleibt bei den normalen Preisen.", "The merchant sticks to normal prices.", ChatFormatting.GRAY));
                Punish.onWrong(p, DeutschQuest.data(p), pick.id().startsWith("lore:") ? "Handel" : pick instanceof Word pw ? pw.full() : "Handel");
            }
            merchant.interact(p, InteractionHand.MAIN_HAND);
        });
        return asked ? InteractionResult.FAIL : null;
    }
}
