package com.apexsions.fishing;

import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.service.CustomLiquidBobberService;
import com.apexsions.fishing.service.FishLeapAnimator;
import com.apexsions.fishing.service.FishingHudRenderer;
import com.apexsions.fishing.service.FishingMinigameService;
import com.apexsions.fishing.service.FishingSpotService;
import com.apexsions.fishing.service.SeaCreatureService;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FishingV59Wave1Test {

    private static int measureV59SequenceWidth(String miniMessage) {
        int start = miniMessage.indexOf(FishingHudRenderer.FONT_TAG_OPEN);
        int end = miniMessage.indexOf(FishingHudRenderer.FONT_TAG_CLOSE);
        assertTrue(start >= 0 && end > start, "Pixel HUD sequence must wrap in apexsions:fishing_hud");
        String seq = miniMessage.substring(start + FishingHudRenderer.FONT_TAG_OPEN.length(), end);
        int width = 0;
        for (int i = 0; i < seq.length(); i++) {
            char ch = seq.charAt(i);
            if (ch >= 0xF100 && ch <= 0xF108) {
                width -= (1 << (ch - 0xF100));
            } else if (ch >= 0xF110 && ch <= 0xF118) {
                width += (1 << (ch - 0xF110));
            } else if (ch == FishingHudRenderer.GLYPH_BAR_RAFT
                    || ch == FishingHudRenderer.GLYPH_BAR_LAVA_RAFT
                    || ch == FishingHudRenderer.GLYPH_BAR_LAVA_RAFT_PULSE
                    || ch == FishingHudRenderer.GLYPH_BAR_VOID_RAFT
                    || ch == FishingHudRenderer.GLYPH_BAR_VOID_RAFT_PULSE) {
                width += FishingHudRenderer.ADV_BAR_RAFT;
            } else if (ch == FishingHudRenderer.GLYPH_BAR_TENSION
                    || ch == FishingHudRenderer.GLYPH_BAR_LAVA_TENSION
                    || ch == FishingHudRenderer.GLYPH_BAR_VOID_TENSION) {
                width += FishingHudRenderer.ADV_BAR_TENSION;
            } else if (ch == FishingHudRenderer.GLYPH_BAR_QTE_FRAME) {
                width += FishingHudRenderer.ADV_BAR_QTE;
            } else if (ch == FishingHudRenderer.GLYPH_BAR_RAINBOW) {
                width += FishingHudRenderer.ADV_BAR_RAINBOW;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_EASY
                    || ch == FishingHudRenderer.GLYPH_RAFT_LAVA_EASY
                    || ch == FishingHudRenderer.GLYPH_RAFT_VOID_EASY) {
                width += FishingHudRenderer.ADV_RAFT_EASY;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_NORMAL
                    || ch == FishingHudRenderer.GLYPH_RAFT_LAVA_NORMAL
                    || ch == FishingHudRenderer.GLYPH_RAFT_VOID_NORMAL) {
                width += FishingHudRenderer.ADV_RAFT_NORMAL;
            } else if (ch == FishingHudRenderer.GLYPH_RAFT_HARD
                    || ch == FishingHudRenderer.GLYPH_RAFT_LAVA_HARD
                    || ch == FishingHudRenderer.GLYPH_RAFT_VOID_HARD) {
                width += FishingHudRenderer.ADV_RAFT_HARD;
            } else if ((ch >= FishingHudRenderer.GLYPH_FISH && ch <= FishingHudRenderer.GLYPH_STRUGGLE_DOWN)
                    || (ch >= FishingHudRenderer.GLYPH_FISH_LAVA && ch <= FishingHudRenderer.GLYPH_STRUGGLE_VOID_DOWN)) {
                width += FishingHudRenderer.ADV_FISH;
            } else if (ch >= FishingHudRenderer.GLYPH_QTE_KEY_BASE && ch <= '\uE35F') {
                width += FishingHudRenderer.ADV_QTE_KEY;
            } else {
                fail("Unexpected V5.9 HUD glyph: U+" + Integer.toHexString(ch));
            }
        }
        return width;
    }

    @Test
    @DisplayName("Lava & Void Balance/Tension bars keep exact 164px/223px widths and toggle pulse frames when outside")
    void lavaAndVoidHudExactWidthsAndPulse() {
        String lavaNormal = FishingHudRenderer.renderBalanceRaftSubtitle(0.5, 0.25, 0.5, true, 0, FishingEnvironment.LAVA);
        String lavaPulse = FishingHudRenderer.renderBalanceRaftSubtitle(0.1, 0.16, 0.85, false, 4, FishingEnvironment.LAVA);
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT, measureV59SequenceWidth(lavaNormal));
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT, measureV59SequenceWidth(lavaPulse));
        assertTrue(lavaNormal.indexOf(FishingHudRenderer.GLYPH_BAR_LAVA_RAFT) >= 0);
        assertTrue(lavaPulse.indexOf(FishingHudRenderer.GLYPH_BAR_LAVA_RAFT_PULSE) >= 0);

        String voidNormal = FishingHudRenderer.renderBalanceRaftSubtitle(0.5, 0.10, 0.5, true, 0, FishingEnvironment.VOID);
        String voidPulse = FishingHudRenderer.renderBalanceRaftSubtitle(0.85, 0.10, 0.15, false, 4, FishingEnvironment.VOID);
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT, measureV59SequenceWidth(voidNormal));
        assertEquals(FishingHudRenderer.ADV_BAR_RAFT, measureV59SequenceWidth(voidPulse));
        assertTrue(voidNormal.indexOf(FishingHudRenderer.GLYPH_BAR_VOID_RAFT) >= 0);
        assertTrue(voidPulse.indexOf(FishingHudRenderer.GLYPH_BAR_VOID_RAFT_PULSE) >= 0);

        String lavaTension = FishingHudRenderer.renderTensionPullSubtitle(0.45, true, 6, FishingEnvironment.LAVA);
        String voidTension = FishingHudRenderer.renderTensionPullSubtitle(0.80, false, 2, FishingEnvironment.VOID);
        assertEquals(FishingHudRenderer.ADV_BAR_TENSION, measureV59SequenceWidth(lavaTension));
        assertEquals(FishingHudRenderer.ADV_BAR_TENSION, measureV59SequenceWidth(voidTension));
        assertEquals(FishingHudRenderer.ADV_BAR_RAINBOW, measureV59SequenceWidth(FishingHudRenderer.renderRainbowSecretBar()));
    }

    @Test
    @DisplayName("DIRECTION_DANCE QTE subtitle keeps exact 127px width, zero-PUA Bedrock fallback, and safe selection")
    void directionDanceHudAndFallbackAndSelection() {
        FishingHudRenderer.DanceDirection[] seq5 = {
                FishingHudRenderer.DanceDirection.UP,
                FishingHudRenderer.DanceDirection.LEFT,
                FishingHudRenderer.DanceDirection.DOWN,
                FishingHudRenderer.DanceDirection.RIGHT,
                FishingHudRenderer.DanceDirection.UP
        };
        assertEquals(FishingHudRenderer.ADV_BAR_QTE,
                measureV59SequenceWidth(FishingHudRenderer.renderDirectionDanceSubtitle(seq5, 2, -1)));

        FishingHudRenderer.DanceDirection[] seq6 = {
                FishingHudRenderer.DanceDirection.UP,
                FishingHudRenderer.DanceDirection.UP,
                FishingHudRenderer.DanceDirection.LEFT,
                FishingHudRenderer.DanceDirection.DOWN,
                FishingHudRenderer.DanceDirection.RIGHT,
                FishingHudRenderer.DanceDirection.LEFT
        };
        assertEquals(FishingHudRenderer.ADV_BAR_QTE,
                measureV59SequenceWidth(FishingHudRenderer.renderDirectionDanceSubtitle(seq6, 4, 4)));

        String fallback = FishingHudRenderer.renderDirectionDanceTextFallback(seq5, 1, 2, 3, -1);
        assertFalse(fallback.contains("apexsions:fishing_hud"), "Bedrock fallback must not reference custom font");
        for (char c : fallback.toCharArray()) {
            assertFalse(c >= '\uE000' && c <= '\uF8FF', "Bedrock fallback must contain zero PUA glyphs");
        }
        assertTrue(fallback.contains("♥"));
        assertTrue(fallback.contains("♡"));

        // Java RP eligible gets QTE at high roll; Bedrock NEVER gets QTE
        assertEquals(FishingMinigameService.MinigameMode.DIRECTION_DANCE,
                FishingMinigameService.selectModeForCatch(FishRarity.LEGENDARY, FishingEnvironment.WATER, true, 0.80));
        assertEquals(FishingMinigameService.MinigameMode.DIRECTION_DANCE,
                FishingMinigameService.selectModeForCatch(FishRarity.COMMON, FishingEnvironment.VOID, true, 0.90));
        assertNotEquals(FishingMinigameService.MinigameMode.DIRECTION_DANCE,
                FishingMinigameService.selectModeForCatch(FishRarity.SECRET, FishingEnvironment.VOID, false, 0.95));
        assertNotEquals(FishingMinigameService.MinigameMode.DIRECTION_DANCE,
                FishingMinigameService.selectModeForCatch(FishRarity.COMMON, FishingEnvironment.WATER, true, 0.95));
    }

    @Test
    @DisplayName("evaluateDanceStep handles correct win progression, wrong miss retry, and zero-lives loss")
    void evaluateDanceStepStateTransitions() {
        var hit = FishingMinigameService.evaluateDanceStep(
                FishingHudRenderer.DanceDirection.UP, FishingHudRenderer.DanceDirection.UP, 0, 4, 3);
        assertTrue(hit.matched());
        assertEquals(1, hit.nextIndex());
        assertEquals(3, hit.nextLives());
        assertEquals(FishingMinigameService.StepStatus.RUNNING, hit.status());

        var win = FishingMinigameService.evaluateDanceStep(
                FishingHudRenderer.DanceDirection.RIGHT, FishingHudRenderer.DanceDirection.RIGHT, 3, 4, 2);
        assertEquals(FishingMinigameService.StepStatus.CAUGHT, win.status());

        var miss = FishingMinigameService.evaluateDanceStep(
                FishingHudRenderer.DanceDirection.LEFT, FishingHudRenderer.DanceDirection.DOWN, 1, 4, 2);
        assertFalse(miss.matched());
        assertEquals(1, miss.nextIndex());
        assertEquals(1, miss.nextLives());
        assertEquals(FishingMinigameService.StepStatus.RUNNING, miss.status());

        var lose = FishingMinigameService.evaluateDanceStep(
                FishingHudRenderer.DanceDirection.LEFT, FishingHudRenderer.DanceDirection.RIGHT, 1, 4, 1);
        assertEquals(0, lose.nextLives());
        assertEquals(FishingMinigameService.StepStatus.LOST, lose.status());
    }

    @Test
    @DisplayName("FishingSpotService ActiveSpot tracks expiry, quota depletion, and max-1-per-player cap")
    void fishingSpotLifecycleRules() {
        assertTrue(FishingSpotService.canPlayerSpawnSpot(0, 1));
        assertFalse(FishingSpotService.canPlayerSpawnSpot(1, 1));
        assertEquals(FishingSpotService.SpotType.LUCKY_CHUM, FishingSpotService.SpotType.fromId("lucky_chum"));
        assertEquals(FishingSpotService.SpotType.FRENZY_CHUM, FishingSpotService.SpotType.fromId("frenzy_chum"));
        assertEquals(FishingSpotService.SpotType.ABYSSAL_CHUM, FishingSpotService.SpotType.fromId("abyssal_chum"));

        long now = 1_000_000L;
        var spot = new FishingSpotService.ActiveSpot(
                UUID.randomUUID(), UUID.randomUUID(), "Tester",
                FishingSpotService.SpotType.ABYSSAL_CHUM, null, 4.5, now + 60_000L, 2, null
        );
        assertFalse(spot.isExpired(now));
        assertFalse(spot.decrementCharge());
        assertEquals(1, spot.remainingCharges);
        assertTrue(spot.decrementCharge());
        assertTrue(spot.isExpired(now));

        var timeExpired = new FishingSpotService.ActiveSpot(
                UUID.randomUUID(), UUID.randomUUID(), "Tester",
                FishingSpotService.SpotType.LUCKY_CHUM, null, 4.5, now - 1L, 10, null
        );
        assertTrue(timeExpired.isExpired(now));
    }

    @Test
    @DisplayName("SeaCreatureService blocks lobby/spawn worlds and bounds chance calculations")
    void seaCreatureGuardsAndChanceMath() {
        List<String> blocked = List.of("lobby", "spawn", "hub");
        assertTrue(SeaCreatureService.isSafeZoneWorld("lobby", blocked));
        assertTrue(SeaCreatureService.isSafeZoneWorld("SPAWN", blocked));
        assertFalse(SeaCreatureService.isSafeZoneWorld("world", blocked));

        double waterBase = SeaCreatureService.computeSpawnChance(FishingEnvironment.WATER, false, 0.0);
        double voidBoosted = SeaCreatureService.computeSpawnChance(FishingEnvironment.VOID, true, 0.15);
        assertTrue(voidBoosted > waterBase);
        assertTrue(SeaCreatureService.computeSpawnChance(FishingEnvironment.VOID, true, 0.90) <= 0.45);
        assertNotNull(SeaCreatureService.selectCreature(FishingEnvironment.WATER, 0.10));
        assertTrue(SeaCreatureService.selectCreature(FishingEnvironment.LAVA, 0.95).isBoss());
    }

    @Test
    @DisplayName("FishLeapAnimator bounds leap vectors and CustomLiquidBobberService evaluates Void/TwinCast rules")
    void fishLeapAndLiquidBobberPureLogic() {
        Vector extreme = FishLeapAnimator.computeLeapVelocity(100.0, 50.0, -100.0);
        assertTrue(extreme.getX() <= 0.95 && extreme.getX() >= -0.95);
        assertTrue(extreme.getZ() <= 0.95 && extreme.getZ() >= -0.95);
        assertTrue(extreme.getY() >= 0.32 && extreme.getY() <= 0.88);

        Vector nanVec = FishLeapAnimator.computeLeapVelocity(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
        assertTrue(Double.isFinite(nanVec.getX()) && Double.isFinite(nanVec.getY()) && Double.isFinite(nanVec.getZ()));

        assertTrue(CustomLiquidBobberService.isVoidDistanceAndColumn(6.0, true, false));
        assertFalse(CustomLiquidBobberService.isVoidDistanceAndColumn(4.0, true, false));
        assertFalse(CustomLiquidBobberService.isVoidDistanceAndColumn(8.0, true, true));
        assertFalse(CustomLiquidBobberService.isVoidDistanceAndColumn(8.0, false, false));

        assertEquals(0, CustomLiquidBobberService.resolveExtraHookCount(false, true));
        assertEquals(1, CustomLiquidBobberService.resolveExtraHookCount(true, false));
        assertEquals(2, CustomLiquidBobberService.resolveExtraHookCount(true, true));
    }
}
