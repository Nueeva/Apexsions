package com.apexsions.core.growth;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.daily.DailyRewardManager;
import com.apexsions.core.integration.DiscordBridgeUtil;
import com.apexsions.core.level.xp.XpService;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.core.vote.VotePartyManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DailyAndVotePartyTest {

    private static final ZoneId WIB = DailyRewardManager.WIB_ZONE;

    private static Clock mutableClock(AtomicReference<LocalDate> dateRef) {
        return new Clock() {
            @Override
            public ZoneId getZone() { return WIB; }
            @Override
            public Clock withZone(ZoneId zone) { return this; }
            @Override
            public Instant instant() {
                return dateRef.get().atTime(12, 0).atZone(WIB).toInstant();
            }
        };
    }

    @Test
    @DisplayName("DailyRewardManager progresses 7-day streak, blocks same-day double claim, resets after missed day, and persists cleanly")
    void dailyLoginStreakLifecycleAndPersistence(@TempDir Path tempDir) {
        File storage = tempDir.resolve("daily-rewards.yml").toFile();
        AtomicReference<LocalDate> today = new AtomicReference<>(LocalDate.of(2026, 12, 14));
        Clock clock = mutableClock(today);

        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        XpService xpService = mock(XpService.class);
        when(plugin.isEnabled()).thenReturn(false); // force sync save for deterministic persistence test
        when(plugin.getXpService()).thenReturn(xpService);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));

        UUID playerUuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.getName()).thenReturn("NuevaID");
        when(player.isOnline()).thenReturn(true);

        Server server = mock(Server.class);
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        PluginManager pm = mock(PluginManager.class);
        when(pm.isPluginEnabled("ApexsionsFishing")).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);
            bukkit.when(Bukkit::getConsoleSender).thenReturn(console);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pm);

            DailyRewardManager manager = new DailyRewardManager(plugin, storage, clock);

            // Day 1 claim succeeds
            assertTrue(manager.canClaimToday(playerUuid));
            assertEquals(1, manager.resolveTargetDay(playerUuid));
            DailyRewardManager.ClaimResult day1 = manager.claim(player);
            assertTrue(day1.success());
            assertEquals(1, day1.dayClaimed());
            assertFalse(manager.canClaimToday(playerUuid));

            // Same-day double-claim blocked atomically
            DailyRewardManager.ClaimResult dup = manager.claim(player);
            assertFalse(dup.success());
            assertEquals(1, dup.dayClaimed());

            // Advance consecutive Days 2..7
            for (int d = 2; d <= 7; d++) {
                today.set(today.get().plusDays(1));
                assertTrue(manager.canClaimToday(playerUuid), "Day " + d + " should be claimable");
                assertEquals(d, manager.resolveTargetDay(playerUuid));
                DailyRewardManager.ClaimResult res = manager.claim(player);
                assertTrue(res.success());
                assertEquals(d, res.dayClaimed());
            }

            // Day 7 completion triggers global broadcast + Epic key
            bukkit.verify(() -> Bukkit.broadcast(any(Component.class)), times(1));
            bukkit.verify(() -> Bukkit.dispatchCommand(console, "crates key give NuevaID epic 1"), times(1));
            verify(xpService, times(7)).awardXp(eq(playerUuid), anyLong(), eq(XpSource.CUSTOM));

            // Day 8 consecutive wraps cleanly back to Day 1
            today.set(today.get().plusDays(1));
            assertEquals(1, manager.resolveTargetDay(playerUuid));
            DailyRewardManager.ClaimResult day8 = manager.claim(player);
            assertTrue(day8.success());
            assertEquals(1, day8.dayClaimed());

            // Persist & reload from YAML
            manager.saveSync();
            DailyRewardManager reloaded = new DailyRewardManager(plugin, storage, clock);
            assertFalse(reloaded.canClaimToday(playerUuid));
            assertEquals(8, reloaded.getRecord(playerUuid).getTotalClaims());

            // Skip 2 full days -> streak resets to Day 1
            today.set(today.get().plusDays(2));
            assertTrue(reloaded.canClaimToday(playerUuid));
            assertEquals(1, reloaded.resolveTargetDay(playerUuid));
            assertEquals(0, reloaded.getCompletedDaysInCycle(playerUuid));
        }
    }

    @Test
    @DisplayName("DailyRewardManager persists custom reward tiers in daily-rewards-config.yml and supports default reset")
    void dailyRewardConfigEditableAndPersistent(@TempDir Path tempDir) {
        File storage = tempDir.resolve("daily-rewards.yml").toFile();
        File config = tempDir.resolve("daily-rewards-config.yml").toFile();
        Clock clock = mutableClock(new AtomicReference<>(LocalDate.of(2026, 12, 28)));

        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.isEnabled()).thenReturn(false);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));

        DailyRewardManager manager = new DailyRewardManager(plugin, storage, config, clock);
        assertTrue(config.exists(), "daily-rewards-config.yml should be seeded from defaults");
        assertEquals(7, manager.getTiers().size());
        assertEquals(2_500L, manager.getTier(1).rupiah());

        // Edit Day 3 with negative bait (should clamp to 0) and uppercase key (should lowercase)
        manager.updateTier(new DailyRewardManager.DailyRewardTier(
                3, 50_000L, 400L, -5, "LEGENDARY", 2, 1, "Hari Sultan Spesial"
        ));
        assertEquals(50_000L, manager.getTier(3).rupiah());
        assertEquals(0, manager.getTier(3).virtualBait());
        assertEquals("legendary", manager.getTier(3).crateKeyId());
        assertEquals(2, manager.getTier(3).crateKeyAmount());
        assertEquals(1, manager.getTier(3).bonusVoteKeys());
        assertEquals("Hari Sultan Spesial", manager.getTier(3).highlightLabel());

        // Reload in a fresh manager instance and confirm persistence
        DailyRewardManager reloaded = new DailyRewardManager(plugin, storage, config, clock);
        assertEquals(50_000L, reloaded.getTier(3).rupiah());
        assertEquals("legendary", reloaded.getTier(3).crateKeyId());
        assertEquals("Hari Sultan Spesial", reloaded.getTier(3).highlightLabel());

        // Reset Day 3 back to default
        reloaded.resetTierToDefault(3);
        assertEquals(DailyRewardManager.REWARDS.get(2), reloaded.getTier(3));
        assertEquals("common", reloaded.getTier(3).crateKeyId());
    }

    @Test
    @DisplayName("VotePartyManager fires Fishing Surge + online rewards at threshold and resets counter")
    void votePartyFiresAtThresholdAndResets(@TempDir Path tempDir) {
        File storage = tempDir.resolve("voteparty.yml").toFile();

        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        XpService xpService = mock(XpService.class);
        when(plugin.isEnabled()).thenReturn(false);
        when(plugin.getXpService()).thenReturn(xpService);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));

        UUID p1Id = UUID.randomUUID();
        Player p1 = mock(Player.class);
        when(p1.getUniqueId()).thenReturn(p1Id);
        when(p1.getName()).thenReturn("Rifqi");
        when(p1.isOnline()).thenReturn(true);

        Server server = mock(Server.class);
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        PluginManager pm = mock(PluginManager.class);
        when(pm.isPluginEnabled("ApexsionsFishing")).thenReturn(true);
        when(pm.getPlugin("DiscordSRV")).thenReturn(null);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);
            bukkit.when(Bukkit::getConsoleSender).thenReturn(console);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
            bukkit.when(Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(p1));

            VotePartyManager vp = new VotePartyManager(plugin, storage);
            vp.setThreshold(3);

            assertFalse(vp.recordVote("PlayerA", "Minecraft-MP"));
            assertEquals(1, vp.getCurrentVotes());
            assertFalse(vp.recordVote("PlayerB", "Minecraft-MP"));
            assertEquals(2, vp.getCurrentVotes());

            // 3rd vote hits threshold -> fires Vote Party & resets counter to 0
            assertTrue(vp.recordVote("PlayerC", "Minecraft-MP"));
            assertEquals(0, vp.getCurrentVotes());
            assertEquals(1, vp.getTotalParties());

            bukkit.verify(() -> Bukkit.dispatchCommand(console, "fish surge start 10 VoteParty"), times(1));
            bukkit.verify(() -> Bukkit.dispatchCommand(console, "crates key give Rifqi vote 2"), times(1));
            bukkit.verify(() -> Bukkit.dispatchCommand(console, "ecoadmin give Rifqi 5000 rupiah"), times(1));
            verify(xpService, times(1)).awardXp(p1Id, 250L, XpSource.CUSTOM);

            // Persistence round-trip
            vp.saveSync();
            VotePartyManager reloaded = new VotePartyManager(plugin, storage);
            assertEquals(3, reloaded.getThreshold());
            assertEquals(0, reloaded.getCurrentVotes());
            assertEquals(1, reloaded.getTotalParties());
        }
    }

    @Test
    @DisplayName("DiscordBridgeUtil neutralizes @everyone/@here mentions and handles absent DiscordSRV safely")
    void discordBridgeSanitizesAndDegradesGracefully() {
        String sanitized = DiscordBridgeUtil.sanitizeMessage("Hello @everyone and @here!");
        assertFalse(sanitized.contains("@everyone"));
        assertFalse(sanitized.contains("@here"));
        assertTrue(sanitized.contains("@\u200beveryone"));
        assertTrue(sanitized.contains("@\u200bhere"));

        String oversized = "A".repeat(2500);
        assertTrue(DiscordBridgeUtil.sanitizeMessage(oversized).length() <= 1900);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(null);
            assertFalse(DiscordBridgeUtil.sendGlobalAnnouncement("Test message"));
        }
    }
}
