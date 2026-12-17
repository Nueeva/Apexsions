package com.apexsions.core.phase;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.onboarding.OnboardingManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PhaseGateAndOnboardingTest {

    @Test
    @DisplayName("Phase 1 locks Nether & End portals, blocks ignition & non-portal TP for mortals, respects bypass, and transitions cleanly across phases")
    void phaseGateEndToEndBehavior() {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("phase-gate.enabled", true);
        cfg.set("phase-gate.current-phase", 1);
        cfg.set("phase-gate.lock-nether", true);
        cfg.set("phase-gate.lock-end", true);
        cfg.set("phase-gate.block-nether-portal-ignition", true);
        cfg.set("phase-gate.block-non-portal-teleport", true);

        AtomicInteger saveCalls = new AtomicInteger(0);
        PhaseGateManager manager = new PhaseGateManager(null, () -> cfg, saveCalls::incrementAndGet);
        PhaseGateListener listener = new PhaseGateListener(manager);

        World overworld = mock(World.class);
        when(overworld.getEnvironment()).thenReturn(World.Environment.NORMAL);
        World nether = mock(World.class);
        when(nether.getEnvironment()).thenReturn(World.Environment.NETHER);
        World theEnd = mock(World.class);
        when(theEnd.getEnvironment()).thenReturn(World.Environment.THE_END);

        Location fromLoc = new Location(overworld, 10, 64, 10);
        fromLoc.setDirection(new Vector(1, 0, 0));
        Location netherLoc = new Location(nether, 1, 64, 1);
        Location endLoc = new Location(theEnd, 0, 64, 0);

        Player mortal = mock(Player.class);
        UUID mortalId = UUID.randomUUID();
        when(mortal.getUniqueId()).thenReturn(mortalId);
        when(mortal.getLocation()).thenReturn(fromLoc);
        when(mortal.hasPermission(Permissions.PHASE_BYPASS)).thenReturn(false);
        when(mortal.hasPermission(Permissions.ADMIN)).thenReturn(false);

        // 1. Mortal entering Nether portal is blocked, nudged, and alerted
        PlayerPortalEvent netherPortal = new PlayerPortalEvent(mortal, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL, 128, true, 16);
        listener.onPlayerPortal(netherPortal);
        assertTrue(netherPortal.isCancelled(), "Phase 1 must cancel Nether portal entry");
        verify(mortal, times(1)).sendMessage(any(Component.class));
        verify(mortal, times(1)).sendActionBar(any(Component.class));
        verify(mortal, times(1)).setVelocity(any(Vector.class));

        // 2. Repeated portal tick within 2.5s cooldown cancels without spamming chat
        PlayerPortalEvent repeatPortal = new PlayerPortalEvent(mortal, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL, 128, true, 16);
        listener.onPlayerPortal(repeatPortal);
        assertTrue(repeatPortal.isCancelled());
        verify(mortal, times(1)).sendMessage(any(Component.class));

        // 3. Mortal entering End portal is also blocked
        manager.clearCooldown(mortalId);
        PlayerPortalEvent endPortal = new PlayerPortalEvent(mortal, fromLoc, endLoc, PlayerTeleportEvent.TeleportCause.END_PORTAL, 128, true, 16);
        listener.onPlayerPortal(endPortal);
        assertTrue(endPortal.isCancelled(), "Phase 1 must cancel End portal entry");

        // 4. Nether portal fire ignition blocked for mortal & non-player dispenser
        PortalCreateEvent mortalIgnite = new PortalCreateEvent(Collections.emptyList(), overworld, mortal, PortalCreateEvent.CreateReason.FIRE);
        listener.onPortalCreate(mortalIgnite);
        assertTrue(mortalIgnite.isCancelled(), "Phase 1 must block flint-and-steel Nether ignition");

        PortalCreateEvent dispenserIgnite = new PortalCreateEvent(Collections.emptyList(), overworld, null, PortalCreateEvent.CreateReason.FIRE);
        listener.onPortalCreate(dispenserIgnite);
        assertTrue(dispenserIgnite.isCancelled(), "Phase 1 must block dispenser Nether ignition");

        // 5. Non-portal cross-dimension teleport blocked for mortal, allowed for ADMIN (builders using /mvtp),
        //    while physical portal entry STILL blocks ADMIN without explicit apexsions.phase.bypass
        PlayerTeleportEvent mortalTp = new PlayerTeleportEvent(mortal, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.COMMAND);
        listener.onCrossDimensionTeleport(mortalTp);
        assertTrue(mortalTp.isCancelled(), "Mortal command TP into locked Nether must be blocked");

        Player admin = mock(Player.class);
        when(admin.getUniqueId()).thenReturn(UUID.randomUUID());
        when(admin.getLocation()).thenReturn(fromLoc);
        when(admin.hasPermission(Permissions.ADMIN)).thenReturn(true);
        when(admin.hasPermission(Permissions.PHASE_BYPASS)).thenReturn(false);

        PlayerTeleportEvent adminCmdTp = new PlayerTeleportEvent(admin, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.COMMAND);
        listener.onCrossDimensionTeleport(adminCmdTp);
        assertFalse(adminCmdTp.isCancelled(), "Admin builder /mvtp into Nether must remain allowed");

        PlayerPortalEvent adminWalkPortal = new PlayerPortalEvent(admin, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL, 128, true, 16);
        listener.onPlayerPortal(adminWalkPortal);
        assertTrue(adminWalkPortal.isCancelled(), "Admin without explicit phase.bypass must still experience portal seal for playtesting");

        // 6. Explicit phase.bypass permission allows physical portal & ignition
        Player bypasser = mock(Player.class);
        when(bypasser.getUniqueId()).thenReturn(UUID.randomUUID());
        when(bypasser.getLocation()).thenReturn(fromLoc);
        when(bypasser.hasPermission(Permissions.PHASE_BYPASS)).thenReturn(true);

        PlayerPortalEvent bypassPortal = new PlayerPortalEvent(bypasser, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL, 128, true, 16);
        listener.onPlayerPortal(bypassPortal);
        assertFalse(bypassPortal.isCancelled());

        // 7. Phase preset 2 unlocks Nether while keeping End locked and persists to config
        manager.applyPhasePreset(2, false);
        assertEquals(2, manager.getCurrentPhase());
        assertFalse(manager.isNetherLocked());
        assertTrue(manager.isEndLocked());
        assertEquals(1, saveCalls.get());
        assertFalse(cfg.getBoolean("phase-gate.lock-nether"));
        assertTrue(cfg.getBoolean("phase-gate.lock-end"));

        PlayerPortalEvent phase2Nether = new PlayerPortalEvent(mortal, fromLoc, netherLoc, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL, 128, true, 16);
        listener.onPlayerPortal(phase2Nether);
        assertFalse(phase2Nether.isCancelled(), "Phase 2 must allow Nether portal entry");

        PlayerPortalEvent phase2End = new PlayerPortalEvent(mortal, fromLoc, endLoc, PlayerTeleportEvent.TeleportCause.END_PORTAL, 128, true, 16);
        listener.onPlayerPortal(phase2End);
        assertTrue(phase2End.isCancelled(), "Phase 2 must keep End portal locked");

        // 8. Phase preset 3 unlocks both dimensions
        manager.applyPhasePreset(3, false);
        assertFalse(manager.isNetherLocked());
        assertFalse(manager.isEndLocked());
        assertEquals(2, saveCalls.get());
    }

    @Test
    @DisplayName("OnboardingManager fires each Just-in-Time tip strictly once, never overwrites hotbar items, and persists across restarts")
    void onboardingJustInTimePersistenceAndSafeCompass(@TempDir Path tempDir) {
        File storage = tempDir.resolve("onboarding.yml").toFile();
        NamespacedKey compassKey = NamespacedKey.fromString("apexsionscore:onboarding_compass");
        assertNotNull(compassKey);

        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.isEnabled()).thenReturn(false); // sync save for deterministic test
        when(plugin.getLogger()).thenReturn(Logger.getLogger("OnboardingTest"));

        UUID playerId = UUID.randomUUID();
        Player player = mock(Player.class);
        PlayerInventory inv = mock(PlayerInventory.class);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getInventory()).thenReturn(inv);
        when(inv.getContents()).thenReturn(new ItemStack[36]);

        // Slot 8 occupied by an existing diamond sword -> must NEVER be overwritten!
        ItemStack existingSword = mock(ItemStack.class);
        when(existingSword.getType()).thenReturn(Material.DIAMOND_SWORD);
        when(inv.getItem(8)).thenReturn(existingSword);
        when(inv.firstEmpty()).thenReturn(2);

        ItemMeta compassMeta = mock(ItemMeta.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(compassMeta.getPersistentDataContainer()).thenReturn(pdc);
        when(pdc.has(compassKey, PersistentDataType.BYTE)).thenReturn(true);

        ItemStack mockedCompass = mock(ItemStack.class);
        when(mockedCompass.getType()).thenReturn(Material.COMPASS);
        when(mockedCompass.getItemMeta()).thenReturn(compassMeta);

        OnboardingManager manager = new OnboardingManager(plugin, storage, compassKey, () -> mockedCompass);

        // Welcome fires once, tags PDC, and adds compass via addItem (preserving occupied slot 8)
        manager.triggerWelcome(player);
        manager.triggerWelcome(player); // duplicate call must be a no-op
        assertTrue(manager.hasCompleted(playerId, OnboardingManager.STEP_WELCOME));
        verify(pdc, times(1)).set(compassKey, PersistentDataType.BYTE, (byte) 1);
        assertTrue(manager.isGuideCompass(mockedCompass));
        verify(inv, never()).setItem(eq(8), any());
        verify(inv, times(1)).addItem(mockedCompass);
        verify(player, times(1)).sendMessage(any(Component.class));

        // Contextual tips each fire once
        manager.triggerAfterKingdomChoose(player);
        manager.triggerAfterKingdomChoose(player);
        manager.triggerFirstMenuOpen(player);
        manager.triggerFirstWildernessBuild(player);
        manager.triggerFirstLevelUp(player, 2);
        manager.triggerFirstDeathRespawn(player);
        assertEquals(OnboardingManager.ALL_STEPS.size(), manager.getCompletedCount(playerId));
        verify(player, times(6)).sendMessage(any(Component.class));

        // Persist and verify reload retains all completed milestones
        manager.saveSync();
        OnboardingManager reloaded = new OnboardingManager(plugin, storage, compassKey, () -> mockedCompass);
        assertEquals(OnboardingManager.ALL_STEPS.size(), reloaded.getCompletedCount(playerId));
        for (String step : OnboardingManager.ALL_STEPS) {
            assertTrue(reloaded.hasCompleted(playerId, step), "Missing persisted step: " + step);
        }

        // Re-triggering after reload must remain silent
        reloaded.triggerWelcome(player);
        reloaded.triggerFirstLevelUp(player, 5);
        verify(player, times(6)).sendMessage(any(Component.class));
    }

    @Test
    @DisplayName("plugin.yml declares /menu command and non-OP apexsions.phase.bypass default: false")
    void pluginYmlRegistersMenuAndSafeBypassDefault() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("plugin.yml");
        assertNotNull(stream, "plugin.yml must be present on test classpath");
        YamlConfiguration pluginYml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

        assertNotNull(pluginYml.getConfigurationSection("commands.menu"), "/menu command must be registered");
        assertEquals("apexsions.command.menu", pluginYml.getString("commands.menu.permission"));
        assertEquals("false", String.valueOf(pluginYml.get("permissions.apexsions.phase.bypass.default")),
                "apexsions.phase.bypass MUST default to false so OPs can playtest the portal seal");
        assertEquals("true", String.valueOf(pluginYml.get("permissions.apexsions.command.menu.default")));
    }
}
