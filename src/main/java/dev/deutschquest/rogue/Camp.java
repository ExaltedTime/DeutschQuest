package dev.deutschquest.rogue;

import java.util.List;
import java.util.Optional;

import dev.deutschquest.DeutschQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.block.entity.SignText;

/**
 * The base camp: a flat dimension of its own with a prebuilt core (stations, palisade, plaza) that grows with each tier, a protected core and free building land around it.
 * The stations are ordinary blocks (lectern, smithing table, ...) found again by position, so no other assets are needed.
 */
public final class Camp {
    public static final int CORE = 15;
    public static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
    public static final BlockPos SPAWN = new BlockPos(0, 65, 4);
    /** Centre of the Prüfstand hut. */
    public static final BlockPos BENCH = new BlockPos(34, 64, 0);

    public static final String RESEARCH = "forschung";
    public static final String ARMORY = "ruestkammer";
    public static final String BOARD = "einsatztafel";
    public static final String STASH = "lager";
    public static final String UPGRADE = "ausbau";
    public static final String INFIRMARY = "lazarett";
    public static final String WORKSHOP = "werkstatt";
    public static final String BEACON = "peilstation";
    public static final String BENCH_DESK = "pruefstand";

    private Camp() {}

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
        if (!d.built || d.builtTier < d.tier) {
            build(camp, d);
        }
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
                .text(Component.literal("Rüstkammer (Schmiedetisch): Was hier liegt, nimmst du auf die Expedition mit. Nur das geht mit, und nur das kann verloren gehen. Ein erstes Set liegt schon bereit.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Lager (Fass): Hier ist alles sicher, auch wenn du stirbst. Beute aus gelungenen Expeditionen landet hier.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Einsatztafel (Kartentisch): Such dir einen Auftrag aus. Du kehrst über den Rückholstein zurück, erst dort ist die Beute sicher.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .text(Component.literal("Forschungstisch (Lesepult): Auf Deutsch zu Akten antworten und Verzauberungen erklären. Das bringt Aufklärung und Wissen, mit dem du das Lager ausbaust.").withStyle(net.minecraft.ChatFormatting.WHITE))
                .button("Los geht's", 1).build();
        dev.deutschquest.Net.panel(p, pn, i -> { });
    }

    // ------------------------------------------------------------------ building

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

    private static void station(ServerLevel l, RogueData d, String name, int x, int z, Block b, String... signLines) {
        set(l, x, 65, z, b);
        d.stations.put(name, new BlockPos(x, 65, z));
        BlockPos sp = new BlockPos(x, 65, z + 1);
        l.setBlock(sp, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0), 2);
        BlockEntity be = l.getBlockEntity(sp);
        if (be instanceof SignBlockEntity sign) {
            SignText t = new SignText();
            for (int i = 0; i < Math.min(4, signLines.length); i++) {
                t = t.setMessage(i, Component.literal(signLines[i]));
            }
            sign.setText(t, true);
            sign.setChanged();
        }
    }

    /** A small hut: floor, walls with a door gap on the south side, roof. Interior is clear. */
    private static void hut(ServerLevel l, int x1, int z1, int x2, int z2, Block wall, Block roof) {
        fill(l, x1, 64, z1, x2, 64, z2, Blocks.SPRUCE_PLANKS);
        fill(l, x1, 65, z1, x2, 67, z2, Blocks.AIR);
        for (int y = 65; y <= 67; y++) {
            fill(l, x1, y, z1, x2, y, z1, wall);
            fill(l, x1, y, z2, x2, y, z2, wall);
            fill(l, x1, y, z1, x1, y, z2, wall);
            fill(l, x2, y, z1, x2, y, z2, wall);
        }
        int mx = (x1 + x2) / 2;
        fill(l, mx, 65, z2, mx, 66, z2, Blocks.AIR); // door gap on the +z side
        fill(l, x1 - 1, 68, z1 - 1, x2 + 1, 68, z2 + 1, roof);
        set(l, x1, 67, z1, Blocks.LANTERN);
    }

    public static void build(ServerLevel l, RogueData d) {
        DeutschQuest.LOGGER.info("[rogue] building camp up to tier {}", d.tier);
        int from = d.built ? d.builtTier + 1 : 1;
        for (int t = from; t <= d.tier; t++) {
            buildTier(l, d, t);
        }
        d.built = true;
        d.builtTier = d.tier;
        d.setDirty();
    }

    private static void buildTier(ServerLevel l, RogueData d, int tier) {
        // make sure every chunk of the work area exists
        for (int cx = -3; cx <= 4; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                l.getChunk(cx, cz);
            }
        }
        if (tier == 1) {
            // plaza and palisade
            fill(l, -CORE, 64, -CORE, CORE, 64, CORE, Blocks.COBBLESTONE);
            for (int x = -CORE; x <= CORE; x++) {
                for (int z = -CORE; z <= CORE; z++) {
                    if (((x * 7 + z * 13) & 3) == 0) {
                        set(l, x, 64, z, Blocks.STONE_BRICKS);
                    } else if (((x + z) & 5) == 1) {
                        set(l, x, 64, z, Blocks.MOSSY_COBBLESTONE);
                    }
                }
            }
            fill(l, -CORE - 1, 65, -CORE - 1, CORE + 1, 68, CORE + 1, Blocks.AIR);
            for (int i = -CORE; i <= CORE; i++) {
                for (int[] p : new int[][] {{i, -CORE}, {i, CORE}, {-CORE, i}, {CORE, i}}) {
                    boolean gate = Math.abs(i) <= 1;
                    if (!gate) {
                        set(l, p[0], 65, p[1], Blocks.SPRUCE_FENCE);
                        if (i % 4 == 0) {
                            fill(l, p[0], 65, p[1], p[0], 66, p[1], Blocks.SPRUCE_LOG);
                            set(l, p[0], 67, p[1], Blocks.LANTERN);
                        }
                    }
                }
            }
            // camp fire and benches around it
            set(l, 0, 65, 0, Blocks.CAMPFIRE);
            for (int[] p : new int[][] {{-2, 0}, {2, 0}, {0, -2}}) {
                set(l, p[0], 65, p[1], Blocks.SPRUCE_STAIRS);
            }
            station(l, d, RESEARCH, -8, -7, Blocks.LECTERN, "Forschungs-", "tisch", "", "Mission & Wissen");
            station(l, d, ARMORY, 8, -7, Blocks.SMITHING_TABLE, "Rüstkammer", "", "Ausrüstung", "wählen");
            station(l, d, BOARD, 0, -11, Blocks.CARTOGRAPHY_TABLE, "Einsatztafel", "", "Aufträge", "annehmen");
            station(l, d, STASH, -8, 7, Blocks.BARREL, "Lager", "", "Deine Vorräte", "sind hier sicher");
            station(l, d, UPGRADE, 8, 7, Blocks.STONECUTTER, "Ausbau", "", "Das Lager", "erweitern");
            // Prüfstand: a hut a little way east of the palisade, joined by a path
            fill(l, CORE + 1, 64, 0, BENCH.getX() - 6, 64, 0, Blocks.GRAVEL);
            hut(l, BENCH.getX() - 5, -5, BENCH.getX() + 5, 5, Blocks.OAK_PLANKS, Blocks.SPRUCE_SLAB);
            station(l, d, BENCH_DESK, BENCH.getX(), 0, Blocks.LECTERN, "Prüfstand", "", "Sprachmodell", "ausprobieren");
        }
        if (tier == 2) {
            hut(l, -12, -12, -6, -9, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB);
            station(l, d, INFIRMARY, -9, -11, Blocks.BREWING_STAND, "Lazarett", "", "Heilt vor", "dem Aufbruch");
        }
        if (tier == 3) {
            hut(l, 6, -12, 12, -9, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB);
            station(l, d, WORKSHOP, 9, -11, Blocks.GRINDSTONE, "Werkstatt", "", "Repariert die", "Ausrüstung");
        }
        if (tier == 4) {
            fill(l, -3, 65, 10, 3, 66, 12, Blocks.STONE_BRICKS);
            station(l, d, BEACON, 0, 13, Blocks.LODESTONE, "Peilstation", "", "Jeder Einsatz", "bekommt einen Kompass");
        }
        // lanterns on the palisade posts grow with the tier (a small visible sign of progress)
        for (int i = -CORE + 2; i <= CORE - 2; i += 4) {
            if (tier >= 2) {
                set(l, i, 68, -CORE, Blocks.LANTERN);
            }
            if (tier >= 3) {
                set(l, i, 68, CORE, Blocks.LANTERN);
            }
        }
        d.setDirty();
    }

    // ------------------------------------------------------------------ rules

    public static boolean inCore(BlockPos p) {
        return Math.abs(p.getX()) <= CORE + 1 && Math.abs(p.getZ()) <= CORE + 1
                || p.getX() >= BENCH.getX() - 6 && p.getX() <= BENCH.getX() + 6 && Math.abs(p.getZ()) <= 6 && p.getY() >= 63;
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

    /** Which station, if any, the block at this position is. */
    public static String stationAt(RogueData d, BlockPos pos) {
        for (var e : d.stations.entrySet()) {
            if (e.getValue().equals(pos)) {
                return e.getKey();
            }
        }
        return null;
    }
}
