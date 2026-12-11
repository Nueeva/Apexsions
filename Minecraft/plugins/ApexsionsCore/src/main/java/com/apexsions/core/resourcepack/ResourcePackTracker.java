package com.apexsions.core.resourcepack;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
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
 */
public class ResourcePackTracker implements Listener {

    private final Set<UUID> packLoadedPlayers = ConcurrentHashMap.newKeySet();

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePackStatus(@NotNull PlayerResourcePackStatusEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (isBedrockPlayer(uuid)) {
            packLoadedPlayers.remove(uuid);
            return;
        }

        PlayerResourcePackStatusEvent.Status status = event.getStatus();
        if (status == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            packLoadedPlayers.add(uuid);
        } else if (status == PlayerResourcePackStatusEvent.Status.DECLINED
                || status == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD
                || status == PlayerResourcePackStatusEvent.Status.INVALID_URL
                || status == PlayerResourcePackStatusEvent.Status.FAILED_RELOAD
                || status == PlayerResourcePackStatusEvent.Status.DISCARDED) {
            packLoadedPlayers.remove(uuid);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        packLoadedPlayers.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Returns true only for Java players confirmed to have loaded the server resource pack.
     * Always returns false for Bedrock/Floodgate UUIDs (MSB == 0) because Geyser does not
     * convert Java custom bitmap font PUA glyphs to Bedrock chat fonts.
     */
    public boolean hasLoadedPack(@Nullable UUID uuid) {
        if (uuid == null || isBedrockPlayer(uuid)) {
            return false;
        }
        return packLoadedPlayers.contains(uuid);
    }

    /**
     * Manual override helper used by tests or admin diagnostics.
     */
    public void setLoadedPack(@NotNull UUID uuid, boolean loaded) {
        if (loaded && !isBedrockPlayer(uuid)) {
            packLoadedPlayers.add(uuid);
        } else {
            packLoadedPlayers.remove(uuid);
        }
    }

    public static boolean isBedrockPlayer(@Nullable UUID uuid) {
        return uuid != null && uuid.getMostSignificantBits() == 0L;
    }
}
