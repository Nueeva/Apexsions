package com.apexsions.fishing;

import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.AFKFishingService;
import com.apexsions.fishing.service.VaultStorageManager;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AFKFishingAndBaitShopTest {

    @Test
    void isWaterBlockRecognizesWaterPlantsAndWaterloggedBlocks() {
        Block water = mock(Block.class);
        when(water.getType()).thenReturn(Material.WATER);
        assertTrue(AFKFishingService.isWaterBlock(water));

        Block kelp = mock(Block.class);
        when(kelp.getType()).thenReturn(Material.KELP_PLANT);
        assertTrue(AFKFishingService.isWaterBlock(kelp));

        Block seagrass = mock(Block.class);
        when(seagrass.getType()).thenReturn(Material.SEAGRASS);
        assertTrue(AFKFishingService.isWaterBlock(seagrass));

        Block waterlogged = mock(Block.class);
        Waterlogged wlData = mock(Waterlogged.class);
        when(wlData.isWaterlogged()).thenReturn(true);
        when(waterlogged.getType()).thenReturn(Material.OAK_SLAB);
        when(waterlogged.getBlockData()).thenReturn(wlData);
        assertTrue(AFKFishingService.isWaterBlock(waterlogged));

        Block stone = mock(Block.class);
        when(stone.getType()).thenReturn(Material.STONE);
        assertFalse(AFKFishingService.isWaterBlock(stone));
        assertFalse(AFKFishingService.isWaterBlock(null));
    }

    @Test
    void toggleAutoFishingUpdatesPlayerPreference(@TempDir Path tempDir) {
        VaultStorageManager storage = new VaultStorageManager(tempDir.toFile(), 1, 30, Logger.getLogger("AFKFishingTest"));
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        when(plugin.getVaultStorage()).thenReturn(storage);
        when(plugin.isEnabled()).thenReturn(false);

        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);

        AFKFishingService service = new AFKFishingService(plugin);
        assertTrue(service.isAutoFishingEnabled(player));

        boolean afterFirstToggle = service.toggleAutoFishing(player);
        assertFalse(afterFirstToggle);
        assertFalse(service.isAutoFishingEnabled(player));

        service.setAutoFishingEnabled(player, true);
        assertTrue(service.isAutoFishingEnabled(player));

        PlayerFishingStats stats = storage.getStats(uuid);
        assertTrue(stats.isAutoFishingEnabled());
    }
}
