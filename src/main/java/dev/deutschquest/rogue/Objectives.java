package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.campaign.Families;
import dev.deutschquest.campaign.Family;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The jobs of an expedition (see docs/CAMPAIGN.md): recover, rescue, hunt, investigate, destroy, activate, defend and extract. Each is placed in the arena when the
 * expedition is set up, tracked while it runs, and checked by the server at the extraction stone. Nothing here asks the player a question; nothing is decided by the client.
 */
final class Objectives {
    private Objectives() {}

    static final String RUN = "dq_run";
    static final String KEY = "dq_key";

    /** One job of the expedition. */
    static final class Obj {
        final String type;
        final String key;
        int count;
        final boolean optional;
        /** Where in the structure a recovered item is hidden (see {@link StructureChests}); empty = any container; {@code own} = a chest of our own (only when a data file asks). */
        String where = "";
        int progress;
        boolean done;
        boolean failed;
        int timer;
        int waves;
        /** Units that found no container in the structure (set while the arena is being built; see {@link #setup}). */
        int missing;
        final List<BlockPos> pos = new ArrayList<>();
        final List<UUID> ids = new ArrayList<>();

        Obj(String type, String key, int count, boolean optional) {
            this.type = type;
            this.key = key;
            this.count = count;
            this.optional = optional;
        }

        CompoundTag save() {
            CompoundTag n = new CompoundTag();
            n.putString("type", type);
            n.putString("key", key);
            n.putInt("count", count);
            n.putBoolean("optional", optional);
            n.putString("where", where);
            n.putInt("progress", progress);
            n.putBoolean("done", done);
            n.putBoolean("failed", failed);
            n.putInt("timer", timer);
            n.putInt("waves", waves);
            n.putLongArray("pos", pos.stream().mapToLong(BlockPos::asLong).toArray());
            ListTag l = new ListTag();
            ids.forEach(u -> l.add(NbtUtils.createUUID(u)));
            n.put("ids", l);
            return n;
        }

        static Obj load(CompoundTag n) {
            Obj o = new Obj(n.getString("type"), n.getString("key"), Math.max(1, n.getInt("count")), n.getBoolean("optional"));
            o.where = n.getString("where");
            o.progress = n.getInt("progress");
            o.done = n.getBoolean("done");
            o.failed = n.getBoolean("failed");
            o.timer = n.getInt("timer");
            o.waves = n.getInt("waves");
            for (long l : n.getLongArray("pos")) {
                o.pos.add(BlockPos.of(l));
            }
            for (Tag t : n.getList("ids", Tag.TAG_INT_ARRAY)) {
                o.ids.add(NbtUtils.loadUUID(t));
            }
            return o;
        }
    }

    // ------------------------------------------------------------------ names

    /** Items that must be carried to the extraction stone: key, item, German name. */
    private static final Map<String, Object[]> TAGGED = Map.ofEntries(
            Map.entry("manifest", new Object[] {Items.PAPER, "Anforderungsliste"}), Map.entry("stock", new Object[] {Items.HAY_BLOCK, "Gestohlener Vorrat"}),
            Map.entry("cargo", new Object[] {Items.BARREL, "Markiertes Frachtstück"}), Map.entry("recipe", new Object[] {Items.PAPER, "Rezeptur"}),
            Map.entry("notes", new Object[] {Items.PAPER, "Forschungsnotizen"}), Map.entry("orders", new Object[] {Items.PAPER, "Versiegelte Befehle"}),
            Map.entry("records", new Object[] {Items.PAPER, "Aufzeichnungen"}), Map.entry("ledger", new Object[] {Items.BOOK, "Hauptbuch des Kommandanten"}),
            Map.entry("specimen", new Object[] {Items.GLASS_BOTTLE, "Probe"}), Map.entry("tools", new Object[] {Items.IRON_PICKAXE, "Bergbauwerkzeug"}),
            Map.entry("diary", new Object[] {Items.BOOK, "Tagebuch eines Patienten"}), Map.entry("relic", new Object[] {Items.CLAY_BALL, "Fundstück"}),
            Map.entry("cache", new Object[] {Items.BARREL, "Markierter Vorrat"}), Map.entry("plan", new Object[] {Items.PAPER, "Bauplan"}),
            Map.entry("component", new Object[] {Items.OBSIDIAN, "Portalbauteil"}), Map.entry("survey", new Object[] {Items.COMPASS, "Vermessungskern"}), Map.entry("sample", new Object[] {Items.GLASS_BOTTLE, "Markierte Probe"}),
            Map.entry("echo", new Object[] {Items.ECHO_SHARD, "Sculk-Probe"}), Map.entry("instrument", new Object[] {Items.SPYGLASS, "Messinstrument"}),
            Map.entry("ritual", new Object[] {Items.WRITTEN_BOOK, "Ritualnotizen"}), Map.entry("inscription", new Object[] {Items.PAPER, "Abschrift der Inschrift"}));

    static boolean tagged(String key) {
        return TAGGED.containsKey(key);
    }

    static String nameOf(String key) {
        Object[] o = TAGGED.get(key);
        return o != null ? (String) o[1] : switch (key) {
            case "supplies" -> "Vorräte";
            case "ore" -> "Erz";
            case "mushrooms" -> "Pilze";
            case "captive" -> "Gefangenen";
            case "survivor" -> "Überlebenden";
            case "resident" -> "Bewohner";
            case "worker" -> "eingeschlossenen Bergmann";
            case "witness" -> "Zeugen";
            case "brewer" -> "Trankbrauer";
            case "patient" -> "Kranken";
            case "captain" -> "Hauptmann";
            case "brood" -> "Brutspinne";
            case "witch" -> "Hexe";
            case "officer" -> "Offizier";
            case "drowned_captain" -> "Ertrunkenen Kapitän";
            case "commander" -> "Kommandanten";
            case "elder" -> "Ältesten Wächter";
            case "leader" -> "Anführer";
            case "wither_officer" -> "Offizier der Wither-Skelette";
            case "shulker_captain" -> "Shulker-Hauptmann";
            case "dragon" -> "Enderdrachen";
            case "wither" -> "Wither";
            case "researcher" -> "Forscher";
            case "messenger" -> "Boten";
            default -> key;
        };
    }

    /** What the job asks, for the briefing and the status list. */
    static String label(Obj o) {
        String name = nameOf(o.key);
        String n = o.count > 1 ? " (" + o.count + ")" : "";
        return switch (o.type) {
            case "recover" -> tagged(o.key) ? name + " sichern" + n : "Vorratskisten öffnen: " + name + n;
            case "rescue" -> name + " befreien und zum Rückholstein bringen" + n;
            case "free" -> "Die Gefangenen in den Käfigen befreien" + n;
            case "hunt" -> name + " erlegen" + n;
            case "investigate" -> "Spuren untersuchen: " + readable(o.key);
            case "destroy" -> readable(o.key) + " zerstören" + n;
            case "activate" -> readable(o.key) + " auslösen";
            case "defend" -> "Den Kessel halten, bis die Probe entnommen ist";
            default -> "Zum Rückholstein zurückkehren";
        };
    }

    private static String readable(String key) {
        return switch (key) {
            case "sabotage" -> "Nachschubfässer";
            case "nests" -> "Spinnennester";
            case "displacement" -> "die Beweise der Vertreibung";
            case "witness" -> "den Zeugen am Rand";
            case "hidden_trader" -> "den versteckten Händler";
            case "markings" -> "die Markierungen";
            case "layers" -> "die Schichten";
            case "inscription" -> "die Inschriften";
            case "anomaly" -> "die Auffälligkeit";
            case "contradiction" -> "die widersprüchlichen Spuren";
            case "mechanism" -> "den Mechanismus";
            case "frame" -> "den Portalrahmen";
            case "clue", "poi" -> "den Hinweis in der Gegend";
            default -> key;
        };
    }

    /** The line shown when a clue is found: the story, never a question. */
    static String finding(String key) {
        return switch (key) {
            case "displacement" -> "Die Spuren sind eindeutig: Hier wurden Menschen fortgeführt, nicht erschlagen. Die Türen sind von außen verriegelt.";
            case "witness" -> "Ein Zeuge hat Dinge gesehen, die nicht zu den Berichten passen.";
            case "hidden_trader" -> "Ein Händler hat sich hier versteckt. Er kennt die Wege der Plünderer.";
            case "markings" -> "Die Markierungen an den Kisten sind dieselben wie die der Plünderer.";
            case "layers" -> "Die Schichten liegen in einer Reihenfolge, die nicht stimmen kann: Das Jüngere liegt unter dem Älteren.";
            case "inscription" -> "Dieselbe Inschrift, in drei Schreibweisen: Jede nennt ein Datum, und keines passt zu einem bekannten Volk.";
            case "anomaly" -> "Alles ist ordentlich, als wäre man eben erst gegangen. Der Tee in der Kanne ist noch warm.";
            case "contradiction" -> "Zwei Berichte über dieselbe Nacht, beide von Augenzeugen, die einander nicht gekannt haben können.";
            case "mechanism" -> "Der Mechanismus reagiert, doch niemand hat ihn je gebaut. Er läuft, seit der Stein hier liegt.";
            case "frame" -> "Der Rahmen ist vollständig. Er summt, wenn man sich ihm nähert.";
            case "clue", "poi" -> "Auf dem Pult liegt eine Karte, dazu ein Brief ohne Absender. Beides gehört zusammen.";
            default -> "Du findest einen Hinweis.";
        };
    }

    // ------------------------------------------------------------------ planning

    /** The jobs of a variant: all required ones, and the optional ones that came up (each by its own roll, from the lead's seed). */
    static List<Obj> plan(Family.Variant v, Random rnd) {
        List<Obj> out = new ArrayList<>();
        for (Family.Obj o : v.required()) {
            Obj req = new Obj(o.type(), o.key(), o.count(), false);
            req.where = o.where();
            out.add(req);
        }
        for (Family.Obj o : v.optional()) {
            int chance = o.type().equals("free") ? 100 : o.type().equals("rescue") && o.key().equals("witness") ? 15 : o.type().equals("rescue") ? 25 : 60;
            if (rnd.nextInt(100) < chance) {
                Obj opt = new Obj(o.type(), o.key(), o.count(), true);
                opt.where = o.where();
                out.add(opt);
            }
        }
        return out;
    }

    static boolean requiredDone(List<Obj> all) {
        for (Obj o : all) {
            if (!o.optional && !o.type.equals("extract") && !o.done) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ setting up

    static ItemStack evidence(String runId, String key) {
        Object[] o = TAGGED.get(key);
        Item item = o != null ? (Item) o[0] : Items.PAPER;
        ItemStack s = new ItemStack(item);
        s.setHoverName(Component.literal(o != null ? (String) o[1] : key).withStyle(ChatFormatting.GOLD));
        s.getOrCreateTag().putString(RUN, runId);
        s.getOrCreateTag().putString(KEY, key);
        var display = s.getOrCreateTagElement("display");
        ListTag lore = new ListTag();
        lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal("Beweis dieser Expedition: Bring es zum Rückholstein.").withStyle(ChatFormatting.GRAY))));
        display.put("Lore", lore);
        return s;
    }

    static boolean isEvidence(ItemStack s, String runId) {
        return !s.isEmpty() && s.hasTag() && runId.equals(s.getTag().getString(RUN));
    }

    /** How many marked items of this key the player carries (everything in the inventory, armour and off hand). */
    static int carriedCount(ServerPlayer p, String runId, String key) {
        int n = 0;
        for (List<ItemStack> part : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : part) {
                if (isEvidence(s, runId) && key.equals(s.getTag().getString(KEY))) {
                    n += s.getCount();
                }
            }
        }
        return n;
    }

    /**
     * Puts every job into the arena: marked items in chests, captives, targets, clue desks, sabotage targets, the cauldron. {@code spots} are free standing places per
     * site, nearest the middle first.
     */
    static void setup(ServerLevel arena, Missions.Run st, Random rnd) {
        Map<Missions.Place, List<BlockPos>> spots = new java.util.HashMap<>();
        int index = 0;
        for (Obj o : st.objectives) {
            int units = unitsOf(o);
            for (int i = 0; i < units; i++) {
                Missions.Place site = siteFor(st, o, index++);
                List<BlockPos> list = spots.computeIfAbsent(site, s -> {
                    int demand = 0;
                    int idx = 0;
                    for (Obj x : st.objectives) {
                        for (int k = 0; k < unitsOf(x); k++) {
                            if (siteFor(st, x, idx++) == s) {
                                demand++;
                            }
                        }
                    }
                    return new ArrayList<>(Missions.standSpots(arena, site.box(), site.center(), demand + 1));
                });
                BlockPos at = list.isEmpty() ? site.center() : list.remove(Math.min(list.size() - 1, list.size() > 3 ? rnd.nextInt(3) : 0));
                place(arena, st, o, at, rnd, i);
            }
            if (o.type.equals("free")) {
                findPrisoners(arena, st, o);
            }
            if (o.missing > 0) { // fewer containers than asked: the job asks only for those that exist
                o.count = Math.max(0, o.count - o.missing);
                o.missing = 0;
                if (o.count == 0) {
                    o.done = true;
                    o.count = 1;
                    o.progress = 1;
                }
            }
        }
        st.objectives.removeIf(o -> o.type.equals("free") && o.missing < 0);
    }

    /** The animals a structure keeps in cages (the pillager outpost's allays and iron golem): they are marked, kept safe and counted; the job drops out if there are none. */
    private static void findPrisoners(ServerLevel arena, Missions.Run st, Obj o) {
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(st.box.minX() - 2, st.box.minY() - 4, st.box.minZ() - 2, st.box.maxX() + 3, st.box.maxY() + 6, st.box.maxZ() + 3);
        for (Mob m : arena.getEntitiesOfClass(Mob.class, area, e -> e instanceof net.minecraft.world.entity.animal.allay.Allay || e instanceof net.minecraft.world.entity.animal.IronGolem)) {
            if (o.ids.size() >= 8) {
                break;
            }
            m.addTag("dq_prisoner");
            m.getPersistentData().putString(RUN, st.runId);
            m.setPersistenceRequired();
            m.setInvulnerable(true);
            m.setGlowingTag(true);
            o.ids.add(m.getUUID());
            o.pos.add(m.blockPosition().immutable());
        }
        o.count = Math.max(1, o.ids.size());
        if (o.ids.isEmpty()) {
            o.missing = -1; // no cages here: the job is taken out of the list afterwards
        }
    }

    private static int unitsOf(Obj o) {
        return switch (o.type) {
            case "extract", "free" -> 0;
            case "defend" -> 1;
            case "investigate", "activate" -> o.count;
            default -> o.count;
        };
    }

    private static Missions.Place siteFor(Missions.Run st, Obj o, int index) {
        if (st.sites.size() <= 1) {
            return st.sites.get(0);
        }
        String role = o.key.equals("clue") || o.type.equals("investigate") ? "clue" : o.type.equals("recover") ? "loot" : "";
        List<Missions.Place> match = new ArrayList<>();
        for (Missions.Place s : st.sites) {
            if (s.role().equals(role)) {
                match.add(s);
            }
        }
        List<Missions.Place> from = match.isEmpty() ? st.sites : match;
        return from.get(index % from.size());
    }

    private static void place(ServerLevel arena, Missions.Run st, Obj o, BlockPos at, Random rnd, int unit) {
        arena.getChunk(at.getX() >> 4, at.getZ() >> 4);
        switch (o.type) {
            case "recover" -> {
                if (!o.where.equals("own")) {
                    // the structure's own container: hide the item there, among what it already holds (we never add a chest to a structure on our own)
                    BlockPos own = StructureChests.pick(arena, siteBox(st, at), o.where, at, used(st, o), rnd);
                    if (own != null && StructureChests.hide(arena, own, tagged(o.key) ? List.of(evidence(st.runId, o.key)) : rolled(st, rnd), rnd)) {
                        o.pos.add(own.immutable());
                        return;
                    }
                    // the structure has no container left: a marked item lies on the floor, a "open the chests" unit is dropped from the count
                    if (tagged(o.key)) {
                        StructureChests.lay(arena, at, evidence(st.runId, o.key));
                    } else {
                        o.missing++;
                    }
                    return;
                }
                chest(arena, at, c -> {
                    if (tagged(o.key)) {
                        putFree(c, evidence(st.runId, o.key), rnd);
                    } else {
                        for (dev.deutschquest.campaign.Rewards.Drop d : dev.deutschquest.campaign.Rewards.roll(st.reward, rnd)) {
                            ItemStack s = Campaign.stackOf(d);
                            if (!s.isEmpty()) {
                                putFree(c, s, rnd);
                            }
                        }
                    }
                    c.setCustomName(Component.literal(tagged(o.key) ? "Verstecktes Lager" : "Vorratskiste").withStyle(ChatFormatting.GOLD));
                });
                o.pos.add(at.immutable());
            }
            case "rescue" -> {
                Villager v = EntityType.VILLAGER.create(arena);
                if (v == null) {
                    return;
                }
                v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, rnd.nextFloat() * 360f, 0f);
                v.setVillagerData(v.getVillagerData().setProfession(professionOf(o.key, rnd)).setLevel(2));
                v.setNoAi(true);
                v.setInvulnerable(true);
                v.setPersistenceRequired();
                v.setCustomName(Component.literal(unitName(o.key)).withStyle(ChatFormatting.AQUA));
                v.setCustomNameVisible(true);
                v.addTag("dq_captive");
                v.getPersistentData().putString(RUN, st.runId);
                v.getPersistentData().putString("dq_role", Campaign.roleFor(arena.getServer(), st, o.key, rnd));
                arena.addFreshEntity(v);
                o.ids.add(v.getUUID());
                o.pos.add(at.immutable());
            }
            case "hunt" -> {
                BlockPos spot = o.key.equals("dragon") ? new BlockPos(0, Boss.FLOOR + 40, 0) : o.key.equals("wither") ? new BlockPos(0, Boss.FLOOR + 6, 0) : at;
                Mob m = Threats.create(arena, huntGuard(o.key, st), spot, false);
                if (m != null) {
                    m.addTag("dq_target");
                    m.getPersistentData().putString(RUN, st.runId);
                    m.setCustomName(Component.literal("Ziel: " + nameOf(o.key)).withStyle(ChatFormatting.DARK_RED));
                    m.setCustomNameVisible(true);
                    if (m instanceof net.minecraft.world.entity.boss.wither.WitherBoss w) {
                        w.makeInvulnerable(); // the summoning animation: a few seconds before the fight starts
                    }
                    arena.addFreshEntity(m);
                    o.ids.add(m.getUUID());
                    o.pos.add(spot.immutable());
                }
            }
            case "investigate", "activate" -> {
                arena.setBlock(at, Blocks.LECTERN.defaultBlockState(), 2);
                o.pos.add(at.immutable());
            }
            case "destroy" -> {
                arena.setBlock(at, o.key.equals("nests") ? Blocks.COBWEB.defaultBlockState() : Blocks.BARREL.defaultBlockState(), 2);
                o.pos.add(at.immutable());
            }
            case "defend" -> {
                arena.setBlock(at, Blocks.CAULDRON.defaultBlockState(), 2);
                o.pos.add(at.immutable());
            }
            default -> { }
        }
    }

    private static BoundingBox siteBox(Missions.Run st, BlockPos at) {
        for (Missions.Place pl : st.sites) {
            if (pl.box().isInside(at)) {
                return pl.box();
            }
        }
        return st.box;
    }

    private static List<BlockPos> used(Missions.Run st, Obj self) {
        List<BlockPos> out = new ArrayList<>();
        for (Obj o : st.objectives) {
            out.addAll(o.pos);
        }
        return out;
    }

    private static List<ItemStack> rolled(Missions.Run st, Random rnd) {
        List<ItemStack> out = new ArrayList<>();
        for (dev.deutschquest.campaign.Rewards.Drop d : dev.deutschquest.campaign.Rewards.roll(st.reward, rnd)) {
            ItemStack s = Campaign.stackOf(d);
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }

    /** Puts a stack into a random empty slot (a later drop never overwrites an earlier one). */
    private static void putFree(ChestBlockEntity c, ItemStack s, Random rnd) {
        int size = c.getContainerSize();
        int start = rnd.nextInt(size);
        for (int i = 0; i < size; i++) {
            int slot = (start + i) % size;
            if (c.getItem(slot).isEmpty()) {
                c.setItem(slot, s);
                return;
            }
        }
    }

    private static void chest(ServerLevel arena, BlockPos at, java.util.function.Consumer<ChestBlockEntity> fill) {
        arena.setBlock(at, Blocks.CHEST.defaultBlockState(), 2);
        if (arena.getBlockEntity(at) instanceof ChestBlockEntity c) {
            fill.accept(c);
        }
    }

    private static String unitName(String key) {
        return switch (key) {
            case "worker" -> "Eingeschlossener Bergmann";
            case "brewer" -> "Gefangener Brauer";
            case "patient" -> "Kranker";
            case "witness" -> "Zeuge";
            case "survivor" -> "Überlebender";
            case "resident" -> "Bewohner";
            default -> "Gefangener";
        };
    }

    private static VillagerProfession professionOf(String key, Random rnd) {
        return switch (key) {
            case "worker" -> VillagerProfession.TOOLSMITH;
            case "brewer" -> VillagerProfession.CLERIC;
            case "patient" -> VillagerProfession.NITWIT;
            default -> List.of(VillagerProfession.FARMER, VillagerProfession.SHEPHERD, VillagerProfession.LIBRARIAN, VillagerProfession.MASON, VillagerProfession.FISHERMAN).get(rnd.nextInt(5));
        };
    }

    /** The marked creature of a hunt: a stronger version of what the site's table names. */
    /** The officer of the occupation keeps one name through the whole campaign (flavour only), set when an expedition starts. */
    static String officerName = "Offizier";
    /** True if the officer got away from an earlier expedition (the player left or died while he lived). */
    static boolean officerEscaped;

    static final String[] OFFICER_NAMES = {"Hauptmann Kessler", "Offizier Brandt", "Leutnant Voss", "Offizier Wendt", "Hauptmann Rauch"};

    /** Reads or draws the officer's name from the campaign's facts. */
    static void rememberOfficer(dev.deutschquest.campaign.CampaignState c, long seed) {
        for (String f : c.facts) {
            if (f.startsWith("officer_name:")) {
                officerName = f.substring(13);
                officerEscaped = c.facts.contains("officer_escaped");
                return;
            }
        }
        officerEscaped = false;
        officerName = OFFICER_NAMES[(int) Math.floorMod(seed, (long) OFFICER_NAMES.length)];
        c.facts.add("officer_name:" + officerName);
    }

    /** An expedition ended without the officer's death (the player left, or died): he escapes and will be met again. Called before the lead is finished. */
    static void officerGotAway(dev.deutschquest.campaign.CampaignState c, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (o.type.equals("hunt") && o.key.equals("officer") && !o.done) {
                c.facts.add("officer_escaped");
            }
        }
    }

    /** The officer fell: his name and his escape are forgotten, the next one is a new man. Returns his name or null if he was not among the targets. */
    static String officerFell(dev.deutschquest.campaign.CampaignState c, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (o.type.equals("hunt") && o.key.equals("officer") && o.done) {
                String name = null;
                for (String f : new ArrayList<>(c.facts)) {
                    if (f.startsWith("officer_name:")) {
                        name = f.substring(13);
                        c.facts.remove(f);
                    }
                }
                c.facts.remove("officer_escaped");
                return name;
            }
        }
        return null;
    }

    private static Threats.Guard huntGuard(String key, Missions.Run st) {
        return switch (key) {
            case "captain" -> new Threats.Guard("minecraft:pillager", 1, 2.2, 1.1, List.of("minecraft:resistance:0")).withName("Hauptmann")
                    .withAbilities(Threats.ab("alert", "radius", 30), Threats.ab("defend", "radius", 30));
            case "brood" -> new Threats.Guard("minecraft:spider", 1, 2.5, 1.0, List.of("minecraft:speed:0")).withName("Brutspinne")
                    .withAbilities(Threats.ab("summon", "type", "minecraft:cave_spider", "count", 2, "every", 300, "max", 4, "range", 18, "delay", 120));
            case "witch" -> new Threats.Guard("minecraft:witch", 1, 1.6, 1.0, List.of()).withAbilities(Threats.ab("defend", "radius", 20));
            case "officer" -> new Threats.Guard("minecraft:vindicator", 1, 2.0, 1.15, List.of("minecraft:resistance:0")).withName(officerEscaped ? officerName + ", der Entkommene" : officerName)
                    .withAbilities(Threats.ab("alert", "radius", 30), Threats.ab("defend", "radius", 30));
            case "commander" -> new Threats.Guard("minecraft:vindicator", 1, 2.4, 1.2, List.of("minecraft:resistance:0", "minecraft:strength:0")).withName("Kommandant")
                    .withAbilities(Threats.ab("alert", "radius", 32), Threats.ab("defend", "radius", 36));
            case "drowned_captain" -> new Threats.Guard("minecraft:drowned", 1, 2.2, 1.1, List.of("minecraft:resistance:0")).withName("Ertrunkener Kapitän");
            case "elder" -> new Threats.Guard("minecraft:elder_guardian", 1, 1.0, 1.0, List.of());
            case "leader" -> new Threats.Guard("minecraft:piglin_brute", 1, 2.0, 1.15, List.of("minecraft:resistance:0")).withName("Anführer")
                    .withAbilities(Threats.ab("alert", "radius", 28), Threats.ab("defend", "radius", 34));
            case "wither_officer" -> new Threats.Guard("minecraft:wither_skeleton", 1, 2.2, 1.15, List.of("minecraft:resistance:0")).withName("Offizier")
                    .withAbilities(Threats.ab("alert", "radius", 24), Threats.ab("defend", "radius", 40));
            case "shulker_captain" -> new Threats.Guard("minecraft:shulker", 1, 2.0, 1.0, List.of()).withName("Hauptmann");
            case "dragon" -> new Threats.Guard("minecraft:ender_dragon", 1, 1.0 * st.healthScale, 1.0, List.of());
            case "wither" -> new Threats.Guard("minecraft:wither", 1, 1.0 * st.healthScale, 1.0, List.of());
            default -> {
                String hunt = st.sites.isEmpty() ? "" : Threats.huntOf(st.sites.get(0).id());
                yield new Threats.Guard(hunt.isEmpty() ? "minecraft:zombie" : hunt, 1, 3.0, 1.15, List.of());
            }
        };
    }

    // ------------------------------------------------------------------ events

    /** Right click on a block: a clue desk, the cauldron. Returns true if it was ours (the vanilla screen is then not opened). */
    static boolean onUse(ServerPlayer p, Missions.Run st, BlockPos pos) {
        for (Obj o : st.objectives) {
            if (!o.pos.contains(pos) || o.done) {
                continue;
            }
            if (o.type.equals("investigate") || o.type.equals("activate")) {
                o.progress++;
                p.sendSystemMessage(Component.literal(finding(o.key)).withStyle(ChatFormatting.YELLOW));
                if (o.progress >= o.count) {
                    o.done = true;
                    announce(p, st, o);
                }
                st.found.add(o.key);
                Missions.persist(p, st);
                return true;
            }
            if (o.type.equals("defend") && o.timer == 0) {
                o.timer = 1;
                p.sendSystemMessage(Component.literal("Der Kessel brodelt. Halte die Stellung, bis die Probe entnommen ist.").withStyle(ChatFormatting.YELLOW));
                Missions.persist(p, st);
                return true;
            }
            if (o.type.equals("defend")) {
                return true;
            }
        }
        return false;
    }

    /** A block was broken: sabotage targets count. */
    static void onBreak(ServerPlayer p, Missions.Run st, BlockPos pos) {
        for (Obj o : st.objectives) {
            if (o.type.equals("destroy") && !o.done && o.pos.remove(pos)) {
                o.progress++;
                if (o.progress >= o.count) {
                    o.done = true;
                    announce(p, st, o);
                } else {
                    p.sendSystemMessage(Component.literal(readable(o.key) + ": " + o.progress + " von " + o.count + " zerstört.").withStyle(ChatFormatting.YELLOW));
                }
                Missions.persist(p, st);
            }
        }
    }

    /** A chest of a loot job was opened. */
    static void onContainer(ServerPlayer p, Missions.Run st, BlockPos pos) {
        for (Obj o : st.objectives) {
            if (o.type.equals("recover") && o.pos.contains(pos)) {
                if (!tagged(o.key) && !o.done) {
                    o.pos.remove(pos);
                    o.progress++;
                    if (o.progress >= o.count) {
                        o.done = true;
                        announce(p, st, o);
                    }
                }
                Campaign.maybeWave(p, st, "Verstärkung kommt, jemand hat die Kisten gehört!");
                Missions.persist(p, st);
            }
        }
    }

    /** A marked creature died. */
    static void onKill(ServerPlayer p, Missions.Run st, Entity victim) {
        for (Obj o : st.objectives) {
            if (o.type.equals("hunt") && !o.done && o.ids.remove(victim.getUUID())) {
                o.progress++;
                if (o.progress >= o.count) {
                    o.done = true;
                    announce(p, st, o);
                    if (o.key.equals("dragon")) {
                        ServerLevel arena = p.server.getLevel(st.key);
                        if (arena != null) {
                            Boss.trophy(arena);
                        }
                    }
                }
                Campaign.maybeWave(p, st, "Der Tod des Hauptmanns bleibt nicht unbemerkt: Verstärkung!");
                Missions.persist(p, st);
            }
            if (o.type.equals("rescue") && o.ids.contains(victim.getUUID()) && !o.failed) {
                o.failed = true;
                p.sendSystemMessage(Component.literal("✘ " + unitName(o.key) + " ist gestorben. Diese Rettung ist gescheitert.").withStyle(ChatFormatting.RED));
                Missions.persist(p, st);
            }
        }
    }

    /** Right click on a captive: free it, or tell it to wait or follow. Returns true if it was ours. */
    static boolean onEntity(ServerPlayer p, Missions.Run st, Entity e) {
        if (!(e instanceof Villager v) || !v.getTags().contains("dq_captive") || !st.runId.equals(v.getPersistentData().getString(RUN))) {
            return false;
        }
        CompoundTag data = v.getPersistentData();
        if (!data.getBoolean("dq_free")) {
            data.putBoolean("dq_free", true);
            v.setNoAi(false);
            v.setInvulnerable(false);
            p.sendSystemMessage(Component.literal("Du hast " + v.getCustomName().getString() + " befreit. Bring " + "ihn/sie zum Rückholstein; ein Rechtsklick lässt ihn warten oder wieder folgen.").withStyle(ChatFormatting.GREEN));
            Campaign.maybeWave(p, st, "Der Lärm hat Verstärkung gerufen!");
            Missions.persist(p, st);
        } else {
            boolean wait = !data.getBoolean("dq_wait");
            data.putBoolean("dq_wait", wait);
            p.sendSystemMessage(Component.literal(v.getCustomName().getString() + (wait ? " wartet hier." : " folgt dir.")).withStyle(ChatFormatting.YELLOW));
        }
        return true;
    }

    private static void announce(ServerPlayer p, Missions.Run st, Obj o) {
        p.sendSystemMessage(Component.literal("✔ " + label(o)).withStyle(ChatFormatting.GREEN));
        if (!o.optional && requiredDone(st.objectives)) {
            p.sendSystemMessage(Component.literal("Alle Aufgaben sind erledigt. Kehre zum Rückholstein zurück und halte dort kurz still. Dort erscheint jetzt ein grüner Lichtstrahl.").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            ExtractionFx.ready(p.serverLevel(), st);
            Missions.retarget(p, st);
        }
    }

    // ------------------------------------------------------------------ tick

    /** Every tick for every open campaign run: the escort follows, the defence timer runs, the extraction channel counts. */
    static void tick(MinecraftServer server, long time) {
        for (Missions.Run st : List.copyOf(Missions.RUNS.values())) {
            if (st.lead == null && st.recovery == null) {
                continue;
            }
            ServerPlayer p = server.getPlayerList().getPlayer(st.player);
            ServerLevel arena = server.getLevel(st.key);
            if (p == null || arena == null || !p.level().dimension().equals(st.key)) {
                continue;
            }
            if (time % 10 == 0) {
                follow(p, arena, st);
            }
            defend(p, arena, st);
            if (time % 20 == 0) {
                hud(p, st, time);
                countFreed(p, arena, st);
                countEscorts(p, st);
                refresh(p, st);
            }
            channel(p, st);
        }
    }

    /** A caged animal counts as freed once it stands more than four blocks from where the structure put it (the cage was opened). */
    private static void countFreed(ServerPlayer p, ServerLevel arena, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (!o.type.equals("free") || o.done) {
                continue;
            }
            int n = 0;
            for (int i = 0; i < o.ids.size() && i < o.pos.size(); i++) {
                Entity e = arena.getEntity(o.ids.get(i));
                if (e == null) {
                    continue;
                }
                if (e.getTags().contains("dq_freed") || e.blockPosition().distSqr(o.pos.get(i)) > 16) {
                    if (!e.getTags().contains("dq_freed")) {
                        e.addTag("dq_freed");
                        e.setGlowingTag(false);
                        p.sendSystemMessage(Component.literal("Du hast " + (e instanceof net.minecraft.world.entity.animal.IronGolem ? "den Eisengolem" : "einen Allay") + " befreit.").withStyle(ChatFormatting.GREEN));
                    }
                    n++;
                }
            }
            if (n != o.progress) {
                o.progress = n;
                if (n >= o.count) {
                    o.done = true;
                    announce(p, st, o);
                }
                Missions.persist(p, st);
            }
        }
    }

    private static void follow(ServerPlayer p, ServerLevel arena, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (!o.type.equals("rescue")) {
                continue;
            }
            for (UUID id : o.ids) {
                Entity e = arena.getEntity(id);
                if (!(e instanceof Villager v) || !v.isAlive() || !v.getPersistentData().getBoolean("dq_free") || v.getPersistentData().getBoolean("dq_wait")) {
                    continue;
                }
                double d = v.distanceTo(p);
                if (d > 22) { // too far, or stuck: a safe place near the player (never through walls, the ground is searched)
                    BlockPos g = Ground.floor(arena, p.blockPosition().getX() + (arena.random.nextInt(3) - 1) * 2, p.blockPosition().getZ() + 2, p.blockPosition().getY());
                    if (g != null) {
                        v.teleportTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5);
                        v.getNavigation().stop();
                    }
                } else if (d > 3.5) {
                    v.getNavigation().moveTo(p, 0.75);
                }
            }
        }
    }

    private static void defend(ServerPlayer p, ServerLevel arena, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (!o.type.equals("defend") || o.done || o.timer <= 0 || o.pos.isEmpty()) {
                continue;
            }
            BlockPos c = o.pos.get(0);
            if (p.distanceToSqr(Vec3.atCenterOf(c)) > 14 * 14) {
                if (p.tickCount % 40 == 0) {
                    dev.deutschquest.Msg.actionbar(p, Component.literal("Zurück zum Kessel! Der Fortschritt ruht.").withStyle(ChatFormatting.RED));
                }
                continue;
            }
            o.timer++;
            int total = 600;
            if (o.timer % 20 == 0) {
                dev.deutschquest.Msg.actionbar(p, Component.literal("Kessel halten: " + Math.min(100, o.timer * 100 / total) + " %").withStyle(ChatFormatting.AQUA));
            }
            if (o.waves < 2 && o.timer >= total * (o.waves + 1) / 3) {
                o.waves++;
                Campaign.wave(p, arena, st, 2 + arena.random.nextInt(3), "Etwas nähert sich dem Kessel!");
            }
            if (o.timer >= total) {
                o.done = true;
                o.progress = 1;
                announce(p, st, o);
                Missions.persist(p, st);
            }
        }
    }

    /** Recomputes what the inventory says (marked items carried, escort alive) and tells the player when it changes. */
    private static void refresh(ServerPlayer p, Missions.Run st) {
        boolean changed = false;
        for (Obj o : st.objectives) {
            if (o.type.equals("recover") && o.key.equals("recovery")) {
                o.progress = Recoveries.carriedCount(p);
                continue;
            }
            if (o.type.equals("recover") && tagged(o.key)) {
                int n = Math.min(o.count, carriedCount(p, st.runId, o.key));
                boolean done = n >= o.count;
                if (n != o.progress || done != o.done) {
                    if (done && !o.done) {
                        announce(p, st, o);
                    } else if (n > o.progress) {
                        p.sendSystemMessage(Component.literal(nameOf(o.key) + ": " + n + " von " + o.count + " bei dir.").withStyle(ChatFormatting.YELLOW));
                    } else if (n < o.progress) {
                        p.sendSystemMessage(Component.literal(nameOf(o.key) + " ist nicht mehr bei dir.").withStyle(ChatFormatting.RED));
                    }
                    o.progress = n;
                    o.done = done;
                    changed = true;
                }
            }
        }
        if (changed) {
            Missions.persist(p, st);
        }
    }

    // ------------------------------------------------------------------ the extraction stone

    /** Starts the extraction channel: four seconds of standing still beside the stone (shorter in a test world). */
    static void startChannel(ServerPlayer p, Missions.Run st, Missions.End how) {
        if (st.channel > 0) {
            return;
        }
        st.channel = TestMode.on() ? 20 : 80;
        st.channelHow = how;
        st.channelAt = p.position();
        st.channelHealth = p.getHealth();
        ExtractionFx.started(p, st, how == Missions.End.SUCCESS);
    }

    private static void channel(ServerPlayer p, Missions.Run st) {
        if (st.channel <= 0) {
            return;
        }
        boolean moved = p.position().distanceToSqr(st.channelAt) > 0.6 * 0.6;
        boolean hurt = p.getHealth() < st.channelHealth - 0.01f || p.hurtTime > 0;
        if (moved || hurt) {
            st.channel = 0;
            ExtractionFx.interrupted(p, st, hurt ? "Du wurdest getroffen." : "Du hast dich bewegt.");
            return;
        }
        st.channelHealth = Math.max(st.channelHealth, p.getHealth());
        st.channel--;
        if (st.channel % 20 == 0 && st.channel > 0) {
            ExtractionFx.second(p, st, st.channel / 20, (TestMode.on() ? 20 : 80) / 20);
        }
        if (st.channel == 0) {
            ExtractionFx.finished(p, st);
            Missions.End how = st.channelHow;
            if (how == Missions.End.SUCCESS && !verify(p, st)) {
                how = Missions.End.ABORT; // something was lost on the way
            }
            Missions.end(p, how);
        }
    }

    /** The server's check at extraction: everything required is really there. */
    static boolean verify(ServerPlayer p, Missions.Run st) {
        countEscorts(p, st);
        refresh(p, st);
        for (Obj o : st.objectives) {
            if (o.optional || o.type.equals("extract")) {
                continue;
            }
            if (!o.done) {
                return false;
            }
            if (o.type.equals("rescue") && escorted(p, st, o) < o.count) {
                return false;
            }
        }
        return true;
    }

    /** How many captives of this job are alive, freed and beside the stone. */
    static int escorted(ServerPlayer p, Missions.Run st, Obj o) {
        ServerLevel arena = p.server.getLevel(st.key);
        if (arena == null) {
            return 0;
        }
        int n = 0;
        for (UUID id : o.ids) {
            Entity e = arena.getEntity(id);
            if (e instanceof Villager v && v.isAlive() && v.getPersistentData().getBoolean("dq_free") && v.blockPosition().distSqr(st.extract) <= 12 * 12) {
                n++;
            }
        }
        return n;
    }

    /** Rescue jobs are only complete when the escort stands beside the stone: this counts them, for the status list and the check. */
    static void countEscorts(ServerPlayer p, Missions.Run st) {
        for (Obj o : st.objectives) {
            if (o.type.equals("rescue")) {
                int n = escorted(p, st, o);
                boolean was = o.done;
                o.progress = n;
                o.done = n >= o.count;
                if (o.done && !was) {
                    announce(p, st, o);
                }
            }
        }
    }

    /** Sends the jobs to the player's overlay: when something changed, and at least every ten seconds (a client that joined later gets it too). */
    private static void hud(ServerPlayer p, Missions.Run st, long time) {
        List<dev.deutschquest.Net.HudLine> lines = new ArrayList<>();
        boolean ready = requiredDone(st.objectives);
        for (Obj o : st.objectives) {
            if (o.type.equals("extract")) {
                continue;
            }
            lines.add(new dev.deutschquest.Net.HudLine(label(o), o.failed ? 2 : o.done ? 1 : 0, Math.min(o.progress, o.count), o.count, o.optional));
        }
        lines.add(new dev.deutschquest.Net.HudLine("Zum Rückholstein", ready ? 3 : 0, 0, 1, false));
        Family f = Families.get(st.family);
        String title = f == null ? "Expedition" : f.title();
        int hash = java.util.Objects.hash(title, lines);
        if (hash != st.hudHash || time % 200 == 0) {
            st.hudHash = hash;
            dev.deutschquest.Net.hud(p, title, lines);
        }
    }

    /** The jobs as lines for a panel: done, open, failed. */
    static List<Component> status(ServerPlayer p, Missions.Run st) {
        countEscorts(p, st);
        refresh(p, st);
        List<Component> out = new ArrayList<>();
        for (Obj o : st.objectives) {
            if (o.type.equals("extract")) {
                continue;
            }
            String mark = o.failed ? "✘ " : o.done ? "✔ " : "○ ";
            ChatFormatting c = o.failed ? ChatFormatting.RED : o.done ? ChatFormatting.GREEN : ChatFormatting.WHITE;
            String progress = !o.done && o.count > 1 ? "  (" + o.progress + "/" + o.count + ")" : "";
            out.add(Component.literal(mark + label(o) + (o.optional ? "  · freiwillig" : "") + progress).withStyle(c));
        }
        return out;
    }

    static void log(String what) {
        DeutschQuest.LOGGER.info("[campaign] {}", what);
    }
}
