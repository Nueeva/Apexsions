package com.apexsions.chat.command;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.channel.ChatChannel;
import com.apexsions.chat.util.PlayerResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChannelCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChannelCommand(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain di dalam game.</red>"));
            return true;
        }

        String cmdName = command.getName().toLowerCase();

        if (cmdName.equals("global") || label.equalsIgnoreCase("g")) {
            return handleDirectChannel(player, "global", args);
        }
        if (cmdName.equals("kingdomchat") || label.equalsIgnoreCase("kchat")) {
            return handleDirectChannel(player, "kingdom", args);
        }
        if (cmdName.equals("staffchat") || label.equalsIgnoreCase("sc")) {
            return handleDirectChannel(player, "staff", args);
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("settings") || args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("menu")) {
            player.openInventory(new com.apexsions.chat.gui.ChatSettingsGUI(plugin, player).getInventory());
            return true;
        }

        if (args[0].equalsIgnoreCase("profile") && args.length > 1) {
            Player target = PlayerResolver.resolveOnline(args[1]);
            if (target != null && (player.canSee(target) || player.hasPermission("apexsionschat.admin") || player.isOp())) {
                player.openInventory(new com.apexsions.chat.gui.SocialProfileGUI(plugin, player, target).getInventory());
            } else {
                player.sendMessage(miniMessage.deserialize("<red>Pemain target tidak ditemukan atau sedang offline.</red>"));
            }
            return true;
        }

        String targetChannelId = args[0].toLowerCase();
        boolean success = plugin.getChannelManager().setPlayerChannel(player, targetChannelId);
        if (success) {
            ChatChannel channel = plugin.getChannelManager().getPlayerChannel(player);
            player.sendMessage(miniMessage.deserialize(
                    "<green>Kanal aktif dipindah ke <yellow><channel></yellow>.</green>",
                    Placeholder.unparsed("channel", channel.getName())
            ));
        } else {
            player.sendMessage(miniMessage.deserialize(
                    "<red>Tidak dapat pindah ke kanal '<channel>'. Periksa izin atau status kerajaanmu.</red>",
                    Placeholder.unparsed("channel", args[0])
            ));
        }

        return true;
    }

    private boolean handleDirectChannel(Player player, String channelId, String[] args) {
        if (args.length == 0) {
            boolean success = plugin.getChannelManager().setPlayerChannel(player, channelId);
            if (success) {
                ChatChannel channel = plugin.getChannelManager().getPlayerChannel(player);
                player.sendMessage(miniMessage.deserialize(
                        "<green>Kanal aktif dipindah ke <yellow><channel></yellow>.</green>",
                        Placeholder.unparsed("channel", channel.getName())
                ));
            } else {
                player.sendMessage(miniMessage.deserialize(
                        "<red>Tidak dapat masuk ke kanal <channel>. Periksa izin atau kerajaanmu.</red>",
                        Placeholder.unparsed("channel", channelId)
                ));
            }
            return true;
        }

        plugin.getChannelManager().getChannel(channelId).ifPresentOrElse(channel -> {
            String message = String.join(" ", args);
            plugin.getChatListener().dispatchDirectChannelMessage(player, channel, message);
        }, () -> player.sendMessage(miniMessage.deserialize(
                "<red>Kanal <channel> tidak ditemukan.</red>",
                Placeholder.unparsed("channel", channelId)
        )));

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            for (ChatChannel ch : plugin.getChannelManager().getChannels()) {
                if (sender instanceof Player p && ch.canSpeak(p)) {
                    if (ch.getId().toLowerCase().startsWith(args[0].toLowerCase())) {
                        list.add(ch.getId());
                    }
                }
            }
            String query = args[0].toLowerCase();
            if ("profile".startsWith(query)) list.add("profile");
            if ("settings".startsWith(query)) list.add("settings");
            return list;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("profile")) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }
        return Collections.emptyList();
    }
}
