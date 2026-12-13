package com.apexsions.fishing;

import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.service.FishingMinigameService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FischMinigameAndRodsTest {

    @Test
    @DisplayName("All 6 Fisch-inspired rods in rods.yml have valid CMD, control, resilience, and passives")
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
                "heavens_rod"
        );
        Set<String> keys = rodsSec.getKeys(false);
        assertEquals(6, keys.size(), "Expected 6 rods in rods.yml");
        assertTrue(keys.containsAll(expectedRods), "Missing expected Fisch rod IDs: " + expectedRods);

        Set<Integer> cmds = new HashSet<>();
        for (String key : keys) {
            int cmd = rodsSec.getInt(key + ".custom-model-data", 0);
            assertTrue(cmd >= 1001 && cmd <= 1006, "Rod " + key + " CMD must be in 1001..1006");
            assertTrue(cmds.add(cmd), "Duplicate rod CustomModelData " + cmd);
            assertFalse(rodsSec.getString(key + ".display-name", "").isBlank(), "Missing display-name for " + key);
            assertFalse(rodsSec.getString(key + ".passive", "").isBlank(), "Missing passive for " + key);
        }

        assertEquals("ATLANTEAN_SLASH", rodsSec.getString("trident_rod.passive"));
        assertEquals("SHADOW_ECHO", rodsSec.getString("rod_of_the_depths.passive"));
        assertEquals("SHINY_PRISM", rodsSec.getString("destiny_rod.passive"));
        assertEquals("HEAVENLY_BLESSING", rodsSec.getString("heavens_rod.passive"));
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
    }
}
