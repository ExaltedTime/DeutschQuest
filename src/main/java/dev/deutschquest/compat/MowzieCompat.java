package dev.deutschquest.compat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Mowzie's Mobs: the boulder thrown with the Earthrend Gauntlet keeps flying until it hits something or leaves the loaded world.
 *
 * <p>Mowzie's sets a death timer of 60 ticks when a boulder is thrown ({@code EntityBoulderProjectile.shoot}) and explodes it in mid-air when the timer runs out. This class
 * gives a boulder that is in flight a timer that cannot run out in any play session. Nothing else is touched: the boulder still explodes when it hits a block or a creature.
 * The mod is found by class name and used through reflection, so DeutschQuest needs no copy of it to be built and does nothing when it is missing.
 */
public final class MowzieCompat {
    private static final String BOULDER = "com.bobmowzie.mowziesmobs.server.entity.effects.geomancy.EntityBoulderProjectile";
    /** Ticks a boulder in flight may live: about 19 days. */
    private static final int FOREVER = 1 << 30;

    private static Method isTravelling;
    private static Method setDeathTime;
    private static Method getDeathTime;

    private final List<Entity> boulders = new ArrayList<>();

    /** Looks up the three methods; false (and nothing registered) if the mod or one of them is not there. */
    public static boolean init() {
        try {
            Class<?> c = Class.forName(BOULDER);
            isTravelling = c.getMethod("isTravelling");
            setDeathTime = c.getMethod("setDeathTime", int.class);
            getDeathTime = c.getMethod("getDeathTime");
        } catch (ReflectiveOperationException | LinkageError ex) {
            DeutschQuest.LOGGER.warn("Mowzie's Mobs is installed but its boulder was not found ({}): the Earthrend Gauntlet is left as it is", ex.toString());
            return false;
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new MowzieCompat());
        DeutschQuest.LOGGER.info("Mowzie's Mobs integration active: a boulder thrown with the Earthrend Gauntlet flies until it hits something");
        return true;
    }

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && Settings.mowzieGauntletFix && e.getEntity().getClass().getName().equals(BOULDER)) {
            boulders.add(e.getEntity());
        }
    }

    @SubscribeEvent
    public void onLeave(EntityLeaveLevelEvent e) {
        if (!e.getLevel().isClientSide()) {
            boulders.remove(e.getEntity());
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.START || !(e.level instanceof ServerLevel level) || boulders.isEmpty() || !Settings.mowzieGauntletFix) {
            return;
        }
        for (Entity b : boulders) {
            if (b.level() != level || b.isRemoved()) {
                continue;
            }
            try {
                if ((boolean) isTravelling.invoke(b) && (int) getDeathTime.invoke(b) < FOREVER / 2) {
                    setDeathTime.invoke(b, FOREVER); // once per throw: the counter then only runs down by one a tick, as it always did
                }
            } catch (ReflectiveOperationException ex) {
                DeutschQuest.LOGGER.warn("Mowzie's Mobs boulder could not be kept in flight: {}", ex.toString());
                boulders.clear();
                return;
            }
        }
    }
}
