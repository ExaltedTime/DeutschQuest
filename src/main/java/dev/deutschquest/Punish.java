package dev.deutschquest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Pattern;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;

/**
 * A wrong answer summons a hostile "Nachhilfe-Monster" (tutoring monster) carrying the word you missed as its name.
 * The pool of monsters is discovered automatically from every installed mod (all hostile ground mobs that pass the
 * safety filters), so mobs from big content mods join in without any per-mod code.
 * Defeating the monster shows you the missed word again.
 */
public final class Punish {
    public static final String TAG = "dq_punish";
    private static final Random RNG = new Random();
    private static final Pattern DANGEROUS_NAME = Pattern.compile("boss|bomb|explo|kamikaze|nuke|tnt|creeper|wither|dragon|warden|titan|colossus|giant");

    /**
     * Mob variants that exist only for another mob's own logic (summoned minions, "not despawn" copies, half of a pair), aquatic mobs that would
     * flop around on land, and mini-bosses with their own world warnings. They are never used, unless {@code punishAllow} lists them. {@code *} matches any text.
     */
    private static final List<String> BUILT_IN_BLOCK = List.of(
            "born_in_chaos_v1:*_not_despawn", "born_in_chaos_v1:*_minion", "born_in_chaos_v1:*_assistant", "born_in_chaos_v1:siamese_*",
            "born_in_chaos_v1:dark_vortex", "born_in_chaos_v1:scarlet_persecutor",
            "cataclysm:lionfish", "cataclysm:urchinkin", "cataclysm:symbiocto", "cataclysm:deepling_angler",
            // Alex's Caves: radioactive/explosive or mining-machine mobs and ones that need their own cave to behave
            "alexscaves:nucleeper", "alexscaves:gumbeeper", "alexscaves:boundroid_winch", "alexscaves:mine_guardian", "alexscaves:radgill",
            // Terramity: decoys are helper entities; Cult of Azazel and Piglet Structures have scripted encounters
            "terramity:decoy", "netherman:*", "piglet_structures:*", "summoners:*", "bloxysstructures:*");

    private record Candidate(EntityType<?> type, float health, String ns) {}

    /** True if the id equals a pattern or fits one with {@code *} wildcards (for example {@code somemod:*} or {@code somemod:*_minion}). */
    public static boolean matches(Iterable<String> patterns, String id) {
        for (String pat : patterns) {
            if (pat.equals(id)) {
                return true;
            }
            if (pat.indexOf('*') >= 0) {
                String regex = java.util.Arrays.stream(pat.split("\\*", -1)).map(Pattern::quote).collect(java.util.stream.Collectors.joining(".*"));
                if (id.matches(regex)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Candidates sorted into rough strength tiers: 0 mild, 1 medium, 2 strong. */
    private static final List<List<Candidate>> TIERS = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private static final Map<UUID, Integer> WRONG_STREAK = new HashMap<>();
    /** monster entity uuid to {owner player uuid, word id or label, spawn millis} */
    private static final Map<UUID, Object[]> ACTIVE = new HashMap<>();

    private Punish() {}

    // ================================================================== discovery of monsters

    /** Called once when the server has started: finds every suitable hostile mob, vanilla and modded. */
    public static void discover(MinecraftServer server) {
        for (List<Candidate> t : TIERS) {
            t.clear();
        }
        ServerLevel world = server.overworld();
        Map<String, Integer> perNs = new java.util.TreeMap<>();
        int rejected = 0;
        Map<String, List<String>> why = new java.util.LinkedHashMap<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            try {
                boolean allowed = matches(Settings.punishAllow, id.toString());
                if (type.getCategory() != MobCategory.MONSTER && !allowed) {
                    continue;
                }
                if (!allowed && DANGEROUS_NAME.matcher(id.getPath()).find()) {
                    why.computeIfAbsent("name filter (boss/bomb/creeper/wither/dragon/warden/giant…)", k -> new ArrayList<>()).add(id.toString());
                    continue;
                }
                if (!allowed && (matches(Settings.punishBlocklist, id.toString()) || matches(BUILT_IN_BLOCK, id.toString()))) {
                    why.computeIfAbsent("blocklist (settings.json or built-in list for variants)", k -> new ArrayList<>()).add(id.toString());
                    continue;
                }
                Entity e = type.create(world);
                if (!(e instanceof Mob h) || (!allowed && (!(e instanceof Monster) || e instanceof FlyingMob || e instanceof WaterAnimal))) {
                    if (e != null) {
                        e.discard();
                    }
                    why.computeIfAbsent(e == null ? "could not be created" : "flying or water mob, or not a Monster class", k -> new ArrayList<>()).add(id.toString());
                    rejected++;
                    continue;
                }
                if (h instanceof net.minecraft.world.entity.monster.Slime slime) {
                    slime.setSize(2, true); // the size they are spawned with, so the tier matches the real fight
                }
                float hp = h.getMaxHealth();
                boolean hasDamage = h.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);
                float dmg = hasDamage ? (float) h.getAttributeValue(Attributes.ATTACK_DAMAGE) : 3f;
                h.discard();
                if (!allowed && (hp > Settings.punishMaxHealth || hp <= 0 || dmg > 12f)) {
                    why.computeIfAbsent("too strong (health > " + (int) Settings.punishMaxHealth + " or damage > 12)", k -> new ArrayList<>()).add(id + "(" + (int) hp + " HP, " + (int) dmg + " dmg)");
                    rejected++;
                    continue;
                }
                if (!Settings.punishModMobs && !id.getNamespace().equals("minecraft")) {
                    continue;
                }
                int tier = hp <= 14 ? 0 : hp <= 26 ? 1 : 2;
                TIERS.get(tier).add(new Candidate(type, hp, id.getNamespace()));
                perNs.merge(id.getNamespace(), 1, Integer::sum);
            } catch (RuntimeException ex) {
                why.computeIfAbsent("error while creating it", k -> new ArrayList<>()).add(id.toString());
                rejected++; // a mob that cannot even be created off-world is not a candidate
            }
        }
        DeutschQuest.LOGGER.info("Punishment monsters: {} mild, {} medium, {} strong ({} rejected) from {}",
                TIERS.get(0).size(), TIERS.get(1).size(), TIERS.get(2).size(), rejected, perNs);
        why.forEach((reason, ids) -> DeutschQuest.LOGGER.info("Punishment monsters excluded ({}): {}", reason, ids));
        for (int t = 0; t < TIERS.size(); t++) {
            final int tier = t;
            DeutschQuest.LOGGER.info("Punishment tier {} ({}): {}", t, new String[] {"mild", "medium", "strong"}[t],
                    TIERS.get(tier).stream().map(c -> String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(c.type())).replace("minecraft:", "") + "(" + (int) c.health() + ")").toList());
        }
        if (Boolean.getBoolean("deutschquest.selftest")) {
            selfTest(world);
        }
    }

    /** Development aid: really spawn every candidate once to prove the spawning code works with it. */
    private static void selfTest(ServerLevel world) {
        int ok = 0;
        List<String> failed = new ArrayList<>();
        BlockPos at = world.getSharedSpawnPos().above(2);
        for (List<Candidate> tier : TIERS) {
            for (Candidate c : tier) {
                try {
                    Entity e = c.type().create(world);
                    e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    if (e instanceof Mob m) {
                        m.setNoAi(true);
                        m.setPersistenceRequired();
                    }
                    e.addTag(TAG);
                    if (world.addFreshEntity(e)) {
                        ok++;
                    } else {
                        failed.add(BuiltInRegistries.ENTITY_TYPE.getKey(c.type()).toString());
                    }
                    e.discard();
                } catch (RuntimeException ex) {
                    failed.add(BuiltInRegistries.ENTITY_TYPE.getKey(c.type()) + " (" + ex.getClass().getSimpleName() + ")");
                }
            }
        }
        DeutschQuest.LOGGER.info("SELFTEST punishment monsters spawned: {} ok, {} failed {}", ok, failed.size(), failed);
    }

    // ================================================================== punishing

    public static void onCorrect(ServerPlayer p) {
        WRONG_STREAK.remove(p.getUUID());
    }

    public static void forget(UUID id) {
        WRONG_STREAK.remove(id);
        ACTIVE.values().removeIf(a -> a[0].equals(id));
    }

    /** A question was answered wrong. {@code label} is shown as the monster's name (the word you missed). */
    public static void onWrong(ServerPlayer p, PlayerData d, String label) {
        int streak = WRONG_STREAK.merge(p.getUUID(), 1, Integer::sum);
        int level = d.punishLevel < 0 ? Settings.punishLevel : d.punishLevel;   // 0 off, 1 mild, 2 normal, 3 hard
        if (level <= 0 || p.isCreative() || p.isSpectator() || Minigames.active(p.getUUID())) {
            return;
        }
        ServerLevel world = p.serverLevel();
        long mine = ACTIVE.values().stream().filter(a -> a[0].equals(p.getUUID())).count(); // no cap: every wrong answer summons one
        int tier = Math.min(Math.min(streak - 1, level - 1), 2);
        if (world.getDifficulty() == Difficulty.PEACEFUL || TIERS.get(0).isEmpty() && TIERS.get(1).isEmpty() && TIERS.get(2).isEmpty()) {
            fallback(p, streak, world.getDifficulty() == Difficulty.PEACEFUL ? "Frieden-Schwierigkeit: keine Monster" : "keine passenden Monster gefunden");
            return;
        }
        // try up to four different candidates: one broken modded mob must not turn the punishment into a mere potion effect
        for (int attempt = 0; attempt < 4; attempt++) {
            Candidate c = pick(tier);
            if (c == null) {
                break;
            }
            if (spawn(p, world, c, label, mine == 0 && level >= 3 && streak >= 3 ? 1 : 0)) {
                return;
            }
            String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(c.type()));
            DeutschQuest.LOGGER.warn("Punishment monster {} could not be spawned; trying another one", id);
            if (FAILURES.merge(id, 1, Integer::sum) >= 2) {
                TIERS.forEach(t -> t.remove(c)); // a candidate that fails twice is dropped for this session
            }
        }
        DeutschQuest.LOGGER.warn("No punishment monster could be spawned for {} (difficulty {}); using the potion effect instead", p.getGameProfile().getName(), world.getDifficulty());
        fallback(p, streak, "kein Monster konnte erscheinen, siehe Log");
    }

    /** True for a tutoring monster this session does not know (loaded from a chunk saved earlier): it must not stay. */
    public static boolean isStray(Entity e) {
        return e.getTags().contains(TAG) && !ACTIVE.containsKey(e.getUUID());
    }

    private static final Map<String, Integer> FAILURES = new HashMap<>();

    /** Monsters that survived a restart or a crash are not tracked any more and would stay forever: remove them. Called once the server has started. */
    public static void cleanLeftovers(MinecraftServer server) {
        int n = 0;
        for (ServerLevel w : server.getAllLevels()) {
            for (Entity e : w.getAllEntities()) {
                if (e.getTags().contains(TAG) && !ACTIVE.containsKey(e.getUUID())) {
                    e.discard();
                    n++;
                }
            }
        }
        if (n > 0) {
            DeutschQuest.LOGGER.info("Removed {} leftover tutoring monsters from an earlier session", n);
        }
    }

    private static Candidate pick(int tier) {
        for (int t = tier; t >= 0; t--) {
            List<Candidate> list = TIERS.get(t);
            if (list.isEmpty()) {
                continue;
            }
            // mods first half of the time so their mobs actually show up
            List<Candidate> modded = list.stream().filter(c -> !c.ns().equals("minecraft")).toList();
            if (!modded.isEmpty() && RNG.nextBoolean()) {
                return modded.get(RNG.nextInt(modded.size()));
            }
            return list.get(RNG.nextInt(list.size()));
        }
        return null;
    }

    private static boolean spawn(ServerPlayer p, ServerLevel world, Candidate c, String label, int extra) {
        BlockPos at = findSpot(p, world, (int) Math.ceil(c.type().getDimensions().height));
        if (at == null) {
            return false;
        }
        for (int i = 0; i <= extra; i++) {
            Entity e = c.type().create(world);
            if (e == null) {
                return false;
            }
            if (e instanceof net.minecraft.world.entity.monster.Slime slime) {
                slime.setSize(2, true); // slimes and magma cubes start tiny (1 HP); size 2 is a fair fight and splits into small ones when killed
            }
            e.moveTo(at.getX() + 0.5 + i, at.getY(), at.getZ() + 0.5, RNG.nextFloat() * 360f, 0f);
            e.setCustomName(Component.literal("Nachhilfe: " + label).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            e.setCustomNameVisible(true);
            e.setGlowingTag(true);
            e.addTag(TAG);
            if (e instanceof Mob m) {
                m.setPersistenceRequired();
                widenFollowRange(m);
                m.setTarget(p);
            }
            ACTIVE.put(e.getUUID(), new Object[] {p.getUUID(), label, System.currentTimeMillis()}); // before joining, so the stray check below knows it
            if (!world.addFreshEntity(e)) {
                ACTIVE.remove(e.getUUID());
                return false;
            }
        }
        String mobName = c.type().getDescription().getString();
        String where = describe(p, at);
        String count = extra > 0 ? " (2×)" : "";
        p.sendSystemMessage(Msg.bi("✘ Falsch! Ein Nachhilfe-Monster (" + mobName + count + ") ist erschienen: " + where + ". Es will dir das Wort beibringen: ",
                "Wrong! A tutoring monster (" + mobName + count + ") appeared: " + where + ". It will teach you the word: ", ChatFormatting.RED)
                .append(Component.literal(label).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        DeutschQuest.LOGGER.info("Punishment monster {} spawned for {} at {} {} {} ({})", BuiltInRegistries.ENTITY_TYPE.getKey(c.type()), p.getGameProfile().getName(), at.getX(), at.getY(), at.getZ(), where);
        Msg.sound(p, net.minecraft.sounds.SoundEvents.ELDER_GUARDIAN_CURSE, 1.0f);
        return true;
    }

    /** "12 Blöcke nördlich, bei X 120, Y 64, Z -35": where the monster is, relative to the player. */
    private static String describe(ServerPlayer p, BlockPos at) {
        double dx = at.getX() + 0.5 - p.getX();
        double dz = at.getZ() + 0.5 - p.getZ();
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        // 0° = south (+z), 90° = east (+x), 180° = north (-z), 270° = west (-x)
        double ang = (Math.toDegrees(Math.atan2(dx, dz)) + 360) % 360;
        String[] byAngle = {"südlich", "südöstlich", "östlich", "nordöstlich", "nördlich", "nordwestlich", "westlich", "südwestlich"};
        String dir = dist < 2 ? "direkt neben dir" : byAngle[(int) Math.round(ang / 45.0) % 8];
        return (dist < 2 ? dir : dist + " Blöcke " + dir) + ", bei X " + at.getX() + ", Y " + at.getY() + ", Z " + at.getZ();
    }

    private static BlockPos findSpot(ServerPlayer p, ServerLevel world, int height) {
        // first the usual ring around the player, then closer in, then (last resort) right next to them
        double[][] rings = {{7, 10}, {5, 8}, {3, 5}, {2, 3}};
        for (double[] ring : rings) {
            for (int attempt = 0; attempt < 20; attempt++) {
                double angle = RNG.nextDouble() * Math.PI * 2;
                double dist = ring[0] + RNG.nextDouble() * (ring[1] - ring[0]);
                BlockPos base = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY(), p.getZ() + Math.sin(angle) * dist);
                for (int dy = 6; dy >= -8; dy--) {
                    BlockPos b = base.above(dy);
                    if (world.getBlockState(b.below()).isCollisionShapeFullBlock(world, b.below()) && world.getBlockState(b).isAir()
                            && world.getBlockState(b.above()).isAir() && world.getFluidState(b).isEmpty() && headroom(world, b, Math.min(height, 13))) {
                        return b;
                    }
                }
            }
        }
        return null;
    }

    /** Enough free air above the spot for the mob's height (a giant is 12 blocks tall and would otherwise stand inside trees or ceilings). */
    private static boolean headroom(ServerLevel world, BlockPos b, int height) {
        for (int i = 2; i < height; i++) {
            if (!world.getBlockState(b.above(i)).getCollisionShape(world, b.above(i)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Peaceful difficulty or no spot: a harmless penalty instead. */
    private static void fallback(ServerPlayer p, int streak, String why) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100 + 40 * Math.min(streak, 4), 1));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        p.sendSystemMessage(Msg.bi("✘ Falsch: kurz geschwächt und langsam (" + why + ").", "Wrong: briefly weakened and slowed (" + why + ").", ChatFormatting.RED));
    }

    // ================================================================== lifecycle

    /** Called every second: removes monsters that have been around for too long or whose owner left. */
    public static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        ACTIVE.entrySet().removeIf(en -> {
            Entity e = null;
            for (ServerLevel w : server.getAllLevels()) {
                e = w.getEntity(en.getKey());
                if (e != null) {
                    break;
                }
            }
            boolean ownerOnline = server.getPlayerList().getPlayer((UUID) en.getValue()[0]) != null;
            if (e == null || e.isRemoved()) {
                return true;
            }
            if (!ownerOnline || now - (Long) en.getValue()[2] > Settings.punishSeconds * 1000L) {
                e.discard();
                return true;
            }
            if (e instanceof Mob m && e.level() instanceof ServerLevel sl) {
                ServerPlayer owner = server.getPlayerList().getPlayer((UUID) en.getValue()[0]);
                if (owner != null) {
                    keepChasing(m, owner, sl);
                }
            }
            return false;
        });
    }

    /** Mobs normally notice a player only within their follow range (about 16-40 blocks); a tutoring monster must find its player wherever they are. */
    private static void widenFollowRange(Mob m) {
        var inst = m.getAttribute(Attributes.FOLLOW_RANGE);
        if (inst != null) {
            inst.setBaseValue(Math.max(inst.getBaseValue(), 128.0));
        }
    }

    /** Called every second: re-target the owner, walk towards them, and bring the monster back if it is hopelessly far away or in another dimension. */
    private static void keepChasing(Mob m, ServerPlayer owner, ServerLevel level) {
        if (owner.level() != level) {
            return; // the owner changed dimension: the monster is removed on expiry
        }
        widenFollowRange(m);
        if (!owner.isCreative() && !owner.isSpectator() && m.getTarget() != owner) {
            m.setTarget(owner);
        }
        double dist = m.distanceTo(owner);
        if (dist > 48) {
            BlockPos spot = findSpot(owner, level, (int) Math.ceil(m.getBbHeight()));
            if (spot != null) {
                m.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, m.getYRot(), 0f);
                m.getNavigation().stop();
            }
        } else if (dist > 4 && m.getNavigation().isDone()) {
            m.getNavigation().moveTo(owner, 1.15);
        }
    }

    /** A punishment monster died. */
    public static void onKilled(ServerPlayer killer, LivingEntity monster) {
        Object[] a = ACTIVE.remove(monster.getUUID());
        if (a == null) {
            return;
        }
        killer.giveExperiencePoints(8);
        killer.sendSystemMessage(Msg.bi("✔ Besiegt! Merk dir das Wort: ", "Defeated! Remember the word: ", ChatFormatting.GREEN)
                .append(Component.literal((String) a[1]).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
    }
}
