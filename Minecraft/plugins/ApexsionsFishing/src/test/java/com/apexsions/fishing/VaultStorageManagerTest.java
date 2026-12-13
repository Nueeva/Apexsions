package com.apexsions.fishing;

import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.service.VaultStorageManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultStorageManagerTest {

    @Test
    void saveAllPersistsStatsOnlyPlayersWithoutOpeningVault(@TempDir Path tempDir) {
        Logger logger = Logger.getLogger("VaultStorageManagerTest");
        VaultStorageManager manager = new VaultStorageManager(tempDir.toFile(), 1, 30, logger);

        // Player A: ONLY fishes (in statsCache, NEVER opened /vault so absent from vaultCache)
        UUID statsOnlyUuid = UUID.randomUUID();
        PlayerFishingStats statsA = manager.getStats(statsOnlyUuid);
        statsA.recordCatch("bluefin_tuna", "<aqua>Tuna Sirip Biru</aqua>", 48.5, false);
        statsA.recordCatch("leviathan_essence", "<gradient:#ec4899:#8b5cf6>Inti Leviathan</gradient>", 1250.0, true);
        statsA.setVirtualBait(175);
        statsA.setAutoFishingEnabled(false);
        statsA.setPreferDiamondCurrency(true);

        // Player B: ONLY unlocked vault pages (in vaultCache, NEVER caught fish)
        UUID vaultOnlyUuid = UUID.randomUUID();
        PlayerVaultData vaultB = manager.getVaultData(vaultOnlyUuid);
        vaultB.setUnlockedPages(5);

        // Player C: Both stats and vault active
        UUID bothUuid = UUID.randomUUID();
        manager.getVaultData(bothUuid).setUnlockedPages(8);
        manager.getStats(bothUuid).recordCatch("raw_cod", "<white>Ikan Kod Atlantik</white>", 3.1, false);
        manager.getStats(bothUuid).setVirtualBait(42);

        // Act: shutdown saveAll() must flush union(vaultCache, statsCache)
        manager.saveAll();

        assertTrue(new File(tempDir.toFile(), statsOnlyUuid + ".yml").exists(),
                "Stats-only player YAML must be written on saveAll()");
        assertTrue(new File(tempDir.toFile(), vaultOnlyUuid + ".yml").exists(),
                "Vault-only player YAML must be written on saveAll()");
        assertTrue(new File(tempDir.toFile(), bothUuid + ".yml").exists(),
                "Combined player YAML must be written on saveAll()");

        // Verify cold reload into a fresh manager
        VaultStorageManager reloaded = new VaultStorageManager(tempDir.toFile(), 1, 30, logger);

        PlayerFishingStats reloadedA = reloaded.getStats(statsOnlyUuid);
        assertEquals(2L, reloadedA.getTotalFishCaught());
        assertEquals(1298.5, reloadedA.getTotalWeightCaught(), 1e-6);
        assertEquals(1250.0, reloadedA.getHeaviestFishWeight(), 1e-6);
        assertEquals("<gradient:#ec4899:#8b5cf6>Inti Leviathan</gradient>", reloadedA.getHeaviestFishName());
        assertEquals(1, reloadedA.getSecretCatches());
        assertEquals(175, reloadedA.getVirtualBait());
        assertFalse(reloadedA.isAutoFishingEnabled());
        assertTrue(reloadedA.isPreferDiamondCurrency());
        assertEquals(48.5, reloadedA.getPersonalBest("bluefin_tuna"), 1e-6);
        assertEquals(1250.0, reloadedA.getPersonalBest("leviathan_essence"), 1e-6);

        PlayerVaultData reloadedB = reloaded.getVaultData(vaultOnlyUuid);
        assertEquals(5, reloadedB.getUnlockedPages());

        PlayerVaultData reloadedCVault = reloaded.getVaultData(bothUuid);
        PlayerFishingStats reloadedCStats = reloaded.getStats(bothUuid);
        assertEquals(8, reloadedCVault.getUnlockedPages());
        assertEquals(1L, reloadedCStats.getTotalFishCaught());
        assertEquals(42, reloadedCStats.getVirtualBait());
    }
}
