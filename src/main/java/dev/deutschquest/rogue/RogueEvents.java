package dev.deutschquest.rogue;

import dev.deutschquest.DeutschQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Forge events of the roguelite layer: the camp, the expeditions and what happens when a player dies, leaves or arrives. */
public final class RogueEvents {
    private long tick;

    @SubscribeEvent
    public void started(ServerStartedEvent e) {
        try {
            dev.deutschquest.rogue.Enchants.load();
            Dims.scrubOld(e.getServer());
            Camp.ensure(e.getServer());
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.error("[rogue] the camp could not be set up", ex);
        }
    }

    @SubscribeEvent
    public void stopping(ServerStoppingEvent e) {
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            if (Missions.inRun(p.getUUID())) {
                Missions.end(p, Missions.End.RECOVER);
            }
        }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Migration.player(p, r);
        if (!r.mission.isEmpty() && !Missions.inRun(p.getUUID())) {
            Missions.end(p, Missions.End.RECOVER);
            p.sendSystemMessage(Component.literal("Deine letzte Expedition wurde unterbrochen: Mitgenommenes und Gefundenes ist verloren, dein Lager ist unberührt.").withStyle(ChatFormatting.RED));
        }
        if (Camp.level(p.server) != null && !Camp.inCamp(p.level()) && !Dims.isRun(p.level().dimension())) {
            Camp.teleportHome(p);
            if (!r.campSpawnDone) {
                r.campSpawnDone = true;
                d.setDirty();
                p.sendSystemMessage(Component.literal("Willkommen im Lager. Am Forschungstisch bereitest du Einsätze vor, an der Einsatztafel brichst du auf.").withStyle(ChatFormatting.GOLD));
            }
        }
        Enchants.sync(p, d);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Missions.inRun(p.getUUID())) {
            Missions.end(p, Missions.End.RECOVER);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            if (Missions.inRun(p.getUUID())) {
                e.setCanceled(true);
                Missions.end(p, Missions.End.DEATH);
            } else if (Camp.inCamp(p.level())) {
                e.setCanceled(true);
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(20);
                p.removeAllEffects();
                p.clearFire();
                Camp.teleportHome(p);
            }
        } else if (e.getEntity().getTags().contains("dq_target")) {
            Missions.onKill(null, e.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void use(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        if (Camp.inCamp(p.level())) {
            if (!p.isShiftKeyDown() && RogueUi.use(p, e.getPos())) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
        } else if (Dims.isRun(p.level().dimension())) {
            if (Missions.onExtractionClick(p, e.getPos())) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }
            BlockEntity be = p.level().getBlockEntity(e.getPos());
            if (be instanceof net.minecraft.world.Container) {
                Missions.onContainerOpened(p, e.getPos());
            }
        }
    }

    @SubscribeEvent
    public void breakBlock(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p && Camp.inCamp(p.level()) && !p.isCreative() && protectedSpot(p, e.getPos())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void place(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Camp.inCamp(p.level()) && !p.isCreative() && protectedSpot(p, e.getPos())) {
            e.setCanceled(true);
        }
    }

    private static boolean protectedSpot(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        RogueData d = RogueData.get(p.server);
        boolean no = Camp.inCore(pos) || !Camp.inPlot(pos, d.tier);
        if (no) {
            dev.deutschquest.Msg.actionbar(p, Component.literal(Camp.inCore(pos) ? "Das Lager selbst bleibt, wie es ist. Bau außerhalb des Zauns." : "Hier endet das Bauland.").withStyle(ChatFormatting.YELLOW));
        }
        return no;
    }

    @SubscribeEvent
    public void explosion(ExplosionEvent.Detonate e) {
        if (Camp.inCamp(e.getLevel())) {
            e.getAffectedBlocks().removeIf(Camp::inCore);
        }
    }

    @SubscribeEvent
    public void spawn(MobSpawnEvent.PositionCheck e) {
        if (e.getEntity().getType().getCategory() == MobCategory.MONSTER && Camp.inCamp(e.getLevel().getLevel())) {
            e.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public void travel(EntityTravelToDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !Missions.TELEPORTING.contains(p.getUUID())
                && (Missions.inRun(p.getUUID()) || Camp.inCamp(p.level()) || Dims.isRun(p.level().dimension()))) {
            e.setCanceled(true);
            p.sendSystemMessage(Component.literal("Von hier gibt es keinen Weg in eine andere Dimension.").withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && ++tick % 20 == 0) {
            Missions.tick(e.getServer());
        }
    }
}
