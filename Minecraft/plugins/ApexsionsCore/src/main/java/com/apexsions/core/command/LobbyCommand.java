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
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
            return true;
        }

        if (!player.hasPermission(Permissions.COMMAND_LOBBY)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk menggunakan /lobby.</red>"));
            return true;
        }

        Location lobbyLoc = plugin.getConfigManager().getLobbyLocation();
        if (lobbyLoc == null || lobbyLoc.getWorld() == null) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Lokasi Lobby belum diatur atau dunia Lobby belum dimuat.</red>"));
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

        player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <gray>Memindahkan ke <white>Lobby</white>...</gray>"));
        player.teleportAsync(lobbyLoc).thenAccept(success -> {
            if (success) {
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
                player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Selamat datang di <white>Lobby</white>.</green>"));
            } else {
                plugin.getLogger().warning("Failed to teleport " + player.getName() + " to lobby ("
                        + lobbyLoc.getWorld().getName() + "): passengers=" + player.getPassengers().size()
                        + ", insideVehicle=" + player.isInsideVehicle());
                player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Gagal teleportasi ke Lobby.</red>"));
            }
        });

        return true;
    }
}
