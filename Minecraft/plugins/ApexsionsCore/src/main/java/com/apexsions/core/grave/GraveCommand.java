package com.apexsions.core.grave;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.util.PlayerResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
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

/**
 * Command handling for /grave, /tombstone, /nisan.
 */
public class GraveCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final GraveManager manager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public GraveCommand(@NotNull ApexsionsCorePlugin plugin, @NotNull GraveManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Hanya pemain dalam game yang dapat menggunakan perintah nisan.");
            return true;
        }

        if (!player.hasPermission(Permissions.GRAVE_USE) && !player.hasPermission(Permissions.GRAVE_ADMIN)) {
            player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk menggunakan sistem nisan.</red>"));
            return true;
        }

        if (!manager.isEnabled()) {
            player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Sistem nisan sedang dinonaktifkan.</red>"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("open")) {
            GraveRecord nearest = manager.findNearest(player, manager.getInteractDistance());
            if (nearest == null) {
                GraveRecord own = manager.getNearestGrave(player);
                if (own != null) {
                    manager.ensureMarker(own);
                    double dist = own.distanceTo(player.getLocation());
                    if (dist >= 0) {
                        int diffY = (int) Math.round(own.getY() - player.getLocation().getY());
                        String yHint;
                        if (diffY <= -3) {
                            yHint = " (" + Math.abs(diffY) + " blok di bawah Anda - Nisan di Y: " + (int) own.getY() + ", posisi Anda: Y: " + player.getLocation().getBlockY() + " • Gali ke bawah!)";
                        } else if (diffY >= 3) {
                            yHint = " (" + diffY + " blok di atas Anda - Nisan di Y: " + (int) own.getY() + ", posisi Anda: Y: " + player.getLocation().getBlockY() + " • Naik ke atas!)";
                        } else {
                            yHint = " (Nisan di Y: " + (int) own.getY() + ")";
                        }
                        player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu berjarak <gold>" + String.format(java.util.Locale.US, "%.1f", dist) + " blok</gold> dari nisan" + yHint + ".</yellow>"));
                        player.sendMessage(mm.deserialize("<gray>Dekati lokasi (radius " + manager.getInteractDistance() + " blok) atau gunakan <gold><click:run_command:'/grave compass'>[Kompas]</click></gold> <dark_gray>·</dark_gray> <gold><click:run_command:'/grave list'>[Detail Nisan]</click></gold>.</gray>"));
                    } else {
                        player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu berada di dunia berbeda dari nisanmu (<white>" + own.getWorldName() + "</white>). Gunakan <gold>/grave list</gold>.</yellow>"));
                    }
                } else {
                    player.sendMessage(mm.deserialize("<gray>Tidak ada nisan aktif milik Anda.</gray>"));
                }
                return true;
            }
            manager.collect(player, nearest, true);
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("list")) {
            sendList(player, player);
            return true;
        }

        if (sub.equals("compass")) {
            manager.pointCompassToGrave(player);
            return true;
        }

        if (sub.equals("admin")) {
            handleAdmin(player, args);
            return true;
        }

        if (!hasAdmin(player)) {
            player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu hanya dapat melihat nisan milikmu sendiri.</red>"));
            return true;
        }

        OfflinePlayer target = PlayerResolver.resolveOffline(args[0]);
        if (target == null || target.getUniqueId() == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[0]) + "</white> tidak ditemukan.</red>"));
            return true;
        }
        sendList(player, target);
        return true;
    }

    private void handleAdmin(Player player, String[] args) {
        if (!hasAdmin(player)) {
            player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Fitur admin nisan hanya untuk staf.</red>"));
            return;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("remove")) {
            OfflinePlayer target = PlayerResolver.resolveOffline(args[2]);
            if (target == null || target.getUniqueId() == null) {
                player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[2]) + "</white> tidak ditemukan.</red>"));
                return;
            }
            if (manager.forceRelease(target.getUniqueId())) {
                player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <green>Nisan milik <white>" + mm.escapeTags(target.getName() != null ? target.getName() : args[2]) + "</white> berhasil dilepas.</green>"));
            } else {
                player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Tidak ada nisan aktif untuk <white>" + mm.escapeTags(args[2]) + "</white>.</red>"));
            }
            return;
        }
        if (args.length >= 2) {
            OfflinePlayer target = PlayerResolver.resolveOffline(args[1]);
            if (target == null || target.getUniqueId() == null) {
                player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white>" + mm.escapeTags(args[1]) + "</white> tidak ditemukan.</red>"));
                return;
            }
            sendList(player, target);
            return;
        }
        player.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/grave admin remove <pemain></white></gray>"));
    }

    private void sendList(Player viewer, OfflinePlayer target) {
        List<GraveRecord> graves = manager.getGraves(target.getUniqueId());
        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString();

        viewer.sendMessage(mm.deserialize("<#f5c542>Nisan</#f5c542> <dark_gray>·</dark_gray> <white>" + mm.escapeTags(name) + "</white>"));

        if (graves.isEmpty()) {
            viewer.sendMessage(mm.deserialize("<gray>Tidak ada nisan aktif.</gray>"));
            return;
        }

        int index = 1;
        for (GraveRecord grave : graves) {
            manager.ensureMarker(grave);
            double dist = grave.distanceTo(viewer.getLocation());
            String distStr = "";
            if (dist >= 0) {
                int diffY = (int) Math.round(grave.getY() - viewer.getLocation().getY());
                String yHint = diffY <= -3 ? " (" + Math.abs(diffY) + "m di bawah)" : (diffY >= 3 ? " (" + diffY + "m di atas)" : "");
                distStr = " <dark_gray>·</dark_gray> <aqua>Jarak: " + String.format(java.util.Locale.US, "%.1f", dist) + "m" + yHint + "</aqua>";
            }
            viewer.sendMessage(mm.deserialize("<gold>#" + index++ + "</gold> <gray>Dunia:</gray> <white>" + grave.getWorldName()
                    + "</white> <dark_gray>·</dark_gray> <gold>X: " + (int) grave.getX() + ", Y: " + (int) grave.getY() + ", Z: " + (int) grave.getZ()
                    + "</gold>" + distStr));
            viewer.sendMessage(mm.deserialize("<gray>Sisa waktu:</gray> <aqua>" + grave.remainingFormatted() + "</aqua>"
                    + (grave.getCause() != null && !grave.getCause().isBlank() ? " <dark_gray>·</dark_gray> <gray>Sebab: <red>" + mm.escapeTags(grave.getCause()) + "</red></gray>" : "")));

            Component btnTake = mm.deserialize("<green>[Ambil]</green>")
                    .clickEvent(ClickEvent.runCommand("/grave open"))
                    .hoverEvent(HoverEvent.showText(mm.deserialize("<green>Klik untuk membuka nisan (radius " + manager.getInteractDistance() + " blok)</green>")));
            Component btnCompass = mm.deserialize("<gold>[Kompas]</gold>")
                    .clickEvent(ClickEvent.runCommand("/grave compass"))
                    .hoverEvent(HoverEvent.showText(mm.deserialize("<yellow>Arahkan kompas ke nisan ini</yellow>")));

            viewer.sendMessage(Component.text(" ").append(btnTake).append(Component.text("  ")).append(btnCompass));
        }
    }

    private boolean hasAdmin(Player player) {
        return player.hasPermission(Permissions.GRAVE_ADMIN)
                || player.hasPermission(Permissions.ADMIN)
                || player.isOp();
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }

        List<String> completions = new ArrayList<>();
        boolean isAdmin = hasAdmin(player);

        if (args.length == 1) {
            completions.add("open");
            completions.add("list");
            completions.add("compass");
            if (isAdmin) {
                completions.add("admin");
                completions.addAll(PlayerResolver.completePlayerNames(player, args[0]));
            }
            return filterPrefix(completions, args[0]);
        }

        if (args.length == 2 && isAdmin && args[0].equalsIgnoreCase("admin")) {
            completions.add("remove");
            completions.addAll(PlayerResolver.completePlayerNames(player, args[1]));
            return filterPrefix(completions, args[1]);
        }

        if (args.length == 3 && isAdmin && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("remove")) {
            return PlayerResolver.completePlayerNames(player, args[2]);
        }

        return Collections.emptyList();
    }

    private List<String> filterPrefix(List<String> list, String prefix) {
        String lower = prefix.toLowerCase();
        List<String> filtered = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(lower)) {
                filtered.add(s);
            }
        }
        return filtered;
    }
}