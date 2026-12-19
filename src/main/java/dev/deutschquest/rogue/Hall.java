package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The storage hall: a real building in the camp with a wall of barrels, Tom's Storage's inventory connector (it joins every barrel that touches the wall) and a storage
 * terminal on it. Players add barrels by simply setting them against the others. It grows with the camp: Sophisticated Storage barrels and their upgrades (tier 2), the
 * crafting terminal (tier 3), the wireless terminal (tier 4) and the advanced wireless terminal (tier 5, range over the whole camp, no beacon; it does not work in other dimensions).
 * Everything of the two storage mods is looked up by name, so without them the hall is just a shed with barrels.
 */
public final class Hall {
    /** The hall: footprint x 19..29, z 8..16, the door in the west wall (x 19), the barrel wall against the east wall. */
    public static final int X0 = 19;
    public static final int X1 = 29;
    public static final int Z0 = 8;
    public static final int Z1 = 16;
    public static final int ZC = 12;
    /** The equipment room (an annex to the south, reached through a doorway in the hall's south wall and a short passage): footprint x 21..27, z 18..24. */
    public static final int ANNEX_X0 = 21;
    public static final int ANNEX_X1 = 27;
    public static final int ANNEX_Z0 = 18;
    public static final int ANNEX_Z1 = 24;

    static final String TS = "toms_storage";
    static final String SS = "sophisticatedstorage";

    private Hall() {}

    static Block block(String ns, String path) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(ns, path));
        return b == null || b == Blocks.AIR ? null : b;
    }

    static Item item(String ns, String path) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ns, path));
        return i == null || i == Items.AIR ? null : i;
    }

    public static boolean toms() {
        return block(TS, "ts.inventory_connector") != null && block(TS, "ts.storage_terminal") != null;
    }

    // ------------------------------------------------------------------ building

    private static void box(ServerLevel l, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    l.setBlock(new BlockPos(x, y, z), s, 2);
                }
            }
        }
    }

    private static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState stairs(Block b, Direction rises) {
        return b.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, rises);
    }

    /** The storage base: the old prison of the AdoraBuild pack. Its door (in the template: east) looks west to the plaza. */
    static final String PRISON = "adorabuild_structures:prison_large_1";
    static final int PRISON_X = 24;
    static final int PRISON_Z = 13;

    /**
     * Builds the storage base (tier 1) and returns its box: the prison with the barrels, terminal and book on the ground floor, the armoury on the second floor
     * (the kennel follows on the roof at tier 3). Without the AdoraBuild pack the hall is the plain building below.
     */
    static BoundingBox build(ServerLevel l, RogueData d) {
        BoundingBox b = prison(l, d);
        if (b != null) {
            return b;
        }
        DeutschQuest.LOGGER.warn("[rogue] {} is not there: the storage hall is built as a plain house", PRISON);
        classic(l, d);
        return new BoundingBox(X0 - 1, Camp.GROUND, Z0 - 1, X1 + 1, Camp.GROUND + 14, ANNEX_Z1 + 2);
    }

    private static BlockPos local(Prefab.Placed p, int x, int y, int z) {
        return p.world(new BlockPos(x, y, z));
    }

    private static BoundingBox prison(ServerLevel l, RogueData d) {
        Prefab.Placed p = Prefab.place(l, PRISON, PRISON_X, PRISON_Z, Direction.WEST, Direction.EAST);
        if (p == null) {
            return null;
        }
        net.minecraft.world.level.block.Rotation rot = p.settings().getRotation();
        // no ender chest (a store of its own that the hall's network does not know) and no iron doors (they cannot be opened by hand)
        for (BlockPos q : p.find(l, s -> s.is(Blocks.ENDER_CHEST), 12, 8)) {
            l.setBlock(q, st(Blocks.AIR), 2);
        }
        // (flag 16: no shape update of the neighbours; with it the other half of a door, still iron, would be answered with air and the door would be gone)
        for (BlockPos q : p.find(l, s -> s.is(Blocks.IRON_DOOR), 12, 64)) {
            l.setBlock(q, carry(l.getBlockState(q), Blocks.SPRUCE_DOOR), 2 | 16);
        }
        // the template's scattered glass blocks (they stand about the rooms and on the roof for no reason) are taken out; the iron bars stay as the windows
        for (BlockPos q : p.find(l, s -> s.is(Blocks.GLASS), 14, 512)) {
            l.setBlock(q, st(Blocks.AIR), 2 | 16);
        }
        // the barrel wall on the west side of the ground floor's big room (template x 5), the connector in its middle, the terminal in front of it
        d.hallBarrels.clear();
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, rot.rotate(Direction.EAST));
        BlockPos connector = local(p, 5, 2, 7);
        BlockPos terminal = local(p, 6, 2, 7);
        for (int z = 5; z <= 10; z++) {
            for (int y = 2; y <= 3; y++) {
                BlockPos q = local(p, 5, y, z);
                if (q.equals(connector)) {
                    continue;
                }
                l.setBlock(q, barrel, 2);
                d.hallBarrels.add(q);
            }
        }
        d.hallConnector = null;
        d.hallTerminal = null;
        Block con = block(TS, "ts.inventory_connector");
        Block term = block(TS, "ts.storage_terminal");
        if (con != null && term != null) {
            l.setBlock(connector, con.defaultBlockState(), 2);
            d.hallConnector = connector;
            Direction towards = rot.rotate(Direction.WEST); // it looks at what it is attached to: the connector
            l.setBlock(terminal, with(term.defaultBlockState(), "facing", towards), 3);
            d.hallTerminal = terminal;
            d.hallFacing = towards.get3DDataValue();
        } else {
            l.setBlock(connector, barrel, 2);
            d.hallBarrels.add(connector);
        }
        d.hallInterior = BoundingBox.fromCorners(local(p, 5, 2, 5), local(p, 12, 4, 10));
        BlockPos lec = local(p, 8, 2, 5);
        l.setBlock(lec, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, rot.rotate(Direction.SOUTH)), 2);
        d.stations.put(Camp.HALL, lec);
        // the armoury on the second floor
        BlockPos table = local(p, 7, 6, 3);
        l.setBlock(table, Blocks.SMITHING_TABLE.defaultBlockState(), 2);
        d.stations.put(Camp.ARMORY, table);
        Labels.add(d, "house:hall", p.frontPoint(2), 3.8, "Lagerhalle", "unten Lager  ·  oben Rüstkammer  ·  auf dem Dach der Zwinger", 1.25f);
        Camp.stationLabel(d, Camp.HALL);
        Camp.stationLabel(d, Camp.ARMORY);
        if (d.hallTerminal != null) {
            Labels.add(d, "hall:terminal", d.hallTerminal, 1.35, "Terminal", "Rechtsklick: alles auf einmal", 0.75f);
        }
        d.setDirty();
        return p.box();
    }

    /** The kennel (tier 3): a bone block with hay on the roof's east strip. False if the storage base is the plain house (the camp then builds a yard for it). */
    static boolean kennel(ServerLevel l, RogueData d) {
        Prefab.Placed p = Prefab.at(l, PRISON, PRISON_X, PRISON_Z, Direction.WEST, Direction.EAST);
        if (p == null || d.stations.get(Camp.ARMORY) == null || d.stations.get(Camp.ARMORY).getY() < Camp.GROUND + 4) {
            return false;
        }
        BlockPos feed = local(p, 13, 10, 7);
        l.setBlock(feed, st(Blocks.BONE_BLOCK), 2);
        for (int z : new int[] {5, 6, 8, 9}) {
            l.setBlock(local(p, 14, 10, z), st(Blocks.HAY_BLOCK), 2);
        }
        l.setBlock(local(p, 12, 10, 7), st(Blocks.SPRUCE_FENCE), 2);
        l.setBlock(local(p, 12, 11, 7), st(Blocks.LANTERN), 2);
        d.stations.put(Camp.KENNEL, local(p, 13, 10, 6)); // where the animal handler stands (next to the bone block)
        d.setDirty();
        return true;
    }

    /** Tom's Storage's advanced wireless terminal normally needs a beacon for range: here its range is just large (the whole camp), with no beacon feature at all. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void noBeacon() {
        try {
            Class<?> c = Class.forName("com.tom.storagemod.Config");
            Object server = c.getField("SERVER").get(null);
            Object cfg = c.getMethod("get").invoke(null);
            for (Object[] e : new Object[][] {{"wirelessTermBeaconLvl", -1}, {"wirelessTermBeaconLvlDim", -1}, {"advWirelessRange", 160}}) {
                String name = (String) e[0];
                try {
                    Object v = server.getClass().getField(name).get(server);
                    ((net.minecraftforge.common.ForgeConfigSpec.ConfigValue) v).set(e[1]);
                } catch (RuntimeException | ReflectiveOperationException ex) {
                    DeutschQuest.LOGGER.debug("[rogue] Tom's Storage setting {} not saved: {}", name, ex.toString());
                }
                c.getField(name).set(cfg, e[1]); // the value the mod reads
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            DeutschQuest.LOGGER.debug("[rogue] Tom's Storage settings not changed: {}", e.toString());
        }
    }

    /** The plain house (without the AdoraBuild pack): shell, barrel wall, connector, terminal, lectern with the hall's book. */
    private static void classic(ServerLevel l, RogueData d) {
        // clear
        for (int x = X0 - 2; x <= X1 + 5; x++) {
            for (int z = Z0 - 2; z <= ANNEX_Z1 + 3; z++) {
                l.setBlock(new BlockPos(x, Camp.GROUND, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = Camp.GROUND + 1; y <= Camp.GROUND + 12; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!l.getBlockState(p).isAir()) {
                        l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        int fy = Camp.GROUND;
        // floor with a border of stone bricks
        box(l, X0, fy, Z0, X1, fy, Z1, st(Blocks.SPRUCE_PLANKS));
        for (int x = X0; x <= X1; x++) {
            l.setBlock(new BlockPos(x, fy, Z0), st(Blocks.STONE_BRICKS), 2);
            l.setBlock(new BlockPos(x, fy, Z1), st(Blocks.STONE_BRICKS), 2);
        }
        for (int z = Z0; z <= Z1; z++) {
            l.setBlock(new BlockPos(X0, fy, z), st(Blocks.STONE_BRICKS), 2);
            l.setBlock(new BlockPos(X1, fy, z), st(Blocks.STONE_BRICKS), 2);
        }
        // walls: a stone base, planks above, log corners and a plate on top
        for (int y = fy + 1; y <= fy + 3; y++) {
            BlockState wall = y == fy + 1 ? st(Blocks.COBBLESTONE) : st(Blocks.SPRUCE_PLANKS);
            box(l, X0, y, Z0, X1, y, Z0, wall);
            box(l, X0, y, Z1, X1, y, Z1, wall);
            box(l, X0, y, Z0, X0, y, Z1, wall);
            box(l, X1, y, Z0, X1, y, Z1, wall);
            box(l, X0 + 1, y, Z0 + 1, X1 - 1, y, Z1 - 1, st(Blocks.AIR));
        }
        for (int[] c : new int[][] {{X0, Z0}, {X0, Z1}, {X1, Z0}, {X1, Z1}}) {
            box(l, c[0], fy + 1, c[1], c[0], fy + 4, c[1], st(Blocks.STRIPPED_SPRUCE_LOG));
        }
        for (int x = X0; x <= X1; x += 5) {
            box(l, x, fy + 1, Z0, x, fy + 4, Z0, st(Blocks.SPRUCE_LOG));
            box(l, x, fy + 1, Z1, x, fy + 4, Z1, st(Blocks.SPRUCE_LOG));
        }
        box(l, X0, fy + 4, Z0, X1, fy + 4, Z0, st(Blocks.SPRUCE_LOG));
        box(l, X0, fy + 4, Z1, X1, fy + 4, Z1, st(Blocks.SPRUCE_LOG));
        box(l, X0, fy + 4, Z0, X0, fy + 4, Z1, st(Blocks.SPRUCE_LOG));
        box(l, X1, fy + 4, Z0, X1, fy + 4, Z1, st(Blocks.SPRUCE_LOG));
        // windows
        for (int x : new int[] {X0 + 2, X0 + 3, X0 + 7, X0 + 8}) {
            l.setBlock(new BlockPos(x, fy + 3, Z0), st(Blocks.GLASS_PANE), 2);
            l.setBlock(new BlockPos(x, fy + 3, Z1), st(Blocks.GLASS_PANE), 2);
        }
        // the door: an open arch in the west wall
        box(l, X0, fy + 1, ZC - 1, X0, fy + 3, ZC + 1, st(Blocks.AIR));
        box(l, X0, fy, ZC - 1, X0, fy, ZC + 1, st(Blocks.STONE_BRICKS));
        l.setBlock(new BlockPos(X0, fy + 4, ZC), st(Blocks.SPRUCE_LOG), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 3, ZC - 2), st(Blocks.LANTERN), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 1, ZC - 2), st(Blocks.SPRUCE_FENCE), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 2, ZC - 2), st(Blocks.SPRUCE_FENCE), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 1, ZC + 2), st(Blocks.SPRUCE_FENCE), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 2, ZC + 2), st(Blocks.SPRUCE_FENCE), 2);
        l.setBlock(new BlockPos(X0 - 1, fy + 3, ZC + 2), st(Blocks.LANTERN), 2);
        // gabled roof: the ridge runs east-west over z = ZC; the first row of stairs is the eave, one block outside the wall
        int half = (Z1 - Z0) / 2; // 4
        for (int k = 0; k <= half; k++) {
            int y = fy + 4 + k;
            for (int x = X0 - 1; x <= X1 + 1; x++) {
                l.setBlock(new BlockPos(x, y, Z0 - 1 + k), stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH), 2);
                l.setBlock(new BlockPos(x, y, Z1 + 1 - k), stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH), 2);
            }
        }
        for (int x = X0 - 1; x <= X1 + 1; x++) {
            l.setBlock(new BlockPos(x, fy + 4 + half + 1, ZC), st(Blocks.SPRUCE_SLAB), 2);
            l.setBlock(new BlockPos(x, fy + 4 + half, ZC), st(Blocks.SPRUCE_PLANKS), 2);
        }
        // the gable ends: planks up to the underside of the roof
        for (int z = Z0; z <= Z1; z++) {
            int dz = Math.min(z - Z0, Z1 - z);
            for (int y = fy + 5; y <= fy + 4 + dz; y++) {
                l.setBlock(new BlockPos(X0, y, z), st(Blocks.SPRUCE_PLANKS), 2);
                l.setBlock(new BlockPos(X1, y, z), st(Blocks.SPRUCE_PLANKS), 2);
            }
        }
        // a plank ceiling at the top of the walls and the roof underside left open above it
        box(l, X0 + 1, fy + 4, Z0 + 1, X1 - 1, fy + 4, Z1 - 1, st(Blocks.SPRUCE_SLAB));
        // lanterns on posts, a carpet in the middle
        for (int[] c : new int[][] {{X0 + 1, Z0 + 1}, {X0 + 1, Z1 - 1}, {X1 - 1, Z0 + 1}, {X1 - 1, Z1 - 1}}) {
            l.setBlock(new BlockPos(c[0], fy + 1, c[1]), st(Blocks.SPRUCE_FENCE), 2);
            l.setBlock(new BlockPos(c[0], fy + 2, c[1]), st(Blocks.SPRUCE_FENCE), 2);
            l.setBlock(new BlockPos(c[0], fy + 3, c[1]), st(Blocks.LANTERN), 2);
        }
        box(l, X0 + 1, fy + 1, ZC, X1 - 4, fy + 1, ZC, st(Blocks.RED_CARPET));

        // the storage wall against the east wall
        int bx = X1 - 1;
        d.hallBarrels.clear();
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.WEST);
        BlockPos connector = new BlockPos(bx, fy + 1, ZC);
        BlockPos terminal = new BlockPos(bx - 1, fy + 1, ZC);
        for (int z = ZC - 2; z <= ZC + 2; z++) {
            for (int y = fy + 1; y <= fy + 2; y++) {
                BlockPos p = new BlockPos(bx, y, z);
                if (p.equals(connector)) {
                    continue;
                }
                l.setBlock(p, barrel, 2);
                d.hallBarrels.add(p);
            }
        }
        d.hallConnector = null;
        d.hallTerminal = null;
        Block con = block(TS, "ts.inventory_connector");
        Block term = block(TS, "ts.storage_terminal");
        if (con != null && term != null) {
            l.setBlock(connector, con.defaultBlockState(), 2);
            d.hallConnector = connector;
            BlockState ts = term.defaultBlockState();
            ts = with(ts, "facing", Direction.EAST); // it looks at what it is attached to: the connector in the east
            l.setBlock(terminal, ts, 3);
            d.hallTerminal = terminal;
            d.hallFacing = Direction.EAST.get3DDataValue();
        } else {
            l.setBlock(connector, barrel, 2);
            d.hallBarrels.add(connector);
        }
        d.hallInterior = new BoundingBox(X0 + 1, fy + 1, Z0 + 1, X1 - 1, fy + 3, Z1 - 1);

        // the hall's book (a lectern) beside the door, with a sign above it
        BlockPos lec = new BlockPos(X0 + 2, fy + 1, Z0 + 1);
        l.setBlock(lec, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH), 2);
        d.stations.put(Camp.HALL, lec);
        annex(l, d);
        // captions: the building at its door, the book on the lectern, the terminal
        Labels.add(d, "house:hall", new BlockPos(X0 - 2, fy + 1, ZC), 3.6, "Lagerhalle", "hier liegt alles, was du sammelst", 1.25f);
        Camp.stationLabel(d, Camp.HALL);
        if (d.hallTerminal != null) {
            Labels.add(d, "hall:terminal", d.hallTerminal, 1.35, "Terminal", "Rechtsklick: alles auf einmal", 0.75f);
        }
        d.setDirty();
    }

    /**
     * The equipment room: a small room of its own to the south of the hall, reached through a doorway in the hall's south wall and a one-block passage. The
     * smithing table in it is where the expedition's equipment is chosen (what lies there goes along; nothing else does).
     */
    private static void annex(ServerLevel l, RogueData d) {
        int fy = Camp.GROUND;
        int xc = (ANNEX_X0 + ANNEX_X1) / 2; // 24, the middle of the room and of the doorway
        // floor: planks with a border of stone bricks, like the hall
        box(l, ANNEX_X0, fy, ANNEX_Z0, ANNEX_X1, fy, ANNEX_Z1, st(Blocks.SPRUCE_PLANKS));
        for (int x = ANNEX_X0; x <= ANNEX_X1; x++) {
            l.setBlock(new BlockPos(x, fy, ANNEX_Z0), st(Blocks.STONE_BRICKS), 2);
            l.setBlock(new BlockPos(x, fy, ANNEX_Z1), st(Blocks.STONE_BRICKS), 2);
        }
        for (int z = ANNEX_Z0; z <= ANNEX_Z1; z++) {
            l.setBlock(new BlockPos(ANNEX_X0, fy, z), st(Blocks.STONE_BRICKS), 2);
            l.setBlock(new BlockPos(ANNEX_X1, fy, z), st(Blocks.STONE_BRICKS), 2);
        }
        // walls: a stone base and planks above, log corners and a plate on top
        for (int y = fy + 1; y <= fy + 3; y++) {
            BlockState wall = y == fy + 1 ? st(Blocks.COBBLESTONE) : st(Blocks.SPRUCE_PLANKS);
            box(l, ANNEX_X0, y, ANNEX_Z0, ANNEX_X1, y, ANNEX_Z0, wall);
            box(l, ANNEX_X0, y, ANNEX_Z1, ANNEX_X1, y, ANNEX_Z1, wall);
            box(l, ANNEX_X0, y, ANNEX_Z0, ANNEX_X0, y, ANNEX_Z1, wall);
            box(l, ANNEX_X1, y, ANNEX_Z0, ANNEX_X1, y, ANNEX_Z1, wall);
            box(l, ANNEX_X0 + 1, y, ANNEX_Z0 + 1, ANNEX_X1 - 1, y, ANNEX_Z1 - 1, st(Blocks.AIR));
        }
        for (int[] c : new int[][] {{ANNEX_X0, ANNEX_Z0}, {ANNEX_X0, ANNEX_Z1}, {ANNEX_X1, ANNEX_Z0}, {ANNEX_X1, ANNEX_Z1}}) {
            box(l, c[0], fy + 1, c[1], c[0], fy + 4, c[1], st(Blocks.STRIPPED_SPRUCE_LOG));
        }
        box(l, ANNEX_X0, fy + 4, ANNEX_Z0, ANNEX_X1, fy + 4, ANNEX_Z0, st(Blocks.SPRUCE_LOG));
        box(l, ANNEX_X0, fy + 4, ANNEX_Z1, ANNEX_X1, fy + 4, ANNEX_Z1, st(Blocks.SPRUCE_LOG));
        box(l, ANNEX_X0, fy + 4, ANNEX_Z0, ANNEX_X0, fy + 4, ANNEX_Z1, st(Blocks.SPRUCE_LOG));
        box(l, ANNEX_X1, fy + 4, ANNEX_Z0, ANNEX_X1, fy + 4, ANNEX_Z1, st(Blocks.SPRUCE_LOG));
        // the doorway from the hall (its south wall), the passage between the two buildings and the doorway of the room
        box(l, xc, fy + 1, Z1, xc, fy + 3, Z1, st(Blocks.AIR));
        box(l, xc, fy, Z1 + 1, xc, fy, ANNEX_Z0 - 1, st(Blocks.SPRUCE_PLANKS));
        box(l, xc, fy + 1, Z1 + 1, xc, fy + 3, ANNEX_Z0 - 1, st(Blocks.AIR));
        for (int sx : new int[] {xc - 1, xc + 1}) {
            box(l, sx, fy + 1, Z1 + 1, sx, fy + 3, ANNEX_Z0 - 1, st(Blocks.SPRUCE_PLANKS));
        }
        box(l, xc, fy + 1, ANNEX_Z0, xc, fy + 3, ANNEX_Z0, st(Blocks.AIR));
        // gabled roof: the ridge runs north-south over x = xc, the first row of stairs is the eave, one block outside the wall (the north end meets the hall's eave)
        int half = (ANNEX_X1 - ANNEX_X0) / 2; // 3
        for (int k = 0; k <= half; k++) {
            int y = fy + 4 + k;
            for (int z = ANNEX_Z0; z <= ANNEX_Z1 + 1; z++) {
                l.setBlock(new BlockPos(ANNEX_X0 - 1 + k, y, z), stairs(Blocks.SPRUCE_STAIRS, Direction.EAST), 2);
                l.setBlock(new BlockPos(ANNEX_X1 + 1 - k, y, z), stairs(Blocks.SPRUCE_STAIRS, Direction.WEST), 2);
            }
        }
        for (int z = ANNEX_Z0; z <= ANNEX_Z1 + 1; z++) {
            l.setBlock(new BlockPos(xc, fy + 4 + half, z), st(Blocks.SPRUCE_PLANKS), 2);
            l.setBlock(new BlockPos(xc, fy + 4 + half + 1, z), st(Blocks.SPRUCE_SLAB), 2);
        }
        // the gable ends (planks up to the underside of the roof)
        for (int x = ANNEX_X0; x <= ANNEX_X1; x++) {
            int dx = Math.min(x - ANNEX_X0, ANNEX_X1 - x);
            for (int y = fy + 5; y <= fy + 4 + dx; y++) {
                l.setBlock(new BlockPos(x, y, ANNEX_Z0), st(Blocks.SPRUCE_PLANKS), 2);
                l.setBlock(new BlockPos(x, y, ANNEX_Z1), st(Blocks.SPRUCE_PLANKS), 2);
            }
        }
        box(l, ANNEX_X0 + 1, fy + 4, ANNEX_Z0 + 1, ANNEX_X1 - 1, fy + 4, ANNEX_Z1 - 1, st(Blocks.SPRUCE_SLAB));
        // windows and light
        l.setBlock(new BlockPos(ANNEX_X0, fy + 3, (ANNEX_Z0 + ANNEX_Z1) / 2), st(Blocks.GLASS_PANE), 2);
        l.setBlock(new BlockPos(ANNEX_X1, fy + 3, (ANNEX_Z0 + ANNEX_Z1) / 2), st(Blocks.GLASS_PANE), 2);
        for (int[] c : new int[][] {{ANNEX_X0 + 1, ANNEX_Z0 + 1}, {ANNEX_X1 - 1, ANNEX_Z0 + 1}, {ANNEX_X0 + 1, ANNEX_Z1 - 1}, {ANNEX_X1 - 1, ANNEX_Z1 - 1}}) {
            l.setBlock(new BlockPos(c[0], fy + 1, c[1]), st(Blocks.SPRUCE_FENCE), 2);
            l.setBlock(new BlockPos(c[0], fy + 2, c[1]), st(Blocks.SPRUCE_FENCE), 2);
            l.setBlock(new BlockPos(c[0], fy + 3, c[1]), st(Blocks.LANTERN), 2);
        }
        box(l, xc - 1, fy + 1, ANNEX_Z0 + 1, xc + 1, fy + 1, ANNEX_Z1 - 2, st(Blocks.RED_CARPET));
        // bookshelves along the west wall (plain decoration), the smithing table at the back
        box(l, ANNEX_X0 + 1, fy + 1, ANNEX_Z0 + 2, ANNEX_X0 + 1, fy + 2, ANNEX_Z1 - 2, st(Blocks.BOOKSHELF));
        BlockPos table = new BlockPos(xc, fy + 1, ANNEX_Z1 - 1);
        l.setBlock(table, Blocks.SMITHING_TABLE.defaultBlockState(), 2);
        d.stations.put(Camp.ARMORY, table);
        Camp.stationLabel(d, Camp.ARMORY);
        // above the doorway inside the hall: what the room is
        Labels.add(d, "hall:annex", new BlockPos(xc, fy + 1, Z1 - 1), 2.9, "Ausrüstungsraum", "Nebenraum: was mit auf Expedition geht", 1.0f);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState with(BlockState s, String prop, Comparable value) {
        Property p = s.getBlock().getStateDefinition().getProperty(prop);
        if (p != null && p.getValueClass().isInstance(value) && p.getPossibleValues().contains(value)) {
            return s.setValue(p, value);
        }
        return s;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState carry(BlockState from, Block to) {
        BlockState s = to.defaultBlockState();
        for (Property p : from.getProperties()) {
            Property q = to.getStateDefinition().getProperty(p.getName());
            if (q != null && q.getValueClass() == p.getValueClass()) {
                Comparable v = from.getValue(p);
                if (q.getPossibleValues().contains(v)) {
                    s = s.setValue(q, v);
                }
            }
        }
        return s;
    }

    // ------------------------------------------------------------------ the camp grows

    /** What the hall gets when the camp reaches this tier. */
    static void tierUp(ServerLevel l, RogueData d, int tier) {
        try {
            switch (tier) {
                case 2 -> sophisticated(l, d);
                case 3 -> craftingTerminal(l, d);
                default -> { }
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] the storage hall could not be upgraded for tier {}: {}", tier, e.toString());
        }
    }

    /** Tier 2 and later: the hall's plain barrels (the first ones and any the player has added) become Sophisticated Storage barrels; what is inside stays. */
    static void sophisticated(ServerLevel l, RogueData d) {
        Block ss = block(SS, "barrel");
        if (ss == null) {
            DeutschQuest.LOGGER.info("[rogue] Sophisticated Storage is not installed: the hall keeps its plain barrels");
            return;
        }
        int n = 0;
        List<BlockPos> plain = new ArrayList<>(d.hallBarrels);
        for (BlockPos q : Stash.blocks(l, d)) {
            if (!plain.contains(q)) {
                plain.add(q);
            }
        }
        for (BlockPos p : plain) {
            BlockState old = l.getBlockState(p);
            if (!old.is(Blocks.BARREL)) {
                continue;
            }
            List<ItemStack> content = new ArrayList<>();
            if (l.getBlockEntity(p) instanceof Container c) {
                for (int i = 0; i < c.getContainerSize(); i++) {
                    if (!c.getItem(i).isEmpty()) {
                        content.add(c.getItem(i).copy());
                    }
                }
                c.clearContent();
            }
            BlockState ns = with(carry(old, ss), "facing", old.getValue(net.minecraft.world.level.block.BarrelBlock.FACING));
            l.setBlock(p, ns, 3);
            BlockEntity be = l.getBlockEntity(p);
            if (be != null) {
                try {
                    be.getClass().getMethod("setWoodType", net.minecraft.world.level.block.state.properties.WoodType.class).invoke(be, net.minecraft.world.level.block.state.properties.WoodType.SPRUCE);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    DeutschQuest.LOGGER.debug("[rogue] wood type of the storage barrel not set: {}", e.toString());
                }
                be.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(h -> {
                    for (ItemStack s : content) {
                        ItemStack rest = s;
                        for (int i = 0; i < h.getSlots() && !rest.isEmpty(); i++) {
                            rest = h.insertItem(i, rest, false);
                        }
                    }
                });
                be.setChanged();
            }
            n++;
        }
        DeutschQuest.LOGGER.info("[rogue] {} hall barrels are now Sophisticated Storage barrels", n);
    }

    /** Tier 3: the storage terminal is swapped for the crafting terminal (same place, same direction). */
    private static void craftingTerminal(ServerLevel l, RogueData d) {
        Block ct = block(TS, "ts.crafting_terminal");
        if (ct == null || d.hallTerminal == null) {
            return;
        }
        BlockState old = l.getBlockState(d.hallTerminal);
        if (old.is(ct)) {
            return;
        }
        l.setBlock(d.hallTerminal, carry(old, ct), 3);
        DeutschQuest.LOGGER.info("[rogue] hall terminal is now a crafting terminal");
    }

    // ------------------------------------------------------------------ rules for building inside

    /** Players may set blocks inside the hall (more barrels, cables) and take back what they set; the hall's own blocks stay. */
    public static boolean mayPlace(RogueData d, BlockPos pos) {
        return d.hallInterior != null && d.hallInterior.isInside(pos) && !isOriginal(d, pos);
    }

    public static boolean mayBreak(RogueData d, BlockPos pos) {
        return mayPlace(d, pos);
    }

    public static boolean isOriginal(RogueData d, BlockPos pos) {
        return d.hallBarrels.contains(pos) || pos.equals(d.hallConnector) || pos.equals(d.hallTerminal) || pos.equals(d.stations.get(Camp.HALL));
    }

    // ------------------------------------------------------------------ the hall's book

    static ItemStack wireless() {
        Item i = item(TS, "ts.wireless_terminal");
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    /** The advanced wireless terminal, already bound to the hall's terminal. */
    static ItemStack advanced(RogueData d) {
        Item i = item(TS, "ts.adv_wireless_terminal");
        if (i == null || d.hallTerminal == null) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(i);
        CompoundTag t = s.getOrCreateTag();
        t.putInt("BindX", d.hallTerminal.getX());
        t.putInt("BindY", d.hallTerminal.getY());
        t.putInt("BindZ", d.hallTerminal.getZ());
        t.putString("BindDim", Dims.CAMP.location().toString());
        return s;
    }

    private static boolean has(ServerPlayer p, Item item) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(item)) {
                return true;
            }
        }
        return false;
    }

    private static String price(int each, int n) {
        return (each * n) + " Münzen"; // always the real price; a test world may buy anyway, see {@link #can}
    }

    /** How many of {@code n} the coins pay for (the real figure, shown to the player). */
    private static int real(RogueData.Rec r, int each, int n) {
        return Math.min(n, each == 0 ? n : r.coins / each);
    }

    /** How many a click gets: in a test world all of them, whatever the coins (and nothing is charged). */
    private static int can(RogueData.Rec r, int each, int n) {
        return Settings.testMode ? n : real(r, each, n);
    }

    private static Component status(int real, int n) {
        if (Settings.testMode && real < n) {
            return Ui.yellow("Testmodus: Es geht trotzdem, ohne dass Münzen abgezogen werden.");
        }
        return real >= n ? Ui.green("Du kannst alle aufrüsten.") : real > 0 ? Ui.yellow("Du kannst " + real + " von " + n + " aufrüsten.") : Ui.red("Dir fehlen Münzen: Verkaufe Beute beim Händler.");
    }

    /** What is for sale in the hall's book, in the order of the cards, and what a click on each does. */
    public static void open(ServerPlayer p, RogueData d) {
        ServerLevel camp = Camp.level(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Stash.flush(p.server, d, r);
        if (camp != null && d.tier >= 2) {
            sophisticated(camp, d); // barrels set into the hall since the last visit
        }
        boolean tom = toms();
        boolean sss = Upgrades.available();
        List<Upgrades.Barrel> barrels = camp == null || !sss ? List.of() : Upgrades.scan(camp, d);
        int[] slots = Stash.slots(p.server);
        Panel.Builder b = Panel.of(Component.literal("Lagerbuch"))
                .sub(Component.literal("Münzen: " + r.coins).withStyle(ChatFormatting.GOLD))
                .text(Ui.white("Alles, was du sammelst, liegt in den Fässern dieser Halle: Beute, Einkäufe, Baumaterial. Das Terminal zeigt dir alles auf einmal. Mehr Platz? Stell weitere Fässer an die vorhandenen."))
                .text(Ui.gray("Belegt: " + slots[1] + " von " + slots[0] + " Plätzen" + (Stash.waiting(d, r) > 0 ? "  ·  " + Stash.waiting(d, r) + " Stapel warten auf Platz" : "")));
        if (!tom) {
            b.text(Ui.yellow("Tom's Simple Storage ist nicht installiert: Die Halle ist nur ein Schuppen mit Fässern."));
        }
        List<Runnable> act = new ArrayList<>();
        // 1. barrel tier
        if (sss && !barrels.isEmpty()) {
            int low = Upgrades.lowestTier(barrels, d.tier);
            if (low >= 0) {
                int n = Upgrades.countAtTier(barrels, low);
                int each = Upgrades.BARREL_PRICE[low + 1];
                int can = can(r, each, n);
                int real = real(r, each, n);
                Item up = item(SS, "copper_barrel");
                b.card(new ItemStack(up != null ? up : Items.BARREL), Ui.white("Fässer: " + Upgrades.TIER_NAMES[low] + " → " + Upgrades.TIER_NAMES[low + 1]),
                        Component.literal(price(each, n)).withStyle(real > 0 ? ChatFormatting.GOLD : ChatFormatting.RED), can > 0,
                        Ui.gray(n + " Fässer · " + each + " Münzen pro Fass · mehr Plätze und Upgradefächer; was drin liegt, bleibt."),
                        status(real, n));
                final int from = low;
                final int each2 = each;
                act.add(() -> buyTier(p, d, from, each2));
            } else {
                int top = Upgrades.allowed(d.tier);
                b.card(new ItemStack(item(SS, "copper_barrel") != null ? item(SS, "copper_barrel") : Items.BARREL), Ui.white("Fässer: " + Upgrades.TIER_NAMES[Math.min(top, 4)]), Ui.green("alle"), false,
                        Ui.gray(d.tier >= Camp.MAX_TIER ? "Besser geht es mit Diamant nicht mehr." : "Die nächste Stufe gibt es mit dem Ausbau des Lagers am Lagerfeuer."));
                act.add(null);
            }
            // 2. stack upgrades
            int lowS = Upgrades.lowestStack(barrels, d.tier);
            Item su = item(SS, "stack_upgrade_tier_1");
            if (lowS >= 0) {
                int n = Upgrades.countAtStack(barrels, lowS);
                int each = Upgrades.STACK_PRICE[lowS + 1];
                int can = can(r, each, n);
                int real = real(r, each, n);
                b.card(new ItemStack(su != null ? su : Items.CHEST), Ui.white("Stapel-Upgrade ×" + (1 << (lowS + 1)) + " in die Fässer"),
                        Component.literal(price(each, n)).withStyle(real > 0 ? ChatFormatting.GOLD : ChatFormatting.RED), can > 0,
                        Ui.gray(n + " Fässer · " + each + " Münzen pro Fass · jeder Platz fasst " + (1 << (lowS + 1)) + "-mal so viele Gegenstände."),
                        status(real, n));
                final int from = lowS;
                final int each2 = each;
                act.add(() -> buyStack(p, d, from, each2));
            } else {
                int top = Upgrades.allowed(d.tier);
                b.card(new ItemStack(su != null ? su : Items.CHEST), Ui.white("Stapel-Upgrade" + (top > 0 ? " ×" + (1 << top) : "")), top > 0 ? Ui.green("alle") : Ui.gray("ab Lagerstufe 2"), false,
                        Ui.gray(top > 0 ? (d.tier >= Camp.MAX_TIER ? "Mehr gibt es nicht." : "Die nächste Stufe gibt es mit dem Ausbau des Lagers.") : "Mit dem ersten Ausbau kommen bessere Fässer und Stapel-Upgrades."));
                act.add(null);
            }
        } else if (sss) {
            b.card(new ItemStack(Items.BARREL), Ui.white("Fässer"), Ui.gray("noch einfach"), false,
                    Ui.gray("Mit dem ersten Ausbau des Lagers (Lagerfeuer) werden sie zu Sophisticated-Storage-Fässern, die du hier aufrüsten kannst."));
            act.add(null);
        }
        // 3. the terminals
        Item ct = item(TS, "ts.crafting_terminal");
        if (tom) {
            b.card(new ItemStack(ct != null ? ct : Items.CRAFTING_TABLE), Ui.white("Handwerksterminal"), d.tier >= 3 ? Ui.green("steht") : Ui.gray("ab Lagerstufe 3"), false,
                    Ui.gray("Mit Lagerstufe 3 ersetzt es das Lagerterminal von selbst: Du baust aus allem, was in den Fässern liegt."));
            act.add(null);
            Item wl = item(TS, "ts.wireless_terminal");
            boolean w4 = d.tier >= 4;
            boolean okW = w4 && (Settings.testMode || r.coins >= Upgrades.WIRELESS_PRICE);
            b.card(new ItemStack(wl != null ? wl : Items.COMPASS), Ui.white("Funkterminal"), w4 ? Component.literal(price(Upgrades.WIRELESS_PRICE, 1)).withStyle(r.coins >= Upgrades.WIRELESS_PRICE ? ChatFormatting.GOLD : ChatFormatting.RED) : Ui.gray("ab Lagerstufe 4"), okW,
                    Ui.gray("Ein Terminal für die Hosentasche: Sieh ein Terminal an (bis 16 Blöcke weit) und benutze es."),
                    w4 && has(p, wl) ? Ui.yellow("Du trägst schon eins; ein verlorenes kannst du hier neu kaufen.") : Ui.gray(""));
            act.add(() -> buyTerminal(p, d, false));
            Item aw = item(TS, "ts.adv_wireless_terminal");
            boolean w5 = d.tier >= 5;
            boolean okA = w5 && (Settings.testMode || r.coins >= Upgrades.ADVANCED_PRICE);
            b.card(new ItemStack(aw != null ? aw : Items.ENDER_EYE), Ui.white("Fernterminal"), w5 ? Component.literal(price(Upgrades.ADVANCED_PRICE, 1)).withStyle(r.coins >= Upgrades.ADVANCED_PRICE ? ChatFormatting.GOLD : ChatFormatting.RED) : Ui.gray("ab Lagerstufe 5"), okA,
                    Ui.gray("Schon auf das Hallenterminal eingestellt. Es reicht über das ganze Lager, in anderen Dimensionen funktioniert es nicht."));
            act.add(() -> buyTerminal(p, d, true));
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < act.size() && act.get(i) != null) {
                act.get(i).run();
            }
        });
    }

    private static void buyTier(ServerPlayer p, RogueData d, int from, int each) {
        RogueData.Rec r = d.of(p.getUUID());
        ServerLevel camp = Camp.level(p.server);
        List<Upgrades.Barrel> all = Upgrades.scan(camp, d);
        int n = Upgrades.countAtTier(all, from);
        int can = can(r, each, n);
        if (can <= 0) {
            open(p, d);
            return;
        }
        int done = Upgrades.upgradeTier(p, camp, d, from, can);
        if (!Settings.testMode) {
            r.coins -= done * each;
        }
        d.setDirty();
        Ui.result(p, Component.literal(done > 0 ? "Fässer aufgerüstet" : "Das ging nicht").withStyle(done > 0 ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(Ui.white(done > 0 ? done + " von " + n + " Fässern sind jetzt " + Upgrades.TIER_NAMES[from + 1] + "-Fässer. Was darin lag, ist noch da." : "Kein Fass ließ sich aufrüsten. Es wurde nichts berechnet."),
                        Ui.gray(done > 0 && !Settings.testMode ? "Bezahlt: " + (done * each) + " Münzen · übrig: " + r.coins : "")), () -> open(p, d));
    }

    private static void buyStack(ServerPlayer p, RogueData d, int from, int each) {
        RogueData.Rec r = d.of(p.getUUID());
        ServerLevel camp = Camp.level(p.server);
        List<Upgrades.Barrel> all = Upgrades.scan(camp, d);
        int n = Upgrades.countAtStack(all, from);
        int can = can(r, each, n);
        if (can <= 0) {
            open(p, d);
            return;
        }
        int done = Upgrades.upgradeStack(camp, d, from, can);
        if (!Settings.testMode) {
            r.coins -= done * each;
        }
        d.setDirty();
        Ui.result(p, Component.literal(done > 0 ? "Stapel-Upgrade eingebaut" : "Das ging nicht").withStyle(done > 0 ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(Ui.white(done > 0 ? done + " von " + n + " Fässern fassen jetzt je Platz " + (1 << (from + 1)) + "-mal so viel." : "Kein Fass hatte Platz für das Upgrade. Es wurde nichts berechnet."),
                        Ui.gray(done > 0 && !Settings.testMode ? "Bezahlt: " + (done * each) + " Münzen · übrig: " + r.coins : "")), () -> open(p, d));
    }

    private static void buyTerminal(ServerPlayer p, RogueData d, boolean advanced) {
        RogueData.Rec r = d.of(p.getUUID());
        int cost = advanced ? Upgrades.ADVANCED_PRICE : Upgrades.WIRELESS_PRICE;
        if (d.tier < (advanced ? 5 : 4) || (!Settings.testMode && r.coins < cost)) {
            open(p, d);
            return;
        }
        ItemStack s = advanced ? advanced(d) : wireless();
        if (s.isEmpty()) {
            open(p, d);
            return;
        }
        if (!Settings.testMode) {
            r.coins -= cost;
        }
        d.setDirty();
        Stash.give(p, s.copy());
        Ui.summary(p, Component.literal("Gekauft").withStyle(ChatFormatting.GREEN), Ui.aqua("Aus dem Lagerbuch"),
                List.of(Ui.white("Das Gerät liegt in deinem Inventar." + (advanced ? " Es ist auf das Hallenterminal eingestellt." : ""))), List.of(s), Ui.green(""), () -> open(p, d));
    }
}
