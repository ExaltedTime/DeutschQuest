package dev.deutschquest.rogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The dimensions of the mod. All are ordinary data-pack dimensions (data/deutschquest/dimension/*.json): the camp, which is kept, and three expedition dimensions
 * (one each for a structure of the Overworld, the Nether and the End), where one mission at a time is set up in untouched land and wiped afterwards. Nothing is
 * created while the game runs, and a dimension nobody is in holds no chunks.
 */
public final class Dims {
    public static final String NS = "deutschquest";
    public static final ResourceKey<Level> CAMP = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "camp"));
    public static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "expedition"));
    public static final ResourceKey<Level> ARENA_NETHER = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "expedition_nether"));
    public static final ResourceKey<Level> ARENA_END = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NS, "expedition_end"));
    /** The expedition dimensions, Overworld first. */
    public static final java.util.List<ResourceKey<Level>> ARENAS = java.util.List.of(ARENA, ARENA_NETHER, ARENA_END);

    private static final String MARKER = "dq_run_open";

    private Dims() {}

    /** The expedition dimension for a structure of that realm: it is generated in the dimension it comes from. */
    public static ResourceKey<Level> arenaOf(Vanilla.Realm realm) {
        return switch (realm) {
            case NETHER -> ARENA_NETHER;
            case END -> ARENA_END;
            default -> ARENA;
        };
    }

    /** Notes in the folder of an arena that a run is open (its land must survive a restart), or, with {@code open} false, that none is (in all arenas). */
    public static void mark(MinecraftServer server, ResourceKey<Level> arena, boolean open) {
        for (ResourceKey<Level> k : ARENAS) {
            if (open && !k.equals(arena)) {
                continue;
            }
            Path f = DimensionType.getStorageFolder(k, server.getWorldPath(LevelResource.ROOT)).resolve(MARKER);
            try {
                if (open) {
                    Files.createDirectories(f.getParent());
                    Files.writeString(f, "open");
                } else {
                    Files.deleteIfExists(f);
                }
            } catch (IOException e) {
                DeutschQuest.LOGGER.warn("[rogue] could not update {}: {}", f, e.toString());
            }
        }
    }

    /** True for one of the expedition dimensions. */
    public static boolean isRun(ResourceKey<Level> k) {
        return ARENAS.contains(k);
    }

    /** True if the block getter is a level in one of our dimensions. */
    public static boolean ours(BlockGetter g) {
        return g instanceof Level l && l.dimension().location().getNamespace().equals(NS);
    }

    /**
     * Deletes what an earlier session left in the expedition dimension (its chunks) and the folders of the old per-run dimensions of version 4.0.0. Call before the
     * levels load: the server has not opened the folder yet.
     */
    public static void scrub(MinecraftServer server) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        Path ns = DimensionType.getStorageFolder(ARENA, root).getParent();
        deleteTree(DimensionType.getStorageFolder(Gallery.DIM, root)); // the gallery is never kept
        for (ResourceKey<Level> k : ARENAS) {
            Path arena = DimensionType.getStorageFolder(k, root);
            if (!Files.exists(arena.resolve(MARKER))) { // an open run keeps its land
                deleteTree(arena);
            }
        }
        if (ns != null && Files.isDirectory(ns)) {
            try (Stream<Path> s = Files.list(ns)) {
                s.filter(p -> p.getFileName().toString().matches("run_\\d+")).forEach(Dims::deleteTree);
            } catch (IOException e) {
                DeutschQuest.LOGGER.warn("[rogue] could not list {}: {}", ns, e.toString());
            }
        }
    }

    private static void deleteTree(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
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

    private static final java.util.Map<java.util.UUID, String> SENT = new java.util.HashMap<>();
    private static int beat;

    /**
     * Makes sure every player in the camp or the arena has the border of that dimension on the client. The server enforces its border either way, but the
     * client only draws it and stops walking at it if it was told; it is told again whenever the dimension or the border changed, and every other second regardless
     * (a border packet that arrives while the new land is still loading is easily lost).
     */
    public static void syncBorders(net.minecraft.server.MinecraftServer server) {
        boolean again = ++beat % 2 == 0; // called once a second
        for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
            net.minecraft.server.level.ServerLevel lv = p.serverLevel();
            if (!ours(lv)) {
                SENT.remove(p.getUUID());
                continue;
            }
            net.minecraft.world.level.border.WorldBorder wb = lv.getWorldBorder();
            String now = lv.dimension().location() + "|" + wb.getSize() + "|" + wb.getCenterX() + "|" + wb.getCenterZ();
            if (again || !now.equals(SENT.get(p.getUUID()))) {
                SENT.put(p.getUUID(), now);
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket(wb));
            }
        }
    }

    /** Keeps everybody inside the border of the camp and the arena (every tick). */
    public static void enforce(net.minecraft.server.MinecraftServer server) {
        clock++;
        if (!Wall.enabled) {
            return;
        }
        for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
            net.minecraft.server.level.ServerLevel lv = p.serverLevel();
            if (ours(lv)) {
                wall(p, lv.getWorldBorder());
            }
        }
    }

    /** Makes the client send the border again at the next tick (after a change of dimension, a respawn or a login). */
    public static void resend(net.minecraft.server.level.ServerPlayer p) {
        SENT.remove(p.getUUID());
        if (ours(p.serverLevel()) && p.connection != null) {
            net.minecraft.world.level.border.WorldBorder wb = p.serverLevel().getWorldBorder();
            SENT.put(p.getUUID(), p.serverLevel().dimension().location() + "|" + wb.getSize() + "|" + wb.getCenterX() + "|" + wb.getCenterZ());
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket(wb));
        }
    }

    private static final java.util.Map<java.util.UUID, Integer> TOLD = new java.util.HashMap<>();
    private static int clock;

    /**
     * The border as a real wall, whatever the client thinks: vanilla only blocks a player who is still near the edge, and one who got past it (an ender pearl,
     * a chorus fruit, a spell, a lost packet, a fall) walks free. Whoever is at or past the edge is put back inside at once, every tick, with no damage and no
     * speed, so that nobody is seen outside it for longer than a tick; the message is shown at most once in a few seconds.
     */
    private static void wall(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.border.WorldBorder wb) {
        if (p.isSpectator() || p.isRemoved()) {
            return;
        }
        double[] to = Wall.inside(wb, p.getX(), p.getZ());
        if (to == null) {
            return;
        }
        if (p.isPassenger()) {
            p.stopRiding();
        }
        p.connection.teleport(to[0], p.getY(), to[1], p.getYRot(), p.getXRot());
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.fallDistance = 0;
        p.hurtMarked = true;
        int now = clock;
        Integer last = TOLD.get(p.getUUID());
        if (last == null || now - last > 60) {
            TOLD.put(p.getUUID(), now);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Dahinter geht es nicht weiter.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
        }
    }

    /** Sets the border of one of our dimensions (each has its own). */
    public static void border(net.minecraft.server.level.ServerLevel level, double cx, double cz, double size) {
        net.minecraft.world.level.border.WorldBorder wb = level.getWorldBorder();
        wb.setCenter(cx, cz);
        wb.setSize(size);
        // an ordinary Minecraft border: a wall that cannot be walked through, with the usual red warning at the edge and no damage at all
        wb.setDamagePerBlock(0);
        wb.setDamageSafeZone(5);
        wb.setWarningBlocks(5);
        wb.setWarningTime(15);
    }
}
