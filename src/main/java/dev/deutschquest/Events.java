package dev.deutschquest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** The event hooks outside the camp: leaving the game and the bestiary (what you see, defeat and what drops). */
public class Events {
    private static int tickCounter = 0;

    @SubscribeEvent
    public void onLeave(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Net.forget(p.getUUID());
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++tickCounter % 40 != 0) {
            return;
        }
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            try {
                if (!dev.deutschquest.rogue.Dims.isRun(p.level().dimension())) { // an expedition is never interrupted
                    Bestiary.tick(p, DeutschQuest.data(p));
                }
            } catch (RuntimeException ex) {
                DeutschQuest.LOGGER.error("DeutschQuest ticker error for {}", p.getName().getString(), ex);
            }
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            Bestiary.see(sp, DeutschQuest.data(sp), BuiltInRegistries.ENTITY_TYPE.getKey(e.getTarget().getType()).toString());
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        LivingEntity entity = e.getEntity();
        if (e.getSource().getEntity() instanceof ServerPlayer sp && !(entity instanceof Player)) {
            Bestiary.onKill(sp, entity);
        }
    }

    @SubscribeEvent
    public void onDrops(LivingDropsEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && !(e.getEntity() instanceof Player)) {
            Bestiary.onDrops(sp, e.getEntity(), e.getDrops());
        }
    }
}
