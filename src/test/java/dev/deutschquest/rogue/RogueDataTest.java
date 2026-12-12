package dev.deutschquest.rogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** What the camp remembers: the storage hall, the shopkeeper, the coins and the kits survive saving, and a station may be several blocks. */
class RogueDataTest {
    @Test
    void campAndHallRoundTrip() {
        RogueData d = new RogueData();
        d.tier = 4;
        d.campVersion = Camp.VERSION;
        d.hallBarrels.add(new BlockPos(28, 65, 10));
        d.hallBarrels.add(new BlockPos(28, 66, 11));
        d.hallConnector = new BlockPos(28, 65, 12);
        d.hallTerminal = new BlockPos(27, 65, 12);
        d.hallInterior = new BoundingBox(20, 65, 9, 28, 67, 15);
        d.shopNpc = new BlockPos(24, 66, -6);
        d.shopYaw = 90f;
        d.stations.put(Camp.RESEARCH, new BlockPos(-18, 66, -20));
        d.stations.put(Camp.RESEARCH + "#1", new BlockPos(-18, 66, -21));
        UUID id = UUID.randomUUID();
        RogueData.Rec r = d.of(id);
        r.coins = 123;
        r.kits = 0b10100;
        r.wissen = 77;

        CompoundTag tag = d.save(new CompoundTag());
        RogueData back = RogueData.fromNbt(tag);
        assertEquals(4, back.tier);
        assertEquals(Camp.VERSION, back.campVersion);
        assertEquals(d.hallBarrels, back.hallBarrels);
        assertEquals(d.hallConnector, back.hallConnector);
        assertEquals(d.hallTerminal, back.hallTerminal);
        assertEquals(d.hallInterior, back.hallInterior);
        assertEquals(d.shopNpc, back.shopNpc);
        assertEquals(90f, back.shopYaw);
        assertEquals(123, back.of(id).coins);
        assertEquals(0b10100, back.of(id).kits);
        assertEquals(77, back.of(id).wissen);
        // both lecterns of the research house are the research station
        assertEquals(Camp.RESEARCH, Camp.stationAt(back, new BlockPos(-18, 66, -20)));
        assertEquals(Camp.RESEARCH, Camp.stationAt(back, new BlockPos(-18, 66, -21)));
        assertNull(Camp.stationAt(back, new BlockPos(0, 66, 0)));
    }

    @Test
    void anOldCampIsRecognisedAsOld() {
        RogueData d = RogueData.fromNbt(new CompoundTag());
        assertEquals(0, d.campVersion, "a record from before the new layout has no version, so the camp is rebuilt once");
        assertNull(d.hallTerminal);
    }

    @Test
    void hallRulesLetPlayersAddBarrelsButNotTakeTheHallApart() {
        RogueData d = new RogueData();
        d.hallInterior = new BoundingBox(20, 65, 9, 28, 67, 15);
        BlockPos barrel = new BlockPos(28, 65, 10);
        d.hallBarrels.add(barrel);
        d.hallConnector = new BlockPos(28, 65, 12);
        d.hallTerminal = new BlockPos(27, 65, 12);
        assertTrue(Hall.mayPlace(d, new BlockPos(26, 65, 12)), "free floor in the hall");
        assertTrue(!Hall.mayPlace(d, barrel), "the hall's own barrels stay");
        assertTrue(!Hall.mayPlace(d, d.hallConnector), "the connector stays");
        assertTrue(!Hall.mayPlace(d, d.hallTerminal), "the terminal stays");
        assertTrue(!Hall.mayPlace(d, new BlockPos(40, 65, 12)), "outside the hall nothing may be built");
        assertNotNull(d.hallInterior);
    }

    @Test
    void theProgressionItemsAreLockedAndNothingElse() {
        assertTrue(StorageLock.locked(new ResourceLocation("toms_storage", "ts.crafting_terminal")));
        assertTrue(StorageLock.locked(new ResourceLocation("toms_storage", "ts.wireless_terminal")));
        assertTrue(StorageLock.locked(new ResourceLocation("toms_storage", "ts.adv_wireless_terminal")));
        assertTrue(StorageLock.locked(new ResourceLocation("sophisticatedstorage", "basic_to_copper_tier_upgrade")));
        assertTrue(StorageLock.locked(new ResourceLocation("sophisticatedstorage", "gold_to_diamond_tier_upgrade")));
        assertTrue(StorageLock.locked(new ResourceLocation("sophisticatedstorage", "stack_upgrade_tier_3")));
        assertTrue(StorageLock.locked(new ResourceLocation("sophisticatedstorage", "stack_upgrade_omega_tier")));
        // the plain storage and everything of other mods stays craftable
        assertTrue(!StorageLock.locked(new ResourceLocation("toms_storage", "ts.storage_terminal")));
        assertTrue(!StorageLock.locked(new ResourceLocation("toms_storage", "ts.inventory_connector")));
        assertTrue(!StorageLock.locked(new ResourceLocation("toms_storage", "ts.inventory_cable")));
        assertTrue(!StorageLock.locked(new ResourceLocation("sophisticatedstorage", "barrel")));
        assertTrue(!StorageLock.locked(new ResourceLocation("sophisticatedstorage", "pickup_upgrade")));
        assertTrue(!StorageLock.locked(new ResourceLocation("minecraft", "barrel")));
    }
}
