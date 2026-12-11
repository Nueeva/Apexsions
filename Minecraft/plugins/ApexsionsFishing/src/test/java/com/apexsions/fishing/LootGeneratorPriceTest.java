package com.apexsions.fishing;

import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.service.LootGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootGeneratorPriceTest {

    @Test
    void commonFishUsesSingleMultiplierWithoutDoubleScaling() {
        // Common raw_cod: base 60, min 0.5, max 3.5
        assertEquals(60L, LootGenerator.calculateFishPrice(60.0, 0.5, 0.5, 3.5));
        assertEquals(75L, LootGenerator.calculateFishPrice(60.0, 2.0, 0.5, 3.5));
        assertEquals(90L, LootGenerator.calculateFishPrice(60.0, 3.5, 0.5, 3.5));
        // Critical heavyweight (> maxWeight) adds modest +25% (1.75x cap)
        assertEquals(105L, LootGenerator.calculateFishPrice(60.0, 4.5, 0.5, 3.5));
        assertEquals(105L, LootGenerator.calculateFishPrice(60.0, 999.0, 0.5, 3.5));
    }

    @Test
    void secretFishCriticalCatchCappedAt350k() {
        // Secret celestial_aether_koi: base 200,000, min 600, max 2000
        assertEquals(200_000L, LootGenerator.calculateFishPrice(200_000.0, 600.0, 600.0, 2000.0));
        assertEquals(250_000L, LootGenerator.calculateFishPrice(200_000.0, 1300.0, 600.0, 2000.0));
        assertEquals(300_000L, LootGenerator.calculateFishPrice(200_000.0, 2000.0, 600.0, 2000.0));
        assertEquals(350_000L, LootGenerator.calculateFishPrice(200_000.0, 2400.0, 600.0, 2000.0));
        assertEquals(350_000L, LootGenerator.calculateFishPrice(200_000.0, 99_999.0, 600.0, 2000.0));
    }

    @Test
    void handlesDivisionByZeroAndInvalidInputsSafely() {
        // maxWeight == minWeight must not produce NaN or throw
        long sameBoundsPrice = LootGenerator.calculateFishPrice(100.0, 5.0, 5.0, 5.0);
        assertEquals(100L, sameBoundsPrice);

        // maxWeight < minWeight still handled cleanly
        long invertedBoundsPrice = LootGenerator.calculateFishPrice(100.0, 5.0, 10.0, 5.0);
        assertEquals(100L, invertedBoundsPrice);

        // Weight below minWeight clamps weightRatio to 0.0
        assertEquals(100L, LootGenerator.calculateFishPrice(100.0, 0.1, 2.0, 10.0));

        // Zero, negative, and NaN base prices return 0
        assertEquals(0L, LootGenerator.calculateFishPrice(0.0, 5.0, 1.0, 10.0));
        assertEquals(0L, LootGenerator.calculateFishPrice(-50.0, 5.0, 1.0, 10.0));
        assertEquals(0L, LootGenerator.calculateFishPrice(Double.NaN, 5.0, 1.0, 10.0));
    }

    @Test
    void qualityStarsHandlesNormalAndZeroSpanBounds() {
        assertEquals(1, LootGenerator.calculateQualityStars(1.0, 1.0, 5.0));
        assertEquals(3, LootGenerator.calculateQualityStars(3.0, 1.0, 5.0));
        assertEquals(5, LootGenerator.calculateQualityStars(5.0, 1.0, 5.0));
        assertEquals(5, LootGenerator.calculateQualityStars(8.0, 1.0, 5.0));
        int zeroSpanStars = LootGenerator.calculateQualityStars(5.0, 5.0, 5.0);
        assertTrue(zeroSpanStars >= 1 && zeroSpanStars <= 5);
    }

    @Test
    void fishRarityMultipliersAreUnityToPreventDoubleScaling() {
        for (FishRarity rarity : FishRarity.values()) {
            assertEquals(1.0, rarity.getPriceMultiplier(), 1e-9,
                    "Rarity " + rarity + " should not apply a second price multiplier");
        }
    }
}
