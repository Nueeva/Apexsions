package com.apexsions.fishing;

import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.TrapRecord;
import com.apexsions.fishing.service.FishTrapService;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.FishingGearService;
import com.apexsions.fishing.service.FishingTotemService;
import com.apexsions.fishing.service.PrimeFishDeliveryService;
import com.apexsions.fishing.service.VaultStorageManager;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class FishingV59Wave2Test {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("FishingSkill costs increase monotonically and respect max level 5")
    void fishingSkillCostMonotonicityAndBounds() {
        assertEquals(6, FishingSkill.values().length);
        for (FishingSkill skill : FishingSkill.values()) {
            assertEquals(skill, FishingSkill.fromId(skill.getId()));
            long prev = 0L;
            for (int lv = 1; lv <= FishingSkill.MAX_LEVEL; lv++) {
                long cost = skill.calculateUpgradeCost(lv);
                assertTrue(cost > prev, "Cost must strictly increase for " + skill + " lv " + lv);
                prev = cost;
            }
            assertEquals(skill.getTotalBonus(FishingSkill.MAX_LEVEL),
                    skill.getTotalBonus(99), 1e-6);
            assertEquals(0.0, skill.getTotalBonus(-2), 1e-6);
        }
    }

    @Test
    @DisplayName("PrimeFishDeliveryService rotates deterministically every 6 hours with 2 Prime fish and 3 distinct contracts")
    void primeFishAndDeliveryRotation() {
        List<FishingLootItem> pool = List.of(
                new FishingLootItem("river_gudgeon", Material.COD, "Wader", FishRarity.COMMON, CatchType.FISH, 20, 0.3, 2.0, 65, "", 3001, "ANY", "ANY", FishingEnvironment.WATER),
                new FishingLootItem("golden_carp", Material.SALMON, "Mas", FishRarity.UNCOMMON, CatchType.FISH, 10, 1.0, 5.0, 180, "", 3002, "ANY", "ANY", FishingEnvironment.WATER),
                new FishingLootItem("ember_guppy", Material.COD, "Guppy Bara", FishRarity.COMMON, CatchType.FISH, 20, 0.4, 2.0, 110, "", 3037, "ANY", "ANY", FishingEnvironment.LAVA),
                new FishingLootItem("ender_salmon", Material.SALMON, "Salmon Ender", FishRarity.RARE, CatchType.FISH, 8, 2.5, 10.0, 540, "", 3044, "ANY", "ANY", FishingEnvironment.VOID)
        );
        long b1 = PrimeFishDeliveryService.getCurrentRotationBucket(0L);
        long b2 = PrimeFishDeliveryService.getCurrentRotationBucket(PrimeFishDeliveryService.ROTATION_MS + 10L);
        assertNotEquals(b1, b2);

        List<String> primes1 = PrimeFishDeliveryService.computePrimeFishIds(b1, pool);
        assertEquals(primes1, PrimeFishDeliveryService.computePrimeFishIds(b1, pool), "Same bucket must stay deterministic");
        assertEquals(2, primes1.size());
        assertNotEquals(primes1.get(0), primes1.get(1));

        var contracts = PrimeFishDeliveryService.buildContractsForBucket(b1, pool);
        assertEquals(3, contracts.size());
        assertEquals(3, contracts.stream().map(PrimeFishDeliveryService.DeliveryContract::fishId).distinct().count());
    }

    @Test
    @DisplayName("FishingGearService scales Angler set bonuses across 0..4 pieces and formats radar lines cleanly")
    void anglerSetBonusAndRadarSummary() {
        assertEquals(0.0, FishingGearService.computeSetBonus(0).luckBonus(), 1e-6);
        assertEquals(0.0, FishingGearService.computeSetBonus(1).luckBonus(), 1e-6);
        assertEquals(0.08, FishingGearService.computeSetBonus(2).luckBonus(), 1e-6);
        assertEquals(0.15, FishingGearService.computeSetBonus(3).luckBonus(), 1e-6);
        var full = FishingGearService.computeSetBonus(4);
        assertEquals(0.25, full.luckBonus(), 1e-6);
        assertEquals(0.18, full.weightBonus(), 1e-6);
        assertEquals(0.20, full.entropyBonus(), 1e-6);
        assertEquals(0.15, full.xpBonus(), 1e-6);

        var lines = FishingGearService.buildRadarSummaryLines(
                "OCEAN", FishingEnvironment.WATER, "Dermaga", "Lucky Chum",
                true, true, 4, 12, List.of("Koi Mas")
        );
        assertTrue(lines.size() >= 6);
        assertTrue(lines.stream().anyMatch(l -> l.contains("OCEAN")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("4/4 pcs")));
    }

    @Test
    @DisplayName("FishTrap lazy math, TrapRecord codec, and VaultStorageManager persistence round-trip skills/deliveries/traps")
    void fishTrapAndPersistenceRoundTrip() {
        assertEquals(0, FishTrapService.computePendingCatches(0L, 300_000L, 12));
        assertEquals(0, FishTrapService.computePendingCatches(299_999L, 300_000L, 12));
        assertEquals(1, FishTrapService.computePendingCatches(300_000L, 300_000L, 12));
        assertEquals(5, FishTrapService.computePendingCatches(1_550_000L, 300_000L, 12));
        assertEquals(12, FishTrapService.computePendingCatches(99_000_000L, 300_000L, 12));

        TrapRecord rec = new TrapRecord("world_nether", 12, 34, -56, FishingEnvironment.LAVA, 1000L, 2000L, 1);
        TrapRecord decoded = TrapRecord.deserialize(rec.serialize());
        assertEquals(rec, decoded);
        assertNull(TrapRecord.deserialize("corrupt"));

        UUID uuid = UUID.randomUUID();
        VaultStorageManager s1 = new VaultStorageManager(tempDir.toFile(), 1, 10, Logger.getLogger("Wave2Test1"));
        PlayerFishingStats stats = s1.getStats(uuid);
        stats.setSkillLevel(FishingSkill.TREASURE_HUNTER.getId(), 4);
        stats.setSkillLevel(FishingSkill.MERCHANT_EYE.getId(), 2);
        stats.markDeliveryClaimed("deliv_100_0");
        stats.addTrap(rec);
        s1.savePlayerDataSync(uuid);

        VaultStorageManager s2 = new VaultStorageManager(tempDir.toFile(), 1, 10, Logger.getLogger("Wave2Test2"));
        PlayerFishingStats loaded = s2.getStats(uuid);
        assertEquals(4, loaded.getSkillLevel(FishingSkill.TREASURE_HUNTER.getId()));
        assertEquals(2, loaded.getSkillLevel(FishingSkill.MERCHANT_EYE.getId()));
        assertEquals(6, loaded.getTotalSkillLevels());
        assertTrue(loaded.hasClaimedDelivery("deliv_100_0"));
        assertEquals(1, loaded.getTraps().size());
        assertEquals(rec, loaded.getTraps().get(0));
    }

    @Test
    @DisplayName("FishingTotemService validates exact 3-block vertical structures and Derby supports 5 modes")
    void totemValidationAndFiveDerbyModes() {
        assertTrue(FishingTotemService.isValidTotemMaterials(Material.GOLD_BLOCK, Material.PRISMARINE, Material.LANTERN));
        assertTrue(FishingTotemService.isValidTotemMaterials(Material.DIAMOND_BLOCK, Material.SEA_LANTERN, Material.BEACON));
        assertFalse(FishingTotemService.isValidTotemMaterials(Material.COBBLESTONE, Material.PRISMARINE, Material.LANTERN));
        assertFalse(FishingTotemService.isValidTotemMaterials(Material.GOLD_BLOCK, Material.DIRT, Material.LANTERN));
        assertFalse(FishingTotemService.isValidTotemMaterials(Material.GOLD_BLOCK, Material.SEA_LANTERN, Material.TORCH));

        assertEquals(5, FishingDerbyService.DerbyMode.values().length);
        assertEquals(1, FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.MOST_CATCHES, FishRarity.SECRET, 100.0));
        assertTrue(FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.SMALLEST_FISH, FishRarity.COMMON, 0.4)
                > FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.SMALLEST_FISH, FishRarity.SECRET, 200.0));
        assertTrue(FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.BIGGEST_FISH, FishRarity.COMMON, 50.0)
                > FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.BIGGEST_FISH, FishRarity.SECRET, 5.0));
        assertEquals(250, FishingDerbyService.calculateModePoints(FishingDerbyService.DerbyMode.TOTAL_WEIGHT, FishRarity.RARE, 25.0));
    }
}
