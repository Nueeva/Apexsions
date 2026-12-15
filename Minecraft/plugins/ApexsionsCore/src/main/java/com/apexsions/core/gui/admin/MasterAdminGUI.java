package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.List;

/**
 * 54-Slot Centralized Master Admin Dashboard connecting all Apexsions plugins.
 */
public class MasterAdminGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MasterAdminGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Apexsions Admin Hub</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack borderPane = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decorPane = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        // Fill border
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderPane);
            }
        }
        inventory.setItem(1, decorPane);
        inventory.setItem(7, decorPane);
        inventory.setItem(46, decorPane);
        inventory.setItem(52, decorPane);

        // Header Slot 0: Admin Profile
        inventory.setItem(0, createAdminProfileItem());

        // Header Slot 4: Server Status & Telemetry
        inventory.setItem(4, createServerStatusItem());

        // Header Slot 8: Reload All Plugins Suite
        inventory.setItem(8, createReloadAllItem());

        // 1. Slot 19: ApexsionsCore
        inventory.setItem(19, createModuleItem(Material.NETHER_STAR,
                "<#f5c542><bold>ApexsionsCore</bold></#f5c542>",
                List.of(
                        "<gray>Kontrol sentral kerajaan dan navigasi:</gray>",
                        "<dark_gray>·</dark_gray> <white>Warp Manager dan Penobatan Raja</white>",
                        "<dark_gray>·</dark_gray> <white>Kingdom War dan Teritori</white>",
                        "<dark_gray>·</dark_gray> <white>Lobby dan Spawn Kerajaan</white>",
                        "<dark_gray>·</dark_gray> <white>Sistem Kingdom RTP</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Core.</#f5c542>"
                )));

        // 2. Slot 20: Player Management & Inspector
        inventory.setItem(20, createModuleItem(Material.PLAYER_HEAD,
                "<aqua><bold>Manajer & Inspeksi Pemain</bold></aqua>",
                List.of(
                        "<gray>Akses penuh data pemain dan moderasi:</gray>",
                        "<dark_gray>·</dark_gray> <white>Daftar Pemain Online dan Offline</white>",
                        "<dark_gray>·</dark_gray> <white>Ubah Saldo Rupiah dan Diamond</white>",
                        "<dark_gray>·</dark_gray> <white>Ubah Level Karakter dan XP</white>",
                        "<dark_gray>·</dark_gray> <white>Ganti Kerajaan dan Sanksi (Mute/Kick/Ban)</white>",
                        "<dark_gray>·</dark_gray> <white>Teleport dan Lihat Inventori Live</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Player Manager.</#f5c542>"
                )));

        // 3. Slot 21: ApexsionsChat
        inventory.setItem(21, createModuleItem(Material.WRITABLE_BOOK,
                "<aqua><bold>ApexsionsChat</bold></aqua>",
                List.of(
                        "<gray>Manajemen obrolan dan moderasi staf:</gray>",
                        "<dark_gray>·</dark_gray> <white>Kotak Masuk Laporan (/reports)</white>",
                        "<dark_gray>·</dark_gray> <white>Mute Global dan Bersihkan Chat</white>",
                        "<dark_gray>·</dark_gray> <white>Siaran Pengumuman Server</white>",
                        "<dark_gray>·</dark_gray> <white>Mulai Mini-Game Chat</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Chat.</#f5c542>"
                )));

        // 4. Slot 22: ApexsionsEconomy
        inventory.setItem(22, createModuleItem(Material.EMERALD,
                "<green><bold>ApexsionsEconomy</bold></green>",
                List.of(
                        "<gray>Multi-Currency, Bank, dan Lelang:</gray>",
                        "<dark_gray>·</dark_gray> <white>Transfer Saldo Rupiah dan Diamond</white>",
                        "<dark_gray>·</dark_gray> <white>Pasar Lelang Global (/ah)</white>",
                        "<dark_gray>·</dark_gray> <white>Bersihkan Lelang Kedaluwarsa</white>",
                        "<dark_gray>·</dark_gray> <white>Peringkat Saldo Terkaya</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Ekonomi.</#f5c542>"
                )));

        // 5. Slot 23: ApexsionsBattlepass
        inventory.setItem(23, createModuleItem(Material.ENCHANTED_BOOK,
                "<light_purple><bold>ApexsionsBattlepass</bold></light_purple>",
                List.of(
                        "<gray>Progresi musim dan quest harian/mingguan:</gray>",
                        "<dark_gray>·</dark_gray> <white>Berikan Pass Premium ke Pemain</white>",
                        "<dark_gray>·</dark_gray> <white>Reset Quest Harian / Mingguan</white>",
                        "<dark_gray>·</dark_gray> <white>Paksa Rotasi Toko BattlePass</white>",
                        "<dark_gray>·</dark_gray> <white>Atur Tier BattlePass Pemain</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel BattlePass.</#f5c542>"
                )));

        // 6. Slot 24: ApexsionsShop
        inventory.setItem(24, createModuleItem(Material.CHEST,
                "<#f5c542><bold>ApexsionsShop</bold></#f5c542>",
                List.of(
                        "<gray>Pasar dinamis dan komoditas kerajaan:</gray>",
                        "<dark_gray>·</dark_gray> <white>Inspeksi Toko Utama (/shop)</white>",
                        "<dark_gray>·</dark_gray> <white>Status Mob Drops Langka (Sell-Only)</white>",
                        "<dark_gray>·</dark_gray> <white>Picu Market Boom / Resesi</white>",
                        "<dark_gray>·</dark_gray> <white>Reset Fluktuasi Harga Dinamis</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Shop.</#f5c542>"
                )));

        // 7. Slot 25: ApexsionsMedia
        inventory.setItem(25, createModuleItem(Material.PAINTING,
                "<#f5c542><bold>ApexsionsMedia</bold></#f5c542>",
                List.of(
                        "<gray>Tampilan banner map dan tautan interaktif:</gray>",
                        "<dark_gray>·</dark_gray> <white>Buat Banner Interaktif Baru</white>",
                        "<dark_gray>·</dark_gray> <white>Daftar Banner Aktif</white>",
                        "<dark_gray>·</dark_gray> <white>Atur Tautan Klik URL</white>",
                        "<dark_gray>·</dark_gray> <white>Aktif/Nonaktif Hover Glow</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Media.</#f5c542>"
                )));

        // 8. Slot 30: ApexsionsCustomEnchants (/ace)
        inventory.setItem(30, createModuleItem(Material.ENCHANTED_BOOK,
                "<light_purple><bold>ApexsionsCustomEnchants</bold></light_purple>",
                List.of(
                        "<gray>Kontrol sihir, harga tier, dan item kustom:</gray>",
                        "<dark_gray>·</dark_gray> <white>Katalog Enchants (/ace enchants)</white>",
                        "<dark_gray>·</dark_gray> <white>Item Creator (/ace create)</white>",
                        "<dark_gray>·</dark_gray> <white>Atur Harga Tier (Rupiah / Diamond)</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Panel Custom Enchants.</#f5c542>"
                )));

        // 9. Slot 32: ApexsionsCrates (/crate & /crateshop)
        inventory.setItem(32, createModuleItem(Material.CHEST,
                "<#f5c542><bold>ApexsionsCrates</bold></#f5c542>",
                List.of(
                        "<gray>Kelola Crate dan Toko Kunci:</gray>",
                        "<dark_gray>·</dark_gray> <white>Editor Crate dan Hadiah In-Game</white>",
                        "<dark_gray>·</dark_gray> <white>Atur Toko Kunci Crate (/crateshop admin)</white>",
                        "<dark_gray>·</dark_gray> <white>Kunci Fisik/Virtual dan Milestones</white>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Buka Editor Crate</white>",
                        "<#f5c542>Klik Kanan</#f5c542> <dark_gray>·</dark_gray> <white>Buka Admin Toko Kunci</white>"
                )));

        // 10. Slot 31: ApexsionsFishing (/fish admin & /fish creator)
        inventory.setItem(31, createModuleItem(Material.FISHING_ROD,
                "<aqua><bold>ApexsionsFishing</bold></aqua>",
                List.of(
                        "<gray>AFK Fishing, Brankas, dan Rod Creator:</gray>",
                        "<dark_gray>·</dark_gray> <white>Panel Admin Fishing (/fish admin)</white>",
                        "<dark_gray>·</dark_gray> <white>Rod Creator (/fish creator)</white>",
                        "<dark_gray>·</dark_gray> <white>Inspeksi Brankas dan Harga Ikan</white>",
                        "<dark_gray>·</dark_gray> <white>Toko Pancingan dan Pasar Ikan</white>",
                        "",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Buka Panel Admin Fishing</white>",
                        "<#f5c542>Klik Kanan</#f5c542> <dark_gray>·</dark_gray> <white>Buka Rod Creator</white>"
                )));

        // Slot 33: Admin Rank Switcher (Self & Target Rank Tester)
        inventory.setItem(33, createModuleItem(Material.NAME_TAG, "<#f5c542><bold>Rank Switcher & Tester</bold></#f5c542>",
                List.of(
                        "<gray>Uji seluruh 11 rank resmi Apexsions & visual card-nya:</gray>",
                        "<dark_gray>·</dark_gray> <white>Switch rank diri sendiri (1 klik, bisa restore)</white>",
                        "<dark_gray>·</dark_gray> <white>Ubah rank pemain online via LuckPerms</white>",
                        "<dark_gray>·</dark_gray> <white>Preview 11 rank badge card sekaligus di chat</white>",
                        "",
                        "<#f5c542>Klik untuk membuka Rank Switcher.</#f5c542>"
                )));

        // Bottom Row Slot 49: Close
        ItemStack closeBtn = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeBtn.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(mm.deserialize("<red><bold>Tutup</bold></red>"));
            closeMeta.lore(List.of(mm.deserialize("<gray>Keluar dari panel administrasi.</gray>")));
            closeBtn.setItemMeta(closeMeta);
        }
        inventory.setItem(49, closeBtn);
    }

    private ItemStack createAdminProfileItem() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(player);
            meta.displayName(mm.deserialize("<aqua><bold>Profil Administrator</bold></aqua>"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Nama:</gray> <white>" + player.getName() + "</white>"));
            lore.add(mm.deserialize("<gray>Mode:</gray> " + (player.isOp() ? "<green>Akses Penuh (OP)</green>" : "<aqua>Admin Hub Staff</aqua>")));
            lore.add(mm.deserialize("<gray>Level:</gray> <#f5c542>" + plugin.getPlayerDataService().getCached(player.getUniqueId()).map(d -> String.valueOf(d.getLevel())).orElse("1") + "</#f5c542>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createServerStatusItem() {
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<#f5c542><bold>Status Server Apexsions</bold></#f5c542>"));
            List<Component> lore = new ArrayList<>();

            // Memory Info
            MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
            MemoryUsage heap = memoryBean.getHeapMemoryUsage();
            long usedMB = heap.getUsed() / (1024 * 1024);
            long maxMB = heap.getMax() / (1024 * 1024);

            lore.add(mm.deserialize("<gray>Memori RAM:</gray> <white>" + usedMB + " MB</white> <dark_gray>/</dark_gray> <#f5c542>" + maxMB + " MB</#f5c542>"));
            int totalOnline = Bukkit.getOnlinePlayers().size();
            int vanishedCount = plugin.getVanishManager() != null ? plugin.getVanishManager().getVanishedCount() : 0;
            String onlineTxt = totalOnline + (vanishedCount > 0 ? " <gray>(" + (totalOnline - vanishedCount) + " Publik + " + vanishedCount + " Vanished)</gray>" : "");
            lore.add(mm.deserialize("<gray>Pemain Online:</gray> <green><bold>" + onlineTxt + "</bold></green>"));
            lore.add(mm.deserialize("<gray>Status Perang:</gray> " + (plugin.getWarManager().isWarActive() ? "<red><bold>Aktif</bold></red>" : "<green>Damai</green>")));
            lore.add(mm.deserialize("<gray>Suite Plugin:</gray> <green>9/9 Plugin Terintegrasi</green>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createReloadAllItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<red><bold>Muat Ulang Semua Plugin</bold></red>"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Muat ulang seluruh plugin ekosistem:</gray>"));
            lore.add(mm.deserialize("<dark_gray>·</dark_gray> <white>ApexsionsCore, Chat, Economy, Crates</white>"));
            lore.add(mm.deserialize("<dark_gray>·</dark_gray> <white>ApexsionsBattlepass, Shop, Media, CustomEnchants, Fishing</white>"));
            lore.add(mm.deserialize(""));
            lore.add(mm.deserialize("<#f5c542>Klik untuk memuat ulang semua konfigurasi.</#f5c542>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createModuleItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            List<Component> components = new ArrayList<>();
            for (String l : loreLines) {
                components.add(mm.deserialize(l));
            }
            meta.lore(components);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createGlass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 49) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 8) { // Reload All
            player.closeInventory();
            player.performCommand("ac reload");
            player.performCommand("apexsionschat reload");
            player.performCommand("eco reload");
            player.performCommand("abp reload");
            player.performCommand("shop reload");
            player.performCommand("media reload");
            player.performCommand("crate reload");
            player.performCommand("ace reload");
            player.performCommand("fish reload");
            player.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Seluruh plugin Apexsions berhasil dimuat ulang.</green>"));
            player.sendMessage(mm.deserialize("<gray>Core, Chat, Economy, Crates, Battlepass, Shop, Media, CustomEnchants, Fishing</gray>"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
            return;
        }

        if (slot == 19) { // Core
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new CoreAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 20) { // Player Manager
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new PlayerManagerGUI(plugin, player).open();
            return;
        }

        if (slot == 21) { // Chat
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new ChatAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 22) { // Economy
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new EconomyAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 23) { // Battlepass
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new BattlePassAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 24) { // Shop
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new ShopAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 25) { // Media
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new MediaAdminSubGUI(plugin, player).open();
            return;
        }

        if (slot == 30) { // ApexsionsCustomEnchants (/ace)
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            player.closeInventory();
            player.performCommand("ace");
            return;
        }

        if (slot == 31) { // ApexsionsFishing (/fish admin & /fish creator)
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            player.closeInventory();
            if (event.isRightClick()) {
                player.performCommand("fish creator");
            } else {
                player.performCommand("fish admin");
            }
            return;
        }

        if (slot == 32) { // ApexsionsCrates (/crate & /crateshop admin)
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            player.closeInventory();
            if (event.isRightClick()) {
                player.performCommand("crateshop admin");
            } else {
                var mod = plugin.getAdminHubManager().getModule("crate");
                if (mod.isPresent()) {
                    mod.get().open(player);
                } else {
                    player.performCommand("crate editor");
                }
            }
            return;
        }

        if (slot == 33) { // Admin Rank Switcher
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminRankSwitcherGUI(plugin, player).open();
            return;
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
