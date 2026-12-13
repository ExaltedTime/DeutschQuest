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
    public void aboutToStart(net.minecraftforge.event.server.ServerAboutToStartEvent e) {
        Dims.scrub(e.getServer());
    }

    @SubscribeEvent
    public void started(ServerStartedEvent e) {
        try {
            dev.deutschquest.rogue.Enchants.load();
            Camp.ensure(e.getServer());
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.error("[rogue] the camp could not be set up", ex);
        }
    }

    @SubscribeEvent
    public void stopping(ServerStoppingEvent e) {
        // an open run is kept: its state is in the player's record and the arena keeps its land (see Dims.mark)
        Missions.forgetAll();
        WELCOME.clear();
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        Missions.release(p); // the hovering flag is saved with the player
        Dims.resend(p);
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Migration.player(p, r);
        if (!r.mission.isEmpty() && !Missions.inRun(p.getUUID())) {
            if (Missions.resume(p)) {
                p.sendSystemMessage(Component.literal("Deine Expedition geht weiter, genau dort, wo du aufgehört hast.").withStyle(ChatFormatting.GREEN));
            } else {
                Missions.end(p, Missions.End.RECOVER);
                p.sendSystemMessage(Component.literal("Deine letzte Expedition konnte nicht fortgesetzt werden: Mitgenommenes und Gefundenes ist verloren, dein Lager ist unberührt.").withStyle(ChatFormatting.RED));
            }
        }
        if (Camp.level(p.server) != null && !Camp.inCamp(p.level()) && !Dims.isRun(p.level().dimension())) {
            Camp.teleportHome(p);
        }
        if (!r.starterGiven && r.stash.isEmpty() && r.loadout.isEmpty()) {
            Camp.starterKit(r);
            r.starterGiven = true;
            d.setDirty();
        }
        Stash.flush(p.server, d, r); // an old personal stash (and the first pair of boots) goes into the hall's barrels
        if (!r.campSpawnDone) {
            r.campSpawnDone = true;
            d.setDirty();
            WELCOME.put(p.getUUID(), 0);
        }
        Enchants.sync(p, d);
        TestMode.apply(p);
    }

    /** Players who just arrived for the first time: the welcome menu opens a little later, when their screen is up. */
    private static final java.util.Map<java.util.UUID, Integer> WELCOME = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        WELCOME.remove(e.getEntity().getUUID());
        if (e.getEntity() instanceof ServerPlayer lp) {
            Missions.release(lp);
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

    /** The camp is wood and always a fine day: a thunderstorm in the world's weather must not set it alight. */
    @SubscribeEvent
    public void lightning(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !Camp.inCamp(e.getLevel())) {
            return;
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.LightningBolt) {
            e.setCanceled(true);
        } else if (e.loadedFromDisk() && e.getEntity() instanceof net.minecraft.world.entity.Mob m && e.getLevel().getServer() != null && Camp.sweeping(e.getLevel().getServer()) && Camp.sweepable(m)) {
            e.setCanceled(true); // a creature of the time when the camp still had natural spawns, read from the saved land
        }
    }

    /** The shopkeeper does not trade the vanilla way: a right click opens the camp's shop. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void talk(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget().getTags().contains(Shop.TAG)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getEntity() instanceof ServerPlayer p && e.getHand() == InteractionHand.MAIN_HAND && !dev.deutschquest.Net.hasDialog(p.getUUID())) {
                Shop.open(p, RogueData.get(p.server));
            }
        }
    }

    @SubscribeEvent
    public void breakBlock(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p && Dims.isRun(p.level().dimension()) && Missions.isExtractionBlock(e.getPos())) {
            e.setCanceled(true);
            dev.deutschquest.Msg.actionbarAlways(p, Component.literal("Der Rückholstein lässt sich nicht abbauen.").withStyle(ChatFormatting.YELLOW));
            return;
        }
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
        if (Hall.mayPlace(d, pos)) {
            return false; // the hall's floor is for more barrels and cables
        }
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
        } else if (Dims.isRun(e.getLevel().dimension())) {
            e.getAffectedBlocks().removeIf(Missions::isExtractionBlock);
        }
    }

    /** In the camp nothing appears by itself: no monsters, no animals, no patrols; what the player brings (eggs, breeding, buckets, commands) is fine. */
    private static boolean natural(net.minecraft.world.entity.MobSpawnType t) {
        return switch (t) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT, EVENT, JOCKEY, SPAWNER, TRIGGERED, STRUCTURE -> true;
            default -> false;
        };
    }

    @SubscribeEvent
    public void spawn(MobSpawnEvent.PositionCheck e) {
        if (natural(e.getSpawnType()) && Camp.inCamp(e.getLevel().getLevel())) {
            e.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public void spawned(MobSpawnEvent.FinalizeSpawn e) {
        if (natural(e.getSpawnType()) && Camp.inCamp(e.getLevel().getLevel())) {
            e.setSpawnCancelled(true);
            e.setCanceled(true);
        }
    }

    /** A new dimension means a new client level that starts with the default border: tell it ours at once. */
    @SubscribeEvent
    public void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Dims.resend(p);
        }
    }

    @SubscribeEvent
    public void respawned(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Dims.resend(p);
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
        if (e.phase == TickEvent.Phase.END && tick % 5 == 4) {
            Dims.enforce(e.getServer());
        }
        if (e.phase == TickEvent.Phase.END && ++tick % 20 == 0) {
            Missions.tick(e.getServer());
            if (tick % 100 == 0) {
                Shop.keep(e.getServer());
                Labels.keep(e.getServer());
                Camp.sweep(e.getServer());
            }
            for (var it = WELCOME.entrySet().iterator(); it.hasNext();) {
                var en = it.next();
                ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
                if (p == null) {
                    it.remove();
                } else if (en.setValue(en.getValue() + 1) >= 3 && Camp.inCamp(p.level())) {
                    it.remove();
                    Camp.welcome(p);
                }
            }
        }
    }
}
