package dev.deutschquest.rogue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import dev.deutschquest.DeutschQuest;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.server.level.progress.ChunkProgressListenerFactory;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

/**
 * Creates and removes dimensions while the server runs (a technique, not a mod: the server's level map is extended by reflection on field types, so it does not
 * depend on field names, which differ between development and the game). The camp is one such dimension that is kept; each expedition gets a fresh one that is
 * deleted afterwards. Nothing here needs another mod.
 */
public final class Dims {
    public static final String NS = "deutschquest";
    public static final ResourceKey<Level> CAMP = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "camp"));

    private Dims() {}

    public static ResourceKey<Level> runKey(long n) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "run_" + n));
    }

    public static boolean isRun(ResourceKey<Level> k) {
        return k.location().getNamespace().equals(NS) && k.location().getPath().startsWith("run_");
    }

    @SuppressWarnings("unchecked")
    private static Map<ResourceKey<Level>, ServerLevel> levels(MinecraftServer server) {
        for (Field f : MinecraftServer.class.getDeclaredFields()) {
            if (Map.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    Object o = f.get(server);
                    if (o instanceof Map<?, ?> m && m.containsKey(Level.OVERWORLD)) {
                        return (Map<ResourceKey<Level>, ServerLevel>) m;
                    }
                } catch (ReflectiveOperationException | RuntimeException e) {
                    // try the next field
                }
            }
        }
        throw new IllegalStateException("the server's level map was not found");
    }

    private static <T> T field(Object owner, Class<T> type) {
        for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (type.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    try {
                        f.setAccessible(true);
                        Object o = f.get(owner);
                        if (o != null) {
                            return type.cast(o);
                        }
                    } catch (ReflectiveOperationException e) {
                        // next
                    }
                }
            }
        }
        throw new IllegalStateException("no field of type " + type.getSimpleName());
    }

    public static ServerLevel get(MinecraftServer server, ResourceKey<Level> key) {
        return server.getLevel(key);
    }

    /** Creates the dimension (or returns it if it exists). The dimension type is the overworld's; {@code generator} decides what it looks like. */
    public static ServerLevel create(MinecraftServer server, ResourceKey<Level> key, ChunkGenerator generator) {
        return create(server, key, generator, null);
    }

    /** As above with a dimension type of its own ({@code null} = the overworld's). */
    public static synchronized ServerLevel create(MinecraftServer server, ResourceKey<Level> key, ChunkGenerator generator, Holder<DimensionType> typeOrNull) {
        ServerLevel existing = levels(server).get(key);
        if (existing != null) {
            return existing;
        }
        ServerLevel overworld = server.overworld();
        Holder<DimensionType> type = typeOrNull != null ? typeOrNull : overworld.dimensionTypeRegistration();
        LevelStem stem = new LevelStem(type, generator);
        LevelStorageSource.LevelStorageAccess storage = field(server, LevelStorageSource.LevelStorageAccess.class);
        ChunkProgressListener progress = field(server, ChunkProgressListenerFactory.class).create(11);
        DerivedLevelData data = new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData());
        long seed = server.getWorldData().worldGenOptions().seed();
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(), storage, data, key, stem, progress, false, BiomeManager.obfuscateSeed(seed), List.of(), false,
                overworld.getRandomSequences());
        levels(server).put(key, level);
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
        DeutschQuest.LOGGER.info("[rogue] dimension {} created", key.location());
        return level;
    }

    /** Closes the dimension and deletes its files. No player may be inside. */
    public static synchronized void remove(MinecraftServer server, ServerLevel level) {
        ResourceKey<Level> key = level.dimension();
        if (!isRun(key)) {
            throw new IllegalArgumentException("only expedition dimensions are removed: " + key.location());
        }
        for (var p : List.copyOf(level.players())) {
            Missions.kickOut(p);
        }
        Path dir = field(server, LevelStorageSource.LevelStorageAccess.class).getDimensionPath(key);
        try {
            level.save(null, true, false);
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] saving {} before closing failed: {}", key.location(), e.toString());
        }
        levels(server).remove(key);
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Unload(level));
        try {
            level.close();
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] closing {} failed: {}", key.location(), e.toString());
        }
        deleteRunDir(dir);
        DeutschQuest.LOGGER.info("[rogue] dimension {} removed", key.location());
    }

    /** Deletes expedition folders left behind by an earlier session (a crash, or the server stopped during a run). Only folders named run_N under our namespace. */
    public static void scrubOld(MinecraftServer server) {
        Path ns = field(server, LevelStorageSource.LevelStorageAccess.class).getDimensionPath(runKey(0)).getParent();
        if (ns == null || !Files.isDirectory(ns)) {
            return;
        }
        try (Stream<Path> s = Files.list(ns)) {
            s.filter(p -> p.getFileName().toString().matches("run_\\d+")).forEach(Dims::deleteRunDir);
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("[rogue] could not list old expedition folders: {}", e.toString());
        }
    }

    private static void deleteRunDir(Path dir) {
        if (dir == null || !dir.getFileName().toString().matches("run_\\d+") || !Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    // a file still in use is removed by the next start
                }
            });
        } catch (IOException e) {
            DeutschQuest.LOGGER.warn("[rogue] could not delete {}: {}", dir, e.toString());
        }
    }

    /** True if the block getter is a level in one of our dimensions. */
    public static boolean ours(BlockGetter g) {
        return g instanceof Level l && l.dimension().location().getNamespace().equals(NS);
    }

    /** Keeps the border of a dimension of ours independent of the overworld's. */
    public static void border(ServerLevel level, double cx, double cz, double size) {
        level.getWorldBorder().setCenter(cx, cz);
        level.getWorldBorder().setSize(size);
    }
}
