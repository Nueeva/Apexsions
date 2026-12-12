package com.apexsions.fishing.command;

import com.apexsions.fishing.ApexsionsFishing;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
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
 * Dedicated /fishingarea command (aliases: /fisharea, /areamancing).
 * - Players: /fishingarea teleports straight to the configured Fishing Area.
 * - Admins:
 *     /fishingarea set (or /fishingarea sethere) -> sets coordinate at admin's standing position.
 *     /fishingarea set <x> <y> <z> [world] [yaw] [pitch] -> sets coordinate directly via chat or console.
 *     /fishingarea set <world> <x> <y> <z> [yaw] [pitch] -> alternate world-first syntax.
 *     /fishingarea info -> displays active Fishing Area coordinates.
 *     /fishingarea unset -> clears/disables the Fishing Area teleport point.
 */
public class FishingAreaCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingAreaCommand(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sendUsage(sender);
                return true;
            }
            if (!player.hasPermission("apexsions.fishing.area")) {
                sendNoPermission(player);
                return true;
            }
            plugin.teleportToFishingArea(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "set", "setloc", "setpos" -> handleSet(sender, args);
            case "sethere", "here", "disini" -> handleSetHere(sender);
            case "info", "lokasi", "status" -> handleInfo(sender);
            case "unset", "clear", "delete", "hapus" -> handleUnset(sender);
            case "help", "bantuan" -> sendUsage(sender);
            default -> {
                if (sender.hasPermission("apexsions.fishing.admin")) {
                    sendUsage(sender);
                } else if (sender instanceof Player player) {
                    if (!player.hasPermission("apexsions.fishing.area")) {
                        sendNoPermission(player);
                        return true;
                    }
                    plugin.teleportToFishingArea(player);
                } else {
                    sendUsage(sender);
                }
            }
        }
        return true;
    }

    private void handleSetHere(@NotNull CommandSender sender) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.prefixedMessage("<red>Dari konsol gunakan: <white>/fishingarea set <x> <y> <z> <world> [yaw] [pitch]</white>.</red>"));
            return;
        }
        Location loc = player.getLocation();
        if (loc.getWorld() == null) {
            player.sendMessage(plugin.prefixedMessage("<red>Dunia saat ini tidak valid.</red>"));
            return;
        }
        plugin.setFishingAreaLocation(loc);
        playSuccessSound(player, loc);
        sendSetConfirmation(player, loc);
    }

    private void handleSet(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }

        // /fishingarea set -> use standing location for in-game admin
        if (args.length == 1) {
            handleSetHere(sender);
            return;
        }

        // Allow optional world-first order: /fishingarea set <world> <x> <y> <z> [yaw] [pitch]
        boolean worldFirst = false;
        World worldFromArg1 = null;
        if (args.length >= 5 && !looksLikeCoord(args[1])) {
            worldFromArg1 = Bukkit.getWorld(args[1]);
            if (worldFromArg1 != null) {
                worldFirst = true;
            }
        }

        int coordOffset = worldFirst ? 2 : 1;
        if (args.length < coordOffset + 3) {
            sender.sendMessage(plugin.prefixedMessage(
                    "<red>Penggunaan: <white>/fishingarea set</white> (posisi berdiri) atau <white>/fishingarea set <x> <y> <z> [world] [yaw] [pitch]</white>.</red>"
            ));
            return;
        }

        Player playerSender = sender instanceof Player p ? p : null;
        Location baseLoc = playerSender != null ? playerSender.getLocation() : null;

        Double x = parseCoord(args[coordOffset], baseLoc != null ? baseLoc.getX() : null);
        Double y = parseCoord(args[coordOffset + 1], baseLoc != null ? baseLoc.getY() : null);
        Double z = parseCoord(args[coordOffset + 2], baseLoc != null ? baseLoc.getZ() : null);
        if (x == null || y == null || z == null) {
            sender.sendMessage(plugin.prefixedMessage("<red>Koordinat X, Y, Z harus berupa angka valid (atau gunakan <white>~</white> saat di dalam game).</red>"));
            return;
        }

        World targetWorld;
        int rotOffset;
        if (worldFirst) {
            targetWorld = worldFromArg1;
            rotOffset = coordOffset + 3;
        } else if (args.length >= coordOffset + 4 && !looksLikeNumber(args[coordOffset + 3])) {
            String worldName = args[coordOffset + 3];
            targetWorld = Bukkit.getWorld(worldName);
            if (targetWorld == null) {
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<red>Dunia '<world>' tidak ditemukan atau belum dimuat.</red>",
                        Placeholder.unparsed("world", worldName)
                ));
                return;
            }
            rotOffset = coordOffset + 4;
        } else {
            if (baseLoc != null && baseLoc.getWorld() != null) {
                targetWorld = baseLoc.getWorld();
            } else {
                targetWorld = Bukkit.getWorld("world");
            }
            if (targetWorld == null) {
                sender.sendMessage(plugin.prefixedMessage("<red>Sebutkan nama dunia yang valid. Contoh: <white>/fishingarea set 541 106 469 world</white>.</red>"));
                return;
            }
            rotOffset = coordOffset + 3;
        }

        float yaw = baseLoc != null ? baseLoc.getYaw() : 0f;
        float pitch = baseLoc != null ? baseLoc.getPitch() : 0f;
        if (args.length > rotOffset) {
            Float parsedYaw = parseFloat(args[rotOffset]);
            if (parsedYaw == null) {
                sender.sendMessage(plugin.prefixedMessage("<red>Nilai yaw harus berupa angka yang valid.</red>"));
                return;
            }
            yaw = parsedYaw;
        }
        if (args.length > rotOffset + 1) {
            Float parsedPitch = parseFloat(args[rotOffset + 1]);
            if (parsedPitch == null) {
                sender.sendMessage(plugin.prefixedMessage("<red>Nilai pitch harus berupa angka yang valid.</red>"));
                return;
            }
            pitch = parsedPitch;
        }

        Location targetLoc = new Location(targetWorld, x, y, z, yaw, pitch);
        plugin.setFishingAreaLocation(targetLoc);
        if (playerSender != null) {
            playSuccessSound(playerSender, playerSender.getLocation());
        }
        sendSetConfirmation(sender, targetLoc);
    }

    private void playSuccessSound(@NotNull Player player, @NotNull Location loc) {
        if (Bukkit.getServer() == null) {
            return;
        }
        try {
            player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 0.85f, 1.3f);
        } catch (Throwable ignored) {}
    }

    private void handleInfo(@NotNull CommandSender sender) {
        Location loc = plugin.getFishingAreaLocation();
        if (loc == null || loc.getWorld() == null) {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Lokasi Fishing Area belum diatur.</yellow>"));
            if (sender.hasPermission("apexsions.fishing.admin")) {
                sender.sendMessage(plugin.prefixedMessage("<gray>Atur dengan <white>/fishingarea set</white> (di tempat berdiri) atau <white>/fishingarea set <x> <y> <z> [world]</white>.</gray>"));
            }
            return;
        }
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<#38bdf8><bold>Lokasi Fishing Area</bold></#38bdf8> "
                        + "<#64748b>·</#64748b> <gray>Dunia:</gray> <yellow><world></yellow> "
                        + "<#64748b>·</#64748b> <white>X: " + formatCoord(loc.getX())
                        + ", Y: " + formatCoord(loc.getY())
                        + ", Z: " + formatCoord(loc.getZ()) + "</white>",
                Placeholder.unparsed("world", loc.getWorld().getName())
        ));
    }

    private void handleUnset(@NotNull CommandSender sender) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        plugin.clearFishingAreaLocation();
        sender.sendMessage(plugin.prefixedMessage("<green>Lokasi teleport <yellow>/fishingarea</yellow> berhasil dihapus.</green>"));
    }

    private void sendSetConfirmation(@NotNull CommandSender sender, @NotNull Location loc) {
        String worldName = loc.getWorld() != null ? loc.getWorld().getName() : "world";
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Lokasi <yellow>/fishingarea</yellow> berhasil disimpan di "
                        + "<aqua><world></aqua> (<white>" + formatCoord(loc.getX()) + ", "
                        + formatCoord(loc.getY()) + ", " + formatCoord(loc.getZ()) + "</white>).</green>",
                Placeholder.unparsed("world", worldName)
        ));
    }

    private void sendUsage(@NotNull CommandSender sender) {
        StringBuilder sb = new StringBuilder();
        sb.append(plugin.getMessagePrefix()).append("<#38bdf8><bold>Perintah Fishing Area</bold></#38bdf8><newline>")
                .append("<yellow>/fishingarea</yellow> <gray>- Teleport langsung ke area memancing</gray><newline>")
                .append("<yellow>/fishingarea info</yellow> <gray>- Lihat koordinat area memancing aktif</gray>");
        if (sender.hasPermission("apexsions.fishing.admin")) {
            sb.append("<newline><yellow>/fishingarea set</yellow> <gray>- Atur koordinat di tempat Anda berdiri</gray>")
                    .append("<newline><yellow>/fishingarea set <x> <y> <z> [world] [yaw] [pitch]</yellow> <gray>- Atur koordinat langsung via chat</gray>")
                    .append("<newline><yellow>/fishingarea unset</yellow> <gray>- Hapus lokasi teleport area memancing</gray>");
        }
        sender.sendMessage(mm.deserialize(sb.toString()));
    }

    private void sendNoPermission(@NotNull CommandSender sender) {
        sender.sendMessage(plugin.configMessage("no-permission", "<red>Anda tidak memiliki izin untuk menjalankan perintah ini.</red>"));
    }

    private static boolean looksLikeCoord(@NotNull String raw) {
        if (raw.startsWith("~")) return true;
        return looksLikeNumber(raw);
    }

    private static boolean looksLikeNumber(@NotNull String raw) {
        try {
            double v = Double.parseDouble(raw);
            return Double.isFinite(v);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static @Nullable Double parseCoord(@NotNull String raw, @Nullable Double relativeBase) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("~")) {
            if (relativeBase == null) return null;
            if (trimmed.length() == 1) return relativeBase;
            try {
                double delta = Double.parseDouble(trimmed.substring(1));
                return Double.isFinite(delta) ? relativeBase + delta : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        try {
            double v = Double.parseDouble(trimmed);
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static @Nullable Float parseFloat(@NotNull String raw) {
        try {
            float v = Float.parseFloat(raw.trim());
            return Float.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatCoord(double val) {
        return String.format(Locale.US, "%.2f", val);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        boolean isAdmin = sender.hasPermission("apexsions.fishing.admin");
        if (args.length == 1) {
            List<String> opts = new ArrayList<>();
            opts.add("info");
            if (isAdmin) {
                opts.add("set");
                opts.add("sethere");
                opts.add("unset");
                opts.add("help");
            }
            String pfx = args[0].toLowerCase(Locale.ROOT);
            return opts.stream().filter(s -> s.startsWith(pfx)).toList();
        }
        if (isAdmin && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("setloc") || args[0].equalsIgnoreCase("setpos"))) {
            Player p = sender instanceof Player pl ? pl : null;
            if (args.length == 2) {
                return p != null ? List.of(String.valueOf(p.getLocation().getBlockX()), "~") : List.of("0");
            }
            if (args.length == 3) {
                return p != null ? List.of(String.valueOf(p.getLocation().getBlockY()), "~") : List.of("64");
            }
            if (args.length == 4) {
                return p != null ? List.of(String.valueOf(p.getLocation().getBlockZ()), "~") : List.of("0");
            }
            if (args.length == 5) {
                String pfx = args[4].toLowerCase(Locale.ROOT);
                return Bukkit.getWorlds().stream()
                        .map(World::getName)
                        .filter(w -> w.toLowerCase(Locale.ROOT).startsWith(pfx))
                        .toList();
            }
        }
        return List.of();
    }
}
