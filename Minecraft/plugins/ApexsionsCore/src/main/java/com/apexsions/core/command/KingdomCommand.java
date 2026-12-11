package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
 * Handles player region & kingdom interactions (/region, /kingdom, /k, /level).
 */
public class KingdomCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public KingdomCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
            return true;
        }

        // If command is /level, open Level Rewards / Profile GUI directly
        if (label.equalsIgnoreCase("level") || label.equalsIgnoreCase("lvl") || label.equalsIgnoreCase("profile")) {
            handleKingdomInfo(player);
            return true;
        }

        if (label.equalsIgnoreCase("rewards") || label.equalsIgnoreCase("reward") || label.equalsIgnoreCase("claim")) {
            handleKingdomRewards(player);
            return true;
        }

        if (label.equalsIgnoreCase("xp") || label.equalsIgnoreCase("guide") || label.equalsIgnoreCase("xpguide") || label.equalsIgnoreCase("exp")) {
            handleKingdomXpGuide(player);
            return true;
        }

        if (args.length == 0) {
            handleKingdomMenu(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "menu":
            case "gui":
            case "nav":
                handleKingdomMenu(player);
                break;

            case "spawn":
            case "capital":
            case "ibukota":
            case "tp":
                handleKingdomTeleport(player, args);
                break;

            case "choose":
            case "select":
            case "join":
                handleKingdomChoose(player);
                break;

            case "info":
            case "profile":
            case "stats":
            case "level":
            case "lvl":
                handleKingdomInfo(player);
                break;

            case "top":
            case "leaderboard":
            case "ranking":
                plugin.getKingdomTopGUI().open(player);
                break;

            case "rewards":
            case "reward":
            case "claim":
                if (args.length > 1 && args[1].equalsIgnoreCase("admin")) {
                    if (!player.hasPermission(Permissions.ADMIN) && !player.isOp()) {
                        player.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin admin!</red>"));
                        return true;
                    }
                    player.openInventory(new com.apexsions.core.gui.admin.AdminLevelRewardListGUI(plugin, player, 1).getInventory());
                    return true;
                }
                handleKingdomRewards(player);
                break;

            case "admin":
                if (!player.hasPermission(Permissions.ADMIN) && !player.isOp()) {
                    player.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin admin!</red>"));
                    return true;
                }
                player.openInventory(new com.apexsions.core.gui.admin.AdminLevelRewardListGUI(plugin, player, 1).getInventory());
                break;

            case "xp":
            case "guide":
            case "xpguide":
            case "exp":
                handleKingdomXpGuide(player);
                break;

            case "rtp":
            case "wild":
            case "wilderness":
            case "krtp":
                plugin.getKingdomRtpService().executeRtp(player);
                break;

            case "setking":
                handleSetKing(sender, args);
                break;

            case "unsetking":
            case "removeking":
            case "clearking":
                handleUnsetKing(sender, args);
                break;

            case "setspawn":
            case "setcapital":
                if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
                    sender.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin untuk mengatur titik spawn kerajaan!</red>"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/kingdom setspawn <ZENITHAR|SOLTERRA|SYLVAMOOR></yellow></red>"));
                    return true;
                }
                player.performCommand("ac setspawn " + args[1]);
                break;

            default:
                sender.sendMessage(miniMessage.deserialize("<#f5c542>Perintah Kerajaan Apexsions</#f5c542>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom</yellow> <gray>- Menu navigasi kerajaan (Ibukota & RTP)</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom spawn</yellow> <gray>- Teleport ke ibukota kerajaan</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom rtp</yellow> <gray>- Teleport acak di wilayah kerajaan</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom choose</yellow> <gray>- Pilih kerajaan (Zenithar / Solterra / Sylvamoor)</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom info</yellow> <gray>- Lihat profil kerajaan & progres level</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom top</yellow> <gray>- Peringkat kerajaan & pemain</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom rewards</yellow> <gray>- Klaim hadiah level 1-100</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/kingdom xp</yellow> <gray>- Panduan sumber XP</gray>"));
                sender.sendMessage(miniMessage.deserialize("<yellow>/level</yellow> <gray>- Pintasan cepat profil & level</gray>"));
                if (sender.hasPermission(Permissions.ADMIN)) {
                    sender.sendMessage(miniMessage.deserialize("<gold>/kingdom setspawn <kingdom></gold> <gray>- Atur titik spawn ibukota</gray>"));
                    sender.sendMessage(miniMessage.deserialize("<gold>/kingdom setking <kingdom> <player></gold> <gray>- Angkat Raja kerajaan</gray>"));
                    sender.sendMessage(miniMessage.deserialize("<gold>/kingdom unsetking <kingdom></gold> <gray>- Cabut gelar Raja kerajaan</gray>"));
                }
                break;
        }

        return true;
    }

    private void handleUnsetKing(CommandSender sender, String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
            sender.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin untuk mencabut gelar Raja!</red>"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/kingdom unsetking <kingdom></yellow></red>"));
            return;
        }

        String kingdomInput = args[1].toUpperCase(Locale.ROOT);
        if (kingdomInput.equals("SIONS")) {
            sender.sendMessage(miniMessage.deserialize("<red>SIONS adalah reruntuhan terlarang kuno (Terra Interdicta), bukan kerajaan berdaulat aktif!</red>"));
            return;
        }

        if (!plugin.getRegionManager().isPlayableKingdom(kingdomInput)) {
            sender.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + kingdomInput + "</yellow> tidak ditemukan! Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        Optional<Region> regionOpt = plugin.getRegionManager().getRegion(kingdomInput);
        if (regionOpt.isEmpty()) {
            sender.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + kingdomInput + "</yellow> tidak ditemukan! Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        String previousKing = plugin.getConfigManager().getKingdomKing(kingdomInput);
        plugin.getConfigManager().setKingdomKing(kingdomInput, "Belum Ditunjuk");

        sender.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <green>Status Raja kerajaan <gold>" + regionOpt.get().getDisplayName() + "</gold> berhasil dicabut.</green>"));
        if (!previousKing.isEmpty() && !previousKing.equalsIgnoreCase("Belum Ditunjuk") && !previousKing.equalsIgnoreCase("Belum Ada Raja")) {
            Player prevPlayer = org.bukkit.Bukkit.getPlayer(previousKing);
            if (prevPlayer != null && prevPlayer.isOnline()) {
                plugin.getTitleManager().unequipTitle(prevPlayer);
                prevPlayer.displayName(net.kyori.adventure.text.Component.text(prevPlayer.getName()));
                prevPlayer.customName(net.kyori.adventure.text.Component.text(prevPlayer.getName()));
                prevPlayer.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <yellow>Gelar Raja kerajaanmu telah dicabut oleh admin.</yellow>"));
            }
        }

        // Sweep ONLY monarch titles belonging to this kingdom (never strip regular kingdom titles like Pedang Zenithar)
        String monarchTitleId = "raja_" + kingdomInput.toLowerCase(Locale.ROOT);
        for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
            plugin.getPlayerDataService().getCached(online.getUniqueId()).ifPresent(d -> {
                String active = d.getActiveTitle();
                if (active != null) {
                    String lower = active.toLowerCase(Locale.ROOT);
                    if (lower.equals(monarchTitleId) || lower.contains("raja " + kingdomInput.toLowerCase(Locale.ROOT)) || lower.equals("monarch")) {
                        plugin.getTitleManager().unequipTitle(online);
                        if (plugin.getNameplateManager() != null) {
                            plugin.getNameplateManager().refreshPlayer(online);
                        }
                    }
                }
            });
        }
    }

    private void handleSetKing(CommandSender sender, String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN) && !sender.isOp()) {
            sender.sendMessage(miniMessage.deserialize("<red>Anda tidak memiliki izin untuk mengangkat Raja kerajaan!</red>"));
            return;
        }

        if (args.length < 3) {
            sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/kingdom setking <kingdom> <player></yellow></red>"));
            return;
        }

        String kingdomInput = args[1].toUpperCase(Locale.ROOT);
        if (kingdomInput.equals("SIONS")) {
            sender.sendMessage(miniMessage.deserialize("<red>Kekaisaran Sions telah runtuh berabad-abad silam! Tidak ada gelar Raja yang dapat dinobatkan untuk SIONS. Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        if (!plugin.getRegionManager().isPlayableKingdom(kingdomInput)) {
            sender.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + kingdomInput + "</yellow> tidak ditemukan! Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        Optional<Region> regionOpt = plugin.getRegionManager().getRegion(kingdomInput);
        if (regionOpt.isEmpty()) {
            sender.sendMessage(miniMessage.deserialize("<red>Kerajaan <yellow>" + kingdomInput + "</yellow> tidak ditemukan! Pilih: ZENITHAR, SOLTERRA, atau SYLVAMOOR.</red>"));
            return;
        }

        String targetName = args[2];
        plugin.getConfigManager().setKingdomKing(kingdomInput, targetName);

        Player targetPlayer = org.bukkit.Bukkit.getPlayer(targetName);
        if (targetPlayer != null) {
            plugin.getPlayerDataService().updateRegion(targetPlayer.getUniqueId(), regionOpt.get().getId());
            
            // Auto-equip Kingdom Monarch Title
            String titleId = "raja_" + kingdomInput.toLowerCase();
            plugin.getTitleManager().getTitle(titleId).ifPresent(t -> {
                plugin.getTitleManager().equipTitle(targetPlayer, t);
            });

            targetPlayer.showTitle(net.kyori.adventure.title.Title.title(
                    miniMessage.deserialize("<#f5c542><bold>Penobatan Raja</bold></#f5c542>"),
                    miniMessage.deserialize("<gray>Kamu resmi memimpin </gray>" + regionOpt.get().getDisplayName()),
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(300), java.time.Duration.ofMillis(3000), java.time.Duration.ofMillis(800))
            ));
        }

        sender.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <green><white><target></white> resmi diangkat sebagai Raja <gold>" + regionOpt.get().getDisplayName() + "</gold>.</green>",
                Placeholder.unparsed("target", targetName)));

        // Clean Modern Proclamation
        org.bukkit.Bukkit.broadcast(miniMessage.deserialize(
                "<#f5c542>Penobatan Raja</#f5c542> <dark_gray>·</dark_gray> <white><bold><target></bold></white> <gray>resmi memimpin </gray>" + regionOpt.get().getDisplayName() + "<gray>.</gray>",
                Placeholder.unparsed("target", targetName)
        ));

        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
    }

    private void handleKingdomMenu(Player player) {
        if (!player.hasPermission(Permissions.COMMAND_REGION)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk perintah kerajaan.</red>"));
            return;
        }

        if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player)) {
            if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(player.getUniqueId())) {
                plugin.getKingdomNavigationGUI().open(player);
                return;
            }
            if (plugin.getConclaveNavigationGUI() != null) {
                plugin.getConclaveNavigationGUI().open(player);
                return;
            }
        }

        Optional<PlayerData> dataOpt = plugin.getPlayerDataService().getCached(player.getUniqueId());
        if (dataOpt.isEmpty() || !dataOpt.get().hasRegion()) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <gray>Kamu belum memilih kerajaan. Membuka menu pemilihan...</gray>"));
            plugin.getRegionSelectionGUI().open(player);
            return;
        }

        plugin.getKingdomNavigationGUI().open(player);
    }

    private void handleKingdomTeleport(Player player, String[] args) {
        if (!player.hasPermission(Permissions.COMMAND_REGION)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk teleport ke kerajaan.</red>"));
            return;
        }

        if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player)) {
            // Explicit target provided: /k spawn <kingdom|lobby>
            if (args.length > 1) {
                String target = args[1].toUpperCase();
                if (target.equalsIgnoreCase("LOBBY") || target.equalsIgnoreCase("SPAWN")) {
                    org.bukkit.Location lobby = plugin.getConfigManager().getLobbyLocation();
                    if (lobby != null) {
                        player.teleportAsync(lobby);
                        player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Dipindahkan ke <white>Lobby</white>.</green>"));
                        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
                    } else {
                        player.sendMessage(miniMessage.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Titik spawn Lobby belum diatur. Gunakan <white>/ac setlobby</white>.</red>"));
                    }
                    return;
                }
                Optional<Region> rOpt = plugin.getRegionManager().getRegion(target);
                if (rOpt.isPresent()) {
                    plugin.getRegionTeleportService().teleport(player, rOpt.get());
                    return;
                } else {
                    player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kerajaan <white><target></white> tidak ditemukan. Pilihan: ZENITHAR, SOLTERRA, SYLVAMOOR, SIONS, LOBBY.</red>",
                            Placeholder.unparsed("target", args[1])));
                    return;
                }
            }

            // Check if emulating a mortal kingdom
            if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(player.getUniqueId())) {
                String emulated = plugin.getMortalEmulationManager().getEmulatedKingdom(player.getUniqueId()).orElse("ZENITHAR");
                Optional<Region> emuReg = plugin.getRegionManager().getRegion(emulated);
                if (emuReg.isPresent()) {
                    plugin.getRegionTeleportService().teleport(player, emuReg.get());
                    return;
                }
            }

            // Otherwise, open Conclave portal
            if (plugin.getConclaveNavigationGUI() != null) {
                plugin.getConclaveNavigationGUI().open(player);
                return;
            }
        }

        Optional<PlayerData> dataOpt = plugin.getPlayerDataService().getCached(player.getUniqueId());
        if (dataOpt.isEmpty() || !dataOpt.get().hasRegion()) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <gray>Kamu belum memilih kerajaan. Membuka menu pemilihan...</gray>"));
            plugin.getRegionSelectionGUI().open(player);
            return;
        }

        UUID regionId = dataOpt.get().getRegionId();
        Optional<Region> regionOpt = plugin.getRegionManager().getRegion(regionId);
        if (regionOpt.isEmpty()) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kerajaan yang terdaftar untukmu tidak ditemukan.</red>"));
            return;
        }

        plugin.getRegionTeleportService().teleport(player, regionOpt.get());
    }

    private void handleKingdomChoose(Player player) {
        if (!player.hasPermission(Permissions.COMMAND_REGION)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk memilih kerajaan.</red>"));
            return;
        }

        if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player)) {
            player.sendMessage(miniMessage.deserialize(
                    "<aqua>Aetherion Conclave</aqua> <dark_gray>·</dark_gray> <gray>Staf pengawas <aqua>Aetherion</aqua> tidak terikat ke kerajaan pemain (Zenithar, Solterra, Sylvamoor).</gray>"
            ));
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
            return;
        }

        plugin.getRegionSelectionGUI().open(player);
    }

    private void handleKingdomInfo(Player player) {
        if (!player.hasPermission(Permissions.COMMAND_LEVEL)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk melihat profil kerajaan.</red>"));
            return;
        }

        plugin.getKingdomProfileGUI().open(player);
    }

    private void handleKingdomRewards(Player player) {
        if (!player.hasPermission(Permissions.COMMAND_LEVEL)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk melihat hadiah level.</red>"));
            return;
        }

        plugin.getLevelRewardsGUI().open(player, 1);
    }

    private void handleKingdomXpGuide(Player player) {
        if (!player.hasPermission(Permissions.COMMAND_LEVEL)) {
            player.sendMessage(miniMessage.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin untuk melihat panduan XP.</red>"));
            return;
        }

        plugin.getXpGuideGUI().open(player);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>(Arrays.asList("menu", "spawn", "capital", "ibukota", "choose", "info", "top", "profile", "rewards", "claim", "xp", "guide", "level", "rtp", "wild", "wilderness"));
            if (sender.hasPermission(Permissions.ADMIN)) {
                list.add("admin");
                list.add("setspawn");
                list.add("setcapital");
                list.add("setking");
                list.add("unsetking");
                list.add("removeking");
            }
            List<String> result = new ArrayList<>();
            for (String s : list) {
                if (s.toLowerCase().startsWith(args[0].toLowerCase())) {
                    result.add(s);
                }
            }
            return result;
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("setking") || args[0].equalsIgnoreCase("unsetking") || args[0].equalsIgnoreCase("removeking") || args[0].equalsIgnoreCase("setspawn") || args[0].equalsIgnoreCase("setcapital"))) {
            return Arrays.asList("ZENITHAR", "SOLTERRA", "SYLVAMOOR");
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("capital") || args[0].equalsIgnoreCase("ibukota") || args[0].equalsIgnoreCase("tp"))) {
            if (sender instanceof Player p && ((plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(p)) || p.hasPermission(Permissions.ADMIN))) {
                return Arrays.asList("ZENITHAR", "SOLTERRA", "SYLVAMOOR", "SIONS", "LOBBY");
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("rewards") || args[0].equalsIgnoreCase("reward"))) {
            if (sender.hasPermission(Permissions.ADMIN)) {
                return Collections.singletonList("admin");
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("setking")) {
            return null; // suggest online players
        }
        return Collections.emptyList();
    }
}
