package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.region.Region;
import com.apexsions.core.sions.SionsKeyTier;
import com.apexsions.core.sions.SionsTemporalService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SionsCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final SionsTemporalService service;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public SionsCommand(ApexsionsCorePlugin plugin, SionsTemporalService service) {
        this.plugin = plugin;
        this.service = service;
    }

    private SionsTemporalService getTemporalService() {
        if (this.service != null) {
            return this.service;
        }
        return plugin.getSionsTemporalService();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk perintah ini.</red>"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        SionsTemporalService s = getTemporalService();
        if (s == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Sistem rekonstruksi temporal Sions sedang tidak aktif.</red>"));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "status" -> {
                int count = s.getModifiedBlockCount();
                long remainingSec = s.getRemainingSeconds();
                long remMin = remainingSec / 60;
                long remSec = remainingSec % 60;

                sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <white>Status Rekonstruksi Temporal</white>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Sistem Temporal: <green>" + (s.isEnabled() ? "Aktif" : "Nonaktif") + "</green></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Interval Reset: <gold>" + s.getIntervalMinutes() + " Menit</gold></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Blok Terubah: <yellow>" + count + "</yellow> blok</gray>"));

                if (s.hasBaseline()) {
                    sender.sendMessage(miniMessage.deserialize("<gray>Baseline Snapshot: <green>Tersimpan (<gold>" + s.getBaselineBlockCount() + "</gold> blok)</green></gray>"));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<gray>Baseline Snapshot: <red>Belum ada</red> <dark_gray>(Gunakan /sions set)</dark_gray></gray>"));
                }

                sender.sendMessage(miniMessage.deserialize("<gray>Peti Terkunci: <green>" + (s.isContainerLockEnabled() ? "Aktif (Butuh Sions Key)" : "Nonaktif") + "</green></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Sisa Waktu Reset: <aqua>" + remMin + "m " + remSec + "d</aqua></gray>"));

                if (sender instanceof Player p) {
                    boolean isBypass = s.isBypassing(p);
                    sender.sendMessage(miniMessage.deserialize("<gray>Mode Bypass: " + (isBypass ? "<green>Aktif (Edit Permanen)</green>" : "<yellow>Nonaktif (Tercatat)</yellow>") + "</gray>"));
                }
            }
            case "set", "snapshot" -> {
                int defaultMinY = plugin.getConfig().getInt("sions-temporal.scan.default-min-y", 50);
                int defaultMaxY = plugin.getConfig().getInt("sions-temporal.scan.default-max-y", 200);

                int minY = defaultMinY;
                int maxY = defaultMaxY;

                if (args.length >= 3) {
                    try {
                        minY = Integer.parseInt(args[1]);
                        maxY = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(miniMessage.deserialize("<red>Nilai ketinggian minY dan maxY harus berupa angka integer!</red>"));
                        return true;
                    }
                }

                if (minY > maxY) {
                    int temp = minY;
                    minY = maxY;
                    maxY = temp;
                }

                final int fMinY = minY;
                final int fMaxY = maxY;

                sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <gray>Memindai baseline Sions (Y: <gold>" + fMinY + "</gold> s/d <gold>" + fMaxY + "</gold>)...</gray>"));

                s.saveBaseline(fMinY, fMaxY, savedCount -> {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil menyimpan <gold>" + savedCount + "</gold> blok sebagai baseline permanen Sions.</green>"));
                    if (sender instanceof Player p) {
                        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.2f);
                    }
                });
            }
            case "restore" -> {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <gray>Menjalankan rekonstruksi manual Sions...</gray>"));
                int restored = s.restoreAll(true);
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil memulihkan <gold>" + restored + "</gold> blok ke wujud awal.</green>"));
            }
            case "setkey" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
                    return true;
                }
                SionsKeyTier tier = SionsKeyTier.COMMON;
                if (args.length >= 2) {
                    tier = SionsKeyTier.fromString(args[1]);
                }
                boolean success = s.setKeyItemFromHand(player, tier);
                if (success) {
                    player.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Item di tangan utama ditetapkan sebagai kunci tier <gold>" + tier.getDisplayName() + "</gold>.</green>"));
                    player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0f, 1.5f);
                } else {
                    player.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Pegang item yang ingin dijadikan kunci di tangan utamamu.</red>"));
                }
            }
            case "givekey" -> {
                Player target = (sender instanceof Player p) ? p : null;
                SionsKeyTier tier = SionsKeyTier.COMMON;
                int amount = 1;

                if (args.length >= 2) {
                    Player candidate = Bukkit.getPlayer(args[1]);
                    if (candidate != null) {
                        target = candidate;
                    } else {
                        // Could be tier or amount
                        try {
                            amount = Integer.parseInt(args[1]);
                        } catch (NumberFormatException e) {
                            tier = SionsKeyTier.fromString(args[1]);
                        }
                    }
                }

                if (args.length >= 3) {
                    try {
                        amount = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        tier = SionsKeyTier.fromString(args[2]);
                    }
                }

                if (args.length >= 4) {
                    try {
                        amount = Integer.parseInt(args[3]);
                    } catch (NumberFormatException ignored) {}
                }

                if (target == null) {
                    sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: /sions givekey <player> [common|elite|boss] [amount]</red>"));
                    return true;
                }

                ItemStack keyItem = s.createKeyItem(tier, amount);
                target.getInventory().addItem(keyItem);
                target.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Kamu menerima <gold>" + amount + "x</gold> " + tier.getDefaultFormattedName() + "<green>.</green>"));
                target.playSound(target.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);

                if (!target.equals(sender)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Memberikan <gold>" + amount + "x</gold> " + tier.getDefaultFormattedName() + " <green>kepada <aqua>" + target.getName() + "</aqua>.</green>"));
                }
            }
            case "bypass" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
                    return true;
                }
                boolean nowBypassing = s.toggleBypass(player);
                if (nowBypassing) {
                    player.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <green>Mode bypass aktif. Perubahan blok di Sions bersifat permanen.</green>"));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
                } else {
                    player.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <yellow>Mode bypass nonaktif. Perubahan blok akan direset setiap siklus.</yellow>"));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
                    return true;
                }
                Optional<Region> sionsOpt = plugin.getRegionManager().getRegion("SIONS");
                if (sionsOpt.isPresent()) {
                    Optional<Location> spawnOpt = sionsOpt.get().getBukkitSpawnLocation();
                    if (spawnOpt.isPresent()) {
                        player.teleport(spawnOpt.get());
                        player.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <light_purple>Dipindahkan ke wilayah Sions.</light_purple>"));
                        player.playSound(player.getLocation(), Sound.ITEM_CHORUS_FRUIT_TELEPORT, 1.0f, 1.0f);
                        return true;
                    }
                }
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <red>Lokasi spawn Sions belum tersedia.</red>"));
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<#f5c542>Sions</#f5c542> <dark_gray>·</dark_gray> <white>Bantuan Perintah Admin</white>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions set [minY] [maxY]</gold> <gray>- Simpan kondisi blok sebagai baseline</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions status</gold> <gray>- Cek jumlah blok terubah, baseline, dan timer reset</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions restore</gold> <gray>- Jalankan rekonstruksi manual</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions setkey [common|elite|boss]</gold> <gray>- Tetapkan item di tangan sebagai template kunci</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions givekey [pemain] [common|elite|boss] [qty]</gold> <gray>- Berikan kunci Sions</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions bypass</gold> <gray>- Aktifkan atau matikan mode edit permanen</gray>"));
        sender.sendMessage(miniMessage.deserialize("<gold>/sions tp</gold> <gray>- Teleport ke pusat Sions</gray>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) return List.of();
        if (args.length == 1) {
            List<String> subs = List.of("status", "restore", "set", "snapshot", "setkey", "givekey", "bypass", "tp");
            List<String> matches = new ArrayList<>();
            for (String s : subs) {
                if (s.startsWith(args[0].toLowerCase())) {
                    matches.add(s);
                }
            }
            return matches;
        } else if (args.length == 2 && args[0].equalsIgnoreCase("setkey")) {
            return List.of("common", "elite", "boss");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("givekey")) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    players.add(p.getName());
                }
            }
            return players;
        } else if (args.length == 3 && args[0].equalsIgnoreCase("givekey")) {
            return List.of("common", "elite", "boss");
        } else if (args.length == 4 && args[0].equalsIgnoreCase("givekey")) {
            return List.of("1", "4", "16", "64");
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("snapshot"))) {
            return List.of("50", "40", "0", "-64");
        } else if (args.length == 3 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("snapshot"))) {
            return List.of("200", "256", "320");
        }
        return List.of();
    }
}
