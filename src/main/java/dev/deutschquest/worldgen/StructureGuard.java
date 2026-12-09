package dev.deutschquest.worldgen;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Settings;
import dev.deutschquest.mixin.StructureManagerAccessor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Keeps structures from different mods from growing into each other, without removing structures that merely stand near one another (which is what the
 * mod "No Structure Overlap" does: with a big pack it removes about 85% of all structures).
 *
 * <p>A structure is cancelled only when its real pieces would touch the pieces of one that is already there, in the same dimension, on all three axes. When two
 * kinds meet, the rarer one wins (see {@link Tiers}): a common kind never removes a rare one, and common kinds also keep away from the spot where a landmark
 * (village, ancient city, mansion, DeutschQuest's sites, ...) is about to be placed, so the rare structure is not the one that loses when the common one
 * happened to be generated first.</p>
 *
 * <p>Hooked in {@code ChunkGeneratorMixin}; every failure here lets the structure through (generation must never break).</p>
 */
public final class StructureGuard {
    /** What the mixin knows about the chunk being generated, on the generating thread. */
    private static final class Ctx {
        // weak, so that a generating thread which never reached leave() (an exception in the generator) cannot keep a world, its chunks and its
        // registries alive after the player has left; the generating call itself holds the real references for as long as it runs
        private final java.lang.ref.WeakReference<RegistryAccess> registries;
        private final java.lang.ref.WeakReference<ChunkGeneratorStructureState> state;
        private final java.lang.ref.WeakReference<StructureManager> manager;
        private final java.lang.ref.WeakReference<ChunkGenerator> generator;
        private final java.lang.ref.WeakReference<StructureTemplateManager> templates;
        private final java.lang.ref.WeakReference<ChunkAccess> chunk;

        Ctx(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager manager, ChunkGenerator generator, StructureTemplateManager templates,
                ChunkAccess chunk) {
            this.registries = new java.lang.ref.WeakReference<>(registries);
            this.state = new java.lang.ref.WeakReference<>(state);
            this.manager = new java.lang.ref.WeakReference<>(manager);
            this.generator = new java.lang.ref.WeakReference<>(generator);
            this.templates = new java.lang.ref.WeakReference<>(templates);
            this.chunk = new java.lang.ref.WeakReference<>(chunk);
        }

        RegistryAccess registries() { return registries.get(); }
        ChunkGeneratorStructureState state() { return state.get(); }
        StructureManager manager() { return manager.get(); }
        ChunkGenerator generator() { return generator.get(); }
        StructureTemplateManager templates() { return templates.get(); }
        ChunkAccess chunk() { return chunk.get(); }

        boolean alive() {
            return registries() != null && state() != null && manager() != null && generator() != null && templates() != null && chunk() != null;
        }
    }

    private static final ThreadLocal<Ctx> CTX = new ThreadLocal<>();
    private static final Map<ResourceKey<Level>, Ledger> LEDGERS = new ConcurrentHashMap<>();
    private static final Map<ChunkGeneratorStructureState, Tiers> TIERS = Collections.synchronizedMap(new WeakHashMap<>());

    /** Switched on at start-up when the setting is on and No Structure Overlap is not installed. */
    public static volatile boolean enabled = false;
    private static volatile boolean failedOnce = false;

    private static final AtomicInteger KEPT = new AtomicInteger();
    private static final AtomicInteger OVERLAP = new AtomicInteger();
    private static final AtomicInteger ZONE = new AtomicInteger();
    private static final AtomicInteger OVERRIDE = new AtomicInteger();
    private static final Map<String, AtomicInteger> CANCELLED = new ConcurrentHashMap<>();

    private StructureGuard() {}

    // ------------------------------------------------------------------ mixin entry points

    public static void enter(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager manager, ChunkGenerator generator,
            StructureTemplateManager templates, ChunkAccess chunk) {
        if (enabled) {
            CTX.set(new Ctx(registries, state, manager, generator, templates, chunk));
        }
    }

    public static void leave() {
        CTX.remove();
    }

    /** Called with every structure the game just generated for a chunk; returns the start itself, or {@link StructureStart#INVALID_START} to drop it. */
    public static StructureStart review(Structure structure, StructureStart start, ChunkPos chunk) {
        Ctx c = CTX.get();
        if (c == null || !enabled || start == null || !start.isValid() || !c.alive()) {
            return start;
        }
        try {
            ServerLevel level = levelOf(c.manager());
            ResourceLocation id = c.registries().registryOrThrow(Registries.STRUCTURE).getKey(structure);
            if (level == null || id == null) {
                return start;
            }
            List<StructurePiece> list = start.getPieces();
            BoundingBox[] pieces = new BoundingBox[list.size()];
            for (int i = 0; i < pieces.length; i++) {
                pieces[i] = list.get(i).getBoundingBox();
            }
            BoundingBox bounds = Ledger.union(pieces);
            Tiers tiers = tiersFor(c);
            int tier = tiers.tierOf(structure);
            Ledger ledger = LEDGERS.computeIfAbsent(level.dimension(), k -> new Ledger());
            int margin = Settings.structureGuardMargin;
            synchronized (ledger) {
                for (Ledger.Placed other : ledger.near(bounds, margin)) {
                    if (other.same(id, chunk.x, chunk.z)) {
                        continue; // this very structure, generated a second time
                    }
                    if (other.touches(pieces, bounds, margin)) {
                        // Only scarce kinds are protected: a landmark, or a kind of which fewer than structureGuardProtect have been kept in this
                        // dimension so far. A protected structure is never cancelled; an ordinary one gives way to a protected one that is already
                        // there, and otherwise whichever was generated first stays.
                        boolean mine = protectedKind(level, id, tier);
                        boolean theirs = protectedKind(level, other.id(), other.tier());
                        if (mine && (!theirs || tier >= other.tier())) {
                            OVERRIDE.incrementAndGet();
                            continue;
                        }
                        OVERLAP.incrementAndGet();
                        cancelled(id);
                        return StructureStart.INVALID_START;
                    }
                }
                if (tier < 2 && tiers.touchesLandmark(new Tiers.World(c.registries(), c.state(), c.generator(), c.templates(), c.chunk()), pieces, bounds,
                        Settings.structureGuardReach, margin)) {
                    ZONE.incrementAndGet();
                    cancelled(id);
                    return StructureStart.INVALID_START;
                }
                ledger.add(new Ledger.Placed(id, tier, chunk.x, chunk.z, pieces, bounds));
                kinds(level).computeIfAbsent(id, k -> new AtomicInteger()).incrementAndGet();
            }
            KEPT.incrementAndGet();
            return start;
        } catch (RuntimeException | LinkageError e) {
            if (!failedOnce) {
                failedOnce = true;
                DeutschQuest.LOGGER.warn("Structure guard failed once and lets the structure through: {}", e.toString());
            }
            return start;
        }
    }

    private static final Map<ResourceKey<Level>, Map<ResourceLocation, AtomicInteger>> KINDS = new ConcurrentHashMap<>();

    private static Map<ResourceLocation, AtomicInteger> kinds(ServerLevel level) {
        return KINDS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
    }

    private static int count(ServerLevel level, ResourceLocation id) {
        AtomicInteger n = kinds(level).get(id);
        return n == null ? 0 : n.get();
    }

    private static boolean protectedKind(ServerLevel level, ResourceLocation id, int tier) {
        return tier >= 2 || count(level, id) < Settings.structureGuardProtect;
    }

    private static void cancelled(ResourceLocation id) {
        CANCELLED.computeIfAbsent(id.toString(), k -> new AtomicInteger()).incrementAndGet();
    }

    private static Tiers tiersFor(Ctx c) {
        Tiers t = TIERS.get(c.state());
        if (t == null) {
            t = Tiers.build(c.state(), c.registries().registryOrThrow(Registries.STRUCTURE), Settings.structureGuardLandmarkArea,
                    Settings.structureGuardLandmarks, Settings.structureGuardCommon);
            TIERS.put(c.state(), t);
        }
        return t;
    }

    private static ServerLevel levelOf(StructureManager manager) {
        LevelAccessor la = ((StructureManagerAccessor) manager).dq$level();
        if (la instanceof ServerLevel sl) {
            return sl;
        }
        if (la instanceof WorldGenRegion r) {
            return r.getLevel();
        }
        return null;
    }

    // ------------------------------------------------------------------ persistence and reports

    private static Path file(ServerLevel level) {
        Path root = level.getServer().getWorldPath(LevelResource.ROOT);
        return DimensionType.getStorageFolder(level.dimension(), root).resolve("data").resolve("deutschquest_structures.dat");
    }

    /** Loads the kept structures of a dimension as its level opens, saves them when the level saves, closes or the server stops. */
    public static final class Events {
        @SubscribeEvent
        public void onLoad(LevelEvent.Load e) {
            if (!enabled || !(e.getLevel() instanceof ServerLevel level)) {
                return;
            }
            Ledger l = new Ledger();
            try {
                int n = l.load(file(level), id -> 1);
                if (n > 0) {
                    DeutschQuest.LOGGER.info("Structure guard: {} kept structures remembered in {}", n, level.dimension().location());
                }
            } catch (IOException | RuntimeException ex) {
                DeutschQuest.LOGGER.warn("Structure guard: could not read the list of kept structures of {}: {}", level.dimension().location(), ex.toString());
            }
            LEDGERS.put(level.dimension(), l);
            Map<ResourceLocation, AtomicInteger> counts = kinds(level);
            counts.clear();
            l.forEach(p -> counts.computeIfAbsent(p.id(), k -> new AtomicInteger()).incrementAndGet());
        }

        @SubscribeEvent
        public void onSave(LevelEvent.Save e) {
            if (enabled && e.getLevel() instanceof ServerLevel level) {
                write(level);
            }
        }

        @SubscribeEvent
        public void onUnload(LevelEvent.Unload e) {
            if (enabled && e.getLevel() instanceof ServerLevel level) {
                write(level);
                LEDGERS.remove(level.dimension());
                KINDS.remove(level.dimension());
                if (level.dimension() == Level.OVERWORLD) {
                    report();
                }
            }
        }
    }

    private static void write(ServerLevel level) {
        Ledger l = LEDGERS.get(level.dimension());
        if (l == null || l.size() == 0) {
            return;
        }
        try {
            synchronized (l) {
                l.save(file(level));
            }
        } catch (IOException | RuntimeException ex) {
            DeutschQuest.LOGGER.warn("Structure guard: could not save the list of kept structures: {}", ex.toString());
        }
    }

    /** One line with the totals; with -Ddq.test the cancelled kinds follow. */
    public static void report() {
        DeutschQuest.LOGGER.info("Structure guard: kept {}, cancelled {} for touching another structure and {} for lying where a landmark is due; {} rarer structures were let through next to a commoner one",
                KEPT.get(), OVERLAP.get(), ZONE.get(), OVERRIDE.get());
        if (System.getProperty("dq.test") != null) {
            Map<String, Integer> sorted = new TreeMap<>();
            CANCELLED.forEach((k, v) -> sorted.put(k, v.get()));
            DeutschQuest.LOGGER.info("[test] structure guard cancelled per kind: {}", sorted);
        }
    }

    /** For tests: the numbers so far. */
    public static int[] counters() {
        return new int[] {KEPT.get(), OVERLAP.get(), ZONE.get(), OVERRIDE.get()};
    }

    /** Kept structures remembered for a dimension (for tests and the log). */
    public static int remembered(ResourceKey<Level> dimension) {
        Ledger l = LEDGERS.get(dimension);
        return l == null ? 0 : l.size();
    }
}
