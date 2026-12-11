package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.pose.PlayerPoseType;
import com.apexsions.core.pose.PoseManager;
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
import java.util.Collections;
import java.util.List;

public class PoseCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final PoseManager poseManager;
    private final MiniMessage mm;

    public PoseCommand(ApexsionsCorePlugin plugin, PoseManager poseManager) {
        this.plugin = plugin;
        this.poseManager = poseManager;
        this.mm = MiniMessage.miniMessage();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <white>Daftar Pose & Emote</white>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/sit</gold> - Duduk di lantai atau klik kanan tangga/slab</gray>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/lay</gold> - Tiduran atau rebahan di lantai</gray>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/crawl</gold> - Merangkak menembus celah 1 blok</gray>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/pose bellyflop</gold> - Tengkurap di tanah</gray>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/pose spin</gold> - Berputar di tempat</gray>"));
            sender.sendMessage(mm.deserialize("<gray>· <gold>/pose stand</gold> - Berdiri dan batalkan pose</gray>"));
            return true;
        }

        String sub = args[0].toLowerCase();
        Player targetPlayer = null;

        if (args.length >= 2) {
            if (!sender.hasPermission(Permissions.POSE_ADMIN)) {
                sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk mengubah pose pemain lain.</red>"));
                return true;
            }
            targetPlayer = Bukkit.getPlayer(args[1]);
            if (targetPlayer == null || !targetPlayer.isOnline()) {
                sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[1]) + "</white> tidak ditemukan atau sedang offline.</red>"));
                return true;
            }
        } else if (sender instanceof Player p) {
            targetPlayer = p;
        } else {
            sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Konsol harus menyertakan target pemain: /pose <subcommand> <pemain></red>"));
            return true;
        }

        switch (sub) {
            case "sit" -> {
                if (sender == targetPlayer && !sender.hasPermission(Permissions.POSE_SIT)) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk duduk.</red>"));
                    return true;
                }
                poseManager.sit(targetPlayer, null, false);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Mendudukkan <white>" + mm.escapeTags(targetPlayer.getName()) + "</white>.</green>"));
                }
            }
            case "lay", "lie" -> {
                if (sender == targetPlayer && !sender.hasPermission(Permissions.POSE_LAY)) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk tiduran.</red>"));
                    return true;
                }
                poseManager.lay(targetPlayer);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Menidurkan <white>" + mm.escapeTags(targetPlayer.getName()) + "</white>.</green>"));
                }
            }
            case "crawl" -> {
                if (sender == targetPlayer && !sender.hasPermission(Permissions.POSE_CRAWL)) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk merangkak.</red>"));
                    return true;
                }
                poseManager.crawl(targetPlayer);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Mengubah pose <white>" + mm.escapeTags(targetPlayer.getName()) + "</white> menjadi merangkak.</green>"));
                }
            }
            case "bellyflop", "flop" -> {
                if (sender == targetPlayer && !sender.hasPermission(Permissions.POSE_BELLYFLOP)) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk pose tengkurap.</red>"));
                    return true;
                }
                poseManager.bellyflop(targetPlayer);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Mengubah pose <white>" + mm.escapeTags(targetPlayer.getName()) + "</white> menjadi tengkurap.</green>"));
                }
            }
            case "spin", "rotate" -> {
                if (sender == targetPlayer && !sender.hasPermission(Permissions.POSE_SPIN)) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk pose berputar.</red>"));
                    return true;
                }
                poseManager.spin(targetPlayer);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Membuat <white>" + mm.escapeTags(targetPlayer.getName()) + "</white> berputar.</green>"));
                }
            }
            case "stand", "clear", "cancel" -> {
                poseManager.standUp(targetPlayer, true);
                if (sender != targetPlayer) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <green>Memberdirikan <white>" + mm.escapeTags(targetPlayer.getName()) + "</white>.</green>"));
                }
            }
            default -> sender.sendMessage(mm.deserialize("<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> <red>Subperintah tidak valid. Pilihan: sit, lay, crawl, bellyflop, spin, stand.</red>"));
        }

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> subs = List.of("sit", "lay", "crawl", "bellyflop", "spin", "stand");
            List<String> list = new ArrayList<>();
            for (String s : subs) {
                if (s.startsWith(args[0].toLowerCase())) {
                    list.add(s);
                }
            }
            return list;
        } else if (args.length == 2 && sender.hasPermission(Permissions.POSE_ADMIN)) {
            List<String> list = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    list.add(p.getName());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
