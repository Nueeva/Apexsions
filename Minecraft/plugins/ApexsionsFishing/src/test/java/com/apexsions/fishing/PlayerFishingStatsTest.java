package com.apexsions.fishing;

import com.apexsions.fishing.model.PlayerFishingStats;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerFishingStatsTest {

    @Test
    void recordsCatchesHeaviestAndPerSpeciesPersonalBests() {
        UUID uuid = UUID.randomUUID();
        PlayerFishingStats stats = new PlayerFishingStats(uuid);

        assertEquals(0L, stats.getTotalFishCaught());
        assertEquals("-", stats.getHeaviestFishName());
        assertFalse(stats.hasDiscoveredSpecies("raw_cod"));

        stats.recordCatch("raw_cod", "<white>Ikan Kod Atlantik</white>", 2.5, false);
        stats.recordCatch("RAW_COD", "<white>Ikan Kod Atlantik</white>", 1.2, false);
        stats.recordCatch("bluefin_tuna", "<aqua>Tuna Sirip Biru</aqua>", 52.4, false);
        stats.recordCatch("celestial_aether_koi", "<gradient:#ec4899:#38bdf8>Koi Aetherion</gradient>", 1420.75, true);

        assertEquals(4L, stats.getTotalFishCaught());
        assertEquals(2.5 + 1.2 + 52.4 + 1420.75, stats.getTotalWeightCaught(), 1e-6);
        assertEquals(1, stats.getSecretCatches());
        assertEquals(1420.75, stats.getHeaviestFishWeight(), 1e-6);
        assertEquals("<gradient:#ec4899:#38bdf8>Koi Aetherion</gradient>", stats.getHeaviestFishName());

        assertTrue(stats.hasDiscoveredSpecies("raw_cod"));
        assertTrue(stats.hasDiscoveredSpecies("BLUEFIN_TUNA"));
        assertEquals(2.5, stats.getPersonalBest("raw_cod"), 1e-6);
        assertEquals(52.4, stats.getPersonalBest("bluefin_tuna"), 1e-6);
        assertEquals(1420.75, stats.getPersonalBest("celestial_aether_koi"), 1e-6);
        assertEquals(3, stats.getPersonalBestPerSpecies().size());
    }

    @Test
    void virtualBaitNeverBecomesNegative() {
        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());

        assertFalse(stats.consumeVirtualBait());
        assertEquals(0, stats.getVirtualBait());

        stats.addVirtualBait(2);
        assertEquals(2, stats.getVirtualBait());
        assertTrue(stats.consumeVirtualBait());
        assertEquals(1, stats.getVirtualBait());
        assertTrue(stats.consumeVirtualBait());
        assertEquals(0, stats.getVirtualBait());
        assertFalse(stats.consumeVirtualBait());

        stats.setVirtualBait(-100);
        assertEquals(0, stats.getVirtualBait());
    }

    @Test
    void autoFishingAndCurrencyPreferencesDefaultAndToggle() {
        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());

        assertTrue(stats.isAutoFishingEnabled());
        assertFalse(stats.isPreferDiamondCurrency());

        stats.setAutoFishingEnabled(false);
        stats.setPreferDiamondCurrency(true);

        assertFalse(stats.isAutoFishingEnabled());
        assertTrue(stats.isPreferDiamondCurrency());
    }
}
