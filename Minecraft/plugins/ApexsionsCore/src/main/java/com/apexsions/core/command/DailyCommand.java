package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.daily.DailyRewardGUI;
import com.apexsions.core.daily.DailyRewardManager;
import com.apexsions.core.gui.admin.AdminDailyRewardListGUI;
import com.apexsions.core.util.PlayerResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Handles /daily (aliases: /harian, /checkin, /streak) for 7-day login streak rewards.
 */
public class DailyCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public DailyCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        DailyRewardManager manager = plugin.getDailyRewardManager();
        if (manager == null) {
            sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Sistem hadiah harian belum aktif.</red>"));
            return true;
        }

        if (args.length >= 1 && (args[0].equalsIgnoreCase("admin")
                || args[0].equalsIgnoreCase("edit")
                || args[0].equalsIgnoreCase("rewards"))) {
            if (!sender.hasPermission("apexsions.daily.admin")) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                return true;
            }
            if (!(sender instanceof Player admin)) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <gray>Editor GUI hanya dapat dibuka di dalam game.</gray>"));
                return true;
            }
            new AdminDailyRewardListGUI(plugin, admin).open();
            if (admin.getLocation() != null) {
                admin.playSound(admin.getLocation(), "minecraft:ui.button.click", 0.85f, 1.15f);
            }
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("apexsions.daily.admin")) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                return true;
            }
            manager.loadRewardsConfig();
            sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Config <white>daily-rewards-config.yml</white> berhasil dimuat ulang.</green>"));
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("reset")) {
            if (!sender.hasPermission("apexsions.daily.admin")) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/daily reset <pemain></white></gray>"));
                return true;
            }
            Player online = PlayerResolver.resolveOnline(args[1]);
            OfflinePlayer target = online != null ? online : PlayerResolver.resolveOffline(args[1]);
            if (target == null || target.getUniqueId() == null) {
                sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><name></white> tidak ditemukan.</red>",
                        Placeholder.unparsed("name", args[1])));
                return true;
            }
            manager.resetPlayer(target.getUniqueId());
            String displayName = target.getName() != null ? target.getName() : args[1];
            sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Streak harian <white><name></white> berhasil direset.</green>",
                    Placeholder.unparsed("name", displayName)));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan <white>/daily reset <pemain></white> dari konsol.</gray>"));
            return true;
        }

        if (args.length >= 1 && (args[0].equalsIgnoreCase("claim") || args[0].equalsIgnoreCase("klaim"))) {
            DailyRewardManager.ClaimResult res = manager.claim(player);
            if (!res.success()) {
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <yellow>" + res.errorMessage() + "</yellow>"));
            }
            return true;
        }

        new DailyRewardGUI(plugin, manager, player).open();
        if (player.getLocation() != null) {
            player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.85f, 1.15f);
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> opts = new ArrayList<>();
            opts.add("claim");
            if (sender.hasPermission("apexsions.daily.admin")) {
                opts.add("admin");
                opts.add("reload");
                opts.add("reset");
            }
            return opts.stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset") && sender.hasPermission("apexsions.daily.admin")) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }
        return List.of();
    }
}
