package com.apexsions.core.nameplate;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.command.LobbyCommand;
import com.apexsions.core.config.ConfigManager;
import com.apexsions.core.kit.KitManager;
import com.apexsions.core.player.PlayerDataService;
import com.apexsions.core.pose.PoseManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Behavioral regression tests for:
 * 1. NameplateManager floating TextDisplay (must NEVER call player.addPassenger, which blocks Paper teleports).
 * 2. Legacy TextDisplay passenger ejection on join / attach / /lobby.
 * 3. Smooth non-passenger tracking & world-change detach/re-attach.
 * 4. LobbyCommand vehicle stand-up + passenger cleanup before teleportAsync.
 * 5. KitManager shutdown-safe synchronous cooldown persistence (no IllegalPluginAccessException on onDisable).
 */
class NameplateAndShutdownTest {

    @TempDir
    Path tempDir;

    private ApexsionsCorePlugin plugin;
    private FileConfiguration config;
    private PlayerDataService playerDataService;
    private World overworld;
    private World lobbyWorld;

    @BeforeEach
    void setUp() {
        plugin = mock(ApexsionsCorePlugin.class);
        config = new YamlConfiguration();
        config.set("nameplate.enabled", true);
        config.set("nameplate.refresh-ticks", 40L);
        config.set("nameplate.follow-ticks", 2L);
        config.set("nameplate.y-offset", 0.35);

        playerDataService = mock(PlayerDataService.class);
        when(playerDataService.getCached(any())).thenReturn(Optional.empty());

        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getPlayerDataService()).thenReturn(playerDataService);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("ApexsionsCoreNameplateTest"));
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getName()).thenReturn("ApexsionsCore");
        when(plugin.isEnabled()).thenReturn(true);

        overworld = mock(World.class);
        when(overworld.getName()).thenReturn("world");
        lobbyWorld = mock(World.class);
        when(lobbyWorld.getName()).thenReturn("lobby");
    }

    @SuppressWarnings("unchecked")
    private TextDisplay stubSpawnableDisplay(World targetWorld) {
        TextDisplay spawned = mock(TextDisplay.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(spawned.getPersistentDataContainer()).thenReturn(pdc);
        when(spawned.isValid()).thenReturn(true);
        when(spawned.getWorld()).thenReturn(targetWorld);
        when(targetWorld.spawn(any(Location.class), eq(TextDisplay.class), any(Consumer.class)))
                .thenAnswer(inv -> {
                    Location loc = inv.getArgument(0);
                    Consumer<TextDisplay> initializer = inv.getArgument(2);
                    when(spawned.getLocation()).thenReturn(loc);
                    initializer.accept(spawned);
                    return spawned;
                });
        return spawned;
    }

    @Test
    @DisplayName("attach spawns floating TextDisplay above head and NEVER mounts it as player passenger")
    void attachNeverUsesAddPassenger() {
        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("NuevaID");
        when(player.isOnline()).thenReturn(true);
        when(player.isDead()).thenReturn(false);
        when(player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(player.isInvisible()).thenReturn(false);
        when(player.getWorld()).thenReturn(overworld);
        when(player.getHeight()).thenReturn(1.8);
        when(player.getLocation()).thenReturn(new Location(overworld, -80.0, 64.0, 176.0));
        when(player.getPassengers()).thenReturn(Collections.emptyList());

        TextDisplay spawned = stubSpawnableDisplay(overworld);
        NameplateManager manager = new NameplateManager(plugin);

        manager.attach(player);

        verify(player, never()).addPassenger(any());
        verify(spawned, atLeastOnce()).setVisibleByDefault(false);
        verify(spawned, never()).setVisibleByDefault(true);
        verify(spawned).setBillboard(Display.Billboard.CENTER);
        verify(spawned).setTeleportDuration(2);
        verify(spawned).setPersistent(false);
        verify(spawned.getPersistentDataContainer())
                .set(eq(NameplateManager.NAMEPLATE_KEY), eq(PersistentDataType.BYTE), eq((byte) 1));
        verify(player).hideEntity(plugin, spawned);
        assertEquals(65.8, spawned.getLocation().getY(), 0.001);

        manager.stop();
        verify(spawned).remove();
    }

    @Test
    @DisplayName("ejectLegacyNameplatePassengers removes legacy TextDisplay passenger while preserving unrelated entities")
    void ejectsOnlyLegacyNameplatePassengers() {
        Player player = mock(Player.class);

        TextDisplay legacyNameplate = mock(TextDisplay.class);
        PersistentDataContainer legacyPdc = mock(PersistentDataContainer.class);
        when(legacyNameplate.getPersistentDataContainer()).thenReturn(legacyPdc);
        when(legacyPdc.has(NameplateManager.NAMEPLATE_KEY, PersistentDataType.BYTE)).thenReturn(false);
        when(legacyNameplate.isPersistent()).thenReturn(false);
        when(legacyNameplate.getBillboard()).thenReturn(Display.Billboard.CENTER);
        when(legacyNameplate.getLineWidth()).thenReturn(220);

        Parrot unrelatedPet = mock(Parrot.class);
        when(player.getPassengers()).thenReturn(List.of(legacyNameplate, unrelatedPet));

        NameplateManager manager = new NameplateManager(plugin);
        int removed = manager.ejectLegacyNameplatePassengers(player);

        assertEquals(1, removed);
        verify(player).removePassenger(legacyNameplate);
        verify(legacyNameplate).remove();
        verify(player, never()).removePassenger(unrelatedPet);
    }

    @Test
    @DisplayName("syncAllPositions moves display smoothly on small movement and skips stationary players")
    void syncAllPositionsTracksMovementAndSkipsStationary() {
        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("NuevaID");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(overworld);
        when(player.getHeight()).thenReturn(1.8);
        when(player.getPassengers()).thenReturn(Collections.emptyList());

        Location startLoc = new Location(overworld, 10.0, 64.0, 20.0);
        when(player.getLocation()).thenReturn(startLoc);

        TextDisplay display = stubSpawnableDisplay(overworld);
        NameplateManager manager = new NameplateManager(plugin);
        manager.attach(player);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn((Collection) List.of(player));

            // Stationary: zero teleports
            manager.syncAllPositions();
            verify(display, never()).teleport(any(Location.class));

            // Player walks 2 blocks east
            when(player.getLocation()).thenReturn(new Location(overworld, 12.0, 64.0, 20.0));
            manager.syncAllPositions();

            ArgumentCaptor<Location> locCaptor = ArgumentCaptor.forClass(Location.class);
            verify(display, times(1)).teleport(locCaptor.capture());
            assertEquals(12.0, locCaptor.getValue().getX(), 0.001);
            assertEquals(65.8, locCaptor.getValue().getY(), 0.001);
            assertEquals(20.0, locCaptor.getValue().getZ(), 0.001);
        }
    }

    @Test
    @DisplayName("onTeleport detaches display on cross-world teleport and schedules re-attach")
    void crossWorldTeleportDetachesAndReschedules() {
        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("NuevaID");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(overworld);
        when(player.getHeight()).thenReturn(1.8);
        when(player.getLocation()).thenReturn(new Location(overworld, 0.0, 64.0, 0.0));
        when(player.getPassengers()).thenReturn(Collections.emptyList());

        TextDisplay display = stubSpawnableDisplay(overworld);
        NameplateManager manager = new NameplateManager(plugin);
        manager.attach(player);

        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

            PlayerTeleportEvent tpEvent = new PlayerTeleportEvent(
                    player,
                    new Location(overworld, 0.0, 64.0, 0.0),
                    new Location(lobbyWorld, 0.5, -58.0, 0.5),
                    PlayerTeleportEvent.TeleportCause.PLUGIN
            );
            manager.onTeleport(tpEvent);

            verify(display).remove();
            verify(scheduler).runTaskLater(eq(plugin), any(Runnable.class), eq(2L));
        }
    }

    @Test
    @DisplayName("LobbyCommand clears legacy passenger and vehicle state before teleportAsync")
    void lobbyCommandCleansPassengerAndVehicleBeforeTeleport() {
        ConfigManager configManager = mock(ConfigManager.class);
        Location lobbyLoc = new Location(lobbyWorld, 0.5, -58.0, 0.5);
        when(configManager.getLobbyLocation()).thenReturn(lobbyLoc);

        NameplateManager nameplateManager = mock(NameplateManager.class);
        PoseManager poseManager = mock(PoseManager.class);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(plugin.getNameplateManager()).thenReturn(nameplateManager);
        when(plugin.getPoseManager()).thenReturn(poseManager);

        Player player = mock(Player.class);
        when(player.hasPermission(Permissions.COMMAND_LOBBY)).thenReturn(true);
        when(player.isInsideVehicle()).thenReturn(true, false);
        when(player.getLocation()).thenReturn(lobbyLoc);
        when(player.teleportAsync(lobbyLoc)).thenReturn(CompletableFuture.completedFuture(true));

        LobbyCommand cmd = new LobbyCommand(plugin);
        boolean handled = cmd.onCommand(player, mock(Command.class), "lobby", new String[0]);

        assertTrue(handled);
        verify(nameplateManager).ejectLegacyNameplatePassengers(player);
        verify(poseManager).standUp(player, false);
        verify(player).teleportAsync(lobbyLoc);
    }

    @Test
    @DisplayName("KitManager saveCooldownsAsync writes synchronously without scheduling when plugin is disabled")
    void kitManagerSavesCooldownsSynchronouslyDuringDisable() {
        Server server = mock(Server.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);

        // Simulate plugin being disabled during onDisable()
        when(plugin.isEnabled()).thenReturn(false);

        KitManager kitManager = new KitManager(plugin);
        UUID playerId = UUID.randomUUID();
        kitManager.setCooldown(playerId, "starter", 3600L);

        // Must NEVER call runTaskAsynchronously when plugin is disabled (avoids IllegalPluginAccessException)
        verify(scheduler, never()).runTaskAsynchronously(any(), any(Runnable.class));

        File cooldownsFile = new File(new File(tempDir.toFile(), "kits"), "cooldowns.yml");
        assertTrue(cooldownsFile.exists(), "kits/cooldowns.yml must be persisted synchronously during shutdown");
        YamlConfiguration persisted = YamlConfiguration.loadConfiguration(cooldownsFile);
        assertTrue(persisted.getLong("cooldowns." + playerId + ".starter", 0L) > System.currentTimeMillis());
    }

    @Test
    @DisplayName("syncVisibility never reveals nameplate to owner and updates other viewers cleanly")
    void syncVisibilityNeverRevealsToOwner() {
        UUID ownerId = UUID.randomUUID();
        Player owner = mock(Player.class);
        when(owner.getUniqueId()).thenReturn(ownerId);
        when(owner.getName()).thenReturn("OwnerPlayer");
        when(owner.isOnline()).thenReturn(true);
        when(owner.isDead()).thenReturn(false);
        when(owner.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(owner.isInvisible()).thenReturn(false);
        when(owner.getWorld()).thenReturn(overworld);
        when(owner.getHeight()).thenReturn(1.8);
        when(owner.getLocation()).thenReturn(new Location(overworld, 10.0, 64.0, 10.0));
        when(owner.getPassengers()).thenReturn(Collections.emptyList());

        UUID viewerId = UUID.randomUUID();
        Player viewer = mock(Player.class);
        when(viewer.getUniqueId()).thenReturn(viewerId);
        when(viewer.getName()).thenReturn("ViewerPlayer");
        when(viewer.isOnline()).thenReturn(true);
        when(viewer.getWorld()).thenReturn(overworld);
        when(viewer.canSee(owner)).thenReturn(true);

        TextDisplay spawned = stubSpawnableDisplay(overworld);
        when(owner.canSee(spawned)).thenReturn(false);
        when(viewer.canSee(spawned)).thenReturn(false);

        NameplateManager manager = new NameplateManager(plugin);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            Server server = mock(Server.class);
            bukkit.when(Bukkit::getServer).thenReturn(server);
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn((Collection) List.of(owner, viewer));

            manager.attach(owner);

            verify(spawned, never()).setVisibleByDefault(true);
            verify(owner, never()).showEntity(any(), eq(spawned));
            verify(viewer).showEntity(plugin, spawned);

            // Owner becomes invisible -> viewer must stop seeing nameplate; owner still never shown it
            when(owner.isInvisible()).thenReturn(true);
            when(viewer.canSee(spawned)).thenReturn(true);
            manager.refreshPlayer(owner);

            verify(viewer).hideEntity(plugin, spawned);
            verify(owner, never()).showEntity(any(), eq(spawned));

            // Owner becomes visible again -> viewer shown again; visibleByDefault still never flipped true
            when(owner.isInvisible()).thenReturn(false);
            when(viewer.canSee(spawned)).thenReturn(false);
            manager.refreshPlayer(owner);

            verify(viewer, times(2)).showEntity(plugin, spawned);
            verify(spawned, never()).setVisibleByDefault(true);
            verify(owner, never()).showEntity(any(), eq(spawned));
        }
    }
}
