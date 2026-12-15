package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.cosmetics.CosmeticItem;
import com.apexsions.core.cosmetics.gui.CosmeticsMainGUI;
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
import java.util.List;
import java.util.Locale;

/**
 * Handles /cosmetics (player 3D/particle GUI + console/admin unlock for Crates & Webstore).
 */
public class CosmeticsCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public CosmeticsCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // Admin / Console unlock: /cosmetics unlock <player> <cosmetic_id>
        if (args.length >= 1 && (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("give"))) {
            if (!sender.hasPermission(Permissions.ADMIN)) {
                sender.sendMessage(mm.deserialize("<red>Hanya admin/console yang dapat membuka paksa kosmetik pemain.</red>"));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/cosmetics unlock <pemain> <id_kosmetik></white></gray>"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(mm.deserialize("<red>Pemain <white>" + args[1] + "</white> sedang offline.</red>"));
                return true;
            }
            CosmeticItem item = plugin.getCosmeticsManager().getCosmetic(args[2]).orElse(null);
            if (item == null) {
                sender.sendMessage(mm.deserialize("<red>ID kosmetik tidak ditemukan: <white>" + args[2] + "</white></red>"));
                return true;
            }
            plugin.getCosmeticsManager().unlockCosmetic(target.getUniqueId(), item.getId());
            sender.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <green>Membuka <white>" + item.getId() + "</white> untuk <white>" + target.getName() + "</white>.</green>"));
            target.sendMessage(mm.deserialize("<#f5c542>Kosmetik Baru!</#f5c542> <dark_gray>·</dark_gray> <green>Kamu membuka </green>" + item.getDisplayName() + "<green>! Pakai di <white>/cosmetics</white>.</green>"));
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("list") && sender.hasPermission(Permissions.ADMIN)) {
            StringBuilder sb = new StringBuilder();
            for (CosmeticItem it : plugin.getCosmeticsManager().getAllCosmetics()) {
                if (!sb.isEmpty()) sb.append("<dark_gray>, </dark_gray>");
                sb.append("<white>").append(it.getId()).append("</white>");
            }
            sender.sendMessage(mm.deserialize("<#f5c542><bold>Katalog Kosmetik</bold></#f5c542> <gray>(" + plugin.getCosmeticsManager().getAllCosmetics().size() + ")</gray>: " + sb));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<red>Perintah ini hanya dapat digunakan oleh pemain di dalam game (atau gunakan /cosmetics unlock <pemain> <id>).</red>"));
            return true;
        }

        new CosmeticsMainGUI(plugin, player).open();
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission(Permissions.ADMIN)) return out;
        if (args.length == 1) {
            for (String s : List.of("unlock", "list")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("give"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("unlock") || args[0].equalsIgnoreCase("give"))) {
            String pref = args[2].toLowerCase(Locale.ROOT);
            for (CosmeticItem it : plugin.getCosmeticsManager().getAllCosmetics()) {
                if (it.getId().startsWith(pref)) out.add(it.getId());
            }
        }
        return out;
    }
}
