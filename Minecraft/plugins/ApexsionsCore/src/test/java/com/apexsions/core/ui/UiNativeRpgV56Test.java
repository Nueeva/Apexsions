package com.apexsions.core.ui;

import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Automated verification for Apexsions V5.6 Native Java RPG UX & 7-Zone ScreenChoreographer:
 *  1. 11-flag HudPreferenceStore persistence & minimal mode
 *  2. 4-lane ActionBarArbiter priority & expiry
 *  3. TooltipStyleManager 6 rarity tiers & strict protection of V5.5 CMD 9901 / HIDE_TOOLTIP fillers
 *  4. NativeToastManager FIFO max-2 anti-TAB-collision cap, dedup, disabled toggle & fishing minigame lock
 *  5. NativeDialogManager single-use owner-bound callback tokens & 120s TTL expiry
 *  6. FloatingCombatTextManager elemental / Crit / Block / Heal formatting
 */
class UiNativeRpgV56Test {

    @Test
    void hudPreferenceStorePersistsAllElevenV56FlagsAndMinimalMode(@TempDir Path tempDir) {
        File yaml = tempDir.resolve("hud-v56.yml").toFile();
        UUID uuid = UUID.randomUUID();

        HudPreferenceStore store = new HudPreferenceStore(yaml);
        HudPreferenceStore.Prefs p = store.get(uuid);
        assertEquals("11111111111", p.signature());
        assertTrue(p.isDamageNumbersEnabled());
        assertTrue(p.isToastsEnabled());
        assertTrue(p.isCombatBarEnabled());
        assertTrue(p.isMusicEnabled());
        assertTrue(p.isNativeDialogsEnabled());

        p.setDamageNumbersEnabled(false);
        p.setToastsEnabled(false);
        p.setCombatBarEnabled(false);
        p.setMusicEnabled(false);
        p.setNativeDialogsEnabled(false);
        assertEquals("11111100000", p.signature());
        store.saveSync();

        HudPreferenceStore reloadedStore = new HudPreferenceStore(yaml);
        HudPreferenceStore.Prefs reloaded = reloadedStore.get(uuid);
        assertFalse(reloaded.isDamageNumbersEnabled());
        assertFalse(reloaded.isToastsEnabled());
        assertFalse(reloaded.isCombatBarEnabled());
        assertFalse(reloaded.isMusicEnabled());
        assertFalse(reloaded.isNativeDialogsEnabled());

        reloaded.setMinimalMode(true);
        assertTrue(reloaded.isMinimalMode());
        assertFalse(reloaded.hasTopBarEnabled());
        assertFalse(reloaded.isDamageNumbersEnabled());
        assertFalse(reloaded.isCombatBarEnabled());
    }

    @Test
    void actionBarArbiterEnforcesFourLanePriorityAndExpiry() {
        AtomicLong tick = new AtomicLong(100L);
        ActionBarArbiter arbiter = new ActionBarArbiter(tick::get);
        UUID uuid = UUID.randomUUID();

        // Ambient acquires slot for 20 ticks (expires at 120)
        assertTrue(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.AMBIENT, 20));
        // Feedback (P2) preempts Ambient (P1), expires at 130
        assertTrue(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.FEEDBACK, 30));
        // Combat (P3) preempts Feedback (P2), expires at 135
        assertTrue(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.COMBAT, 35));
        // Feedback (P2) rejected while Combat (P3) active
        tick.set(110L);
        assertFalse(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.FEEDBACK, 30));
        // Critical (P4) preempts Combat (P3), expires at 140
        assertTrue(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.CRITICAL, 30));
        // Combat (P3) rejected while Critical (P4) active
        tick.set(139L);
        assertFalse(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.COMBAT, 35));
        // After expiry (tick 140), Ambient (P1) acquires cleanly
        tick.set(140L);
        assertTrue(arbiter.tryAcquire(uuid, ActionBarArbiter.Priority.AMBIENT, 20));
    }

    @Test
    void tooltipStyleManagerParsesSixTiersAndProtectsPaintedMenuFillers() {
        assertEquals(Key.key("apexsions", "legendary"), TooltipStyleManager.TooltipTier.parse("legendary").adventureKey());
        assertEquals(Key.key("apexsions", "mythic"), TooltipStyleManager.TooltipTier.parse("MYTHIC").adventureKey());
        assertEquals(Key.key("apexsions", "secret"), TooltipStyleManager.TooltipTier.parse("secret").adventureKey());
        assertEquals(Key.key("apexsions", "boss"), TooltipStyleManager.TooltipTier.parse("boss").adventureKey());
        assertEquals(Key.key("apexsions", "arcane"), TooltipStyleManager.TooltipTier.parse("arcane").adventureKey());
        assertEquals(Key.key("apexsions", "royal"), TooltipStyleManager.TooltipTier.parse("royal").adventureKey());
        assertNull(TooltipStyleManager.TooltipTier.parse("unknown_tier"));

        // Null item protected
        assertTrue(TooltipStyleManager.isProtectedFiller(null));
        assertFalse(TooltipStyleManager.apply(null, TooltipStyleManager.TooltipTier.LEGENDARY));

        // V5.5 painted menu transparent filler (PAPER CMD 9901) MUST be protected
        ItemStack filler = mock(ItemStack.class);
        ItemMeta fillerMeta = mock(ItemMeta.class);
        when(filler.getType()).thenReturn(Material.PAPER);
        when(filler.hasItemMeta()).thenReturn(true);
        when(filler.getItemMeta()).thenReturn(fillerMeta);
        when(fillerMeta.isHideTooltip()).thenReturn(false);
        when(fillerMeta.hasCustomModelData()).thenReturn(true);
        when(fillerMeta.getCustomModelData()).thenReturn(UiHudGlyphs.INVISIBLE_FILLER_CMD);
        assertTrue(TooltipStyleManager.isProtectedFiller(filler));
        assertFalse(TooltipStyleManager.apply(filler, TooltipStyleManager.TooltipTier.LEGENDARY));

        // HIDE_TOOLTIP flag MUST be protected
        ItemStack hidden = mock(ItemStack.class);
        ItemMeta hiddenMeta = mock(ItemMeta.class);
        when(hidden.getType()).thenReturn(Material.GRAY_STAINED_GLASS_PANE);
        when(hidden.hasItemMeta()).thenReturn(true);
        when(hidden.getItemMeta()).thenReturn(hiddenMeta);
        when(hiddenMeta.isHideTooltip()).thenReturn(true);
        assertTrue(TooltipStyleManager.isProtectedFiller(hidden));
        assertFalse(TooltipStyleManager.apply(hidden, TooltipStyleManager.TooltipTier.MYTHIC));
    }

    @Test
    void nativeToastManagerEnforcesFifoMaxTwoCapDedupAndFishingMinigameLock(@TempDir Path tempDir) {
        AtomicLong clock = new AtomicLong(10_000L);
        HudPreferenceStore prefs = new HudPreferenceStore(tempDir.resolve("toast-hud.yml").toFile());
        NativeToastManager toasts = new NativeToastManager(null, prefs, null, clock::get);
        ScreenChoreographer choreo = new ScreenChoreographer(null, null, toasts, null, null);
        toasts.setChoreographer(choreo);
        UUID uuid = UUID.randomUUID();
        ItemStack mockIcon = mock(ItemStack.class);
        when(mockIcon.getType()).thenReturn(Material.NETHER_STAR);
        when(mockIcon.clone()).thenReturn(mockIcon);

        // Enqueue 4 distinct toasts -> max 2 pop immediately, 3rd blocked until +2500ms
        assertTrue(toasts.enqueue(uuid, NativeToastManager.ToastFrame.TASK, mockIcon, "T1", "D1", false, "k1"));
        // Dedup key within 3000ms must be rejected
        assertFalse(toasts.enqueue(uuid, NativeToastManager.ToastFrame.TASK, mockIcon, "T1 dup", "D1", false, "k1"));
        assertTrue(toasts.enqueue(uuid, NativeToastManager.ToastFrame.GOAL, mockIcon, "T2", "D2", false, "k2"));
        assertTrue(toasts.enqueue(uuid, NativeToastManager.ToastFrame.TASK, mockIcon, "T3", "D3", false, "k3"));
        assertTrue(toasts.enqueue(uuid, NativeToastManager.ToastFrame.TASK, mockIcon, "T4", "D4", false, "k4"));
        assertEquals(4, toasts.getQueuedCount(uuid));

        assertEquals("T1", toasts.pollEligible(uuid).titleMm());
        assertEquals("T2", toasts.pollEligible(uuid).titleMm());
        // 3rd blocked due to MAX_SIMULTANEOUS = 2 anti-Scoreboard-collision cap
        assertNull(toasts.pollEligible(uuid));

        // Advance past spacing (2500ms), activate fishing minigame lock -> non-critical T3 held!
        clock.addAndGet(NativeToastManager.TOAST_SPACING_MS + 10L);
        choreo.setFishingMinigameActive(uuid, true);
        assertTrue(choreo.shouldSuppressRegionBanner(uuid));
        assertNull(toasts.pollEligible(uuid), "Non-critical toast must wait while fishing minigame is active");

        // Release fishing lock -> queued T3 & T4 deliver cleanly
        choreo.setFishingMinigameActive(uuid, false);
        assertFalse(choreo.shouldSuppressRegionBanner(uuid));
        assertEquals("T3", toasts.pollEligible(uuid).titleMm());
        assertEquals("T4", toasts.pollEligible(uuid).titleMm());

        // Disabled /hud toggle blocks enqueue entirely
        prefs.get(uuid).setToastsEnabled(false);
        assertFalse(toasts.enqueue(uuid, NativeToastManager.ToastFrame.TASK, mockIcon, "Off", "", false, "off1"));
    }

    @Test
    void nativeDialogManagerValidatesSingleUseOwnerBoundTokensAndExpiry(@TempDir Path tempDir) {
        AtomicLong clock = new AtomicLong(50_000L);
        HudPreferenceStore prefs = new HudPreferenceStore(tempDir.resolve("dlg-hud.yml").toFile());
        NativeDialogManager dialogs = new NativeDialogManager(null, prefs, null, clock::get);

        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();
        AtomicInteger runs = new AtomicInteger(0);

        String tok = dialogs.registerCallback(owner, runs::incrementAndGet);
        // Wrong player cannot consume token
        assertFalse(dialogs.consumeCallback(intruder, tok));
        assertEquals(0, runs.get());
        // Owner consumes once
        assertTrue(dialogs.consumeCallback(owner, tok));
        assertEquals(1, runs.get());
        // Second replay rejected (single-use)
        assertFalse(dialogs.consumeCallback(owner, tok));
        assertEquals(1, runs.get());

        // Expired token rejected after 120s TTL
        String expiredTok = dialogs.registerCallback(owner, runs::incrementAndGet);
        clock.addAndGet(120_001L);
        assertFalse(dialogs.consumeCallback(owner, expiredTok));
        assertEquals(1, runs.get());
    }

    @Test
    void floatingCombatTextFormatsDamageCritElementHealAndBlock() {
        assertEquals("<#f8fafc>-14</#f8fafc>", FloatingCombatTextManager.formatDamage(14.0, false, null, false));
        assertTrue(FloatingCombatTextManager.formatDamage(42.5, true, "SOLAR", false).contains("-42.5 ✦"));
        assertTrue(FloatingCombatTextManager.formatDamage(18.0, false, "SOLAR", false).contains("#fb923c"));
        assertTrue(FloatingCombatTextManager.formatDamage(18.0, false, "STORM", false).contains("#38bdf8"));
        assertTrue(FloatingCombatTextManager.formatDamage(18.0, false, "ABYSS", false).contains("#c084fc"));
        assertTrue(FloatingCombatTextManager.formatDamage(18.0, false, "SYLVAN", false).contains("#4ade80"));
        assertTrue(FloatingCombatTextManager.formatDamage(18.0, false, "BLOOD", false).contains("#f43f5e"));
        assertTrue(FloatingCombatTextManager.formatDamage(0.0, false, null, true).contains("BLOCK"));
        assertEquals("<#22c55e>+4.5 ❤</#22c55e>", FloatingCombatTextManager.formatHeal(4.5));
    }

    @Test
    void tooltipStyleV60CoversRodsKeysWeaponsAndGuideCompassPriority() throws Exception {
        // Fishing rod CMD 1001 -> ARCANE, 1006 -> LEGENDARY, 1012 -> MYTHIC, 1015 -> SECRET
        assertEquals(TooltipStyleManager.TooltipTier.ARCANE, inferWithCmd(Material.FISHING_ROD, 1001));
        assertEquals(TooltipStyleManager.TooltipTier.LEGENDARY, inferWithCmd(Material.FISHING_ROD, 1006));
        assertEquals(TooltipStyleManager.TooltipTier.MYTHIC, inferWithCmd(Material.FISHING_ROD, 1012));
        assertEquals(TooltipStyleManager.TooltipTier.SECRET, inferWithCmd(Material.FISHING_ROD, 1015));
        // Weapons 5085..5086 -> BOSS
        assertEquals(TooltipStyleManager.TooltipTier.BOSS, inferWithCmd(Material.NETHERITE_SWORD, 5085));
        assertEquals(TooltipStyleManager.TooltipTier.BOSS, inferWithCmd(Material.TRIDENT, 5086));
        // Crate keys 8011..8013
        assertEquals(TooltipStyleManager.TooltipTier.LEGENDARY, inferWithCmd(Material.TRIPWIRE_HOOK, 8011));
        assertEquals(TooltipStyleManager.TooltipTier.MYTHIC, inferWithCmd(Material.TRIPWIRE_HOOK, 8013));
        // Fishfinder & Fish Trap
        assertEquals(TooltipStyleManager.TooltipTier.ROYAL, inferWithCmd(Material.COMPASS, 2201));
        assertEquals(TooltipStyleManager.TooltipTier.ROYAL, inferWithCmd(Material.BARREL, 2202));
        // Paper cosmetic icons 7001..7199
        assertEquals(TooltipStyleManager.TooltipTier.MYTHIC, inferWithCmd(Material.PAPER, 7001));

        // Verify OnboardingListener.onCompassInteract uses EventPriority.LOWEST so WorldEdit cannot hijack Guide Compass
        var method = com.apexsions.core.onboarding.OnboardingListener.class
                .getMethod("onCompassInteract", org.bukkit.event.player.PlayerInteractEvent.class);
        var eh = method.getAnnotation(org.bukkit.event.EventHandler.class);
        assertNotNull(eh);
        assertEquals(org.bukkit.event.EventPriority.LOWEST, eh.priority());
    }

    private static TooltipStyleManager.TooltipTier inferWithCmd(Material mat, int cmd) {
        ItemStack stack = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(stack.getType()).thenReturn(mat);
        when(stack.hasItemMeta()).thenReturn(true);
        when(stack.getItemMeta()).thenReturn(meta);
        when(meta.isHideTooltip()).thenReturn(false);
        when(meta.hasCustomModelData()).thenReturn(true);
        when(meta.getCustomModelData()).thenReturn(cmd);
        return TooltipStyleManager.inferTier(stack);
    }
}
