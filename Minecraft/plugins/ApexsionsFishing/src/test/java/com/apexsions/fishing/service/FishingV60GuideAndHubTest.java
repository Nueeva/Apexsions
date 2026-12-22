package com.apexsions.fishing.service;

import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.listener.FishingListener;
import com.apexsions.fishing.model.PlayerFishingStats;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FishingV60GuideAndHubTest {

    @Test
    @DisplayName("3-tier FishingProfileGUI has 21 unique non-overlapping slots across Rows 2..4")
    void hubHas21UniqueSlots() {
        List<Integer> slots = FishingProfileGUI.getAllHubSlots();
        assertEquals(21, slots.size());
        assertEquals(21, new HashSet<>(slots).size(), "All 21 hub slots must be distinct");
        assertEquals(19, FishingProfileGUI.SLOT_GUIDE);
        assertEquals(28, FishingProfileGUI.SLOT_GUTTING);
        assertEquals(37, FishingProfileGUI.SLOT_BOBBERS);
    }

    @Test
    @DisplayName("Guide step bitmask is idempotent and skips veteran players with >= 10 catches")
    void guideStepBitmaskAndVeteranGuard() {
        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());
        assertEquals(0, stats.getGuideStepMask());
        assertTrue(FishingGuideService.shouldTriggerFor(stats, FishingGuideService.STEP_CAST));

        stats.markGuideStep(FishingGuideService.STEP_CAST);
        assertTrue(stats.hasGuideStep(FishingGuideService.STEP_CAST));
        assertFalse(FishingGuideService.shouldTriggerFor(stats, FishingGuideService.STEP_CAST));
        assertTrue(FishingGuideService.shouldTriggerFor(stats, FishingGuideService.STEP_CATCH));

        // Veteran guard: >= 10 catches never triggers beginner toasts
        stats.setTotalFishCaught(10);
        assertFalse(FishingGuideService.shouldTriggerFor(stats, FishingGuideService.STEP_CATCH));
        assertFalse(FishingGuideService.shouldTriggerFor(stats, FishingGuideService.STEP_UPGRADE));

        // Invalid bit indices rejected
        assertFalse(FishingGuideService.shouldTriggerFor(stats, -1));
        assertFalse(FishingGuideService.shouldTriggerFor(stats, 4));
    }

    @Test
    @DisplayName("All 4 guide chapters and web codex URL are populated")
    void guideChaptersAndUrlPresent() {
        assertEquals("https://web.apexsions.com/guide/fishing", FishingGuideService.WEB_CODEX_URL);
        for (int ch = 1; ch <= 4; ch++) {
            assertFalse(FishingGuideService.chapterTitle(ch).isBlank());
            assertTrue(FishingGuideService.chapterLines(ch).size() >= 4, "Chapter " + ch + " too short");
        }
    }

    @Test
    @DisplayName("Fishfinder interact handler runs at EventPriority.LOWEST to block WorldEdit compass teleport")
    void fishfinderUsesLowestPriority() throws Exception {
        var method = FishingListener.class.getMethod("onFishfinderInteract", PlayerInteractEvent.class);
        EventHandler eh = method.getAnnotation(EventHandler.class);
        assertNotNull(eh);
        assertEquals(EventPriority.LOWEST, eh.priority());
    }
}
