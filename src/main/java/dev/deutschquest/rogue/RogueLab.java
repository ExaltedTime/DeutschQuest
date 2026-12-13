package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonParser;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Development aid (only with -Ddq.test=true, operators only): the toolkit of {@link Threats} and {@link Abilities} in the real game, over real ticks. The self-test cannot
 * do this (creatures added in a tick are not visible to queries until the next ones, and nothing ticks while it runs), so this goes in steps with time between them:
 * <pre>start - poke - check - kill - check2 - clean</pre>
 * {@code start} begins a real mission (a desert pyramid) and sets one creature of each kind around the landing; {@code poke} does what a fight would do; the checks
 * log PASS or FAIL for what the creatures did by themselves meanwhile.
 */
public final class RogueLab {
    private RogueLab() {}

    private static final List<String> LOG = new ArrayList<>();
    private static ServerLevel level;
    private static Mob summoner;
    private static Mob leader;
    private static Mob follower1;
    private static Mob follower2;
    private static Mob sleeper;
    private static Mob aura;
    private static Mob biter;
    private static Mob enraged;
    private static Mob dropper;
    private static Mob defender;
    private static double speed0;
    private static BlockPos deathAt;
    private static BlockPos defenderHome;
    private static double defenderFar;
    private static int pokedSleeper;
    private static int pokedDefender;
    private static int pokedEnraged;
    private static boolean checked;
    private static BlockPos startPos;
    private static BlockPos auraAt;

    private static void check(boolean ok, String what) {
        String line = (ok ? "[rogue-lab] PASS " : "[rogue-lab] FAIL ") + what;
        LOG.add(line);
        DeutschQuest.LOGGER.info(line);
    }

    private static Threats.Guard guard(String type, Threats.Ability... a) {
        return new Threats.Guard(type, 1, 1.0, 1.0, List.of()).withAbilities(a);
    }

    /**
     * A creature of the spec standing a few blocks from the player in the given direction (degrees), on the ground there. Terrain differs from run to run (a cliff,
     * a valley), so of eight directions starting with the one asked for, the first whose ground is within three blocks of the player's height is taken.
     */
    private static Mob put(ServerPlayer p, Threats.Guard g, double distance, double degrees) {
        BlockPos at = null;
        for (int k = 0; k < 8 && at == null; k++) {
            double a = Math.toRadians(degrees + k * 45);
            BlockPos f = Ground.floor(level, (int) (p.getX() + Math.cos(a) * distance), (int) (p.getZ() + Math.sin(a) * distance), p.blockPosition().getY());
            if (f != null && Math.abs(f.getY() - p.blockPosition().getY()) <= 3) {
                at = f;
            }
        }
        Mob m = Threats.create(level, g, at != null ? at : p.blockPosition(), false);
        if (m == null) {
            check(false, "the creature " + g.type() + " could be made");
            return null;
        }
        level.addFreshEntity(m);
        return m;
    }

    /** True if the creature has had the ticks it needs since the given count, or is no longer there (then the check reports it). */
    private static boolean ticking(Mob m, int need, int since) {
        return m == null || !m.isAlive() || m.tickCount >= since + need;
    }

    private static String describe(String name, Mob m, int need, int since) {
        return m == null ? name + " none" : name + " " + (m.isAlive() ? "" : "DEAD ") + "+" + (m.tickCount - since) + "/" + need + " at " + m.blockPosition().toShortString() + (m.isNoAi() ? " noai" : "");
    }

    public static String start(ServerPlayer p) {
        LOG.clear();
        if (Missions.inRun(p.getUUID())) {
            Missions.end(p, Missions.End.RECOVER);
        }
        Abilities.anyPlayer = true; // the player of the rig is in creative mode
        String err = Missions.start(p, new Missions.Offer("minecraft:desert_pyramid", "Wüstenpyramide", Missions.Type.LOOT, 1, "minecraft"));
        if (err != null) {
            return "[rogue-lab] the mission could not start: " + err;
        }
        level = (ServerLevel) p.level();
        startPos = p.blockPosition();
        // a summoner: every 40 ticks two silverfish, at most three, as long as a player is within 40 blocks
        summoner = put(p, new Threats.Guard("minecraft:zombie", 1, 1.0, 1.0, List.of()).withName("Beschwörer").withGear("mainhand", "minecraft:iron_sword").withAbilities(Threats.ab("summon", "type", "minecraft:silverfish", "count", 2,
                "every", 40, "delay", 20, "max", 3, "range", 40, "bind", true, "name", "Helfer", "health", 2.0, "effects", List.of("minecraft:speed:1"))), 9, 0);
        // three zombies (shooters would hit one another, and those would then turn on each other, as they do in the game); only the first can see far, the other two are told by it
        leader = put(p, guard("minecraft:zombie", Threats.ab("alert", "radius", 40)), 14, 90);
        follower1 = put(p, new Threats.Guard("minecraft:zombie", 1, 1, 1, List.of()).withAttribute("minecraft:generic.follow_range", "set", 1.0), 15, 95);
        follower2 = put(p, new Threats.Guard("minecraft:zombie", 1, 1, 1, List.of()).withAttribute("minecraft:generic.follow_range", "set", 1.0), 15, 85);
        // an ambusher far away
        sleeper = put(p, guard("minecraft:husk", Threats.ab("ambush", "radius", 8)), 22, 180);
        // an aura
        aura = put(p, new Threats.Guard("minecraft:wither_skeleton", 1, 1.0, 1.0, List.of(), List.of(), java.util.Map.of(), "{NoAI:1b}", "", "vanilla", List.of(), List.of(Threats.ab("aura", "radius", 12, "effects", List.of("minecraft:darkness:0:100")))), 5, 270);
        auraAt = aura != null ? aura.blockPosition() : null;
        // hits with poison
        biter = put(p, guard("minecraft:spider", Threats.ab("onhit", "effects", List.of("minecraft:poison:0:100"), "chance", 1.0)), 7, 45);
        // becomes angry at three fifths of its health
        enraged = put(p, guard("minecraft:zombie", Threats.ab("enrage", "below", 0.6, "effects", List.of("minecraft:strength:1"), "attributes", JsonParser.parseString("[{\"attribute\":\"minecraft:generic.movement_speed\",\"mul\":1.5}]"))), 6, 135);
        if (enraged != null) {
            speed0 = enraged.getAttributeValue(Attributes.MOVEMENT_SPEED);
        }
        // drops nothing of its own, but two emeralds
        dropper = put(p, new Threats.Guard("minecraft:zombie", 1, 1.0, 1.0, List.of(), List.of(), java.util.Map.of("mainhand", "minecraft:iron_sword", "head", "minecraft:iron_helmet"), "", "", "none",
                List.of(new Threats.Loot("minecraft:emerald", 2, 2, 1.0)), List.of()), 8, 225);
        // stays near where it stands
        defender = put(p, guard("minecraft:zombie", Threats.ab("defend", "radius", 6)), 10, 315);
        if (defender != null) {
            defenderHome = defender.blockPosition();
            check(defender.hasRestriction() && Math.abs(defender.getRestrictRadius() - 6) < 0.5, "a defender is restricted to its radius (" + defender.getRestrictRadius() + ")");
        }
        check(summoner != null && leader != null && sleeper != null && aura != null && biter != null && enraged != null && dropper != null, "all creatures of the lab stand");
        check(sleeper != null && sleeper.isNoAi(), "the ambusher lies still from the start");
        return "[rogue-lab] started";
    }

    public static String poke(ServerPlayer p) {
        if (level == null || leader == null) {
            return "[rogue-lab] not started";
        }
        pokedSleeper = sleeper.tickCount;
        pokedDefender = defender.tickCount;
        pokedEnraged = enraged.tickCount;
        // the leader notices the player
        leader.setTarget(p);
        // (checked at once: a melee creature drops a target that is a player in creative mode a moment later, as the game does)
        check(follower1.getTarget() == p && follower2.getTarget() == p, "the leader's call reached the others (" + follower1.getTarget() + ", " + follower2.getTarget() + ")");
        // the spider hits (the hit is posted as the game would post it)
        p.removeAllEffects();
        MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, p.damageSources().mobAttack(biter), 1f));
        check(p.hasEffect(MobEffects.POISON), "the hit puts its effect on the player");
        // the zombie loses half its health
        enraged.setHealth(enraged.getMaxHealth() * 0.4f);
        // the ambusher is carried next to the player
        sleeper.teleportTo(p.getX() + 3, p.getY(), p.getZ());
        // the dropper dies
        deathAt = dropper.blockPosition();
        dropper.kill();
        // the defender is carried far from its place, with a target
        defenderFar = Math.sqrt(defender.distanceToSqr(defenderHome.getX() + 0.5, defenderHome.getY(), defenderHome.getZ() + 0.5));
        BlockPos far = Ground.floor(level, defenderHome.getX() + 12, defenderHome.getZ(), defenderHome.getY());
        if (far != null) {
            defender.teleportTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5);
            defender.setTarget(p);
            defenderFar = Math.sqrt(defender.distanceToSqr(defenderHome.getX() + 0.5, defenderHome.getY(), defenderHome.getZ() + 0.5));
        }
        return "[rogue-lab] poked";
    }

    public static String check(ServerPlayer p) {
        if (level == null) {
            return "[rogue-lab] not started";
        }
        if (checked) {
            return "[rogue-lab] already checked";
        }
        // the creatures only tick when their chunk does, and the rig's server is slow: wait until they have had their ticks (a creature that is gone is not waited for)
        if (ticking(summoner, 200, 0) && ticking(sleeper, 60, pokedSleeper) && ticking(defender, 100, pokedDefender) && ticking(enraged, 20, pokedEnraged) && ticking(aura, 40, 0)) {
            // ready
        } else {
            String w = "[rogue-lab] waiting for ticks: " + describe("summoner", summoner, 200, 0) + ", " + describe("ambusher", sleeper, 60, pokedSleeper) + ", " + describe("defender", defender, 100, pokedDefender) + ", "
                    + describe("enraged", enraged, 20, pokedEnraged) + ", " + describe("aura", aura, 40, 0);
            DeutschQuest.LOGGER.info(w);
            return w;
        }
        checked = true;
        DeutschQuest.LOGGER.info("[rogue-lab] state: {}, {}, {}, {}, {}, {}, {}, {}", describe("summoner", summoner, 0, 0), describe("leader", leader, 0, 0), describe("follower", follower1, 0, 0), describe("ambusher", sleeper, 0, 0),
                describe("aura", aura, 0, 0), describe("biter", biter, 0, 0), describe("enraged", enraged, 0, 0), describe("defender", defender, 0, 0));
        DeutschQuest.LOGGER.info("[rogue-lab] diagnostics: ticks seen {}, steps run {}, summoner tickCount {} alive {} pos {} noAi {}, enraged tickCount {} health {}/{} tags {}, player {}", Abilities.seen, Abilities.ran, summoner.tickCount, summoner.isAlive(),
                summoner.blockPosition().toShortString(), summoner.isNoAi(), enraged.tickCount, enraged.getHealth(), enraged.getMaxHealth(), enraged.getTags(), p.blockPosition().toShortString());
        check(Abilities.minionsOf(summoner) >= 1 && Abilities.minionsOf(summoner) <= 3, "the summoner has made minions, not more than its maximum (" + Abilities.minionsOf(summoner) + ")");
        int tagged = 0;
        int named = 0;
        int quick = 0;
        for (var e : level.getAllEntities()) {
            if (e instanceof Mob m && m.getTags().contains(Abilities.MINION)) {
                tagged++;
                named += m.hasCustomName() && "Helfer".equals(m.getCustomName().getString()) ? 1 : 0;
                quick += m.hasEffect(MobEffects.MOVEMENT_SPEED) ? 1 : 0;
                check(m.getTags().contains(Abilities.NO_DROPS) && m.getPersistentData().hasUUID(Abilities.OWNER) && m.getPersistentData().getUUID(Abilities.OWNER).equals(summoner.getUUID()), "a minion belongs to its summoner and drops nothing");
                check(m.getMaxHealth() > 15.9 && m.getMaxHealth() < 16.1, "the minion's health is the silverfish's 8 times the spec's factor 2 (" + m.getMaxHealth() + ")");
            }
        }
        check(tagged >= 1 && named == tagged && quick == tagged, "the minions carry the name and the effect of the spec (" + tagged + " minions, " + named + " named, " + quick + " with speed)");
        check(!sleeper.isNoAi() && sleeper.getTags().contains(Abilities.AWAKE), "the ambusher woke when the player came close");
        DeutschQuest.LOGGER.info("[rogue-lab] aura: alive {} noAi {} now {} placed {} ticks {}; player now {} started {}", aura.isAlive(), aura.isNoAi(), aura.blockPosition().toShortString(), auraAt == null ? "-" : auraAt.toShortString(), aura.tickCount,
                p.blockPosition().toShortString(), startPos.toShortString());
        check(p.hasEffect(MobEffects.DARKNESS) && aura.isNoAi(), "the aura puts its effect on the player standing near it (" + (int) Math.sqrt(aura.distanceToSqr(p)) + " blocks)");
        check(enraged.getTags().contains(Abilities.ENRAGED) && enraged.hasEffect(MobEffects.DAMAGE_BOOST), "the creature became enraged and has the effect");
        check(enraged.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed0 * 1.4, "the rage raised the speed (" + speed0 + " -> " + enraged.getAttributeValue(Attributes.MOVEMENT_SPEED) + ")");
        int emeralds = 0;
        int other = 0;
        java.util.List<String> otherItems = new ArrayList<>();
        // what a creature drops lies where it died (the check runs in the tick of the death); things lying further off came from elsewhere (the terrain) and are only told
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(deathAt).inflate(10))) {
            if (it.distanceToSqr(deathAt.getX() + 0.5, deathAt.getY(), deathAt.getZ() + 0.5) > 9) {
                DeutschQuest.LOGGER.info("[rogue-lab] an item that is not from the creature: {} x{} at {}", it.getItem().getItem().getDescriptionId(), it.getItem().getCount(), it.blockPosition().toShortString());
            } else if (it.getItem().is(Items.EMERALD)) {
                emeralds += it.getItem().getCount();
            } else {
                other++;
                otherItems.add(it.getItem().getItem().getDescriptionId() + " x" + it.getItem().getCount() + " at " + it.blockPosition().toShortString());
            }
        }
        check(emeralds == 2 && other == 0, "the creature that drops nothing of its own left two emeralds and nothing else (" + emeralds + " emeralds, " + other + " other " + otherItems + ", death at " + deathAt.toShortString() + ")");
        double now = Math.sqrt(defender.distanceToSqr(defenderHome.getX() + 0.5, defenderHome.getY(), defenderHome.getZ() + 0.5));
        check(now < defenderFar - 3, "the defender went back towards its place (" + (int) defenderFar + " -> " + (int) now + " blocks)");
        return "[rogue-lab] checked";
    }

    public static String kill() {
        if (summoner == null) {
            return "[rogue-lab] not started";
        }
        summoner.kill();
        return "[rogue-lab] the summoner is dead";
    }

    public static String check2() {
        int alive = 0;
        for (var e : level.getAllEntities()) {
            if (e instanceof Mob m && m.getTags().contains(Abilities.MINION) && m.isAlive()) {
                alive++;
            }
        }
        check(alive == 0, "with the summoner dead its minions are gone (" + alive + " left)");
        return "[rogue-lab] checked again";
    }

    /** Starts a mission of the structure, closes the game's side of it as a restart would, takes it up again and closes it: the run must come back in its own arena. */
    public static String resume(ServerPlayer p, String id) {
        Vanilla.Site site = Vanilla.byId(id);
        if (site == null) {
            return "[rogue-lab] " + id + " is not a vanilla structure of the table";
        }
        Missions.quiet = true;
        try {
            if (Missions.inRun(p.getUUID())) {
                Missions.end(p, Missions.End.ABORT);
            }
        } finally {
            Missions.quiet = false;
        }
        Camp.teleportHome(p);
        p.getInventory().clearContent();
        String err = Missions.start(p, new Missions.Offer(site.id(), site.title(), Missions.Type.LOOT, site.tier(), "minecraft"));
        check(err == null, id + " started (" + err + ")");
        if (err != null) {
            return "[rogue-lab] failed";
        }
        var key = p.level().dimension();
        check(key.equals(Dims.arenaOf(site.realm())), id + " runs in " + Dims.arenaOf(site.realm()).location().getPath() + " (" + key.location().getPath() + ")");
        Missions.forgetAll();
        check(!Missions.inRun(p.getUUID()), "(the game was closed)");
        boolean back = Missions.resume(p);
        Missions.Run st = Missions.RUNS.get(p.getUUID());
        check(back && st != null && st.key.equals(key) && p.level().dimension().equals(key), id + " is taken up again in " + key.location().getPath());
        var arena = (ServerLevel) p.level();
        check(st != null && st.cache != null && arena.getBlockState(st.cache).is(net.minecraft.world.level.block.Blocks.CHEST), "its chest is still in the structure");
        check(arena.getWorldBorder().getSize() < 2000, "the border is set again (" + (int) arena.getWorldBorder().getSize() + ")");
        Missions.quiet = true;
        try {
            Missions.end(p, Missions.End.ABORT);
        } finally {
            Missions.quiet = false;
        }
        check(Camp.inCamp(p.level()) && !Missions.inRun(p.getUUID()), "closing it brings the player to the camp");
        return "[rogue-lab] resumed " + id;
    }

    /** The End: a fall into the void ends the run like any death (in a test world as an abort). */
    public static String voidStart(ServerPlayer p) {
        Missions.quiet = true;
        try {
            if (Missions.inRun(p.getUUID())) {
                Missions.end(p, Missions.End.ABORT);
            }
        } finally {
            Missions.quiet = false;
        }
        Camp.teleportHome(p);
        p.getInventory().clearContent();
        String err = Missions.start(p, new Missions.Offer("minecraft:end_city", "Endstadt", Missions.Type.LOOT, 4, "minecraft"));
        check(err == null, "end_city started (" + err + ")");
        if (err != null) {
            return "[rogue-lab] failed";
        }
        p.teleportTo(p.getX(), -66, p.getZ());
        return "[rogue-lab] the player was put under the world";
    }

    public static String voidCheck(ServerPlayer p) {
        check(Camp.inCamp(p.level()) && !Missions.inRun(p.getUUID()) && p.isAlive(), "after the fall the player is alive in the camp and the run is closed (" + p.level().dimension().location().getPath() + ")");
        return "[rogue-lab] checked the fall";
    }

    public static String clean(ServerPlayer p) {
        Abilities.anyPlayer = false;
        if (Missions.inRun(p.getUUID())) {
            Missions.end(p, Missions.End.RECOVER);
        }
        level = null;
        checked = false;
        summoner = leader = follower1 = follower2 = sleeper = aura = biter = enraged = dropper = defender = null;
        return "[rogue-lab] cleaned";
    }
}
