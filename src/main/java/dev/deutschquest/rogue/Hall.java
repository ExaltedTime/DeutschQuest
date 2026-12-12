package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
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
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The storage hall: a real building in the camp with a wall of barrels, Tom's Storage's inventory connector (it joins every barrel that touches the wall) and a storage
 * terminal on it. Players add barrels by simply setting them against the others. It grows with the camp: Sophisticated Storage barrels and their upgrades (tier 2), the
 * crafting terminal (tier 3), the wireless terminal (tier 4) and the advanced wireless terminal with a beacon behind the hall (tier 5, it does not work in other dimensions).
 * Everything of the two storage mods is looked up by name, so without them the hall is just a shed with barrels.
 */
public final class Hall {
    /** The hall: footprint x 19..29, z 8..16, the door in the west wall (x 19), the barrel wall against the east wall. */
    public static final int X0 = 19;
    public static final int X1 = 29;
    public static final int Z0 = 8;
    public static final int Z1 = 16;
    public static final int ZC = 12;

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

    /** Builds the hall (tier 1): shell, barrel wall, connector, terminal, lectern with the hall's book. */
    static void build(ServerLevel l, RogueData d) {
        // clear
        for (int x = X0 - 2; x <= X1 + 5; x++) {
            for (int z = Z0 - 2; z <= Z1 + 2; z++) {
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
        BlockPos sp = new BlockPos(X0 + 2, fy + 3, Z0 + 1);
        l.setBlock(sp, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH), 2);
        BlockEntity be = l.getBlockEntity(sp);
        if (be instanceof SignBlockEntity sign) {
            SignText t = new SignText().setMessage(0, Component.literal("Lagerhalle")).setMessage(1, Component.literal("Fässer & Funk")).setMessage(2, Component.literal("Lagerbuch"));
            sign.setText(t, true);
            sign.setChanged();
        }
        d.setDirty();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState with(BlockState s, String prop, Comparable value) {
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
                case 5 -> beacon(l, d);
                default -> { }
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("[rogue] the storage hall could not be upgraded for tier {}: {}", tier, e.toString());
        }
    }

    /** Tier 2: the hall's barrels become Sophisticated Storage barrels (what is inside stays); barrels the players added are left alone. */
    private static void sophisticated(ServerLevel l, RogueData d) {
        Block ss = block(SS, "barrel");
        if (ss == null) {
            DeutschQuest.LOGGER.info("[rogue] Sophisticated Storage is not installed: the hall keeps its plain barrels");
            return;
        }
        int n = 0;
        for (BlockPos p : d.hallBarrels) {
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

    /** Tier 5: a small beacon pyramid behind the hall. It is what lets the advanced wireless terminal reach the hall from anywhere in the camp (but not from other dimensions). */
    private static void beacon(ServerLevel l, RogueData d) {
        int cx = X1 + 3;
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = ZC - 1; z <= ZC + 1; z++) {
                l.setBlock(new BlockPos(x, Camp.GROUND, z), st(Blocks.IRON_BLOCK), 2);
            }
        }
        l.setBlock(new BlockPos(cx, Camp.GROUND + 1, ZC), st(Blocks.BEACON), 2);
        for (int[] c : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
            BlockPos p = new BlockPos(cx + c[0], Camp.GROUND + 1, ZC + c[1]);
            l.setBlock(p, st(Blocks.SPRUCE_FENCE), 2);
            l.setBlock(p.above(), st(Blocks.LANTERN), 2);
        }
    }

    // ------------------------------------------------------------------ rules for building inside

    /** Players may set blocks inside the hall (more barrels, cables) and take back what they set; the hall's own blocks stay. */
    public static boolean mayPlace(RogueData d, BlockPos pos) {
        return d.hallInterior != null && d.hallInterior.isInside(pos) && !isOriginal(d, pos);
    }

    public static boolean mayBreak(RogueData d, BlockPos pos) {
        return mayPlace(d, pos);
    }

    static boolean isOriginal(RogueData d, BlockPos pos) {
        return d.hallBarrels.contains(pos) || pos.equals(d.hallConnector) || pos.equals(d.hallTerminal) || pos.equals(d.stations.get(Camp.HALL));
    }

    // ------------------------------------------------------------------ the hall's book

    private static Item upgradeFor(int tier) {
        return switch (tier) {
            case 2 -> item(SS, "basic_to_copper_tier_upgrade");
            case 3 -> item(SS, "copper_to_iron_tier_upgrade");
            case 4 -> item(SS, "iron_to_gold_tier_upgrade");
            case 5 -> item(SS, "gold_to_diamond_tier_upgrade");
            default -> null;
        };
    }

    private static Item stackUpgradeFor(int tier) {
        return tier >= 2 && tier <= 5 ? item(SS, "stack_upgrade_tier_" + (tier - 1)) : null;
    }

    /** What a claimed kit holds for this tier (empty if the storage mods are not installed). */
    static List<ItemStack> kit(RogueData d, int tier) {
        List<ItemStack> out = new ArrayList<>();
        Item up = upgradeFor(tier);
        if (up != null) {
            out.add(new ItemStack(up, Math.max(1, d.hallBarrels.size())));
        }
        Item st = stackUpgradeFor(tier);
        if (st != null) {
            out.add(new ItemStack(st, 2));
        }
        return out;
    }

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

    private static void hand(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    public static void open(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        boolean tom = toms();
        boolean sss = block(SS, "barrel") != null;
        Panel.Builder b = Panel.of(Component.literal("Lagerhalle"))
                .sub(Ui.aqua("Lagerstufe " + d.tier))
                .text(Ui.white("An der Rückwand der Halle liegen Fässer. Der Verbinder in ihrer Mitte fasst alle Fässer zusammen, die einander berühren; am Terminal siehst du alles auf einmal."))
                .text(Ui.gray("Mehr Platz: stell weitere Fässer einfach an die vorhandenen. Mit dem Lager-Ausbau kommen bessere Fässer und Geräte dazu."));
        if (!tom) {
            b.text(Ui.yellow("Tom's Simple Storage ist nicht installiert: Die Halle bleibt ein Schuppen mit Fässern."));
        }
        // one card per tier: what it brings and, if it can be picked up, how
        b.card(Ui.icon(Items.BARREL), Ui.white("Stufe 1 · Fässer, Verbinder, Terminal"), Ui.green("steht"), false,
                Ui.gray("Neun Fässer, der Inventarverbinder und das Lagerterminal."));
        for (int t = 2; t <= 5; t++) {
            boolean there = d.tier >= t;
            String name;
            ItemStack icon;
            String desc;
            Component tag;
            switch (t) {
                case 2 -> {
                    name = "Stufe 2 · Sophisticated-Fässer";
                    icon = new ItemStack(upgradeFor(2) != null ? upgradeFor(2) : Items.IRON_INGOT);
                    desc = sss ? "Die Fässer der Halle werden zu Sophisticated-Storage-Fässern. Der Aufrüstsatz bringt Stufen-Upgrades für Fässer und Stapel."
                            : "Sophisticated Storage ist nicht installiert.";
                    tag = !there ? Ui.gray("ab Lagerstufe 2") : (r.kits & (1 << t)) != 0 ? Ui.gray("abgeholt") : Ui.green("abholen");
                }
                case 3 -> {
                    name = "Stufe 3 · Handwerksterminal";
                    icon = new ItemStack(item(TS, "ts.crafting_terminal") != null ? item(TS, "ts.crafting_terminal") : Items.CRAFTING_TABLE);
                    desc = "Das Lagerterminal wird zum Handwerksterminal: Du baust aus allem, was im Lager liegt. Der Aufrüstsatz bringt die nächsten Upgrades.";
                    tag = !there ? Ui.gray("ab Lagerstufe 3") : (r.kits & (1 << t)) != 0 ? Ui.gray("abgeholt") : Ui.green("abholen");
                }
                case 4 -> {
                    name = "Stufe 4 · Funkterminal";
                    icon = new ItemStack(item(TS, "ts.wireless_terminal") != null ? item(TS, "ts.wireless_terminal") : Items.COMPASS);
                    desc = "Ein Funkterminal für die Hosentasche: Sieh ein Terminal an (bis 16 Blöcke) und benutze es. Der Aufrüstsatz bringt die nächsten Upgrades.";
                    tag = !there ? Ui.gray("ab Lagerstufe 4") : Ui.green("abholen");
                }
                default -> {
                    name = "Stufe 5 · Fernterminal";
                    icon = new ItemStack(item(TS, "ts.adv_wireless_terminal") != null ? item(TS, "ts.adv_wireless_terminal") : Items.ENDER_EYE);
                    desc = "Ein weites Funkterminal, schon auf das Hallenterminal eingestellt. Ein Leuchtfeuer hinter der Halle gibt ihm im ganzen Lager Reichweite. In anderen Dimensionen funktioniert es nicht.";
                    tag = !there ? Ui.gray("ab Lagerstufe 5") : Ui.green("abholen");
                }
            }
            b.card(icon, Ui.white(name), tag, there, Ui.gray(desc));
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 1 && i <= 4) {
                claim(p, d, i + 1);
            }
        });
    }

    private static void claim(ServerPlayer p, RogueData d, int tier) {
        RogueData.Rec r = d.of(p.getUUID());
        if (d.tier < tier) {
            open(p, d);
            return;
        }
        List<ItemStack> given = new ArrayList<>();
        boolean kitDone = (r.kits & (1 << tier)) != 0;
        if (!kitDone && tier >= 2) {
            List<ItemStack> k = kit(d, tier);
            if (!k.isEmpty()) {
                given.addAll(k);
            }
            r.kits |= 1 << tier;
        }
        if (tier == 4) {
            ItemStack w = wireless();
            if (!w.isEmpty() && !has(p, w.getItem())) {
                given.add(w);
            }
        }
        if (tier == 5) {
            ItemStack a = advanced(d);
            if (!a.isEmpty() && !has(p, a.getItem())) {
                given.add(a);
            }
        }
        d.setDirty();
        for (ItemStack s : given) {
            hand(p, s.copy());
        }
        if (given.isEmpty()) {
            Ui.result(p, Component.literal("Nichts zu holen").withStyle(ChatFormatting.YELLOW),
                    List.of(Ui.white(kitDone ? "Das hast du schon abgeholt. Geräte, die du verlierst, bekommst du hier erst wieder, wenn du keins mehr hast." : "Dafür gibt es nichts, solange die Mods fehlen.")), () -> open(p, d));
            return;
        }
        Ui.summary(p, Component.literal("Abgeholt").withStyle(ChatFormatting.GREEN), Ui.aqua("Aus dem Lagerbuch"), List.of(Ui.white("Die Sachen liegen in deinem Inventar. Fässer der Halle rüstest du mit den Upgrades auf: Upgrade in der Hand, Rechtsklick auf das Fass.")),
                given, Ui.green(""), () -> open(p, d));
    }

    private static boolean has(ServerPlayer p, Item item) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(item)) {
                return true;
            }
        }
        return false;
    }
}
