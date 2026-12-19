package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.datafixers.util.Pair;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Lore;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Expeditions. Each one is a fresh dimension that is thrown away afterwards: the structure to find is located in unvisited land, the player is dropped some
 * distance away with only the loadout, and nothing asks a question. The run ends with the objective done and a return through the extraction stone (loot is
 * safe then), with an abort at the stone (loot is safe, no reward) or with death (loadout and loot are gone, the gear left in camp is untouched).
 */
public final class Missions {
    public static final Set<UUID> TELEPORTING = ConcurrentHashMap.newKeySet();

    public enum Type {
        LOOT("Beute sichern"), HUNT("Jagdziel erlegen");

        public final String label;

        Type(String label) {
            this.label = label;
        }
    }

    /** One job on the board. */
    public record Offer(String site, String title, Type type, int tier, String mod) {
        public String code() {
            return site + "|" + type.name() + "|" + tier;
        }
    }

    public enum End { SUCCESS, ABORT, DEATH, RECOVER }

    public static final class Run {
        public UUID player;
        public ResourceKey<Level> key;
        public Offer offer;
        public BlockPos center;
        public BoundingBox box;
        public BlockPos extract;
        public double half;
        public float facing;
        public BlockPos cache;
        public net.minecraft.world.level.ChunkPos startChunk;
        /** The structure (or the points of interest) is set down on land of any kind, not in its home biome: the places that do not belong where they stand. */
        public boolean anyTerrain;
        public int intel;
        public int need;
        final Set<BlockPos> opened = new HashSet<>();
        public UUID target;
        public String targetName = "";
        public String targetType = "";
        public boolean done;
        // the campaign (all empty or null for a test mission picked from the list of structures)
        public dev.deutschquest.campaign.Lead lead;
        public dev.deutschquest.campaign.Recovery recovery;
        public dev.deutschquest.campaign.Family.Variant variant;
        public String family = "";
        public String runId = "";
        public long seed;
        public int danger = 1;
        public String reward = "";
        public double healthScale = 1.0;
        public double damageScale = 1.0;
        public boolean waveUsed;
        public final List<Place> sites = new ArrayList<>();
        public List<Objectives.Obj> objectives = new ArrayList<>();
        /** Keys of the clues found on the way (committed when the expedition succeeds). */
        public final Set<String> found = new java.util.LinkedHashSet<>();
        public int channel;
        public End channelHow = End.SUCCESS;
        public net.minecraft.world.phys.Vec3 channelAt = net.minecraft.world.phys.Vec3.ZERO;
        public float channelHealth;
        /** The middle of the fenced area (the structure's middle for one structure, the region's middle for an exploration). */
        public BlockPos borderCenter;
    }

    /** A place of an expedition: a structure (or one of several in an exploration) with its box; {@code role} says what it is for ("main", "clue", "loot"). */
    public record Place(String id, BoundingBox box, BlockPos center, String role, ChunkPos chunk) {}

    public static final Map<UUID, Run> RUNS = new ConcurrentHashMap<>();
    /** Menus that wait for the client to finish loading the land after a change of dimension: {seconds left, task}, per player. */
    private static final Map<UUID, Object[]> LATER = new ConcurrentHashMap<>();

    /** Runs {@code task} in {@code seconds} seconds if the player is still online (menus right after a change of dimension would pause the game before the land has arrived). */
    /** Seconds left in which a just arrived player hovers, because the client may start walking before the ground it stands on has arrived. */
    private static final Map<UUID, Integer> HOLD = new HashMap<>();

    /** Arrival on an expedition: the player hovers for a few seconds (until the land has loaded on the client) and cannot be hurt by a fall or by anything else meanwhile. */
    static void arrive(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 160, 4, false, false, false));
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 300, 0, false, false, false));
        p.fallDistance = 0;
        p.setDeltaMovement(0, 0, 0);
        p.setNoGravity(true);
        HOLD.put(p.getUUID(), 4);
    }

    /** Lets go of a player held by {@link #arrive}; also used at login, since the flag is saved with the player. */
    public static void release(ServerPlayer p) {
        HOLD.remove(p.getUUID());
        if (p.isNoGravity()) {
            p.setNoGravity(false);
        }
    }

    static void later(ServerPlayer p, int seconds, Runnable task) {
        LATER.put(p.getUUID(), new Object[] {seconds, task});
    }

    private Missions() {}

    public static boolean inRun(UUID id) {
        return RUNS.containsKey(id);
    }

    public static boolean inRunDimension(net.minecraft.world.entity.Entity e) {
        return Dims.isRun(e.level().dimension());
    }

    // ------------------------------------------------------------------ the board

    private record Site(String id, String title, int tier, String mod) {}

    private static List<Site> sitesCache;

    /** The structures of other mods are not offered for now (their danger levels were all over the place); they come back one mod at a time, each with its own table. Set to true to bring the old pool back. */
    static final boolean MOD_MISSIONS = false;

    /** Every vanilla structure as a mission target (a loot job; the type is chosen when it is put on the board). */
    public static List<Offer> vanillaSites() {
        List<Offer> out = new ArrayList<>();
        for (Vanilla.Site v : Vanilla.ALL) {
            out.add(new Offer(v.id(), v.title(), Type.LOOT, v.tier(), "minecraft"));
        }
        return out;
    }

    /** Which structures can be mission targets: all of vanilla's that this world has (and, if {@link #MOD_MISSIONS}, those of other mods with a story entry that the overworld generator can place). */
    private static synchronized List<Site> sites(MinecraftServer server) {
        if (sitesCache != null) {
            return sitesCache;
        }
        List<Site> out = new ArrayList<>();
        Registry<Structure> reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Vanilla.Site v : Vanilla.ALL) {
            if (reg.containsKey(new ResourceLocation(v.id()))) {
                out.add(new Site(v.id(), v.title(), v.tier(), "minecraft"));
            } else {
                DeutschQuest.LOGGER.warn("[rogue] the structure {} does not exist in this world", v.id());
            }
        }
        if (MOD_MISSIONS) {
            ServerLevel ow = server.overworld();
            Set<Holder<Biome>> possible = ow.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
            for (var e : Lore.BY_TRIGGER.entrySet()) {
                if (!e.getKey().startsWith("structure:") || e.getKey().startsWith("structure:minecraft:")) {
                    continue;
                }
                String id = e.getKey().substring("structure:".length());
                ResourceLocation rl = ResourceLocation.tryParse(id);
                Structure st = rl == null || e.getValue().isEmpty() ? null : reg.get(rl);
                if (st == null || st.biomes().stream().noneMatch(possible::contains)) {
                    continue;
                }
                Lore.Entry le = e.getValue().get(0);
                out.add(new Site(id, le.title(), tierOf(id), le.mod()));
            }
        }
        sitesCache = out;
        DeutschQuest.LOGGER.info("[rogue] {} structures can be mission targets", out.size());
        return out;
    }

    /** A rough danger tier for a structure: known deep or boss sites are higher, small ruins lower, everything else by a stable hash. */
    static int tierOf(String id) {
        String p = id.substring(id.indexOf(':') + 1);
        String all = id;
        int base;
        if (all.startsWith("minecraft:")) {
            base = switch (p) {
                case "ancient_city", "end_city", "stronghold" -> 4;
                case "mansion", "monument", "fortress", "bastion_remnant" -> 3;
                case "jungle_pyramid", "desert_pyramid", "pillager_outpost", "mineshaft", "trail_ruins" -> 2;
                default -> 1;
            };
        } else {
            base = 1 + Math.floorMod(id.hashCode(), 3);
        }
        for (String w : new String[] {"boss", "castle", "citadel", "fortress", "lair", "palace", "temple", "cathedral", "sanctum", "tower", "dungeon", "ruins_of"}) {
            if (p.contains(w)) {
                base++;
                break;
            }
        }
        if (id.startsWith("cataclysm:")) {
            base = Math.max(base, 3);
        }
        return Math.max(1, Math.min(4, base));
    }

    /** The board: three jobs, one a tier easier than the camp, one level, one harder. New jobs appear after every expedition. */
    public static List<Offer> offers(MinecraftServer server, RogueData d) {
        List<Site> all = sites(server);
        if (all.isEmpty()) {
            return List.of();
        }
        Random rnd = new Random(d.offerSeed * 31 + 7);
        List<Offer> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        int ct = Math.min(4, d.tier); // the danger tiers stop at 4, however far the camp has grown
        for (int want : new int[] {Math.max(1, ct - 1), ct, Math.min(4, ct + 1)}) {
            List<Site> pool = new ArrayList<>();
            for (Site s : all) {
                if (s.tier() == want && !used.contains(s.id())) {
                    pool.add(s);
                }
            }
            if (pool.isEmpty()) { // no site of that tier: the nearest one
                for (Site s : all) {
                    if (!used.contains(s.id()) && Math.abs(s.tier() - want) <= 1) {
                        pool.add(s);
                    }
                }
            }
            if (pool.isEmpty()) {
                continue;
            }
            Site s = pool.get(rnd.nextInt(pool.size()));
            used.add(s.id());
            out.add(new Offer(s.id(), s.title(), rnd.nextBoolean() ? Type.LOOT : Type.HUNT, Math.max(1, Math.min(4, s.tier())), s.mod()));
        }
        return out;
    }

    /** The picture of a job on a menu card. */
    public static ItemStack iconOf(Offer o) {
        return new ItemStack(o.type() == Type.LOOT ? Items.CHEST : Items.IRON_SWORD);
    }

    /** A readable name for a mod id (its display name if the mod is loaded, otherwise the id). */
    public static String modName(String modId) {
        return net.minecraftforge.fml.ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    // ------------------------------------------------------------------ starting

    /** True while somebody is in one of the expedition dimensions. */
    private static boolean busy(MinecraftServer server) {
        for (ResourceKey<Level> k : Dims.ARENAS) {
            ServerLevel l = server.getLevel(k);
            if (l != null && !l.players().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Starts an expedition. Returns an error text in German, or null on success. */
    public static String start(ServerPlayer p, Offer o) {
        MinecraftServer server = p.server;
        RogueData d = RogueData.get(server);
        RogueData.Rec r = d.of(p.getUUID());
        if (RUNS.containsKey(p.getUUID()) || !r.mission.isEmpty()) {
            return "Du bist schon auf einer Expedition.";
        }
        if (!Camp.inCamp(p.level())) {
            return "Aufbrechen kannst du nur vom Lager aus.";
        }
        Vanilla.Site site = Vanilla.byId(o.site());
        ResourceKey<Level> runKey = Dims.arenaOf(site == null ? Vanilla.Realm.OVERWORLD : site.realm()); // a structure is generated in the dimension it comes from
        ServerLevel arena = server.getLevel(runKey);
        if (arena == null) {
            return "Das Expeditionsgebiet fehlt. Ist das Datenpaket des Mods geladen?";
        }
        if (!RUNS.isEmpty() || busy(server)) {
            return "Das Expeditionsgebiet ist gerade belegt. Warte, bis die andere Expedition zu Ende ist.";
        }
        ResourceLocation rl = ResourceLocation.tryParse(o.site());
        Structure structure = rl == null ? null : server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rl);
        if (structure == null) {
            return "Dieses Ziel gibt es in dieser Welt nicht.";
        }
        long n = ++d.runCounter;
        d.setDirty();
        Run st = new Run();
        st.player = p.getUUID();
        st.key = runKey;
        st.offer = o;
        st.intel = r.intel.getOrDefault(o.site(), 0);
        try {
            String err = prepare(arena, structure, st);
            if (err != null) {
                wipe(arena);
                return err;
            }
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.error("[rogue] preparing the expedition failed", ex);
            wipe(arena);
            return "Die Expedition konnte nicht vorbereitet werden (siehe Protokoll).";
        }
        st.sites.add(new Place(o.site(), st.box, st.center, "main", st.startChunk));
        int area = st.box.getXSpan() * st.box.getZSpan();
        st.need = o.type() == Type.LOOT ? Math.min(1 + o.tier() / 2 + (o.tier() >= 4 ? 1 : 0), 1 + area / 900) : 0;
        Threats.begin(structure, st.box, o.site());
        if (o.type() == Type.HUNT) {
            spawnTarget(arena, st);
        } else {
            placeCache(arena, st);
        }
        int guards = Threats.place(arena, o.site(), o.tier(), standSpots(arena, st, guardCount(o.site())));
        int wild = Threats.placeWild(arena, o.site(), st.box, st.center, st.half, st.extract);

        // what the player brings: only the loadout; everything else stays safe in camp
        r.away = p.getInventory().save(new ListTag());
        noteEnchants(r, r.loadout);
        p.getInventory().clearContent();
        giveLoadout(p, r.loadout);
        r.loadout = new ListTag();
        if (TestMode.on()) {
            if (p.getInventory().getItem(8).isEmpty()) {
                p.getInventory().setItem(8, TestMode.recallItem());
            } else {
                p.getInventory().add(TestMode.recallItem());
            }
        }
        r.mission = o.code() + "|" + n;
        r.runs++;
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(20f);
        p.removeAllEffects();
        if (st.intel >= 1) {
            giveCompass(p, st.key, st.center);
        }
        buildExtraction(arena, st);
        RUNS.put(p.getUUID(), st);
        persist(p, st);
        Dims.mark(server, st.key, true);
        TELEPORTING.add(p.getUUID());
        try {
            p.teleportTo(arena, st.extract.getX() + 0.5, st.extract.getY() + 1, st.extract.getZ() + 0.5, st.facing, 5f);
        } finally {
            TELEPORTING.remove(p.getUUID());
        }
        // the client is still loading the land: a menu now would pause the game before the ground arrives, and a fall through not yet loaded ground must not hurt
        arrive(p);
        int wolves = Companions.bring(p, arena, st);
        later(p, 3, () -> brief(p, st));
        DeutschQuest.LOGGER.info("[rogue] expedition {} started: {} {} tier {} (intel {}), structure box {}, border {}, {} guards, {} outside, {} wolves", n, o.type(), o.site(), o.tier(), st.intel, st.box, 2 * st.half, guards, wild, wolves);
        return null;
    }

    /** The box of a structure start moved to where the structure really stands (see {@link #settle}), for a structure that is lowered after its start was made. */
    static BoundingBox settledBox(ServerLevel arena, String siteId, BoundingBox box) {
        if (!RELOCATED.contains(siteId)) {
            return box;
        }
        BlockPos c = box.getCenter();
        int ground = arena.getHeight(Heightmap.Types.OCEAN_FLOOR, c.getX(), c.getZ());
        int dy = ground - 91;
        return Math.abs(dy) > 1 ? new BoundingBox(box.minX(), box.minY() + dy, box.minZ(), box.maxX(), box.maxY() + dy, box.maxZ()) : box;
    }

    /** Starts the expedition of a lead (or the recovery of lost equipment). Returns an error text in German, or null on success. */
    public static String startLead(ServerPlayer p, dev.deutschquest.campaign.Lead lead, dev.deutschquest.campaign.Family f, dev.deutschquest.campaign.Recovery rec) {
        MinecraftServer server = p.server;
        RogueData d = RogueData.get(server);
        RogueData.Rec r = d.of(p.getUUID());
        if (RUNS.containsKey(p.getUUID()) || !r.mission.isEmpty()) {
            return "Du bist schon auf einer Expedition.";
        }
        if (!Camp.inCamp(p.level())) {
            return "Aufbrechen kannst du nur vom Lager aus.";
        }
        Vanilla.Realm realm = switch (f.realm()) {
            case "nether" -> Vanilla.Realm.NETHER;
            case "end" -> Vanilla.Realm.END;
            default -> Vanilla.Realm.OVERWORLD;
        };
        ResourceKey<Level> runKey = Dims.arenaOf(realm);
        ServerLevel arena = server.getLevel(runKey);
        if (arena == null) {
            return "Das Expeditionsgebiet fehlt. Ist das Datenpaket des Mods geladen?";
        }
        if (!RUNS.isEmpty() || busy(server)) {
            return "Das Expeditionsgebiet ist gerade belegt. Warte, bis die andere Expedition zu Ende ist.";
        }
        Random rnd = new Random(lead.seed);
        long n = ++d.runCounter;
        d.setDirty();
        Run st = new Run();
        st.player = p.getUUID();
        st.key = runKey;
        st.lead = lead;
        st.family = f.id();
        st.variant = f.variant(lead.variant);
        st.runId = "R" + n + "-" + Long.toHexString(lead.seed & 0xFFFFFF);
        st.seed = lead.seed;
        st.danger = f.danger();
        st.reward = f.reward();
        double countF = st.variant.scale() * switch (f.id()) {
            case "mine" -> 0.7;
            case "igloo" -> 0.65;
            default -> f.isExplore() ? 0.6 : 1.0;
        };
        if (rec != null) {
            st.recovery = rec;
            st.healthScale = rec.healthScale();
            st.damageScale = rec.damageScale();
            countF *= 1.0 + 0.15 * rec.failures;
            rec.activeRun = st.runId;
        }
        st.anyTerrain = "any".equals(f.region());
        String siteId = f.isBoss() ? (f.id().equals("dragon") ? "minecraft:end_city" : "minecraft:fortress") : f.isExplore() ? f.pois().get(0).site() : f.sites().get(rnd.nextInt(f.sites().size()));
        st.offer = new Offer(siteId, f.title(), Type.LOOT, Math.max(1, Math.min(4, f.danger())), "minecraft");
        Structure structure = null;
        try {
            String err;
            if (f.isBoss()) {
                err = Boss.prepare(arena, f, rnd, st);
            } else if (f.isExplore()) {
                err = Regions.prepare(arena, f, rnd, st);
            } else {
                ResourceLocation rl = ResourceLocation.tryParse(siteId);
                structure = rl == null ? null : server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rl);
                if (structure == null) {
                    return "Dieses Ziel gibt es in dieser Welt nicht.";
                }
                err = prepare(arena, structure, st);
                if (err == null) {
                    st.sites.add(new Place(siteId, st.box, st.center, "main", st.startChunk));
                    Threats.begin(structure, st.box, siteId);
                }
            }
            if (err != null) {
                wipe(arena);
                return err;
            }
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.error("[campaign] preparing the expedition failed", ex);
            wipe(arena);
            return "Die Expedition konnte nicht vorbereitet werden (siehe Protokoll).";
        }
        // the jobs, then the creatures
        Random jobs = new Random(lead.seed ^ 0xA5A5A5L);
        if (rec != null) {
            st.objectives = new ArrayList<>();
            st.objectives.add(new Objectives.Obj("recover", "recovery", Math.max(1, rec.outstanding.size()), true));
        } else {
            st.objectives = Objectives.plan(st.variant, jobs);
            for (String g : lead.guarantees) {
                String flag = g.replace("_if_missing", "");
                switch (flag) {
                    case "contact" -> st.objectives.add(new Objectives.Obj("rescue", "witness", 1, false));
                    case "security" -> st.objectives.add(new Objectives.Obj("investigate", "markings", 1, false));
                    case "blueprint" -> st.objectives.add(new Objectives.Obj("recover", "plan", 1, false));
                    case "portal_component" -> st.objectives.add(new Objectives.Obj("recover", "component", 1, false));
                    case "survey" -> st.objectives.add(new Objectives.Obj("recover", "survey", 1, false));
                    default -> { }
                }
            }
        }
        st.objectives.add(new Objectives.Obj("extract", "", 1, false));
        if (rec == null) {
            Objectives.rememberOfficer(Campaign.state(p.server), lead.seed);
            Objectives.setup(arena, st, jobs);
        }
        List<Mob> guards = new ArrayList<>();
        int placed = 0;
        for (Place pl : st.sites) {
            if (f.isBoss()) {
                break; // the creature of a boss fight is the objective itself
            }
            Threats.Plan plan = Threats.scaled(Threats.plan(pl.id()), countF, st.healthScale, st.damageScale);
            int want = 0;
            for (Threats.Guard g : plan.guards()) {
                want += Math.max(0, g.count());
            }
            placed += Threats.place(arena, plan, st.offer.tier(), standSpots(arena, pl.box(), pl.center(), want));
            guards.addAll(Threats.lastGuards);
        }
        if (st.variant != null && ("caravan".equals(st.variant.id()) || "abandoned".equals(st.variant.id()))) {
            for (Mob m : guards) { // a golden helmet keeps piglins neutral (vanilla): the caravan's people trade, they do not fight
                if (m instanceof net.minecraft.world.entity.monster.piglin.Piglin) {
                    m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_HELMET));
                    m.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0f);
                }
            }
        }
        Threats.Plan wildPlan = f.isBoss() ? new Threats.Plan("", false, List.of(), List.of()) : f.isExplore() ? Regions.wildPlan(f.region()) : Threats.plan(siteId);
        int wild = Threats.placeWild(arena, Threats.scaled(wildPlan, countF, st.healthScale, st.damageScale), st.box, st.borderCenter, st.half, st.extract);
        if (rec != null) {
            Recoveries.deploy(arena, st, guards, jobs);
        }

        r.away = p.getInventory().save(new ListTag());
        noteEnchants(r, r.loadout);
        p.getInventory().clearContent();
        giveLoadout(p, r.loadout);
        r.loadout = new ListTag();
        if (TestMode.on()) {
            if (p.getInventory().getItem(8).isEmpty()) {
                p.getInventory().setItem(8, TestMode.recallItem());
            } else {
                p.getInventory().add(TestMode.recallItem());
            }
        }
        r.mission = "lead|" + lead.id + "|" + n;
        r.runs++;
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(20f);
        p.removeAllEffects();
        giveCompass(p, st.key, st.center);
        buildExtraction(arena, st);
        RUNS.put(p.getUUID(), st);
        persist(p, st);
        Dims.mark(server, st.key, true);
        TELEPORTING.add(p.getUUID());
        try {
            p.teleportTo(arena, st.extract.getX() + 0.5, st.extract.getY() + 1, st.extract.getZ() + 0.5, st.facing, 5f);
        } finally {
            TELEPORTING.remove(p.getUUID());
        }
        arrive(p);
        int wolves = Companions.bring(p, arena, st);
        later(p, 3, () -> Campaign.brief(p, st));
        DeutschQuest.LOGGER.info("[campaign] expedition {} started: {} / {} lead {} seed {} attempt {}, {} places, border {}, {} guards, {} outside, {} wolves{}", n, f.id(), lead.variant, lead.id, lead.seed, lead.attempts,
                st.sites.size(), 2 * st.half, placed, wild, wolves, rec != null ? ", recovery " + rec.id + " (" + rec.outstanding.size() + " stacks owed)" : "");
        return null;
    }

    /**
     * Sets the arena up for one mission: finds untouched land whose biome suits the structure, lets the structure be generated there by the normal world generator
     * (the arena generator is told where its start is), fences the area with the world border and picks the landing place at its edge. Returns an error text or null.
     */
    static String prepare(ServerLevel arena, Structure structure, Run st) {
        ChunkGenerator gen = arena.getChunkSource().getGenerator();
        java.util.function.Predicate<Holder<Biome>> fits = b -> structure.biomes().contains(b);
        // a structure of the Nether or the End has no biome in this land: it is set down anywhere that the ground allows
        Set<Holder<Biome>> possible = gen.getBiomeSource().possibleBiomes();
        boolean homeBiome = !st.anyTerrain && structure.biomes().stream().anyMatch(possible::contains);
        Random rnd = st.seed != 0 ? new Random(st.seed) : new Random();
        StructureStart start = null;
        long t0 = System.currentTimeMillis();
        for (int attempt = 0; attempt < 12 && start == null && (attempt == 0 || System.currentTimeMillis() - t0 < 12_000); attempt++) {
            BlockPos origin = new BlockPos((rnd.nextInt(500_000) - 250_000) & ~15, 64, (rnd.nextInt(500_000) - 250_000) & ~15);
            ChunkPos cp;
            if (homeBiome) {
                Pair<BlockPos, Holder<Biome>> found = arena.findClosestBiome3d(fits, origin, attempt < 2 ? 1200 : attempt < 5 ? 2400 : 4800, 64, 64);
                if (found == null) {
                    continue;
                }
                cp = new ChunkPos(found.getFirst());
            } else {
                cp = new ChunkPos(origin);
            }
            StructureStart s = structure.generate(arena.registryAccess(), gen, gen.getBiomeSource(), arena.getChunkSource().randomState(), arena.getStructureManager(), arena.getSeed(), cp, 0, arena,
                    homeBiome && attempt < 5 ? fits : b -> true);
            if (s.isValid()) {
                start = s;
            }
        }
        if (start == null) {
            return "Für dieses Ziel wurde kein passendes Gelände gefunden. Versuche es noch einmal.";
        }
        ArenaGenerator.plan(gen, new ArenaGenerator.Plan(structure, start));
        st.startChunk = start.getChunkPos();
        st.box = start.getBoundingBox();
        st.center = st.box.getCenter();
        int span = Math.max(st.box.getXSpan(), st.box.getZSpan());
        st.half = span / 2.0 + 40 + 16 * st.offer.tier();
        st.borderCenter = st.center;
        Dims.border(arena, st.center.getX() + 0.5, st.center.getZ() + 0.5, 2 * st.half);
        arena.getChunk(st.center.getX() >> 4, st.center.getZ() >> 4); // generates the middle of the structure, so the target has ground
        settle(arena, st);
        try {
            Paintings.hang(arena, st.box, 10, rnd);
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] could not hang pictures in {}: {}", st.offer.site(), e.toString());
        }
        if (!spawnPoint(arena, st)) {
            return "Kein sicherer Landeplatz gefunden. Versuche es noch einmal.";
        }
        return null;
    }

    /** Structures that are created at height 90 and only lowered onto the ground (or the sea floor) when their chunk is finished: their start's box is where they were first put, not where they stand. */
    private static final Set<String> RELOCATED = Set.of("minecraft:igloo", "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm", "minecraft:shipwreck", "minecraft:shipwreck_beached", "minecraft:buried_treasure");

    /** Moves the box of a structure that was lowered after its start was made down to where it really stands (to the height of the ground at its middle), so everything that looks inside the box finds it. */
    static void settle(ServerLevel arena, Run st) {
        if (!RELOCATED.contains(st.offer.site())) {
            return;
        }
        int ground = arena.getHeight(Heightmap.Types.OCEAN_FLOOR, st.center.getX(), st.center.getZ()); // the first free block above the ground (or the sea floor)
        int dy = ground - 91; // the structure's own rule: made at y 90, its floor then lies at the ground's top block
        if (Math.abs(dy) > 1) {
            st.box = new BoundingBox(st.box.minX(), st.box.minY() + dy, st.box.minZ(), st.box.maxX(), st.box.maxY() + dy, st.box.maxZ());
            st.center = st.box.getCenter();
        }
    }

    /**
     * The landing place: on the ground near the edge of the fenced area, facing the structure. Where the edge has no ground (the void between End islands, a roofed
     * Nether column with no floor) the search moves inwards, ring by ring, until it finds some.
     */
    private static boolean spawnPoint(ServerLevel arena, Run st) {
        Random rnd = new Random();
        double inner = Math.max(st.box.getXSpan(), st.box.getZSpan()) / 2.0 + 24;
        for (double r = st.half - 14; r >= inner; r -= 14) {
            for (int i = 0; i < 24; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                int x = st.center.getX() + (int) (Math.cos(a) * r);
                int z = st.center.getZ() + (int) (Math.sin(a) * r);
                if (st.box.isInside(x, st.box.minY(), z)) {
                    continue;
                }
                BlockPos g = Ground.floor(arena, x, z, st.center.getY());
                if (g == null) {
                    continue;
                }
                st.extract = g;
                st.facing = (float) (Math.toDegrees(Math.atan2(-(st.center.getX() - x), st.center.getZ() - z)));
                return true;
            }
        }
        return false;
    }

    /** Ends the mission's use of the arena: nothing of it stays (the area is forgotten, creatures are removed, the border is wide again). */
    static void wipe(ServerLevel arena) {
        ArenaGenerator.plan(arena.getChunkSource().getGenerator(), null);
        Threats.end();
        List<net.minecraft.world.entity.Entity> all = new ArrayList<>();
        arena.getAllEntities().forEach(all::add);
        for (net.minecraft.world.entity.Entity e : all) {
            if (!(e instanceof net.minecraft.world.entity.player.Player)) {
                e.discard();
            }
        }
        Dims.border(arena, 0, 0, 59_999_968);
    }

    private static void buildExtraction(ServerLevel run, Run st) {
        BlockPos c = st.extract;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 1; y <= 3; y++) {
                    run.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                run.setBlock(c.offset(x, -1, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
                run.setBlock(c.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        run.setBlock(c, Blocks.LODESTONE.defaultBlockState(), 2);
        for (int[] p : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            run.setBlock(c.offset(p[0], 0, p[1]), Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState(), 2);
            run.setBlock(c.offset(p[0], 1, p[1]), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
        if (st.intel >= 2) {
            BlockPos cp = c.offset(3, 0, 0);
            run.setBlock(cp, Blocks.CHEST.defaultBlockState(), 2);
            if (run.getBlockEntity(cp) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                chest.setItem(0, new ItemStack(Items.BREAD, 8 + 4 * st.offer.tier()));
                chest.setItem(1, new ItemStack(Items.GOLDEN_CARROT, 4));
                chest.setItem(2, healing(2 + st.offer.tier() / 2));
                chest.setItem(3, new ItemStack(Items.ARROW, 16));
            }
        }
    }

    private static ItemStack healing(int n) {
        ItemStack s = new ItemStack(Items.POTION, n);
        net.minecraft.world.item.alchemy.PotionUtils.setPotion(s, net.minecraft.world.item.alchemy.Potions.STRONG_HEALING);
        return s;
    }

    private static void giveCompass(ServerPlayer p, ResourceKey<Level> key, BlockPos target) {
        ItemStack c = new ItemStack(Items.COMPASS);
        CompoundTag t = c.getOrCreateTag();
        t.put("LodestonePos", net.minecraft.nbt.NbtUtils.writeBlockPos(target));
        t.putString("LodestoneDimension", key.location().toString());
        t.putBoolean("LodestoneTracked", false);
        t.putBoolean("dq_compass", true);
        c.setHoverName(Component.literal("Expeditionskompass").withStyle(ChatFormatting.AQUA));
        p.getInventory().add(c);
    }

    /** All jobs done: the compass now points at the extraction stone. */
    static void retarget(ServerPlayer p, Run st) {
        retargetCompass(p, st.extract);
    }

    static void retargetCompass(ServerPlayer p, BlockPos target) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(Items.COMPASS) && s.hasTag() && s.getTag().getBoolean("dq_compass")) {
                s.getTag().put("LodestonePos", net.minecraft.nbt.NbtUtils.writeBlockPos(target));
            }
        }
    }

    private static void giveLoadout(ServerPlayer p, ListTag list) {
        for (Tag el : list) {
            ItemStack s = ItemStack.of((CompoundTag) el);
            if (s.isEmpty()) {
                continue;
            }
            EquipmentSlot slot = LivingEntity.getEquipmentSlotForItem(s);
            if (slot.getType() == EquipmentSlot.Type.ARMOR && p.getItemBySlot(slot).isEmpty()) {
                p.setItemSlot(slot, s);
            } else if (slot == EquipmentSlot.OFFHAND && p.getOffhandItem().isEmpty() && !(s.getItem() instanceof net.minecraft.world.item.BlockItem)) {
                p.setItemSlot(slot, s);
            } else if (!p.getInventory().add(s)) {
                p.drop(s, false);
            }
        }
    }

    private static void noteEnchants(RogueData.Rec r, ListTag loadout) {
        for (Tag el : loadout) {
            ItemStack s = ItemStack.of((CompoundTag) el);
            Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(s);
            if (m.isEmpty() && s.is(Items.ENCHANTED_BOOK)) {
                m = EnchantmentHelper.deserializeEnchantments(net.minecraft.world.item.EnchantedBookItem.getEnchantments(s));
            }
            for (Enchantment e : m.keySet()) {
                ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(e);
                if (id != null && !r.known.contains(id.toString())) {
                    r.experienced.putIfAbsent(id.toString(), s.getDescriptionId());
                }
            }
        }
    }

    private static void brief(ServerPlayer p, Run st) {
        ServerLevel arena = p.server.getLevel(st.key);
        dev.deutschquest.Panel.Builder b = dev.deutschquest.Panel.of(Component.literal(st.offer.title()))
                .sub(Component.literal(st.offer.type().label + "  ·  Stufe " + st.offer.tier()).withStyle(Ui.tierColor(st.offer.tier())));
        if (st.offer.type() == Type.LOOT) {
            b.text(Ui.white("Öffne die Beutetruhe in der Mitte der Anlage" + (st.need > 0 ? " (oder " + st.need + (st.need == 1 ? " Behälter" : " Behälter") + " darin)" : "") + ". Kehre dann zum Rückholstein zurück, dort landest du jetzt."));
        } else {
            b.text(Component.literal("Finde und besiege ").append(Component.translatable(st.targetType)).append(Component.literal(" in der Mitte der Anlage. Kehre dann zum Rückholstein zurück, dort landest du jetzt.")).withStyle(ChatFormatting.WHITE));
        }
        Vanilla.Site vs = Vanilla.byId(st.offer.site());
        if (vs != null && vs.realm() == Vanilla.Realm.NETHER) {
            b.text(Ui.gray("Diese Expedition führt in den Nether: Hitze, Lavameere und Gestein bis zur Decke. Auch der Rückholstein steht auf festem Grund."));
        } else if (vs != null && vs.realm() == Vanilla.Realm.END) {
            b.text(Ui.gray("Diese Expedition führt ins Ende: Die Inseln hängen im Nichts, und wer in die Leere fällt, stirbt."));
        }
        var plan = Threats.plan(st.offer.site());
        List<Threats.Guard> outside = new ArrayList<>();
        plan.wild().forEach(w -> outside.add(w.mob().withCount(w.groups() * w.mob().count())));
        for (var line : List.of(Map.entry("Hier lauern: ", plan.guards()), Map.entry("Draußen im Gelände: ", (List<Threats.Guard>) outside))) {
            net.minecraft.network.chat.MutableComponent danger = Component.literal(line.getKey()).withStyle(ChatFormatting.YELLOW);
            boolean first = true;
            for (Threats.Guard g : line.getValue()) {
                ResourceLocation gid = ResourceLocation.tryParse(g.type());
                if (gid == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(gid)) {
                    continue;
                }
                danger.append(Component.literal(first ? "" : ", ")).append(Component.literal(g.count() + " × ").withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable(BuiltInRegistries.ENTITY_TYPE.get(gid).getDescriptionId()).withStyle(ChatFormatting.WHITE));
                first = false;
            }
            if (!first) {
                b.text(danger);
            }
        }
        String where = "Die Anlage liegt ungefähr in der Mitte des abgesperrten Gebiets.";
        if (arena != null && !Ground.roofed(arena)) {
            int surface = arena.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, st.center).getY();
            if (st.box.maxY() < surface - 6) {
                where += " Sie liegt unter der Erde, etwa auf Höhe " + st.center.getY() + ": Suche einen Eingang oder grabe dich hinunter.";
            } else if (st.box.minY() > surface + 8) {
                where += " Sie liegt hoch über dem Boden.";
            }
        }
        b.text(Ui.gray(where));
        b.text(Ui.gray(st.intel >= 1 || st.center == null ? "Dein Kompass zeigt zur Anlage." : "Ohne Aufklärung hast du keinen Kompass."));
        b.text(Ui.red("Wer stirbt, verliert alles, was er mitgenommen oder gefunden hat. Beute ist erst am Rückholstein sicher. Mit Rechtsklick auf den Stein siehst du, wie weit du bist."));
        b.button("Los", 1);
        dev.deutschquest.Net.panel(p, b.build(), i -> { });
    }

    /** A chest with the mission's loot in the middle of the structure: opening it completes a loot mission, so a structure without chests cannot trap the player. */
    private static void placeCache(ServerLevel arena, Run st) {
        BlockPos at = floorIn(arena, st);
        arena.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
        if (arena.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            String[] tables = {"chests/simple_dungeon", "chests/abandoned_mineshaft", "chests/woodland_mansion", "chests/ancient_city"};
            chest.setLootTable(new ResourceLocation("minecraft", tables[st.offer.tier() - 1]), arena.getRandom().nextLong());
            chest.setCustomName(Component.literal("Expeditionsbeute").withStyle(ChatFormatting.GOLD));
        }
        st.cache = at.immutable();
    }

    // ------------------------------------------------------------------ the hunt

    private static final List<List<String>> TARGETS = List.of(
            List.of("minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:husk"),
            List.of("minecraft:vindicator", "minecraft:pillager", "minecraft:stray", "minecraft:witch"),
            List.of("minecraft:ravager", "minecraft:wither_skeleton", "minecraft:piglin_brute", "minecraft:evoker"),
            List.of("minecraft:ravager", "minecraft:wither_skeleton", "minecraft:evoker", "minecraft:vindicator"));

    private static void spawnTarget(ServerLevel run, Run st) {
        Random rnd = new Random();
        List<String> pool = TARGETS.get(st.offer.tier() - 1);
        String wanted = Threats.huntOf(st.offer.site());
        ResourceLocation wantedId = wanted.isEmpty() ? null : ResourceLocation.tryParse(wanted);
        EntityType<?> type = wantedId != null && BuiltInRegistries.ENTITY_TYPE.containsKey(wantedId) ? BuiltInRegistries.ENTITY_TYPE.get(wantedId)
                : BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(pool.get(rnd.nextInt(pool.size()))));
        var e = type.create(run);
        if (!(e instanceof Mob m)) {
            return;
        }
        BlockPos at = floorIn(run, st);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, rnd.nextFloat() * 360f, 0f);
        m.finalizeSpawn(run, run.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        m.setPersistenceRequired();
        double[] mult = {4, 5, 6, 8};
        var hp = m.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(hp.getBaseValue() * mult[st.offer.tier() - 1]);
            m.setHealth(m.getMaxHealth());
        }
        var dmg = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() * (1 + 0.25 * st.offer.tier()));
        }
        st.targetName = "das Jagdziel in „" + st.offer.title() + "“";
        st.targetType = m.getType().getDescriptionId();
        m.setCustomName(Component.literal("Jagdziel: ").append(Component.translatable(st.targetType)).withStyle(ChatFormatting.DARK_RED));
        m.setCustomNameVisible(true);
        if (st.intel >= 3) {
            m.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
        }
        m.addTag("dq_target");
        run.addFreshEntity(m);
        st.target = m.getUUID();
    }

    /** Air or water: what a chest or a creature may stand in (the sea floor of an underwater structure has water above it). */
    static boolean freeOrWater(ServerLevel run, BlockPos p) {
        var b = run.getBlockState(p);
        return b.isAir() || b.getBlock() == Blocks.WATER;
    }

    /** A standing place inside the structure box nearest its middle: solid floor with two free blocks above; otherwise the surface above the middle. */
    static BlockPos floorIn(ServerLevel run, Run st) {
        BlockPos c = st.center;
        run.getChunk(c.getX() >> 4, c.getZ() >> 4);
        for (int dy = 0; dy < Math.max(1, st.box.getYSpan()); dy++) {
            for (int sign : new int[] {1, -1}) {
                BlockPos p = c.offset(0, sign * dy, 0);
                if (st.box.isInside(p) && !run.getBlockState(p.below()).isAir() && freeOrWater(run, p) && freeOrWater(run, p.above())
                        && run.getBlockState(p.below()).getFluidState().isEmpty()) {
                    return p;
                }
            }
        }
        BlockPos g = Ground.floor(run, c.getX(), c.getZ(), c.getY());
        return g != null ? g : run.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
    }

    /** How many guards a structure's table places in all. */
    private static int guardCount(String site) {
        int n = 0;
        for (Threats.Guard g : Threats.plan(site).guards()) {
            n += Math.max(0, g.count());
        }
        return n;
    }

    /**
     * Places inside the structure where a creature can stand, nearest the middle first and spreading outward (the objective lies in the middle, so that is where
     * the guards gather; the rest of them are met on the way). Water creatures get water if the structure has no dry floor.
     */
    static List<BlockPos> standSpots(ServerLevel run, Run st, int wanted) {
        return standSpots(run, st.box, st.center, wanted);
    }

    static List<BlockPos> standSpots(ServerLevel run, BoundingBox box, BlockPos center, int wanted) {
        List<BlockPos> out = new ArrayList<>();
        if (wanted <= 0) {
            return out;
        }
        Random rnd = new Random(center.asLong());
        double max = Math.max(6, Math.min(Math.max(box.getXSpan(), box.getZSpan()) / 2.0, 30));
        boolean wet = run.getFluidState(center).is(net.minecraft.tags.FluidTags.WATER); // a structure under water is guarded in the water first
        for (int pass = 0; pass < 2 && out.size() < wanted; pass++) {
            for (int tries = 0; tries < wanted * 14 && out.size() < wanted; tries++) {
                double rad = 2 + (double) out.size() / wanted * (max - 2) + rnd.nextDouble() * 4;
                double a = rnd.nextDouble() * Math.PI * 2;
                BlockPos spot = standAt(run, box, center, center.getX() + (int) (Math.cos(a) * rad), center.getZ() + (int) (Math.sin(a) * rad), wet == (pass == 0));
                if (spot != null && out.stream().noneMatch(o -> o.distSqr(spot) < 2)) {
                    out.add(spot);
                }
            }
        }
        if (out.size() < wanted) {
            // the middle of a structure of the Nether or the End can be rock, lava or the void between islands (and a portal ruin often sits in the lava sea): any floor
            // near it and inside its box will do, nearest first
            var near = box.inflatedBy(8);
            int reach = Math.max(box.getXSpan(), box.getZSpan()) / 2 + 8;
            for (int ring = 4; ring <= reach && out.size() < wanted; ring += 4) {
                for (int k = 0; k < 12 && out.size() < wanted; k++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    BlockPos g = Ground.floor(run, center.getX() + (int) (Math.cos(a) * ring), center.getZ() + (int) (Math.sin(a) * ring), center.getY());
                    if (g != null && near.isInside(g) && run.getBlockState(g.below()).getFluidState().isEmpty() && out.stream().noneMatch(o -> o.distSqr(g) < 4)) {
                        out.add(g);
                    }
                }
            }
        }
        if (out.size() < wanted) {
            BlockPos top = run.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, center);
            DeutschQuest.LOGGER.info("[rogue] only {} of {} places found (centre {}, box y {}..{}, wet {}, top there {} {}, ground below {})", out.size(), wanted, center.toShortString(),
                    box.minY(), box.maxY(), wet, top.toShortString(), run.getBlockState(top.below()).getBlock().getDescriptionId(), run.getBlockState(top.below(2)).getBlock().getDescriptionId());
        }
        return out;
    }

    /** A standing place in the column x, z inside the structure's box, found from a little above its middle downward; null if there is none. */
    private static BlockPos standAt(ServerLevel run, BoundingBox box, BlockPos center, int x, int z, boolean water) {
        run.getChunk(x >> 4, z >> 4);
        // (the ground around a small structure lies at or a little below its lowest block, and a snow layer or a carpet is a block of its own: look a few blocks lower)
        for (int y = Math.min(box.maxY(), center.getY() + 10); y >= box.minY() - 4 && y > run.getMinBuildHeight() + 1; y--) {
            BlockPos p = new BlockPos(x, y, z);
            var below = run.getBlockState(p.below());
            var here = run.getBlockState(p);
            var above = run.getBlockState(p.above());
            if (below.getCollisionShape(run, p.below()).isEmpty() || !below.getFluidState().isEmpty()) {
                if (!(water && below.getFluidState().is(net.minecraft.tags.FluidTags.WATER) && here.getFluidState().is(net.minecraft.tags.FluidTags.WATER) && above.getFluidState().is(net.minecraft.tags.FluidTags.WATER))) {
                    continue;
                }
                return p;
            }
            if (!here.getCollisionShape(run, p).isEmpty() || !above.getCollisionShape(run, p.above()).isEmpty() || !here.getFluidState().isEmpty() && !water) {
                continue;
            }
            return p;
        }
        return null;
    }

    // ------------------------------------------------------------------ events during a run

    /** A container was opened inside the structure. */
    public static void onContainerOpened(ServerPlayer p, BlockPos pos) {
        Run st = RUNS.get(p.getUUID());
        if (st != null && st.lead != null && st.key.equals(p.level().dimension())) {
            Objectives.onContainer(p, st, pos);
            return;
        }
        if (st == null || st.done || st.offer.type() != Type.LOOT || !st.key.equals(p.level().dimension())) {
            return;
        }
        if (pos.equals(st.cache)) {
            complete(p, st);
            return;
        }
        if (st.box.isInside(pos) && st.opened.add(pos.immutable())) {
            p.sendSystemMessage(Component.literal("Behälter " + st.opened.size() + " von " + st.need + " geöffnet.").withStyle(ChatFormatting.YELLOW));
            persist(p, st);
            if (st.opened.size() >= st.need) {
                complete(p, st);
            }
        }
    }

    public static void onKill(ServerPlayer killerOrNull, net.minecraft.world.entity.Entity victim) {
        for (Run st : RUNS.values()) {
            if (st.lead != null) {
                ServerPlayer lp = victim.getServer() == null ? null : victim.getServer().getPlayerList().getPlayer(st.player);
                if (lp != null && victim.level().dimension().equals(st.key)) {
                    Objectives.onKill(lp, st, victim);
                }
                continue;
            }
            if (victim.getUUID().equals(st.target) && !st.done) {
                ServerPlayer p = victim.getServer().getPlayerList().getPlayer(st.player);
                if (p != null) {
                    complete(p, st);
                }
            }
        }
    }

    private static void complete(ServerPlayer p, Run st) {
        st.done = true;
        persist(p, st);
        p.sendSystemMessage(Component.literal("✔ Auftrag erfüllt. Kehre jetzt zum Rückholstein zurück, erst dort ist die Beute sicher.").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        retargetCompass(p, st.extract);
    }

    /** Right click on the stone in a campaign run: everything done starts the four-second channel; otherwise the player sees what is open and may give up. */
    private static boolean extractLead(ServerPlayer p, Run st) {
        if (st.channel > 0) {
            return true;
        }
        if (Objectives.verify(p, st)) {
            Objectives.startChannel(p, st, End.SUCCESS);
            return true;
        }
        dev.deutschquest.Panel.Builder pn = dev.deutschquest.Panel.of(Component.literal("Rückholstein")).sub(Ui.yellow("Noch nicht alles erledigt"));
        for (Component line : Objectives.status(p, st)) {
            pn.text(line);
        }
        pn.text(Ui.gray("Wer jetzt zurückkehrt, behält Ausrüstung und Beute, bekommt aber keine Belohnung. Auch dafür musst du vier Sekunden still stehen."));
        pn.button("Abbrechen, zurück ins Lager", 2).button("Weitermachen", 1);
        dev.deutschquest.Net.panel(p, pn.build(), i -> {
            if (i == 0 && RUNS.get(p.getUUID()) == st) {
                Objectives.startChannel(p, st, End.ABORT);
            }
        });
        return true;
    }

    /** Right click on a block of a campaign run (a clue desk, the cauldron). True if it was ours. */
    public static boolean onUse(ServerPlayer p, BlockPos pos) {
        Run st = RUNS.get(p.getUUID());
        return st != null && st.lead != null && st.key.equals(p.level().dimension()) && Objectives.onUse(p, st, pos);
    }

    public static void onBreak(ServerPlayer p, BlockPos pos) {
        Run st = RUNS.get(p.getUUID());
        if (st != null && st.lead != null && st.key.equals(p.level().dimension())) {
            Objectives.onBreak(p, st, pos);
        }
    }

    /** Right click on a creature of a campaign run (a captive). True if it was ours. */
    public static boolean onEntity(ServerPlayer p, net.minecraft.world.entity.Entity e) {
        Run st = RUNS.get(p.getUUID());
        return st != null && st.lead != null && st.key.equals(p.level().dimension()) && Objectives.onEntity(p, st, e);
    }

    /** Right click on the extraction stone. Returns true if the click was ours. */
    public static boolean onExtractionClick(ServerPlayer p, BlockPos pos) {
        Run st = RUNS.get(p.getUUID());
        if (st == null || !st.key.equals(p.level().dimension()) || !pos.equals(st.extract)) {
            return false;
        }
        if (st.lead != null) {
            return extractLead(p, st);
        }
        if (st.done) {
            end(p, End.SUCCESS);
        } else {
            dev.deutschquest.Panel pn = dev.deutschquest.Panel.of(Component.literal("Rückholstein"))
                    .sub(Ui.yellow("Der Auftrag ist noch nicht erfüllt"))
                    .text(Ui.white(st.offer.type() == Type.LOOT ? "Öffne die Beutetruhe in der Mitte der Anlage" + (st.need > 0 ? " oder noch " + Math.max(0, st.need - st.opened.size()) + " Behälter darin." : ".") : "Das Jagdziel lebt noch."))
                    .text(Ui.gray("Wer jetzt zurückkehrt, behält Ausrüstung und Beute, bekommt aber keine Belohnung."))
                    .button("Abbrechen, zurück ins Lager", 2).button("Weitermachen", 1).build();
            dev.deutschquest.Net.panel(p, pn, i -> {
                if (i == 0 && RUNS.get(p.getUUID()) == st) {
                    end(p, End.ABORT);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ ending

    /** Development: no summary panel after the end of a mission (a run of many missions in a row would otherwise pause the game at each one). */
    static volatile boolean quiet;

    public static void end(ServerPlayer p, End how) {
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Run st = RUNS.remove(p.getUUID());
        if (st == null && r.mission.isEmpty()) {
            return; // nothing open: never touch the inventory
        }
        if (how == End.DEATH && dev.deutschquest.Settings.testMode) {
            how = End.ABORT; // the test mode loses nothing
        }
        if (st == null && r.mission.startsWith("lead|") && how == End.RECOVER) { // the arena was lost (not a death): nothing is lost, the lead stays with a new seed
            var lost = d.campaign.leads.get(r.mission.split("\\|")[1]);
            if (lost != null && !lost.isRecovery() && lost.status != dev.deutschquest.campaign.Lead.Status.VISITED) {
                dev.deutschquest.campaign.LeadGraph.finish(d.campaign, lost, dev.deutschquest.campaign.LeadGraph.Outcome.ABORT, d.tier, d.runCounter, new Random());
            }
            for (var rec : d.campaign.recoveries.values()) {
                rec.activeRun = "";
            }
            how = End.ABORT;
        }
        List<Component> haulLines = new ArrayList<>();
        List<Component> lines = new ArrayList<>();
        int wissen = 0;
        List<ItemStack> shownStacks = new ArrayList<>();
        Component title;
        Component sub = Component.empty();
        Component tag = Ui.green("");
        if (how == End.SUCCESS || how == End.ABORT) {
            List<ItemStack> back = new ArrayList<>(carried(p));
            if (st != null && st.lead != null) {
                back.removeIf(s2 -> Objectives.isEvidence(s2, st.runId)); // the marked evidence of the expedition is used up (the clues themselves are in the journal)
                if (st.recovery != null) {
                    int owed = st.recovery.outstanding.size();
                    List<ItemStack> in = new ArrayList<>(back);
                    int credited = Recoveries.credit(st.recovery, in, back);
                    st.recovery.activeRun = "";
                    haulLines.add(credited == 0 ? Ui.gray("Nichts von der verlorenen Ausrüstung wurde geborgen.") : Ui.green(credited + " von " + owed + " Stücken geborgen."));
                    if (st.recovery.done()) {
                        d.campaign.recoveries.remove(st.recovery.id);
                        d.campaign.leads.values().removeIf(l2 -> st.recovery.id.equals(l2.recovery));
                        haulLines.add(Ui.green("Alles ist wieder da. Die Bergung ist abgeschlossen."));
                    } else {
                        haulLines.add(Ui.gray("Der Rest bleibt am Kartentisch als Bergungsauftrag, solange du willst."));
                    }
                    r.wins += credited > 0 ? 1 : 0;
                } else if (how == End.SUCCESS) {
                    Campaign.Haul haul = Campaign.success(p, st);
                    back.addAll(haul.items);
                    wissen = haul.wissen;
                    haulLines.addAll(haul.lines);
                    r.wins++;
                } else {
                    Campaign.abort(p, st);
                }
            } else if (how == End.SUCCESS && st != null) {
                for (ItemStack reward : rewardItems(st)) {
                    back.add(reward);
                }
                wissen = (int) Math.round((st.offer.type() == Type.HUNT ? 18 : 12) * st.offer.tier() * (st.intel >= 3 ? 1.5 : 1.0));
                r.wissen += wissen;
                r.wins++;
            }
            p.getInventory().clearContent();
            restoreAway(p, r);
            List<ItemStack> overflow = new ArrayList<>();
            for (ItemStack s : back) {
                ItemStack left = Stash.add(p.server, s);
                if (!left.isEmpty()) {
                    overflow.add(left);
                }
            }
            for (ItemStack s : overflow) {
                if (!p.getInventory().add(s)) {
                    p.drop(s, false);
                }
            }
            Research.noteBroughtHome(r, back);
            shownStacks = back;
            title = Component.literal(how == End.SUCCESS ? "Expedition gelungen" : "Expedition abgebrochen").withStyle(how == End.SUCCESS ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
            sub = how == End.SUCCESS ? Ui.aqua("+" + wissen + " Wissen") : Ui.gray("ohne Belohnung");
            lines.add(Ui.white("Ausrüstung und Beute liegen jetzt in den Fässern der Lagerhalle." + (overflow.isEmpty() ? "" : " Was nicht mehr hineinpasste (die Halle ist voll), hast du bei dir: Stell weitere Fässer auf oder rüste sie am Lagerbuch auf.")));
            lines.addAll(haulLines);
        } else {
            shownStacks = carried(p);
            p.getInventory().clearContent();
            restoreAway(p, r);
            tag = Ui.red("");
            if (how == End.DEATH && st != null && st.lead != null) {
                r.deaths++;
                List<ItemStack> lost = new ArrayList<>(shownStacks);
                lost.removeIf(s2 -> Objectives.isEvidence(s2, st.runId));
                dev.deutschquest.campaign.Recovery rec = Campaign.died(p, st, lost);
                title = Component.literal("Expedition gescheitert").withStyle(ChatFormatting.RED);
                sub = Ui.red("Ausrüstung verloren");
                lines.add(Ui.white("Alles, was du mitgenommen oder gefunden hattest, liegt jetzt dort, wo du gescheitert bist. Deine Sachen im Lager sind unberührt."));
                lines.add(Ui.yellow("Am Kartentisch wartet ein Bergungsauftrag (" + rec.outstanding.size() + " Stücke). Er bleibt, solange du willst; jeder Fehlschlag macht die Wächter stärker."));
            } else if (how == End.DEATH) {
                r.deaths++;
                title = Component.literal("Expedition gescheitert").withStyle(ChatFormatting.RED);
                sub = Ui.red("Verloren");
                lines.add(Ui.white("Alles, was du mitgenommen oder gefunden hattest, ist verloren. Deine Sachen im Lager sind unberührt."));
            } else {
                title = Component.literal("Expedition abgebrochen").withStyle(ChatFormatting.RED);
                sub = Ui.red("Verloren");
                lines.add(Ui.white("Die Expedition wurde unterbrochen; Ausrüstung und Beute sind verloren. Deine Sachen im Lager sind unberührt."));
            }
        }
        r.mission = "";
        d.offerSeed++;
        d.setDirty();
        ResourceKey<Level> runKey = st != null ? st.key : Dims.isRun(p.level().dimension()) ? p.level().dimension() : Dims.ARENA;
        ServerLevel arena = p.server.getLevel(runKey);
        Companions.finish(p, r, arena, how); // while the land still holds the wolves
        if (how != End.RECOVER || Dims.isRun(p.level().dimension())) {
            Camp.teleportHome(p);
        }
        r.run = new CompoundTag();
        Dims.mark(p.server, runKey, false);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.removeAllEffects();
        p.clearFire();
        p.fallDistance = 0;
        if (arena != null) {
            wipe(arena);
        }
        if (how != End.RECOVER && !quiet) {
            final List<Component> shown = lines;
            final List<ItemStack> items = shownStacks;
            final Component t = title;
            final Component sb = sub;
            final Component tg = tag;
            later(p, 2, () -> Ui.summary(p, t, sb, shown, items, tg, () -> { }));
        }
    }

    /** Everything the player has on them except the expedition compass. */
    static List<ItemStack> carried(ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        for (List<ItemStack> part : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : part) {
                if (!s.isEmpty() && !(s.hasTag() && s.getTag().getBoolean("dq_compass")) && !TestMode.isRecall(s)) {
                    out.add(s.copy());
                }
            }
        }
        return out;
    }

    private static void restoreAway(ServerPlayer p, RogueData.Rec r) {
        p.getInventory().load(r.away);
        r.away = new ListTag();
        p.inventoryMenu.broadcastChanges();
    }

    private static List<ItemStack> rewardItems(Run st) {
        int t = st.offer.tier();
        List<ItemStack> out = new ArrayList<>();
        out.add(new ItemStack(Items.EMERALD, (st.offer.type() == Type.HUNT ? 3 : 2) * t));
        if (st.offer.type() == Type.HUNT) {
            out.add(new ItemStack(Items.DIAMOND, t));
        }
        if (st.intel >= 3) {
            out.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 4 * t));
        }
        return out;
    }

    /** For operators and tests: sets an arena up for the structure, reports what was found and how long it took, then wipes it. */
    public static String probe(MinecraftServer server, String structureId) {
        ResourceLocation rl = ResourceLocation.tryParse(structureId);
        Structure structure = rl == null ? null : server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rl);
        if (structure == null) {
            return "unknown structure " + structureId;
        }
        Vanilla.Site site = Vanilla.byId(structureId);
        ServerLevel arena = server.getLevel(Dims.arenaOf(site == null ? Vanilla.Realm.OVERWORLD : site.realm()));
        if (arena == null) {
            return "[rogue probe] the expedition dimension is missing";
        }
        if (!RUNS.isEmpty() || busy(server)) {
            return "[rogue probe] the arena is in use";
        }
        long t0 = System.currentTimeMillis();
        try {
            Run st = new Run();
            st.offer = new Offer(structureId, structureId, Type.LOOT, 1, "");
            String err = prepare(arena, structure, st);
            long ms = System.currentTimeMillis() - t0;
            return "[rogue probe] " + (err == null ? "ready " + structureId + " box " + st.box + ", border " + (int) (2 * st.half) + ", landing " + st.extract.toShortString() + " in " + ms + " ms" : err + " (" + ms + " ms)");
        } finally {
            wipe(arena);
        }
    }

    /** Server tick: a player in the expedition dimension without a mission (a leftover of a crash) is sent home. */
    public static void tick(MinecraftServer server) {
        Dims.syncBorders(server);
        for (var it = HOLD.entrySet().iterator(); it.hasNext();) {
            var en = it.next();
            ServerPlayer hp = server.getPlayerList().getPlayer(en.getKey());
            if (hp == null) {
                it.remove();
            } else if (en.getValue() <= 1) {
                it.remove();
                hp.setNoGravity(false);
            } else {
                en.setValue(en.getValue() - 1);
            }
        }
        for (var it = LATER.entrySet().iterator(); it.hasNext();) {
            var en = it.next();
            Object[] v = en.getValue();
            if (server.getPlayerList().getPlayer(en.getKey()) == null) {
                it.remove();
            } else if ((int) v[0] - 1 <= 0) {
                it.remove();
                ((Runnable) v[1]).run();
            } else {
                v[0] = (int) v[0] - 1;
            }
        }
        for (ResourceKey<Level> k : Dims.ARENAS) {
            ServerLevel arena = server.getLevel(k);
            if (arena == null || arena.players().isEmpty()) {
                continue;
            }
            for (ServerPlayer p : List.copyOf(arena.players())) {
                if (!RUNS.containsKey(p.getUUID())) {
                    Camp.teleportHome(p);
                }
            }
        }
    }

    // ------------------------------------------------------------------ keeping a run across a quit

    /** Writes the state of a run into the player's record, so the run survives leaving the game (the world keeps the arena while a run is open). */
    static void persist(ServerPlayer p, Run st) {
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        CompoundTag t = new CompoundTag();
        t.putString("offer", st.offer.code());
        t.putString("title", st.offer.title());
        t.putString("mod", st.offer.mod());
        t.putIntArray("box", new int[] {st.box.minX(), st.box.minY(), st.box.minZ(), st.box.maxX(), st.box.maxY(), st.box.maxZ()});
        t.putIntArray("extract", new int[] {st.extract.getX(), st.extract.getY(), st.extract.getZ()});
        if (st.cache != null) {
            t.putIntArray("cache", new int[] {st.cache.getX(), st.cache.getY(), st.cache.getZ()});
        }
        t.putIntArray("start", new int[] {st.startChunk.x, st.startChunk.z});
        t.putDouble("half", st.half);
        t.putInt("intel", st.intel);
        t.putInt("need", st.need);
        t.putBoolean("done", st.done);
        long[] opened = st.opened.stream().mapToLong(BlockPos::asLong).toArray();
        t.putLongArray("opened", opened);
        if (st.target != null) {
            t.putUUID("target", st.target);
        }
        t.putString("targetName", st.targetName);
        t.putString("targetType", st.targetType);
        if (st.borderCenter != null) {
            t.putLong("border", st.borderCenter.asLong());
        }
        ListTag places = new ListTag();
        for (Place pl : st.sites) {
            CompoundTag c = new CompoundTag();
            c.putString("id", pl.id());
            c.putString("role", pl.role());
            c.putIntArray("chunk", new int[] {pl.chunk().x, pl.chunk().z});
            c.putIntArray("box", new int[] {pl.box().minX(), pl.box().minY(), pl.box().minZ(), pl.box().maxX(), pl.box().maxY(), pl.box().maxZ()});
            places.add(c);
        }
        t.put("sites", places);
        if (st.lead != null) {
            t.putString("lead", st.lead.id);
            t.putString("runId", st.runId);
            t.putString("family", st.family);
            t.putString("variant", st.variant == null ? "" : st.variant.id());
            t.putLong("seed", st.seed);
            t.putInt("danger", st.danger);
            t.putString("reward", st.reward);
            t.putDouble("hs", st.healthScale);
            t.putDouble("ds", st.damageScale);
            t.putBoolean("wave", st.waveUsed);
            if (st.recovery != null) {
                t.putString("recovery", st.recovery.id);
            }
            ListTag found = new ListTag();
            st.found.forEach(x -> found.add(net.minecraft.nbt.StringTag.valueOf(x)));
            t.put("found", found);
            ListTag objs = new ListTag();
            st.objectives.forEach(o -> objs.add(o.save()));
            t.put("objectives", objs);
        }
        r.run = t;
        d.setDirty();
    }

    /**
     * Takes a run up again after the game was closed and opened: the player is still in the arena, the arena still holds the land. Returns false if that is not so
     * (the caller then treats the run as lost).
     */
    public static boolean resume(ServerPlayer p) {
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        CompoundTag t = r.run;
        ResourceKey<Level> runKey = p.level().dimension();
        ServerLevel arena = Dims.isRun(runKey) ? p.server.getLevel(runKey) : null;
        if (t == null || t.isEmpty() || arena == null || !RUNS.isEmpty()) {
            return false;
        }
        try {
            String[] c = t.getString("offer").split("\\|");
            Offer o = new Offer(c[0], t.getString("title"), Type.valueOf(c[1]), Integer.parseInt(c[2]), t.getString("mod"));
            Run st = new Run();
            st.player = p.getUUID();
            st.key = runKey;
            st.offer = o;
            int[] b = t.getIntArray("box");
            st.box = new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]);
            st.center = st.box.getCenter();
            int[] e = t.getIntArray("extract");
            st.extract = new BlockPos(e[0], e[1], e[2]);
            if (t.contains("cache")) {
                int[] k = t.getIntArray("cache");
                st.cache = new BlockPos(k[0], k[1], k[2]);
            }
            int[] sc = t.getIntArray("start");
            st.startChunk = new ChunkPos(sc[0], sc[1]);
            st.half = t.getDouble("half");
            st.intel = t.getInt("intel");
            st.need = t.getInt("need");
            st.done = t.getBoolean("done");
            for (long l : t.getLongArray("opened")) {
                st.opened.add(BlockPos.of(l));
            }
            if (t.hasUUID("target")) {
                st.target = t.getUUID("target");
            }
            st.targetName = t.getString("targetName");
            st.targetType = t.getString("targetType");
            st.borderCenter = t.contains("border") ? BlockPos.of(t.getLong("border")) : st.center;
            for (Tag el : t.getList("sites", Tag.TAG_COMPOUND)) {
                CompoundTag cs = (CompoundTag) el;
                int[] bx = cs.getIntArray("box");
                int[] ch = cs.getIntArray("chunk");
                BoundingBox pb = new BoundingBox(bx[0], bx[1], bx[2], bx[3], bx[4], bx[5]);
                st.sites.add(new Place(cs.getString("id"), pb, pb.getCenter(), cs.getString("role"), new ChunkPos(ch[0], ch[1])));
            }
            if (t.contains("lead")) {
                var lead = d.campaign.leads.get(t.getString("lead"));
                var fam = dev.deutschquest.campaign.Families.get(t.getString("family"));
                if (lead == null || fam == null) {
                    return false;
                }
                st.lead = lead;
                st.family = fam.id();
                st.variant = fam.variant(t.getString("variant"));
                st.runId = t.getString("runId");
                st.seed = t.getLong("seed");
                st.danger = t.getInt("danger");
                st.reward = t.getString("reward");
                st.healthScale = t.getDouble("hs");
                st.damageScale = t.getDouble("ds");
                st.waveUsed = t.getBoolean("wave");
                if (t.contains("recovery")) {
                    st.recovery = d.campaign.recoveries.get(t.getString("recovery"));
                    if (st.recovery == null) {
                        return false;
                    }
                }
                for (Tag f : t.getList("found", Tag.TAG_STRING)) {
                    st.found.add(f.getAsString());
                }
                st.objectives = new ArrayList<>();
                for (Tag f : t.getList("objectives", Tag.TAG_COMPOUND)) {
                    st.objectives.add(Objectives.Obj.load((CompoundTag) f));
                }
            }
            // the structures are generated again the same way (it is deterministic for the same place and seed), so land that has not been generated yet still gets its parts
            ChunkGenerator gen = arena.getChunkSource().getGenerator();
            List<ArenaGenerator.Plan> plans = new ArrayList<>();
            List<Object[]> natives = new ArrayList<>();
            List<Place> list = st.sites.isEmpty() ? List.of(new Place(o.site(), st.box, st.center, "main", st.startChunk)) : st.sites;
            for (Place pl : list) {
                ResourceLocation rl = ResourceLocation.tryParse(pl.id());
                Structure structure = rl == null ? null : p.server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rl);
                if (structure == null) {
                    return false;
                }
                StructureStart start = structure.generate(arena.registryAccess(), gen, gen.getBiomeSource(), arena.getChunkSource().randomState(), arena.getStructureManager(), arena.getSeed(), pl.chunk(), 0, arena, h -> true);
                if (!start.isValid()) {
                    return false;
                }
                plans.add(new ArenaGenerator.Plan(structure, start));
                natives.add(new Object[] {structure, pl.box(), pl.id()});
            }
            ArenaGenerator.plans(gen, plans);
            Threats.beginAll(natives);
            Dims.border(arena, st.borderCenter.getX() + 0.5, st.borderCenter.getZ() + 0.5, 2 * st.half);
            RUNS.put(p.getUUID(), st);
            arrive(p);
            DeutschQuest.LOGGER.info("[rogue] expedition of {} taken up again: {} {}", p.getGameProfile().getName(), o.type(), o.site());
            return true;
        } catch (RuntimeException ex) {
            DeutschQuest.LOGGER.warn("[rogue] a saved expedition could not be taken up: {}", ex.toString());
            return false;
        }
    }

    /** True for the extraction stone of the current run: it may not be broken or blown up. */
    public static boolean isExtractionBlock(BlockPos pos) {
        for (Run st : RUNS.values()) {
            if (pos.equals(st.extract)) {
                return true;
            }
        }
        return false;
    }

    /** Forgets all runs without ending them (the game closes; the next start takes them up again). */
    public static void forgetAll() {
        RUNS.clear();
        HOLD.clear();
        LATER.clear();
        TELEPORTING.clear();
        ArenaGenerator.clearAll();
        Threats.end();
    }

    /** Public state for tests and the status command. */
    public static Map<UUID, String> active() {
        Map<UUID, String> m = new HashMap<>();
        RUNS.forEach((k, v) -> m.put(k, v.offer.code()));
        return m;
    }

    static Item itemOf(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(id));
    }
}
