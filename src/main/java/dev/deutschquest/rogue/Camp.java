package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The base camp: a flat dimension of its own with a prebuilt core that grows with each tier, a core of which the player may change everything but the wall, the stations and the hall's own blocks, and free building land around it.
 * The buildings are taken from other mods' structure files where those are installed (they look far better than anything built here); the stations are ordinary
 * blocks of those buildings (lectern, smithing table, ...) found again by position. Without the other mods a plain hut stands in.
 */
public final class Camp {
    /** Which layout is built. A new number makes the camp rebuild itself once, on the next start. */
    public static final int VERSION = 11;
    public static final int CORE = 34;
    public static final int GROUND = 64;
    public static final BlockPos ORIGIN = new BlockPos(0, GROUND, 0);
    public static final BlockPos SPAWN = new BlockPos(0, GROUND + 1, 7);
    /** The highest camp tier. */
    public static final int MAX_TIER = 5;

    /** The lectern of the Einsatzzentrale: research (dossiers, enchantments). */
    public static final String RESEARCH = "forschung";
    /** The smithing table in the equipment room of the storage hall: what goes on the expedition. */
    public static final String ARMORY = "ruestkammer";
    /** The cartography table of the Einsatzzentrale: the jobs. */
    public static final String BOARD = "einsatztafel";
    /** The camp fire in the middle of the plaza: the camp is expanded here. */
    public static final String UPGRADE = "ausbau";
    public static final String HALL = "lagerhalle";
    /** The kennel (tier 3): the wolves that come along on expeditions. */
    public static final String KENNEL = "zwinger";

    private Camp() {}

    /** The lowest camp tier at which a station works. */
    public static int minTier(String station) {
        return switch (station) {
            case KENNEL -> 3;
            default -> 1;
        };
    }

    /** Buildable land: the radius around the origin up to which players may build. */
    public static int plotRadius(int tier) {
        return 40 + 16 * tier;
    }

    /** The camp has no border (only expeditions do): the vanilla maximum, so nothing fences the plots in. Set at every start and after every upgrade. */
    public static void openBorder(ServerLevel camp) {
        Dims.border(camp, 0, 0, 59_999_968);
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(Dims.CAMP);
    }

    /** Sets the camp up on every start: the border and, if needed, the buildings. The dimension itself comes from the data pack. */
    public static void ensure(MinecraftServer server) {
        ServerLevel camp = level(server);
        if (camp == null) {
            DeutschQuest.LOGGER.error("[rogue] the camp dimension is missing: is the mod's data pack loaded?");
            return;
        }
        RogueData d = RogueData.get(server);
        openBorder(camp);
        if (!d.built || d.builtTier < d.tier || d.campVersion != VERSION) {
            build(camp, d);
        }
        Shop.keep(server);
    }

    /** What a new player finds: the first nine pieces are already in the armory (ready for a first expedition), the rest is in the stash. */
    public static void starterKit(RogueData.Rec r) {
        net.minecraft.world.item.Item[] kit = {net.minecraft.world.item.Items.STONE_SWORD, net.minecraft.world.item.Items.STONE_PICKAXE, net.minecraft.world.item.Items.BOW,
                net.minecraft.world.item.Items.LEATHER_HELMET, net.minecraft.world.item.Items.LEATHER_CHESTPLATE, net.minecraft.world.item.Items.LEATHER_LEGGINGS};
        net.minecraft.world.item.ItemStack[] more = {new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 16), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 12),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH, 16)};
        net.minecraft.world.SimpleContainer box = new net.minecraft.world.SimpleContainer(9);
        for (net.minecraft.world.item.Item i : kit) {
            box.addItem(new net.minecraft.world.item.ItemStack(i));
        }
        for (net.minecraft.world.item.ItemStack s : more) {
            box.addItem(s);
        }
        r.loadout = Loadout.toList(box, 9);
        net.minecraft.world.SimpleContainer rest = new net.minecraft.world.SimpleContainer(27);
        rest.addItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_BOOTS));
        r.stash = Loadout.toList(rest, 27);
    }

    /** The first-arrival menu. */
    public static void welcome(ServerPlayer p) {
        dev.deutschquest.Panel pn = dev.deutschquest.Panel.of(Component.literal("Willkommen im Lager"))
                .sub(Component.literal("Von hier aus brichst du auf, und hierher kehrst du zurück").withStyle(net.minecraft.ChatFormatting.AQUA))
                .text(Component.literal("Jedes Haus trägt über der Tür seinen Namen und sagt, was du dort tust. Im Lager bist du immer satt und unverletzt.").withStyle(net.minecraft.ChatFormatting.GRAY))
                .text(Component.literal("Einsatzzentrale (großes Haus im Norden): Am Kartentisch wählst du einen Auftrag, am Lesepult daneben forschst du. Du kehrst über den Rückholstein zurück, erst dort ist die Beute sicher.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Lagerhalle (das große Steinhaus im Südosten): Unten stehen Fässer und ein Terminal, alles, was du findest, liegt hier sicher; am Lesepult kaufst du bessere Fässer. Im ersten Stock legst du am Schmiedetisch die Ausrüstung bereit, die mit auf Expedition geht.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Händler (ab Lagerstufe 2, auf dem Marktplatz im Osten): Er kauft, was du nicht brauchst, und verkauft Vorräte. Münzen kaufen auch Lagerupgrades.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Lagerfeuer (Mitte des Platzes): Hier baust du das Lager aus. Das Menü sagt dir vorher, was jede Stufe bringt. Mit jeder Stufe wird auch die Mauer sichtbar stärker.").withStyle(net.minecraft.ChatFormatting.GOLD))
                .button("Los geht's", 1).build();
        dev.deutschquest.Net.panel(p, pn, i -> { });
    }

    // ------------------------------------------------------------------ small building helpers

    static void set(ServerLevel l, int x, int y, int z, Block b) {
        l.setBlock(new BlockPos(x, y, z), b.defaultBlockState(), 2);
    }

    static void set(ServerLevel l, int x, int y, int z, BlockState b) {
        l.setBlock(new BlockPos(x, y, z), b, 2);
    }

    static void fill(ServerLevel l, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(l, x, y, z, b);
                }
            }
        }
    }

    /**
     * What a station is made of in a building: the {@code skip}+1-th block of that kind in the building (near the ground floor) is the station. If {@code replace}
     * is set, that block is turned into it (the Einsatzzentrale has two lecterns side by side; one of them becomes the cartography table, so that each does its own thing).
     */
    private record Rule(String station, Predicate<BlockState> match, int skip, Block replace, Block fallback, BlockPos local, Direction looks) {
        static Rule of(String station, Block b) {
            return new Rule(station, s -> s.is(b), 0, null, b, null, null);
        }

        static Rule swap(String station, Block from, int skip, Block to) {
            return new Rule(station, s -> s.is(from), skip, to, to, null, null);
        }

        /** For a building that has no such block of its own: the station block is set at this position of the template (turned with the building), looking {@code looks} (template directions). */
        static Rule put(String station, Block b, int x, int y, int z, Direction looks) {
            return new Rule(station, null, 0, b, b, new BlockPos(x, y, z), looks);
        }
    }

    /**
     * A building of the camp: which file, where, which way it looks, what its sign says, what one does there ({@code hint}), whether the shopkeeper stands in it
     * and which blocks are its stations.
     */
    private record Spec(String template, Direction localFront, int cx, int cz, Direction front, String[] label, String hint, boolean shop, Rule[] rules) {}

    private static Spec spec(String template, Direction localFront, int cx, int cz, Direction front, String[] label, String hint, boolean shop, Rule... rules) {
        return new Spec(template, localFront, cx, cz, front, label, hint, shop, rules);
    }

    private static final String AB = "adorabuild_structures:";

    /** The buildings, in a class of their own so that Camp itself loads without the blocks of the game (unit tests). The camp starts with these two and the storage hall. */
    private static final class Plan {
        /** The Einsatzzentrale: research and the jobs in one house (a lectern for the one, a cartography table for the other). */
        private static final Spec CENTER = spec(AB + "acacia_house_medium_3", Direction.EAST, 0, -22, Direction.SOUTH, new String[] {"Einsatzzentrale", "", "Aufträge und", "Forschung"},
                "Kartentisch: Aufträge  ·  Lesepult: Forschung", false,
                Rule.put(RESEARCH, Blocks.LECTERN, 4, 2, 3, Direction.SOUTH), Rule.put(BOARD, Blocks.CARTOGRAPHY_TABLE, 8, 2, 3, Direction.SOUTH));

        private static final List<Spec> TIER1 = List.of(CENTER);
    }

    // ------------------------------------------------------------------ building

    public static void build(ServerLevel l, RogueData d) {
        if (d.campVersion != VERSION) {
            renew(l, d);
        }
        DeutschQuest.LOGGER.info("[rogue] building camp up to tier {}", d.tier);
        int from = d.built ? d.builtTier + 1 : 1;
        for (int t = from; t <= d.tier; t++) {
            buildTier(l, d, t);
        }
        d.built = true;
        d.builtTier = d.tier;
        d.setDirty();
        Facilities.restore(l, d); // the workshops the player owns stand again after a rebuild
        // everything stands: fences, panes and stairs look at their neighbours (blocks set one by one do not), then the old hall's goods go back in and the captions appear
        // (a wall piece's post depends on its neighbours' shapes, so a pass can leave a piece that a later one corrects: go on until nothing changes)
        BoundingBox all = new BoundingBox(-CORE - 3, GROUND + 1, -CORE - 3, CORE + 3, GROUND + 18, CORE + 3);
        int n = 0;
        for (int pass = 0; pass < 4; pass++) {
            int k = Skin.shapes(l, all);
            n += k;
            if (k == 0) {
                break;
            }
        }
        DeutschQuest.LOGGER.info("[rogue] {} fences, panes, walls and stairs given their shape", n);
        sweepDrops(l);
        dropSweeps = 20;
        Stash.flush(l.getServer(), d, null);
        Labels.keep(l.getServer());
    }

    /**
     * What lies on the ground in the camp's core after a build is removed: a lantern knocked off by the rebuild, the book of a lectern that was replaced, the loot of
     * the animals that stood on the land when the buildings went up. Nothing a player dropped (those items carry their thrower) and nothing outside the core.
     */
    static int sweepDrops(ServerLevel l) {
        net.minecraft.world.phys.AABB core = new net.minecraft.world.phys.AABB(-CORE - 4, GROUND - 1, -CORE - 4, CORE + 5, GROUND + 40, CORE + 5);
        int n = 0;
        for (net.minecraft.world.entity.item.ItemEntity it : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, core)) {
            if (!it.saveWithoutId(new net.minecraft.nbt.CompoundTag()).contains("Thrower")) {
                it.discard();
                n++;
            }
        }
        for (net.minecraft.world.entity.decoration.Painting old : l.getEntitiesOfClass(net.minecraft.world.entity.decoration.Painting.class, core)) {
            old.discard(); // the pictures that 7.2.0 hung up (entities load a little after their chunk, so the follow-up sweeps catch them too)
            n++;
        }
        if (n > 0) {
            DeutschQuest.LOGGER.info("[rogue] {} stray items and paintings removed from the camp's core", n);
        }
        return n;
    }

    /** Seconds in which the camp is still swept once a second after a build (some blocks drop their items a little later, when a scheduled update runs). */
    private static int dropSweeps;

    /** Called once a second: the follow-up sweeps after a build. */
    public static void dropTick(MinecraftServer server) {
        if (dropSweeps > 0) {
            dropSweeps--;
            ServerLevel camp = level(server);
            if (camp != null) {
                sweepDrops(camp);
            }
        }
    }

    /** Passes (a pass is five seconds with someone in the camp) in which creatures that wandered in before spawns were blocked there are removed; entities load a little after their chunk. */
    private static int sweepPasses = 12;

    /** A creature that lives in the camp by itself: not named, tamed, leashed, riding or trading, not persistent, and not the shopkeeper. */
    static boolean sweepable(net.minecraft.world.entity.Mob m) {
        return !m.getTags().contains(Shop.TAG) && !m.hasCustomName() && !m.isPersistenceRequired() && !m.isLeashed() && !m.isPassenger() && !m.isVehicle()
                && !(m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame());
    }

    /** True while the one-time clean-up of the camp after a new layout is running (creatures read from the saved chunks are removed then too). */
    public static boolean sweeping(MinecraftServer server) {
        return RogueData.get(server).sweepVersion != VERSION;
    }

    /** Removes what lives in the camp by itself, once after a new layout. Called now and then while someone is there. */
    public static void sweep(MinecraftServer server) {
        RogueData d = RogueData.get(server);
        ServerLevel camp = level(server);
        if (d.sweepVersion == VERSION || camp == null || camp.players().isEmpty()) {
            return;
        }
        if (sweepPasses-- <= 0) {
            d.sweepVersion = VERSION;
            d.setDirty();
            return;
        }
        int n = 0;
        for (net.minecraft.world.entity.Entity e : iterable(camp)) {
            if (e instanceof net.minecraft.world.entity.Mob m && sweepable(m)) {
                m.discard();
                n++;
            }
        }
        if (n > 0) {
            DeutschQuest.LOGGER.info("[rogue] {} creatures that had wandered into the camp were removed", n);
        }
    }

    private static List<net.minecraft.world.entity.Entity> iterable(ServerLevel camp) {
        List<net.minecraft.world.entity.Entity> all = new ArrayList<>();
        camp.getAllEntities().forEach(all::add);
        return all;
    }

    private static void loadChunks(ServerLevel l) {
        int c = (CORE + 12) >> 4;
        for (int cx = -c; cx <= c; cx++) {
            for (int cz = -c; cz <= c; cz++) {
                l.getChunk(cx, cz);
            }
        }
    }

    /** The layout changed: the old core is cleared (grass again) and every tier is built afresh. */
    private static void renew(ServerLevel l, RogueData d) {
        DeutschQuest.LOGGER.info("[rogue] the camp layout is new (version {} to {}): clearing the core and rebuilding", d.campVersion, VERSION);
        loadChunks(l);
        Stash.rescue(l, d); // what lies in the old hall's barrels is kept and goes into the new ones
        Labels.reset(d);
        int r = CORE + 3;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                clearColumn(l, x, z);
            }
        }
        // the old test hut stood east of the old fence
        for (int x = r + 1; x <= 42; x++) {
            for (int z = -7; z <= 7; z++) {
                clearColumn(l, x, z);
            }
        }
        d.stations.clear();
        d.hallBarrels.clear();
        d.hallConnector = null;
        d.hallTerminal = null;
        d.hallInterior = null;
        d.shopNpc = null;
        d.built = false;
        d.builtTier = 0;
        d.campVersion = VERSION;
        d.setDirty();
    }

    /** Everything above the ground in one column goes, from the top down: a lantern or torch on a post has to go before its post, or it drops as an item. */
    private static void clearColumn(ServerLevel l, int x, int z) {
        for (int y = GROUND + 40; y >= GROUND + 1; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!l.getBlockState(p).isAir()) {
                l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        BlockPos g = new BlockPos(x, GROUND, z);
        if (!l.getBlockState(g).is(Blocks.GRASS_BLOCK)) {
            l.setBlock(g, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
    }

    /** The boxes of everything built so far this pass, so paths and decoration keep clear of them. */
    static final List<BoundingBox> BUILT = new ArrayList<>();

    private static void buildTier(ServerLevel l, RogueData d, int tier) {
        loadChunks(l);
        plaza(l, d, tier); // the plaza is laid again at every tier, a little finer each time
        if (tier == 1) {
            BUILT.clear();
            for (Spec s : Plan.TIER1) {
                building(l, d, s);
            }
            BoundingBox hall = Hall.build(l, d);
            BUILT.add(hall);
            lanternsAndFlowers(l, d);
        }
        if (tier == 2) { // the Händler moves into the market
            BoundingBox market = Market.build(l, d);
            BUILT.add(market);
            Shop.place(l, d);
        }
        if (tier == 3 && !Hall.kennel(l, d)) {
            kennel(l, d);
        }
        Hall.tierUp(l, d, tier);
        if (tier == MAX_TIER && d.tier >= MAX_TIER) { // the fire's caption now says that there is nothing more to build
            Labels.remove(d, "station:" + UPGRADE);
            stationLabel(d, UPGRADE);
        }
        repave(l, tier); // and so are the paths
        palisade(l, tier); // the wall is built again at every tier, a little stronger each time
        d.setDirty();
    }

    /** Places one building (or its fallback hut), registers its stations, puts a sign at its front and a path from there to the plaza. */
    private static void building(ServerLevel l, RogueData d, Spec s) {
        Prefab.Placed p = Prefab.place(l, s.template(), s.cx(), s.cz(), s.front(), s.localFront());
        List<BlockPos> found = new ArrayList<>();
        boolean ok = p != null;
        if (ok) {
            for (Rule r : s.rules()) {
                if (r.local() != null) {
                    found.add(p.world(r.local()));
                    continue;
                }
                List<BlockPos> at = p.find(l, r.match(), 6, r.skip() + 1);
                if (at.size() <= r.skip()) {
                    ok = false;
                    break;
                }
                found.add(at.get(r.skip()));
            }
            if (!ok) {
                DeutschQuest.LOGGER.warn("[rogue] {} has no block for every station: a plain hut is built instead", s.template());
            }
        }
        BoundingBox box;
        if (ok) {
            for (int i = 0; i < s.rules().length; i++) {
                Rule r = s.rules()[i];
                if (r.local() != null) {
                    BlockState st = r.replace().defaultBlockState();
                    if (r.looks() != null) {
                        st = Hall.with(st, "facing", p.settings().getRotation().rotate(r.looks()));
                    }
                    l.setBlock(found.get(i), st, 3);
                } else if (r.replace() != null) {
                    if (l.getBlockEntity(found.get(i)) instanceof net.minecraft.world.level.block.entity.LecternBlockEntity lectern) {
                        lectern.clearContent(); // a lectern that is replaced would throw its book on the ground
                    }
                    l.setBlock(found.get(i), r.replace().defaultBlockState(), 3);
                }
                register(d, r.station(), found.get(i));
            }
            box = p.box();
            if (s.shop()) {
                Shop.setNpc(d, p, l);
            }
        } else {
            box = hut(l, d, s);
        }
        BUILT.add(box);
        Direction f = s.front();
        BlockPos at = outside(box, f, 2);
        // the name above the door says what the house is for, the line below it what to do there
        Labels.add(d, "house:" + s.template() + "@" + s.cx() + "," + s.cz(), at, 3.3, s.label()[0], s.hint(), 1.25f);
        for (Rule r : s.rules()) {
            stationLabel(d, r.station());
        }
    }

    /** What the station blocks are called in the camp (also the title of the small caption above the block). */
    static String stationName(String station) {
        return switch (station) {
            case RESEARCH -> "Forschung";
            case BOARD -> "Einsatztafel";
            case ARMORY -> "Ausrüstung";
            case UPGRADE -> "Lagerfeuer";
            case HALL -> "Lagerbuch";
            case KENNEL -> "Zwinger";
            case Facilities.SMITHY -> "Schmiede";
            case Facilities.LAB -> "Alchemielabor";
            case Facilities.LIBRARY -> "Bibliothek";
            case Facilities.DIMENSION -> "Dimensionsstation";
            case Facilities.INSTITUTE -> "Forschungsinstitut";
            case Facilities.HOUSING -> "Wohnraum";
            default -> station;
        };
    }

    static String stationHint(String station) {
        return switch (station) {
            case RESEARCH -> "Rechtsklick: Verzauberungen erforschen";
            case BOARD -> "Rechtsklick: Aufträge";
            case ARMORY -> "Rechtsklick: was mit auf Expedition geht";
            case UPGRADE -> "Rechtsklick: Lager ausbauen";
            case HALL -> "Rechtsklick: Fässer aufrüsten";
            case KENNEL -> "Rechtsklick: Wölfe für Expeditionen";
            case Facilities.SMITHY -> "Rechtsklick: Ausrüstung reparieren";
            case Facilities.LAB -> "Rechtsklick: Tränke kaufen";
            case Facilities.LIBRARY -> "Rechtsklick: Verzauberungen erforschen";
            case Facilities.DIMENSION -> "Rechtsklick: Kammern und Zugänge";
            case Facilities.INSTITUTE -> "Rechtsklick: Vermessungsdossier";
            case Facilities.HOUSING -> "Rechtsklick: Wölfe für Expeditionen";
            default -> "Rechtsklick";
        };
    }

    /** A small caption right above the station block (the block must already be registered). Stations that stand side by side get different heights, so that their captions do not overlap. */
    static void stationLabel(RogueData d, String station) {
        BlockPos pos = d.stations.get(station);
        if (pos != null) {
            double dy = station.equals(UPGRADE) ? 1.7 : station.equals(BOARD) ? 2.15 : 1.35;
            String hint = station.equals(UPGRADE) && d.tier >= MAX_TIER ? "Voll ausgebaut: Stufe " + MAX_TIER + " von " + MAX_TIER : stationHint(station);
            Labels.add(d, "station:" + station, pos, dy, stationName(station), hint, station.equals(UPGRADE) ? 1.2f : 0.75f);
        }
    }

    private static void register(RogueData d, String station, BlockPos at) {
        d.stations.put(station, at);
    }

    /** The block in front of a box's front side (standing height), {@code out} blocks away from the edge. */
    private static BlockPos outside(BoundingBox box, Direction front, int out) {
        int cx = (box.minX() + box.maxX()) / 2;
        int cz = (box.minZ() + box.maxZ()) / 2;
        return switch (front) {
            case SOUTH -> new BlockPos(cx, GROUND + 1, box.maxZ() + out);
            case NORTH -> new BlockPos(cx, GROUND + 1, box.minZ() - out);
            case EAST -> new BlockPos(box.maxX() + out, GROUND + 1, cz);
            default -> new BlockPos(box.minX() - out, GROUND + 1, cz);
        };
    }

    /** A workshop of the camp: a plain hut with its station block inside and a caption over the door (built when its resident has moved in; see {@link Facilities}). */
    static void workshop(ServerLevel l, RogueData d, String station, int cx, int cz, Direction front, Block block, String[] label, String hint) {
        loadChunks(l);
        Spec s = spec("workshop:" + station, front, cx, cz, front, label, hint, false, Rule.of(station, block));
        BoundingBox box = hut(l, d, s);
        BUILT.add(box);
        Labels.remove(d, "house:workshop:" + station);
        Labels.add(d, "house:workshop:" + station, outside(box, front, 2), 3.3, label[0], hint, 1.25f);
        stationLabel(d, station);
        pathTo(l, box, front, d.tier);
    }

    /** A plain hut for when the other mods' buildings are missing: 7 by 5 blocks, the door at the front, its stations inside. */
    private static BoundingBox hut(ServerLevel l, RogueData d, Spec s) {
        int fx = s.front().getStepX();
        int fz = s.front().getStepZ();
        // local axes: u runs along the front (right), v runs outward
        int ux = -fz;
        int uz = fx;
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int u = -3; u <= 3; u++) {
            for (int v = -3; v <= 3; v++) {
                int x = s.cx() + u * ux + v * fx;
                int z = s.cz() + u * uz + v * fz;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
                boolean wall = Math.abs(u) == 3 || Math.abs(v) == 3;
                set(l, x, GROUND, z, Blocks.SPRUCE_PLANKS);
                for (int y = GROUND + 1; y <= GROUND + 3; y++) {
                    boolean door = v == 3 && Math.abs(u) <= 0 && y <= GROUND + 2;
                    set(l, x, y, z, wall && !door ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                set(l, x, GROUND + 4, z, Blocks.SPRUCE_SLAB);
            }
        }
        int i = 0;
        for (Rule r : s.rules()) {
            int u = i - (s.rules().length - 1) / 2;
            BlockPos p = new BlockPos(s.cx() + u * ux - fx, GROUND + 1, s.cz() + u * uz - fz);
            l.setBlock(p, r.fallback().defaultBlockState(), 2);
            register(d, r.station(), p);
            i++;
        }
        set(l, s.cx() - fx * 2 + 2 * ux, GROUND + 3, s.cz() - fz * 2 + 2 * uz, Blocks.LANTERN);
        if (s.shop()) {
            d.shopNpc = new BlockPos(s.cx(), GROUND + 1, s.cz());
            d.shopYaw = s.front().toYRot();
        }
        return new BoundingBox(minX, GROUND, minZ, maxX, GROUND + 4, maxZ);
    }

    // ------------------------------------------------------------------ ground, paths, plaza, fence

    private static boolean inBuilt(int x, int z) {
        for (BoundingBox b : BUILT) {
            if (x >= b.minX() - 1 && x <= b.maxX() + 1 && z >= b.minZ() - 1 && z <= b.maxZ() + 1) {
                return true;
            }
        }
        return false;
    }

    /** A worn path of earth and gravel, three wide, from the front of a building straight to the plaza. */
    static void pathTo(ServerLevel l, BoundingBox box, Direction front, int tier) {
        BlockPos from = outside(box, front, 1);
        int x0 = from.getX();
        int z0 = from.getZ();
        int steps = Math.max(Math.abs(x0), Math.abs(z0)) * 2;
        Random rnd = new Random(x0 * 31L + z0);
        int w = tier >= 3 ? 1 : 0; // a trodden line at first, a broad road later
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.round(x0 * (1 - t));
            int z = (int) Math.round(z0 * (1 - t));
            if (x * x + z * z <= 64) { // up to the plaza itself
                break;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int px = x + dx;
                    int pz = z + dz;
                    boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    if (edge && (w == 0 || (tier == 2 && rnd.nextInt(3) != 0) || (Math.abs(dx) == 1 && Math.abs(dz) == 1 && rnd.nextInt(3) != 0))) {
                        continue;
                    }
                    if (px * px + pz * pz <= 83 || (inBuilt(px, pz) && !(Math.abs(px - x0) <= 1 && Math.abs(pz - z0) <= 1))) {
                        continue; // the plaza and the buildings are left as they are
                    }
                    BlockPos g = new BlockPos(px, GROUND, pz);
                    BlockState cur = l.getBlockState(g);
                    if (!Stuff.ALL.contains(cur.getBlock())) {
                        continue;
                    }
                    l.setBlock(g, pathBlock(tier, rnd.nextInt(10)).defaultBlockState(), 2 | 16);
                    BlockPos up = g.above();
                    if (!l.getBlockState(up).isAir() && l.getBlockState(up).getCollisionShape(l, up).isEmpty()) {
                        l.setBlock(up, Blocks.AIR.defaultBlockState(), 2 | 16); // a flower or tall grass on the road goes
                    } else if (!l.getBlockState(up).isAir() && cur.is(Blocks.GRASS_BLOCK)) {
                        l.setBlock(g, Blocks.DIRT.defaultBlockState(), 2 | 16);
                    }
                }
            }
        }
    }

    /** What a path may replace: earth and the stuff of the paths of every tier. */
    private static final class Stuff {
        static final java.util.Set<Block> ALL = java.util.Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.DIRT);
    }

    /** The stuff of the paths: trodden earth at tier 1, then gravel, cobblestone, stone bricks and finally polished stone. {@code roll} is 0..9. */
    private static Block pathBlock(int tier, int roll) {
        return switch (Math.min(tier, 5)) {
            case 1 -> roll < 5 ? Blocks.DIRT_PATH : roll < 8 ? Blocks.COARSE_DIRT : Blocks.GRAVEL;
            case 2 -> roll < 4 ? Blocks.DIRT_PATH : roll < 8 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
            case 3 -> roll < 4 ? Blocks.GRAVEL : roll < 7 ? Blocks.COBBLESTONE : Blocks.DIRT_PATH;
            case 4 -> roll < 4 ? Blocks.COBBLESTONE : roll < 8 ? Blocks.STONE_BRICKS : roll < 9 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRAVEL;
            default -> roll < 6 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
        };
    }

    /** Lays the paths of the buildings again in the style of this tier (the buildings' boxes are worked out from where they stand). */
    private static void repave(ServerLevel l, int tier) {
        java.util.List<Object[]> ways = new ArrayList<>();
        Spec c = Plan.CENTER;
        Prefab.Placed cp = Prefab.at(l, c.template(), c.cx(), c.cz(), c.front(), c.localFront());
        ways.add(new Object[] {cp != null ? cp.box() : new BoundingBox(c.cx() - 3, GROUND, c.cz() - 3, c.cx() + 3, GROUND + 4, c.cz() + 3), c.front()});
        Prefab.Placed hp = Prefab.at(l, Hall.PRISON, Hall.PRISON_X, Hall.PRISON_Z, Direction.WEST, Direction.EAST);
        ways.add(new Object[] {hp != null ? hp.box() : new BoundingBox(Hall.X0 - 1, GROUND, Hall.Z0 - 1, Hall.X1 + 1, GROUND + 14, Hall.ANNEX_Z1 + 2), Direction.WEST});
        if (tier >= 2) {
            ways.add(new Object[] {Market.box(), Direction.WEST});
        }
        for (Object[] w : ways) {
            if (!BUILT.contains((BoundingBox) w[0])) {
                BUILT.add((BoundingBox) w[0]);
            }
        }
        for (Object[] w : ways) {
            pathTo(l, (BoundingBox) w[0], (Direction) w[1], tier);
        }
    }

    /** The plaza with the camp fire (where the camp is expanded): a round floor of mixed stone, benches around the fire, lamp posts on its rim. */
    private static void plaza(ServerLevel l, RogueData d, int tier) {
        Random rnd = new Random(7);
        int r = 9;
        Block rim = switch (Math.min(tier, 5)) {
            case 1 -> Blocks.COARSE_DIRT;
            case 2 -> Blocks.COBBLESTONE;
            case 5 -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            default -> Blocks.STONE_BRICKS;
        };
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int dd = x * x + z * z;
                if (dd > r * r + 2) {
                    continue;
                }
                int roll = rnd.nextInt(10);
                Block b;
                if (dd >= (r - 1) * (r - 1)) {
                    b = rim;
                } else {
                    b = switch (Math.min(tier, 5)) { // trodden earth, gravel, cobblestone, a mix of stones, a tiled floor
                        case 1 -> roll < 4 ? Blocks.DIRT_PATH : roll < 7 ? Blocks.COARSE_DIRT : Blocks.GRAVEL;
                        case 2 -> roll < 5 ? Blocks.GRAVEL : roll < 8 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT;
                        case 3 -> roll < 4 ? Blocks.COBBLESTONE : roll < 6 ? Blocks.STONE_BRICKS : roll < 8 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE;
                        case 4 -> roll < 5 ? Blocks.STONE_BRICKS : roll < 8 ? Blocks.ANDESITE : Blocks.POLISHED_ANDESITE;
                        default -> (x + z) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
                    };
                }
                set(l, x, GROUND, z, b);
            }
        }
        // a ring around the fire: a pit of cobblestone at first, polished stone later
        Block ring = tier <= 1 ? Blocks.COBBLESTONE : tier == 2 ? Blocks.STONE_BRICKS : tier >= 5 ? Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_ANDESITE;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x * x + z * z <= 5) {
                    set(l, x, GROUND, z, ring);
                }
            }
        }
        // posts around the plaza: a torch on a bare post, later a lantern
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * (r + 1));
            int z = (int) Math.round(Math.sin(a) * (r + 1));
            fill(l, x, GROUND + 1, z, x, GROUND + 3, z, Blocks.SPRUCE_FENCE);
            set(l, x, GROUND + 4, z, tier <= 1 ? Blocks.TORCH : tier >= 5 ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
        }
        if (tier > 1) {
            return; // the fire, its seats and its caption stand from the start
        }
        set(l, 0, GROUND + 1, 0, Blocks.CAMPFIRE);
        d.stations.put(UPGRADE, new BlockPos(0, GROUND + 1, 0)); // the camp is expanded at the fire
        stationLabel(d, UPGRADE);
        set(l, -3, GROUND + 1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(l, 3, GROUND + 1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        set(l, 0, GROUND + 1, -3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        set(l, 0, GROUND + 1, 3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
    }

    /**
     * The wall at the edge of the core, built again at every tier and a little stronger each time, so that the growth of the camp can be seen from its edge:
     * 1 a spruce fence with lit log posts, 2 a cobblestone footing under it and taller posts, 3 stone bricks under a fence with corner towers, 4 a full stone wall
     * with battlements, 5 the same in dark stone, higher, with taller towers. Gates in the south, east and west (north is closed).
     */
    static void palisade(ServerLevel l, int tier) {
        for (int i = -CORE; i <= CORE; i++) {
            for (int[] p : new int[][] {{i, -CORE}, {i, CORE}, {-CORE, i}, {CORE, i}}) {
                boolean gate = Math.abs(i) <= 1 && !(p[0] == i && p[1] == -CORE);
                boolean post = i % 8 == 0 && !gate;
                column(l, p[0], p[1], tier, i, gate, post);
            }
        }
        // gate posts: a little taller and finer with each tier, joined by a lintel from tier 4 on
        int gh = 4 + Math.min(tier, 5) / 2;
        for (int[] g : new int[][] {{-2, CORE}, {2, CORE}, {CORE, -2}, {CORE, 2}, {-CORE, -2}, {-CORE, 2}}) {
            clear(l, g[0], g[1], GROUND + 1, GROUND + 14);
            fill(l, g[0], GROUND + 1, g[1], g[0], GROUND + gh, g[1], tier >= 4 ? pillar(tier) : Blocks.STRIPPED_SPRUCE_LOG);
            set(l, g[0], GROUND + gh + 1, g[1], tier >= 5 ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
        }
        if (tier >= 4) {
            for (int j = -2; j <= 2; j++) {
                set(l, j, GROUND + gh, CORE, tier >= 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS);
                set(l, CORE, GROUND + gh, j, tier >= 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS);
                set(l, -CORE, GROUND + gh, j, tier >= 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS);
            }
            for (int j = -1; j <= 1; j++) { // the gap stays open below the lintel
                for (int y = GROUND + 1; y < GROUND + gh; y++) {
                    set(l, j, y, CORE, Blocks.AIR);
                    set(l, CORE, y, j, Blocks.AIR);
                    set(l, -CORE, y, j, Blocks.AIR);
                }
            }
        }
        if (tier >= 3) {
            for (int sx : new int[] {-1, 1}) {
                for (int sz : new int[] {-1, 1}) {
                    tower(l, sx * CORE, sz * CORE, sx, sz, tier);
                }
            }
        }
    }

    /** The block of a post (a pillar of the wall) at this tier. */
    private static Block pillar(int tier) {
        return tier >= 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : tier >= 4 ? Blocks.CHISELED_STONE_BRICKS : tier >= 3 ? Blocks.STONE_BRICKS : Blocks.SPRUCE_LOG;
    }

    /** Clears from the top down (see {@link #clearColumn}): the lanterns of the old wall must not fall when a tier rebuilds it. */
    static void clear(ServerLevel l, int x, int z, int y1, int y2) {
        for (int y = y2; y >= y1; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!l.getBlockState(p).isAir()) {
                l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    /** One place of the wall: what stands there at this tier (everything above the ground is cleared first, so the tier before leaves nothing behind). */
    private static void column(ServerLevel l, int x, int z, int tier, int i, boolean gate, boolean post) {
        clear(l, x, z, GROUND + 1, GROUND + 14);
        if (gate) {
            return;
        }
        int y = GROUND;
        switch (tier) {
            case 1 -> {
                if (post) {
                    fill(l, x, y + 1, z, x, y + 3, z, Blocks.SPRUCE_LOG);
                    set(l, x, y + 4, z, Blocks.LANTERN);
                } else {
                    set(l, x, y + 1, z, Blocks.SPRUCE_FENCE);
                }
            }
            case 2 -> {
                if (post) {
                    fill(l, x, y + 1, z, x, y + 4, z, Blocks.SPRUCE_LOG);
                    set(l, x, y + 5, z, Blocks.LANTERN);
                } else {
                    set(l, x, y + 1, z, Blocks.COBBLESTONE_WALL);
                    set(l, x, y + 2, z, Blocks.SPRUCE_FENCE);
                }
            }
            case 3 -> {
                if (post) {
                    fill(l, x, y + 1, z, x, y + 5, z, Blocks.STONE_BRICKS);
                    set(l, x, y + 6, z, Blocks.LANTERN);
                } else {
                    set(l, x, y + 1, z, Blocks.STONE_BRICKS);
                    set(l, x, y + 2, z, Blocks.STONE_BRICK_WALL);
                    set(l, x, y + 3, z, Blocks.SPRUCE_FENCE);
                }
            }
            case 4 -> {
                if (post) {
                    fill(l, x, y + 1, z, x, y + 6, z, Blocks.CHISELED_STONE_BRICKS);
                    set(l, x, y + 7, z, Blocks.LANTERN);
                } else {
                    fill(l, x, y + 1, z, x, y + 4, z, Blocks.STONE_BRICKS);
                    if (Math.floorMod(i, 2) == 0) {
                        set(l, x, y + 5, z, Blocks.STONE_BRICKS); // battlements
                    }
                }
            }
            default -> {
                if (post) {
                    fill(l, x, y + 1, z, x, y + 8, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                    set(l, x, y + 9, z, Blocks.SOUL_LANTERN);
                } else {
                    fill(l, x, y + 1, z, x, y + 5, z, Blocks.DEEPSLATE_BRICKS);
                    if (Math.floorMod(i, 2) == 0) {
                        set(l, x, y + 6, z, Blocks.POLISHED_DEEPSLATE);
                    }
                }
            }
        }
    }

    /** A solid corner tower inside the wall, four blocks square, with a lit top; taller and darker with each tier. */
    private static void tower(ServerLevel l, int cx, int cz, int sx, int sz, int tier) {
        int h = tier == 3 ? 7 : tier == 4 ? 9 : 12;
        Block body = tier >= 5 ? Blocks.DEEPSLATE_BRICKS : Blocks.STONE_BRICKS;
        Block trim = tier >= 5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CHISELED_STONE_BRICKS;
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                int x = cx - sx * dx;
                int z = cz - sz * dz;
                clear(l, x, z, GROUND + 1, GROUND + 16);
                boolean rim = dx == 0 || dz == 0 || dx == 4 || dz == 4;
                fill(l, x, GROUND + 1, z, x, GROUND + h, z, body); // a solid 5 by 5 tower
                if (rim && (dx + dz) % 2 == 0) {
                    set(l, x, GROUND + h + 1, z, trim); // battlements
                }
            }
        }
        // the fire burns on the middle block of the top
        set(l, cx - 2 * sx, GROUND + h + 1, cz - 2 * sz, tier >= 5 ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE);
    }

    /**
     * The kennel (tier 3): a fenced yard on the west side with a small shelter, hay, and a bone block where the wolves are fed. The kennel is a building of its own
     * (no template), so it looks the same with or without the other mods.
     */
    private static void kennel(ServerLevel l, RogueData d) {
        int cx = -27;
        int cz = -6;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                set(l, x, GROUND, z, (x + z) % 3 == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
                clear(l, x, z, GROUND + 1, GROUND + 6);
            }
        }
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z : new int[] {cz - 3, cz + 3}) {
                set(l, x, GROUND + 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        for (int z = cz - 3; z <= cz + 3; z++) {
            set(l, cx - 4, GROUND + 1, z, Blocks.SPRUCE_FENCE);
            set(l, cx + 4, GROUND + 1, z, z == cz ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.EAST)
                    : Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        for (int[] c : new int[][] {{-4, -3}, {-4, 3}, {4, -3}, {4, 3}, {4, -1}, {4, 1}}) {
            fill(l, cx + c[0], GROUND + 1, cz + c[1], cx + c[0], GROUND + 3, cz + c[1], Blocks.SPRUCE_LOG);
            set(l, cx + c[0], GROUND + 4, cz + c[1], Blocks.LANTERN);
        }
        // the shelter: three walls, a roof, the open side towards the gate
        for (int x = cx - 3; x <= cx - 1; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                boolean wall = x == cx - 3 || z == cz - 2 || z == cz + 2;
                for (int y = GROUND + 1; y <= GROUND + 2; y++) {
                    set(l, x, y, z, wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                set(l, x, GROUND + 3, z, Blocks.SPRUCE_SLAB);
            }
        }
        set(l, cx - 2, GROUND + 1, cz, Blocks.HAY_BLOCK);
        set(l, cx - 2, GROUND + 1, cz + 1, Blocks.HAY_BLOCK);
        set(l, cx + 1, GROUND + 1, cz + 2, Blocks.HAY_BLOCK);
        BlockPos feed = new BlockPos(cx + 2, GROUND + 1, cz - 2);
        l.setBlock(feed, Blocks.BONE_BLOCK.defaultBlockState(), 2);
        register(d, KENNEL, new BlockPos(cx + 2, GROUND + 1, cz - 1)); // where the animal handler stands
        BoundingBox box = new BoundingBox(cx - 4, GROUND, cz - 3, cx + 4, GROUND + 5, cz + 3);
        BUILT.add(box);
        BlockPos at = new BlockPos(cx + 6, GROUND + 1, cz);
        Labels.add(d, "house:kennel", at, 3.3, "Zwinger", "Wölfe kommen auf Expeditionen mit", 1.25f);
        pathTo(l, box, Direction.EAST, 3);
    }

    /** Lamp posts along the paths and a sprinkling of flowers and tall grass, clear of buildings and paths. */
    private static void lanternsAndFlowers(ServerLevel l, RogueData d) {
        Random rnd = new Random(42);
        Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.GRASS, Blocks.GRASS, Blocks.GRASS, Blocks.FERN};
        for (int x = -CORE + 1; x <= CORE - 1; x++) {
            for (int z = -CORE + 1; z <= CORE - 1; z++) {
                if (x * x + z * z <= 144 || inBuilt(x, z) || rnd.nextInt(100) >= 9) {
                    continue;
                }
                BlockPos g = new BlockPos(x, GROUND, z);
                if (l.getBlockState(g).is(Blocks.GRASS_BLOCK) && l.getBlockState(g.above()).isAir()) {
                    l.setBlock(g.above(), flowers[rnd.nextInt(flowers.length)].defaultBlockState(), 2);
                }
            }
        }
    }

    // ------------------------------------------------------------------ rules

    public static boolean inCore(BlockPos p) {
        return Math.abs(p.getX()) <= CORE + 1 && Math.abs(p.getZ()) <= CORE + 1;
    }

    /**
     * What the player may not break or set in the camp's core: the wall (the outer band, with its gates and towers), the stations and the hall's own blocks. Everything
     * else in the core (houses, paths, lamps, flowers, the floor) can be changed, and so can the land outside. The next tier lays the plaza, the paths and the wall afresh.
     */
    public static boolean locked(RogueData d, BlockPos p) {
        if (!inCore(p)) {
            return false;
        }
        if (Math.max(Math.abs(p.getX()), Math.abs(p.getZ())) >= CORE - 2) {
            return true;
        }
        if (p.getY() < GROUND) {
            return true; // the ground itself stays
        }
        return stationAt(d, p) != null || Hall.isOriginal(d, p);
    }

    public static boolean inPlot(BlockPos p, int tier) {
        return Math.abs(p.getX()) <= plotRadius(tier) && Math.abs(p.getZ()) <= plotRadius(tier);
    }

    public static boolean inCamp(net.minecraft.world.level.Level l) {
        return l.dimension().equals(Dims.CAMP);
    }

    public static void teleportHome(ServerPlayer p) {
        ServerLevel camp = level(p.server);
        if (camp == null) {
            return;
        }
        Missions.TELEPORTING.add(p.getUUID());
        try {
            p.teleportTo(camp, SPAWN.getX() + 0.5, SPAWN.getY(), SPAWN.getZ() + 0.5, 180f, 0f);
            p.setRespawnPosition(Dims.CAMP, SPAWN, 180f, true, false);
        } finally {
            Missions.TELEPORTING.remove(p.getUUID());
        }
    }

    /** Which station, if any, the block at this position is (a station may be several blocks, e.g. both lecterns of a house). */
    public static String stationAt(RogueData d, BlockPos pos) {
        for (var e : d.stations.entrySet()) {
            if (e.getValue().equals(pos)) {
                String k = e.getKey();
                int h = k.indexOf('#');
                return h < 0 ? k : k.substring(0, h);
            }
        }
        return null;
    }
}
