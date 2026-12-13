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
        // every fence on the north wall of the palisade must be joined to exactly the neighbours it can join (posts between them differ by tier)
        int fences = 0;
        int wrong = 0;
        for (int x = -Camp.CORE + 1; x < Camp.CORE; x++) {
            var pos = new net.minecraft.core.BlockPos(x, Camp.GROUND + 1, -Camp.CORE);
            var st = camp.getBlockState(pos);
            if (!(st.getBlock() instanceof net.minecraft.world.level.block.FenceBlock fb)) {
                continue;
            }
            fences++;
            for (var dir : new net.minecraft.core.Direction[] {net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST}) {
                var np = pos.relative(dir);
                var ns = camp.getBlockState(np);
                boolean should = fb.connectsTo(ns, ns.isFaceSturdy(camp, np, dir.getOpposite()), dir.getOpposite());
                boolean is = st.getValue(dir == net.minecraft.core.Direction.EAST ? net.minecraft.world.level.block.FenceBlock.EAST : net.minecraft.world.level.block.FenceBlock.WEST);
                if (should != is) {
                    wrong++;
                }
            }
        }
        check(fences >= 6 && wrong == 0, "every fence of the palisade is joined to the neighbours it can join (" + fences + " fences, " + wrong + " wrong)");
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

    public static String run(ServerPlayer p) {
        LOG.clear();
        RogueData d = RogueData.get(p.server);
        RogueData.Rec r = d.of(p.getUUID());
        Camp.teleportHome(p);
        check(Camp.inCamp(p.level()), "player is in the camp");
        check(Camp.level(p.getServer()).getWorldBorder().getSize() < 1000, "the camp is fenced by its border (" + (int) Camp.level(p.getServer()).getWorldBorder().getSize() + ")");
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
        r.wissen = 0;
        final int deaths0 = r.deaths;
        final int wins0 = r.wins;
        r.known.clear();
        r.experienced.clear();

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
        check(s1 != null && s1.cache != null && arena.getBlockState(s1.cache).is(net.minecraft.world.level.block.Blocks.CHEST), "the loot chest stands in the middle of the structure");
        check(arena.getWorldBorder().getSize() < 2000, "the area is fenced (border " + (int) arena.getWorldBorder().getSize() + ")");
        check(s1 != null && Missions.isExtractionBlock(s1.extract), "the extraction stone is protected");
        check(s1 != null && !r.run.isEmpty(), "the run is saved in the player's record");
        // leaving the game and coming back: the run is taken up again from the record
        Missions.forgetAll();
        check(!Missions.inRun(p.getUUID()), "(the game was closed)");
        check(Missions.resume(p) && Missions.inRun(p.getUUID()), "the run is taken up again");
        s1 = Missions.RUNS.get(p.getUUID());
        Missions.onContainerOpened(p, s1.cache);
        check(s1.done, "opening the loot chest completes a loot mission");
        p.getInventory().add(new ItemStack(Items.DIAMOND, 3)); // loot found in the run
        p.hurt(p.damageSources().genericKill(), 10_000f);
        check(Camp.inCamp(p.level()), "after death the player is back in the camp");
        check(has(p, Items.COBBLESTONE) && !has(p, Items.IRON_SWORD) && !has(p, Items.DIAMOND), "camp gear is back, loadout and loot are gone");
        check(p.getHealth() > 0 && !p.isDeadOrDying(), "the player is alive");
        check(r.mission.isEmpty() && r.deaths == deaths0 + 1, "the mission is closed and counted as a death");
        check(Stash.count(p.server, Items.DIAMOND) == 0, "the loot of a failed run is not in the hall");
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
        check(Stash.count(p.server, Items.IRON_SWORD) == 1, "the surviving loadout is in the hall");
        check(Stash.count(p.server, Items.EMERALD) > 0, "the reward items are in the hall");
        check(r.wissen > 0 && r.wins == wins0 + 1, "Wissen was paid (" + r.wissen + ")");
        check(has(p, Items.COBBLESTONE), "camp gear is back");
        hall(p, d, r);
        layout(p, d);
        // research: a wrong description does not unlock, a right one does
        r.experienced.put("minecraft:sharpness", "item.minecraft.iron_sword");
        r.known.clear();
        Enchants.submit(p, d, "minecraft:sharpness", "Das ist ein Fisch im Wasser und sonst nichts weiter.");
        check(!r.known.contains("minecraft:sharpness"), "a wrong description does not unlock the enchantment");
        int before = r.wissen;
        Enchants.submit(p, d, "minecraft:sharpness", "Die Verzauberung erhöht den Schaden, den man mit der Waffe im Nahkampf anrichtet.");
        check(r.known.contains("minecraft:sharpness") && !r.experienced.containsKey("minecraft:sharpness"), "a right description unlocks the enchantment");
        check(r.wissen > before, "research paid Wissen");
        long fails = LOG.stream().filter(s -> s.contains("FAIL")).count();
        String sum = "[rogue-test] " + (LOG.size() - fails) + " passed, " + fails + " failed";
        DeutschQuest.LOGGER.info(sum);
        return sum;
    }
}
