package com.apexsions.core.player;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Listens for player movement across BlueMap kingdom boundaries and displays territory entry notifications.
 */
public class TerritoryListener implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, String> lastTerritory = new ConcurrentHashMap<>();

    public TerritoryListener(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();

        // Only check when block coordinates change
        if (from.getBlockX() == to.getBlockX() &&
            from.getBlockY() == to.getBlockY() &&
            from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();
        Optional<Region> regionOpt = plugin.getRegionManager().getRegionAt(to);
        String currentKey = regionOpt.map(Region::getKey).orElse("WILDERNESS");

        String previousKey = lastTerritory.put(player.getUniqueId(), currentKey);

        // If territory changed, notify player via ActionBar
        if (previousKey != null && !previousKey.equalsIgnoreCase(currentKey)) {
            if (regionOpt.isPresent()) {
                Region region = regionOpt.get();
                String message;
                Sound sound = Sound.BLOCK_NOTE_BLOCK_CHIME;

                switch (region.getKey()) {
                    case "ZENITHAR":
                        message = "<#f5c542><bold>Wilayah</bold></#f5c542> <dark_gray>·</dark_gray> <gold>Kerajaan Zenithar</gold>";
                        break;
                    case "SOLTERRA":
                        message = "<red><bold>Wilayah</bold></red> <dark_gray>·</dark_gray> <dark_red>Kerajaan Solterra</dark_red>";
                        break;
                    case "SYLVAMOOR":
                        message = "<green><bold>Wilayah</bold></green> <dark_gray>·</dark_gray> <aqua>Kerajaan Sylvamoor</aqua>";
                        break;
                    case "SIONS":
                        message = "<red><bold>Zona Terlarang</bold></red> <dark_gray>·</dark_gray> <light_purple><bold>Terra Interdicta</bold></light_purple> <dark_gray>(</dark_gray><gray>Sions</gray><dark_gray>)</dark_gray>";
                        sound = Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE;
                        break;
                    default:
                        message = "<#f5c542><bold>Wilayah</bold></#f5c542> <dark_gray>·</dark_gray> " + region.getDisplayName();
                        break;
                }

                Component tb = miniMessage.deserialize(message);
                if (plugin.getActionBarArbiter() != null) {
                    plugin.getActionBarArbiter().send(player, com.apexsions.core.ui.ActionBarArbiter.Priority.FEEDBACK, tb, 30);
                } else {
                    player.sendActionBar(tb);
                }
                player.playSound(player.getLocation(), sound, 0.5f, 1.2f);
                if (plugin.getHudManager() != null) {
                    plugin.getHudManager().showRegionBanner(player, region.getKey(), null);
                    plugin.getHudManager().refreshPlayer(player, true);
                }
            } else if (!previousKey.equalsIgnoreCase("WILDERNESS")) {
                Component wildBar = miniMessage.deserialize("<gray><bold>Wilayah</bold></gray> <dark_gray>·</dark_gray> <white>Alam Liar</white>");
                if (plugin.getActionBarArbiter() != null) {
                    plugin.getActionBarArbiter().send(player, com.apexsions.core.ui.ActionBarArbiter.Priority.FEEDBACK, wildBar, 30);
                } else {
                    player.sendActionBar(wildBar);
                }
                if (plugin.getHudManager() != null) {
                    plugin.getHudManager().refreshPlayer(player, true);
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastTerritory.remove(event.getPlayer().getUniqueId());
    }

    public Optional<String> getCurrentTerritory(UUID playerId) {
        return Optional.ofNullable(lastTerritory.get(playerId));
    }
}
