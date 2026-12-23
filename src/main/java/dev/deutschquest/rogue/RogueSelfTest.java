package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.DeutschQuest;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Development aid (only with -Ddq.test=true, operators only): runs the whole loop once for the calling player and logs PASS or FAIL for each check:
 * gear swap on departure, death destroying the loadout and giving back the camp gear, then a second run that is finished and extracted.
 */
public final class RogueSelfTest {
    private RogueSelfTest() {}

    private static final List<String> LOG = new ArrayList<>();

    private static void check(boolean ok, String what) {
        String line = (ok ? "[rogue-test] PASS " : "[rogue-test] FAIL ") + what;
        LOG.add(line);
        DeutschQuest.LOGGER.info(line);
    }

    private static boolean has(ServerPlayer p, net.minecraft.world.item.Item i) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(i)) {
                return true;
            }
        }
        for (ItemStack s : p.getInventory().armor) {
            if (s.is(i)) {
                return true;
            }
        }
        return false;
    }

    /** The camp's layout: the fire is the upgrade station, there is no old stash house, fences are joined, captions exist. */
    private static void layout(ServerPlayer p, RogueData d) {
        var camp = Camp.level(p.server);
        var fire = d.stations.get(Camp.UPGRADE);
        check(fire != null && fire.equals(new net.minecraft.core.BlockPos(0, Camp.GROUND + 1, 0)) && camp.getBlockState(fire).is(net.minecraft.world.level.block.Blocks.CAMPFIRE), "the camp fire is the upgrade station");
        check(!d.stations.containsKey("lager"), "there is no separate stash house any more");
        // the wall: its height grows with the tier, and every fence, wall and pane in it is joined to exactly the neighbours it can join
        int wrong = 0;
        int joined = 0;
        for (int x = -Camp.CORE + 1; x < Camp.CORE; x++) {
            for (int y = Camp.GROUND + 1; y <= Camp.GROUND + 8; y++) {
                var pos = new net.minecraft.core.BlockPos(x, y, -Camp.CORE);
                var st = camp.getBlockState(pos);
                if (st.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock || st.getBlock() instanceof net.minecraft.world.level.block.WallBlock) {
                    joined++;
                    if (net.minecraft.world.level.block.Block.updateFromNeighbourShapes(st, camp, pos) != st) {
                        wrong++;
                        if (wrong <= 3) {
                            DeutschQuest.LOGGER.info("[rogue-test] unjoined piece at {}: {}", pos.toShortString(), st);
                        }
                    }
                }
            }
        }
        check((joined >= 6 || d.tier >= 4) && wrong == 0, "every fence and wall piece of the palisade is joined to the neighbours it can join (" + joined + " pieces, " + wrong + " wrong; from tier 4 the wall is solid and has none)");
        int high = 0;
        while (!camp.getBlockState(new net.minecraft.core.BlockPos(4, Camp.GROUND + 1 + high, -Camp.CORE)).isAir()) {
            high++;
        }
        int[] expect = {0, 1, 2, 3, 5, 6};
        check(high == expect[Math.min(d.tier, 5)], "the wall is as high as its tier says (tier " + d.tier + ": " + high + " blocks)");
        check(d.stations.keySet().stream().noneMatch(k -> k.contains("#")), "every station is one block (no two objects open the same screen)");
        var lectern = d.stations.get(Camp.RESEARCH);
        var table = d.stations.get(Camp.BOARD);
        check(lectern != null && table != null && !lectern.equals(table) && camp.getBlockState(lectern).is(net.minecraft.world.level.block.Blocks.LECTERN)
                && camp.getBlockState(table).is(net.minecraft.world.level.block.Blocks.CARTOGRAPHY_TABLE), "research (lectern) and the jobs (cartography table) are two blocks of one building");
        check(lectern != null && table != null && lectern.distManhattan(table) <= 4, "research and the jobs stand side by side");
        var smith = d.stations.get(Camp.ARMORY);
        check(smith != null && camp.getBlockState(smith).is(net.minecraft.world.level.block.Blocks.SMITHING_TABLE) && smith.getY() >= Camp.GROUND + 5,
                "the equipment is chosen on the upper floor of the storage hall (smithing table at " + smith + ")");
        var hallBook = d.stations.get(Camp.HALL);
        check(hallBook != null && hallBook.getY() <= Camp.GROUND + 3 && d.hallInterior != null && d.hallInterior.isInside(hallBook), "the hall's book and its barrels are on the ground floor");
        check(!d.stations.containsKey("lazarett") && !d.stations.containsKey("werkstatt") && !d.stations.containsKey("haendler"), "no infirmary, no workshop, and the shop has no station block (only the shopkeeper)");
        if (d.tier >= 2) {
            check(d.shopNpc != null && camp.getEntitiesOfClass(net.minecraft.world.entity.npc.WanderingTrader.class, new net.minecraft.world.phys.AABB(d.shopNpc).inflate(6)).size() == 1, "one shopkeeper stands at the market stand");
        } else {
            check(d.shopNpc == null, "the shopkeeper only comes with camp tier 2");
        }
        if (d.tier >= 3) {
            var feed = d.stations.get(Camp.KENNEL);
            Companions.keep(p.server);
            boolean lives = TestMode.on() || d.campaign.residents.contains("handler"); // since 5.0.0 the handler only comes once he has been found
            int handlers = camp.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(feed).inflate(4), v -> v.getTags().contains(Companions.HANDLER_TAG)).size();
            check(feed != null && feed.getY() >= Camp.GROUND + 8 && handlers == (lives ? 1 : 0),
                    "the animal handler stands at the kennel on the roof once he lives in the camp (" + feed + ", lives " + lives + ", " + handlers + " there)");
        }
        // the camp keeps the player well: no damage, no hunger
        p.setHealth(p.getMaxHealth());
        boolean hit = p.hurt(p.damageSources().generic(), 6f);
        check(!hit && p.getHealth() == p.getMaxHealth(), "nothing hurts in the camp");
        p.getFoodData().setFoodLevel(3);
        p.getFoodData().setSaturation(0f);
        p.setHealth(4f);
        new RogueEvents().playerTick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, p));
        check(p.isCreative() || p.getFoodData().getFoodLevel() == 20 && p.getHealth() == p.getMaxHealth(), "hunger and health are kept up in the camp");
        check(d.labels.size() >= 6, "the buildings and stations have captions (" + d.labels.size() + ")");
        Labels.keep(p.server);
        check(Labels.near(camp, fire.above(2), 3), "the caption of the camp fire exists as an entity");
        // nothing spawns by itself in the camp, but eggs and commands work, and the overworld is not affected
        var pos = new net.minecraft.core.BlockPos(3, Camp.GROUND + 1, 3);
        var data = new net.minecraft.world.entity.AgeableMob.AgeableMobGroupData(true);
        var pig = net.minecraft.world.entity.EntityType.PIG.create(camp);
        pig.setPos(3.5, Camp.GROUND + 1, 3.5);
        var diff = camp.getCurrentDifficultyAt(pos);
        check(!net.minecraftforge.event.ForgeEventFactory.checkSpawnPosition(pig, camp, net.minecraft.world.entity.MobSpawnType.NATURAL), "a natural spawn position in the camp is refused");
        check(net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(pig, camp, diff, net.minecraft.world.entity.MobSpawnType.NATURAL, data, null) == null, "a natural spawn in the camp is cancelled");
        check(net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(pig, camp, diff, net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION, data, null) == null, "an animal made while the camp's land is generated is cancelled");
        check(net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(pig, camp, diff, net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, data, null) == data, "a spawn egg still works in the camp");
        var ow = p.server.overworld();
        var pig2 = net.minecraft.world.entity.EntityType.PIG.create(ow);
        check(net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(pig2, ow, ow.getCurrentDifficultyAt(ow.getSharedSpawnPos()), net.minecraft.world.entity.MobSpawnType.NATURAL, data, null) == data, "natural spawns elsewhere are not touched");
        // captions shrink only when someone is very close
        var firePos = d.stations.get(Camp.UPGRADE);
        p.teleportTo(camp, firePos.getX() + 0.5, firePos.getY() + 2.2, firePos.getZ() + 1.3, 0f, 0f);
        Labels.fit(p.server);
        float near = Labels.scaleNear(camp, firePos, 3);
        p.teleportTo(camp, firePos.getX() + 0.5 + 12, firePos.getY(), firePos.getZ() + 0.5, 0f, 0f);
        Labels.fit(p.server);
        float far = Labels.scaleNear(camp, firePos, 3);
        check(near > 0 && far > 0 && near < far * 0.8f, "the caption of the fire is smaller close up than far away (" + near + " against " + far + ")");
        Camp.teleportHome(p);
        // the player may change the camp, except the wall, the stations and the hall's own blocks
        RogueData dd = RogueData.get(p.server);
        var anyStation = dd.stations.values().stream().findFirst().orElse(null);
        check(anyStation != null && Camp.locked(dd, anyStation), "a station block cannot be broken");
        check(Camp.locked(dd, new net.minecraft.core.BlockPos(Camp.CORE - 1, Camp.GROUND + 1, 0)), "the wall band is locked");
        check(!Camp.locked(dd, new net.minecraft.core.BlockPos(14, Camp.GROUND + 1, -14)) && !Camp.locked(dd, new net.minecraft.core.BlockPos(Camp.CORE + 5, Camp.GROUND + 1, 0)),
                "a free spot in the core, and the land outside it, can be built on");
        check(!Camp.locked(dd, new net.minecraft.core.BlockPos(14, Camp.GROUND, -14)) && Camp.locked(dd, new net.minecraft.core.BlockPos(14, Camp.GROUND - 1, -14)), "the floor can be dug up, the ground below it cannot");
        // the loading screen: a job ends and takes the player's invulnerability with it
        Arrival.atLogin(p, () -> { });
        check(Arrival.loading(p.getUUID()), "a loading screen job is running after a login");
        Arrival.forget(p.getUUID());
        check(!Arrival.loading(p.getUUID()), "and it can be dropped");
        // handbooks of other mods are taken away
        var book = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation("patchouli:guide_book"));
        if (book != Items.AIR) {
            p.getInventory().add(new ItemStack(book));
            check(Gifts.strip(p) == 1 && !has(p, book), "a mod's guide book is taken out of the inventory");
        }
        check(Skin.map(net.minecraft.world.level.block.Blocks.OAK_PLANKS) == net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS && Skin.map(net.minecraft.world.level.block.Blocks.DARK_OAK_DOOR) == net.minecraft.world.level.block.Blocks.SPRUCE_DOOR,
                "buildings are re-skinned to the camp's wood");
    }

    /** What the hall does: things go in and out, purchased upgrades are applied at once and keep what is inside. */
    private static void hall(ServerPlayer p, RogueData d, RogueData.Rec r) {
        var server = p.server;
        var camp = Camp.level(server);
        Stash.clearAll(server);
        check(Stash.add(server, new ItemStack(Items.DIAMOND, 5)).isEmpty() && Stash.count(server, Items.DIAMOND) == 5, "5 diamonds go into the hall");
        check(Stash.take(server, Items.DIAMOND, 2) == 2 && Stash.count(server, Items.DIAMOND) == 3, "2 diamonds come out again");
        check(Stash.blocks(camp, d).size() >= 9, "the hall has its barrels (" + Stash.blocks(camp, d).size() + ")");
        if (!Upgrades.available() || d.tier < 2) {
            check(true, "(Sophisticated Storage upgrades skipped: " + (Upgrades.available() ? "camp tier " + d.tier : "mod missing") + ")");
            return;
        }
        Hall.sophisticated(camp, d);
        var all = Upgrades.scan(camp, d);
        check(all.size() >= 9, "the hall's barrels are Sophisticated Storage barrels (" + all.size() + ")");
        int low = Upgrades.lowestTier(all, d.tier);
        if (low >= 0) {
            int n = Upgrades.countAtTier(all, low);
            int done = Upgrades.upgradeTier(p, camp, d, low, n);
            check(done == n && Upgrades.countAtTier(Upgrades.scan(camp, d), low) == 0, "all " + n + " barrels went up from " + Upgrades.TIER_NAMES[low] + " to " + Upgrades.TIER_NAMES[low + 1] + " (" + done + ")");
            check(Stash.count(server, Items.DIAMOND) == 3, "what was inside the barrels is still there after the tier upgrade");
        }
        int lowS = Upgrades.lowestStack(Upgrades.scan(camp, d), d.tier);
        if (lowS >= 0) {
            int n = Upgrades.countAtStack(Upgrades.scan(camp, d), lowS);
            int done = Upgrades.upgradeStack(camp, d, lowS, n);
            var after = Upgrades.scan(camp, d);
            check(done == n && after.stream().allMatch(b -> b.stack() > lowS || b.freeSlot() < 0), "all " + n + " barrels got a stack upgrade (" + done + ")");
            check(Stash.count(server, Items.DIAMOND) == 3, "what was inside the barrels is still there after the stack upgrade");
        }
        Stash.clearAll(server);
    }

    /**
     * One mission of the table, started for real and closed again at once (development, with -Ddq.test=true): reports whether it could be prepared, how long it took,
     * what stands in it (guards by kind, the objective) and whether the guards are inside the structure. Used to walk through all 33 vanilla structures.
     */
    public static String trial(ServerPlayer p, String id, boolean hunt) {
        Vanilla.Site site = Vanilla.byId(id);
        if (site == null) {
            return "[rogue-trial] " + id + " is not a vanilla structure of the table";
        }
        RogueData d = RogueData.get(p.server);
        Missions.quiet = true;
        try {
            if (Missions.inRun(p.getUUID())) {
                Missions.end(p, Missions.End.ABORT);
            }
        } finally {
            Missions.quiet = false;
        }
        Camp.teleportHome(p);
        p.getInventory().clearContent();
        long t0 = System.currentTimeMillis();
        String err = Missions.start(p, new Missions.Offer(site.id(), site.title(), hunt ? Missions.Type.HUNT : Missions.Type.LOOT, site.tier(), "minecraft"));
        long ms = System.currentTimeMillis() - t0;
        if (err != null) {
            return "[rogue-trial] " + id + " FAILED after " + ms + " ms: " + err;
        }
        Missions.Run st = Missions.RUNS.get(p.getUUID());
        var arena = (net.minecraft.server.level.ServerLevel) p.level();
        java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
        int outside = 0;
        int fx = 0;
        for (var e : arena.getAllEntities()) {
            if (e.getTags().contains("dq_guard")) {
                kinds.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), 1, Integer::sum);
                if (!st.box.inflatedBy(24).isInside(e.blockPosition())) {
                    outside++;
                }
                if (e instanceof net.minecraft.world.entity.LivingEntity le && !le.getActiveEffects().isEmpty()) {
                    fx++;
                }
            }
        }
        String goal = hunt ? "target " + st.targetType + (st.target != null && arena.getEntity(st.target) != null ? " loaded" : " MISSING") : "containers " + StructureChests.find(arena, st.box).size() + " (need " + st.need + ")";
        String line = "[rogue-trial] " + id + " ok in " + ms + " ms in " + st.key.location().getPath() + ", landing " + st.extract.toShortString() + " (" + arena.getBlockState(st.extract.below()).getBlock().getDescriptionId() + "): tier " + site.tier() + ", box " + st.box.getXSpan() + "x" + st.box.getYSpan() + "x" + st.box.getZSpan() + ", border " + (int) (2 * st.half)
                + ", " + goal + ", guards " + kinds + " (" + outside + " outside the structure, " + fx + " with effects)" + (TestMode.on() ? ", recall item" : "");
        Missions.quiet = true;
        int kennel = d.of(p.getUUID()).wolves; // (the run ends in the same moment it began, so no wolf can have come back: the kennel is left as it was)
        try {
            Missions.end(p, Missions.End.ABORT);
        } finally {
            Missions.quiet = false;
            d.of(p.getUUID()).wolves = kennel;
        }
        return line;
    }

    /**
     * The creature toolkit as far as it can be checked within one tick (creatures added in this tick cannot be found by queries yet, and nothing ticks): how a creature is
     * made from its description, summoning with the limit and the bond, the events of the abilities as the game posts them, the lists of drops, the three arenas, and the
     * wild groups of the mission that has just begun. What needs time (the creatures seeing, calling, waking, walking back) is checked by {@link RogueLab}.
     */
    private static void toolkit(ServerPlayer p, net.minecraft.server.level.ServerLevel arena, Missions.Run run) {
        var forge = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        Abilities.anyPlayer = true;
        try {
            // a creature made from a rich description
            var rich = new Threats.Guard("minecraft:zombie", 1, 2.0, 1.5, List.of("minecraft:speed:1:600"), List.of(new Threats.Attr("minecraft:generic.armor", "add", 6), new Threats.Attr("minecraft:generic.follow_range", "set", 48),
                    new Threats.Attr("minecraft:generic.flying_speed", "mul", 2)), java.util.Map.of("mainhand", "minecraft:iron_sword{Damage:5}", "head", "minecraft:iron_helmet", "wrist", "minecraft:stick"), "{Silent:1b}", "Wächter", "none",
                    List.of(new Threats.Loot("minecraft:emerald", 1, 3, 1.0)), List.of(Threats.ab("aura", "radius", 6, "effects", List.of("minecraft:darkness:0:100")), Threats.ab("enrage", "below", 0.5, "effects", List.of("minecraft:strength:1"))));
            var at = p.blockPosition();
            var z = Threats.create(arena, rich, at, false);
            check(z != null && z.getMaxHealth() > 39.9 && z.getHealth() > 39.9, "the health multiplier is applied and the creature starts full (" + (z == null ? "-" : z.getHealth() + "/" + z.getMaxHealth()) + ")");
            check(z != null && z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) >= 5.99 && Math.abs(z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE) - 48) < 6.5, // (vanilla gives every creature a random follow-range bonus of up to about 11 % of its base)
                    "attributes can be added and set (armor " + (z == null ? "-" : z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) + " of 2 + 6, follow range "
                            + (z == null ? "-" : z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE)) + " of 48)");
            check(z != null && z.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).is(Items.IRON_SWORD) && z.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).getDamageValue() == 5
                    && z.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.IRON_HELMET), "equipment is put on, with its own NBT");
            check(z != null && z.isSilent() && z.hasCustomName() && "Wächter".equals(z.getCustomName().getString()), "NBT and name are applied");
            var sp = z == null ? null : z.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);
            check(sp != null && sp.getAmplifier() == 1 && sp.getDuration() > 500 && sp.getDuration() <= 600, "an effect with a level and a duration");
            check(z != null && z.getTags().contains("dq_guard") && z.getTags().contains(Abilities.NO_DROPS) && z.getTags().contains(Abilities.TAG) && z.isPersistenceRequired() && !z.getPersistentData().getString(Abilities.LOOT).isEmpty(), "the creature is marked as a guard that drops nothing of its own");
            check(z != null && Abilities.read(z).size() == 2 && Abilities.read(z).get(0).kind().equals("aura") && Abilities.read(z).get(1).num("below", 0) == 0.5, "its abilities are stored in it and read back");
            check(Threats.create(arena, new Threats.Guard("minecraft:no_such_thing", 1, 1, 1, List.of()), at, false) == null, "an unknown creature is refused, not a crash");

            // enraging: once, at the health the spec says
            if (z != null) {
                z.moveTo(p.getX(), p.getY(), p.getZ());
                Abilities.step(z, 5_000_000L);
                check(!z.getTags().contains(Abilities.ENRAGED), "a healthy creature is not enraged");
                z.setHealth(z.getMaxHealth() * 0.4f);
                Abilities.step(z, 5_000_005L);
                check(z.getTags().contains(Abilities.ENRAGED) && z.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "a wounded creature is enraged and gets its effect");
                // what it drops
                var drops = new ArrayList<net.minecraft.world.entity.item.ItemEntity>();
                drops.add(new net.minecraft.world.entity.item.ItemEntity(arena, z.getX(), z.getY(), z.getZ(), new ItemStack(Items.ROTTEN_FLESH, 2)));
                drops.add(new net.minecraft.world.entity.item.ItemEntity(arena, z.getX(), z.getY(), z.getZ(), new ItemStack(Items.IRON_SWORD)));
                forge.post(new net.minecraftforge.event.entity.living.LivingDropsEvent(z, arena.damageSources().generic(), drops, 0, false));
                int emeralds = drops.stream().filter(i -> i.getItem().is(Items.EMERALD)).mapToInt(i -> i.getItem().getCount()).sum();
                check(drops.stream().noneMatch(i -> i.getItem().is(Items.ROTTEN_FLESH) || i.getItem().is(Items.IRON_SWORD)) && emeralds >= 1 && emeralds <= 3, "the drops are replaced by the list (" + emeralds + " emeralds, " + drops.size() + " stacks)");
                var xp = new net.minecraftforge.event.entity.living.LivingExperienceDropEvent(z, p, 7);
                forge.post(xp);
                check(xp.getDroppedExperience() == 0, "a creature that drops nothing gives no experience either");
                z.discard();
            }

            // the hit that carries an effect (posted as the game posts it)
            var biter = Threats.create(arena, new Threats.Guard("minecraft:spider", 1, 1, 1, List.of()).withAbilities(Threats.ab("onhit", "effects", List.of("minecraft:poison:0:100"), "chance", 1.0)), at, false);
            if (biter != null) {
                p.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                forge.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(p, arena.damageSources().mobAttack(biter), 2f));
                check(p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "a creature with the onhit ability poisons what it hits");
                p.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                forge.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(p, arena.damageSources().fall(), 2f));
                check(!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "a hit from something else does not");
                biter.discard();
            }

            // a blow wakes a lying ambusher, but not a creature that is still only because its data says so
            var lying = Threats.create(arena, new Threats.Guard("minecraft:zombie", 1, 1, 1, List.of()).withAbilities(Threats.ab("ambush", "radius", 8)), at, false);
            var statue = Threats.create(arena, new Threats.Guard("minecraft:wither_skeleton", 1, 1, 1, List.of(), List.of(), java.util.Map.of(), "{NoAI:1b}", "", "vanilla", List.of(),
                    List.of(Threats.ab("aura", "radius", 12, "effects", List.of("minecraft:darkness:0:100")))), at, false);
            if (lying != null && statue != null) {
                arena.addFreshEntity(lying); // an ambusher is made still when it joins the level
                arena.addFreshEntity(statue);
                check(lying.isNoAi() && statue.isNoAi(), "the ambusher and the still creature both start without will");
                forge.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(statue, arena.damageSources().generic(), 1f));
                forge.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(lying, arena.damageSources().generic(), 1f));
                check(!lying.isNoAi() && lying.getTags().contains(Abilities.AWAKE), "a blow wakes the ambusher");
                check(statue.isNoAi() && !statue.getTags().contains(Abilities.AWAKE), "a blow does not wake a creature that has no ambush ability");
            }
            if (lying != null) {
                lying.discard();
            }
            if (statue != null) {
                statue.discard();
            }

            // a summoner: the limit, the minions' marks, and the bond
            var boss = Threats.create(arena, new Threats.Guard("minecraft:skeleton", 1, 1, 1, List.of()).withAbilities(Threats.ab("summon", "type", "minecraft:silverfish", "count", 5, "every", 100, "delay", 10, "max", 2, "range", 30, "name", "Helfer",
                    "abilities", com.google.gson.JsonParser.parseString("[{\"kind\":\"summon\",\"type\":\"minecraft:zombie\"},{\"kind\":\"alert\",\"radius\":8}]"))), at, false);
            if (boss != null) {
                boss.moveTo(p.getX(), p.getY(), p.getZ());
                long t = 9_000_000L;
                Abilities.step(boss, t); // starts the clock
                check(Abilities.minionsOf(boss) == 0, "nothing is summoned before the delay");
                Abilities.step(boss, t + 5);
                check(Abilities.minionsOf(boss) == 0, "still nothing within the delay");
                Abilities.step(boss, t + 11);
                int made = Abilities.minionsOf(boss);
                check(made >= 1 && made <= 2, "the summoner called minions (" + made + ", count 5 but at most 2)");
                Abilities.step(boss, t + 11 + 100);
                check(Abilities.minionsOf(boss) <= 2, "it never has more than its maximum");
                var owned = Abilities.minionsOf(boss);
                check(owned >= 1, "its minions are counted as its own");
                forge.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(boss, arena.damageSources().generic()));
                check(Abilities.minionsOf(boss) == 0, "when the summoner dies, its minions are gone");
                boss.discard();
            }
        } finally {
            Abilities.anyPlayer = false;
        }

        // the three arenas
        check(Dims.ARENAS.size() == 3 && Dims.ARENAS.stream().allMatch(k -> p.server.getLevel(k) != null), "the overworld, nether and end arenas all exist");
        var nether = p.server.getLevel(Dims.ARENA_NETHER);
        var end = p.server.getLevel(Dims.ARENA_END);
        check(nether != null && Ground.roofed(nether) && !Ground.roofed(arena), "the nether arena has a ceiling, the overworld arena has not");
        check(end != null && end.getDragonFight() == null, "the end arena has no dragon fight of its own");
        check(Dims.arenaOf(Vanilla.Realm.NETHER).equals(Dims.ARENA_NETHER) && Dims.arenaOf(Vanilla.Realm.END).equals(Dims.ARENA_END) && Dims.arenaOf(Vanilla.Realm.OVERWORLD).equals(Dims.ARENA), "each realm has its own arena");

        // the wild groups of the pyramid, set down outside it and inside the fence
        var wild = Threats.lastWild;
        int planned = Threats.plan("minecraft:desert_pyramid").wild().stream().mapToInt(w -> w.groups() * w.mob().count()).sum();
        check(planned > 0 && wild.size() >= planned / 2 && wild.size() <= planned, "the pyramid's wild groups were set down (" + wild.size() + " of " + planned + ")");
        boolean outsideBox = true;
        boolean insideFence = true;
        for (var spot : wild) {
            outsideBox &= !run.box.inflatedBy(8).isInside(spot);
            insideFence &= Math.abs(spot.getX() + 0.5 - (run.center.getX() + 0.5)) <= run.half - 8 && Math.abs(spot.getZ() + 0.5 - (run.center.getZ() + 0.5)) <= run.half - 8;
        }
        check(outsideBox && insideFence, "they stand outside the structure and well inside the fence");
        check(wild.stream().allMatch(w -> w.distSqr(run.extract) >= 27 * 27), "none of them stands where the player lands");
    }

    public static String run(ServerPlayer p) {
        LOG.clear();
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Camp.teleportHome(p);
        check(Camp.inCamp(p.level()), "player is in the camp");
        check(Camp.level(p.getServer()).getWorldBorder().getSize() > 1_000_000, "the camp has no border of its own (" + (int) Camp.level(p.getServer()).getWorldBorder().getSize() + ")");
        // what both camp upgrades call after building: a camp border left over from an old version (or anything else) is opened again
        Dims.border(Camp.level(p.getServer()), 0, 0, 200);
        Camp.openBorder(Camp.level(p.getServer()));
        check(Camp.level(p.getServer()).getWorldBorder().getSize() > 1_000_000, "Camp.openBorder removes a narrow camp border (" + (int) Camp.level(p.getServer()).getWorldBorder().getSize() + ")");
        // camp gear: cobblestone in the inventory, an iron sword and a chestplate in the loadout
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.COBBLESTONE, 5));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 3);
        net.minecraft.world.SimpleContainer lo = new net.minecraft.world.SimpleContainer(9);
        lo.setItem(0, sword);
        lo.setItem(1, new ItemStack(Items.IRON_CHESTPLATE));
        r.loadout = Loadout.toList(lo, 9);
        r.stash = new ListTag();
        Stash.clearAll(p.server); // the hall is the storage: start with empty barrels
        final int deaths0 = r.deaths;
        final int wins0 = r.wins;
        r.known.clear();
        r.experienced.clear();

        String forced = System.getProperty("dq.testworld");
        boolean isForced = forced != null && !forced.isBlank();
        check(isForced || d.testWorld != 0, "the world's test-mode rule was decided at the start (" + (isForced ? "developer switch " + forced : d.testWorld == 1 ? "test world" : "survival rules") + ")");
        check(TestMode.on() == (isForced ? "on".equalsIgnoreCase(forced) : d.testWorld == 1), "test mode is on exactly in a test world");
        check(Missions.vanillaSites().size() == Vanilla.ALL.size() && Missions.vanillaSites().stream().allMatch(o -> o.mod().equals("minecraft")), "every vanilla structure is a mission, and nothing else");
        // wolves: two are in the kennel (a camp of the fourth tier brings both along)
        final int tier0 = d.tier;
        d.tier = Math.max(tier0, 4);
        r.wolves = 2;
        r.wolvesAway = 0;

        // run 1: leave, check the swap, die
        Missions.Offer o1 = new Missions.Offer("minecraft:desert_pyramid", "Wüstenpyramide", Missions.Type.LOOT, 1, "minecraft");
        String err = Missions.start(p, o1);
        check(err == null, "run 1 started (" + err + ")");
        if (err != null) {
            return String.join("\n", LOG);
        }
        check(Dims.isRun(p.level().dimension()), "player is in an expedition dimension");
        check(has(p, Items.IRON_SWORD) && has(p, Items.IRON_CHESTPLATE), "loadout is with the player");
        check(!has(p, Items.COBBLESTONE), "camp gear is not with the player");
        check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "the chestplate was put on");
        check(r.experienced.containsKey("minecraft:sharpness"), "the enchantment was noted as experienced");
        check(r.loadout.isEmpty() && !r.away.isEmpty(), "loadout and left-behind gear are recorded");
        Missions.Run s1 = Missions.RUNS.get(p.getUUID());
        var arena = (net.minecraft.server.level.ServerLevel) p.level();
        var own = s1 == null ? java.util.List.<net.minecraft.core.BlockPos>of() : StructureChests.find(arena, s1.box);
        check(s1 != null && !own.isEmpty() && s1.need >= 1, "the structure has containers of its own, and the job asks for " + (s1 == null ? 0 : s1.need) + " of them");
        check(own.stream().noneMatch(b -> arena.getBlockEntity(b) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.hasCustomName()), "no chest of ours was added to the structure");
        check(arena.getWorldBorder().getSize() < 2000, "the area is fenced (border " + (int) arena.getWorldBorder().getSize() + ")");
        check(s1 != null && Missions.isExtractionBlock(s1.extract), "the extraction stone is protected");
        check(s1 != null && !ExtractionFx.shown(arena, s1.extract) && Missions.isExtractionBlock(ExtractionFx.pane(s1.extract)),
                "no beam marks the stone while the job is open (its place stays protected)");
        if (s1 != null) {
            ExtractionFx.ready(arena, s1); // what finishing the job does
            check(arena.getBlockState(ExtractionFx.beacon(s1.extract)).is(net.minecraft.world.level.block.Blocks.BEACON) && arena.getBlockState(ExtractionFx.beacon(s1.extract).below()).is(net.minecraft.world.level.block.Blocks.IRON_BLOCK),
                    "the beam of light appears once the stone can be used");
        }
        check(s1 != null && !r.run.isEmpty(), "the run is saved in the player's record");
        // the structure's guards, and nothing else that appears by itself
        var plan = Threats.plan("minecraft:desert_pyramid");
        int planned = plan.guards().stream().mapToInt(Threats.Guard::count).sum() + plan.wild().stream().mapToInt(w -> w.groups() * w.mob().count()).sum(); // (the wild groups are guards too)
        List<net.minecraft.world.entity.Entity> guards = new ArrayList<>();
        List<net.minecraft.world.entity.animal.Wolf> wolves = new ArrayList<>();
        for (var e : arena.getAllEntities()) {
            if (e.getTags().contains("dq_guard")) {
                guards.add(e);
            }
            if (e instanceof net.minecraft.world.entity.animal.Wolf w && w.getTags().contains(Companions.TAG)) {
                wolves.add(w);
            }
        }
        check(planned > 0 && !guards.isEmpty() && guards.size() <= planned, "the pyramid has its guards (" + guards.size() + " of " + planned + " planned)");
        check(guards.stream().allMatch(g -> g instanceof net.minecraft.world.entity.Mob m && m.isPersistenceRequired()), "the guards stay (they are not despawned)");
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(arena);
        var cow = net.minecraft.world.entity.EntityType.COW.create(arena);
        check(Threats.blocks(zombie, net.minecraft.world.entity.MobSpawnType.NATURAL, 5000, 70, 5000)
                && Threats.blocks(zombie, net.minecraft.world.entity.MobSpawnType.PATROL, 0, 70, 0)
                && !Threats.blocks(zombie, net.minecraft.world.entity.MobSpawnType.SPAWNER, 0, 70, 0)
                && !Threats.blocks(zombie, net.minecraft.world.entity.MobSpawnType.COMMAND, 0, 70, 0)
                && !Threats.blocks(cow, net.minecraft.world.entity.MobSpawnType.NATURAL, 5000, 70, 5000), "hostile creatures that appear by themselves are stopped, peaceful ones and spawner or command ones are not");
        // (a wolf set down in a chunk that does not tick yet cannot be found by a query in this tick: the log line of the start says how many were placed)
        check(!wolves.isEmpty() && wolves.size() <= 2 && wolves.stream().allMatch(w -> p.getUUID().equals(w.getOwnerUUID())), "the wolves that can be found came along and are tame (" + wolves.size() + " of 2)");
        check(r.wolvesAway == 2, "the kennel knows two wolves are away");
        toolkit(p, arena, s1);
        boolean recall = false;
        for (ItemStack it : p.getInventory().items) {
            recall |= TestMode.isRecall(it);
        }
        check(recall == TestMode.on(), "the recall item is carried exactly in test mode");
        final int wolvesSeen = wolves.size();
        if (!wolves.isEmpty()) {
            wolves.get(0).kill(); // one wolf does not come home
        }
        // leaving the game and coming back: the run is taken up again from the record
        Missions.forgetAll();
        check(!Missions.inRun(p.getUUID()), "(the game was closed)");
        check(Missions.resume(p) && Missions.inRun(p.getUUID()), "the run is taken up again");
        s1 = Missions.RUNS.get(p.getUUID());
        for (var b : StructureChests.find((net.minecraft.server.level.ServerLevel) p.level(), s1.box).stream().limit(Math.max(1, s1.need)).toList()) {
            Missions.onContainerOpened(p, b);
        }
        check(s1.done, "opening the structure's own containers completes a loot mission");
        p.getInventory().add(new ItemStack(Items.DIAMOND, 3)); // loot found in the run
        p.hurt(p.damageSources().genericKill(), 10_000f);
        check(Camp.inCamp(p.level()), "after death the player is back in the camp");
        check(has(p, Items.COBBLESTONE) && !has(p, Items.IRON_SWORD) && !has(p, Items.DIAMOND), "camp gear is back, loadout and loot are gone");
        check(p.getHealth() > 0 && !p.isDeadOrDying(), "the player is alive");
        check(r.mission.isEmpty() && r.deaths == deaths0 + (TestMode.on() ? 0 : 1), TestMode.on() ? "the mission is closed, and a death in a test world is an abort (not counted)" : "the mission is closed and counted as a death");
        check(r.wolves == wolvesSeen - 1 && r.wolvesAway == 0, "the wolf that died is gone from the kennel, the others that were found came home (" + r.wolves + " of " + wolvesSeen + " found)");
        d.tier = tier0;
        check(Gifts.isHandbook("patchouli:guide_book") && !Gifts.isHandbook("minecraft:book"), "guide books are recognised");
        check(Stash.count(p.server, Items.DIAMOND) == (TestMode.on() ? 3 : 0), TestMode.on() ? "in a test world nothing is lost: the loot of the failed run is in the hall" : "the loot of a failed run is not in the hall");
        int swords1 = Stash.count(p.server, Items.IRON_SWORD); // 1 in a test world (the failed run's loadout came back), else 0
        check(arena.getWorldBorder().getSize() > 1_000_000 && r.run.isEmpty(), "after the run the border is wide again and the saved run is gone");

        // run 2: succeed
        r.loadout = Loadout.toList(lo, 9);
        Missions.Offer o2 = new Missions.Offer("minecraft:ancient_city", "Antike Stadt", Missions.Type.HUNT, 2, "minecraft");
        err = Missions.start(p, o2);
        check(err == null, "run 2 started (" + err + ")");
        if (err != null) {
            return String.join("\n", LOG);
        }
        Missions.Run st = Missions.RUNS.get(p.getUUID());
        check(st != null && st.target != null, "a hunt target exists");
        var target = ((net.minecraft.server.level.ServerLevel) p.level()).getEntity(st.target);
        check(target != null && target.getTags().contains("dq_target"), "the target is a loaded entity");
        p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 7));
        if (target != null) {
            target.kill();
        }
        check(st.done, "killing the target completes the objective");
        boolean clicked = Missions.onExtractionClick(p, st.extract);
        check(clicked, "the extraction stone accepted the click");
        check(Camp.inCamp(p.level()), "after extraction the player is in the camp");
        check(Stash.count(p.server, Items.GOLD_INGOT) == 7, "the loot is in the hall's barrels");
        check(Stash.count(p.server, Items.IRON_SWORD) == swords1 && r.loadout.stream().anyMatch(t -> ItemStack.of((net.minecraft.nbt.CompoundTag) t).is(Items.IRON_SWORD)),
                "the surviving loadout is back in the loadout slot, not in the hall");
        check(Stash.count(p.server, Items.EMERALD) > 0, "the reward items are in the hall");
        check(r.wins == wins0 + 1, "the win was counted");
        check(has(p, Items.COBBLESTONE), "camp gear is back");
        hall(p, d, r);
        layout(p, d);
        facilities(p, d);
        familyJobs();
        research(p, d, r);
        long fails = LOG.stream().filter(s -> s.contains("FAIL")).count();
        String sum = "[rogue-test] " + (LOG.size() - fails) + " passed, " + fails + " failed";
        DeutschQuest.LOGGER.info(sum);
        return sum;
    }

    /** Every job of every mission family is a known kind, has a German name and (for desks) a story line, so nothing shows a raw key to the player. */
    private static void familyJobs() {
        java.util.Set<String> types = java.util.Set.of("recover", "rescue", "hunt", "investigate", "destroy", "activate", "defend", "extract", "free");
        java.util.Set<String> where = java.util.Set.of("", "high", "low", "far", "near", "any");
        java.util.List<String> bad = new java.util.ArrayList<>();
        for (var f : dev.deutschquest.campaign.Families.all().values()) {
            for (var v : f.variants()) {
                java.util.List<dev.deutschquest.campaign.Family.Obj> all = new java.util.ArrayList<>(v.required());
                all.addAll(v.optional());
                for (var o : all) {
                    String at = f.id() + "/" + v.id() + "/" + o.type() + ":" + o.key();
                    if (!types.contains(o.type())) {
                        bad.add(at + " unknown job type");
                    }
                    if (!where.contains(o.where())) {
                        bad.add(at + " unknown where-rule " + o.where());
                    }
                    if (o.type().equals("extract")) {
                        continue;
                    }
                    String label = Objectives.label(new Objectives.Obj(o.type(), o.key(), o.count(), false));
                    boolean plain = o.type().equals("recover") || o.type().equals("rescue") || o.type().equals("hunt");
                    if (plain && !Objectives.tagged(o.key()) && !o.key().equals("recovery") && Objectives.nameOf(o.key()).equals(o.key())) {
                        bad.add(at + " has no German name (" + label + ")");
                    }
                    if (!plain && label.contains(o.key())) {
                        bad.add(at + " shows its raw key (" + label + ")");
                    }
                    if ((o.type().equals("investigate") || o.type().equals("activate")) && Objectives.finding(o.key()).equals("Du findest einen Hinweis.")) {
                        bad.add(at + " has no story line");
                    }
                }
            }
        }
        check(bad.isEmpty(), "every job of every family reads well" + (bad.isEmpty() ? "" : ": " + bad));
    }

    /** The research: a sample, experience levels, time, materials for the rare ones; one project at a time. */
    private static void research(ServerPlayer p, RogueData d, RogueData.Rec r) {
        r.known.clear();
        r.experienced.clear();
        r.researching = "";
        long now = p.server.overworld().getGameTime();
        check(Research.cost("minecraft:sharpness").levels() > 0 && Research.cost("minecraft:sharpness").needs().isEmpty(), "a common enchantment costs levels and no material");
        check(!Research.cost("minecraft:mending").needs().isEmpty(), "a rare treasure enchantment needs material (" + Research.cost("minecraft:mending") + ")");
        check(Research.cost("minecraft:mending").ticks() > Research.cost("minecraft:sharpness").ticks(), "a rarer enchantment takes longer");
        String sharp = "minecraft:sharpness";
        // nothing brought home: nothing to research
        Research.start(p, d, sharp);
        check(r.researching.isEmpty(), "an enchantment that was not brought home cannot be researched");
        r.experienced.put(sharp, "item.minecraft.iron_sword");
        Research.start(p, d, sharp);
        check(r.researching.isEmpty(), "no sample, no research");
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 2);
        p.getInventory().add(sword);
        p.experienceLevel = 0;
        Research.start(p, d, sharp);
        check(r.researching.isEmpty(), "too few experience levels: no research");
        p.experienceLevel = 30;
        Research.start(p, d, sharp);
        check(sharp.equals(r.researching), "with a sample and enough levels the research starts");
        check(p.experienceLevel == 30 - Research.cost(sharp).levels(), "the levels were paid (" + p.experienceLevel + ")");
        check(r.researchReady > now, "the project takes time");
        check(has(p, Items.IRON_SWORD), "the sample stays with the player");
        Research.finish(p, d);
        check(!r.known.contains(sharp), "a project that is not finished yet gives nothing");
        r.experienced.put("minecraft:sweeping", "item.minecraft.iron_sword");
        Research.start(p, d, "minecraft:sweeping");
        check(!"minecraft:sweeping".equals(r.researching) && sharp.equals(r.researching), "only one project at a time");
        r.researchReady = p.server.overworld().getGameTime();
        Research.finish(p, d);
        check(r.known.contains(sharp) && !r.experienced.containsKey(sharp) && r.researching.isEmpty(), "a finished project unlocks the enchantment");
        // a rare one: needs material from the hall
        String mend = "minecraft:mending";
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        net.minecraft.world.item.EnchantedBookItem.addEnchantment(book, new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.MENDING, 1));
        Stash.add(p.server, book);
        r.experienced.put(mend, "item.minecraft.enchanted_book");
        p.experienceLevel = 40;
        Stash.take(p.server, Items.LAPIS_LAZULI, 1000);
        Stash.take(p.server, Items.DIAMOND, 1000);
        Stash.take(p.server, Items.ENDER_PEARL, 1000);
        Research.start(p, d, mend);
        check(r.researching.isEmpty() && p.experienceLevel == 40, "without the material nothing is paid and nothing starts");
        for (Research.Need n : Research.cost(mend).needs()) {
            Stash.add(p.server, new ItemStack(n.item(), n.n()));
        }
        Research.start(p, d, mend);
        check(mend.equals(r.researching), "with a book in the hall and the material the research starts");
        check(Stash.count(p.server, Items.LAPIS_LAZULI) == 0 && Stash.count(p.server, Items.DIAMOND) == 0, "the material left the hall");
        r.researching = "";
        r.known.clear();
        r.experienced.clear();
        Stash.take(p.server, Items.ENCHANTED_BOOK, 1000);
        // the catalogue in the research building
        var mods = EnchantBrowser.byMod();
        check(!mods.isEmpty() && mods.keySet().iterator().next().equals("minecraft") && mods.get("minecraft").contains("minecraft:sharpness"), "the catalogue lists Minecraft first (" + mods.size() + " sources)");
        int total = mods.values().stream().mapToInt(java.util.List::size).sum();
        check(total == net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.keySet().size(), "the catalogue holds every registered enchantment (" + total + ")");
        boolean allBefore = dev.deutschquest.Settings.enchantBrowserAll;
        dev.deutschquest.Settings.enchantBrowserAll = false;
        if (!TestMode.on()) {
            check(!EnchantBrowser.visible(r, "minecraft:sharpness"), "an unresearched enchantment stays hidden in the catalogue");
            r.known.add("minecraft:sharpness");
            check(EnchantBrowser.visible(r, "minecraft:sharpness") && EnchantBrowser.listOf(r, "minecraft").get(0).equals("minecraft:sharpness"), "a researched enchantment is readable and listed first");
        }
        dev.deutschquest.Settings.enchantBrowserAll = true;
        check(EnchantBrowser.visible(r, "minecraft:mending"), "the config option opens the whole catalogue");
        dev.deutschquest.Settings.enchantBrowserAll = allBefore;
        EnchantBrowser.open(p, d);
        EnchantBrowser.openMod(p, d, "minecraft", 0);
        EnchantBrowser.openMod(p, d, "minecraft", 99);
        check(true, "the catalogue screens open without an error");
        r.known.clear();
    }

    /** Every workshop, once built, stands in the camp with its station block registered, named, captioned and routed to a menu. */
    private static void facilities(ServerPlayer p, RogueData d) {
        var camp = Camp.level(p.server);
        check(camp.getEntitiesOfClass(net.minecraft.world.entity.decoration.Painting.class, new net.minecraft.world.phys.AABB(-60, Camp.GROUND, -60, 60, Camp.GROUND + 20, 60)).isEmpty(), "the camp has no paintings");
        for (String f : Facilities.ALL) {
            if (Facilities.isStall(f)) {
                continue;
            }
            int before = d.campaign.level(f);
            d.campaign.facilities.put(f, 1);
            Facilities.build(camp, d, f);
            Labels.keep(p.server);
            var at = d.stations.get(f);
            check(at != null && camp.getBlockState(at).is(Facilities.block(f)), "the " + f + " stands with its station block (" + at + ")");
            check(at != null && f.equals(Camp.stationAt(d, at)), "the block of the " + f + " is its station");
            check(!Camp.stationName(f).equals(f), "the " + f + " has a proper name (" + Camp.stationName(f) + ")");
            check(at != null && !Camp.stationHint(f).equals("Rechtsklick"), "the " + f + " has its own hint");
            check(at != null && Labels.near(camp, at.above(2), 4), "the " + f + " has its caption");
            d.campaign.facilities.put(f, before);
        }
        d.setDirty();
    }
}
