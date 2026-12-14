package dev.deutschquest.rogue;

import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

/**
 * Companions: from camp tier 3 the kennel in the camp has wolves, bought for Münzen, that come along on every expedition (one at tier 3, two at tier 4, three at
 * tier 5). They are tame, fight for the player and follow them. A wolf that dies on an expedition is gone (the kennel has one fewer), one that comes back stays.
 * Other companions can follow the same way later.
 */
public final class Companions {
    public static final String TAG = "dq_companion";

    private static final String[] NAMES = {"Fenris", "Luna", "Bruno", "Rex", "Nala", "Greif"};

    private Companions() {}

    /** How many companions the camp can keep at this tier. */
    public static int cap(int tier) {
        return tier >= 5 ? 3 : tier >= 4 ? 2 : tier >= 3 ? 1 : 0;
    }

    /** What the next wolf costs when {@code owned} are already there. */
    public static int price(int owned) {
        return 120 + 100 * owned;
    }

    /** A wolf's health on an expedition: 20 like any tame wolf, four more for every camp tier above 2. */
    public static double health(int tier) {
        return 20 + 4 * Math.max(0, tier - 2);
    }

    // ------------------------------------------------------------------ on the expedition

    /** Brings the player's wolves into the expedition land next to the landing stone. Returns how many. */
    static int bring(ServerPlayer p, ServerLevel arena, Missions.Run st) {
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        int n = Math.min(Math.max(0, r.wolves), cap(d.tier));
        r.wolvesAway = n;
        d.setDirty();
        int[][] around = {{-1, 2}, {1, 2}, {0, -2}};
        for (int i = 0; i < n; i++) {
            Wolf w = EntityType.WOLF.create(arena);
            if (w == null) {
                r.wolvesAway = i;
                return i;
            }
            BlockPos at = st.extract.offset(around[i % around.length][0], 1, around[i % around.length][1]);
            w.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, st.facing, 0f);
            w.tame(p);
            w.setOrderedToSit(false);
            w.setCollarColor(DyeColor.values()[(i * 5 + 1) % 16]);
            w.setCustomName(Component.literal(NAMES[i % NAMES.length]).withStyle(ChatFormatting.GOLD));
            w.addTag(TAG);
            w.setPersistenceRequired();
            var hp = w.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(health(d.tier));
                w.setHealth(w.getMaxHealth());
            }
            arena.addFreshEntity(w);
        }
        return n;
    }

    /** At the end of an expedition: the kennel has the wolves that came home (those that died are gone). Call before the player leaves the land. */
    static void finish(ServerPlayer p, RogueData.Rec r, ServerLevel arena, Missions.End how) {
        if (r.wolvesAway <= 0) {
            return;
        }
        int away = r.wolvesAway;
        r.wolvesAway = 0;
        if (arena == null || how == Missions.End.RECOVER) {
            return; // nothing can be said about them: they stay
        }
        int alive = (int) arena.getEntities(EntityType.WOLF, w -> w.isAlive() && w.getTags().contains(TAG) && p.getUUID().equals(w.getOwnerUUID())).size();
        alive = Math.min(alive, away);
        int lost = away - alive;
        r.wolves = Math.max(0, r.wolves - lost);
        if (lost > 0) {
            p.sendSystemMessage(Component.literal(lost == 1 ? "Ein Wolf ist nicht zurückgekehrt." : lost + " Wölfe sind nicht zurückgekehrt.").withStyle(ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------------ the kennel

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int cap = cap(d.tier);
        int price = price(r.wolves);
        boolean test = TestMode.on();
        boolean room = r.wolves < cap;
        boolean can = room && (test || r.coins >= price);
        Panel.Builder b = Panel.of(Component.literal("Zwinger"))
                .sub(Ui.aqua(r.wolves + " von " + cap + (cap == 1 ? " Platz" : " Plätzen") + " belegt  ·  Münzen " + r.coins))
                .text(Ui.white("Wölfe begleiten dich auf jeder Expedition, kämpfen für dich und folgen dir. Ein Wolf, der unterwegs stirbt, ist verloren; wer zurückkommt, bleibt."))
                .text(Ui.gray("Plätze: ein Wolf ab Lagerstufe 3, zwei ab Stufe 4, drei ab Stufe 5. Jede Lagerstufe über 2 macht sie um 4 Leben zäher."));
        b.card(Ui.icon(Items.BONE), Ui.white("Wolf aufnehmen"), room ? Component.literal(price + " Münzen").withStyle(r.coins >= price ? ChatFormatting.GOLD : ChatFormatting.RED) : Ui.gray("voll"),
                can, Ui.gray(room ? "Ein zahmer Wolf mit " + (int) health(d.tier) + " Leben." + (test && r.coins < price ? " Testmodus: geht auch ohne genug Münzen, ohne Abzug." : "") : "Der Zwinger ist voll. Baue das Lager weiter aus."));
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0 && can) {
                if (!test) {
                    r.coins -= price;
                }
                r.wolves++;
                d.setDirty();
                dev.deutschquest.Msg.actionbarAlways(p, Component.literal("Ein Wolf ist jetzt im Zwinger.").withStyle(ChatFormatting.GREEN));
                open(p, d);
            }
        });
    }

    /** For the self-test: the names a wolf can get. */
    static List<String> names() {
        return List.of(NAMES);
    }
}
