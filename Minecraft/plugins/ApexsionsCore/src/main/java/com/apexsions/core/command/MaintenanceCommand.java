package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.maintenance.MaintenanceManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MaintenanceCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public MaintenanceCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(Permissions.MAINTENANCE_ADMIN) && !sender.hasPermission(Permissions.ADMIN)) {
            sender.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin untuk mengelola mode pemeliharaan server.</red>"));
            return true;
        }

        MaintenanceManager mm = plugin.getMaintenanceManager();
        if (mm == null) {
            sender.sendMessage(miniMessage.deserialize("<red>Maintenance manager belum terinisialisasi.</red>"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender, mm);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "enable":
            case "on": {
                String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Pemeliharaan berkala";
                mm.enableMaintenance(reason, null, true);
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <green>Mode pemeliharaan diaktifkan. Alasan: <white>" + miniMessage.escapeTags(reason) + "</white></green>"));
                break;
            }
            case "disable":
            case "off": {
                mm.disableMaintenance();
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <green>Mode pemeliharaan dinonaktifkan. Server kembali terbuka.</green>"));
                break;
            }
            case "status": {
                boolean active = mm.isMaintenanceActive();
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <white>Status Server</white>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Status: " + (active ? "<red><bold>Aktif</bold></red>" : "<green><bold>Nonaktif</bold></green>") + "</gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Alasan: <white>" + miniMessage.escapeTags(mm.getReason()) + "</white></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Pesan: <white>" + miniMessage.escapeTags(mm.getMessage()) + "</white></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Bypass Staf: <white>" + (mm.isAllowStaff() ? "Ya" : "Tidak") + "</white></gray>"));
                break;
            }
            case "setmessage": {
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/maintenance setmessage <pesan...></white></gray>"));
                    return true;
                }
                String newMsg = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                mm.enableMaintenance(mm.getReason(), newMsg, mm.isAllowStaff());
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <green>Pesan kick diperbarui: <white>" + miniMessage.escapeTags(newMsg) + "</white></green>"));
                break;
            }
            default:
                sendHelp(sender, mm);
                break;
        }

        return true;
    }

    private void sendHelp(CommandSender sender, MaintenanceManager mm) {
        sender.sendMessage(miniMessage.deserialize("<#f5c542>Pemeliharaan</#f5c542> <dark_gray>·</dark_gray> <white>Panduan Mode Pemeliharaan</white>"));
        sender.sendMessage(miniMessage.deserialize("<gray>Status saat ini: " + (mm.isMaintenanceActive() ? "<red>Aktif</red>" : "<green>Nonaktif</green>") + "</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/maintenance enable [alasan]</gold> <gray>- Aktifkan mode pemeliharaan</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/maintenance disable</gold> <gray>- Matikan mode pemeliharaan</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/maintenance status</gold> <gray>- Lihat rincian status pemeliharaan</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/maintenance setmessage <pesan></gold> <gray>- Ubah pesan kick pemeliharaan</gray>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission(Permissions.MAINTENANCE_ADMIN) && !sender.hasPermission(Permissions.ADMIN)) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> subs = List.of("enable", "disable", "status", "setmessage");
            List<String> completions = new ArrayList<>();
            for (String s : subs) {
                if (s.startsWith(args[0].toLowerCase())) {
                    completions.add(s);
                }
            }
            return completions;
        }
        return List.of();
    }
}
