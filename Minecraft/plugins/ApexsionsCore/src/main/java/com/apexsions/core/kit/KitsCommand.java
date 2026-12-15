package com.apexsions.core.kit;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Universal command handler for /kits and /kit.
 */
public class KitsCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public KitsCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // Direct admin dashboard command (/kitadmin or /kitsadmin)
        if (label.equalsIgnoreCase("kitadmin") || label.equalsIgnoreCase("kitsadmin")) {
            if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
                sender.sendMessage(mm.deserialize("<red>Kamu tidak memiliki izin untuk membuka Admin Kits GUI!</red>"));
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                return true;
            }
            new KitAdminListGUI(plugin, player).open();
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                return true;
            }
            new KitUserGUI(plugin, player).open();
            return true;
        }

        String sub = args[0].toLowerCase();

        // 1. Admin Dashboard Subcommand (/kits admin)
        if (sub.equals("admin")) {
            if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
                sender.sendMessage(mm.deserialize("<red>Kamu tidak memiliki izin untuk membuka Admin Kits GUI!</red>"));
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                return true;
            }
            new KitAdminListGUI(plugin, player).open();
            return true;
        }

        // 2. Preview
        if (sub.equals("preview")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                return true;
            }
            if (args.length < 2) {
                player.sendMessage(mm.deserialize("<red>Format: /kits preview <kitId></red>"));
                return true;
            }
            Kit kit = plugin.getKitManager().getKit(args[1]);
            if (kit == null) {
                player.sendMessage(mm.deserialize("<red>Kit '" + args[1] + "' tidak ditemukan!</red>"));
                return true;
            }
            new KitPreviewGUI(plugin, player, kit).open();
            return true;
        }

        // 3. Claim
        if (sub.equals("claim")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                return true;
            }
            if (args.length < 2) {
                player.sendMessage(mm.deserialize("<red>Format: /kits claim <kitId></red>"));
                return true;
            }
            Kit kit = plugin.getKitManager().getKit(args[1]);
            if (kit == null) {
                player.sendMessage(mm.deserialize("<red>Kit '" + args[1] + "' tidak ditemukan!</red>"));
                return true;
            }
            if (!plugin.getKitManager().claimKit(player, kit)) {
                long cd = plugin.getKitManager().getRemainingCooldownSeconds(player, kit);
                if (cd > 0) {
                    player.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Kit ini sedang cooldown. Tunggu <white>" + plugin.getKitManager().formatRemainingCooldown(cd) + "</white>.</red>"));
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Rank kamu belum memenuhi syarat kit ini (<white>" + kit.getRequiredRank().toUpperCase() + "</white>).</red>"));
                }
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
            return true;
        }

        // 4. Admin subcommands
        if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
            sender.sendMessage(mm.deserialize("<red>Kamu tidak memiliki izin untuk menggunakan perintah admin ini!</red>"));
            return true;
        }

        switch (sub) {
            case "create" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                    return true;
                }
                String id = args.length > 1 ? args[1].toLowerCase() : "kit_" + (System.currentTimeMillis() % 10000);
                new KitAdminCreatorGUI(plugin, player, null).open();
            }
            case "edit" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(mm.deserialize("<red>Command ini hanya dapat dijalankan oleh pemain!</red>"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<red>Format: /kits edit <kitId></red>"));
                    return true;
                }
                Kit kit = plugin.getKitManager().getKit(args[1]);
                if (kit == null) {
                    player.sendMessage(mm.deserialize("<red>Kit '" + args[1] + "' tidak ditemukan!</red>"));
                    return true;
                }
                new KitAdminCreatorGUI(plugin, player, kit).open();
            }
            case "delete" -> {
                if (args.length < 2) {
                    sender.sendMessage(mm.deserialize("<red>Format: /kits delete <kitId></red>"));
                    return true;
                }
                if (plugin.getKitManager().deleteKit(args[1])) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <green>Kit <white>" + mm.escapeTags(args[1]) + "</white> berhasil dihapus.</green>"));
                } else {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Kit <white>" + mm.escapeTags(args[1]) + "</white> tidak ditemukan.</red>"));
                }
            }
            case "give" -> {
                if (args.length < 3) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <gray>Format: <white>/kits give <pemain> <kitId></white></gray>"));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[1]) + "</white> tidak sedang online.</red>"));
                    return true;
                }
                Kit kit = plugin.getKitManager().getKit(args[2]);
                if (kit == null) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Kit <white>" + mm.escapeTags(args[2]) + "</white> tidak ditemukan.</red>"));
                    return true;
                }
                // Force claim ignoring cooldown and rank
                plugin.getKitManager().giveKitDirect(target, kit);

                target.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <green>Kamu menerima kit <gold>" + kit.getDisplayName() + "</gold> dari admin.</green>"));
                sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <green>Memberikan kit <white>" + mm.escapeTags(kit.getId()) + "</white> ke <white>" + mm.escapeTags(target.getName()) + "</white>.</green>"));
            }
            case "resetcooldown" -> {
                if (args.length < 3) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <gray>Format: <white>/kits resetcooldown <pemain> <kitId></white></gray>"));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[1]) + "</white> tidak sedang online.</red>"));
                    return true;
                }
                plugin.getKitManager().resetCooldown(target.getUniqueId(), args[2]);
                sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <green>Cooldown kit <white>" + mm.escapeTags(args[2]) + "</white> untuk <white>" + mm.escapeTags(target.getName()) + "</white> direset.</green>"));
            }
            case "list" -> {
                sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <white>Daftar Kit</white>"));
                for (Kit k : plugin.getKitManager().getAllKits()) {
                    sender.sendMessage(mm.deserialize("<dark_gray>·</dark_gray> <yellow>" + k.getId() + "</yellow> <gray>(Rank: <gold>" + k.getRequiredRank().toUpperCase() + "</gold>, Cooldown: " + (k.getCooldownSeconds() / 3600) + "j)</gray>"));
                }
            }
            case "reload" -> {
                plugin.getKitManager().loadKits();
                sender.sendMessage(mm.deserialize("<#f5c542>Kit</#f5c542> <dark_gray>·</dark_gray> <green>Konfigurasi kits.yml berhasil dimuat ulang.</green>"));
            }
            default -> {
                sender.sendMessage(mm.deserialize("<yellow>Command Kits: /kits [admin/preview/claim/create/edit/delete/give/resetcooldown/list/reload]</yellow>"));
            }
        }

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            list.add("preview");
            list.add("claim");
            if (sender.hasPermission(Permissions.ADMIN) || sender.isOp()) {
                list.add("admin");
                list.add("create");
                list.add("edit");
                list.add("delete");
                list.add("give");
                list.add("resetcooldown");
                list.add("list");
                list.add("reload");
            }
            return filter(list, args[0]);
        }

        boolean isAdmin = sender.hasPermission(Permissions.ADMIN);
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("preview") || sub.equals("claim") || (isAdmin && (sub.equals("edit") || sub.equals("delete")))) {
                for (Kit k : plugin.getKitManager().getAllKits()) {
                    list.add(k.getId());
                }
            } else if (isAdmin && (sub.equals("give") || sub.equals("resetcooldown"))) {
                Player viewer = sender instanceof Player p ? p : null;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (viewer == null || viewer.canSee(p)) {
                        list.add(p.getName());
                    }
                }
            }
            return filter(list, args[1]);
        }

        if (args.length == 3 && isAdmin) {
            String sub = args[0].toLowerCase();
            if (sub.equals("give") || sub.equals("resetcooldown")) {
                for (Kit k : plugin.getKitManager().getAllKits()) {
                    list.add(k.getId());
                }
            }
            return filter(list, args[2]);
        }

        return list;
    }

    private List<String> filter(List<String> list, String prefix) {
        String p = prefix.toLowerCase();
        List<String> out = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(p)) {
                out.add(s);
            }
        }
        return out;
    }
}
