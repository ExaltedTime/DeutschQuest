package dev.deutschquest.worldgen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Every structure that was kept in one dimension: its kind, the start chunk and the box of each piece. New structures are compared with these boxes.
 * Stored beside the dimension's data, so a world that is closed and opened again remembers what is already there.
 */
public final class Ledger {
    /** One kept structure. {@code tier} is recomputed from the kind when a file is loaded. */
    public record Placed(ResourceLocation id, int tier, int chunkX, int chunkZ, BoundingBox[] pieces, BoundingBox bounds) {
        /** True when this entry is the structure that starts in that chunk (it never counts as an overlap with itself). */
        public boolean same(ResourceLocation otherId, int cx, int cz) {
            return chunkX == cx && chunkZ == cz && id.equals(otherId);
        }

        /** True when any piece of this structure, grown by margin blocks, touches any piece of the other. */
        public boolean touches(BoundingBox[] others, BoundingBox otherBounds, int margin) {
            if (!bounds.intersects(otherBounds.inflatedBy(margin))) {
                return false;
            }
            for (BoundingBox a : pieces) {
                BoundingBox grown = a.inflatedBy(margin);
                for (BoundingBox b : others) {
                    if (grown.intersects(b)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private static final int CELL_SHIFT = 6;
    private final Map<Long, CopyOnWriteArrayList<Placed>> cells = new ConcurrentHashMap<>();
    private final Map<String, Placed> byStart = new ConcurrentHashMap<>();
    private volatile int count;

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xffffffffL);
    }

    public int size() {
        return count;
    }

    /** Kept structures whose box may touch the given box (a superset: test with {@link Placed#touches}). */
    public List<Placed> near(BoundingBox box, int margin) {
        List<Placed> out = new ArrayList<>();
        for (int cx = (box.minX() - margin) >> CELL_SHIFT; cx <= (box.maxX() + margin) >> CELL_SHIFT; cx++) {
            for (int cz = (box.minZ() - margin) >> CELL_SHIFT; cz <= (box.maxZ() + margin) >> CELL_SHIFT; cz++) {
                List<Placed> l = cells.get(key(cx, cz));
                if (l != null) {
                    for (Placed p : l) {
                        if (!containsIdentity(out, p)) {
                            out.add(p);
                        }
                    }
                }
            }
        }
        return out;
    }

    private static boolean containsIdentity(List<Placed> l, Placed p) {
        for (Placed q : l) {
            if (q == p) {
                return true;
            }
        }
        return false;
    }

    public void add(Placed p) {
        remove(p.id(), p.chunkX(), p.chunkZ()); // a chunk that is generated again replaces its earlier entry
        byStart.put(startKey(p.id(), p.chunkX(), p.chunkZ()), p);
        for (int cx = p.bounds().minX() >> CELL_SHIFT; cx <= p.bounds().maxX() >> CELL_SHIFT; cx++) {
            for (int cz = p.bounds().minZ() >> CELL_SHIFT; cz <= p.bounds().maxZ() >> CELL_SHIFT; cz++) {
                cells.computeIfAbsent(key(cx, cz), k -> new CopyOnWriteArrayList<>()).add(p);
            }
        }
        count++;
    }

    /** Drops the entry of this kind at this start chunk, if any. */
    public void remove(ResourceLocation id, int chunkX, int chunkZ) {
        Placed p = byStart.remove(startKey(id, chunkX, chunkZ));
        if (p != null) {
            removeEverywhere(p);
        }
    }

    private void removeEverywhere(Placed p) {
        for (int cx = p.bounds().minX() >> CELL_SHIFT; cx <= p.bounds().maxX() >> CELL_SHIFT; cx++) {
            for (int cz = p.bounds().minZ() >> CELL_SHIFT; cz <= p.bounds().maxZ() >> CELL_SHIFT; cz++) {
                List<Placed> l = cells.get(key(cx, cz));
                if (l != null) {
                    l.remove(p);
                }
            }
        }
        count--;
    }

    private static String startKey(ResourceLocation id, int cx, int cz) {
        return id + "@" + cx + "," + cz;
    }

    /** Every kept structure once. */
    public void forEach(java.util.function.Consumer<Placed> action) {
        byStart.values().forEach(action);
    }

    public void clear() {
        cells.clear();
        byStart.clear();
        count = 0;
    }

    // ------------------------------------------------------------------ storage

    public CompoundTag toTag() {
        ListTag list = new ListTag();
        java.util.Set<Placed> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (List<Placed> l : cells.values()) {
            for (Placed p : l) {
                if (!seen.add(p)) {
                    continue;
                }
                CompoundTag t = new CompoundTag();
                t.putString("id", p.id().toString());
                t.putInt("x", p.chunkX());
                t.putInt("z", p.chunkZ());
                int[] boxes = new int[p.pieces().length * 6];
                for (int i = 0; i < p.pieces().length; i++) {
                    BoundingBox b = p.pieces()[i];
                    boxes[i * 6] = b.minX();
                    boxes[i * 6 + 1] = b.minY();
                    boxes[i * 6 + 2] = b.minZ();
                    boxes[i * 6 + 3] = b.maxX();
                    boxes[i * 6 + 4] = b.maxY();
                    boxes[i * 6 + 5] = b.maxZ();
                }
                t.putIntArray("b", boxes);
                list.add(t);
            }
        }
        CompoundTag root = new CompoundTag();
        root.putInt("version", 1);
        root.put("kept", list);
        return root;
    }

    /** Fills the ledger from a saved tag; tierOf gives the current tier of a kind. */
    public int fromTag(CompoundTag root, java.util.function.ToIntFunction<ResourceLocation> tierOf) {
        clear();
        int n = 0;
        for (Tag e : root.getList("kept", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            ResourceLocation id = ResourceLocation.tryParse(t.getString("id"));
            int[] b = t.getIntArray("b");
            if (id == null || b.length == 0 || b.length % 6 != 0) {
                continue;
            }
            BoundingBox[] pieces = new BoundingBox[b.length / 6];
            for (int i = 0; i < pieces.length; i++) {
                pieces[i] = new BoundingBox(b[i * 6], b[i * 6 + 1], b[i * 6 + 2], b[i * 6 + 3], b[i * 6 + 4], b[i * 6 + 5]);
            }
            add(new Placed(id, tierOf.applyAsInt(id), t.getInt("x"), t.getInt("z"), pieces, union(pieces)));
            n++;
        }
        return n;
    }

    public static BoundingBox union(BoundingBox[] pieces) {
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (BoundingBox b : pieces) {
            x0 = Math.min(x0, b.minX());
            y0 = Math.min(y0, b.minY());
            z0 = Math.min(z0, b.minZ());
            x1 = Math.max(x1, b.maxX());
            y1 = Math.max(y1, b.maxY());
            z1 = Math.max(z1, b.maxZ());
        }
        return new BoundingBox(x0, y0, z0, x1, y1, z1);
    }

    public void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        NbtIo.writeCompressed(toTag(), tmp.toFile());
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public int load(Path file, java.util.function.ToIntFunction<ResourceLocation> tierOf) throws IOException {
        if (!Files.exists(file)) {
            clear();
            return 0;
        }
        return fromTag(NbtIo.readCompressed(file.toFile()), tierOf);
    }
}
