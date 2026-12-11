package com.apexsions.chat.command;

import com.apexsions.chat.ApexsionsChatPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ApexsionsChatAdminCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ApexsionsChatAdminCommand(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("apexsionschat.admin")) {
            sender.sendMessage(miniMessage.deserialize("<red>Kamu tidak memiliki izin untuk perintah admin ApexsionsChat.</red>"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload":
                plugin.getConfigManager().loadAll();
                plugin.getModerationEngine().reloadCustomRules();
                plugin.getChannelManager().registerDefaultChannels();
                plugin.getGameManager().startScheduler();
                plugin.getAnnouncementManager().startScheduler();
                sender.sendMessage(miniMessage.deserialize("<green>Konfigurasi dan penjadwal ApexsionsChat berhasil dimuat ulang.</green>"));
                break;

            case "game":
                if (args.length > 1 && args[1].equalsIgnoreCase("start")) {
                    plugin.getGameManager().startRandomGame();
                    sender.sendMessage(miniMessage.deserialize("<green>Chat game dimulai secara manual.</green>"));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/apexsionschat game start</yellow></red>"));
                }
                break;

            case "announce":
                plugin.getAnnouncementManager().broadcastNext();
                sender.sendMessage(miniMessage.deserialize("<green>Pengumuman berikutnya berhasil dikirim.</green>"));
                break;

            case "mute":
            case "lock":
                boolean newState = !plugin.getModerationEngine().isGlobalMuted();
                plugin.getModerationEngine().setGlobalMuted(newState);
                if (newState) {
                    Bukkit.broadcast(miniMessage.deserialize("<red><bold>Chat global dibisukan oleh staf.</bold></red>"));
                } else {
                    Bukkit.broadcast(miniMessage.deserialize("<green><bold>Chat global telah dibuka kembali.</bold></green>"));
                }
                break;

            case "clear":
                Component blank = Component.empty();
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!p.hasPermission("apexsionschat.admin")) {
                        for (int i = 0; i < 100; i++) {
                            p.sendMessage(blank);
                        }
                    }
                }
                Bukkit.broadcast(miniMessage.deserialize("<yellow>Riwayat chat dibersihkan oleh staf.</yellow>"));
                break;

            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<gold><bold>ApexsionsChat Admin</bold></gold>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/apexsionschat reload</yellow> <gray>- Muat ulang konfigurasi</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/apexsionschat game start</yellow> <gray>- Mulai chat game</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/apexsionschat announce</yellow> <gray>- Kirim pengumuman berikutnya</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/apexsionschat mute</yellow> <gray>- Bisukan atau buka chat global</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/apexsionschat clear</yellow> <gray>- Bersihkan layar chat pemain</gray>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("apexsionschat.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return Arrays.asList("reload", "game", "announce", "mute", "clear");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("game")) {
            return Collections.singletonList("start");
        }
        return Collections.emptyList();
    }
}
