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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The base camp: a flat dimension of its own with a prebuilt core that grows with each tier, a protected core and free building land around it.
 * The buildings are taken from other mods' structure files where those are installed (they look far better than anything built here); the stations are ordinary
 * blocks of those buildings (lectern, smithing table, ...) found again by position. Without the other mods a plain hut stands in.
 */
public final class Camp {
    /** Which layout is built. A new number makes the camp rebuild itself once, on the next start. */
    public static final int VERSION = 3;
    public static final int CORE = 34;
    public static final int GROUND = 64;
    public static final BlockPos ORIGIN = new BlockPos(0, GROUND, 0);
    public static final BlockPos SPAWN = new BlockPos(0, GROUND + 1, 7);
    /** The highest camp tier. */
    public static final int MAX_TIER = 5;

    public static final String RESEARCH = "forschung";
    public static final String ARMORY = "ruestkammer";
    public static final String BOARD = "einsatztafel";
    /** The camp fire in the middle of the plaza: the camp is expanded here. */
    public static final String UPGRADE = "ausbau";
    public static final String INFIRMARY = "lazarett";
    public static final String WORKSHOP = "werkstatt";
    public static final String BEACON = "peilstation";
    public static final String HALL = "lagerhalle";
    public static final String SHOP = "haendler";

    private Camp() {}

    /** The lowest camp tier at which a station works. */
    public static int minTier(String station) {
        return switch (station) {
            case INFIRMARY -> 2;
            case WORKSHOP -> 3;
            case BEACON -> 4;
            default -> 1;
        };
    }

    /** Buildable land: the radius around the origin up to which players may build; the core itself is protected. */
    public static int plotRadius(int tier) {
        return 40 + 16 * tier;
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
        Dims.border(camp, 0, 0, 2 * (plotRadius(d.tier) + 8));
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
                .text(Component.literal("Jedes Haus trägt über der Tür seinen Namen und sagt, was du dort tust.").withStyle(net.minecraft.ChatFormatting.GRAY))
                .text(Component.literal("Einsatztafel (Kartentisch): Such dir einen Auftrag aus. Du kehrst über den Rückholstein zurück, erst dort ist die Beute sicher.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Rüstkammer (Schmiedetisch): Was hier liegt, nimmst du auf die Expedition mit. Nur das geht mit, und nur das kann verloren gehen. Ein erstes Set liegt schon bereit.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Lagerhalle (großes Holzhaus im Osten): Fässer und ein Terminal. Alles, was du findest, liegt hier sicher. Am Lesepult kaufst du bessere Fässer.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Forschungstisch (Lesepult im großen Haus): Auf Deutsch zu Akten antworten und Verzauberungen erklären. Das bringt Aufklärung und Wissen.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Händler: Er kauft, was du nicht brauchst, und verkauft Vorräte. Münzen kaufen auch Lagerupgrades.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Lagerfeuer (Mitte des Platzes): Hier baust du das Lager aus. Das Menü sagt dir vorher, was jede Stufe bringt.").withStyle(net.minecraft.ChatFormatting.GOLD))
                .button("Los geht's", 1).build();
        dev.deutschquest.Net.panel(p, pn, i -> { });
    }

    // ------------------------------------------------------------------ small building helpers

    private static void set(ServerLevel l, int x, int y, int z, Block b) {
        l.setBlock(new BlockPos(x, y, z), b.defaultBlockState(), 2);
    }

    private static void set(ServerLevel l, int x, int y, int z, BlockState b) {
        l.setBlock(new BlockPos(x, y, z), b, 2);
    }

    private static void fill(ServerLevel l, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(l, x, y, z, b);
                }
            }
        }
    }

    private static int signRotation(Direction d) {
        return switch (d) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            default -> 12;
        };
    }

    /** A standing sign facing {@code looks} with up to four lines. */
    private static void sign(ServerLevel l, BlockPos pos, Direction looks, String... lines) {
        l.setBlock(pos, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, signRotation(looks)), 2);
        BlockEntity be = l.getBlockEntity(pos);
        if (be instanceof SignBlockEntity sign) {
            SignText t = new SignText();
            for (int i = 0; i < Math.min(4, lines.length); i++) {
                t = t.setMessage(i, Component.literal(lines[i]));
            }
            sign.setText(t, true);
            sign.setChanged();
        }
    }

    /** What a station is made of in a building: every block of that kind (up to {@code max}, near the ground floor) counts as the station. */
    private record Rule(String station, Predicate<BlockState> match, int max, Block fallback) {
        static Rule of(String station, Block b, int max) {
            return new Rule(station, s -> s.is(b), max, b);
        }
    }

    /** A building of the camp: which file, where, which way it looks, what its sign says, what one does there ({@code hint}) and which blocks are its stations. */
    private record Spec(String template, Direction localFront, int cx, int cz, Direction front, String[] label, String hint, Rule[] rules) {}

    private static Spec spec(String template, Direction localFront, int cx, int cz, Direction front, String[] label, String hint, Rule... rules) {
        return new Spec(template, localFront, cx, cz, front, label, hint, rules);
    }

    private static final String AB = "adorabuild_structures:";

    /** The buildings, in a class of their own so that Camp itself loads without the blocks of the game (unit tests). The camp starts with the first four and the hall. */
    private static final class Plan {
        private static final List<Spec> TIER1 = List.of(
                spec(AB + "oak_house_large_1", Direction.EAST, -21, -21, Direction.SOUTH, new String[] {"Forschungstisch", "", "Aufklärung,", "Wissen"}, "Lesepult: Akten lesen, Wissen sammeln", Rule.of(RESEARCH, Blocks.LECTERN, 2)),
                spec(AB + "jungle_house_small_1", Direction.EAST, 0, -21, Direction.SOUTH, new String[] {"Einsatztafel", "", "Aufträge", "annehmen"}, "Kartentisch: Auftrag wählen, aufbrechen", Rule.of(BOARD, Blocks.CARTOGRAPHY_TABLE, 1)),
                spec(AB + "acacia_house_small_2", Direction.EAST, 20, -21, Direction.SOUTH, new String[] {"Rüstkammer", "", "Ausrüstung", "wählen"}, "Schmiedetisch: was mit auf Expedition geht", Rule.of(ARMORY, Blocks.SMITHING_TABLE, 1)),
                spec(AB + "cherry_house_medium_1", Direction.SOUTH, 24, -8, Direction.WEST, new String[] {"Händler", "", "Kaufen und", "verkaufen"}, "den Händler ansprechen: Beute gegen Münzen", Rule.of(SHOP, Blocks.LOOM, 1)));

        /** The Werkstatt, from tier 3: repairs what you carry. */
        private static final Spec WORKSHOP_HOUSE = spec(AB + "spruce_house_small_1", Direction.EAST, -25, -6, Direction.EAST, new String[] {"Werkstatt", "", "Repariert", "Ausrüstung"}, "Schleifstein: repariert alles, was du trägst", Rule.of(WORKSHOP, Blocks.GRINDSTONE, 1));

        /** The Lazarett: a small house with beds, from tier 2. */
        private static final Spec INFIRMARY_HOUSE = spec(AB + "oak_house_small_1", Direction.EAST, -12, 25, Direction.NORTH, new String[] {"Lazarett", "", "Heilt vor", "dem Aufbruch"}, "Bett: heilt dich und füllt den Hunger",
                new Rule(INFIRMARY, s -> s.getBlock() instanceof BedBlock, 4, Blocks.RED_BED));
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
        // everything stands: fences, panes and stairs look at their neighbours (blocks set one by one do not), then the old hall's goods go back in and the captions appear
        int n = Skin.shapes(l, new BoundingBox(-CORE - 3, GROUND + 1, -CORE - 3, CORE + 3, GROUND + 18, CORE + 3));
        DeutschQuest.LOGGER.info("[rogue] {} fences, panes, walls and stairs given their shape", n);
        Stash.flush(l.getServer(), d, null);
        Labels.keep(l.getServer());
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

    private static void clearColumn(ServerLevel l, int x, int z) {
        for (int y = GROUND + 1; y <= GROUND + 40; y++) {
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
    private static final List<BoundingBox> BUILT = new ArrayList<>();

    private static void buildTier(ServerLevel l, RogueData d, int tier) {
        loadChunks(l);
        if (tier == 1) {
            BUILT.clear();
            plaza(l, d);
            for (Spec s : Plan.TIER1) {
                building(l, d, s);
            }
            Hall.build(l, d);
            BUILT.add(new BoundingBox(Hall.X0 - 1, GROUND, Hall.Z0 - 1, Hall.X1 + 1, GROUND + 14, Hall.Z1 + 1));
            Shop.place(l, d);
            palisade(l);
            lanternsAndFlowers(l, d);
        }
        if (tier == 2) {
            building(l, d, Plan.INFIRMARY_HOUSE);
        }
        if (tier == 3) {
            building(l, d, Plan.WORKSHOP_HOUSE);
        }
        if (tier == 4) {
            peilstation(l, d);
        }
        Hall.tierUp(l, d, tier);
        // more lit posts on the palisade as the camp grows (a small visible sign of progress): the first tier has one every eight blocks, each growth fills in one more side
        for (int i = -28; i <= 28; i += 8) {
            if (tier == 2) {
                post(l, i, -CORE);
                post(l, i, CORE);
            } else if (tier == 3) {
                post(l, CORE, i);
                post(l, -CORE, i);
            }
        }
        d.setDirty();
    }

    /** Places one building (or its fallback hut), registers its stations, puts a sign at its front and a path from there to the plaza. */
    private static void building(ServerLevel l, RogueData d, Spec s) {
        Prefab.Placed p = Prefab.place(l, s.template(), s.cx(), s.cz(), s.front(), s.localFront());
        List<List<BlockPos>> found = new ArrayList<>();
        boolean ok = p != null;
        if (ok) {
            for (Rule r : s.rules()) {
                List<BlockPos> at = p.find(l, r.match(), 6, r.max());
                if (at.isEmpty()) {
                    ok = false;
                    break;
                }
                found.add(at);
            }
            if (!ok) {
                DeutschQuest.LOGGER.warn("[rogue] {} has no block for every station: a plain hut is built instead", s.template());
            }
        }
        BoundingBox box;
        if (ok) {
            for (int i = 0; i < s.rules().length; i++) {
                register(d, s.rules()[i].station(), found.get(i));
            }
            box = p.box();
            if (s.rules().length > 0 && SHOP.equals(s.rules()[0].station())) {
                Shop.setNpc(d, p, l);
            }
        } else {
            box = hut(l, d, s);
        }
        BUILT.add(box);
        Direction f = s.front();
        BlockPos at = outside(box, f, 2);
        sign(l, at, f, s.label());
        // the name above the door says what the house is for, the line below it what to do there
        Labels.add(d, "house:" + s.template() + "@" + s.cx() + "," + s.cz(), at, 3.3, s.label()[0], s.hint(), 1.25f);
        for (Rule r : s.rules()) {
            stationLabel(d, r.station());
        }
        pathTo(l, box, f);
    }

    /** What the station blocks are called in the camp (also the title of the small caption above the block). */
    static String stationName(String station) {
        return switch (station) {
            case RESEARCH -> "Forschungstisch";
            case BOARD -> "Einsatztafel";
            case ARMORY -> "Rüstkammer";
            case UPGRADE -> "Lagerfeuer";
            case INFIRMARY -> "Lazarett";
            case WORKSHOP -> "Werkstatt";
            case BEACON -> "Peilstation";
            case HALL -> "Lagerbuch";
            case SHOP -> "Händler";
            default -> station;
        };
    }

    private static String stationHint(String station) {
        return switch (station) {
            case RESEARCH -> "Rechtsklick: Akten und Verzauberungen";
            case BOARD -> "Rechtsklick: Aufträge";
            case ARMORY -> "Rechtsklick: Ausrüstung wählen";
            case UPGRADE -> "Rechtsklick: Lager ausbauen";
            case INFIRMARY -> "Rechtsklick: heilen";
            case WORKSHOP -> "Rechtsklick: reparieren";
            case BEACON -> "Rechtsklick: Kompass-Hinweis";
            case HALL -> "Rechtsklick: Fässer aufrüsten";
            case SHOP -> "Rechtsklick: kaufen und verkaufen";
            default -> "Rechtsklick";
        };
    }

    /** A small caption right above the station block (the block must already be registered). */
    static void stationLabel(RogueData d, String station) {
        BlockPos pos = d.stations.get(station);
        if (pos != null) {
            Labels.add(d, "station:" + station, pos, station.equals(UPGRADE) ? 1.7 : 1.35, stationName(station), stationHint(station), station.equals(UPGRADE) ? 1.2f : 0.75f);
        }
    }

    private static void register(RogueData d, String station, List<BlockPos> at) {
        for (int i = 0; i < at.size(); i++) {
            d.stations.put(i == 0 ? station : station + "#" + i, at.get(i));
        }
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
            register(d, r.station(), List.of(p));
            i++;
        }
        set(l, s.cx() - fx * 2 + 2 * ux, GROUND + 3, s.cz() - fz * 2 + 2 * uz, Blocks.LANTERN);
        return new BoundingBox(minX, GROUND, minZ, maxX, GROUND + 4, maxZ);
    }

    /** The Peilstation (tier 4): a small stone plinth with a lodestone, south of the plaza. */
    private static void peilstation(ServerLevel l, RogueData d) {
        int cx = 12;
        int cz = 25;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                set(l, x, GROUND, z, Blocks.STONE_BRICKS);
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                set(l, x, GROUND + 1, z, Blocks.STONE_BRICK_SLAB);
            }
        }
        set(l, cx, GROUND + 1, cz, Blocks.STONE_BRICKS);
        set(l, cx, GROUND + 2, cz, Blocks.LODESTONE);
        d.stations.put(BEACON, new BlockPos(cx, GROUND + 2, cz));
        for (int[] c : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            fill(l, cx + c[0], GROUND + 1, cz + c[1], cx + c[0], GROUND + 3, cz + c[1], Blocks.SPRUCE_FENCE);
            set(l, cx + c[0], GROUND + 4, cz + c[1], Blocks.LANTERN);
        }
        BoundingBox box = new BoundingBox(cx - 2, GROUND, cz - 2, cx + 2, GROUND + 4, cz + 2);
        BUILT.add(box);
        sign(l, new BlockPos(cx, GROUND + 1, cz - 3), Direction.NORTH, "Peilstation", "", "Jeder Einsatz", "bekommt einen Kompass");
        Labels.add(d, "house:peilstation", new BlockPos(cx, GROUND + 1, cz - 3), 3.3, "Peilstation", "Lodestone: jeder Einsatz bekommt einen Kompass", 1.25f);
        stationLabel(d, BEACON);
        pathTo(l, box, Direction.NORTH);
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
    private static void pathTo(ServerLevel l, BoundingBox box, Direction front) {
        BlockPos from = outside(box, front, 1);
        int x0 = from.getX();
        int z0 = from.getZ();
        int steps = Math.max(Math.abs(x0), Math.abs(z0)) * 2;
        Random rnd = new Random(x0 * 31L + z0);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.round(x0 * (1 - t));
            int z = (int) Math.round(z0 * (1 - t));
            if (x * x + z * z <= 100) {
                break;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int px = x + dx;
                    int pz = z + dz;
                    if (inBuilt(px, pz) && !(Math.abs(px - x0) <= 1 && Math.abs(pz - z0) <= 1)) {
                        continue;
                    }
                    BlockPos g = new BlockPos(px, GROUND, pz);
                    BlockState cur = l.getBlockState(g);
                    if (!cur.is(Blocks.GRASS_BLOCK) && !cur.is(Blocks.DIRT_PATH) && !cur.is(Blocks.GRAVEL) && !cur.is(Blocks.COARSE_DIRT)) {
                        continue;
                    }
                    boolean edge = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    if (edge && rnd.nextInt(3) != 0) {
                        continue;
                    }
                    int roll = rnd.nextInt(10);
                    Block b = roll < 6 ? Blocks.DIRT_PATH : roll < 8 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
                    l.setBlock(g, b.defaultBlockState(), 2);
                    if (b == Blocks.DIRT_PATH && !l.getBlockState(g.above()).isAir()) {
                        l.setBlock(g, Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** The plaza with the camp fire (where the camp is expanded): a round floor of mixed stone, benches around the fire, lamp posts on its rim. */
    private static void plaza(ServerLevel l, RogueData d) {
        Random rnd = new Random(7);
        int r = 9;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int dd = x * x + z * z;
                if (dd > r * r + 2) {
                    continue;
                }
                Block b;
                if (dd >= (r - 1) * (r - 1)) {
                    b = Blocks.STONE_BRICKS;
                } else {
                    int roll = rnd.nextInt(10);
                    b = roll < 4 ? Blocks.COBBLESTONE : roll < 6 ? Blocks.STONE_BRICKS : roll < 8 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE;
                }
                set(l, x, GROUND, z, b);
            }
        }
        // a ring of polished stone around the fire
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x * x + z * z <= 5) {
                    set(l, x, GROUND, z, Blocks.POLISHED_ANDESITE);
                }
            }
        }
        set(l, 0, GROUND + 1, 0, Blocks.CAMPFIRE);
        d.stations.put(UPGRADE, new BlockPos(0, GROUND + 1, 0)); // the camp is expanded at the fire
        stationLabel(d, UPGRADE);
        set(l, -3, GROUND + 1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(l, 3, GROUND + 1, 0, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        set(l, 0, GROUND + 1, -3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        set(l, 0, GROUND + 1, 3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * (r + 1));
            int z = (int) Math.round(Math.sin(a) * (r + 1));
            fill(l, x, GROUND + 1, z, x, GROUND + 3, z, Blocks.SPRUCE_FENCE);
            set(l, x, GROUND + 4, z, Blocks.LANTERN);
        }
    }

    /** The palisade at the edge of the core: fence and log posts with lanterns, gates in the south, east and west. */
    private static void palisade(ServerLevel l) {
        for (int i = -CORE; i <= CORE; i++) {
            for (int[] p : new int[][] {{i, -CORE}, {i, CORE}, {-CORE, i}, {CORE, i}}) {
                boolean gate = Math.abs(i) <= 1 && !(p[0] == i && p[1] == -CORE);
                set(l, p[0], GROUND + 1, p[1], gate ? Blocks.AIR.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState());
                if (!gate && i % 8 == 0) {
                    fill(l, p[0], GROUND + 1, p[1], p[0], GROUND + 3, p[1], Blocks.SPRUCE_LOG);
                    set(l, p[0], GROUND + 4, p[1], Blocks.LANTERN);
                }
            }
        }
        // gate posts
        for (int[] g : new int[][] {{-2, CORE}, {2, CORE}, {CORE, -2}, {CORE, 2}, {-CORE, -2}, {-CORE, 2}}) {
            fill(l, g[0], GROUND + 1, g[1], g[0], GROUND + 4, g[1], Blocks.STRIPPED_SPRUCE_LOG);
            set(l, g[0], GROUND + 5, g[1], Blocks.LANTERN);
        }
    }

    private static void post(ServerLevel l, int x, int z) {
        fill(l, x, GROUND + 1, z, x, GROUND + 3, z, Blocks.SPRUCE_LOG);
        set(l, x, GROUND + 4, z, Blocks.LANTERN);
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
