package com.apexsions.fishing;

import com.apexsions.fishing.listener.FishingListener;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.service.AFKFishingService;
import com.apexsions.fishing.service.FishingMinigameService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FischMinigameAndRodsTest {

    @Test
    @DisplayName("All 15 V5.3 3D Fishing rods in rods.yml have valid CMD (1001..1015), control, resilience, and passives")
    void rodsCatalogMatchesFischSpecs() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("rods.yml");
        assertNotNull(stream, "rods.yml must exist on test classpath");

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        ConfigurationSection rodsSec = cfg.getConfigurationSection("rods");
        assertNotNull(rodsSec, "rods section must exist in rods.yml");

        Set<String> expectedRods = Set.of(
                "standard_autocatch",
                "lucky_autocatch",
                "trident_rod",
                "rod_of_the_depths",
                "destiny_rod",
                "heavens_rod",
                "galaxy_astral_rod",
                "solterra_sunfire_rod",
                "verdant_earth_rod",
                "jade_mystic_rod",
                "emerald_emissary_rod",
                "stellar_nebula_rod",
                "crimson_rose_rod",
                "wukong_imperial_rod",
                "dragonic_born_rod"
        );
        Set<String> keys = rodsSec.getKeys(false);
        assertEquals(15, keys.size(), "Expected 15 rods in V5.3 rods.yml");
        assertTrue(keys.containsAll(expectedRods), "Missing expected Fisch rod IDs: " + expectedRods);

        Set<Integer> cmds = new HashSet<>();
        for (String key : keys) {
            int cmd = rodsSec.getInt(key + ".custom-model-data", 0);
            assertTrue(cmd >= 1001 && cmd <= 1015, "Rod " + key + " CMD must be in 1001..1015");
            assertTrue(cmds.add(cmd), "Duplicate rod CustomModelData " + cmd);
            assertFalse(rodsSec.getString(key + ".display-name", "").isBlank(), "Missing display-name for " + key);
            assertFalse(rodsSec.getString(key + ".passive", "").isBlank(), "Missing passive for " + key);
        }

        assertEquals("ATLANTEAN_SLASH", rodsSec.getString("trident_rod.passive"));
        assertEquals("SHADOW_ECHO", rodsSec.getString("rod_of_the_depths.passive"));
        assertEquals("SHINY_PRISM", rodsSec.getString("destiny_rod.passive"));
        assertEquals("HEAVENLY_BLESSING", rodsSec.getString("heavens_rod.passive"));
        assertEquals("ASTRAL_VORTEX", rodsSec.getString("galaxy_astral_rod.passive"));
        assertEquals("SOLAR_FLARE", rodsSec.getString("solterra_sunfire_rod.passive"));
        assertEquals("VERDANT_BLOOM", rodsSec.getString("verdant_earth_rod.passive"));
        assertEquals("JADE_SERENITY", rodsSec.getString("jade_mystic_rod.passive"));
        assertEquals("TOXIC_SURGE", rodsSec.getString("emerald_emissary_rod.passive"));
        assertEquals("STELLAR_TIDE", rodsSec.getString("stellar_nebula_rod.passive"));
        assertEquals("PETAL_CHARM", rodsSec.getString("crimson_rose_rod.passive"));
        assertEquals("MONKEY_KING_LUCK", rodsSec.getString("wukong_imperial_rod.passive"));
        assertEquals("DRAGON_FURY", rodsSec.getString("dragonic_born_rod.passive"));
    }

    @Test
    @DisplayName("Destiny Rod widens control bar compared to standard rod")
    void calculateBarHalfWidthScalesWithControlAndRarity() {
        double standardCommon = FishingMinigameService.calculateBarHalfWidth(0.0, FishRarity.COMMON);
        double destinyCommon = FishingMinigameService.calculateBarHalfWidth(0.30, FishRarity.COMMON);
        double secretBase = FishingMinigameService.calculateBarHalfWidth(0.0, FishRarity.SECRET);

        assertTrue(destinyCommon > standardCommon, "Destiny Rod high control must yield wider capture bar");
        assertTrue(standardCommon > secretBase, "Secret fish must narrow the capture bar compared to Common");
        assertTrue(FishingMinigameService.calculateBarHalfWidth(-0.5, FishRarity.SECRET) >= 0.09);
        assertTrue(FishingMinigameService.calculateBarHalfWidth(1.0, FishRarity.COMMON) <= 0.36);
    }

    @Test
    @DisplayName("Minigame progress reaches CAUGHT when fish stays inside bar and drops to LOST outside")
    void minigameAdvanceStepReachesCaughtAndLost() {
        FishingMinigameService.MinigamePhysicsState catchState = new FishingMinigameService.MinigamePhysicsState(
                0.50, 0.0, 0.25, 0.50, 0.50, 10.0, 0.85, 0.40, FishRarity.COMMON
        );
        FishingMinigameService.StepStatus lastStatus = FishingMinigameService.StepStatus.RUNNING;
        for (int i = 0; i < 20; i++) {
            var out = FishingMinigameService.advanceStep(catchState, 0.10, i % 2 == 0, 0.0);
            lastStatus = out.status();
            if (lastStatus == FishingMinigameService.StepStatus.CAUGHT) break;
        }
        assertEquals(FishingMinigameService.StepStatus.CAUGHT, lastStatus);

        FishingMinigameService.MinigamePhysicsState loseState = new FishingMinigameService.MinigamePhysicsState(
                0.15, 0.0, 0.10, 0.90, 0.90, 10.0, 0.10, 0.0, FishRarity.LEGENDARY
        );
        loseState.graceRemainingSec = 0.0;
        FishingMinigameService.StepStatus loseStatus = FishingMinigameService.StepStatus.RUNNING;
        for (int i = 0; i < 40; i++) {
            var out = FishingMinigameService.advanceStep(loseState, 0.10, false, 0.0);
            loseStatus = out.status();
            if (loseStatus == FishingMinigameService.StepStatus.LOST) break;
        }
        assertEquals(FishingMinigameService.StepStatus.LOST, loseStatus);
    }

    @Test
    @DisplayName("Track renderer displays fish diamond marker and valid slot fills")
    void renderBarTrackContainsFishMarker() {
        String insideTrack = FishingMinigameService.renderBarTrack(0.50, 0.18, 0.50, true, 24);
        assertTrue(insideTrack.contains("◆"), "Track must display fish marker ◆");
        assertTrue(insideTrack.contains("<green>█</green>"), "Inside track must highlight capture zone green");

        String outsideTrack = FishingMinigameService.renderBarTrack(0.20, 0.12, 0.85, false, 24);
        assertTrue(outsideTrack.contains("<red><bold>◆</bold></red>"), "Outside fish marker must turn red");
        assertTrue(outsideTrack.contains("<#38bdf8>█</#38bdf8>"));
    }

    @Test
    @DisplayName("FishingRodData exposes passive labels and clamps control/resilience safely")
    void fishingRodDataClampsAndFormatsPassives() {
        FishingRodData trident = new FishingRodData(
                "trident_rod", "Trident Rod", false, 0.45, 0.25, 13, 8,
                180000, 0, true, 1003, List.of("Desc"), java.util.Map.of(),
                0.08, 0.12, "ATLANTEAN_SLASH"
        );
        assertEquals(0.08, trident.getControl(), 1e-6);
        assertEquals(0.12, trident.getResilience(), 1e-6);
        assertTrue(trident.getPassiveDisplayLabel().contains("Atlantean Slash"));

        for (String passive : List.of("SOLAR_FLARE", "VERDANT_BLOOM", "JADE_SERENITY", "TOXIC_SURGE",
                "STELLAR_TIDE", "PETAL_CHARM", "MONKEY_KING_LUCK", "DRAGON_FURY")) {
            FishingRodData expRod = new FishingRodData(
                    "test_" + passive, "Test Rod", false, 0.5, 0.5, 10, 20,
                    1000, 0, true, 1015, List.of("Desc"), java.util.Map.of(),
                    0.2, 0.2, passive
            );
            assertFalse(expRod.getPassiveDisplayLabel().isBlank(), "Missing passive label for " + passive);
            assertTrue(FishingMinigameService.resolvePassiveProgressGainRate(passive) > 0.26,
                    "V5.3 expansion passive should improve reel progress rate: " + passive);
        }
        assertTrue(FishingMinigameService.resolvePassiveProgressGainRate("DRAGON_FURY")
                > FishingMinigameService.resolvePassiveProgressGainRate("ASTRAL_VORTEX"));
    }

    @Test
    @DisplayName("cancelSession does not notify player when no active minigame session exists")
    void cancelSessionDoesNotNotifyWhenIdle() {
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.isOnline()).thenReturn(true);

        FishingMinigameService minigame = new FishingMinigameService(plugin);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(uuid)).thenReturn(player);
            minigame.cancelSession(uuid, "<red>Tali terlepas! Joran diganti saat reel.</red>");
            verify(player, never()).sendActionBar(any(Component.class));
        }
    }

    @Test
    @DisplayName("Hotbar slot change and offhand swap do not trigger minigame cancel message when not fishing")
    void hotbarAndSwapEventsDoNotNotifyWhenNotFishing() {
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        AFKFishingService afkService = mock(AFKFishingService.class);
        FishingMinigameService minigame = new FishingMinigameService(plugin);

        when(plugin.getAfkFishingService()).thenReturn(afkService);
        when(plugin.getMinigameService()).thenReturn(minigame);
        when(plugin.getBobberService()).thenReturn(null);

        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);

        FishingListener listener = new FishingListener(plugin);
        listener.onItemHeldChange(new PlayerItemHeldEvent(player, 0, 1));
        listener.onSwapHand(new PlayerSwapHandItemsEvent(player, null, null));

        verify(afkService, times(2)).cancelCast(player);
        verify(player, never()).sendActionBar(any(Component.class));
        verify(player, never()).sendMessage(any(Component.class));
    }
}
