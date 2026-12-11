package dev.deutschquest;

import net.minecraft.core.BlockPos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.deutschquest.Answers.Verdict;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;

/**
 * Story entries ("Fundstücke") that belong to the content of other mods. Each entry is tied to something that happens in that mod
 * (a mob you kill, an item you obtain, a dimension or biome you enter, an advancement you earn, a structure you find) and shows a
 * short German text followed by a comprehension question. The entries of a mod are only loaded if that mod is installed.
 *
 * <pre>
 *   lore/index.txt        one mod id per line
 *   lore/&lt;modid&gt;.tsv     trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward
 *   trigger: kill:&lt;entity&gt; | near:&lt;entity&gt; (seen within 14 blocks) | obtain:&lt;item&gt; | dimension:&lt;id&gt; | biome:&lt;id&gt; | advancement:&lt;id&gt; | structure:&lt;id&gt;
 *   reward:  comma separated: xp:30 | item:minecraft:emerald:2 | effect:minecraft:haste:300:1 (seconds, level)
 * </pre>
 */
public final class Lore {
    public record Entry(String key, String trigger, String title, GrammarItem item, String reward, String mod) {}

    /** trigger string (kill:minecells:conjunctivius) to entries */
    public static final Map<String, List<Entry>> BY_TRIGGER = new LinkedHashMap<>();
    public static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    /** Dimension, biome, advancement and structure triggers need polling; these lists keep that cheap. */
    public static final List<String> ADVANCEMENTS = new ArrayList<>();
    public static final List<String> STRUCTURES = new ArrayList<>();
    public static final List<String> BIOMES = new ArrayList<>();
    public static final List<String> DIMENSIONS = new ArrayList<>();
    public static final List<String> OBTAIN = new ArrayList<>();
    /** Entity types that trigger an entry when one is seen within about 14 blocks. */
    public static final java.util.Set<String> NEAR = new java.util.HashSet<>();

    private static final java.util.Set<String> POOL_QUESTIONS = new java.util.HashSet<>();
    private static final Map<UUID, ArrayDeque<Entry>> QUEUE = new HashMap<>();
    /** Triggers that were already true shortly after login (see {@link Calm}); they do not become story entries in this session. */
    private static final Map<UUID, java.util.Set<String>> BASELINE = new HashMap<>();
    /** Never more than this many entries waiting: the rest are picked up by later polls, one at a time. */
    private static final int MAX_QUEUE = 3;
    private static boolean loaded = false;

    private Lore() {}

    // ================================================================== loading

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Grammar.ensureLoaded();
        List<String> done = new ArrayList<>();
        try (InputStream idx = Lore.class.getResourceAsStream("/data/deutschquest/deutschquest/lore/index.txt")) {
            if (idx == null) {
                return;
            }
            for (String mod : new String(idx.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                mod = mod.trim();
                if (mod.isEmpty() || mod.startsWith("#") || !Platform.isModLoaded(mod)) {
                    continue;
                }
                try (InputStream in = Lore.class.getResourceAsStream("/data/deutschquest/deutschquest/lore/" + mod + ".tsv")) {
                    if (in != null) {
                        int n = parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), mod);
                        done.add(mod + " (" + n + ")");
                    }
                }
            }
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("Could not read story entries: {}", e.toString());
        }
        DeutschQuest.LOGGER.info("Story entries loaded: {}", done.isEmpty() ? "none (no supported mods installed)" : String.join(", ", done));
    }

    private static int parse(BufferedReader r, String mod) throws IOException {
        String line;
        int no = 0;
        int added = 0;
        while ((line = r.readLine()) != null) {
            no++;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            try {
                if (f.length != 10) {
                    throw new IllegalArgumentException("expected 10 fields, got " + f.length);
                }
                String trigger = f[0].trim();
                String[] tp = trigger.split(":", 2);
                if (tp.length != 2 || !List.of("kill", "near", "obtain", "dimension", "biome", "advancement", "structure").contains(tp[0])
                        || ResourceLocation.tryParse(tp[1]) == null) {
                    throw new IllegalArgumentException("bad trigger '" + trigger + "'");
                }
                String level = f[1].trim();
                String title = f[2].trim();
                String text = f[3].trim();
                String question = f[4].trim();
                String answer = f[5].trim();
                List<String> options = new ArrayList<>(List.of(f[6].trim().split("/")));
                options.replaceAll(String::trim);
                if (!Levels.valid(level) || title.isEmpty() || text.length() < 40 || question.isEmpty() || !options.contains(answer)
                        || options.size() < 3) {
                    throw new IllegalArgumentException("invalid fields");
                }
                String id = "lore:" + Integer.toHexString((mod + trigger + title).hashCode());
                GrammarItem gi = new GrammarItem(id, level.toUpperCase(), "chronik", question, List.of(answer), options,
                        f[7].trim(), f[8].trim(), text, mod);
                Entry e = new Entry(id, trigger, title, gi, f[9].trim(), mod);
                // many generated entries share one question; only the first goes into the pool of random questions, so that question is not drawn dozens of times as often
                boolean firstOfItsQuestion = POOL_QUESTIONS.add(question);
                if (BY_ID.containsKey(id) || !(firstOfItsQuestion ? Grammar.addExternal(gi) : Grammar.addHidden(gi))) {
                    throw new IllegalArgumentException("duplicate entry '" + title + "'");
                }
                BY_ID.put(id, e);
                BY_TRIGGER.computeIfAbsent(trigger, k -> new ArrayList<>()).add(e);
                switch (tp[0]) {
                    case "advancement" -> ADVANCEMENTS.add(tp[1]);
                    case "structure" -> STRUCTURES.add(tp[1]);
                    case "biome" -> BIOMES.add(tp[1]);
                    case "dimension" -> DIMENSIONS.add(tp[1]);
                    case "obtain" -> OBTAIN.add(tp[1]);
                    case "near" -> NEAR.add(tp[1]);
                    default -> { }
                }
                added++;
            } catch (IllegalArgumentException ex) {
                DeutschQuest.LOGGER.warn("Skipping story entry {} line {}: {}", mod, no, ex.getMessage());
            }
        }
        return added;
    }

    /** Logs triggers whose ids do not exist in this installation (they simply never fire). */
    public static void validate(MinecraftServer server) {
        Map<String, int[]> per = new java.util.TreeMap<>();
        var structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, List<Entry>> en : BY_TRIGGER.entrySet()) {
            String[] tp = en.getKey().split(":", 2);
            ResourceLocation id = ResourceLocation.tryParse(tp[1]);
            boolean ok = switch (tp[0]) {
                case "kill", "near" -> BuiltInRegistries.ENTITY_TYPE.containsKey(id);
                case "obtain" -> BuiltInRegistries.ITEM.containsKey(id);
                case "biome" -> biomes.containsKey(id);
                case "structure" -> structures.containsKey(id);
                case "dimension" -> server.levelKeys().stream().anyMatch(k -> k.location().equals(id));
                case "advancement" -> server.getAdvancements().getAdvancement(id) != null;
                default -> false;
            };
            for (Entry e : en.getValue()) {
                int[] c = per.computeIfAbsent(e.mod(), k -> new int[2]);
                c[ok ? 0 : 1]++;
            }
            if (!ok) {
                missing.add(en.getKey());
            }
        }
        StringBuilder sb = new StringBuilder();
        per.forEach((m, c) -> sb.append(m).append(' ').append(c[0]).append('/').append(c[0] + c[1]).append(", "));
        DeutschQuest.LOGGER.info("Story triggers valid in this installation: {}", sb.length() > 2 ? sb.substring(0, sb.length() - 2) : "none");
        if (!missing.isEmpty()) {
            DeutschQuest.LOGGER.warn("Story triggers without a match (harmless): {}", String.join(", ", missing));
        }
        String dump = System.getProperty("deutschquest.lorecheck");
        if (dump != null) {
            try {
                java.nio.file.Files.write(java.nio.file.Path.of(dump), missing, StandardCharsets.UTF_8);
            } catch (IOException e) {
                DeutschQuest.LOGGER.warn("Could not write {}: {}", dump, e.toString());
            }
        }
    }

    // ================================================================== triggers

    /** Lets other systems (work orders) ask for the same world polling that story triggers use. */
    public static void registerPoll(String kind, String id) {
        List<String> list = switch (kind) {
            case "advancement" -> ADVANCEMENTS;
            case "structure" -> STRUCTURES;
            case "biome" -> BIOMES;
            case "dimension" -> DIMENSIONS;
            default -> null;
        };
        if (kind.equals("near")) {
            NEAR.add(id);
        } else if (list != null && !list.contains(id)) {
            list.add(id);
        }
    }

    public static void fire(ServerPlayer p, String trigger) {
        List<Entry> list = BY_TRIGGER.get(trigger);
        if (list == null) {
            return;
        }
        PlayerData d = DeutschQuest.data(p);
        if (stateTrigger(trigger)) {
            java.util.Set<String> base = BASELINE.computeIfAbsent(p.getUUID(), k -> new java.util.HashSet<>());
            if (Calm.baselining(p.getUUID(), System.currentTimeMillis())) {
                base.add(trigger); // already true on arrival, not news
            }
            if (base.contains(trigger)) {
                return;
            }
        }
        for (Entry e : list) {
            if (d.lore.contains(e.key())) {
                continue;
            }
            ArrayDeque<Entry> q = QUEUE.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            if (!q.contains(e) && q.size() < MAX_QUEUE) {
                q.add(e);
            }
        }
    }

    /** Triggers that describe a state (still true on every poll) rather than an event. */
    static boolean stateTrigger(String trigger) {
        return trigger.startsWith("advancement:") || trigger.startsWith("biome:") || trigger.startsWith("dimension:")
                || trigger.startsWith("obtain:") || trigger.startsWith("near:");
    }

    public static void onKill(ServerPlayer p, net.minecraft.world.entity.Entity victim) {
        if (!BY_TRIGGER.isEmpty()) {
            fire(p, "kill:" + BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()));
        }
    }

    public static void onDimension(ServerPlayer p) {
        if (!DIMENSIONS.isEmpty()) {
            fire(p, "dimension:" + p.serverLevel().dimension().location());
        }
    }

    /** Called about once per second for each player. */
    public static void tick(ServerPlayer p, PlayerData d, boolean scanInventory) {
        if (BY_TRIGGER.isEmpty()) {
            return;
        }
        if (scanInventory) { // true every other second: polling the world (biome, advancements, structures) every 2 s is plenty
            pollWorld(p, d);
        }
        if (scanInventory && !OBTAIN.isEmpty()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!s.isEmpty()) {
                    String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                    if (OBTAIN.contains(id)) {
                        fire(p, "obtain:" + id);
                    }
                }
            }
        }
        ArrayDeque<Entry> q = QUEUE.get(p.getUUID());
        if (q == null || q.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!Calm.ready(p.getUUID(), now)) {
            return;
        }
        if (p.isCreative() || p.isSpectator() || Quiz.hasPending(p.getUUID()) || Minigames.active(p.getUUID())
                || p.isSleeping() || p.getHealth() < 8f || p.isUnderWater() || p.isOnFire() || hostileNear(p)) {
            return;
        }
        Entry e = q.poll();
        if (d.lore.contains(e.key())) {
            return;
        }
        Calm.asked(p.getUUID(), now);
        show(p, d, e);
    }

    private static boolean hostileNear(ServerPlayer p) {
        return !p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(10),
                h -> h.isAlive() && h.getTarget() == p && !h.getTags().contains(Punish.TAG)).isEmpty();
    }

    private static void pollWorld(ServerPlayer p, PlayerData d) {
        if (!DIMENSIONS.isEmpty()) {
            fire(p, "dimension:" + p.serverLevel().dimension().location());
        }
        if (!NEAR.isEmpty()) {
            for (net.minecraft.world.entity.LivingEntity e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                    p.getBoundingBox().inflate(14), x -> x.isAlive() && !(x instanceof net.minecraft.world.entity.player.Player))) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
                if (NEAR.contains(id)) {
                    fire(p, "near:" + id);
                }
            }
        }
        if (!BIOMES.isEmpty()) {
            p.serverLevel().getBiome(p.blockPosition()).unwrapKey().ifPresent(k -> {
                String id = k.location().toString();
                if (BIOMES.contains(id)) {
                    fire(p, "biome:" + id);
                }
            });
        }
        for (String adv : ADVANCEMENTS) {
            var a = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(adv));
            if (a != null && p.getAdvancements().getOrStartProgress(a).isDone()) {
                fire(p, "advancement:" + adv);
            }
        }
        if (!STRUCTURES.isEmpty()) {
            var reg = p.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE);
            for (String s : STRUCTURES) {
                var st = reg.get(new ResourceLocation(s));
                var start = st == null ? null : startAt(p, st);
                if (start != null) {
                    fireInstance(p, d, "structure:" + s, s + "@" + start.getChunkPos().x + "," + start.getChunkPos().z);
                    Inhabitants.onStructure(p, d, s, start);
                }
            }
        }
    }

    /**
     * Inside one of the structure's real pieces (or within a few blocks of one). The structure's overall bounding box is padded for
     * terrain blending (35 x 31 x 35 around an 11 x 7 x 11 ruin), so it must not be used to decide "you are here".
     */
    /** True when the player stands in or next to a piece of the structure with this id (for example deutschquest:lesehalle). */
    public static boolean insideStructure(ServerPlayer p, String structureId) {
        var st = p.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE).get(new ResourceLocation(structureId));
        return st != null && insideStructure(p, st);
    }

    static boolean insideStructure(ServerPlayer p, net.minecraft.world.level.levelgen.structure.Structure st) {
        return startAt(p, st) != null;
    }

    /** The structure (its start) whose real pieces the player stands in or next to, or null. */
    static net.minecraft.world.level.levelgen.structure.StructureStart startAt(ServerPlayer p, net.minecraft.world.level.levelgen.structure.Structure st) {
        var sm = p.serverLevel().structureManager();
        BlockPos pos = p.blockPosition();
        int m = 4;
        BlockPos[] probes = {pos, pos.offset(m, 0, 0), pos.offset(-m, 0, 0), pos.offset(0, 0, m), pos.offset(0, 0, -m), pos.above(2), pos.below(2)};
        for (BlockPos probe : probes) {
            var start = sm.getStructureWithPieceAt(probe, st);
            if (start.isValid()) {
                return start;
            }
        }
        return null;
    }

    /**
     * A structure of this kind is discovered: every NEW structure (not every kind) gives one story entry the player has not read yet, picked at random from the
     * pool of that kind. The next ruin of the same kind therefore has something new to tell, until the pool is read.
     */
    static void fireInstance(ServerPlayer p, PlayerData d, String trigger, String instance) {
        List<Entry> list = BY_TRIGGER.get(trigger);
        if (list == null || !d.structuresSeen.add(instance)) {
            return;
        }
        while (d.structuresSeen.size() > 600) {
            d.structuresSeen.remove(d.structuresSeen.iterator().next());
        }
        List<Entry> unseen = list.stream().filter(e -> !d.lore.contains(e.key())).toList();
        if (unseen.isEmpty()) {
            return;
        }
        Entry pick = unseen.get(new java.util.Random().nextInt(unseen.size()));
        ArrayDeque<Entry> q = QUEUE.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        if (!q.contains(pick)) {
            q.add(pick);
        }
    }

    /**
     * Someone tells a story of this kind of place on request: one entry the player has not read yet, asked about right away. Returns false when everything has been read.
     */
    public static boolean tell(ServerPlayer p, PlayerData d, String trigger) {
        List<Entry> list = BY_TRIGGER.get(trigger);
        if (list == null) {
            return false;
        }
        List<Entry> unseen = list.stream().filter(e -> !d.lore.contains(e.key())).toList();
        if (unseen.isEmpty()) {
            return false;
        }
        Entry pick = unseen.get(new java.util.Random().nextInt(unseen.size()));
        ArrayDeque<Entry> q = QUEUE.get(p.getUUID());
        if (q != null) {
            q.remove(pick);
        }
        show(p, d, pick);
        return true;
    }

    private static List<String> idsOf(String trigger) {
        List<Entry> l = BY_TRIGGER.get(trigger);
        List<String> out = new ArrayList<>();
        if (l != null) {
            l.forEach(e -> out.add(e.key()));
        }
        return out;
    }

    // ================================================================== showing an entry

    static String questionKey(GrammarItem g) {
        return Integer.toHexString(g.prompt().hashCode());
    }

    private static void show(ServerPlayer p, PlayerData d, Entry e) {
        Component intro = Component.literal("Fundstück · " + e.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("   (" + modName(e.mod()) + ")").withStyle(ChatFormatting.GRAY));
        // the same question must not come back again and again (generated entries share a few): once it has been asked, a fresh question follows the story
        dev.deutschquest.Item asked = e.item();
        String qk = questionKey(e.item());
        if (d.loreQs.contains(qk)) {
            for (int tries = 0; tries < 30; tries++) {
                dev.deutschquest.Item alt = Quiz.randomItem(d, false, null);
                if (alt instanceof GrammarItem g && (d.loreQs.contains(questionKey(g)) || g.id().startsWith("lore:"))) {
                    continue;
                }
                asked = alt;
                break;
            }
            if (asked != e.item()) {
                intro = intro.copy().append(Component.literal("\n" + e.item().context()).withStyle(ChatFormatting.WHITE));
            }
        }
        ArrayDeque<Entry> waiting = QUEUE.get(p.getUUID());
        int more = waiting == null ? 0 : (int) waiting.stream().filter(w -> !d.lore.contains(w.key()) && w != e).count();
        if (more > 0) {
            intro = intro.copy().append(Component.literal("\n" + (more == 1 ? "Noch 1 weiteres Fundstück wartet." : "Noch " + more + " weitere Fundstücke warten.")).withStyle(ChatFormatting.DARK_AQUA));
        }
        // after the answer the player may go through everything that is waiting at once instead of one every minute or so
        Quiz.offerOnResult(p.getUUID(), new Quiz.Offer(() -> {
            int n = waitingCount(p.getUUID(), d);
            return n == 0 ? null : n == 1 ? "Das wartende Fundstück jetzt ansehen" : "Alle " + n + " wartenden Fundstücke jetzt durchgehen";
        }, () -> showNext(p, d)));
        boolean ok = Quiz.ask(p, asked, false, intro, v -> {
            d.lore.add(e.key());
            Journal.update(p, d, e.mod(), modName(e.mod()));
            if (v == Verdict.CORRECT || v == Verdict.ALMOST) {
                reward(p, e.reward(), v == Verdict.CORRECT ? 1.0 : 0.5);
                p.sendSystemMessage(Msg.bi(v == Verdict.CORRECT ? "✔ Fundstück gesichert." : "Fundstück gesichert (halbe Belohnung).",
                        v == Verdict.CORRECT ? "Find secured." : "Find secured (half reward).", ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Msg.bi("Der Eintrag bleibt in deinem Gedächtnis: Lies ihn noch einmal.", "The entry stays in your memory: read it again.",
                        ChatFormatting.GRAY));
                p.sendSystemMessage(Component.literal(e.item().context()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        });
        if (ok) {
            d.loreQs.add(qk);
        } else {
            Quiz.withdrawOffer(p.getUUID());
            ArrayDeque<Entry> q = QUEUE.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            q.addFirst(e);
        }
    }

    private static int waitingCount(UUID id, PlayerData d) {
        ArrayDeque<Entry> q = QUEUE.get(id);
        return q == null ? 0 : (int) q.stream().filter(w -> !d.lore.contains(w.key())).count();
    }

    /** The player asked to go through the waiting entries now: the next one is shown at once (its own answer screen offers the rest). */
    private static void showNext(ServerPlayer p, PlayerData d) {
        ArrayDeque<Entry> q = QUEUE.get(p.getUUID());
        while (q != null && !q.isEmpty()) {
            Entry next = q.poll();
            if (!d.lore.contains(next.key())) {
                Calm.asked(p.getUUID(), System.currentTimeMillis());
                show(p, d, next);
                return;
            }
        }
    }

    private static String modName(String modId) {
        return Platform.modName(modId);
    }

    static void reward(ServerPlayer p, String spec, double scale) {
        for (String part : spec.split(",")) {
            String[] f = part.trim().split(":");
            try {
                switch (f[0]) {
                    case "xp" -> p.giveExperiencePoints((int) Math.round(Integer.parseInt(f[1]) * scale));
                    case "item" -> {
                        var item = BuiltInRegistries.ITEM.get(new ResourceLocation(f[1], f[2]));
                        int n = f.length > 3 ? Integer.parseInt(f[3]) : 1;
                        n = (int) Math.max(1, Math.round(n * scale));
                        Quiz.give(p, new ItemStack(item, n));
                    }
                    case "effect" -> {
                        MobEffect fx = BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation(f[1], f[2]));
                        int secs = f.length > 3 ? Integer.parseInt(f[3]) : 60;
                        int lvl = f.length > 4 ? Integer.parseInt(f[4]) : 0;
                        if (fx != null) {
                            p.addEffect(new MobEffectInstance(fx, (int) (secs * 20 * scale), lvl));
                        }
                    }
                    default -> { }
                }
            } catch (RuntimeException ex) {
                DeutschQuest.LOGGER.warn("Bad reward '{}': {}", part, ex.toString());
            }
        }
    }

    public static int countFor(String mod) {
        int n = 0;
        for (Entry e : BY_ID.values()) {
            if (e.mod().equals(mod)) {
                n++;
            }
        }
        return n;
    }

    public static void forget(UUID id) {
        QUEUE.remove(id);
        BASELINE.remove(id);
    }
}
