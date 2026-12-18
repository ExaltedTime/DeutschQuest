package dev.deutschquest.rogue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Everything the roguelite layer remembers: the camp (tier, station positions, built or not) and, per player, the stash, the loadout, the inventory
 * left behind during a mission, Wissen (knowledge points), researched enchantments and intel, and the mission in progress.
 * Items are stored as NBT lists so that nothing depends on a registry staying the same.
 */
public final class RogueData extends SavedData {
    public static final int FORMAT = 1;

    public int tier = 1;
    public boolean built;
    public int builtTier;
    /** Which layout of the camp is built (the layout changed in 4.3.0 and is rebuilt once). */
    public int campVersion;
    /** The layout version for which the camp was last cleared of creatures that wandered in before spawns were blocked there. */
    public int sweepVersion;
    /** The storage hall (Tom's Storage network): its barrels, connector, terminal and the box in which players may add barrels. */
    public final java.util.List<BlockPos> hallBarrels = new java.util.ArrayList<>();
    public BlockPos hallConnector;
    public BlockPos hallTerminal;
    /** Where the shopkeeper stands and which way they look. */
    public BlockPos shopNpc;
    public float shopYaw;
    public int hallFacing; // horizontal index of the direction the terminal points (toward the connector)
    public net.minecraft.world.level.levelgen.structure.BoundingBox hallInterior;
    /** Items of the old hall that were lying in barrels when the camp was rebuilt: they go back into the new hall's barrels (see {@link Stash}). */
    public ListTag rescue = new ListTag();
    /** The camp's floating labels (see {@link Labels}): key, position, text. */
    public ListTag labels = new ListTag();
    /** Whether this world is a test world: 0 not decided yet, 1 yes (it was created in creative mode), 2 no. Decided once, when the mod first meets the world (see {@link TestMode}). */
    public int testWorld;
    public long runCounter;
    public long offerSeed = 1;
    public final Map<String, BlockPos> stations = new LinkedHashMap<>();
    public final Map<UUID, Rec> players = new HashMap<>();
    /** The campaign: leads, clues, flags, residents and the records of lost equipment (see {@link dev.deutschquest.campaign.CampaignState}). */
    public dev.deutschquest.campaign.CampaignState campaign = new dev.deutschquest.campaign.CampaignState();

    /** One player's roguelite record. */
    public static final class Rec {
        public int wissen;
        /** Münzen from the shop. */
        public int coins;
        /** Not used any more (the hall's upgrades are bought now); kept so that old saves load. */
        public int kits;
        public int terminals;
        /** The old personal stash (before 4.4.0, when the hall became the only storage): what is in it moves into the hall's barrels. The loadout is an item list with a "Slot" byte. */
        public ListTag stash = new ListTag();
        public ListTag loadout = new ListTag();
        /** What the player carried when the expedition started (all of it, including armour and off hand), restored when it ends. */
        public ListTag away = new ListTag();
        public final Set<String> known = new LinkedHashSet<>();
        /** The enchantment being researched (empty if none) and the game time at which it is done. */
        public String researching = "";
        public long researchReady;
        /** Enchantments carried on an expedition: only these can be researched. Value: translation key of the first item they were seen on. */
        public final Map<String, String> experienced = new LinkedHashMap<>();
        /** Intel level (0..3) per structure id. */
        public final Map<String, Integer> intel = new HashMap<>();
        public String mission = "";
        /** State of the open expedition (empty if none), so it can be taken up again after leaving the game. */
        public CompoundTag run = new CompoundTag();
        public boolean starterGiven;
        public int runs;
        public int wins;
        public int deaths;
        public boolean campSpawnDone;
        public boolean migrated;
        /** How many wolves the player has at the kennel (they come along on expeditions, see {@link Companions}). */
        public int wolves;
        /** How many of them are on the expedition that is open now (they are counted again when it ends). */
        public int wolvesAway;
    }

    public static RogueData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RogueData::fromNbt, RogueData::new, "deutschquest_rogue");
    }

    public Rec of(UUID id) {
        setDirty();
        return players.computeIfAbsent(id, k -> new Rec());
    }

    public static RogueData fromNbt(CompoundTag n) {
        RogueData d = new RogueData();
        d.tier = Math.max(1, n.getInt("tier"));
        d.built = n.getBoolean("built");
        d.builtTier = n.getInt("builtTier");
        d.campVersion = n.getInt("campVersion");
        d.sweepVersion = n.getInt("sweepVersion");
        d.testWorld = n.getInt("testWorld");
        for (long l : n.getLongArray("hallBarrels")) {
            d.hallBarrels.add(BlockPos.of(l));
        }
        if (n.contains("hallConnector")) {
            d.hallConnector = BlockPos.of(n.getLong("hallConnector"));
        }
        if (n.contains("hallTerminal")) {
            d.hallTerminal = BlockPos.of(n.getLong("hallTerminal"));
        }
        d.hallFacing = n.getInt("hallFacing");
        if (n.contains("shopNpc")) {
            d.shopNpc = BlockPos.of(n.getLong("shopNpc"));
        }
        d.shopYaw = n.getFloat("shopYaw");
        int[] hi = n.getIntArray("hallInterior");
        if (hi.length == 6) {
            d.hallInterior = new net.minecraft.world.level.levelgen.structure.BoundingBox(hi[0], hi[1], hi[2], hi[3], hi[4], hi[5]);
        }
        d.rescue = n.getList("rescue", Tag.TAG_COMPOUND);
        d.labels = n.getList("labels", Tag.TAG_COMPOUND);
        d.runCounter = n.getLong("runCounter");
        d.offerSeed = n.contains("offerSeed") ? n.getLong("offerSeed") : 1;
        if (n.contains("campaign")) {
            d.campaign = dev.deutschquest.campaign.CampaignState.load(n.getCompound("campaign"));
        }
        CompoundTag st = n.getCompound("stations");
        for (String k : st.getAllKeys()) {
            int[] a = st.getIntArray(k);
            if (a.length == 3) {
                d.stations.put(k, new BlockPos(a[0], a[1], a[2]));
            }
        }
        for (Tag el : n.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) el;
            Rec r = new Rec();
            r.wissen = c.getInt("wissen");
            r.coins = c.getInt("coins");
            r.kits = c.getInt("kits");
            r.terminals = c.getInt("terminals");
            r.stash = c.getList("stash", Tag.TAG_COMPOUND);
            r.loadout = c.getList("loadout", Tag.TAG_COMPOUND);
            r.away = c.getList("away", Tag.TAG_COMPOUND);
            for (Tag s : c.getList("known", Tag.TAG_STRING)) {
                r.known.add(s.getAsString());
            }
            r.researching = c.getString("researching");
            r.researchReady = c.getLong("researchReady");
            CompoundTag ex = c.getCompound("experienced");
            for (String k : ex.getAllKeys()) {
                r.experienced.put(k, ex.getString(k));
            }
            CompoundTag in = c.getCompound("intel");
            for (String k : in.getAllKeys()) {
                r.intel.put(k, in.getInt(k));
            }
            r.mission = c.getString("mission");
            r.run = c.getCompound("run");
            r.starterGiven = c.getBoolean("starterGiven");
            r.runs = c.getInt("runs");
            r.wins = c.getInt("wins");
            r.deaths = c.getInt("deaths");
            r.campSpawnDone = c.getBoolean("campSpawnDone");
            r.migrated = c.getBoolean("migrated");
            r.wolves = c.getInt("wolves");
            r.wolvesAway = c.getInt("wolvesAway");
            d.players.put(c.getUUID("uuid"), r);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag n) {
        n.putInt("format", FORMAT);
        n.putInt("tier", tier);
        n.putBoolean("built", built);
        n.putInt("builtTier", builtTier);
        n.putInt("campVersion", campVersion);
        n.putInt("sweepVersion", sweepVersion);
        n.putInt("testWorld", testWorld);
        n.putLongArray("hallBarrels", hallBarrels.stream().mapToLong(BlockPos::asLong).toArray());
        if (hallConnector != null) {
            n.putLong("hallConnector", hallConnector.asLong());
        }
        if (hallTerminal != null) {
            n.putLong("hallTerminal", hallTerminal.asLong());
        }
        n.putInt("hallFacing", hallFacing);
        if (shopNpc != null) {
            n.putLong("shopNpc", shopNpc.asLong());
        }
        n.putFloat("shopYaw", shopYaw);
        if (hallInterior != null) {
            n.putIntArray("hallInterior", new int[] {hallInterior.minX(), hallInterior.minY(), hallInterior.minZ(), hallInterior.maxX(), hallInterior.maxY(), hallInterior.maxZ()});
        }
        n.put("rescue", rescue);
        n.put("labels", labels);
        n.putLong("runCounter", runCounter);
        n.putLong("offerSeed", offerSeed);
        n.put("campaign", campaign.save());
        CompoundTag st = new CompoundTag();
        stations.forEach((k, v) -> st.putIntArray(k, new int[] {v.getX(), v.getY(), v.getZ()}));
        n.put("stations", st);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Rec> e : players.entrySet()) {
            Rec r = e.getValue();
            CompoundTag c = new CompoundTag();
            c.putUUID("uuid", e.getKey());
            c.putInt("wissen", r.wissen);
            c.putInt("coins", r.coins);
            c.putInt("kits", r.kits);
            c.putInt("terminals", r.terminals);
            c.put("stash", r.stash);
            c.put("loadout", r.loadout);
            c.put("away", r.away);
            ListTag known = new ListTag();
            r.known.forEach(s -> known.add(StringTag.valueOf(s)));
            c.put("known", known);
            c.putString("researching", r.researching);
            c.putLong("researchReady", r.researchReady);
            CompoundTag ex = new CompoundTag();
            r.experienced.forEach(ex::putString);
            c.put("experienced", ex);
            CompoundTag in = new CompoundTag();
            r.intel.forEach(in::putInt);
            c.put("intel", in);
            c.putString("mission", r.mission);
            c.put("run", r.run);
            c.putBoolean("starterGiven", r.starterGiven);
            c.putInt("runs", r.runs);
            c.putInt("wins", r.wins);
            c.putInt("deaths", r.deaths);
            c.putBoolean("campSpawnDone", r.campSpawnDone);
            c.putBoolean("migrated", r.migrated);
            c.putInt("wolves", r.wolves);
            c.putInt("wolvesAway", r.wolvesAway);
            list.add(c);
        }
        n.put("players", list);
        return n;
    }
}
