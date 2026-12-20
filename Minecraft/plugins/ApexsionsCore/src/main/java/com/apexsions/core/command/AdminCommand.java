package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import com.apexsions.core.util.PlayerResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Handles administrative management commands for ApexsionsCore (/apexsionscore, /ac, /kadmin).
 */
public class AdminCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public AdminCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // Allow an admin currently in a self rank-test session to run /ac rank or /ac rank restore
        boolean isRankTestRestore = sender instanceof Player p
                && plugin.getLuckPermsHook() != null
                && plugin.getLuckPermsHook().hasActiveRankTest(p.getUniqueId())
                && args.length >= 1
                && (args[0].equalsIgnoreCase("rank") || args[0].equalsIgnoreCase("setrank"));

        if (!sender.hasPermission(Permissions.ADMIN) && !isRankTestRestore) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk perintah admin ini.</red>"));
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player player) {
                new com.apexsions.core.gui.admin.MasterAdminGUI(plugin, player).open();
            } else {
                sendHelp(sender);
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "gui":
            case "hub":
            case "panel":
                if (!(sender instanceof Player pGui)) {
                    sendHelp(sender);
                    return true;
                }
                new com.apexsions.core.gui.admin.MasterAdminGUI(plugin, pGui).open();
                break;

            case "help":
                sendHelp(sender);
                break;

            case "weapon":
            case "weapons":
            case "senjata":
                if (!(sender instanceof Player pWeapon)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/weapon give <pemain> <id></white> atau <white>/weapon list</white></gray>"));
                    return true;
                }
                new com.apexsions.core.weapons.gui.WeaponArmoryGUI(plugin, pWeapon, true).open();
                break;

            case "cosmetic":
            case "cosmetics":
            case "kosmetik":
                if (!(sender instanceof Player pCosm)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/cosmetics unlock <pemain> <id></white></gray>"));
                    return true;
                }
                new com.apexsions.core.cosmetics.gui.CosmeticsMainGUI(plugin, pCosm, true).open();
                break;

            case "reload":
                plugin.getConfigManager().load();
                plugin.getRegionManager().loadRegions();
                if (plugin.getRewardManager() != null) {
                    plugin.getRewardManager().loadRewards();
                }
                if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().getRankProvisioner() != null) {
                    plugin.getLuckPermsHook().getRankProvisioner().provisionRanksAsync();
                }
                if (plugin.getBlueMapHook() != null) {
                    plugin.getBlueMapHook().getConfigParser().parseAndApply();
                }
                if (plugin.getWebBridgeService() != null) {
                    plugin.getWebBridgeService().reload();
                    plugin.getWebBridgeService().syncAllStoredPlayersAsync();
                }
                if (plugin.getPhaseGateManager() != null) {
                    plugin.getPhaseGateManager().reload();
                }
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Konfigurasi Core, Phase Gate, WebBridge, rank LuckPerms, penanda BlueMap, dan Hadiah Level berhasil dimuat ulang.</green>"));
                break;

            case "portal":
            case "phase":
                handlePortalPhase(sender, args);
                break;

            case "war":
                handleWar(sender, args);
                break;

            case "rank":
            case "setrank":
                handleRank(sender, args);
                break;

            case "setlevel":
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac setlevel <pemain> <level></white></gray>"));
                    return true;
                }
                handleSetLevel(sender, args[1], args[2]);
                break;

            case "addxp":
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac addxp <pemain> <jumlah></white></gray>"));
                    return true;
                }
                handleAddXp(sender, args[1], args[2]);
                break;

            case "setregion":
            case "setkingdom":
                if (args.length < 3) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac setkingdom <pemain> <ZENITHAR|SOLTERRA|SYLVAMOOR></white></gray>"));
                    return true;
                }
                handleSetRegion(sender, args[1], args[2]);
                break;

            case "resetregion":
            case "resetkingdom":
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac resetkingdom <pemain></white></gray>"));
                    return true;
                }
                handleResetRegion(sender, args[1]);
                break;

            case "sync":
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac sync <pemain></white></gray>"));
                    return true;
                }
                Player targetToSync = Bukkit.getPlayerExact(args[1]);
                if (targetToSync == null) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> sedang offline.</red>",
                            Placeholder.unparsed("target", args[1])));
                    return true;
                }
                if (plugin.getWebBridgeService() != null) {
                    plugin.getWebBridgeService().syncPlayerAsync(targetToSync);
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>WebBridge</#f5c542> <dark_gray>·</dark_gray> <green>Sinkronisasi data <white><target></white> ke portal web telah dikirim.</green>",
                            Placeholder.unparsed("target", targetToSync.getName())));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>WebBridge</#f5c542> <dark_gray>·</dark_gray> <red>Layanan WebBridge sedang tidak tersedia.</red>"));
                }
                break;

            case "syncall":
                if (plugin.getWebBridgeService() != null) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>WebBridge</#f5c542> <dark_gray>·</dark_gray> <gray>Memulai sinkronisasi seluruh data pemain ke portal web...</gray>"));
                    plugin.getWebBridgeService().syncAllStoredPlayersAsync().thenAccept(count -> {
                        sender.sendMessage(miniMessage.deserialize("<#f5c542>WebBridge</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil menyinkronkan <white>" + count + "</white> pemain ke portal web.</green>"));
                    });
                } else {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>WebBridge</#f5c542> <dark_gray>·</dark_gray> <red>Layanan WebBridge sedang tidak tersedia.</red>"));
                }
                break;

            case "setlobby":
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Hanya pemain yang dapat mengatur lokasi Lobby.</red>"));
                    return true;
                }
                plugin.getConfigManager().setLobbyLocation(player.getLocation());
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Lokasi Lobby diperbarui di dunia <white>" + player.getWorld().getName() + "</white> (<gray>" +
                        String.format("%.1f", player.getLocation().getX()) + ", " +
                        String.format("%.1f", player.getLocation().getY()) + ", " +
                        String.format("%.1f", player.getLocation().getZ()) + "</gray>).</green>"));
                break;

            case "setspawn":
            case "setcapital":
            case "setkingdomspawn":
                if (!(sender instanceof Player pSpawn)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Hanya pemain yang dapat mengatur spawn ibukota kerajaan.</red>"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac setspawn <ZENITHAR|SOLTERRA|SYLVAMOOR></white></gray>"));
                    return true;
                }
                handleSetSpawn(pSpawn, args[1]);
                break;

            case "info":
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac info <pemain></white></gray>"));
                    return true;
                }
                handleInfo(sender, args[1]);
                break;

            case "rewards":
            case "reward":
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya dapat dijalankan oleh pemain.</red>"));
                    return true;
                }
                p.openInventory(new com.apexsions.core.gui.admin.AdminLevelRewardListGUI(plugin, p, 1).getInventory());
                break;

            case "cancelinput":
                if (sender instanceof Player pCancel) {
                    plugin.getAdminChatInputManager().cancelSession(pCancel.getUniqueId(), true);
                }
                break;

            case "spawn":
            case "tp":
            case "capital":
                handleAdminSpawn(sender, args);
                break;

            case "rtp":
            case "krtp":
                handleAdminRtp(sender, args);
                break;

            case "emulate":
            case "incarnate":
                handleAdminEmulate(sender, args);
                break;

            case "discord":
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Discord</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac discord <pesan></white></gray>"));
                    return true;
                }
                StringBuilder msgBuilder = new StringBuilder();
                for (int i = 1; i < args.length; i++) {
                    if (i > 1) msgBuilder.append(' ');
                    msgBuilder.append(args[i]);
                }
                boolean sent = com.apexsions.core.integration.DiscordBridgeUtil.sendGlobalAnnouncement(msgBuilder.toString());
                if (sent) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Discord</#f5c542> <dark_gray>·</dark_gray> <green>Pesan dikirim ke kanal global DiscordSRV.</green>"));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Discord</#f5c542> <dark_gray>·</dark_gray> <yellow>DiscordSRV tidak aktif atau kanal global belum siap.</yellow>"));
                }
                break;

            case "bossbanner":
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>BossBanner</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac bossbanner <nama_boss> [subjudul]</white></gray>"));
                    return true;
                }
                String bossName = args[1].replace('_', ' ');
                StringBuilder subBuilder = new StringBuilder();
                for (int i = 2; i < args.length; i++) {
                    if (i > 2) subBuilder.append(' ');
                    subBuilder.append(args[i]);
                }
                String bossSub = subBuilder.length() > 0 ? subBuilder.toString() : "Muncul di Arena Boss!";
                if (plugin.getScreenChoreographer() != null) {
                    plugin.getScreenChoreographer().triggerWorldBossChoreography(
                            bossName, bossSub, new org.bukkit.inventory.ItemStack(org.bukkit.Material.WITHER_SKELETON_SKULL)
                    );
                    sender.sendMessage(miniMessage.deserialize("<green>Koreografi World Boss (Banner + Horn + Toast) dikirim untuk <white><boss></white>.</green>",
                            net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("boss", bossName)));
                } else if (plugin.getHudManager() != null) {
                    plugin.getHudManager().broadcastBossBanner(bossName, bossSub);
                }
                break;

            case "toast":
                if (args.length < 3 || plugin.getNativeToastManager() == null) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Toast</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac toast <task|goal|challenge> <judul> | [subjudul]</white></gray>"));
                    return true;
                }
                String toastFrame = args[1];
                StringBuilder tPayload = new StringBuilder();
                for (int i = 2; i < args.length; i++) {
                    if (i > 2) tPayload.append(' ');
                    tPayload.append(args[i]);
                }
                String[] parts = tPayload.toString().split("\\|", 2);
                String tTitle = parts[0].trim();
                String tSub = parts.length > 1 ? parts[1].trim() : "";
                org.bukkit.inventory.ItemStack toastIcon = (sender instanceof Player sp && !sp.getInventory().getItemInMainHand().getType().isAir())
                        ? sp.getInventory().getItemInMainHand().clone()
                        : new org.bukkit.inventory.ItemStack(org.bukkit.Material.NETHER_STAR);
                plugin.getNativeToastManager().broadcastToast(
                        com.apexsions.core.ui.NativeToastManager.ToastFrame.parse(toastFrame),
                        toastIcon, tTitle, tSub,
                        "challenge".equalsIgnoreCase(toastFrame), null
                );
                sender.sendMessage(miniMessage.deserialize("<green>Toast global [<white>" + toastFrame + "</white>] dikirim.</green>"));
                break;

            case "dialog":
                if (args.length < 2 || plugin.getNativeDialogManager() == null) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Dialog</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac dialog <welcome|events|rules|links> [player|@a]</white></gray>"));
                    return true;
                }
                String preset = args[1];
                if (args.length >= 3 && "@a".equalsIgnoreCase(args[2])) {
                    for (Player op : org.bukkit.Bukkit.getOnlinePlayers()) {
                        plugin.getNativeDialogManager().openPreset(op, preset);
                    }
                    sender.sendMessage(miniMessage.deserialize("<green>Dialog <white>" + preset + "</white> dibuka ke seluruh pemain online.</green>"));
                } else {
                    Player target = args.length >= 3 ? org.bukkit.Bukkit.getPlayer(args[2]) : (sender instanceof Player p ? p : null);
                    if (target == null) {
                        sender.sendMessage(miniMessage.deserialize("<red>Pemain tidak ditemukan.</red>"));
                        return true;
                    }
                    boolean ok = plugin.getNativeDialogManager().openPreset(target, preset);
                    sender.sendMessage(miniMessage.deserialize(ok
                            ? "<green>Dialog <white>" + preset + "</white> dikirim ke <white>" + target.getName() + "</white>.</green>"
                            : "<yellow>Dialog tidak ditemukan atau jatuh ke fallback.</yellow>"));
                }
                break;

            case "tooltip":
                if (!(sender instanceof Player tp)) {
                    sender.sendMessage(miniMessage.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Tooltip</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac tooltip <legendary|mythic|secret|boss|arcane|royal|clear></white></gray>"));
                    return true;
                }
                org.bukkit.inventory.ItemStack hand = tp.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    sender.sendMessage(miniMessage.deserialize("<red>Pegang item terlebih dahulu di tangan utama.</red>"));
                    return true;
                }
                if ("clear".equalsIgnoreCase(args[1])) {
                    com.apexsions.core.ui.TooltipStyleManager.clear(hand);
                    sender.sendMessage(miniMessage.deserialize("<yellow>Bingkai tooltip item dihapus.</yellow>"));
                } else if (com.apexsions.core.ui.TooltipStyleManager.applyByKey(hand, args[1])) {
                    sender.sendMessage(miniMessage.deserialize("<green>Bingkai tooltip <white>apexsions:" + args[1].toLowerCase() + "</white> terpasang!</green>"));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<red>Tier tidak dikenal atau item adalah filler GUI yang dilindungi.</red>"));
                }
                break;

            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void handleWar(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Perang</#f5c542> <dark_gray>·</dark_gray> <white>Perintah Manajemen Perang</white>"));
            sender.sendMessage(miniMessage.deserialize("<gold>/ac war start <Kerajaan1> <Kerajaan2> [durasi_menit]</gold> <gray>- Mulai perang</gray>"));
            sender.sendMessage(miniMessage.deserialize("<gold>/ac war stop</gold> <gray>- Hentikan perang aktif</gray>"));
            sender.sendMessage(miniMessage.deserialize("<gold>/ac war status</gold> <gray>- Cek status perang</gray>"));
            return;
        }

        String action = args[1].toLowerCase();
        if (action.equals("start")) {
            if (args.length < 4) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Perang</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac war start <Kerajaan1> <Kerajaan2> [durasi_menit]</white></gray>"));
                return;
            }

            String k1Input = args[2].toUpperCase(Locale.ROOT);
            String k2Input = args[3].toUpperCase(Locale.ROOT);
            if (k1Input.equals("SIONS") || k2Input.equals("SIONS")) {
                sender.sendMessage(miniMessage.deserialize("<red>SIONS adalah reruntuhan kuno (Terra Interdicta) dan tidak berpartisipasi dalam Perang Kerajaan!</red>"));
                return;
            }

            if (!plugin.getRegionManager().isPlayableKingdom(k1Input) || !plugin.getRegionManager().isPlayableKingdom(k2Input)) {
                sender.sendMessage(miniMessage.deserialize("<red>Perang hanya dapat dideklarasikan antar-kerajaan fana: ZENITHAR, SOLTERRA, SYLVAMOOR.</red>"));
                return;
            }

            Optional<Region> k1 = plugin.getRegionManager().getRegion(k1Input);
            Optional<Region> k2 = plugin.getRegionManager().getRegion(k2Input);

            if (k1.isEmpty() || k2.isEmpty()) {
                sender.sendMessage(miniMessage.deserialize("<red>Salah satu nama kerajaan tidak valid!</red>"));
                return;
            }

            long duration = 30L;
            if (args.length >= 5) {
                try {
                    duration = Long.parseLong(args[4]);
                } catch (NumberFormatException ignored) {}
            }

            plugin.getWarManager().startWar(k1.get(), k2.get(), duration);
            sender.sendMessage(miniMessage.deserialize("<green>Perang berhasil dideklarasikan antara <yellow>" + k1.get().getKey() + "</yellow> dan <yellow>" + k2.get().getKey() + "</yellow> selama " + duration + " menit!</green>"));
        } else if (action.equals("stop") || action.equals("end")) {
            if (!plugin.getWarManager().isWarActive()) {
                sender.sendMessage(miniMessage.deserialize("<yellow>Tidak ada perang kerajaan yang sedang aktif saat ini.</yellow>"));
                return;
            }
            plugin.getWarManager().stopWar();
            sender.sendMessage(miniMessage.deserialize("<green>Perang kerajaan berhasil dihentikan secara paksa oleh admin.</green>"));
        } else if (action.equals("status")) {
            if (!plugin.getWarManager().isWarActive()) {
                sender.sendMessage(miniMessage.deserialize("<green>Status: <yellow>Semua kerajaan dalam keadaan DAMAI.</yellow></green>"));
            } else {
                long rem = plugin.getWarManager().getRemainingSeconds();
                sender.sendMessage(miniMessage.deserialize("<red>Status: <bold>PERANG AKTIF!</bold></red>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Kerajaan: <yellow>" + plugin.getWarManager().getKingdom1().map(Region::getKey).orElse("?") + "</yellow> vs <yellow>" + plugin.getWarManager().getKingdom2().map(Region::getKey).orElse("?") + "</yellow></gray>"));
                sender.sendMessage(miniMessage.deserialize("<gray>Sisa Waktu: <white>" + (rem / 60) + "m " + (rem % 60) + "s</white></gray>"));
            }
        }
    }

    private void handleSetLevel(CommandSender sender, String playerName, String levelStr) {
        int newLevel;
        try {
            newLevel = Integer.parseInt(levelStr);
            if (newLevel < 1 || newLevel > 100) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Level harus berada di antara 1 sampai 100.</red>"));
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Angka level tidak valid.</red>"));
            return;
        }

        Player target = PlayerResolver.resolveOnline(playerName);
        if (target != null) {
            plugin.getPlayerDataService().getCached(target.getUniqueId()).ifPresent(data -> {
                data.setLevel(newLevel);
                long reqXp = plugin.getLevelFormula().getXpForLevel(newLevel);
                data.setXp(reqXp);
                plugin.getPlayerDataService().save(data);
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Level <white><target></white> diubah menjadi <gold>" + newLevel + "</gold>.</green>",
                        Placeholder.unparsed("target", target.getName())));
                target.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Levelmu telah diatur menjadi <gold>" + newLevel + "</gold> oleh admin.</green>"));
            });
            return;
        }

        // Support offline player via asynchronous persistence
        org.bukkit.OfflinePlayer offline = PlayerResolver.resolveOffline(playerName);
        if (offline == null || offline.getUniqueId() == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> tidak ditemukan.</red>",
                    Placeholder.unparsed("target", playerName)));
            return;
        }

        String targetName = offline.getName() != null ? offline.getName() : playerName;
        plugin.getPlayerDataService().loadOrCreate(offline.getUniqueId(), targetName).thenAccept(data -> {
            data.setLevel(newLevel);
            long reqXp = plugin.getLevelFormula().getXpForLevel(newLevel);
            data.setXp(reqXp);
            plugin.getPlayerDataService().save(data);
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Level <white><target></white> (offline) diubah menjadi <gold>" + newLevel + "</gold>.</green>",
                    Placeholder.unparsed("target", targetName)));
        }).exceptionally(ex -> {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Gagal mengatur level pemain offline: <msg></red>",
                    Placeholder.unparsed("msg", String.valueOf(ex.getMessage()))));
            return null;
        });
    }

    private void handleAddXp(CommandSender sender, String playerName, String amountStr) {
        long amount;
        try {
            amount = Long.parseLong(amountStr);
            if (amount <= 0) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Jumlah XP harus lebih dari 0.</red>"));
                return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Jumlah XP tidak valid.</red>"));
            return;
        }

        Player target = PlayerResolver.resolveOnline(playerName);
        if (target != null) {
            plugin.getXpService().awardXp(target.getUniqueId(), amount, XpSource.ADMIN);
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Menambahkan <gold>" + amount + " XP</gold> ke <white><target></white>.</green>",
                    Placeholder.unparsed("target", target.getName())));
            return;
        }

        // Support offline player via asynchronous persistence
        org.bukkit.OfflinePlayer offline = PlayerResolver.resolveOffline(playerName);
        if (offline == null || offline.getUniqueId() == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> tidak ditemukan.</red>",
                    Placeholder.unparsed("target", playerName)));
            return;
        }

        String targetName = offline.getName() != null ? offline.getName() : playerName;
        plugin.getPlayerDataService().loadOrCreate(offline.getUniqueId(), targetName).thenAccept(data -> {
            long newXp = data.getXp() + amount;
            data.setXp(newXp);
            plugin.getLevelManager().reconcileLevel(data, null);
            plugin.getPlayerDataService().save(data);
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Menambahkan <gold>" + amount + " XP</gold> ke <white><target></white> (offline).</green>",
                    Placeholder.unparsed("target", targetName)));
        }).exceptionally(ex -> {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Gagal menambahkan XP pemain offline: <msg></red>",
                    Placeholder.unparsed("msg", String.valueOf(ex.getMessage()))));
            return null;
        });
    }

    private void handleSetRegion(CommandSender sender, String playerName, String regionKey) {
        Player target = PlayerResolver.resolveOnline(playerName);
        if (target == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain tidak ditemukan atau sedang offline.</red>"));
            return;
        }

        String key = regionKey.toUpperCase(Locale.ROOT);
        if (key.equals("SIONS")) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>SIONS adalah zona terlarang (Terra Interdicta), bukan kerajaan pemain. Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        if (!plugin.getRegionManager().isPlayableKingdom(key)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Kerajaan <white><kingdom></white> tidak valid. Pilihan: ZENITHAR, SOLTERRA, SYLVAMOOR.</red>",
                    Placeholder.unparsed("kingdom", regionKey)));
            return;
        }

        Optional<Region> regionOpt = plugin.getRegionManager().getRegion(key);
        if (regionOpt.isEmpty()) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Kerajaan <white><kingdom></white> tidak ditemukan di sistem.</red>",
                    Placeholder.unparsed("kingdom", regionKey)));
            return;
        }

        Region region = regionOpt.get();
        plugin.getPlayerDataService().updateRegion(target.getUniqueId(), region.getId());
        sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Kerajaan <white><target></white> diubah menjadi <gold>" + region.getKey() + "</gold>.</green>",
                Placeholder.unparsed("target", target.getName())));
        target.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <green>Afiliasi kerajaanmu dipindahkan ke <gold>" + region.getDisplayName() + "</gold> oleh admin.</green>"));
    }

    private void handleResetRegion(CommandSender sender, String playerName) {
        Player target = PlayerResolver.resolveOnline(playerName);
        if (target == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain tidak ditemukan atau sedang offline.</red>"));
            return;
        }

        plugin.getPlayerDataService().updateRegion(target.getUniqueId(), null);
        sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Afiliasi kerajaan <white><target></white> berhasil direset.</green>",
                Placeholder.unparsed("target", target.getName())));
        target.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <gray>Afiliasi kerajaanmu direset oleh admin. Pilih ulang lewat <white>/kingdom choose</white>.</gray>"));
    }

    private void handleInfo(CommandSender sender, String playerName) {
        Player target = PlayerResolver.resolveOnline(playerName);
        if (target == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Pemain tidak ditemukan atau sedang offline.</red>"));
            return;
        }

        plugin.getPlayerDataService().getCached(target.getUniqueId()).ifPresentOrElse(data -> {
            boolean viewerHasPack = sender instanceof Player sp && plugin.getApi() != null
                    && plugin.getApi().hasCustomResourcePack(sp.getUniqueId());
            String rankKey = plugin.getApi() != null ? plugin.getApi().getPlayerRankKey(target.getUniqueId()) : "wanderer";
            String rankBadge = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack);
            String unified = plugin.getApi() != null ? plugin.getApi().getUnifiedTitleOfKingdomFormatted(target.getUniqueId()) : "<#94a3b8>Novice</#94a3b8>";
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Profil Pemain</#f5c542> <dark_gray>·</dark_gray> " + rankBadge + " <white><target></white>",
                    Placeholder.unparsed("target", target.getName())));
            sender.sendMessage(miniMessage.deserialize("<gray>Identitas:</gray> " + unified + " <dark_gray>·</dark_gray> <gray>Level: <gold>" + data.getLevel() + "</gold> <dark_gray>·</dark_gray> XP: <white>" + data.getXp() + "</white></gray>"));
            String regionName = data.getRegionId() != null ?
                    plugin.getRegionManager().getRegion(data.getRegionId()).map(Region::getKey).orElse("Tidak Diketahui") : "Belum Memilih";
            sender.sendMessage(miniMessage.deserialize("<gray>Kerajaan: <gold>" + regionName + "</gold> <dark_gray>·</dark_gray> Hadiah Diklaim: <white>" + data.getClaimedRewards().size() + "</white></gray>"));
        }, () -> sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Data profil pemain belum tersimpan di cache.</red>")));
    }

    private void handleSetSpawn(Player player, String kingdomKey) {
        String key = kingdomKey.toUpperCase(Locale.ROOT);
        if (key.equals("SIONS")) {
            player.sendMessage(miniMessage.deserialize("<red>SIONS adalah reruntuhan kuno (Terra Interdicta) dan tidak memiliki ibukota fana! Titik spawn hanya untuk: ZENITHAR, SOLTERRA, SYLVAMOOR.</red>"));
            return;
        }

        if (!plugin.getRegionManager().isPlayableKingdom(key)) {
            player.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + key + "</yellow> tidak valid! Pilihan resmi: ZENITHAR, SOLTERRA, SYLVAMOOR.</red>"));
            return;
        }

        Optional<Region> regionOpt = plugin.getRegionManager().getRegion(key);
        if (regionOpt.isEmpty()) {
            player.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + key + "</yellow> tidak ditemukan! Pilihan: ZENITHAR, SOLTERRA, SYLVAMOOR.</red>"));
            return;
        }

        Region region = regionOpt.get();
        org.bukkit.Location loc = player.getLocation();
        region.setWorldName(loc.getWorld().getName());
        region.setSpawnX(loc.getX());
        region.setSpawnY(loc.getY());
        region.setSpawnZ(loc.getZ());
        region.setSpawnYaw(loc.getYaw());
        region.setSpawnPitch(loc.getPitch());

        // 1. Save to Database & active region registry
        plugin.getRegionManager().registerRegion(region);

        // 2. Update config kingdoms.yml
        String coordStr = String.format("%s (%d, %d, %d)", 
                loc.getWorld().getName(), 
                loc.getBlockX(), 
                loc.getBlockY(), 
                loc.getBlockZ());
        plugin.getConfigManager().setKingdomCapitalCoordinates(key, coordStr);

        player.playSound(loc, org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.2f);
        player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Spawn ibukota <gold>" + region.getDisplayName() + "</gold> disetel di <aqua>" + loc.getWorld().getName() + "</aqua> (<white>" +
                String.format("%.1f", loc.getX()) + ", " +
                String.format("%.1f", loc.getY()) + ", " +
                String.format("%.1f", loc.getZ()) + "</white>).</green>"));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<#f5c542><bold>Apexsions Admin Core</bold></#f5c542> <dark_gray>·</dark_gray> <gray>Ketik <white>/ac</white> untuk membuka Panel GUI</gray>"));
        sender.sendMessage(miniMessage.deserialize(" <aqua>Panel Cepat:</aqua> <gold>/ac gui</gold> <dark_gray>·</dark_gray> <gold>/ac weapons</gold> <dark_gray>·</dark_gray> <gold>/ac cosmetics</gold> <dark_gray>·</dark_gray> <gold>/ac rank [pemain|restore]</gold> <dark_gray>·</dark_gray> <gold>/ac rewards</gold>"));
        sender.sendMessage(miniMessage.deserialize(" <aqua>Pemain:</aqua> <gold>/ac info</gold> <dark_gray>·</dark_gray> <gold>/ac setlevel</gold> <dark_gray>·</dark_gray> <gold>/ac addxp</gold> <dark_gray>·</dark_gray> <gold>/ac setkingdom</gold> <dark_gray>·</dark_gray> <gold>/ac resetkingdom</gold>"));
        sender.sendMessage(miniMessage.deserialize(" <aqua>Kerajaan & Dunia:</aqua> <gold>/ac war <start|stop|status></gold> <dark_gray>·</dark_gray> <gold>/ac portal <status|lock|unlock|phase></gold> <dark_gray>·</dark_gray> <gold>/ac setlobby</gold> <dark_gray>·</dark_gray> <gold>/ac setspawn</gold> <dark_gray>·</dark_gray> <gold>/ac spawn</gold> <dark_gray>·</dark_gray> <gold>/ac rtp</gold>"));
        sender.sendMessage(miniMessage.deserialize(" <aqua>Sistem:</aqua> <gold>/ac reload</gold> <dark_gray>·</dark_gray> <gold>/ac sync [pemain]</gold> <dark_gray>·</dark_gray> <gold>/ac syncall</gold> <dark_gray>·</dark_gray> <gold>/ac emulate <kerajaan|off></gold> <dark_gray>·</dark_gray> <gold>/ac discord <pesan></gold>"));
    }

    private void handlePortalPhase(CommandSender sender, String[] args) {
        com.apexsions.core.phase.PhaseGateManager mgr = plugin.getPhaseGateManager();
        if (mgr == null) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <red>PhaseGateManager belum aktif.</red>"));
            return;
        }
        if (args.length < 2 || args[1].equalsIgnoreCase("status")) {
            String nether = mgr.isNetherLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>";
            String end = mgr.isEndLocked() ? "<red>TERSEGEL</red>" : "<green>TERBUKA</green>";
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <white>" + mgr.getPhaseDisplayName() + "</white>"));
            sender.sendMessage(miniMessage.deserialize("<gray>Nether: " + nether + " <dark_gray>|</dark_gray> The End: " + end + " <dark_gray>|</dark_gray> Ignition Lock: <white>" + mgr.isBlockNetherPortalIgnition() + "</white></gray>"));
            sender.sendMessage(miniMessage.deserialize("<gray>Gunakan: <white>/ac portal lock|unlock <nether|end|all></white> atau <white>/ac portal phase <1|2|3|4></white></gray>"));
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("lock") || action.equals("unlock")) {
            if (args.length < 3) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac portal " + action + " <nether|end|all></white></gray>"));
                return;
            }
            boolean lock = action.equals("lock");
            String dim = args[2].toLowerCase(Locale.ROOT);
            switch (dim) {
                case "nether" -> mgr.setNetherLocked(lock, true);
                case "end", "the_end" -> mgr.setEndLocked(lock, true);
                case "all" -> {
                    mgr.setNetherLocked(lock, false);
                    mgr.setEndLocked(lock, true);
                }
                default -> {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <red>Target tidak valid. Pilih: <white>nether</white>, <white>end</white>, atau <white>all</white>.</red>"));
                    return;
                }
            }
            String stateLabel = lock ? "<red>DISEGEL</red>" : "<green>DIBUKA</green>";
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Gerbang <white>" + dim.toUpperCase(Locale.ROOT) + "</white> berhasil " + stateLabel + " dan disimpan ke config.yml.</gray>"));
            return;
        }

        if (action.equals("phase") || action.equals("set")) {
            if (args.length < 3) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac portal phase <1|2|3|4></white></gray>"));
                return;
            }
            try {
                int targetPhase = Integer.parseInt(args[2]);
                if (targetPhase < 1 || targetPhase > 4) {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <red>Fase harus antara 1 sampai 4.</red>"));
                    return;
                }
                mgr.applyPhasePreset(targetPhase, true);
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil beralih ke <white>" + mgr.getPhaseDisplayName() + "</white>.</green>"));
            } catch (NumberFormatException e) {
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <red>Angka fase tidak valid (1-4).</red>"));
            }
            return;
        }

        sender.sendMessage(miniMessage.deserialize("<#f5c542>Segel Dimensi</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac portal <status|lock|unlock|phase></white></gray>"));
    }

    private void handleAdminSpawn(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Hanya pemain yang dapat menggunakan /ac spawn.</red>"));
            return;
        }

        if (args.length < 2) {
            if (plugin.getConclaveNavigationGUI() != null) {
                plugin.getConclaveNavigationGUI().open(player);
                return;
            }
            player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/ac spawn <ZENITHAR|SOLTERRA|SYLVAMOOR|SIONS|LOBBY></white></gray>"));
            return;
        }

        String target = args[1].toUpperCase();
        if (target.equals("LOBBY") || target.equals("SPAWN")) {
            org.bukkit.Location lobby = plugin.getConfigManager().getLobbyLocation();
            if (lobby != null) {
                player.teleportAsync(lobby);
                player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <green>Dipindahkan ke <white>Lobby</white>.</green>"));
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
            } else {
                player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Titik spawn Lobby belum diatur. Gunakan <white>/ac setlobby</white>.</red>"));
            }
            return;
        }

        Optional<Region> rOpt = plugin.getRegionManager().getRegion(target);
        if (rOpt.isPresent()) {
            plugin.getRegionTeleportService().teleport(player, rOpt.get());
        } else {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Kerajaan <white><target></white> tidak valid. Pilihan: ZENITHAR, SOLTERRA, SYLVAMOOR, SIONS, LOBBY.</red>",
                    Placeholder.unparsed("target", args[1])));
        }
    }

    private void handleAdminRtp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Hanya pemain yang dapat menggunakan /ac rtp.</red>"));
            return;
        }

        if (args.length >= 2) {
            plugin.getKingdomRtpService().executeRtpTargeted(player, args[1]);
        } else {
            plugin.getKingdomRtpService().executeRtp(player);
        }
    }

    private void handleAdminEmulate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Hanya pemain yang dapat menggunakan /ac emulate.</red>"));
            return;
        }

        if (plugin.getMortalEmulationManager() == null) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <red>Sistem emulasi kerajaan belum aktif.</red>"));
            return;
        }

        if (args.length < 2) {
            String current = plugin.getMortalEmulationManager().getEmulatedKingdom(player.getUniqueId()).orElse("NONE");
            player.sendMessage(miniMessage.deserialize("<#f5c542>Admin</#f5c542> <dark_gray>·</dark_gray> <gray>Mode emulasi saat ini: <gold>" + current + "</gold></gray>"));
            player.sendMessage(miniMessage.deserialize("<gray>Penggunaan: <white>/ac emulate <ZENITHAR|SOLTERRA|SYLVAMOOR|OFF></white></gray>"));
            return;
        }

        String target = args[1].toUpperCase();
        if (target.equals("OFF") || target.equals("CLEAR") || target.equals("RESET") || target.equals("STOP")) {
            plugin.getMortalEmulationManager().clearEmulation(player);
        } else {
            plugin.getMortalEmulationManager().setEmulation(player, target);
        }
    }

    private void handleRank(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<red>Perintah /ac rank hanya dapat dijalankan oleh pemain (GUI).</red>"));
            return;
        }
        var lp = plugin.getLuckPermsHook();
        if (args.length >= 2 && args[1].equalsIgnoreCase("restore")) {
            if (lp == null || !lp.hasActiveRankTest(player.getUniqueId())) {
                player.sendMessage(miniMessage.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu tidak sedang dalam mode uji rank.</yellow>"));
                return;
            }
            lp.restoreOriginalRank(player.getUniqueId()).thenAccept(ok -> {
                if (!plugin.isEnabled()) return;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (ok) {
                        String restored = lp.getPlayerRankKey(player);
                        boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
                        player.sendMessage(miniMessage.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <green>Rank asli dipulihkan ke </green>"
                                + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(restored, hasPack)));
                    } else {
                        player.sendMessage(miniMessage.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <red>Gagal memulihkan rank asli.</red>"));
                    }
                });
            });
            return;
        }
        if (args.length >= 2) {
            if (!player.hasPermission(Permissions.ADMIN)) {
                player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Gunakan <yellow>/ac rank restore</yellow> untuk mengembalikan rank asli.</red>"));
                return;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                player.sendMessage(miniMessage.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><target></white> sedang offline.</red>",
                        Placeholder.unparsed("target", args[1])));
                return;
            }
            new com.apexsions.core.gui.admin.AdminRankSwitcherGUI(plugin, player, target, false).open();
            return;
        }
        new com.apexsions.core.gui.admin.AdminRankSwitcherGUI(plugin, player).open();
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) {
            if (sender instanceof Player p && plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().hasActiveRankTest(p.getUniqueId())) {
                if (args.length == 1) return filter(Collections.singletonList("rank"), args[0]);
                if (args.length == 2 && args[0].equalsIgnoreCase("rank")) return filter(Collections.singletonList("restore"), args[1]);
            }
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = Arrays.asList("gui", "help", "weapons", "cosmetics", "reload", "portal", "phase", "rank", "rewards", "war", "setlevel", "addxp", "setkingdom", "resetkingdom", "setlobby", "setspawn", "spawn", "rtp", "emulate", "info", "sync", "syncall", "discord", "bossbanner", "toast", "dialog", "tooltip");
            return filter(list, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("toast")) {
            return filter(Arrays.asList("task", "goal", "challenge"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("dialog")) {
            return filter(Arrays.asList("welcome", "events", "rules", "links"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("tooltip")) {
            return filter(Arrays.asList("legendary", "mythic", "secret", "boss", "arcane", "royal", "clear"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("portal") || args[0].equalsIgnoreCase("phase"))) {
            return filter(Arrays.asList("status", "lock", "unlock", "phase"), args[1]);
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("portal") || args[0].equalsIgnoreCase("phase"))) {
            if (args[1].equalsIgnoreCase("lock") || args[1].equalsIgnoreCase("unlock")) {
                return filter(Arrays.asList("nether", "end", "all"), args[2]);
            }
            if (args[1].equalsIgnoreCase("phase") || args[1].equalsIgnoreCase("set")) {
                return filter(Arrays.asList("1", "2", "3", "4"), args[2]);
            }
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("rank") || args[0].equalsIgnoreCase("setrank"))) {
            List<String> opts = new ArrayList<>();
            opts.add("restore");
            opts.addAll(PlayerResolver.completePlayerNames(sender, args[1]));
            return filter(opts, args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("war")) {
            return filter(Arrays.asList("start", "stop", "status"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("setspawn") || args[0].equalsIgnoreCase("setcapital") || args[0].equalsIgnoreCase("setkingdomspawn"))) {
            return filter(plugin.getRegionManager().getPlayableKingdomKeys(), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("tp") || args[0].equalsIgnoreCase("capital"))) {
            return filter(Arrays.asList("ZENITHAR", "SOLTERRA", "SYLVAMOOR", "SIONS", "LOBBY"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("rtp") || args[0].equalsIgnoreCase("krtp"))) {
            return filter(Arrays.asList("ZENITHAR", "SOLTERRA", "SYLVAMOOR", "WILD"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("emulate") || args[0].equalsIgnoreCase("incarnate"))) {
            return filter(Arrays.asList("ZENITHAR", "SOLTERRA", "SYLVAMOOR", "OFF"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("setlevel") || args[0].equalsIgnoreCase("addxp") || args[0].equalsIgnoreCase("setkingdom") || args[0].equalsIgnoreCase("resetkingdom") || args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("sync"))) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("war") && args[1].equalsIgnoreCase("start")) {
            return filter(plugin.getRegionManager().getPlayableKingdomKeys(), args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("war") && args[1].equalsIgnoreCase("start")) {
            return filter(plugin.getRegionManager().getPlayableKingdomKeys(), args[3]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("setkingdom")) {
            return filter(plugin.getRegionManager().getPlayableKingdomKeys(), args[2]);
        }
        return Collections.emptyList();
    }

    private List<String> filter(List<String> list, String input) {
        List<String> result = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(input.toLowerCase())) {
                result.add(s);
            }
        }
        return result;
    }
}
