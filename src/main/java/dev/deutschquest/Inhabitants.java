package dev.deutschquest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.deutschquest.scenario.Scenario;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

/**
 * The people who live in the ruins. Every ruin of the Akademie (one per grammar focus, see Foci) gets its inhabitants the first time a player finds it: named villagers (a name from a pool, so the
 * next ruin has other people) who offer scenarios, tell a story of the place on request and ask a few review questions, plus a pet that wanders about. They stand still
 * (no AI), cannot be hurt and stay for good. The ruin itself breathes while a player is inside: drifting particles and a soft sound that fit the place.
 *
 * <p>Everything is data (inhabitants.json); a role names the scenarios it offers, so a new scenario becomes part of the world by adding its id to a role.
 */
public final class Inhabitants {
    public static final String TAG = "dq_inhabitant";
    private static final String AT = "dq_at:";
    private static final String ROLE = "dq_role:";
    private static final String PET = "dq_pet";
    private static final String HOME = "dq_home:";

    public record Pet(String type, List<String> names) {}
    public record Role(String id, String structure, String title, String profession, List<String> names, List<String> greetings, String story, String storyDone, Pet pet,
                       Map<String, String> offers, Map<String, String> games, boolean centre) {}

    private static final List<Role> ROLES = new ArrayList<>();
    /** Structure instances that were checked this session (the inhabitants stood there or were placed). */
    private static final Set<String> CHECKED = new HashSet<>();
    /** player:instance pairs that have been greeted from a distance this session. */
    private static final Set<String> GREETED = new HashSet<>();

    private Inhabitants() {}

    // ------------------------------------------------------------------ data

    public static void load() {
        ROLES.clear();
        CHECKED.clear();
        try (var in = Inhabitants.class.getResourceAsStream("/data/deutschquest/deutschquest/inhabitants.json")) {
            if (in == null) {
                return;
            }
            parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            DeutschQuest.LOGGER.warn("Inhabitants could not be loaded: {}", e.toString());
        }
        DeutschQuest.LOGGER.info("Inhabitants: {} roles", ROLES.size());
    }

    static void parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        for (JsonElement el : o.getAsJsonArray("roles")) {
            JsonObject j = el.getAsJsonObject();
            Pet pet = null;
            if (j.has("pet")) {
                JsonObject p = j.getAsJsonObject("pet");
                pet = new Pet(p.get("type").getAsString(), strings(p.getAsJsonArray("names")));
            }
            Map<String, String> offers = new LinkedHashMap<>();
            if (j.has("offers")) {
                j.getAsJsonObject("offers").entrySet().forEach(e -> offers.put(e.getKey(), e.getValue().getAsString()));
            }
            // games: the real-time minigames this person starts on request ("tor", "jagd"), mapped to the menu text; centre: the person stands in the middle of the place
            Map<String, String> games = new LinkedHashMap<>();
            if (j.has("games")) {
                j.getAsJsonObject("games").entrySet().forEach(e -> games.put(e.getKey(), e.getValue().getAsString()));
            }
            ROLES.add(new Role(j.get("id").getAsString(), j.get("structure").getAsString(), j.get("title").getAsString(), j.get("profession").getAsString(),
                    strings(j.getAsJsonArray("names")), strings(j.getAsJsonArray("greetings")), j.get("story").getAsString(), j.get("storyDone").getAsString(), pet, offers,
                    games, j.has("centre") && j.get("centre").getAsBoolean()));
        }
    }

    private static List<String> strings(JsonArray a) {
        List<String> out = new ArrayList<>();
        a.forEach(e -> out.add(e.getAsString()));
        return out;
    }

    public static List<Role> roles() {
        return List.copyOf(ROLES);
    }

    static List<Role> rolesFor(String structure) {
        return ROLES.stream().filter(r -> r.structure().equals(structure)).toList();
    }

    /** Who offers this scenario ("Turmwächter im Wortturm"), or null if nobody does (it starts from the menu or from a container). */
    public static String offeredBy(String scenarioId) {
        for (Role r : ROLES) {
            if (r.offers().containsKey(scenarioId)) {
                return r.title() + " im " + placeName(r.structure());
            }
        }
        return null;
    }

    static String placeName(String structure) {
        Foci.Focus f = Foci.forStructure(structure);
        if (f != null) {
            return f.place();
        }
        String name = structure.substring(structure.indexOf(':') + 1);
        return name.isEmpty() ? structure : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // ------------------------------------------------------------------ the world

    public static void forget(UUID id) {
        GREETED.removeIf(k -> k.startsWith(id.toString()));
    }

    /** Called about every two seconds for a player who is inside a ruin of this kind. */
    public static void onStructure(ServerPlayer p, PlayerData d, String structure, StructureStart start) {
        if (!Settings.inhabitants || p.isSpectator() || ROLES.isEmpty()) {
            return;
        }
        String key = structure + "@" + start.getChunkPos().x + "," + start.getChunkPos().z;
        ServerLevel level = p.serverLevel();
        if (!CHECKED.contains(key) && populate(level, structure, start, key)) {
            CHECKED.add(key);
        }
        BoundingBox home = start.getBoundingBox();
        for (Mob pet : level.getEntitiesOfClass(Mob.class, new AABB(home.minX() - 60, home.minY() - 40, home.minZ() - 60, home.maxX() + 61, home.maxY() + 41, home.maxZ() + 61),
                e -> e.getTags().contains(PET) && e.getTags().contains(AT + key))) {
            keepAtHome(pet, home);
        }
        ambient(p, level, structure);
        List<Villager> folk = near(level, p.blockPosition(), 20, key);
        for (Villager v : folk) {
            Role r = roleOf(v);
            if (r == null) {
                continue;
            }
            if (p.distanceToSqr(v) < 64 && GREETED.add(p.getUUID() + ":" + key + ":" + r.id())) {
                greet(p, v, r);
            }
            if (p.distanceToSqr(v) < 400 && hasWork(d, r)) {
                level.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, false, v.getX(), v.getY() + 2.35, v.getZ(), 2, 0.12, 0.05, 0.12, 0.0);
            }
        }
    }

    private static List<Villager> near(ServerLevel level, BlockPos pos, int r, String key) {
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(r), v -> v.getTags().contains(TAG) && (key == null || v.getTags().contains(AT + key)));
    }

    private static Role roleOf(Entity e) {
        for (String t : e.getTags()) {
            if (t.startsWith(ROLE)) {
                String id = t.substring(ROLE.length());
                for (Role r : ROLES) {
                    if (r.id().equals(id)) {
                        return r;
                    }
                }
            }
        }
        return null;
    }

    /** Whether this inhabitant has a scenario the player has not finished (shows a sparkle over the head). */
    private static boolean hasWork(PlayerData d, Role r) {
        for (String id : r.offers().keySet()) {
            if (ScenarioService.exists(id) && !d.scenariosDone.contains(id)) {
                return true;
            }
        }
        return false;
    }

    private static void greet(ServerPlayer p, Villager v, Role r) {
        p.sendSystemMessage(speaker(v, r).append(Component.literal(timeGreeting(p.serverLevel()) + pick(r.greetings(), new Random())).withStyle(ChatFormatting.WHITE)));
    }

    private static net.minecraft.network.chat.MutableComponent speaker(Entity v, Role r) {
        String name = v.hasCustomName() ? v.getCustomName().getString() : r.title();
        return Component.literal(name + ": ").withStyle(ChatFormatting.GOLD);
    }

    private static String timeGreeting(ServerLevel level) {
        long t = level.getDayTime() % 24000L;
        String w = t < 5000 ? "Guten Morgen! " : t < 12000 ? "Guten Tag! " : t < 14000 ? "Guten Abend! " : "Noch so spät unterwegs? ";
        return w;
    }

    private static <T> T pick(List<T> l, Random rng) {
        return l.get(rng.nextInt(l.size()));
    }

    // ------------------------------------------------------------------ placing the people

    /** Places every missing inhabitant of this ruin. Returns true once all of them stand there (or were already there). */
    private static boolean populate(ServerLevel level, String structure, StructureStart start, String key) {
        List<Role> roles = rolesFor(structure);
        if (roles.isEmpty()) {
            return true;
        }
        BoundingBox box = start.getBoundingBox();
        // wide on purpose: a pet that has wandered off (older versions let them) must be found and brought back, not replaced by a new one
        AABB area = new AABB(box.minX() - 60, box.minY() - 40, box.minZ() - 60, box.maxX() + 61, box.maxY() + 41, box.maxZ() + 61);
        Set<String> present = new HashSet<>();
        List<BlockPos> used = new ArrayList<>();
        for (Mob m : level.getEntitiesOfClass(Mob.class, area, e -> e.getTags().contains(AT + key))) {
            for (String t : m.getTags()) {
                if (t.startsWith(ROLE)) {
                    present.add(t.substring(ROLE.length()));
                }
            }
            if (m.getTags().contains(PET)) {
                present.add("pet:" + roleIdOfPet(m));
                keepAtHome(m, box);
            }
            used.add(m.blockPosition());
        }
        Random rng = new Random(key.hashCode() * 31L + 7);
        boolean complete = true;
        for (Role r : roles) {
            if (!present.contains(r.id())) {
                BlockPos spot = r.centre() ? centreSpot(level, start) : findSpot(level, start, rng, used);
                if (spot == null) {
                    complete = false;
                    continue;
                }
                used.add(spot);
                spawnPerson(level, r, spot, key, rng);
            }
            if (r.pet() != null && !present.contains("pet:" + r.id())) {
                BlockPos spot = findSpot(level, start, rng, used);
                if (spot != null) {
                    used.add(spot);
                    spawnPet(level, r, spot, key, rng, box);
                }
            }
        }
        return complete;
    }

    private static String roleIdOfPet(Mob m) {
        for (String t : m.getTags()) {
            if (t.startsWith("dq_petof:")) {
                return t.substring("dq_petof:".length());
            }
        }
        return "";
    }

    /** A free floor cell inside one of the ruin's real pieces, at least 2.5 blocks from the given cells; null if none was found. */
    static BlockPos findSpot(ServerLevel level, StructureStart start, Random rng, List<BlockPos> used) {
        List<StructurePiece> pieces = start.getPieces();
        for (int attempt = 0; attempt < 60 && !pieces.isEmpty(); attempt++) {
            BoundingBox b = pieces.get(rng.nextInt(pieces.size())).getBoundingBox();
            int x = b.minX() + 1 + rng.nextInt(Math.max(1, b.getXSpan() - 2));
            int z = b.minZ() + 1 + rng.nextInt(Math.max(1, b.getZSpan() - 2));
            for (int y = b.minY() + 1; y <= b.maxY() - 1 && y <= b.minY() + 9; y += 4) { // the ground floor, then each upper floor of a tower (never on top of furniture)
                BlockPos feet = new BlockPos(x, y, z);
                if (standable(level, feet) && used.stream().noneMatch(u -> u.distSqr(feet) < 6.25)) {
                    return feet;
                }
            }
        }
        return null;
    }

    /** The cell in the middle of the ruin (an arena: the games put their gates or chickens around the player, so the person stands where there is room on every side). */
    static BlockPos centreSpot(ServerLevel level, StructureStart start) {
        // the first piece, not the whole start: the start's box is padded for the terrain adaptation (12 blocks on every side)
        BoundingBox b = start.getPieces().isEmpty() ? start.getBoundingBox() : start.getPieces().get(0).getBoundingBox();
        int cx = (b.minX() + b.maxX()) / 2;
        int cz = (b.minZ() + b.maxZ()) / 2;
        // the middle itself, else the nearest free floor cell around it (a hay bale or a trough may stand there)
        for (int r = 0; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    for (int y = b.minY(); y <= b.minY() + 4; y++) {
                        BlockPos feet = new BlockPos(cx + dx, y, cz + dz);
                        if (standable(level, feet)) {
                            return feet;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir() && level.getBlockState(feet.above(2)).isAir()
                && level.getFluidState(below).isEmpty() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static void spawnPerson(ServerLevel level, Role r, BlockPos spot, String key, Random rng) {
        Villager v = EntityType.VILLAGER.create(level);
        if (v == null) {
            return;
        }
        String name = pick(r.names(), new Random(key.hashCode() + r.id().hashCode()));
        v.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, rng.nextFloat() * 360f, 0f);
        v.setCustomName(Component.literal(r.title() + " " + name).withStyle(ChatFormatting.GOLD));
        v.setCustomNameVisible(true);
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setPersistenceRequired();
        v.setVillagerData(v.getVillagerData().setProfession(profession(r.profession())));
        v.addTag(TAG);
        v.addTag(AT + key);
        v.addTag(ROLE + r.id());
        level.addFreshEntity(v);
        DeutschQuest.LOGGER.info("Inhabitant placed: {} {} at {} ({})", r.title(), name, spot.toShortString(), key);
    }

    private static void spawnPet(ServerLevel level, Role r, BlockPos spot, String key, Random rng, BoundingBox box) {
        var type = EntityType.byString(r.pet().type()).orElse(null);
        if (type == null || !(type.create(level) instanceof Mob m)) {
            return;
        }
        m.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, rng.nextFloat() * 360f, 0f);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.STRUCTURE, null, null);
        m.setCustomName(Component.literal(pick(r.pet().names(), new Random(key.hashCode() * 13L + r.id().hashCode()))).withStyle(ChatFormatting.YELLOW));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        m.addTag(PET);
        m.addTag(AT + key);
        m.addTag("dq_petof:" + r.id());
        BlockPos c = box.getCenter();
        m.addTag(HOME + c.getX() + "," + c.getY() + "," + c.getZ() + "," + homeRadius(box));
        keepAtHome(m, box);
        level.addFreshEntity(m);
    }

    /** A pet that is loaded again (restart, chunk loaded) gets its limit back at once, before any player stands in the ruin. */
    public static void restoreHome(net.minecraft.world.entity.Entity e) {
        if (!(e instanceof net.minecraft.world.entity.PathfinderMob pm) || !e.getTags().contains(PET)) {
            return;
        }
        for (String t : e.getTags()) {
            if (t.startsWith(HOME)) {
                String[] v = t.substring(HOME.length()).split(",");
                if (v.length == 4) {
                    try {
                        pm.restrictTo(new BlockPos(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])), Integer.parseInt(v[3]));
                    } catch (NumberFormatException ignored) {
                        // a damaged tag: onStructure sets the limit later
                    }
                }
            }
        }
    }

    /** How far from the middle of its ruin a pet may wander. */
    private static int homeRadius(BoundingBox box) {
        return Math.max(box.getXSpan(), box.getZSpan()) / 2 + 3;
    }

    /**
     * A pet belongs to its ruin: it may wander about inside it but not leave it. The restriction is not saved with the entity, so it is set again every time the ruin is looked after;
     * a pet that was already outside (older versions had no limit) is set down inside again.
     */
    private static void keepAtHome(Mob m, BoundingBox box) {
        if (!(m instanceof net.minecraft.world.entity.PathfinderMob pm)) {
            return;
        }
        BlockPos centre = box.getCenter();
        int radius = homeRadius(box);
        pm.restrictTo(centre, radius);
        double dx = m.getX() - centre.getX();
        double dz = m.getZ() - centre.getZ();
        if (dx * dx + dz * dz > (double) (radius + 4) * (radius + 4) && m.level() instanceof ServerLevel level) {
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ());
            m.teleportTo(centre.getX() + 0.5, y, centre.getZ() + 0.5);
            m.getNavigation().stop();
        }
    }

    private static VillagerProfession profession(String name) {
        VillagerProfession p = net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.get(new net.minecraft.resources.ResourceLocation("minecraft", name));
        return p == null ? VillagerProfession.NONE : p;
    }

    // ------------------------------------------------------------------ ambience

    /** What the place sounds and looks like while you are in it; only the player inside sees and hears it. The look and sound of a site is data (foci.json). */
    private static void ambient(ServerPlayer p, ServerLevel level, String structure) {
        Foci.Focus f = Foci.forStructure(structure);
        if (f == null || f.ambience() == null) {
            return;
        }
        Foci.Ambience a = f.ambience();
        Random rng = new Random();
        double x = p.getX() + (rng.nextDouble() - 0.5) * 6;
        double y = a.ground() ? p.getY() + 0.3 : p.getY() + 0.5 + rng.nextDouble() * 2;
        double z = p.getZ() + (rng.nextDouble() - 0.5) * 6;
        var particle = net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.get(new net.minecraft.resources.ResourceLocation(a.particle()));
        if (particle instanceof net.minecraft.core.particles.SimpleParticleType simple) {
            level.sendParticles(p, simple, false, x, y, z, a.count(), a.spread()[0], a.spread()[1], a.spread()[2], a.speed());
        }
        for (Foci.Sound s : a.sounds()) {
            if (rng.nextInt(Math.max(1, s.chance())) == 0) {
                var ev = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(new net.minecraft.resources.ResourceLocation(s.id()));
                if (ev != null) {
                    p.playNotifySound(ev, SoundSource.AMBIENT, s.volume(), s.pitch() + rng.nextFloat() * 0.4f);
                }
                break;
            }
        }
    }

    // ------------------------------------------------------------------ talking

    /** A right-click on an inhabitant. Returns true if it was one (the click is then handled). */
    public static boolean onInteract(ServerPlayer p, Entity e) {
        if (!e.getTags().contains(TAG)) {
            return false; // pets and everything else behave as usual
        }
        Role r = roleOf(e);
        if (r == null || Quiz.hasPending(p.getUUID()) || Net.hasDialog(p.getUUID())) {
            return true;
        }
        talk(p, e, r);
        return true;
    }

    static void talk(ServerPlayer p, Entity e, Role r) {
        PlayerData d = DeutschQuest.data(p);
        Milestones.award(p, "neighbour");
        String structure = r.structure();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(e.hasCustomName() ? e.getCustomName().getString() : r.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        lines.add(Component.literal(timeGreeting(p.serverLevel()) + pick(r.greetings(), new Random())).withStyle(ChatFormatting.WHITE));
        List<String> opts = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        for (Map.Entry<String, String> offer : r.offers().entrySet()) {
            Scenario sc = ScenarioService.scenario(offer.getKey());
            if (sc == null) {
                continue;
            }
            opts.add(sc.title + " (" + sc.cefr + ")" + (d.scenariosDone.contains(sc.id) ? " ✓" : ""));
            actions.add(() -> ScenarioService.offerFrom(p, sc.id, offer.getValue()));
        }
        opts.add("Erzählen Sie mir eine Geschichte");
        actions.add(() -> {
            if (!Lore.tell(p, d, "structure:" + structure)) {
                p.sendSystemMessage(speaker(e, r).append(Component.literal(r.storyDone()).withStyle(ChatFormatting.WHITE)));
            }
        });
        for (Map.Entry<String, String> g : r.games().entrySet()) {
            opts.add(g.getValue());
            actions.add(() -> {
                if (!Minigames.start(p, d, g.getKey())) {
                    p.sendSystemMessage(speaker(e, r).append(Component.literal("Gerade geht das nicht: Hier muss rundherum Platz sein, und keine Frage darf offen sein.").withStyle(ChatFormatting.WHITE)));
                }
            });
        }
        Foci.Focus focus = Foci.forStructure(structure);
        if (focus != null) {
            int total = Foci.items(focus).size();
            long practised = Foci.items(focus).stream().filter(g -> d.cards.containsKey(g.id())).count();
            lines.add(Component.literal("Schwerpunkt dieses Ortes: " + focus.name() + " (" + practised + " von " + total + " Übungen gesehen)").withStyle(ChatFormatting.AQUA));
            opts.add("Schwerpunkt erklären");
            actions.add(() -> p.sendSystemMessage(speaker(e, r).append(Component.literal(focus.tip()).withStyle(ChatFormatting.WHITE)).append(Component.literal("\n" + focus.tipEN()).withStyle(ChatFormatting.GRAY))));
            opts.add("Schwerpunkt üben (5 Fragen)");
            actions.add(() -> {
                p.sendSystemMessage(speaker(e, r).append(Component.literal("Gern. Fünf Übungen zu „" + focus.name() + "“.").withStyle(ChatFormatting.WHITE)));
                Quiz.startRound(p, 5, Foci.category(focus));
            });
        } else {
            opts.add("Stellen Sie mir ein paar Fragen");
            actions.add(() -> {
                p.sendSystemMessage(speaker(e, r).append(Component.literal("Gern. Drei Fragen, bitte.").withStyle(ChatFormatting.WHITE)));
                Quiz.startRound(p, 3, null);
            });
        }
        opts.add("Auf Wiedersehen");
        Net.dialog(p, lines, opts, idx -> {
            if (idx >= 0 && idx < actions.size()) {
                actions.get(idx).run();
            }
        });
    }
}
