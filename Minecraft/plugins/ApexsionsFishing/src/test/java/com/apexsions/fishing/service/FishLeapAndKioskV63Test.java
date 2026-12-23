package com.apexsions.fishing.service;

import com.apexsions.core.kiosk.KioskBoardSpec.KioskTab;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FishLeapAndKioskV63Test {

    @Test
    @DisplayName("FishLeapAnimator scales rarity leaps 1.4x..3.2x and flight ticks 14..18")
    void leapScaleAndDurationByRarity() {
        assertEquals(1.4f, FishLeapAnimator.scaleForRarity(null));
        assertEquals(1.4f, FishLeapAnimator.scaleForRarity(FishRarity.COMMON));
        assertEquals(1.4f, FishLeapAnimator.scaleForRarity(FishRarity.UNCOMMON));
        assertEquals(1.8f, FishLeapAnimator.scaleForRarity(FishRarity.RARE));
        assertEquals(2.2f, FishLeapAnimator.scaleForRarity(FishRarity.EPIC));
        assertEquals(2.8f, FishLeapAnimator.scaleForRarity(FishRarity.LEGENDARY));
        assertEquals(3.2f, FishLeapAnimator.scaleForRarity(FishRarity.SECRET));

        assertEquals(14, FishLeapAnimator.flightTicksForRarity(FishRarity.COMMON));
        assertEquals(15, FishLeapAnimator.flightTicksForRarity(FishRarity.RARE));
        assertEquals(16, FishLeapAnimator.flightTicksForRarity(FishRarity.EPIC));
        assertEquals(18, FishLeapAnimator.flightTicksForRarity(FishRarity.LEGENDARY));
        assertEquals(18, FishLeapAnimator.flightTicksForRarity(FishRarity.SECRET));
    }

    @Test
    @DisplayName("sampleArcOffset starts at origin, peaks at t=0.5, lands at target, and clamps non-finite velocity")
    void leapArcMathAndVelocityGuard() {
        Vector start = FishLeapAnimator.sampleArcOffset(6.0, 1.0, -4.0, 0.0, 2.5);
        assertEquals(0.0, start.getX(), 1e-6);
        assertEquals(0.0, start.getY(), 1e-6);
        assertEquals(0.0, start.getZ(), 1e-6);

        Vector peak = FishLeapAnimator.sampleArcOffset(6.0, 1.0, -4.0, 0.5, 2.5);
        assertEquals(3.0, peak.getX(), 1e-6);
        assertEquals(3.0, peak.getY(), 1e-6);
        assertEquals(-2.0, peak.getZ(), 1e-6);

        Vector end = FishLeapAnimator.sampleArcOffset(6.0, 1.0, -4.0, 1.0, 2.5);
        assertEquals(6.0, end.getX(), 1e-6);
        assertEquals(1.0, end.getY(), 1e-6);
        assertEquals(-4.0, end.getZ(), 1e-6);

        Vector clamped = FishLeapAnimator.computeLeapVelocity(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
        assertTrue(Double.isFinite(clamped.getX()) && Double.isFinite(clamped.getY()) && Double.isFinite(clamped.getZ()));
        assertEquals(0.0, clamped.getX(), 1e-6);
        assertEquals(0.0, clamped.getZ(), 1e-6);
    }

    @Test
    @DisplayName("leapSoundKey returns valid namespaced strings for every rarity and habitat")
    void leapSoundKeysNamespaced() {
        assertEquals("minecraft:ui.toast.challenge_complete", FishLeapAnimator.leapSoundKey(FishRarity.SECRET, FishingEnvironment.WATER));
        assertEquals("minecraft:ui.toast.challenge_complete", FishLeapAnimator.leapSoundKey(FishRarity.LEGENDARY, FishingEnvironment.LAVA));
        assertEquals("minecraft:block.amethyst_block.chime", FishLeapAnimator.leapSoundKey(FishRarity.EPIC, FishingEnvironment.VOID));
        assertEquals("minecraft:entity.player.splash.high_speed", FishLeapAnimator.leapSoundKey(FishRarity.RARE, FishingEnvironment.WATER));
        assertEquals("minecraft:item.bucket.fill_lava", FishLeapAnimator.leapSoundKey(FishRarity.COMMON, FishingEnvironment.LAVA));
        assertEquals("minecraft:entity.enderman.teleport", FishLeapAnimator.leapSoundKey(FishRarity.UNCOMMON, FishingEnvironment.VOID));
    }

    @Test
    @DisplayName("FishingKioskProvider exposes 4 canonical tabs with zero redundant 3D labels")
    void fishingKioskTabsAndCopyRule() {
        List<KioskTab> tabs = FishingKioskProvider.createDefaultTabs();
        assertEquals(4, tabs.size());
        assertEquals(List.of("rods", "bait", "bobbers", "market"), tabs.stream().map(KioskTab::id).toList());
        for (KioskTab tab : tabs) {
            assertFalse(tab.label().toUpperCase().contains("3D"), "Tab label must not contain redundant 3D: " + tab.label());
        }
    }
}
