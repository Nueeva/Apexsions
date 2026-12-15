package com.apexsions.core.resourcepack;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which online Java players have successfully loaded the custom Apexsions resource pack
 * so chat, TAB, and UI components can render pixel-art PUA bitmap badges exclusively for clients
 * capable of displaying them while automatically falling back to clean MiniMessage pills for
 * Bedrock (Floodgate) players, console, Discord bridges, and players who declined the pack.
 *
 * Paper 1.20.2+ / 26.x negotiates {@code server.properties} resource packs during the
 * Configuration phase before {@link PlayerJoinEvent}, so {@link PlayerResourcePackStatusEvent}
 * often does not fire during Play phase for already-accepted server packs. We therefore inspect
 * {@link Player#getResourcePackStatus()} and {@link Server#isResourcePackRequired()} on join and
 * lazily on lookup while respecting explicit declines/failures.
 */
public class ResourcePackTracker implements Listener {

    private final Set<UUID> packLoadedPlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> explicitlyRejectedPlayers = ConcurrentHashMap.newKeySet();

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(@NotNull PlayerJoinEvent event) {
        detectPlayerPack(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePackStatus(@NotNull PlayerResourcePackStatusEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (isBedrockPlayer(uuid)) {
            packLoadedPlayers.remove(uuid);
            explicitlyRejectedPlayers.remove(uuid);
            return;
        }

        PlayerResourcePackStatusEvent.Status status = event.getStatus();
        if (status == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            explicitlyRejectedPlayers.remove(uuid);
            packLoadedPlayers.add(uuid);
        } else if (isFailureStatus(status)) {
            packLoadedPlayers.remove(uuid);
            explicitlyRejectedPlayers.add(uuid);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        packLoadedPlayers.remove(uuid);
        explicitlyRejectedPlayers.remove(uuid);
    }

    /**
     * Re-evaluates all currently online players (useful on startup/reload).
     */
    public void recheckOnlinePlayers() {
        Server server = Bukkit.getServer();
        if (server == null) {
            return;
        }
        for (Player player : server.getOnlinePlayers()) {
            detectPlayerPack(player);
        }
    }

    /**
     * Detects pack state for a live Java player, covering Paper Configuration-phase packs.
     */
    public void detectPlayerPack(@Nullable Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (isBedrockPlayer(uuid)) {
            packLoadedPlayers.remove(uuid);
            return;
        }
        if (explicitlyRejectedPlayers.contains(uuid)) {
            packLoadedPlayers.remove(uuid);
            return;
        }

        PlayerResourcePackStatusEvent.Status status = null;
        try {
            status = player.getResourcePackStatus();
        } catch (Throwable ignored) {}

        if (status == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            packLoadedPlayers.add(uuid);
            return;
        }
        if (isFailureStatus(status)) {
            packLoadedPlayers.remove(uuid);
            explicitlyRejectedPlayers.add(uuid);
            return;
        }

        // Paper/Vanilla enforces require-resource-pack=true during Configuration phase before join;
        // any non-Bedrock Java player who reaches Play phase has accepted/loaded the required pack.
        if (status == null && isRequiredServerPackConfigured()) {
            packLoadedPlayers.add(uuid);
        }
    }

    /**
     * Returns true only for Java players confirmed to have loaded the server resource pack.
     * Always returns false for Bedrock/Floodgate UUIDs (MSB == 0) because Geyser does not
     * convert Java custom bitmap font PUA glyphs to Bedrock chat fonts.
     */
    public boolean hasLoadedPack(@Nullable UUID uuid) {
        if (uuid == null || isBedrockPlayer(uuid) || explicitlyRejectedPlayers.contains(uuid)) {
            return false;
        }
        if (packLoadedPlayers.contains(uuid)) {
            return true;
        }
        Server server = Bukkit.getServer();
        if (server != null) {
            Player online = server.getPlayer(uuid);
            if (online != null) {
                detectPlayerPack(online);
                return packLoadedPlayers.contains(uuid);
            }
        }
        return false;
    }

    /**
     * Manual override helper used by tests or admin diagnostics.
     */
    public void setLoadedPack(@NotNull UUID uuid, boolean loaded) {
        if (loaded && !isBedrockPlayer(uuid)) {
            explicitlyRejectedPlayers.remove(uuid);
            packLoadedPlayers.add(uuid);
        } else {
            packLoadedPlayers.remove(uuid);
            if (!isBedrockPlayer(uuid)) {
                explicitlyRejectedPlayers.add(uuid);
            }
        }
    }

    private static boolean isFailureStatus(@Nullable PlayerResourcePackStatusEvent.Status status) {
        return status == PlayerResourcePackStatusEvent.Status.DECLINED
                || status == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD
                || status == PlayerResourcePackStatusEvent.Status.INVALID_URL
                || status == PlayerResourcePackStatusEvent.Status.FAILED_RELOAD
                || status == PlayerResourcePackStatusEvent.Status.DISCARDED;
    }

    private static boolean isRequiredServerPackConfigured() {
        Server server = Bukkit.getServer();
        if (server == null) {
            return false;
        }
        try {
            String url = server.getResourcePack();
            return server.isResourcePackRequired() && url != null && !url.isBlank();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isBedrockPlayer(@Nullable UUID uuid) {
        if (uuid == null) return false;
        if (uuid.getMostSignificantBits() == 0L) return true;
        // Also detect globally-linked Floodgate Bedrock players (Java UUID, MSB != 0)
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Object result = apiClass.getMethod("isFloodgatePlayer", UUID.class).invoke(api, uuid);
            if (Boolean.TRUE.equals(result)) return true;
        } catch (Throwable ignored) {}
        Server server = Bukkit.getServer();
        if (server != null) {
            Player p = server.getPlayer(uuid);
            if (p != null && p.getName() != null && p.getName().startsWith(".")) return true;
        }
        return false;
    }
}
