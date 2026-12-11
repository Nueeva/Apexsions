package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles the /lobby command.
 */
public class LobbyCommand implements CommandExecutor {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public LobbyCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<red>This command can only be executed by players or NPCs dispatching as player.</red>"));
            return true;
        }

        if (!player.hasPermission(Permissions.COMMAND_LOBBY)) {
            player.sendMessage(miniMessage.deserialize("<red>You do not have permission to use /lobby.</red>"));
            return true;
        }

        Location lobbyLoc = plugin.getConfigManager().getLobbyLocation();
        if (lobbyLoc == null || lobbyLoc.getWorld() == null) {
            player.sendMessage(miniMessage.deserialize("<red>Lobby spawn location is not set or Multiverse lobby world is not loaded yet.</red>"));
            return true;
        }

        if (plugin.getNameplateManager() != null) {
            plugin.getNameplateManager().ejectLegacyNameplatePassengers(player);
        }
        if (player.isInsideVehicle()) {
            if (plugin.getPoseManager() != null) {
                plugin.getPoseManager().standUp(player, false);
            }
            if (player.isInsideVehicle()) {
                player.leaveVehicle();
            }
        }

        player.sendMessage(miniMessage.deserialize("<gold>Teleportasi menuju Spawn Sanctum (The Threshold of Realities)...</gold>"));
        player.teleportAsync(lobbyLoc).thenAccept(success -> {
            if (success) {
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                player.sendMessage(miniMessage.deserialize("<green>Selamat datang di Spawn Sanctum (The Threshold)!</green>"));
            } else {
                plugin.getLogger().warning("Failed to teleport " + player.getName() + " to lobby ("
                        + lobbyLoc.getWorld().getName() + "): passengers=" + player.getPassengers().size()
                        + ", insideVehicle=" + player.isInsideVehicle());
                player.sendMessage(miniMessage.deserialize("<red>Gagal melakukan teleportasi ke Spawn Sanctum.</red>"));
            }
        });

        return true;
    }
}
