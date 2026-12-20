package com.apexsions.chat.command;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.model.Report;
import com.apexsions.chat.util.PlayerResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ReportCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, Long> reportCooldowns = new ConcurrentHashMap<>();

    public ReportCommand(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain di dalam game.</red>"));
            return true;
        }

        if (args.length < 2) {
            player.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/report <pemain> <alasan></yellow></red>"));
            return true;
        }

        String targetName = args[0];
        if (targetName.equalsIgnoreCase(player.getName())) {
            player.sendMessage(miniMessage.deserialize("<red>Kamu tidak dapat melaporkan dirimu sendiri.</red>"));
            return true;
        }

        Player target = PlayerResolver.resolveOnline(targetName);
        UUID targetUuid;
        String finalTargetName;

        if (target != null) {
            targetUuid = target.getUniqueId();
            finalTargetName = target.getName();
        } else {
            OfflinePlayer offline = PlayerResolver.resolveOffline(targetName, false);
            if (offline != null && (offline.hasPlayedBefore() || offline.isOnline())) {
                targetUuid = offline.getUniqueId();
                finalTargetName = offline.getName() != null ? offline.getName() : targetName;
            } else {
                player.sendMessage(miniMessage.deserialize(
                        "<red>Pemain '<target>' tidak ditemukan.</red>",
                        Placeholder.unparsed("target", targetName)
                ));
                return true;
            }
        }

        int cdSec = plugin.getConfigManager().getReportsConfig().getInt("reports.cooldown-seconds", 60);
        long last = reportCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if ((System.currentTimeMillis() - last) < (cdSec * 1000L)) {
            long remaining = Math.max(1, (cdSec * 1000L - (System.currentTimeMillis() - last)) / 1000);
            player.sendMessage(miniMessage.deserialize("<red>Tunggu " + remaining + " detik sebelum mengirim laporan lagi.</red>"));
            return true;
        }

        StringBuilder reasonBuilder = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            reasonBuilder.append(args[i]).append(" ");
        }
        String reason = reasonBuilder.toString().trim();

        Report report = new Report(
                player.getUniqueId(),
                player.getName(),
                targetUuid,
                finalTargetName,
                reason,
                player.getWorld().getName()
        );

        plugin.getReportRepository().createReportAsync(report).thenAccept(reportId -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (reportId > 0) {
                    reportCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                    player.sendMessage(miniMessage.deserialize(
                            "<green>Laporan terhadap <yellow><target></yellow> (#<id>) telah dikirim ke staf.</green>",
                            Placeholder.unparsed("target", finalTargetName),
                            Placeholder.unparsed("id", String.valueOf(reportId))
                    ));
                    notifyStaff(report);
                } else {
                    player.sendMessage(miniMessage.deserialize("<red>Gagal menyimpan laporan. Silakan hubungi staf.</red>"));
                }
            });
        });

        return true;
    }

    private void notifyStaff(Report report) {
        String staffPerm = plugin.getConfigManager().getReportsConfig().getString("reports.staff-permission", "apexsionschat.staff.reports");
        Component staffAlert = miniMessage.deserialize(
                "<dark_gray>[<red>Laporan #<id></red>]</dark_gray> <yellow><reporter></yellow> <gray>melaporkan</gray> <red><reported></red><gray>:</gray> <white><reason></white> <yellow>[Buka]</yellow>",
                Placeholder.unparsed("id", String.valueOf(report.getReportId())),
                Placeholder.unparsed("reporter", report.getReporterName()),
                Placeholder.unparsed("reported", report.getReportedName()),
                Placeholder.unparsed("reason", report.getReason())
        ).clickEvent(ClickEvent.runCommand("/reports")).hoverEvent(HoverEvent.showText(miniMessage.deserialize("<gray>Klik untuk membuka daftar laporan</gray>")));

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission(staffPerm)) {
                p.sendMessage(staffAlert);
                try {
                    if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                        com.apexsions.core.api.ApexsionsCoreProvider.get().sendToast(
                                p, "GOAL",
                                new org.bukkit.inventory.ItemStack(org.bukkit.Material.REDSTONE_BLOCK),
                                "<#ef4444><bold>Laporan Baru #" + report.getReportId() + "</bold></#ef4444>",
                                "<white>" + report.getReportedName() + "</white> <gray>(" + report.getReason() + ")</gray>"
                        );
                    }
                } catch (Throwable ignored) {}
                if (plugin.getConfigManager().getMainConfig().getBoolean("sounds.report-alert.enabled", true)) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
                }
            }
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> completions = PlayerResolver.completePlayerNames(sender, args[0]);
            completions.remove(sender.getName());
            completions.remove(PlayerResolver.stripBedrockPrefix(sender.getName()));
            return completions;
        }
        if (args.length == 2) {
            List<String> reasons = plugin.getConfigManager().getReportsConfig().getStringList("reports.standard-reasons");
            List<String> list = new ArrayList<>();
            for (String r : reasons) {
                if (r.toLowerCase().startsWith(args[1].toLowerCase())) {
                    list.add(r);
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
