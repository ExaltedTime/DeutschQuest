package dev.deutschquest.rogue;

import java.util.List;
import dev.deutschquest.DeutschQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
            Threats.load();
            Hall.noBeacon();
            TestMode.init(e.getServer(), RogueData.get(e.getServer()));
            if (!dev.deutschquest.Toggle.on(e.getServer())) {
                DeutschQuest.LOGGER.info("[rogue] the game rule deutschquestEnabled is off in this world: no camp and no expeditions");
                return;
            }
            Camp.ensure(e.getServer());
            Campaign.ensure(e.getServer());
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.error("[rogue] the camp could not be set up", ex);
        }
    }

    @SubscribeEvent
    public void stopping(ServerStoppingEvent e) {
        // an open run is kept: its state is in the player's record and the arena keeps its land (see Dims.mark)
        Missions.forgetAll();
        Gallery.reset();
        Arrival.clear();
        WELCOME.clear();
    }

    private static final java.util.Map<java.util.UUID, Integer> SENT_COINS = new java.util.HashMap<>();

    /** Once a second: whoever's coins changed (or who has just come in) gets the new figure for the corner of the screen. */
    private static void pushCoins(net.minecraft.server.MinecraftServer server) {
        RogueData d = RogueData.get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            int c = d.of(p.getUUID()).coins;
            Integer last = SENT_COINS.get(p.getUUID());
            if (last == null || last != c) {
                SENT_COINS.put(p.getUUID(), c);
                dev.deutschquest.Net.sendCoins(p, c);
            }
        }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        Missions.release(p); // the hovering flag is saved with the player
        Dims.resend(p);
        RogueData d = RogueData.get(p.server);
        if (!dev.deutschquest.Toggle.on(p.server)) {
            Enchants.sync(p, d); // the enchantment art keeps working; nothing else of the game
            return;
        }
        RogueData.Rec r = d.of(p.getUUID());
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
        Gifts.watch(p);
        // a loading screen until the camp, the inventory and the research list are ready; then, for a new player, the welcome menu
        boolean welcome = WELCOME.containsKey(p.getUUID());
        Arrival.atLogin(p, () -> {
            if (welcome) {
                WELCOME.put(p.getUUID(), 3); // the film starts at once when the loading screen goes away (the check below runs every few ticks)
            }
        });
    }

    /** Players who just arrived for the first time: the welcome menu opens a little later, when their screen is up. */
    private static final java.util.Map<java.util.UUID, Integer> WELCOME = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        WELCOME.remove(e.getEntity().getUUID());
        Arrival.forget(e.getEntity().getUUID());
        SENT_COINS.remove(e.getEntity().getUUID());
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
        } else if (e.getEntity().getTags().contains("dq_target") || e.getEntity().getTags().contains("dq_captive")) {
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
            if (Missions.onUse(p, e.getPos())) {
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

    /** The animal handler opens the kennel menu (the villager's own trading is off). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void talkHandler(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget().getTags().contains(Companions.HANDLER_TAG)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getEntity() instanceof ServerPlayer p && e.getHand() == InteractionHand.MAIN_HAND && !dev.deutschquest.Net.hasDialog(p.getUUID())) {
                RogueData d = RogueData.get(p.server);
                if (d.tier < 3) {
                    p.sendSystemMessage(Component.literal("Den Tierpfleger gibt es erst ab Lagerstufe 3.").withStyle(ChatFormatting.YELLOW));
                } else {
                    Companions.open(p, d);
                }
            }
        }
    }

    /** A stall keeper of the market opens the stall's wares. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void talkStall(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget().getTags().contains(Stalls.TAG)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getEntity() instanceof ServerPlayer p && e.getHand() == InteractionHand.MAIN_HAND && !dev.deutschquest.Net.hasDialog(p.getUUID())) {
                for (String stall : List.of(Facilities.STALL_GEAR, Facilities.STALL_RARE)) {
                    if (e.getTarget().getTags().contains(Stalls.TAG + ":" + stall)) {
                        Stalls.open(p, RogueData.get(p.server), stall);
                    }
                }
            }
        }
    }

    /** A captive of an expedition: a right click frees it, or tells it to wait or follow (and the villager's own trading stays closed). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void captive(PlayerInteractEvent.EntityInteract e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getHand() == InteractionHand.MAIN_HAND && Dims.isRun(p.level().dimension()) && Missions.onEntity(p, e.getTarget())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public void breakBlock(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer bp && Dims.isRun(bp.level().dimension())) {
            Missions.onBreak(bp, e.getPos());
        }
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
        boolean no = Camp.locked(d, pos) || !Camp.inPlot(pos, d.tier);
        if (no) {
            dev.deutschquest.Msg.actionbar(p, Component.literal(Camp.inCore(pos) ? "Zaun, Stationen und die Blöcke der Lagerhalle bleiben, wie sie sind." : "Hier endet das Bauland.").withStyle(ChatFormatting.YELLOW));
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
        if (natural(e.getSpawnType()) && (Camp.inCamp(e.getLevel().getLevel()) || Gallery.in(e.getLevel().getLevel()))
                || Dims.isRun(e.getLevel().getLevel().dimension()) && Threats.blocks(e.getEntity(), e.getSpawnType(), e.getX(), e.getY(), e.getZ())) {
            e.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public void spawned(MobSpawnEvent.FinalizeSpawn e) {
        if (natural(e.getSpawnType()) && (Camp.inCamp(e.getLevel().getLevel()) || Gallery.in(e.getLevel().getLevel()))
                || Dims.isRun(e.getLevel().getLevel().dimension()) && Threats.blocks(e.getEntity(), e.getSpawnType(), e.getX(), e.getY(), e.getZ())) {
            e.setSpawnCancelled(true);
            e.setCanceled(true);
        }
    }

    /** In the camp nobody is hurt: damage from anything but the void and commands is cancelled (hunger and health are kept up in {@link #tick}). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void safe(net.minecraftforge.event.entity.living.LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && (Camp.inCamp(p.level()) || Arrival.loading(p.getUUID())) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            e.setCanceled(true);
        }
    }

    /** The test mode's way home: right click with the recall item (an expedition ends as an abort: what was carried is safe, no reward). */
    @SubscribeEvent
    public void recall(PlayerInteractEvent.RightClickItem e) {
        if (e.getEntity() instanceof ServerPlayer p && TestMode.isRecall(e.getItemStack()) && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (Gallery.in(p.level())) {
                Camp.teleportHome(p);
            } else if (Missions.inRun(p.getUUID())) {
                Missions.end(p, Missions.End.ABORT);
            } else {
                e.getItemStack().shrink(1); // a leftover outside an expedition is just removed
            }
        }
    }

    /**
     * Vanilla lets an ender pearl, a chorus fruit, a command or a spell carry a creature past the border (nothing stops a projectile there), and from more than a
     * block outside the border does not hold it any more. A teleport that would end outside the border of the camp or the expedition land ends at the border.
     */
    @SubscribeEvent
    public void teleported(net.minecraftforge.event.entity.EntityTeleportEvent e) {
        var level = e.getEntity().level();
        if (!Wall.enabled || !Dims.ours(level)) {
            return;
        }
        double[] in = Wall.inside(level.getWorldBorder(), e.getTargetX(), e.getTargetZ());
        if (in != null) {
            DeutschQuest.LOGGER.info("[rogue] a teleport of {} to {} {} would end outside the border: moved to {} {}", e.getEntity().getName().getString(), (int) e.getTargetX(), (int) e.getTargetZ(), (int) in[0], (int) in[1]);
            e.setTargetX(in[0]);
            e.setTargetZ(in[1]);
        }
    }

    /** Every tick for each player: in the camp, hunger and saturation do not drop and health is full. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && Camp.inCamp(p.level()) && !p.isCreative() && !p.isSpectator()) {
            var food = p.getFoodData();
            if (food.getFoodLevel() < 20 || food.getSaturationLevel() < 20f) {
                food.setFoodLevel(20);
                food.setSaturation(20f);
            }
            food.setExhaustion(0f);
            if (p.getHealth() < p.getMaxHealth() && p.isAlive()) {
                p.setHealth(p.getMaxHealth());
            }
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
        if (!dev.deutschquest.Toggle.on(e.getServer())) {
            return;
        }
        if (e.phase == TickEvent.Phase.END) {
            Gallery.tick(e.getServer());
            Arrival.tick(e.getServer());
            Dims.enforce(e.getServer()); // every tick: the wall must hold the moment something carries a player past it
            Objectives.tick(e.getServer(), tick);
            ExtractionFx.tick(e.getServer(), tick);
            if (tick % 5 == 4) {
                Labels.fit(e.getServer());
            }
        }
        if (e.phase == TickEvent.Phase.END && ++tick % 20 == 0) {
            Missions.tick(e.getServer());
            Gifts.tick(e.getServer());
            Camp.dropTick(e.getServer());
            pushCoins(e.getServer());
            if (tick % 100 == 0) {
                Shop.keep(e.getServer());
                Research.tick(e.getServer());
                Companions.keep(e.getServer());
                Stalls.keep(e.getServer());
                Labels.keep(e.getServer());
                Camp.sweep(e.getServer());
            }
        }
        if (e.phase == TickEvent.Phase.END && tick % 4 == 0) {
            for (var it = WELCOME.entrySet().iterator(); it.hasNext();) {
                var en = it.next();
                ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
                if (p == null) {
                    it.remove();
                } else if (!Arrival.loading(p.getUUID()) && en.setValue(en.getValue() + 1) >= 3 && Camp.inCamp(p.level())) {
                    it.remove();
                    dev.deutschquest.Net.intro(p, () -> Camp.welcome(p));
                }
            }
        }
    }
}
