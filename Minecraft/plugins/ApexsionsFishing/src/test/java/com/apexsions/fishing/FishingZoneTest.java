package com.apexsions.fishing;

import com.apexsions.fishing.model.FishingZone;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FishingZoneTest {

    @Test
    void normalizesSwappedCoordinatesAndContainsBoundsCorrectly() {
        FishingZone zone = new FishingZone(
                "Danau_Utama", "<#38bdf8>Danau Utama</#38bdf8>", "world",
                50, 80, 100,
                10, 60, 20,
                true, 1.5, 1.8, 1.2, 1.4
        );

        assertEquals("danau_utama", zone.getName());
        assertEquals(10, zone.getMinX());
        assertEquals(50, zone.getMaxX());
        assertEquals(60, zone.getMinY());
        assertEquals(80, zone.getMaxY());
        assertEquals(20, zone.getMinZ());
        assertEquals(100, zone.getMaxZ());

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        World nether = mock(World.class);
        when(nether.getName()).thenReturn("world_nether");

        assertTrue(zone.contains(new Location(world, 10, 60, 20)));
        assertTrue(zone.contains(new Location(world, 50, 80, 100)));
        assertTrue(zone.contains(new Location(world, 25.5, 70.2, 60.8)));

        assertFalse(zone.contains(new Location(world, 9, 70, 50)));
        assertFalse(zone.contains(new Location(world, 51, 70, 50)));
        assertFalse(zone.contains(new Location(world, 25, 59, 50)));
        assertFalse(zone.contains(new Location(nether, 25, 70, 50)));
        assertFalse(zone.contains(null));
    }

    @Test
    void volumeUses64BitLongWithoutIntegerOverflow() {
        // 2000 x 2000 x 2000 = 8,000,000,000 > Integer.MAX_VALUE (2,147,483,647)
        FishingZone hugeZone = new FishingZone(
                "samudra_luas", "Samudra Luas", "world",
                -1000, -1000, -1000,
                999, 999, 999,
                true, 1.0, 1.0, 1.0, 1.0
        );

        assertEquals(8_000_000_000L, hugeZone.getVolume());
    }

    @Test
    void clampsMultipliersAndRoundTripsSerialization() {
        FishingZone zone = new FishingZone(
                "teluk", "<aqua>Teluk</aqua>", "world",
                0, 64, 0,
                10, 74, 10,
                false, 0.2, -3.0, 0.5, 0.0
        );

        assertEquals(1.0, zone.getRateMultiplier(), 1e-9);
        assertEquals(1.0, zone.getRarityMultiplier(), 1e-9);
        assertEquals(1.0, zone.getWeightMultiplier(), 1e-9);
        assertEquals(1.0, zone.getXpMultiplier(), 1e-9);

        zone.setRateMultiplier(2.25);
        zone.setRarityMultiplier(1.75);
        zone.setWeightMultiplier(1.3);
        zone.setXpMultiplier(1.6);

        Map<String, Object> serialized = zone.serialize();
        FishingZone restored = FishingZone.deserialize("teluk", serialized);
        assertNotNull(restored);
        assertEquals("teluk", restored.getName());
        assertEquals("world", restored.getWorldName());
        assertEquals(11L * 11L * 11L, restored.getVolume());
        assertFalse(restored.isAfkAllowed());
        assertEquals(2.25, restored.getRateMultiplier(), 1e-9);
        assertEquals(1.75, restored.getRarityMultiplier(), 1e-9);
        assertEquals(1.3, restored.getWeightMultiplier(), 1e-9);
        assertEquals(1.6, restored.getXpMultiplier(), 1e-9);
    }
}
