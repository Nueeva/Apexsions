package com.apexsions.core.player;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.Optional;

/**
 * Listens for player connection events to manage cached profiles and first-join guidance.
 */
public class PlayerListener implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public PlayerListener(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }

        // Asynchronously load or create player data before player spawns in world
        try {
            plugin.getPlayerDataService().loadOrCreate(event.getUniqueId(), event.getName()).join();
        } catch (Exception e) {
            plugin.getLogger().warning("Error pre-loading data for " + event.getName() + ": " + e.getMessage());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 1. Preserve custom nicknames (ApexsionsChat) instead of wiping displayName on join

        // 2. Handle LuckPerms Rank default / owner assignment
        if (plugin.getLuckPermsHook().isAvailable() && plugin.getLuckPermsHook().getRankProvisioner() != null) {
            plugin.getLuckPermsHook().getRankProvisioner().handlePlayerJoin(player);
        }

        // 3. Reconcile Level progression (ensure data is loaded in cache even if reconnect bypassed pre-login)
        PlayerData playerData = plugin.getPlayerDataService().getCached(player.getUniqueId()).orElseGet(() -> {
            try {
                return plugin.getPlayerDataService().loadOrCreate(player.getUniqueId(), player.getName()).join();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed fallback load on join for " + player.getName() + ": " + e.getMessage());
                return null;
            }
        });

        if (playerData != null) {
            if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player)) {
                if (playerData.hasRegion()) {
                    plugin.getPlayerDataService().updateRegion(player.getUniqueId(), null);
                }
            }
            plugin.getLevelManager().reconcileLevel(playerData, player);
        }

        // 4. Synchronize rank nametag and scoreboard team immediately and after async rank provisioning
        if (plugin.getRankAnimationManager() != null) {
            plugin.getRankAnimationManager().updatePlayerNameplate(player);
            plugin.getRankAnimationManager().setupScoreboardForNewPlayer(player);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && plugin.getRankAnimationManager() != null) {
                plugin.getRankAnimationManager().updatePlayerNameplate(player);
                plugin.getRankAnimationManager().setupScoreboardForNewPlayer(player);
            }
        }, 10L);
        
        // 5. Synchronize player stats with Web Platform after authentication / rank init
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && plugin.getWebBridgeService() != null) {
                plugin.getWebBridgeService().syncPlayerAsync(player);
            }
        }, 40L);

        // 5. First-join guidance
        if (!player.hasPlayedBefore()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    boolean isStaff = plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player);
                    if (isStaff) {
                        player.sendMessage(miniMessage.deserialize("<#38bdf8>Apexsions</#38bdf8> <dark_gray>›</dark_gray> <gray>Masuk sebagai staf Aetherion (mode pengawasan aktif).</gray>"));
                        return;
                    }

                    net.kyori.adventure.title.Title.Times times = net.kyori.adventure.title.Title.Times.times(
                            java.time.Duration.ofMillis(500),
                            java.time.Duration.ofMillis(3500),
                            java.time.Duration.ofMillis(800)
                    );
                    net.kyori.adventure.title.Title welcomeTitle = net.kyori.adventure.title.Title.title(
                            miniMessage.deserialize("<#f5c542><bold>APEXSIONS</bold></#f5c542>"),
                            miniMessage.deserialize("<gray>Selamat datang, </gray><white>" + net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().escapeTags(player.getName()) + "</white>"),
                            times
                    );
                    player.showTitle(welcomeTitle);

                    player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>›</dark_gray> <gray>Pilih kerajaanmu (<#f5c542>Zenithar</#f5c542>, <#ef5350>Solterra</#ef5350>, atau <#2ecc71>Sylvamoor</#2ecc71>): </gray><gold><click:run_command:'/kingdom choose'><hover:show_text:'<yellow>Klik untuk membuka menu pilihan kerajaan</yellow>'>[Pilih Kerajaan]</click></gold>"));
                }
            }, 30L); // 1.5 seconds delay after initial spawn
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();

        // Record death coordinates into DeathCoordinateManager
        if (plugin.getDeathCoordinateManager() != null) {
            plugin.getDeathCoordinateManager().recordDeath(player, event);
            if (plugin.getWebBridgeService() != null && plugin.getWebBridgeService().isEnabled()) {
                plugin.getWebBridgeService().syncPlayerAsync(player);
            }
        }

        // Publish PvP kill to the web Chronicles live feed
        if (plugin.getWebBridgeService() != null) {
            Player killer = player.getKiller();
            if (killer != null && !killer.equals(player)) {
                plugin.getWebBridgeService().publishEventAsync("PLAYER_KILL", killer.getName(), player.getName(),
                        killer.getName() + " mengalahkan " + player.getName() + " di medan perang");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && plugin.getNameplateManager() != null) {
                plugin.getNameplateManager().refreshPlayer(player);
            }
        }, 2L);

        // 2. Delayed interactive death coordinate card notification
        if (plugin.getDeathCoordinateManager() != null && plugin.getDeathCoordinateManager().isNotifyOnRespawn()) {
            long delay = plugin.getDeathCoordinateManager().getNotifyDelayTicks();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getDeathCoordinateManager().sendSelfDeathNotification(player);
                }
            }, delay);
        }

        if (!plugin.getConfigManager().isRespawnAtKingdom()) {
            return;
        }

        boolean overrideBed = plugin.getConfigManager().isOverrideBedSpawn();
        if (!overrideBed) {
            if (event.isBedSpawn() || event.isAnchorSpawn()) {
                return;
            }
            Location bedLoc = player.getRespawnLocation();
            if (bedLoc != null) {
                event.setRespawnLocation(bedLoc);
                return;
            }
        }

        plugin.getPlayerDataService().getCached(player.getUniqueId()).ifPresent(data -> {
            if (data.hasRegion()) {
                Optional<Region> regionOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                if (regionOpt.isPresent()) {
                    Optional<Location> spawnLoc = regionOpt.get().getBukkitSpawnLocation();
                    if (spawnLoc.isPresent()) {
                        event.setRespawnLocation(spawnLoc.get());
                    }
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onQuit(PlayerQuitEvent event) {
        if (plugin.getMortalEmulationManager() != null) {
            plugin.getMortalEmulationManager().handleQuit(event.getPlayer().getUniqueId());
        }
        if (plugin.getWebBridgeService() != null) {
            plugin.getWebBridgeService().syncPlayerAsync(event.getPlayer());
        }
        plugin.getPlayerDataService().flush(event.getPlayer().getUniqueId());
    }
}
