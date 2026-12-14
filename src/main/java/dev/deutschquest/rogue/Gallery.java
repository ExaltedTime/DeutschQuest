package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The structure gallery (test worlds only): pick a mod in the test menu and every structure it registers (jigsaw structures, put together the way the game does it) and
 * every loose structure file it ships (the single buildings and pieces) stands in rows in the flat dimension {@code deutschquest:gallery}, each with its name floating in
 * front of it, so that the author can walk along and choose what would look good in the camp. Each mod has its own corner; the dimension is wiped at every start.
 * The building is spread over server ticks, a few milliseconds at a time.
 */
public final class Gallery {
    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Dims.NS, "gallery"));
    /** Blocks between the corners of two mods' galleries (along x). */
    private static final int SLOT = 3200;
    private static final int ROW_W = 760;
    private static final int GAP = 20;
    private static final int LABEL = 10;
    private static final long BUDGET_NANOS = 30_000_000L;
    private static final int G = Camp.GROUND;

    private Gallery() {}

    public static boolean in(Level l) {
        return l.dimension().equals(DIM);
    }

    /** One mod's worth of buildings: registered structures and structure files. */
    public record Mod(String ns, String name, int slot, List<String> structures, List<String> templates) {}

    private record Entry(String id, boolean structure) {}

    private static final class Job {
        final Mod mod;
        final int ox;
        final int oz;
        final List<Entry> entries = new ArrayList<>();
        final GalleryPacker pack = new GalleryPacker(ROW_W, GAP, LABEL);
        int next;
        int ok;
        int failed;
        boolean done;
        boolean lastStructure = true;

        Job(Mod m) {
            mod = m;
            ox = m.slot() * SLOT;
            oz = 0;
            for (String s : m.structures()) {
                entries.add(new Entry(s, true));
            }
            for (String t : m.templates()) {
                entries.add(new Entry(t, false));
            }
        }
    }

    private static List<Mod> cache;
    private static final Map<String, Job> JOBS = new HashMap<>();
    private static int beat;

    /** Forgets everything (a new world: the old gallery is gone with the dimension's folder). */
    public static void reset() {
        JOBS.clear();
        synchronized (Gallery.class) {
            cache = null;
        }
    }

    // ------------------------------------------------------------------ what there is

    static synchronized List<Mod> mods(MinecraftServer server) {
        if (cache != null) {
            return cache;
        }
        Map<String, List<String>> structures = new TreeMap<>();
        Registry<Structure> reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (ResourceLocation k : reg.keySet()) {
            structures.computeIfAbsent(k.getNamespace(), x -> new ArrayList<>()).add(k.toString());
        }
        Map<String, List<String>> templates = new TreeMap<>();
        for (ResourceLocation rl : server.getResourceManager().listResources("structures", r -> r.getPath().endsWith(".nbt")).keySet()) {
            String path = rl.getPath().substring("structures/".length(), rl.getPath().length() - 4);
            templates.computeIfAbsent(rl.getNamespace(), x -> new ArrayList<>()).add(rl.getNamespace() + ":" + path);
        }
        java.util.TreeSet<String> all = new java.util.TreeSet<>(structures.keySet());
        all.addAll(templates.keySet());
        List<Mod> out = new ArrayList<>();
        int slot = 1;
        for (String ns : all) {
            List<String> s = new ArrayList<>(structures.getOrDefault(ns, List.of()));
            List<String> t = new ArrayList<>(templates.getOrDefault(ns, List.of()));
            s.sort(null);
            t.sort(null);
            String name = "minecraft".equals(ns) ? "Minecraft" : net.minecraftforge.fml.ModList.get().getModContainerById(ns).map(c -> c.getModInfo().getDisplayName()).orElse(ns);
            out.add(new Mod(ns, name, slot++, s, t));
        }
        out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        cache = out;
        return out;
    }

    public static Optional<Mod> find(MinecraftServer server, String ns) {
        return mods(server).stream().filter(m -> m.ns().equals(ns)).findFirst();
    }

    // ------------------------------------------------------------------ the menu

    public static void menu(ServerPlayer p, RogueData d) {
        if (!TestMode.on()) {
            return;
        }
        List<Mod> mods = mods(p.server);
        Panel.Builder b = Panel.of(Component.literal("Strukturgalerie")).sub(Ui.aqua("Testmodus  ·  " + mods.size() + " Mods mit Bauten"))
                .text(Ui.gray("Wähle ein Mod: Alle seine Strukturen (zusammengesetzt) und Vorlagen (einzelne Bauten und Teile) werden in Reihen aufgebaut, jede mit ihrem Namen davor. "
                        + "Geh die Reihen ab und sag mir, was ins Lager passt. Der Rückruf (Echo-Splitter) bringt dich zurück."));
        for (Mod m : mods) {
            b.card(Ui.icon(Items.JIGSAW), Ui.white(m.name()), Ui.aqua(m.structures().size() + " Strukturen  ·  " + m.templates().size() + " Vorlagen"), Ui.gray(m.ns()));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < mods.size()) {
                go(p, mods.get(i));
            } else if (i >= 0) {
                TestMode.open(p, d);
            }
        });
    }

    /** Takes the player to the corner of this mod's gallery, which starts to be built if it is not yet. */
    public static boolean go(ServerPlayer p, Mod m) {
        ServerLevel g = p.server.getLevel(DIM);
        if (g == null) {
            p.sendSystemMessage(Component.literal("Die Galerie-Dimension fehlt: Ist das Datenpaket der Mod geladen?").withStyle(ChatFormatting.RED));
            return false;
        }
        Job j = JOBS.computeIfAbsent(m.ns(), k -> new Job(m));
        Missions.TELEPORTING.add(p.getUUID());
        try {
            p.teleportTo(g, j.ox + 4.5, G + 2, j.oz - 10, 0f, 15f);
        } finally {
            Missions.TELEPORTING.remove(p.getUUID());
        }
        boolean has = false;
        for (net.minecraft.world.item.ItemStack s : p.getInventory().items) {
            has |= TestMode.isRecall(s);
        }
        if (!has) {
            p.getInventory().add(TestMode.recallItem());
        }
        p.sendSystemMessage(Component.literal("Galerie " + m.name() + ": " + m.structures().size() + " Strukturen, " + m.templates().size() + " Vorlagen"
                + (j.done ? " (fertig aufgebaut)" : " werden aufgebaut, das dauert einen Moment") + ". Die Reihen laufen nach Osten (x) und dann nach Süden (z); der Rückruf bringt dich ins Lager.").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Where the structure file {@code id} would be found: a Gallery label's text. */
    static String size(Vec3i s) {
        return s.getX() + " × " + s.getZ() + " × " + s.getY();
    }

    // ------------------------------------------------------------------ building, a little every tick

    public static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) {
            return;
        }
        ServerLevel g = server.getLevel(DIM);
        if (g == null) {
            return;
        }
        long end = System.nanoTime() + BUDGET_NANOS;
        for (Job j : JOBS.values()) {
            while (!j.done && System.nanoTime() < end) {
                step(g, j);
            }
        }
        if (++beat % 40 == 0) {
            for (ServerPlayer p : g.players()) {
                for (Job j : JOBS.values()) {
                    if (!j.done && Math.abs(p.getX() - j.ox) < SLOT / 2) {
                        dev.deutschquest.Msg.actionbarAlways(p, Component.literal("Galerie " + j.mod.name() + ": " + j.next + " von " + j.entries.size()).withStyle(ChatFormatting.AQUA));
                    }
                }
            }
        }
    }

    private static void step(ServerLevel g, Job j) {
        if (j.next >= j.entries.size()) {
            j.done = true;
            DeutschQuest.LOGGER.info("[gallery] {}: {} placed, {} could not be", j.mod.ns(), j.ok, j.failed);
            for (ServerPlayer p : g.players()) {
                if (Math.abs(p.getX() - j.ox) < SLOT / 2) {
                    p.sendSystemMessage(Component.literal("Galerie " + j.mod.name() + " ist fertig: " + j.ok + " Bauten" + (j.failed > 0 ? ", " + j.failed + " ließen sich nicht aufbauen (siehe Log)" : "") + ".").withStyle(ChatFormatting.GREEN));
                }
            }
            return;
        }
        Entry e = j.entries.get(j.next++);
        if (e.structure() != j.lastStructure) { // the single files start on a new row
            j.pack.newRow();
            j.lastStructure = e.structure();
        }
        try {
            if (e.structure()) {
                structure(g, j, e.id());
            } else {
                template(g, j, e.id());
            }
            j.ok++;
        } catch (RuntimeException ex) {
            j.failed++;
            DeutschQuest.LOGGER.warn("[gallery] {} could not be built: {}", e.id(), ex.toString());
        }
    }

    private static void template(ServerLevel g, Job j, String id) {
        StructureTemplate t = g.getStructureManager().get(new ResourceLocation(id)).orElseThrow(() -> new IllegalStateException("file not found"));
        Vec3i size = t.getSize();
        int[] at = j.pack.reserve(size.getX(), size.getZ());
        int x = j.ox + at[0];
        int z = j.oz + at[1];
        BlockPos origin = new BlockPos(x, G, z);
        t.placeInWorld(g, origin, origin, new StructurePlaceSettings().setIgnoreEntities(true), g.getRandom(), 2);
        Labels.floating(g, x + size.getX() / 2.0, G + 3, z + size.getZ() + 3, id, "Vorlage  ·  " + size(size), 3f);
    }

    private static void structure(ServerLevel g, Job j, String id) {
        Registry<Structure> reg = g.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure s = reg.get(new ResourceLocation(id));
        if (s == null) {
            throw new IllegalStateException("structure not registered");
        }
        ChunkGenerator gen = g.getChunkSource().getGenerator();
        RandomState rs = g.getChunkSource().randomState();
        int tx = j.ox + j.pack.cx;
        int tz = j.oz + j.pack.rowZ;
        int sx = (tx + 96) >> 4;
        int sz = (tz + 96) >> 4;
        StructureStart start = null;
        boolean wrapped = false;
        for (int attempt = 0; attempt < 6; attempt++) {
            StructureStart st = s.generate(g.registryAccess(), gen, gen.getBiomeSource(), rs, g.getStructureManager(), g.getSeed(), new ChunkPos(sx, sz), 0, g, h -> true);
            if (!st.isValid()) {
                throw new IllegalStateException("no valid start here");
            }
            start = st;
            BoundingBox bb = st.getBoundingBox();
            if (!wrapped) { // a row that is too full: a new one, then measure again
                int before = j.pack.rowZ;
                j.pack.fit(bb.getXSpan());
                wrapped = true;
                if (j.pack.rowZ != before) {
                    tx = j.ox + j.pack.cx;
                    tz = j.oz + j.pack.rowZ;
                    sx = (tx + 96) >> 4;
                    sz = (tz + 96) >> 4;
                    continue;
                }
            }
            int dx = tx - bb.minX();
            int dz = tz - bb.minZ();
            boolean okX = dx <= 0 && dx > -48;
            boolean okZ = dz <= 0 && dz > -48;
            if (okX && okZ) {
                break;
            }
            sx += dx > 0 ? Math.floorDiv(dx + 15, 16) : dx <= -48 ? Math.floorDiv(dx, 16) : 0;
            sz += dz > 0 ? Math.floorDiv(dz + 15, 16) : dz <= -48 ? Math.floorDiv(dz, 16) : 0;
        }
        BoundingBox b = start.getBoundingBox();
        ChunkPos c0 = new ChunkPos(SectionPos.blockToSectionCoord(b.minX()), SectionPos.blockToSectionCoord(b.minZ()));
        ChunkPos c1 = new ChunkPos(SectionPos.blockToSectionCoord(b.maxX()), SectionPos.blockToSectionCoord(b.maxZ()));
        StructureStart placed = start;
        ChunkPos.rangeClosed(c0, c1).forEach(cp -> placed.placeInChunk(g, g.structureManager(), gen, g.getRandom(),
                new BoundingBox(cp.getMinBlockX(), g.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), g.getMaxBuildHeight(), cp.getMaxBlockZ()), cp));
        j.pack.used(b.maxX() - j.ox, b.maxZ() - j.oz);
        Labels.floating(g, (b.minX() + b.maxX()) / 2.0, G + 3, b.maxZ() + 4, id, "Struktur  ·  " + b.getXSpan() + " × " + b.getZSpan() + " × " + b.getYSpan() + "  ·  " + start.getPieces().size() + " Teile", 4f);
    }
}
