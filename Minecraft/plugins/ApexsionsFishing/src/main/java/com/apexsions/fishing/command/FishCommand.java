package com.apexsions.fishing.command;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.BaitShopGUI;
import com.apexsions.fishing.gui.FishGuttingGUI;
import com.apexsions.fishing.gui.FishScalesGUI;
import com.apexsions.fishing.gui.FishSellGUI;
import com.apexsions.fishing.gui.FishingBobberGUI;
import com.apexsions.fishing.gui.FishingBountyGUI;
import com.apexsions.fishing.gui.FishingDeliveryGUI;
import com.apexsions.fishing.gui.FishingGearGUI;
import com.apexsions.fishing.gui.FishingSkillsGUI;
import com.apexsions.fishing.gui.FishingTrapGUI;
import com.apexsions.fishing.gui.FishingVaultGUI;
import com.apexsions.fishing.gui.RodAugmentGUI;
import com.apexsions.fishing.gui.RodShopGUI;
import com.apexsions.fishing.gui.VaultShopGUI;
import com.apexsions.fishing.gui.admin.AdminRodCreatorGUI;
import com.apexsions.fishing.gui.admin.FishingAdminHubGUI;
import com.apexsions.fishing.gui.admin.FishingZoneListGUI;
import com.apexsions.fishing.gui.profile.FishingJournalGUI;
import com.apexsions.fishing.gui.profile.FishingLeaderboardGUI;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.integration.WorldEditHook;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.FishingGearService;
import com.apexsions.fishing.service.FishingSpotService;
import com.apexsions.fishing.service.FishingSurgeService;
import com.apexsions.fishing.util.PlayerResolver;
import com.sk89q.worldedit.IncompleteRegionException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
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
import java.util.Locale;
import java.util.Map;

/**
 * Command handler for /fish and /vault.
 * Supports console execution for admin commands (/fish give, /fish bait give|set|take, /fish reload),
 * escapes all user-supplied arguments with Placeholder.unparsed, enforces vault permission,
 * and provides accurate page-number tab completion for /vault.
 */
public class FishCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishCommand(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // Direct /autofish or /togglefish shortcut (player-only)
        if (isAutoFishCommand(command, label)) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.prefixedMessage("<red>Perintah /autofish hanya dapat dijalankan oleh pemain.</red>"));
                return true;
            }
            if (!player.hasPermission("apexsions.fishing.use")) {
                sendNoPermission(player);
                return true;
            }
            handleToggleAutoFish(player, args.length > 0 ? args[0] : null);
            return true;
        }

        // Direct /vault or /fvault shortcut (player-only)
        if (isVaultCommand(command, label)) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.prefixedMessage("<red>Perintah /vault hanya dapat dijalankan oleh pemain.</red>"));
                return true;
            }
            if (!player.hasPermission("apexsions.fishing.vault")) {
                sendNoPermission(player);
                return true;
            }
            openOwnVault(player, args.length > 0 ? args[0] : null);
            return true;
        }

        // Console-capable admin & event subcommands: reload, give, bait give|set|take, surge, derby
        if (args.length > 0) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "reload" -> {
                    handleReload(sender);
                    return true;
                }
                case "give" -> {
                    handleGiveRod(sender, args);
                    return true;
                }
                case "bait", "umpan" -> {
                    if (args.length >= 2 && isBaitAdminAction(args[1])) {
                        handleBaitAdmin(sender, args);
                        return true;
                    }
                }
                case "bobber", "bobbers", "pelampung", "lure" -> {
                    if (args.length >= 2 && (args[1].equalsIgnoreCase("give") || args[1].equalsIgnoreCase("unlock"))) {
                        handleBobberGive(sender, args);
                        return true;
                    }
                }
                case "surge", "frenzy" -> {
                    handleSurgeCommand(sender, args);
                    return true;
                }
                case "derby", "lomba", "turnamen" -> {
                    handleDerbyCommand(sender, args);
                    return true;
                }
                case "entropy" -> {
                    if (args.length >= 2 && (args[1].equalsIgnoreCase("give") || args[1].equalsIgnoreCase("set"))) {
                        handleEntropyAdmin(sender, args);
                        return true;
                    }
                }
                case "chum", "spot" -> {
                    handleChumCommand(sender, args);
                    return true;
                }
                case "gear" -> {
                    if (args.length >= 2 && args[1].equalsIgnoreCase("give")) {
                        handleGearGive(sender, args);
                        return true;
                    }
                }
                default -> {}
            }
        }

        // Remaining subcommands require a Player sender (GUI/teleport/WorldEdit)
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Dari konsol gunakan: <white>/fish give <pemain> <rod_id></white>, <white>/fish bait <give|set|take> <pemain> <jumlah></white>, <white>/fish bobber give <pemain> <bobber_id></white>, <white>/fish chum give <pemain> <lucky_chum|frenzy_chum|abyssal_chum> [jumlah]</white>, <white>/fish surge start <menit> [pemain]</white>, <white>/fish derby start [menit]</white>, atau <white>/fish reload</white>.</yellow>"));
            return true;
        }

        if (args.length == 0) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu", "profile", "hub" -> {
                new FishingProfileGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "kiosk", "kios", "dermaga", "booth" -> {
                boolean opened = false;
                try {
                    if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable() && plugin.getKioskProvider() != null) {
                        opened = com.apexsions.core.api.ApexsionsCoreProvider.get()
                                .openWorldKiosk(player, plugin.getKioskProvider());
                    }
                } catch (Throwable ignored) {}
                if (!opened) {
                    new FishingProfileGUI(plugin, player).open();
                }
            }
            case "vault", "brankas" -> {
                if (!player.hasPermission("apexsions.fishing.vault")) {
                    sendNoPermission(player);
                    return true;
                }
                if (args.length >= 2 && player.hasPermission("apexsions.fishing.admin")) {
                    Player target = PlayerResolver.resolveOnline(args[1]);
                    if (target != null && !target.getUniqueId().equals(player.getUniqueId())) {
                        int page = parsePageOrDefault(args.length >= 3 ? args[2] : null, 1);
                        if (new FishingVaultGUI(plugin, player, target.getUniqueId(), target.getName(), page, true).open()) {
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<gold>Membuka brankas milik <yellow><target></yellow> (Mode Admin).</gold>",
                                    Placeholder.unparsed("target", target.getName())
                            ));
                        }
                        return true;
                    }
                }
                openOwnVault(player, args.length >= 2 ? args[1] : null);
            }
            case "vaultshop", "belibrankas" -> {
                new VaultShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "shop", "toko" -> {
                new RodShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "sell", "jual" -> {
                new FishSellGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "scales", "timbang", "evaluator" -> {
                new FishScalesGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_PLACE, 0.7f, 1.3f);
            }
            case "gut", "potong", "entropy" -> {
                new FishGuttingGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.15f);
            }
            case "augment", "augments", "socket" -> {
                new RodAugmentGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
            }
            case "top", "leaderboard", "peringkat" -> {
                new FishingLeaderboardGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "journal", "pedia", "jurnal" -> {
                new FishingJournalGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
            }
            case "bait", "umpan" -> {
                new BaitShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "bounty", "bounties", "orders", "pesanan", "misi" -> {
                new FishingBountyGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
            }
            case "bobber", "bobbers", "pelampung", "lure" -> {
                new FishingBobberGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            }
            case "skills", "skill", "keahlian" -> {
                new FishingSkillsGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.85f, 1.2f);
            }
            case "delivery", "deliver", "prime", "primadona", "kontrak" -> {
                new FishingDeliveryGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
            }
            case "gear", "radar", "fishfinder", "armor" -> {
                new FishingGearGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
            }
            case "trap", "traps", "perangkap" -> {
                new FishingTrapGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_BARREL_OPEN, 0.85f, 1.1f);
            }
            case "totem" -> {
                if (plugin.getTotemService() != null) {
                    plugin.getTotemService().showTotemGuideDialog(player);
                }
            }
            case "guide", "panduan", "tutorial", "codex" -> {
                if (plugin.getGuideService() != null) {
                    if (args.length >= 2) {
                        try {
                            int ch = Integer.parseInt(args[1]);
                            plugin.getGuideService().openChapter(player, ch);
                        } catch (NumberFormatException ignored) {
                            plugin.getGuideService().openGuideMenu(player);
                        }
                    } else {
                        plugin.getGuideService().openGuideMenu(player);
                    }
                }
            }
            case "toggle", "auto", "autofish", "afk" ->
                    handleToggleAutoFish(player, args.length >= 2 ? args[1] : null);
            case "trash", "sampah", "autotrash" -> {
                boolean next = plugin.getAfkFishingService().toggleAutoTrashJunk(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<gray>Auto-Buang Sampah sekarang:</gray> "
                        + (next ? "<green><bold>AKTIF</bold></green>" : "<red><bold>NONAKTIF</bold></red>")));
            }
            case "autosell", "jualotomatis" -> {
                if (!plugin.getAfkFishingService().canAutoSellOverflow(player)) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Fitur Auto-Sell saat Penuh khusus Rank <#f59e0b><bold>Sovereign+</bold></#f59e0b>.</red>"));
                    return true;
                }
                boolean next = plugin.getAfkFishingService().toggleAutoSellOverflow(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<gray>Auto-Sell saat Penuh sekarang:</gray> "
                        + (next ? "<green><bold>AKTIF</bold></green> <gray>(Legendary/Secret tetap dilindungi)</gray>" : "<red><bold>NONAKTIF</bold></red>")));
            }
            case "admin" -> {
                if (!player.hasPermission("apexsions.fishing.admin")) {
                    sendNoPermission(player);
                    return true;
                }
                new FishingAdminHubGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "creator", "create" -> {
                if (!player.hasPermission("apexsions.fishing.admin")) {
                    sendNoPermission(player);
                    return true;
                }
                new AdminRodCreatorGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "zone", "area", "zonamancing" -> handleZoneCommand(player, args);
            default -> player.sendMessage(plugin.prefixedMessage("<yellow>Perintah tidak dikenal. Ketik <gold>/fish</gold> untuk membuka menu utama.</yellow>"));
        }
        return true;
    }

    private void openOwnVault(Player player, @Nullable String rawPage) {
        int requestedPage = parsePageOrDefault(rawPage, 1);
        int maxPages = plugin.getMaxVaultPages();
        PlayerVaultData data = plugin.getVaultStorageManager().getVaultData(player.getUniqueId());
        int unlocked = Math.min(data.getUnlockedPages(), maxPages);

        if (rawPage != null && requestedPage > unlocked) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.configMessage(
                    "vault-not-unlocked",
                    "<red>Halaman brankas ini belum terbuka. Beli ekspansi di <yellow>/fish vaultshop</yellow>.</red>"
            ));
            return;
        }
        int safePage = Math.max(1, Math.min(requestedPage, unlocked));
        if (new FishingVaultGUI(plugin, player, safePage).open()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        plugin.reloadConfig();
        plugin.getShopConfigManager().reload();
        plugin.getLootGenerator().reload();
        plugin.getRodManager().reload();
        plugin.getZoneManager().reload();
        plugin.getVaultStorageManager().refreshLeaderboardAsync();
        sender.sendMessage(plugin.prefixedMessage("<green>Seluruh konfigurasi ApexsionsFishing berhasil dimuat ulang.</green>"));
    }

    private void handleGiveRod(CommandSender sender, String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish give <pemain> <rod_id></red>"));
            return;
        }
        Player target = PlayerResolver.resolveOnline(args[1]);
        if (target == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<name>' tidak ditemukan atau sedang offline.</red>",
                    Placeholder.unparsed("name", args[1])
            ));
            return;
        }
        String rodId = args[2].toLowerCase(Locale.ROOT);
        ItemStack rod = plugin.getRodManager().createRodById(rodId);
        if (rod == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pancingan dengan ID '<id>' tidak terdaftar di rods.yml.</red>",
                    Placeholder.unparsed("id", rodId)
            ));
            return;
        }

        Map<Integer, ItemStack> overflow = target.getInventory().addItem(rod);
        for (ItemStack leftover : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), leftover);
        }

        Component displayName = (rod.getItemMeta() != null && rod.getItemMeta().hasDisplayName() && rod.getItemMeta().displayName() != null)
                ? rod.getItemMeta().displayName()
                : Component.text(rodId);

        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Berhasil memberikan pancingan <yellow><id></yellow> kepada <white><target></white>.</green>",
                Placeholder.unparsed("id", rodId),
                Placeholder.unparsed("target", target.getName())
        ));
        target.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Anda menerima pancingan </green><rod><green> dari Admin.</green>",
                Placeholder.component("rod", displayName)
        ));
    }

    private void handleBaitAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish bait <give|set|take> <pemain> <jumlah></red>"));
            return;
        }
        Player target = PlayerResolver.resolveOnline(args[2]);
        if (target == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<name>' tidak ditemukan atau sedang offline.</red>",
                    Placeholder.unparsed("name", args[2])
            ));
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(plugin.prefixedMessage("<red>Jumlah harus berupa angka bulat yang valid.</red>"));
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        if ((action.equals("give") || action.equals("take")) && amount <= 0) {
            sender.sendMessage(plugin.prefixedMessage("<red>Jumlah harus lebih besar dari 0.</red>"));
            return;
        }
        if (action.equals("set") && amount < 0) {
            sender.sendMessage(plugin.prefixedMessage("<red>Jumlah tidak boleh negatif.</red>"));
            return;
        }

        var stats = plugin.getVaultStorage().getStats(target.getUniqueId());
        switch (action) {
            case "give" -> {
                stats.addVirtualBait(amount);
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<green>Berhasil memberikan <gold>" + String.format("%,d", amount)
                                + " kuota umpan</gold> kepada <white><target></white>.</green>",
                        Placeholder.unparsed("target", target.getName())
                ));
                target.sendMessage(plugin.prefixedMessage("<green>Anda menerima <gold>" + String.format("%,d", amount)
                        + " kuota umpan virtual</gold> dari Admin.</green>"));
            }
            case "set" -> {
                stats.setVirtualBait(amount);
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<green>Saldo umpan <white><target></white> diatur menjadi <gold>"
                                + String.format("%,d", amount) + " kuota</gold>.</green>",
                        Placeholder.unparsed("target", target.getName())
                ));
            }
            case "take" -> {
                stats.setVirtualBait(Math.max(0, stats.getVirtualBait() - amount));
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<green>Berhasil mengurangi <gold>" + String.format("%,d", amount)
                                + " kuota umpan</gold> dari <white><target></white>.</green>",
                        Placeholder.unparsed("target", target.getName())
                ));
            }
            default -> {
                sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish bait <give|set|take> <pemain> <jumlah></red>"));
                return;
            }
        }
        plugin.getVaultStorage().savePlayerData(target.getUniqueId());
    }

    private void handleBobberGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish bobber give <pemain> <bobber_id></red>"));
            return;
        }
        BobberCosmetic bobber = BobberCosmetic.fromId(args[3]);
        if (bobber == null) {
            StringBuilder ids = new StringBuilder();
            for (BobberCosmetic c : BobberCosmetic.values()) {
                if (!ids.isEmpty()) ids.append(", ");
                ids.append(c.getId());
            }
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Bobber '<id>' tidak dikenal. ID valid: <yellow>" + ids + "</yellow>.</red>",
                    Placeholder.unparsed("id", args[3])
            ));
            return;
        }

        Player online = PlayerResolver.resolveOnline(args[2]);
        OfflinePlayer target = online != null ? online : PlayerResolver.resolveOffline(args[2]);
        if (target == null || target.getUniqueId() == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<name>' tidak ditemukan.</red>",
                    Placeholder.unparsed("name", args[2])
            ));
            return;
        }

        var stats = plugin.getVaultStorage().getStats(target.getUniqueId());
        stats.unlockBobber(bobber.getId());
        plugin.getVaultStorage().savePlayerData(target.getUniqueId());

        String targetName = target.getName() != null ? target.getName() : args[2];
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Berhasil membuka pelampung </green><bobber><green> untuk <white><target></white>.</green>",
                Placeholder.component("bobber", mm.deserialize(bobber.getDisplayName())),
                Placeholder.unparsed("target", targetName)
        ));

        if (online != null && online.isOnline()) {
            online.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<green>Pelampung </green><bobber><green> kini terbuka di koleksimu! Pasang lewat <yellow>/fish bobber</yellow>.</green>",
                    Placeholder.component("bobber", mm.deserialize(bobber.getDisplayName()))
            ));
            if (online.getLocation() != null) {
                online.playSound(online.getLocation(), "minecraft:ui.toast.challenge_complete", 0.9f, 1.25f);
            }
        }
    }

    private void handleZoneCommand(Player player, String[] args) {
        if (!player.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(player);
            return;
        }

        if (args.length < 2) {
            sendZoneHelp(player);
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "gui", "menu" -> {
                new FishingZoneListGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case "wand" -> {
                if (!WorldEditHook.isAvailable()) {
                    player.sendMessage(plugin.prefixedMessage("<red>Plugin WorldEdit tidak terpasang di server.</red>"));
                    return;
                }
                player.performCommand("/wand");
                player.sendMessage(plugin.prefixedMessage("<yellow>Tentukan Pos 1 (Klik Kiri) dan Pos 2 (Klik Kanan), lalu jalankan <white>/fish zone create <nama></white>.</yellow>"));
            }
            case "list", "daftar" -> {
                var zones = plugin.getZoneManager().getAllZones();
                if (zones.isEmpty()) {
                    player.sendMessage(plugin.prefixedMessage("<yellow>Belum ada zona memancing. Buat dengan <gold>/fish zone create <nama></gold>.</yellow>"));
                    return;
                }
                player.sendMessage(plugin.prefixedMessage("<#38bdf8><bold>Daftar Zona Memancing (" + zones.size() + ")</bold></#38bdf8>"));
                for (FishingZone z : zones) {
                    player.sendMessage(mm.deserialize(
                            "<gold>-</gold> <yellow><bold><zname></bold></yellow> <gray>(<world>: "
                                    + z.getMinX() + "," + z.getMinY() + "," + z.getMinZ() + " s/d "
                                    + z.getMaxX() + "," + z.getMaxY() + "," + z.getMaxZ() + ")</gray><newline>"
                                    + "  <gray>AFK: " + (z.isAfkAllowed() ? "<green>Ya</green>" : "<red>Tidak</red>")
                                    + " | Rate: <yellow>x" + z.getRateMultiplier() + "</yellow>"
                                    + " | Rarity: <gold>x" + z.getRarityMultiplier() + "</gold>"
                                    + " | Weight: <aqua>x" + z.getWeightMultiplier() + "</aqua></gray>",
                            Placeholder.unparsed("zname", z.getName()),
                            Placeholder.unparsed("world", z.getWorldName())
                    ));
                }
            }
            case "create", "buat" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish zone create <nama> [rate_mult] [rarity_mult]</red>"));
                    return;
                }
                if (!WorldEditHook.isAvailable()) {
                    player.sendMessage(plugin.prefixedMessage("<red>Plugin WorldEdit tidak ditemukan di server.</red>"));
                    return;
                }
                String name = args[2].toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9_-]", "_");
                if (name.isBlank()) {
                    player.sendMessage(plugin.prefixedMessage("<red>Nama zona tidak valid.</red>"));
                    return;
                }
                if (plugin.getZoneManager().getZone(name) != null) {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Zona '<zname>' sudah ada. Hapus dulu via <yellow>/fish zone delete <zname></yellow>.</red>",
                            Placeholder.unparsed("zname", name)
                    ));
                    return;
                }

                WorldEditHook.SelectionBounds sel;
                try {
                    sel = WorldEditHook.getPlayerSelection(player);
                } catch (IncompleteRegionException e) {
                    player.sendMessage(plugin.prefixedMessage("<red>Seleksi WorldEdit belum lengkap. Tentukan Pos 1 dan Pos 2 dengan //wand terlebih dahulu.</red>"));
                    return;
                }

                if (sel == null) {
                    player.sendMessage(plugin.prefixedMessage("<red>Anda belum menentukan area seleksi WorldEdit. Gunakan //wand terlebih dahulu.</red>"));
                    return;
                }

                double rateMult = 1.5;
                double rarityMult = 1.5;
                if (args.length >= 4) {
                    try { rateMult = Double.parseDouble(args[3]); } catch (NumberFormatException ignored) {}
                }
                if (args.length >= 5) {
                    try { rarityMult = Double.parseDouble(args[4]); } catch (NumberFormatException ignored) {}
                }

                plugin.getZoneManager().createZone(
                        name,
                        "<#38bdf8>" + name + "</#38bdf8>",
                        sel.worldName(),
                        sel.minX(), sel.minY(), sel.minZ(),
                        sel.maxX(), sel.maxY(), sel.maxZ(),
                        true,
                        rateMult,
                        rarityMult,
                        1.2,
                        1.5
                );

                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
                player.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<green>Zona <white><bold><zname></bold></white> berhasil dibuat di <aqua><world></aqua> "
                                + "(<gold>" + String.format("%,d", sel.getVolume()) + " blok</gold>, "
                                + "<yellow>Rate x" + Math.max(1.0, rateMult) + "</yellow>, <gold>Rarity x" + Math.max(1.0, rarityMult) + "</gold>).</green>",
                        Placeholder.unparsed("zname", name),
                        Placeholder.unparsed("world", sel.worldName())
                ));
            }
            case "delete", "hapus", "remove" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish zone delete <nama></red>"));
                    return;
                }
                String name = args[2].toLowerCase(Locale.ROOT).trim();
                boolean removed = plugin.getZoneManager().deleteZone(name);
                if (removed) {
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<green>Zona memancing <yellow><zname></yellow> berhasil dihapus.</green>",
                            Placeholder.unparsed("zname", name)
                    ));
                } else {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Zona '<zname>' tidak ditemukan.</red>",
                            Placeholder.unparsed("zname", name)
                    ));
                }
            }
            case "info" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish zone info <nama></red>"));
                    return;
                }
                FishingZone zone = plugin.getZoneManager().getZone(args[2]);
                if (zone == null) {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Zona '<zname>' tidak ditemukan.</red>",
                            Placeholder.unparsed("zname", args[2])
                    ));
                    return;
                }
                player.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<#38bdf8><bold>Info Zona: <zname></bold></#38bdf8><newline>"
                                + "<gray>Display:</gray> <zdisplay><newline>"
                                + "<gray>Dunia:</gray> <yellow><world></yellow><newline>"
                                + "<gray>Batas:</gray> <aqua>(" + zone.getMinX() + "," + zone.getMinY() + "," + zone.getMinZ()
                                + ") s/d (" + zone.getMaxX() + "," + zone.getMaxY() + "," + zone.getMaxZ() + ")</aqua><newline>"
                                + "<gray>Volume:</gray> <gold>" + String.format("%,d", zone.getVolume()) + " blok</gold><newline>"
                                + "<gray>Izin AFK:</gray> " + (zone.isAfkAllowed() ? "<green>Diizinkan</green>" : "<red>Dilarang</red>") + "<newline>"
                                + "<gray>Rate: <yellow>x" + zone.getRateMultiplier() + "</yellow> | Rarity: <gold>x" + zone.getRarityMultiplier()
                                + "</gold> | Weight: <aqua>x" + zone.getWeightMultiplier() + "</aqua> | XP: <light_purple>x" + zone.getXpMultiplier() + "</light_purple></gray>",
                        Placeholder.unparsed("zname", zone.getName()),
                        Placeholder.component("zdisplay", mm.deserialize(zone.getDisplayName())),
                        Placeholder.unparsed("world", zone.getWorldName())
                ));
            }
            case "tp", "teleport" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish zone tp <nama></red>"));
                    return;
                }
                FishingZone zone = plugin.getZoneManager().getZone(args[2]);
                if (zone == null) {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Zona '<zname>' tidak ditemukan.</red>",
                            Placeholder.unparsed("zname", args[2])
                    ));
                    return;
                }
                Location center = zone.getCenter(Bukkit.getServer());
                if (center != null) {
                    player.teleport(center);
                    player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<green>Berpindah ke tengah zona <yellow><zname></yellow>.</green>",
                            Placeholder.unparsed("zname", zone.getName())
                    ));
                } else {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Dunia '<world>' sedang tidak aktif.</red>",
                            Placeholder.unparsed("world", zone.getWorldName())
                    ));
                }
            }
            case "set" -> {
                if (args.length < 5) {
                    player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: /fish zone set <nama> <rate|rarity|weight|xp|afk> <nilai></red>"));
                    return;
                }
                FishingZone zone = plugin.getZoneManager().getZone(args[2]);
                if (zone == null) {
                    player.sendMessage(mm.deserialize(
                            plugin.getMessagePrefix() + "<red>Zona '<zname>' tidak ditemukan.</red>",
                            Placeholder.unparsed("zname", args[2])
                    ));
                    return;
                }
                String property = args[3].toLowerCase(Locale.ROOT);
                String valStr = args[4];
                try {
                    switch (property) {
                        case "rate" -> {
                            zone.setRateMultiplier(Double.parseDouble(valStr));
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<green>Rate zona <yellow><zname></yellow> diubah ke <gold>x" + zone.getRateMultiplier() + "</gold>.</green>",
                                    Placeholder.unparsed("zname", zone.getName())
                            ));
                        }
                        case "rarity" -> {
                            zone.setRarityMultiplier(Double.parseDouble(valStr));
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<green>Rarity zona <yellow><zname></yellow> diubah ke <gold>x" + zone.getRarityMultiplier() + "</gold>.</green>",
                                    Placeholder.unparsed("zname", zone.getName())
                            ));
                        }
                        case "weight" -> {
                            zone.setWeightMultiplier(Double.parseDouble(valStr));
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<green>Weight zona <yellow><zname></yellow> diubah ke <gold>x" + zone.getWeightMultiplier() + "</gold>.</green>",
                                    Placeholder.unparsed("zname", zone.getName())
                            ));
                        }
                        case "xp" -> {
                            zone.setXpMultiplier(Double.parseDouble(valStr));
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<green>EXP zona <yellow><zname></yellow> diubah ke <gold>x" + zone.getXpMultiplier() + "</gold>.</green>",
                                    Placeholder.unparsed("zname", zone.getName())
                            ));
                        }
                        case "afk" -> {
                            boolean afk = Boolean.parseBoolean(valStr) || valStr.equalsIgnoreCase("1") || valStr.equalsIgnoreCase("ya");
                            zone.setAfkAllowed(afk);
                            player.sendMessage(mm.deserialize(
                                    plugin.getMessagePrefix() + "<green>Status AFK zona <yellow><zname></yellow> diubah menjadi "
                                            + (afk ? "<green>Aktif</green>" : "<red>Nonaktif</red>") + ".</green>",
                                    Placeholder.unparsed("zname", zone.getName())
                            ));
                        }
                        default -> {
                            player.sendMessage(plugin.prefixedMessage("<red>Properti tidak valid. Pilihan: rate, rarity, weight, xp, afk.</red>"));
                            return;
                        }
                    }
                    plugin.getZoneManager().save();
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.2f);
                } catch (NumberFormatException e) {
                    player.sendMessage(plugin.prefixedMessage("<red>Nilai harus berupa angka yang valid.</red>"));
                }
            }
            default -> sendZoneHelp(player);
        }
    }

    private void sendZoneHelp(Player player) {
        player.sendMessage(mm.deserialize(plugin.getMessagePrefix() + "<#38bdf8><bold>Manajemen Zona Memancing</bold></#38bdf8><newline>"
                + "<yellow>/fish zone gui</yellow> <gray>- Buka panel GUI pengelola zona</gray><newline>"
                + "<yellow>/fish zone wand</yellow> <gray>- Ambil wand WorldEdit</gray><newline>"
                + "<yellow>/fish zone list</yellow> <gray>- Lihat daftar zona memancing</gray><newline>"
                + "<yellow>/fish zone create <nama> [rate] [rarity]</yellow> <gray>- Buat zona dari seleksi //wand</gray><newline>"
                + "<yellow>/fish zone delete <nama></yellow> <gray>- Hapus zona</gray><newline>"
                + "<yellow>/fish zone info <nama></yellow> <gray>- Lihat detail zona</gray><newline>"
                + "<yellow>/fish zone tp <nama></yellow> <gray>- Teleportasi ke tengah zona</gray><newline>"
                + "<yellow>/fish zone set <nama> <rate|rarity|weight|xp|afk> <nilai></yellow> <gray>- Ubah parameter</gray>"));
    }

    private void sendNoPermission(CommandSender sender) {
        sender.sendMessage(plugin.configMessage("no-permission", "<red>Anda tidak memiliki izin untuk menjalankan perintah ini.</red>"));
    }

    private void handleSurgeCommand(CommandSender sender, String[] args) {
        FishingSurgeService surge = plugin.getSurgeService();
        if (surge == null) {
            sender.sendMessage(plugin.prefixedMessage("<red>Layanan Global Fishing Surge belum siap.</red>"));
            return;
        }
        if (args.length < 2 || args[1].equalsIgnoreCase("status") || args[1].equalsIgnoreCase("info")) {
            if (surge.isActive()) {
                long sec = surge.getRemainingSeconds();
                String timeStr = String.format("%02d:%02d", sec / 60, sec % 60);
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix()
                                + "<aqua><bold>Global Fishing Surge AKTIF</bold></aqua> <dark_gray>·</dark_gray> <gray>Sisa:</gray> <yellow>"
                                + timeStr + "</yellow> <dark_gray>·</dark_gray> <gray>Sponsor:</gray> <gold><who></gold>",
                        Placeholder.unparsed("who", surge.getActivatedBy())
                ));
            } else {
                sender.sendMessage(plugin.prefixedMessage("<gray>Global Fishing Surge sedang tidak aktif. Surge otomatis berjalan berkala atau dapat diaktifkan melalui Webstore Apexsions.</gray>"));
            }
            return;
        }
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "start", "mulai" -> {
                int minutes = 15;
                if (args.length >= 3) {
                    try {
                        minutes = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(plugin.prefixedMessage("<red>Durasi menit harus berupa angka bulat (1-180).</red>"));
                        return;
                    }
                }
                String activator = args.length >= 4 ? args[3] : (sender instanceof Player p ? p.getName() : "Server");
                surge.startSurge(minutes, activator);
                sender.sendMessage(mm.deserialize(
                        plugin.getMessagePrefix() + "<green>Global Fishing Surge aktif selama <yellow>" + Math.max(1, Math.min(180, minutes))
                                + " menit</yellow> (Sponsor: <gold><who></gold>).</green>",
                        Placeholder.unparsed("who", activator)
                ));
            }
            case "stop", "henti", "end" -> {
                if (surge.stopSurge(true)) {
                    sender.sendMessage(plugin.prefixedMessage("<yellow>Global Fishing Surge telah dihentikan.</yellow>"));
                } else {
                    sender.sendMessage(plugin.prefixedMessage("<gray>Tidak ada Global Fishing Surge yang sedang berjalan.</gray>"));
                }
            }
            default -> sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: <white>/fish surge <start <menit> [pemain]|stop|status></white></red>"));
        }
    }

    private void handleDerbyCommand(CommandSender sender, String[] args) {
        FishingDerbyService derby = plugin.getDerbyService();
        if (derby == null) {
            sender.sendMessage(plugin.prefixedMessage("<red>Layanan Turnamen Fishing Derby belum siap.</red>"));
            return;
        }
        if (args.length < 2 || args[1].equalsIgnoreCase("status") || args[1].equalsIgnoreCase("top") || args[1].equalsIgnoreCase("info")) {
            if (!derby.isActive()) {
                sender.sendMessage(plugin.prefixedMessage("<gray>Turnamen Fishing Derby sedang tidak berlangsung.</gray>"));
                return;
            }
            long sec = derby.getRemainingSeconds();
            String timeStr = String.format("%02d:%02d", sec / 60, sec % 60);
            sender.sendMessage(plugin.prefixedMessage("<gold><bold>Klasemen Fishing Derby</bold></gold> <dark_gray>·</dark_gray> <gray>Sisa waktu:</gray> <yellow>" + timeStr + "</yellow>"));
            var top = derby.getTopStandings(5);
            if (top.isEmpty()) {
                sender.sendMessage(plugin.prefixedMessage("<gray>Belum ada peserta yang menangkap ikan.</gray>"));
                return;
            }
            for (int i = 0; i < top.size(); i++) {
                var s = top.get(i);
                sender.sendMessage(mm.deserialize(
                        "<gold>#" + (i + 1) + "</gold> <white><bold><name></bold></white> <dark_gray>·</dark_gray> <yellow>"
                                + s.points() + " pts</yellow> <gray>(" + s.fishCount() + " ekor · Terberat "
                                + String.format(Locale.US, "%.1f", s.bestWeight()) + " kg)</gray>",
                        Placeholder.unparsed("name", s.playerName())
                ));
            }
            return;
        }
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "start", "mulai" -> {
                int minutes = 10;
                FishingDerbyService.DerbyMode mode = null;
                if (args.length >= 3) {
                    try {
                        minutes = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(plugin.prefixedMessage("<red>Durasi menit harus berupa angka bulat (2-60).</red>"));
                        return;
                    }
                }
                if (args.length >= 4) {
                    mode = FishingDerbyService.DerbyMode.fromString(args[3]);
                    if (mode == null) {
                        sender.sendMessage(plugin.prefixedMessage("<red>Mode Derby tidak valid. Pilihan: RARITY_POINTS, BIGGEST_FISH, MOST_CATCHES, SMALLEST_FISH, TOTAL_WEIGHT.</red>"));
                        return;
                    }
                }
                if (mode != null) {
                    derby.startDerby(minutes, mode);
                } else {
                    derby.startDerby(minutes);
                }
                sender.sendMessage(plugin.prefixedMessage("<green>Turnamen Fishing Derby (<aqua>" + derby.getActiveMode().getDisplayName()
                        + "</aqua>) dimulai selama <yellow>" + Math.max(2, Math.min(60, minutes)) + " menit</yellow>.</green>"));
            }
            case "stop", "henti", "end" -> {
                if (derby.stopDerby(true)) {
                    sender.sendMessage(plugin.prefixedMessage("<yellow>Turnamen Fishing Derby diakhiri dan hadiah telah dibagikan.</yellow>"));
                } else {
                    sender.sendMessage(plugin.prefixedMessage("<gray>Tidak ada Turnamen Fishing Derby yang sedang berjalan.</gray>"));
                }
            }
            default -> sender.sendMessage(plugin.prefixedMessage("<red>Penggunaan: <white>/fish derby <start [menit]|stop|status|top></white></red>"));
        }
    }

    private void handleToggleAutoFish(Player player, @Nullable String modeArg) {
        boolean next;
        if (modeArg != null && !modeArg.isBlank()) {
            String clean = modeArg.trim().toLowerCase(Locale.ROOT);
            if (clean.equals("on") || clean.equals("true") || clean.equals("aktif") || clean.equals("1")) {
                next = true;
                plugin.getAfkFishingService().setAutoFishingEnabled(player, true);
            } else if (clean.equals("off") || clean.equals("false") || clean.equals("nonaktif") || clean.equals("0")) {
                next = false;
                plugin.getAfkFishingService().setAutoFishingEnabled(player, false);
            } else {
                player.sendMessage(plugin.prefixedMessage("<red>Penggunaan: <yellow>/autofish [on|off]</yellow> atau <yellow>/fish toggle [on|off]</yellow>.</red>"));
                return;
            }
        } else {
            next = plugin.getAfkFishingService().toggleAutoFishing(player);
        }

        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
        player.sendMessage(plugin.prefixedMessage("<gray>Mode Auto-Catch memancing sekarang:</gray> "
                + (next ? "<green><bold>AKTIF</bold></green>" : "<red><bold>NONAKTIF (Mode Manual)</bold></red>")));
    }

    private void handleEntropyAdmin(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sender.sendMessage(plugin.configMessage("no-permission", "<red>Anda tidak memiliki izin untuk menjalankan perintah ini.</red>"));
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Penggunaan: <white>/fish entropy <give|set> <pemain> <jumlah></white></yellow>"));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        Player target = PlayerResolver.resolveOnline(args[2]);
        if (target == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<target>' tidak sedang online.</red>",
                    Placeholder.unparsed("target", args[2])
            ));
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(plugin.prefixedMessage("<red>Jumlah Entropy harus berupa angka bulat.</red>"));
            return;
        }
        if (amount < 0L) {
            sender.sendMessage(plugin.prefixedMessage("<red>Jumlah Entropy tidak boleh negatif.</red>"));
            return;
        }
        var stats = plugin.getVaultStorage().getStats(target.getUniqueId());
        if ("give".equals(action)) {
            stats.addEntropy(amount);
        } else if ("set".equals(action)) {
            stats.setEntropy(amount);
        } else {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Gunakan aksi <white>give</white> atau <white>set</white>.</yellow>"));
            return;
        }
        plugin.getVaultStorage().savePlayerData(target.getUniqueId());
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Saldo Entropy milik <yellow><target></yellow> kini <light_purple><bold>"
                        + String.format("%,d", stats.getEntropy()) + " Entropy</bold></light_purple>.</green>",
                Placeholder.unparsed("target", target.getName())
        ));
    }

    private void handleChumCommand(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        FishingSpotService spotSvc = plugin.getSpotService();
        if (spotSvc == null) {
            sender.sendMessage(plugin.prefixedMessage("<red>Layanan Fishing Spot belum siap.</red>"));
            return;
        }
        if (args.length < 4 || !args[1].equalsIgnoreCase("give")) {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Penggunaan: <white>/fish chum give <pemain> <lucky_chum|frenzy_chum|abyssal_chum> [jumlah]</white></yellow>"));
            return;
        }
        Player target = PlayerResolver.resolveOnline(args[2]);
        if (target == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<target>' tidak ditemukan atau sedang offline.</red>",
                    Placeholder.unparsed("target", args[2])
            ));
            return;
        }
        FishingSpotService.SpotType type = FishingSpotService.SpotType.fromId(args[3]);
        if (type == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Jenis chum '<type>' tidak dikenal. Pilihan: <yellow>lucky_chum, frenzy_chum, abyssal_chum</yellow>.</red>",
                    Placeholder.unparsed("type", args[3])
            ));
            return;
        }
        int amount = 1;
        if (args.length >= 5) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[4])));
            } catch (NumberFormatException e) {
                sender.sendMessage(plugin.prefixedMessage("<red>Jumlah harus berupa angka bulat (1-64).</red>"));
                return;
            }
        }
        ItemStack chum = spotSvc.createChumItem(type, amount);
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(chum);
        for (ItemStack leftover : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), leftover);
        }
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Memberikan <yellow>" + amount + "x</yellow> </green><chum><green> kepada <white><target></white>.</green>",
                Placeholder.component("chum", mm.deserialize(type.getDisplayName())),
                Placeholder.unparsed("target", target.getName())
        ));
        target.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Kamu menerima <yellow>" + amount + "x</yellow> </green><chum><green>! Lempar (Q) ke Air/Lava untuk membuka Spot.</green>",
                Placeholder.component("chum", mm.deserialize(type.getDisplayName()))
        ));
    }

    private void handleGearGive(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("apexsions.fishing.admin")) {
            sendNoPermission(sender);
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(plugin.prefixedMessage("<yellow>Penggunaan: <white>/fish gear give <pemain> <fishfinder|fish_trap|angler_hat|angler_vest|angler_pants|angler_boots></white></yellow>"));
            return;
        }
        Player target = PlayerResolver.resolveOnline(args[2]);
        if (target == null) {
            sender.sendMessage(mm.deserialize(
                    plugin.getMessagePrefix() + "<red>Pemain '<target>' tidak sedang online.</red>",
                    Placeholder.unparsed("target", args[2])
            ));
            return;
        }
        String gearId = args[3].toLowerCase(Locale.ROOT);
        ItemStack item = null;
        if ("fishfinder".equals(gearId) && plugin.getGearService() != null) {
            item = plugin.getGearService().createFishfinderItem();
        } else if ("fish_trap".equals(gearId) && plugin.getTrapService() != null) {
            item = plugin.getTrapService().createTrapItem(1);
        } else if (plugin.getGearService() != null) {
            FishingGearService.AnglerPiece piece = FishingGearService.AnglerPiece.fromId(gearId);
            if (piece != null) item = plugin.getGearService().createAnglerArmorItem(piece);
        }
        if (item == null) {
            sender.sendMessage(plugin.prefixedMessage("<red>Gear ID tidak valid. Pilihan: fishfinder, fish_trap, angler_hat, angler_vest, angler_pants, angler_boots.</red>"));
            return;
        }
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(item);
        for (ItemStack left : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), left);
        }
        sender.sendMessage(mm.deserialize(
                plugin.getMessagePrefix() + "<green>Memberikan <yellow><gid></yellow> kepada <white><target></white>.</green>",
                Placeholder.unparsed("gid", gearId),
                Placeholder.unparsed("target", target.getName())
        ));
    }

    private boolean isAutoFishCommand(Command command, String label) {
        return command.getName().equalsIgnoreCase("autofish")
                || label.equalsIgnoreCase("autofish")
                || label.equalsIgnoreCase("afish")
                || label.equalsIgnoreCase("togglefish")
                || label.equalsIgnoreCase("autofishing");
    }

    private boolean isVaultCommand(Command command, String label) {
        return command.getName().equalsIgnoreCase("vault")
                || label.equalsIgnoreCase("vault")
                || label.equalsIgnoreCase("fishvault")
                || label.equalsIgnoreCase("fvault");
    }

    private boolean isBaitAdminAction(String arg) {
        return arg.equalsIgnoreCase("give") || arg.equalsIgnoreCase("set") || arg.equalsIgnoreCase("take");
    }

    private int parsePageOrDefault(@Nullable String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (isAutoFishCommand(command, label)) {
            if (args.length == 1) {
                return List.of("on", "off").stream()
                        .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                        .toList();
            }
            return List.of();
        }

        // Fix /vault <TAB>: suggest valid page numbers 1..maxPages instead of /fish subcommands
        if (isVaultCommand(command, label)) {
            if (args.length == 1) {
                int maxPages = plugin.getMaxVaultPages();
                List<String> pages = new ArrayList<>(maxPages);
                String prefix = args[0].trim();
                for (int i = 1; i <= maxPages; i++) {
                    String num = String.valueOf(i);
                    if (num.startsWith(prefix)) {
                        pages.add(num);
                    }
                }
                return pages;
            }
            return List.of();
        }

        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            list.add("menu");
            list.add("kiosk");
            list.add("vault");
            list.add("vaultshop");
            list.add("shop");
            list.add("sell");
            list.add("scales");
            list.add("gut");
            list.add("augment");
            list.add("top");
            list.add("journal");
            list.add("bait");
            list.add("bobber");
            list.add("bounty");
            list.add("skills");
            list.add("delivery");
            list.add("gear");
            list.add("trap");
            list.add("totem");
            list.add("guide");
            list.add("derby");
            list.add("surge");
            list.add("toggle");
            list.add("trash");
            list.add("autosell");
            if (sender.hasPermission("apexsions.fishing.admin")) {
                list.add("admin");
                list.add("creator");
                list.add("give");
                list.add("chum");
                list.add("entropy");
                list.add("zone");
                list.add("reload");
            }
            return list.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }

        if (args[0].equalsIgnoreCase("bobber") || args[0].equalsIgnoreCase("bobbers")
                || args[0].equalsIgnoreCase("pelampung") || args[0].equalsIgnoreCase("lure")) {
            if (!sender.hasPermission("apexsions.fishing.admin")) {
                return List.of();
            }
            if (args.length == 2) {
                return List.of("give").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("give")) {
                return PlayerResolver.completePlayerNames(sender, args[2]);
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("give")) {
                String prefix = args[3].toLowerCase(Locale.ROOT);
                List<String> ids = new ArrayList<>();
                for (BobberCosmetic c : BobberCosmetic.values()) {
                    if (c.getId().startsWith(prefix)) ids.add(c.getId());
                }
                return ids;
            }
            return List.of();
        }

        if (args[0].equalsIgnoreCase("surge") || args[0].equalsIgnoreCase("frenzy")) {
            if (args.length == 2) {
                List<String> subOpts = new ArrayList<>();
                subOpts.add("status");
                if (sender.hasPermission("apexsions.fishing.admin")) {
                    subOpts.add("start");
                    subOpts.add("stop");
                }
                return subOpts.stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("start") && sender.hasPermission("apexsions.fishing.admin")) {
                return List.of("15", "30", "60").stream().filter(s -> s.startsWith(args[2])).toList();
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("start") && sender.hasPermission("apexsions.fishing.admin")) {
                return PlayerResolver.completePlayerNames(sender, args[3]);
            }
        }

        if (args[0].equalsIgnoreCase("derby") || args[0].equalsIgnoreCase("lomba")) {
            if (args.length == 2) {
                List<String> subOpts = new ArrayList<>();
                subOpts.add("status");
                subOpts.add("top");
                if (sender.hasPermission("apexsions.fishing.admin")) {
                    subOpts.add("start");
                    subOpts.add("stop");
                }
                return subOpts.stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("start") && sender.hasPermission("apexsions.fishing.admin")) {
                return List.of("5", "10", "15", "20").stream().filter(s -> s.startsWith(args[2])).toList();
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("start") && sender.hasPermission("apexsions.fishing.admin")) {
                String pref = args[3].toUpperCase(Locale.ROOT);
                return java.util.Arrays.stream(FishingDerbyService.DerbyMode.values())
                        .map(Enum::name).filter(n -> n.startsWith(pref)).toList();
            }
        }

        if (args[0].equalsIgnoreCase("gear") && sender.hasPermission("apexsions.fishing.admin")) {
            if (args.length == 2) return List.of("give").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            if (args.length == 3 && args[1].equalsIgnoreCase("give")) return PlayerResolver.completePlayerNames(sender, args[2]);
            if (args.length == 4 && args[1].equalsIgnoreCase("give")) {
                String pref = args[3].toLowerCase(Locale.ROOT);
                return List.of("fishfinder", "fish_trap", "angler_hat", "angler_vest", "angler_pants", "angler_boots")
                        .stream().filter(s -> s.startsWith(pref)).toList();
            }
            return List.of();
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("toggle") || args[0].equalsIgnoreCase("auto")
                || args[0].equalsIgnoreCase("autofish") || args[0].equalsIgnoreCase("afk"))) {
            return List.of("on", "off").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .toList();
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("vault") || args[0].equalsIgnoreCase("brankas"))) {
            if (sender.hasPermission("apexsions.fishing.admin")) {
                return PlayerResolver.completePlayerNames(sender, args[1]);
            }
            int maxPages = plugin.getMaxVaultPages();
            List<String> pages = new ArrayList<>();
            for (int i = 1; i <= maxPages; i++) {
                String num = String.valueOf(i);
                if (num.startsWith(args[1].trim())) pages.add(num);
            }
            return pages;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("entropy") && sender.hasPermission("apexsions.fishing.admin")) {
            return List.of("give", "set").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("entropy") && sender.hasPermission("apexsions.fishing.admin")) {
            return PlayerResolver.completePlayerNames(sender, args[2]);
        }

        if ((args[0].equalsIgnoreCase("chum") || args[0].equalsIgnoreCase("spot")) && sender.hasPermission("apexsions.fishing.admin")) {
            if (args.length == 2) {
                return List.of("give").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("give")) {
                return PlayerResolver.completePlayerNames(sender, args[2]);
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("give")) {
                String prefix = args[3].toLowerCase(Locale.ROOT);
                return List.of("lucky_chum", "frenzy_chum", "abyssal_chum").stream()
                        .filter(s -> s.startsWith(prefix)).toList();
            }
            if (args.length == 5 && args[1].equalsIgnoreCase("give")) {
                return List.of("1", "4", "8", "16").stream()
                        .filter(s -> s.startsWith(args[4])).toList();
            }
            return List.of();
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("bait") || args[0].equalsIgnoreCase("umpan")) && sender.hasPermission("apexsions.fishing.admin")) {
            return List.of("give", "set", "take").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }

        if (args.length == 3 && (args[0].equalsIgnoreCase("bait") || args[0].equalsIgnoreCase("umpan")) && sender.hasPermission("apexsions.fishing.admin")) {
            return PlayerResolver.completePlayerNames(sender, args[2]);
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("guide") || args[0].equalsIgnoreCase("panduan"))) {
            return List.of("1", "2", "3", "4").stream().filter(s -> s.startsWith(args[1])).toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give") && sender.hasPermission("apexsions.fishing.admin")) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("apexsions.fishing.admin")) {
            return plugin.getRodManager().getAllRods().stream()
                    .map(FishingRodData::getId)
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                    .toList();
        }

        if (args[0].equalsIgnoreCase("zone") && sender.hasPermission("apexsions.fishing.admin")) {
            if (args.length == 2) {
                return List.of("create", "delete", "list", "info", "set", "tp", "gui", "wand")
                        .stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 3 && List.of("delete", "info", "tp", "set").contains(args[1].toLowerCase(Locale.ROOT))) {
                return plugin.getZoneManager().getAllZones().stream()
                        .map(FishingZone::getName)
                        .filter(n -> n.startsWith(args[2].toLowerCase(Locale.ROOT)))
                        .toList();
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("set")) {
                return List.of("rate", "rarity", "weight", "xp", "afk")
                        .stream().filter(s -> s.startsWith(args[3].toLowerCase(Locale.ROOT))).toList();
            }
            if (args.length == 5 && args[1].equalsIgnoreCase("set") && args[3].equalsIgnoreCase("afk")) {
                return List.of("true", "false");
            }
        }

        return List.of();
    }
}
