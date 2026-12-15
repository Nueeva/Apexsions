package com.apexsions.core.claim;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.claim.gui.ClaimGUI;
import com.apexsions.core.util.PlayerResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Enhanced command handler for /claim, /unclaim, /trust, /untrust, and tax/role/flag subcommands.
 */
public class ClaimCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private ClaimManager claimManager;
    private ClaimGUI claimGUI;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ClaimCommand(ApexsionsCorePlugin plugin, ClaimManager claimManager, ClaimGUI claimGUI) {
        this.plugin = plugin;
        this.claimManager = claimManager != null ? claimManager : (plugin != null ? plugin.getClaimManager() : null);
        this.claimGUI = claimGUI != null ? claimGUI : (plugin != null ? plugin.getClaimGUI() : null);
    }

    private ClaimManager getClaimManager() {
        if (this.claimManager != null) return this.claimManager;
        if (plugin != null) this.claimManager = plugin.getClaimManager();
        return this.claimManager;
    }

    private ClaimGUI getClaimGUI() {
        if (this.claimGUI != null) return this.claimGUI;
        if (plugin != null) this.claimGUI = plugin.getClaimGUI();
        return this.claimGUI;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (this.claimManager == null && plugin != null) this.claimManager = plugin.getClaimManager();
        if (this.claimGUI == null && plugin != null) this.claimGUI = plugin.getClaimGUI();

        String cmdName = command.getName().toLowerCase();

        // Shortcuts
        if (cmdName.equals("unclaim")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Hanya pemain yang dapat mengeksekusi perintah ini.");
                return true;
            }
            if (args.length >= 2) {
                try {
                    int cx = Integer.parseInt(args[0]);
                    int cz = Integer.parseInt(args[1]);
                    String worldName = (args.length >= 3) ? args[2] : player.getWorld().getName();
                    var res = getClaimManager().unclaimChunk(player, worldName, cx, cz);
                    player.sendMessage(mm.deserialize(res.message()));
                    return true;
                } catch (NumberFormatException ignored) {}
            }
            var res = getClaimManager().unclaimCurrentChunk(player);
            player.sendMessage(mm.deserialize(res.message()));
            return true;
        }

        if (cmdName.equals("trust")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Hanya pemain yang dapat mengeksekusi perintah ini.");
                return true;
            }
            if (args.length < 1) {
                player.sendMessage(mm.deserialize("<yellow>Penggunaan: /trust <nama_pemain></yellow>"));
                return true;
            }
            handleTrust(player, args[0]);
            return true;
        }

        if (cmdName.equals("untrust")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Hanya pemain yang dapat mengeksekusi perintah ini.");
                return true;
            }
            if (args.length < 1) {
                player.sendMessage(mm.deserialize("<yellow>Penggunaan: /untrust <nama_pemain></yellow>"));
                return true;
            }
            handleUntrust(player, args[0]);
            return true;
        }

        if (cmdName.equals("claiminfo")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Hanya pemain yang dapat mengeksekusi perintah ini.");
                return true;
            }
            handleInfo(player);
            return true;
        }

        // Admin subcommands for Console and In-game Staff
        if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
            if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
                sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk administrasi klaim.</red>"));
                return true;
            }
            handleAdminSubcommand(sender, args);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
                sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk memuat ulang konfigurasi klaim.</red>"));
                return true;
            }
            claimManager.loadConfig();
            sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Konfigurasi claims.yml berhasil dimuat ulang.</green>"));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Hanya pemain yang dapat menggunakan perintah interaktif /claim.");
            return true;
        }

        if (args.length == 0) {
            // Default /claim claims current chunk
            var res = claimManager.claimCurrentChunk(player);
            player.sendMessage(mm.deserialize(res.message()));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "gui", "menu" -> getClaimGUI().open(player);
            case "info" -> handleInfo(player);
            case "home", "tp" -> handleHome(player, args);
            case "unclaim" -> {
                if (args.length >= 3) {
                    try {
                        int cx = Integer.parseInt(args[1]);
                        int cz = Integer.parseInt(args[2]);
                        String worldName = (args.length >= 4) ? args[3] : player.getWorld().getName();
                        var res = getClaimManager().unclaimChunk(player, worldName, cx, cz);
                        player.sendMessage(mm.deserialize(res.message()));
                        return true;
                    } catch (NumberFormatException ignored) {}
                }
                var res = getClaimManager().unclaimCurrentChunk(player);
                player.sendMessage(mm.deserialize(res.message()));
            }
            case "unclaimall" -> {
                var res = getClaimManager().unclaimAll(player);
                player.sendMessage(mm.deserialize(res.message()));
            }
            case "deposit" -> {
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim deposit <nominal></yellow>"));
                    return true;
                }
                try {
                    double amount = Double.parseDouble(args[1]);
                    var res = claimManager.depositBank(player, amount);
                    player.sendMessage(mm.deserialize(res.message()));
                } catch (NumberFormatException e) {
                    player.sendMessage(mm.deserialize("<red>Nominal harus berupa angka valid!</red>"));
                }
            }
            case "withdraw" -> {
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim withdraw <nominal></yellow>"));
                    return true;
                }
                try {
                    double amount = Double.parseDouble(args[1]);
                    var res = claimManager.withdrawBank(player, amount);
                    player.sendMessage(mm.deserialize(res.message()));
                } catch (NumberFormatException e) {
                    player.sendMessage(mm.deserialize("<red>Nominal harus berupa angka valid!</red>"));
                }
            }
            case "bank", "tax" -> handleBankInfo(player);
            case "flag" -> {
                if (args.length < 3) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim flag <pvp|mob_spawn|fire_spread|explosions|greeting|farewell> <nilai></yellow>"));
                    return true;
                }
                String flagKey = args[1].toLowerCase();
                String flagVal = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                var res = claimManager.setFlag(player, flagKey, flagVal);
                player.sendMessage(mm.deserialize(res.message()));
            }
            case "role" -> {
                if (args.length < 3) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim role <nama_pemain> <manager|builder|visitor|remove></yellow>"));
                    return true;
                }
                handleRole(player, args[1], args[2]);
            }
            case "trust" -> {
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim trust <nama_pemain></yellow>"));
                    return true;
                }
                handleTrust(player, args[1]);
            }
            case "untrust" -> {
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim untrust <nama_pemain></yellow>"));
                    return true;
                }
                handleUntrust(player, args[1]);
            }
            case "name", "rename", "setname" -> handleSetName(player, args);
            case "radius" -> handleRadius(player, args);
            case "outpost" -> handleOutpost(player, args);
            case "freehold", "buypermanent", "shm", "hakmilik" -> handleFreehold(player, args);
            case "border", "visualizer", "view" -> handleBorder(player);
            case "list" -> handleList(player);
            default -> sendHelp(player);
        }

        return true;
    }

    private void handleFreehold(Player player, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("all")) {
            var res = getClaimManager().purchaseFreeholdAll(player);
            player.sendMessage(mm.deserialize(res.message()));
            return;
        }

        var res = getClaimManager().purchaseFreeholdCurrentChunk(player);
        player.sendMessage(mm.deserialize(res.message()));
    }

    private void handleBorder(Player player) {
        getClaimManager().showChunkBoundary(player, player.getLocation().getChunk());
        player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <gray>Menampilkan batas wilayah 16x16 di sekitarmu.</gray>"));
    }

    private void handleOutpost(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim outpost <set|remove></yellow> <gray>(Tetapkan petak saat ini sebagai Pos Depan / Diskon Pajak 50%)</gray>"));
            return;
        }

        String sub = args[1].toLowerCase();
        if (sub.equals("set") || sub.equals("enable") || sub.equals("add")) {
            var res = getClaimManager().setOutpostCurrentChunk(player, true);
            player.sendMessage(mm.deserialize(res.message()));
        } else if (sub.equals("remove") || sub.equals("disable") || sub.equals("unset") || sub.equals("clear")) {
            var res = getClaimManager().setOutpostCurrentChunk(player, false);
            player.sendMessage(mm.deserialize(res.message()));
        } else {
            player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim outpost <set|remove></yellow>"));
        }
    }

    private void handleSetName(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim name <Nama Baru></yellow> <gray>(atau: /claim name <chunkX> <chunkZ> <Nama>)</gray>"));
            return;
        }

        // Format: /claim name <chunkX> <chunkZ> <Nama...>
        if (args.length >= 4) {
            try {
                int cx = Integer.parseInt(args[1]);
                int cz = Integer.parseInt(args[2]);
                String name = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                var res = getClaimManager().setClaimName(player, player.getWorld().getName(), cx, cz, name);
                player.sendMessage(mm.deserialize(res.message()));
                return;
            } catch (NumberFormatException ignored) {}
        }

        // Format: /claim name <Nama Baru...> on current standing chunk
        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        var res = getClaimManager().setClaimNameCurrentChunk(player, name);
        player.sendMessage(mm.deserialize(res.message()));
    }

    private void handleRadius(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim radius <1|2></yellow> <gray>(1 = 3x3 petak, 2 = 5x5 petak)</gray>"));
            return;
        }
        try {
            int radius = Integer.parseInt(args[1]);
            var res = getClaimManager().claimRadius(player, radius);
            player.sendMessage(mm.deserialize(res.message()));
        } catch (NumberFormatException e) {
            player.sendMessage(mm.deserialize("<red>Radius harus berupa angka 1 atau 2!</red>"));
        }
    }

    private void handleRole(Player player, String targetName, String roleStr) {
        OfflinePlayer target = PlayerResolver.resolveOffline(targetName);
        if (target == null || target.getUniqueId() == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> tidak ditemukan.</red>",
                    Placeholder.unparsed("target", targetName)));
            return;
        }
        String resolvedName = target.getName() != null ? target.getName() : targetName;
        ClaimRole role = roleStr.equalsIgnoreCase("remove") ? ClaimRole.VISITOR : ClaimRole.fromString(roleStr);
        var res = claimManager.setRole(player, target.getUniqueId(), resolvedName, role);
        player.sendMessage(mm.deserialize(res.message()));
    }

    private void handleBankInfo(Player player) {
        List<ClaimChunk> claims = claimManager.getClaimsByOwner(player.getUniqueId());
        if (claims.isEmpty()) {
            player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu belum memiliki wilayah klaim tanah.</yellow>"));
            return;
        }

        double totalVaulted = 0.0;
        double dailyTaxTotal = claimManager.calculateTotalDailyTax(player.getUniqueId());
        double perChunkTax = claimManager.calculateChunkDailyTax(player.getUniqueId());

        boolean anyInGrace = false;
        long minGraceTime = Long.MAX_VALUE;

        for (ClaimChunk c : claims) {
            totalVaulted += c.getBankBalance();
            if (c.isInGracePeriod()) {
                anyInGrace = true;
                if (c.getGracePeriodUntil() < minGraceTime) minGraceTime = c.getGracePeriodUntil();
            }
        }

        double daysRemaining = dailyTaxTotal > 0 ? (totalVaulted / dailyTaxTotal) : 999.0;

        player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <white>Brankas Pajak Wilayah</white>"));
        player.sendMessage(mm.deserialize("<gray>Total Wilayah: </gray><gold>" + claims.size() + " chunk</gold>"));
        player.sendMessage(mm.deserialize("<gray>Tarif Pajak: </gray><yellow>Rp" + String.format("%,.0f", perChunkTax) + "/chunk/hari</yellow> <dark_gray>(Progresif)</dark_gray>"));
        player.sendMessage(mm.deserialize("<gray>Total Tagihan: </gray><red>Rp" + String.format("%,.0f", dailyTaxTotal) + "/hari</red> <dark_gray>(50% Kas Kerajaan)</dark_gray>"));
        player.sendMessage(mm.deserialize("<gray>Saldo Brankas: </gray><green><bold>Rp" + String.format("%,.0f", totalVaulted) + "</bold></green>"));
        player.sendMessage(mm.deserialize("<gray>Estimasi Bertahan: </gray><aqua>" + String.format("%.1f", daysRemaining) + " hari</aqua>"));

        if (anyInGrace) {
            long remainingMs = minGraceTime - System.currentTimeMillis();
            long hours = Math.max(0, remainingMs / (3600 * 1000L));
            player.sendMessage(mm.deserialize("<red><bold>Menunggak Pajak</bold> <dark_gray>·</dark_gray> Sisa masa tenggang <white>" + hours + " jam</white> sebelum penyitaan.</red>"));
        } else {
            player.sendMessage(mm.deserialize("<gray>Status: </gray><green>Lunas & Aktif</green>"));
        }
        player.sendMessage(mm.deserialize("<gray>Setor: <white>/claim deposit <nominal></white> <dark_gray>·</dark_gray> Tarik: <white>/claim withdraw <nominal></white></gray>"));
        player.sendMessage(mm.deserialize("<dark_gray>Auto-debet aktif: jika saldo brankas kosong, biaya ditarik otomatis dari saldo pribadi.</dark_gray>"));
    }

    private void handleAdminSubcommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(mm.deserialize("<gold>Penggunaan Admin:</gold> <yellow>/claim admin <unclaim|unclaimall|sync|collecttax|deposit></yellow>"));
            return;
        }

        String action = args[1].toLowerCase();
        switch (action) {
            case "unclaim" -> {
                if (args.length < 5) {
                    sender.sendMessage(mm.deserialize("<yellow>Penggunaan: /claim admin unclaim <world> <chunkX> <chunkZ></yellow>"));
                    return;
                }
                String world = args[2];
                try {
                    int cx = Integer.parseInt(args[3]);
                    int cz = Integer.parseInt(args[4]);
                    boolean ok = claimManager.forceUnclaimChunk(world, cx, cz);
                    if (ok) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Klaim chunk [" + cx + ", " + cz + "] di dunia <white><world></white> berhasil dilepas.</green>",
                                Placeholder.unparsed("world", world)));
                    } else {
                        sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <yellow>Tidak ada klaim aktif pada chunk tersebut.</yellow>"));
                    }
                } catch (NumberFormatException e) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Koordinat chunk harus berupa angka bulat.</red>"));
                }
            }
            case "unclaimall" -> {
                if (args.length < 3) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/claim admin unclaimall <nama_pemain></white></gray>"));
                    return;
                }
                String target = args[2];
                OfflinePlayer off = com.apexsions.core.util.PlayerResolver.resolveOffline(target);
                if (off == null) off = Bukkit.getOfflinePlayer(target);
                int count = claimManager.forceUnclaimAll(off.getUniqueId());
                sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil melepas <gold>" + count + "</gold> klaim milik <white><target></white>.</green>",
                        Placeholder.unparsed("target", target)));
            }
            case "sync" -> {
                if (plugin.getWebBridgeService() != null) {
                    plugin.getWebBridgeService().syncClaimsAsync(claimManager.getAllClaims());
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Sinkronisasi <gold>" + claimManager.getAllClaims().size() + "</gold> klaim ke portal web dikirim.</green>"));
                } else {
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Layanan WebBridge tidak aktif.</red>"));
                }
            }
            case "collecttax" -> {
                claimManager.processTaxCollectionCycle();
                sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Siklus penagihan pajak dan pemeriksaan masa tenggang selesai dijalankan.</green>"));
            }
            case "deposit" -> {
                if (args.length < 4) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/claim admin deposit <nama_pemain> <nominal></white></gray>"));
                    return;
                }
                String targetName = args[2];
                try {
                    double amount = Double.parseDouble(args[3]);
                    OfflinePlayer target = com.apexsions.core.util.PlayerResolver.resolveOffline(targetName);
                    if (target == null) target = Bukkit.getOfflinePlayer(targetName);
                    List<ClaimChunk> targetClaims = claimManager.getClaimsByOwner(target.getUniqueId());
                    if (targetClaims.isEmpty()) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <yellow>Pemain <white><target></white> tidak memiliki klaim tanah.</yellow>",
                                Placeholder.unparsed("target", targetName)));
                        return;
                    }
                    double perChunk = amount / targetClaims.size();
                    for (ClaimChunk c : targetClaims) {
                        c.deposit(perChunk);
                        plugin.getClaimRepository().updateClaimFinancials(c);
                    }
                    if (plugin.getWebBridgeService() != null) {
                        plugin.getWebBridgeService().syncClaimsAsync(claimManager.getAllClaims());
                    }
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <green>Saldo Rp" + String.format("%,.0f", amount) + " ditambahkan ke brankas klaim <white><target></white>.</green>",
                            Placeholder.unparsed("target", targetName)));
                } catch (NumberFormatException e) {
                    sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Nominal harus berupa angka valid.</red>"));
                }
            }
            default -> sender.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Aksi admin klaim tidak valid. Pilihan: unclaim, unclaimall, sync, collecttax, deposit.</red>"));
        }
    }

    private void handleInfo(Player player) {
        Chunk chunk = player.getLocation().getChunk();
        Optional<ClaimChunk> claimOpt = claimManager.getClaimAt(player.getLocation());

        player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <white>Info Wilayah</white>"));
        player.sendMessage(mm.deserialize("<gray>Dunia: </gray><white>" + chunk.getWorld().getName() + "</white> <dark_gray>·</dark_gray> <gray>Chunk: </gray><gold>[" + chunk.getX() + ", " + chunk.getZ() + "]</gold>"));

        if (claimOpt.isPresent()) {
            ClaimChunk c = claimOpt.get();
            player.sendMessage(mm.deserialize("<gray>Pemilik: </gray><gold><bold>" + c.getOwnerName() + "</bold></gold>"));
            player.sendMessage(mm.deserialize("<gray>Status: </gray>" + c.getStatus().getBadge()));
            player.sendMessage(mm.deserialize("<gray>Saldo: </gray><green>Rp" + String.format("%,.0f", c.getBankBalance()) + "</green> <dark_gray>·</dark_gray> <gray>Pajak: </gray><yellow>Rp" + String.format("%,.0f", c.getDailyUpkeep()) + "/hari</yellow>"));

            var roles = c.getMemberRoles();
            if (roles.isEmpty()) {
                player.sendMessage(mm.deserialize("<gray>Anggota: </gray><dark_gray>Tidak ada</dark_gray>"));
            } else {
                List<String> roleDisplays = new ArrayList<>();
                for (var entry : roles.entrySet()) {
                    OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
                    String name = op.getName() != null ? op.getName() : entry.getKey().toString().substring(0, 8);
                    roleDisplays.add(name + " (" + entry.getValue().name() + ")");
                }
                player.sendMessage(mm.deserialize("<gray>Anggota: </gray><aqua>" + String.join(", ", roleDisplays) + "</aqua>"));
            }

            player.sendMessage(mm.deserialize("<gray>Aturan: </gray><yellow>PvP=" + c.getFlag("pvp", "false") + ", MobSpawn=" + c.getFlag("mob_spawn", "false") + ", Api=" + c.getFlag("fire_spread", "false") + "</yellow>"));
        } else {
            player.sendMessage(mm.deserialize("<gray>Status: </gray><green>Alam Liar (Belum Diklaim)</green>"));
            player.sendMessage(mm.deserialize("<gray>Ketik <white>/claim</white> untuk mengamankan petak ini.</gray>"));
        }
    }

    private void handleHome(Player player, String[] args) {
        List<ClaimChunk> claims = getClaimManager().getClaimsByOwner(player.getUniqueId());
        if (claims.isEmpty()) {
            player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu belum memiliki wilayah klaim. Ketik <white>/claim</white> di lokasi pilihanmu.</yellow>"));
            return;
        }

        // /claim tp <chunkX> <chunkZ>
        if (args.length >= 3) {
            try {
                int cx = Integer.parseInt(args[1]);
                int cz = Integer.parseInt(args[2]);
                Optional<ClaimChunk> target = claims.stream().filter(c -> c.getChunkX() == cx && c.getChunkZ() == cz).findFirst();
                if (target.isPresent()) {
                    getClaimManager().teleportToClaim(player, target.get());
                    return;
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki klaim di chunk [" + cx + ", " + cz + "].</red>"));
                    return;
                }
            } catch (NumberFormatException ignored) {}
        }

        // /claim home <nomor>
        int index = 0;
        if (args.length >= 2) {
            try {
                int requested = Integer.parseInt(args[1]);
                if (requested >= 1 && requested <= claims.size()) {
                    index = requested - 1;
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <yellow>Pilihan petak tidak valid. Masukkan angka 1 sampai " + claims.size() + ".</yellow>"));
                    return;
                }
            } catch (NumberFormatException ignored) {}
        }

        ClaimChunk target = claims.get(index);
        getClaimManager().teleportToClaim(player, target);
    }

    private void handleList(Player player) {
        List<ClaimChunk> list = getClaimManager().getClaimsByOwner(player.getUniqueId());
        int max = getClaimManager().getMaxClaims(player);
        String maxStr = max == Integer.MAX_VALUE ? "∞" : String.valueOf(max);

        // Open visual Bedrock touch-friendly territory list
        getClaimGUI().openTerritoryList(player, 0);

        player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <white>Daftar Wilayah (" + list.size() + "/" + maxStr + ")</white>"));
        if (list.isEmpty()) {
            player.sendMessage(mm.deserialize("<gray>Kamu belum memiliki petak klaim. Ketik <white>/claim</white> di lokasi pilihanmu.</gray>"));
            return;
        }

        for (int i = 0; i < list.size(); i++) {
            ClaimChunk c = list.get(i);
            String status = c.isInGracePeriod() ? "<red>[Menunggak]</red>" : "<green>[Aman]</green>";
            player.sendMessage(mm.deserialize("<gold>#" + (i + 1) + " </gold><white>[" + c.getChunkX() + ", " + c.getChunkZ() + "]</white> <gray>(" + c.getWorld() + ")</gray> " + status + " <gray>Rp" + String.format("%,.0f", c.getBankBalance()) + "</gray> " +
                    "<click:run_command:'/claim home " + (i + 1) + "'><hover:show_text:'<green>Klik untuk teleport ke sini</green>'><aqua>[Teleport]</aqua></hover></click> " +
                    "<click:run_command:'/claim unclaim " + c.getChunkX() + " " + c.getChunkZ() + " " + c.getWorld() + "'><hover:show_text:'<red>Klik untuk melepas klaim ini</red>'><red>[Lepas]</red></hover></click>"));
        }
        player.sendMessage(mm.deserialize("<dark_gray>Menu daftar wilayah juga sudah dibuka. Ketik /claim home untuk pulang langsung.</dark_gray>"));
    }

    private void handleTrust(Player player, String targetName) {
        OfflinePlayer target = PlayerResolver.resolveOffline(targetName);
        if (target == null || target.getUniqueId() == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> tidak ditemukan.</red>",
                    Placeholder.unparsed("target", targetName)));
            return;
        }
        String resolvedName = target.getName() != null ? target.getName() : targetName;
        var res = claimManager.trustPlayer(player, target.getUniqueId(), resolvedName);
        player.sendMessage(mm.deserialize(res.message()));
    }

    private void handleUntrust(Player player, String targetName) {
        OfflinePlayer target = PlayerResolver.resolveOffline(targetName);
        if (target == null || target.getUniqueId() == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> tidak ditemukan.</red>",
                    Placeholder.unparsed("target", targetName)));
            return;
        }
        String resolvedName = target.getName() != null ? target.getName() : targetName;
        var res = claimManager.untrustPlayer(player, target.getUniqueId(), resolvedName);
        player.sendMessage(mm.deserialize(res.message()));
    }

    private void sendHelp(Player player) {
        player.sendMessage(mm.deserialize("<#f5c542>Klaim</#f5c542> <dark_gray>·</dark_gray> <white>Bantuan Perintah Klaim Tanah</white>"));
        player.sendMessage(mm.deserialize("<yellow>/claim</yellow> <gray>- Klaim chunk 16x16 tempat Anda berdiri saat ini</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim home [nomor]</yellow> <gray>- Pulang ke tanah klaim Anda (Bedrock friendly)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim tp <chunkX> <chunkZ></yellow> <gray>- Teleportasi ke koordinat petak tertentu</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim gui</yellow> <gray>- Buka menu antarmuka visual manajemen klaim</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim list</yellow> <gray>- Buka menu sentralisasi & daftar petak Anda</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim name <nama></yellow> <gray>- Beri label/nama khusus pada petak tanah ini</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim radius <1|2></yellow> <gray>- Klaim cepat 3x3 atau 5x5 petak di sekeliling Anda</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim outpost <set|remove></yellow> <gray>- Tetapkan petak sebagai Pos Depan (Diskon Pajak 50%)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim freehold [all]</yellow> <gray>- Beli Sertifikat Hak Milik Permanen (Bebas Pajak Selamanya)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim unclaim [chunkX] [chunkZ]</yellow> <gray>- Melepas klaim (bisa dari jarak jauh)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim unclaimall</yellow> <gray>- Melepas seluruh klaim tanah Anda</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim bank</yellow> <gray>- Info saldo brankas, pajak progresif, & masa tenggang</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim deposit <jumlah></yellow> <gray>- Setor koin ke brankas pajak wilayah</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim withdraw <jumlah></yellow> <gray>- Tarik koin dari brankas wilayah</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim role <pemain> <peran></yellow> <gray>- Atur peran (manager, builder, visitor)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim flag <flag> <nilai></yellow> <gray>- Atur flag (pvp, mob_spawn, fire_spread)</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim border</yellow> <gray>- Nyalakan 4 tiang suar sudut & dinding energi batas chunk</gray>"));
        player.sendMessage(mm.deserialize("<yellow>/claim info</yellow> <gray>- Cek status kepemilikan dan flag chunk saat ini</gray>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (this.claimManager == null && plugin != null) this.claimManager = plugin.getClaimManager();
        if (this.claimGUI == null && plugin != null) this.claimGUI = plugin.getClaimGUI();

        String cmd = command.getName().toLowerCase();
        if (cmd.equals("trust") || cmd.equals("untrust")) {
            if (args.length == 1) {
                return PlayerResolver.completePlayerNames(sender, args[0]);
            }
            return Collections.emptyList();
        }

        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("gui", "home", "tp", "border", "name", "rename", "radius", "outpost", "freehold", "info", "bank", "deposit", "withdraw", "flag", "role", "trust", "untrust", "list", "unclaim", "unclaimall"));
            if (sender.hasPermission(Permissions.ADMIN) || sender.isOp()) {
                subs.add("admin");
                subs.add("reload");
            }
            for (String s : subs) {
                if (s.startsWith(args[0].toLowerCase())) completions.add(s);
            }
            return completions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("freehold")) {
            if ("all".startsWith(args[1].toLowerCase())) completions.add("all");
            return completions;
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust") || args[0].equalsIgnoreCase("role"))) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("outpost")) {
            for (String o : List.of("set", "remove")) {
                if (o.startsWith(args[1].toLowerCase())) completions.add(o);
            }
            return completions;
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("name") || args[0].equalsIgnoreCase("rename") || args[0].equalsIgnoreCase("setname"))) {
            for (String n : List.of("clear", "reset")) {
                if (n.startsWith(args[1].toLowerCase())) completions.add(n);
            }
            return completions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("radius")) {
            for (String r : List.of("1", "2")) {
                if (r.startsWith(args[1].toLowerCase())) completions.add(r);
            }
            return completions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("flag")) {
            for (String f : List.of("pvp", "mob_spawn", "fire_spread", "explosions", "greeting", "farewell")) {
                if (f.startsWith(args[1].toLowerCase())) completions.add(f);
            }
            return completions;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("flag")) {
            for (String v : List.of("true", "false")) {
                if (v.startsWith(args[2].toLowerCase())) completions.add(v);
            }
            return completions;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("role")) {
            for (String r : List.of("manager", "builder", "visitor", "remove")) {
                if (r.startsWith(args[2].toLowerCase())) completions.add(r);
            }
            return completions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission(Permissions.ADMIN)) {
            for (String a : List.of("unclaim", "unclaimall", "sync", "collecttax", "deposit")) {
                if (a.startsWith(args[1].toLowerCase())) completions.add(a);
            }
            return completions;
        }

        return completions;
    }
}
