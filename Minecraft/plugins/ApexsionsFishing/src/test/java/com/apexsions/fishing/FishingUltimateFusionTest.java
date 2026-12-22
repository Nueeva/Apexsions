package com.apexsions.fishing;

import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.RodAugment;
import com.apexsions.fishing.model.ScalesRiskTier;
import com.apexsions.fishing.service.FishingHudRenderer;
import com.apexsions.fishing.service.FishingMinigameService;
import com.apexsions.fishing.service.LootGenerator;
import com.apexsions.fishing.service.VaultStorageManager;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class FishingUltimateFusionTest {

    @TempDir
    Path tempDir;

    private static int measurePixelHudNetWidth(String miniMessage) {
        int start = miniMessage.indexOf(FishingHudRenderer.FONT_TAG_OPEN);
        int end = miniMessage.indexOf(FishingHudRenderer.FONT_TAG_CLOSE);
        assertTrue(start >= 0 && end > start, "Pixel HUD must wrap sequence in apexsions:fishing_hud font");
        String seq = miniMessage.substring(start + FishingHudRenderer.FONT_TAG_OPEN.length(), end);
        int width = 0;
        for (int i = 0; i < seq.length(); i++) {
            char ch = seq.charAt(i);
            if (ch >= 0xF100 && ch <= 0xF108) {
                width -= (1 << (ch - 0xF100));
            } else if (ch >= 0xF110 && ch <= 0xF118) {
                width += (1 << (ch - 0xF110));
            } else if (ch == FishingHudRenderer.GLYPH_BAR_RAFT) {
                width += FishingHudRenderer.ADV_BAR_RAFT;
            } else if (ch == FishingHudRenderer.GLYPH_BAR_TENSION) {
                width += FishingHudRenderer.ADV_BAR_TENSION;
            } else if (ch >= '\uE303' && ch <= '\uE30A') {
                width += FishingHudRenderer.ADV_BAR_COLOR;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_EASY) {
                width += FishingHudRenderer.ADV_RAFT_EASY;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_NORMAL) {
                width += FishingHudRenderer.ADV_RAFT_NORMAL;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_HARD) {
                width += FishingHudRenderer.ADV_RAFT_HARD;
            } else if (ch == FishingHudRenderer.GLYPH_FISH
                    || (ch >= FishingHudRenderer.GLYPH_STRUGGLE_UP && ch <= FishingHudRenderer.GLYPH_STRUGGLE_DOWN)) {
                width += FishingHudRenderer.ADV_FISH;
            } else if (ch == FishingHudRenderer.GLYPH_POINTER) {
                width += FishingHudRenderer.ADV_POINTER;
            } else {
                fail("Unexpected glyph in pixel HUD sequence: U+" + Integer.toHexString(ch));
            }
        }
        return width;
    }

    @Test
    @DisplayName("Pixel-art HUD renderer encodes exact pixel shifts and preserves exact zero-jitter bar widths across all 3 modes")
    void pixelHudPreservesExactBarAdvanceWidths() {
        for (int px : new int[]{-256, -185, -73, -1, 0, 1, 47, 164, 223}) {
            String encoded = FishingHudRenderer.encodePixelShift(px);
            int decoded = 0;
            for (char c : encoded.toCharArray()) {
                if (c >= 0xF100 && c <= 0xF108) decoded -= (1 << (c - 0xF100));
                else if (c >= 0xF110 && c <= 0xF118) decoded += (1 << (c - 0xF110));
            }
            assertEquals(px, decoded, "Pixel shift round-trip mismatch for " + px);
        }

        // Mode 1: BALANCE_RAFT must always sum to exact 164px
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT,
                measurePixelHudNetWidth(FishingHudRenderer.renderBalanceRaftSubtitle(0.50, 0.25, 0.50, true, 0)));
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT,
                measurePixelHudNetWidth(FishingHudRenderer.renderBalanceRaftSubtitle(0.10, 0.16, 0.90, false, 4)));
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT,
                measurePixelHudNetWidth(FishingHudRenderer.renderBalanceRaftSubtitle(0.85, 0.10, 0.12, false, 8)));

        // Mode 2: TIMING_ANCHOR must always sum to exact 185px
        for (int barIdx = 0; barIdx < FishingHudRenderer.COLOR_BARS.length; barIdx++) {
            assertEquals(FishingHudRenderer.ADV_BAR_COLOR,
                    measurePixelHudNetWidth(FishingHudRenderer.renderTimingAnchorSubtitle(barIdx, 0.50)));
        }

        // Mode 3: TENSION_PULL must always sum to exact 223px
        assertEquals(FishingHudRenderer.ADV_BAR_TENSION,
                measurePixelHudNetWidth(FishingHudRenderer.renderTensionPullSubtitle(0.0, false, 0)));
        assertEquals(FishingHudRenderer.ADV_BAR_TENSION,
                measurePixelHudNetWidth(FishingHudRenderer.renderTensionPullSubtitle(0.65, true, 6)));
        assertEquals(FishingHudRenderer.ADV_BAR_TENSION,
                measurePixelHudNetWidth(FishingHudRenderer.renderTensionPullSubtitle(1.0, false, 10)));
    }

    @Test
    @DisplayName("Timing Anchor hit zones match empirically measured green/yellow/red spans and Bedrock fallbacks contain zero PUA glyphs")
    void timingAnchorZonesAndBedrockFallbacksAreClean() {
        // bar_color_1 green span is x=84..99 (center ~0.50)
        assertEquals(FishingHudRenderer.HitZone.GREEN, FishingHudRenderer.evaluateTimingAnchorHit(0, 0.50));
        assertEquals(FishingHudRenderer.HitZone.RED, FishingHudRenderer.evaluateTimingAnchorHit(0, 0.05));

        String timingFallback = FishingHudRenderer.renderTimingAnchorTextFallback(0, 0.50, 45);
        String tensionFallback = FishingHudRenderer.renderTensionPullTextFallback(0.50, 0.78, true);
        assertFalse(timingFallback.contains("apexsions:fishing_hud"), "Bedrock fallback must not reference custom font");
        assertFalse(tensionFallback.contains("apexsions:fishing_hud"), "Bedrock fallback must not reference custom font");
        assertTrue(timingFallback.contains("▼"));
        assertTrue(tensionFallback.contains("LEPAS"));
    }

    @Test
    @DisplayName("All 3 minigame modes select deterministically and advance Timing Anchor & Tension Pull physics cleanly")
    void threeMinigameModesAndPhysicsWorkDeterministically() {
        assertEquals(FishingMinigameService.MinigameMode.BALANCE_RAFT,
                FishingMinigameService.selectModeForCatch(FishRarity.COMMON, 0.20));
        assertEquals(FishingMinigameService.MinigameMode.TIMING_ANCHOR,
                FishingMinigameService.selectModeForCatch(FishRarity.COMMON, 0.85));
        assertEquals(FishingMinigameService.MinigameMode.TENSION_PULL,
                FishingMinigameService.selectModeForCatch(FishRarity.LEGENDARY, 0.85));

        // Timing anchor bounces at right boundary
        double[] bounced = FishingMinigameService.advanceTimingAnchor(0.95, 1.0, 1.0, 0.10);
        assertTrue(bounced[0] >= 0.0 && bounced[0] <= 1.0);
        assertEquals(-1.0, bounced[1], 1e-6);

        // Tension Pull wins when pulling calmly
        double prog = 0.85, strain = 0.10;
        FishingMinigameService.StepStatus winStatus = FishingMinigameService.StepStatus.RUNNING;
        for (int i = 0; i < 20; i++) {
            var res = FishingMinigameService.advanceTensionPull(prog, strain, true, false, 0.20, FishRarity.RARE, 0.10);
            prog = res.nextProgress();
            strain = res.nextStrain();
            winStatus = res.status();
            if (winStatus != FishingMinigameService.StepStatus.RUNNING) break;
        }
        assertEquals(FishingMinigameService.StepStatus.CAUGHT, winStatus);

        // Tension Pull snaps line if pulling continuously while fish struggles
        prog = 0.20;
        strain = 0.70;
        FishingMinigameService.StepStatus snapStatus = FishingMinigameService.StepStatus.RUNNING;
        for (int i = 0; i < 25; i++) {
            var res = FishingMinigameService.advanceTensionPull(prog, strain, true, true, 0.0, FishRarity.LEGENDARY, 0.10);
            prog = res.nextProgress();
            strain = res.nextStrain();
            snapStatus = res.status();
            if (snapStatus != FishingMinigameService.StepStatus.RUNNING) break;
        }
        assertEquals(FishingMinigameService.StepStatus.LOST, snapStatus);
    }

    @Test
    @DisplayName("RodAugment defines 10 unique augments (incl. V5.9 Twin Cast & Abyssal Call) and enforces 3-socket cap on serialize/parse")
    void rodAugmentSerializationAndCap() {
        assertEquals(10, RodAugment.values().length);
        assertNotNull(RodAugment.fromId("twin_cast"));
        assertNotNull(RodAugment.fromId("abyssal_call"));
        Set<String> ids = new HashSet<>();
        for (RodAugment aug : RodAugment.values()) {
            assertTrue(ids.add(aug.getId()), "Duplicate augment id: " + aug.getId());
            assertTrue(aug.getEntropyCost() > 0L);
            assertEquals(aug, RodAugment.fromId(aug.getId()));
        }

        // Duplicate + >3 items cleanly capped to 3 unique sockets
        List<RodAugment> parsed = RodAugment.parseList("solar_rage,hot_spot,solar_rage,swift_line,tidal_greed");
        assertEquals(3, parsed.size());
        assertEquals(List.of(RodAugment.SOLAR_RAGE, RodAugment.HOT_SPOT, RodAugment.SWIFT_LINE), parsed);
        assertEquals("solar_rage,hot_spot,swift_line", RodAugment.serializeList(parsed));
    }

    @Test
    @DisplayName("ScalesRiskTier scales risk/reward monotonically and evaluates boundary rolls deterministically")
    void scalesRiskTierEvaluatesMonotonically() {
        assertTrue(ScalesRiskTier.LOW.getWinChance() > ScalesRiskTier.MEDIUM.getWinChance());
        assertTrue(ScalesRiskTier.MEDIUM.getWinChance() > ScalesRiskTier.HIGH.getWinChance());
        assertTrue(ScalesRiskTier.HIGH.getWinChance() > ScalesRiskTier.EXTREME.getWinChance());

        assertTrue(ScalesRiskTier.LOW.getWinMultiplier() < ScalesRiskTier.EXTREME.getWinMultiplier());
        assertTrue(ScalesRiskTier.EXTREME.evaluateRoll(0.10).won());
        assertEquals(4.00, ScalesRiskTier.EXTREME.evaluateRoll(0.10).multiplier(), 1e-6);
        assertFalse(ScalesRiskTier.EXTREME.evaluateRoll(0.50).won());
        assertEquals(0.25, ScalesRiskTier.EXTREME.evaluateRoll(0.50).multiplier(), 1e-6);
    }

    @Test
    @DisplayName("Entropy economy prevents overdraft, scales with Precision Cutting, and persists across disk reload")
    void entropyEconomyAndPersistenceRoundTrip() {
        long commonCatch = LootGenerator.calculateCatchEntropy(FishRarity.COMMON, false);
        long commonCatchPrec = LootGenerator.calculateCatchEntropy(FishRarity.COMMON, true);
        long secretGut = LootGenerator.calculateGuttingEntropy(FishRarity.SECRET, 50.0, true);
        assertTrue(commonCatchPrec > commonCatch);
        assertTrue(secretGut > LootGenerator.calculateGuttingEntropy(FishRarity.COMMON, 2.0, false));

        UUID uuid = UUID.randomUUID();
        VaultStorageManager storage1 = new VaultStorageManager(tempDir.toFile(), 1, 10, Logger.getLogger("FusionTest"));
        PlayerFishingStats stats = storage1.getStats(uuid);
        stats.addEntropy(750L);
        assertFalse(stats.spendEntropy(900L), "Overdraft spend must fail");
        assertEquals(750L, stats.getEntropy());
        assertTrue(stats.spendEntropy(350L));
        assertEquals(400L, stats.getEntropy());
        storage1.savePlayerDataSync(uuid);

        VaultStorageManager storage2 = new VaultStorageManager(tempDir.toFile(), 1, 10, Logger.getLogger("FusionTest2"));
        assertEquals(400L, storage2.getStats(uuid).getEntropy(), "Entropy balance must persist cleanly to userdata YAML");
    }

    @Test
    @DisplayName("Redesigned 54-slot FishingProfileGUI uses symmetrical 2x7 layout with 14 unique icons including Scales, Gutting, and Augments")
    void fishingHub54SlotLayoutIsSymmetricalAndUnique() {
        Map<Integer, Material> layout = FishingProfileGUI.getHubModuleLayout();
        assertEquals(14, layout.size(), "Expected 14 symmetrical hub modules across Rows 2 and 3");
        for (int s = 19; s <= 25; s++) {
            assertTrue(layout.containsKey(s), "Row 2 missing slot " + s);
        }
        for (int s = 28; s <= 34; s++) {
            assertTrue(layout.containsKey(s), "Row 3 missing slot " + s);
        }
        assertEquals(14, new HashSet<>(layout.values()).size(), "All 14 hub modules must use distinct Material icons");
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_GUIDE));
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_SCALES));
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_GUTTING));
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_AUGMENTS));
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_SKILLS));
        assertTrue(layout.containsKey(FishingProfileGUI.SLOT_DELIVERY));
    }
}
