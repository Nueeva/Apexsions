package com.apexsions.core.level.stat;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.player.PlayerDataService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlayerAttributeHealthGateTest {

    @Test
    @DisplayName("Level health bonus stays 0.0 before choosing a kingdom and activates after choosing")
    void gatesLevelHealthOnChosenKingdom() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getName()).thenReturn("ApexsionsCore");

        PlayerDataService dataService = mock(PlayerDataService.class);
        when(plugin.getPlayerDataService()).thenReturn(dataService);

        UUID uuid = UUID.randomUUID();
        PlayerData playerData = PlayerData.createDefault(uuid, "NewCitizen");
        playerData.setLevel(5); // Level 5 would normally grant +1.0 HP
        when(dataService.getCached(uuid)).thenReturn(Optional.of(playerData));

        PlayerAttributeService service = new PlayerAttributeService(plugin);

        // 1. Before choosing kingdom -> 0.0 health bonus (keeps base 20.0 HP even at Lv 1 or Lv 5)
        assertFalse(service.hasChosenKingdom(uuid));
        assertEquals(0.0, service.resolveEffectiveHealthBonus(uuid, 1), 0.0001);
        assertEquals(0.0, service.resolveEffectiveHealthBonus(uuid, 5), 0.0001);

        // 2. After choosing kingdom -> level 5 (+1.0 HP) bonus is active
        playerData.setRegionId(UUID.randomUUID());
        assertTrue(service.hasChosenKingdom(uuid));
        assertEquals(1.0, service.resolveEffectiveHealthBonus(uuid, 5), 0.0001);

        // 3. After kingdom reset -> drops back to 0.0 health bonus
        playerData.setRegionId(null);
        assertFalse(service.hasChosenKingdom(uuid));
        assertEquals(0.0, service.resolveEffectiveHealthBonus(uuid, 5), 0.0001);
    }
}
