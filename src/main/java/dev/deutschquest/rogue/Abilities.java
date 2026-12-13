package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * What the creatures of a mission can do beyond their numbers (the "abilities" of {@link Threats.Guard}). Everything is carried by the creature itself: a tag marks it,
 * its abilities are stored in its persistent data (so they survive saving and loading), and the rest, a minion list and timers, is rebuilt when needed. Nothing
 * here runs for any other creature, and nothing runs while no player is near.
 * <ul>
 * <li><b>summon</b> {@code {type, count=1, every=200, delay=every/2, max=3, range=24, bind=true, ...}} - while a player is within {@code range} blocks, a minion of
 * {@code type} appears next to the summoner every {@code every} ticks, as long as fewer than {@code max} of its minions live; with {@code bind} they are gone when it
 * dies. The other fields describe the minion like a guard (health, damage, effects, attributes, equipment, nbt, name, drops: "none" unless said, loot).</li>
 * <li><b>defend</b> {@code {radius=24}} - stays within that distance of where it was placed; a chase ends at the edge and it walks back.</li>
 * <li><b>alert</b> {@code {radius=24}} - when it notices a player, the creatures of the mission within the radius notice the player too.</li>
 * <li><b>ambush</b> {@code {radius=8}} - stands motionless until a player comes that close (or it is hurt), then attacks.</li>
 * <li><b>enrage</b> {@code {below=0.5, effects, attributes}} - once, when its health falls to that part of the maximum.</li>
 * <li><b>onhit</b> {@code {effects, ticks=100, chance=1}} - what it hits a player with (arrows included) also puts the effects on them.</li>
 * <li><b>aura</b> {@code {radius=8, effects, ticks=60}} - players within the radius have the effects as long as they stay.</li>
 * </ul>
 */
public final class Abilities {
    /** Marks a creature that has abilities. */
    public static final String TAG = "dq_ab";
    /** Marks a creature that a summoner made. */
    public static final String MINION = "dq_minion";
    /** Marks a creature whose drops (and experience) are removed. */
    public static final String NO_DROPS = "dq_nodrops";
    /** Marks an ambusher that has woken (and an enraged creature, see {@link #ENRAGED}). */
    public static final String AWAKE = "dq_awake";
    public static final String ENRAGED = "dq_enraged";
    /** Keys in the creature's persistent data. */
    public static final String DATA = "dq_ab";
    public static final String LOOT = "dq_loot";
    public static final String HOME = "dq_home";
    public static final String OWNER = "dq_owner";

    /** The test switch: players in creative mode count as players (the self-test runs with one). */
    static volatile boolean anyPlayer = false;

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static boolean alerting;

    /** Everything a creature with abilities keeps while it lives: the abilities as parsed, when each is next due, and its minions. */
    private static final class State {
        final List<Threats.Ability> abilities;
        final long[] next;
        final Threats.Guard[] minion;
        final List<Mob> minions = new ArrayList<>();

        State(List<Threats.Ability> abilities) {
            this.abilities = abilities;
            this.next = new long[abilities.size()];
            this.minion = new Threats.Guard[abilities.size()];
        }
    }

    /** Called when a mission ends: all state goes. */
    static void clear() {
        STATES.clear();
        alerting = false;
    }

    // ------------------------------------------------------------------ reading the abilities

    /** The abilities stored in a creature's data; empty if it has none or they cannot be read. */
    static List<Threats.Ability> read(Mob m) {
        List<Threats.Ability> out = new ArrayList<>();
        String s = m.getPersistentData().getString(DATA);
        if (s.isEmpty()) {
            return out;
        }
        try {
            for (JsonElement el : JsonParser.parseString(s).getAsJsonArray()) {
                JsonObject o = el.getAsJsonObject().deepCopy();
                String kind = o.get("kind").getAsString();
                o.remove("kind");
                if (Threats.KINDS.contains(kind)) {
                    out.add(new Threats.Ability(kind, o));
                }
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] abilities of {} could not be read: {}", m.getType().getDescriptionId(), e.toString());
        }
        return out;
    }

    private static State state(Mob m) {
        State s = STATES.get(m.getUUID());
        if (s == null) {
            List<Threats.Ability> abs = read(m);
            if (abs.isEmpty()) {
                return null;
            }
            s = new State(abs);
            STATES.put(m.getUUID(), s);
            // minions made before the game was saved belong to this summoner still
            if (m.level() instanceof ServerLevel level && abs.stream().anyMatch(a -> a.kind().equals("summon"))) {
                for (Mob o : level.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(48), x -> x.getTags().contains(MINION))) {
                    if (o.getPersistentData().hasUUID(OWNER) && o.getPersistentData().getUUID(OWNER).equals(m.getUUID())) {
                        s.minions.add(o);
                    }
                }
            }
        }
        return s;
    }

    private static Player nearest(Mob m, double range) {
        Predicate<net.minecraft.world.entity.Entity> who = anyPlayer ? EntitySelector.NO_SPECTATORS : EntitySelector.NO_CREATIVE_OR_SPECTATOR;
        return m.level().getNearestPlayer(m.getX(), m.getY(), m.getZ(), range, who);
    }

    // ------------------------------------------------------------------ arming (when it joins a level)

    /** Sets up what a creature has to be told each time it is put into a level: where it belongs, and that an ambusher lies still. */
    static void arm(Mob m) {
        List<Threats.Ability> abs = read(m);
        if (abs.isEmpty()) {
            return;
        }
        int[] h = m.getPersistentData().getIntArray(HOME);
        BlockPos home = h.length == 3 ? new BlockPos(h[0], h[1], h[2]) : m.blockPosition();
        for (Threats.Ability a : abs) {
            switch (a.kind()) {
                case "defend" -> {
                    m.restrictTo(home, Math.max(4, a.integer("radius", 24)));
                    if (m instanceof PathfinderMob pm) {
                        m.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(pm, 1.0));
                    }
                }
                case "ambush" -> {
                    if (!m.getTags().contains(AWAKE)) {
                        m.setNoAi(true);
                    }
                }
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ the timed part

    /** One step of the abilities of a creature that has some ({@code now} counts ticks; a creature's own timers only compare it with itself). */
    public static void step(Mob m, long now) {
        if (!(m.level() instanceof ServerLevel level) || !m.isAlive()) {
            return;
        }
        State s = state(m);
        if (s == null) {
            return;
        }
        for (int i = 0; i < s.abilities.size(); i++) {
            Threats.Ability a = s.abilities.get(i);
            switch (a.kind()) {
                case "summon" -> summon(level, m, s, i, a, now);
                case "aura" -> aura(m, a, now);
                case "enrage" -> enrage(level, m, a);
                case "ambush" -> ambush(level, m, a);
                case "defend" -> defend(m, a);
                default -> {
                }
            }
        }
    }

    private static void summon(ServerLevel level, Mob m, State s, int i, Threats.Ability a, long now) {
        int every = Math.max(20, a.integer("every", 200));
        if (s.next[i] == 0) {
            s.next[i] = now + a.integer("delay", every / 2);
            return;
        }
        if (now < s.next[i]) {
            return;
        }
        Player target = nearest(m, Math.max(4, a.num("range", 24)));
        if (target == null || m.isNoAi()) {
            s.next[i] = now + 20; // nobody to fight: it waits, and tries again soon
            return;
        }
        s.minions.removeIf(x -> !x.isAlive() || x.isRemoved());
        int room = Math.max(1, a.integer("max", 3)) - s.minions.size();
        s.next[i] = now + every;
        if (room <= 0) {
            return;
        }
        if (s.minion[i] == null) {
            JsonObject spec = a.args().deepCopy();
            Threats.Guard g = Threats.parseGuard(spec, "none");
            s.minion[i] = new Threats.Guard(g.type(), g.count(), g.health(), g.damage(), g.effects(), g.attributes(), g.equipment(), g.nbt(), g.name(), g.drops(), g.loot(),
                    g.abilities().stream().filter(x -> !x.kind().equals("summon")).toList()); // a minion does not summon in its turn
        }
        int made = 0;
        for (int n = 0; n < Math.max(1, Math.min(a.integer("count", 1), room)); n++) {
            for (int tries = 0; tries < 12; tries++) {
                BlockPos at = m.blockPosition().offset(m.getRandom().nextInt(7) - 3, m.getRandom().nextInt(3) - 1, m.getRandom().nextInt(7) - 3);
                if (at.distSqr(m.blockPosition()) < 2) {
                    continue;
                }
                Mob minion = Threats.create(level, s.minion[i], at, true);
                if (minion == null) {
                    return; // an unknown creature has already been reported
                }
                if (!level.noCollision(minion) || level.containsAnyLiquid(minion.getBoundingBox()) && !minion.isInWaterOrBubble() && !m.isInWaterOrBubble()) {
                    minion.discard();
                    continue;
                }
                minion.getPersistentData().putUUID(OWNER, m.getUUID());
                level.addFreshEntity(minion);
                minion.setTarget(target);
                s.minions.add(minion);
                made++;
                break;
            }
        }
        if (made > 0) {
            level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 14, 0.5, 0.6, 0.5, 0.02);
            level.playSound(null, m.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0f, 1.0f);
        }
    }

    private static void aura(Mob m, Threats.Ability a, long now) {
        if (now % 20 > 4) { // the steps come every fifth tick: once a second is enough
            return;
        }
        double r = Math.max(1, a.num("radius", 8));
        List<String> fx = a.strings("effects");
        for (Player p : m.level().getEntitiesOfClass(Player.class, m.getBoundingBox().inflate(r), x -> (anyPlayer || !x.isCreative() && !x.isSpectator()) && x.distanceToSqr(m) <= r * r)) {
            Threats.applyEffects(p, fx, Math.max(20, a.integer("ticks", 60)), true);
        }
    }

    private static void enrage(ServerLevel level, Mob m, Threats.Ability a) {
        if (m.getTags().contains(ENRAGED) || m.getHealth() > m.getMaxHealth() * a.num("below", 0.5)) {
            return;
        }
        m.addTag(ENRAGED);
        Threats.applyEffects(m, a.strings("effects"), 24000, true);
        if (a.args().has("attributes") && a.args().get("attributes").isJsonArray()) {
            JsonArray arr = a.args().getAsJsonArray("attributes");
            Threats.applyAttributes(m, Threats.parseAttributes(arr), m.getType().getDescriptionId());
            m.setHealth(Math.min(m.getMaxHealth(), m.getHealth()));
        }
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 8, 0.4, 0.3, 0.4, 0.0);
        level.playSound(null, m.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    private static void ambush(ServerLevel level, Mob m, Threats.Ability a) {
        if (!m.isNoAi() || m.getTags().contains(AWAKE)) {
            return;
        }
        Player p = nearest(m, Math.max(2, a.num("radius", 8)));
        if (p != null) {
            wake(level, m, p);
        }
    }

    /** Only a creature that has the "ambush" ability is woken by a blow; one made motionless by its data (NoAI) stays so. */
    static boolean isAmbusher(Mob m) {
        State s = state(m);
        if (s == null) {
            return false;
        }
        for (Threats.Ability a : s.abilities) {
            if (a.kind().equals("ambush")) {
                return true;
            }
        }
        return false;
    }

    private static void wake(ServerLevel level, Mob m, LivingEntity who) {
        m.setNoAi(false);
        m.addTag(AWAKE);
        if (who instanceof Player p && (anyPlayer || !p.isCreative() && !p.isSpectator())) {
            m.setTarget(p);
        }
        level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, m.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.0f, 0.7f);
    }

    private static void defend(Mob m, Threats.Ability a) {
        int[] h = m.getPersistentData().getIntArray(HOME);
        if (h.length != 3) {
            return;
        }
        double r = Math.max(4, a.integer("radius", 24));
        if (m.distanceToSqr(h[0] + 0.5, h[1], h[2] + 0.5) <= r * r) {
            return;
        }
        // the chase ends at the edge of what it guards
        m.setTarget(null);
        if (!m.getNavigation().moveTo(h[0] + 0.5, h[1], h[2] + 0.5, 1.2)) {
            m.getMoveControl().setWantedPosition(h[0] + 0.5, h[1], h[2] + 0.5, 1.0);
        }
    }

    // ------------------------------------------------------------------ the events

    @SubscribeEvent
    public void joined(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && e.getEntity() instanceof Mob m && m.getTags().contains(TAG)) {
            arm(m);
        }
    }

    @SubscribeEvent
    public void left(EntityLeaveLevelEvent e) {
        if (!e.getLevel().isClientSide() && e.getEntity() instanceof Mob m && !STATES.isEmpty()) {
            STATES.remove(m.getUUID());
        }
    }

    /** Counters for the lab: how many ticks of creatures with abilities were seen and how many steps were run. */
    static volatile int seen;
    static volatile int ran;

    @SubscribeEvent
    public void tick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Mob m && !m.level().isClientSide() && m.getTags().contains(TAG)) {
            seen++;
            if ((m.tickCount + m.getId()) % 5 == 0) {
                ran++;
                try {
                    step(m, m.tickCount);
                } catch (RuntimeException ex) {
                    // a description that cannot be carried out (a mod's creature without something it needs, a value that makes no sense) must not stop the game
                    DeutschQuest.LOGGER.warn("[rogue] the abilities of {} stopped: {}", m.getType().getDescriptionId(), ex.toString());
                    m.removeTag(TAG);
                }
            }
        }
    }

    /** "alert": when a creature with the ability turns to a player, the other creatures of the mission near it do. */
    @SubscribeEvent
    public void target(LivingChangeTargetEvent e) {
        if (alerting || !(e.getEntity() instanceof Mob m) || m.level().isClientSide() || !(e.getNewTarget() instanceof Player p) || !m.getTags().contains(TAG)) {
            return;
        }
        if (!anyPlayer && (p.isCreative() || p.isSpectator())) {
            return;
        }
        State s = state(m);
        if (s == null) {
            return;
        }
        for (Threats.Ability a : s.abilities) {
            if (!a.kind().equals("alert")) {
                continue;
            }
            double r = Math.max(2, a.num("radius", 24));
            alerting = true;
            try {
                for (Mob o : m.level().getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(r),
                        x -> x != m && x.isAlive() && !x.isNoAi() && x.getTarget() == null && (x.getTags().contains("dq_guard") || x.getTags().contains(MINION)) && x.distanceToSqr(m) <= r * r)) {
                    o.setTarget(p);
                }
            } finally {
                alerting = false;
            }
        }
    }

    /** "onhit" and the waking of an ambusher that is hit. */
    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide() || !(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (victim instanceof Mob sleeper && sleeper.isNoAi() && sleeper.getTags().contains(TAG) && !sleeper.getTags().contains(AWAKE) && isAmbusher(sleeper)) {
            wake(level, sleeper, e.getSource().getEntity() instanceof LivingEntity a ? a : null);
        }
        if (e.getAmount() > 0 && victim instanceof Player && e.getSource().getEntity() instanceof Mob m && m.getTags().contains(TAG)) {
            State s = state(m);
            if (s == null) {
                return;
            }
            for (Threats.Ability a : s.abilities) {
                if (a.kind().equals("onhit") && level.random.nextDouble() < a.num("chance", 1.0)) {
                    Threats.applyEffects(victim, a.strings("effects"), Math.max(20, a.integer("ticks", 100)), true);
                }
            }
        }
    }

    /** "summon" with {@code bind}: the minions go with their summoner. */
    @SubscribeEvent
    public void died(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.level().isClientSide() || !m.getTags().contains(TAG)) {
            return;
        }
        State s = state(m);
        if (s == null || !(m.level() instanceof ServerLevel level)) {
            return;
        }
        for (Threats.Ability a : s.abilities) {
            if (a.kind().equals("summon") && a.flag("bind", true)) {
                for (Mob o : s.minions) {
                    if (o.isAlive()) {
                        level.sendParticles(ParticleTypes.POOF, o.getX(), o.getY() + 0.5, o.getZ(), 6, 0.2, 0.3, 0.2, 0.02);
                        o.discard();
                    }
                }
                s.minions.clear();
            }
        }
    }

    /** What drops: nothing for a creature marked so, and the extra items of a creature that has a list of them. */
    @SubscribeEvent
    public void drops(LivingDropsEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide() || !(v instanceof Mob m)) {
            return;
        }
        if (m.getTags().contains(NO_DROPS)) {
            e.getDrops().clear();
        }
        String loot = m.getPersistentData().getString(LOOT);
        if (loot.isEmpty()) {
            return;
        }
        try {
            for (JsonElement el : JsonParser.parseString(loot).getAsJsonArray()) {
                JsonObject o = el.getAsJsonObject();
                if (v.level().random.nextDouble() >= (o.has("chance") ? o.get("chance").getAsDouble() : 1.0)) {
                    continue;
                }
                int min = o.has("min") ? o.get("min").getAsInt() : 1;
                int max = Math.max(min, o.has("max") ? o.get("max").getAsInt() : min);
                ItemStack stack = Threats.parseItem(o.get("item").getAsString());
                if (stack == null) {
                    continue;
                }
                stack.setCount(Math.min(stack.getMaxStackSize(), min + v.level().random.nextInt(max - min + 1)));
                e.getDrops().add(new ItemEntity(v.level(), v.getX(), v.getY(), v.getZ(), stack));
            }
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.warn("[rogue] the loot of {} could not be read: {}", v.getType().getDescriptionId(), ex.toString());
        }
    }

    @SubscribeEvent
    public void experience(LivingExperienceDropEvent e) {
        if (e.getEntity().getTags().contains(NO_DROPS)) {
            e.setDroppedExperience(0);
        }
    }

    /** The minions a summoner has now (for tests). */
    static int minionsOf(Mob m) {
        State s = STATES.get(m.getUUID());
        if (s == null) {
            return 0;
        }
        s.minions.removeIf(x -> !x.isAlive() || x.isRemoved());
        return s.minions.size();
    }
}
