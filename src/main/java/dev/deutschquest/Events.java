package dev.deutschquest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.deutschquest.PlayerData.Card;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** All the event hooks: join/leave, per-second ticker, chat answers, word discovery, teacher, hard focus. */
public class Events {
    public static final String TEACHER_TAG = "dq_teacher";

    private static final Set<UUID> WELCOME_PENDING = new HashSet<>();
    private static final Map<UUID, Integer> AUTO_SECONDS = new HashMap<>();
    private static int tickCounter = 0;

    private static final Map<UUID, java.lang.ref.WeakReference<ServerPlayer>> OLD_PLAYER = new HashMap<>();

    // ---- join / leave
    @SubscribeEvent
    public void onEntityJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide()) {
            Punish.adopt(e.getEntity()); // a tutoring monster saved with the world: it stays, tracked again
            Inhabitants.restoreHome(e.getEntity()); // a ruin's pet stays within its ruin
        }
    }

    @SubscribeEvent
    public void onJoin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        Quiz.forget(p.getUUID());
        Minigames.forget(p);
        CrossWorld.onLogin(p);
        Calm.onJoin(p.getUUID(), !DeutschQuest.data(p).stampGiven, System.currentTimeMillis());
        WELCOME_PENDING.add(p.getUUID());
        AUTO_SECONDS.put(p.getUUID(), 0);
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        if (e.getOriginal() instanceof ServerPlayer old && e.getEntity() instanceof ServerPlayer neu) {
            OLD_PLAYER.put(neu.getUUID(), new java.lang.ref.WeakReference<>(old));
        }
    }

    // a respawned player is a new entity object: detach the boss bars from the old one
    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer neu)) {
            return;
        }
        java.lang.ref.WeakReference<ServerPlayer> ref = OLD_PLAYER.remove(neu.getUUID());
        ServerPlayer old = ref == null ? null : ref.get();
        if (old != null) {
            Minigames.forget(old);
        }
    }

    @SubscribeEvent
    public void onLeave(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        CrossWorld.save(p);
        UUID id = p.getUUID();
        Minigames.forget(p); // restores any gate blocks and removes game mobs
        Punish.forget(id);
        Quiz.forget(id);
        Lore.forget(id);
        VoiceService.forget(id);
        ScenarioService.forget(id);
        Inhabitants.forget(id);
        if (dev.deutschquest.LlmService.gateway() != null) {
            dev.deutschquest.LlmService.gateway().cancel(id);
        }
        Net.forget(id);
        Moments.forget(id);
        Calm.forget(id);
        WELCOME_PENDING.remove(id);
        AUTO_SECONDS.remove(id);
        OLD_PLAYER.remove(id);
    }

    // ---- ticker
    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = e.getServer();
        tickCounter++;
        CrossWorld.tick(server, tickCounter);
        if (tickCounter % 20 != 0) {
            return;
        }
        if (!server.getPlayerList().getPlayers().isEmpty()) {
            dev.deutschquest.llm.PlayClock.add(1000);
        }
        Punish.tick(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try {
                everySecond(p, tickCounter % 40 == 0);
            } catch (RuntimeException ex) {
                DeutschQuest.LOGGER.error("DeutschQuest ticker error for {}", p.getName().getString(), ex);
            }
        }
    }

    // ---- typed chat answers
    @SubscribeEvent
    public void onChat(ServerChatEvent e) {
        ServerPlayer sender = e.getPlayer();
        if (!Quiz.asked(sender.getUUID())) {
            return;
        }
        String content = e.getRawText();
        if (content.startsWith("!")) {
            return; // "!" = normal chat while a question is open
        }
        e.setCanceled(true);
        sender.sendSystemMessage(Component.literal("» " + content).withStyle(ChatFormatting.GRAY));
        Quiz.answer(sender, content);
    }

    // ---- good-night riddle before sleeping
    @SubscribeEvent
    public void onSleep(PlayerSleepInBedEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !Minigames.allowSleep(sp)) {
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }

    // ---- progress gates (see Gates.java) and word discovery
    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer sp)) {
            return;
        }
        if (!Settings.classicFeatures) {
            return;
        }
        if (Gates.denyBreak(sp, e.getState().getBlock())) {
            e.setCanceled(true);
            return;
        }
        discover(sp, BuiltInRegistries.BLOCK.getKey(e.getState().getBlock()).toString());
        if (e.getLevel() instanceof ServerLevel sw) {
            BlockEntity be = sw.getBlockEntity(e.getPos());
            Minigames.onBlockBroken(sp, sw, e.getPos(), e.getState(), be);
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (Settings.classicFeatures && e.getEntity() instanceof ServerPlayer sp) {
            discover(sp, BuiltInRegistries.ENTITY_TYPE.getKey(e.getTarget().getType()).toString());
            Bestiary.see(sp, DeutschQuest.data(sp), BuiltInRegistries.ENTITY_TYPE.getKey(e.getTarget().getType()).toString());
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        net.minecraft.world.entity.LivingEntity entity = e.getEntity();
        if (entity instanceof ServerPlayer dead) {
            Quiz.unstick(dead.getUUID()); // killed inside a question: the death screen closes it, so it must not stay open on the server
        }
        if (Settings.classicFeatures && e.getSource().getEntity() instanceof ServerPlayer sp && !(entity instanceof Player)) {
            discover(sp, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
            Lore.onKill(sp, entity);
            if (!entity.getTags().contains(Punish.TAG)) {
                Bestiary.onKill(sp, entity);
            }
            if (entity.getTags().contains(Punish.TAG)) {
                Punish.onKilled(sp, entity);
                return;
            }
            Minigames.onKill(sp, entity);
        }
    }

    @SubscribeEvent
    public void onDrops(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        if (Settings.classicFeatures && e.getSource().getEntity() instanceof ServerPlayer sp && !(e.getEntity() instanceof Player) && !e.getEntity().getTags().contains(Punish.TAG)) {
            Bestiary.onDrops(sp, e.getEntity(), e.getDrops());
        }
    }

    // ---- teacher villager + hard focus lock
    @SubscribeEvent
    public void onUseEntity(PlayerInteractEvent.EntityInteract e) {
        Player player = e.getEntity();
        Entity entity = e.getTarget();
        InteractionHand hand = e.getHand();
        if (player.level().isClientSide || !Settings.classicFeatures) {
            return;
        }
        if (entity.getTags().contains(TEACHER_TAG)) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
                teacherTalk(sp);
            }
            deny(e, InteractionResult.SUCCESS);
            return;
        }
        if (entity.getTags().contains(Inhabitants.TAG)) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
                Inhabitants.onInteract(sp, entity);
            }
            deny(e, InteractionResult.SUCCESS);
            return;
        }
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer tsp) {
            InteractionResult trade = Trading.onUse(tsp, entity);
            if (trade != null) {
                deny(e, trade);
                return;
            }
        }
        if (player instanceof ServerPlayer sp && Gates.denyEntity(sp, entity.getType())) {
            deny(e, InteractionResult.FAIL);
        }
    }

    // ---- right-click harvesting (Right Click Harvest and similar mods harvest a crop without a block-break event, so the bonus-loot question would never come)
    /** player uuid to {position, ripe crop state} taken just before other mods handle the click */
    private static final Map<UUID, Object[]> RIPE_BEFORE_CLICK = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void onRightClickBefore(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        BlockState st = e.getLevel().getBlockState(e.getPos());
        if (Minigames.isRipeCrop(st)) {
            RIPE_BEFORE_CLICK.put(sp.getUUID(), new Object[] {e.getPos().immutable(), st});
        } else {
            RIPE_BEFORE_CLICK.remove(sp.getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void onRightClickAfter(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof ServerPlayer sp) || !(e.getLevel() instanceof ServerLevel sw)) {
            return;
        }
        Object[] before = RIPE_BEFORE_CLICK.remove(sp.getUUID());
        if (before == null) {
            return;
        }
        BlockPos pos = (BlockPos) before[0];
        // the crop was ripe before the click and is not any more: it was harvested by right-click
        if (!Minigames.isRipeCrop(sw.getBlockState(pos))) {
            Minigames.onBlockBroken(sp, sw, pos, (BlockState) before[1], null);
        }
    }

    @SubscribeEvent
    public void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        Player player = e.getEntity();
        Level world = e.getLevel();
        InteractionHand hand = e.getHand();
        if (world.isClientSide) {
            return;
        }
        BlockHitResult hit = e.getHitVec();
        if (!Settings.classicFeatures) {
            return;
        }
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer csp) {
            InteractionResult report = ScenarioService.onContainer(csp, world, hit.getBlockPos());
            if (report != null) {
                deny(e, report);
                return;
            }
            InteractionResult chest = Chests.onUse(csp, world, hit);
            if (chest != null) {
                deny(e, chest);
                return;
            }
            InteractionResult scenario = ScenarioService.onLectern(csp, world, hit.getBlockPos());
            if (scenario != null) {
                deny(e, scenario);
                return;
            }
            InteractionResult lectern = Moments.onLectern(csp, world, hit.getBlockPos());
            if (lectern != null) {
                deny(e, lectern);
                return;
            }
        }
        if (player instanceof ServerPlayer sp
                && Gates.denyUse(sp, world.getBlockState(hit.getBlockPos()).getBlock(), player.getItemInHand(hand).getItem())) {
            deny(e, InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public void onUseItem(PlayerInteractEvent.RightClickItem e) {
        Player player = e.getEntity();
        ItemStack stack = e.getItemStack();
        if (Stempel.is(stack)) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                Stempel.use(sp);
            }
            deny(e, InteractionResult.SUCCESS);
            return;
        }
    }

    private static void deny(PlayerInteractEvent e, InteractionResult result) {
        e.setCanceled(true);
        e.setCancellationResult(result);
    }

    // ------------------------------------------------------------------ per second

    private static void everySecond(ServerPlayer p, boolean scanInventory) {
        UUID id = p.getUUID();
        PlayerData d = DeutschQuest.data(p);

        if (!Settings.classicFeatures) {
            WELCOME_PENDING.remove(id);
            return; // only the roguelite: no word notices, lore, minigames, gates or pop-up quizzes
        }
        if (WELCOME_PENDING.contains(id) && p.tickCount > 60) {
            WELCOME_PENDING.remove(id);
            welcome(p, d);
        }

        Gates.checkDimension(p, d);
        Minigames.tick(p, d);
        if (dev.deutschquest.rogue.Dims.isRun(p.level().dimension())) {
            return; // an expedition is never interrupted: no word, biome, lore or bestiary notices
        }
        announceBiome(p);
        Lore.tick(p, d, scanInventory);
        if (scanInventory) {
            Bestiary.tick(p, d);
        }
        Moments.tick(p, d);
        if (d.bonusUntil > System.currentTimeMillis()) { // reward for reaching the daily goal
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 60, 0, false, false, true));
        }

        if (scanInventory) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!s.isEmpty() && discover(p, BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) {
                    break; // one new word per scan keeps the actionbar readable
                }
            }
        }

        // periodic vocabulary pop-up quiz (not while focusing)
        if (d.autoMinutes > 0 && !Quiz.hasPending(id)) {
            int secs = AUTO_SECONDS.merge(id, 1, Integer::sum);
            if (secs >= d.autoMinutes * 60 && Calm.ready(id, System.currentTimeMillis())) {
                AUTO_SECONDS.put(id, 0);
                Calm.asked(id, System.currentTimeMillis());
                p.sendSystemMessage(Msg.bi("Zeit für eine Vokabel!", "Time for a word!", ChatFormatting.GOLD));
                Quiz.next(p, null);
            }
        }
    }

    // ------------------------------------------------------------------ biomes

    private static final Map<UUID, String> LAST_BIOME = new HashMap<>();

    /** Shows the German name of the biome you walk into (vanilla and modded biomes that have a word). */
    private static void announceBiome(ServerPlayer p) {
        if (p.tickCount % 60 != 0) {
            return;
        }
        String id = p.serverLevel().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse(null);
        if (id == null || id.equals(LAST_BIOME.get(p.getUUID()))) {
            return;
        }
        LAST_BIOME.put(p.getUUID(), id);
        Word w = Vocab.BY_MC.get("biome:" + id);
        if (w != null) {
            Msg.actionbar(p, Msg.bi("Biom: ", "Biome: ", ChatFormatting.GRAY).append(Msg.word(w))
                    .append(Component.literal("  ·  " + w.primaryEn()).withStyle(ChatFormatting.GRAY)));
        }
    }

    // ------------------------------------------------------------------ discovery

    /** Adds a word to the player's deck the first time they meet the matching item/block/mob. */
    static boolean discover(ServerPlayer p, String registryId) {
        Word w = Vocab.BY_MC.get(registryId);
        if (w == null) {
            return false;
        }
        PlayerData d = DeutschQuest.data(p);
        if (d.cards.containsKey(w.id()) || !Levels.inRange(d, w)) {
            return false; // words outside the study range are only shown as labels, not added to the deck
        }
        Card c = d.card(w);
        c.due = System.currentTimeMillis() + 5 * 60_000L;
        d.todayNew++;
        Msg.actionbar(p, Msg.bi("Neues Wort: ", "New word: ", ChatFormatting.LIGHT_PURPLE)
                .append(Msg.word(w))
                .append(Component.literal("  =  " + w.primaryEn()).withStyle(ChatFormatting.YELLOW)));
        Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.6f);
        if (w.category().equals("mods")) {
            Minigames.discoveryQuestion(p, w);
        }
        return true;
    }

    // ------------------------------------------------------------------ welcome

    static void welcome(ServerPlayer p, PlayerData d) {
        Stempel.giveIfNeeded(p, d);
        LocalTime now = LocalTime.now();
        String greet = now.getHour() < 11 ? "Guten Morgen" : now.getHour() < 18 ? "Guten Tag" : "Guten Abend";
        String greetEn = now.getHour() < 11 ? "Good morning" : now.getHour() < 18 ? "Good day" : "Good evening";
        p.sendSystemMessage(Component.literal("\n═══ ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("DeutschQuest").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" ═══").withStyle(ChatFormatting.DARK_GRAY)));
        p.sendSystemMessage(Msg.bi(greet + ", " + p.getName().getString() + "!", greetEn + "!", ChatFormatting.YELLOW));
        List<Word> pool = Vocab.ALL.stream().filter(w -> Levels.inRange(d, w)).toList();
        if (pool.isEmpty()) {
            pool = Vocab.ALL;
        }
        Word wotd = pool.get((int) (LocalDate.now().toEpochDay() % pool.size()));
        p.sendSystemMessage(Msg.bi("Wort des Tages: ", "Word of the day: ", ChatFormatting.LIGHT_PURPLE).append(Quiz.card(wotd)));
        p.sendSystemMessage(Component.literal("Minispiele gewonnen " + d.wins).withStyle(ChatFormatting.AQUA));
        p.sendSystemMessage(Component.literal("Heute " + d.todayRight + "/" + d.dailyGoal + " · Serie " + d.streak + " · fällig " + d.dueCount()).withStyle(ChatFormatting.GRAY));
        d.lastGreetDay = LocalDate.now().toString();
    }

    // ------------------------------------------------------------------ teacher

    static void teacherTalk(ServerPlayer p) {
        if (Quiz.hasPending(p.getUUID())) {
            return; // already in a round (a click can arrive as two packets)
        }
        p.sendSystemMessage(Component.literal("Herr Müller: ").withStyle(ChatFormatting.GOLD)
                .append(Msg.bi("Guten Tag! Fünf Fragen, bitte.", "Hello! Five questions, please.", ChatFormatting.WHITE)));
        Quiz.startRound(p, 5, null);
    }

    public static Entity spawnTeacher(ServerPlayer p) {
        var villager = EntityType.VILLAGER.create(p.serverLevel());
        if (villager == null) {
            return null;
        }
        villager.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180f, 0f);
        villager.setCustomName(Component.literal("Herr Müller").withStyle(ChatFormatting.GOLD));
        villager.setCustomNameVisible(true);
        villager.setNoAi(true);
        villager.setInvulnerable(true);
        villager.setPersistenceRequired();
        villager.setVillagerData(villager.getVillagerData()
                .setProfession(net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN));
        villager.addTag(TEACHER_TAG);
        p.serverLevel().addFreshEntity(villager);
        return villager;
    }
}
