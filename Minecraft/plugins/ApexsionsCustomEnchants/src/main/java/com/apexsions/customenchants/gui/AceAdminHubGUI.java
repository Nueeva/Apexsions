package com.apexsions.customenchants.gui;

import com.apexsions.customenchants.ApexsionsCustomEnchantsPlugin;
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
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Central Admin Dashboard GUI for ApexsionsCustomEnchants (/ace).
 */
public class AceAdminHubGUI implements InventoryHolder {

    private final ApexsionsCustomEnchantsPlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public AceAdminHubGUI(ApexsionsCustomEnchantsPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 45, mm.deserialize("<#f5c542><bold>Admin Custom Enchants</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createItem(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>", null);
        for (int i = 0; i < 45; i++) {
            if (i < 9 || i >= 36 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }

        // Header slot 4: Overview
        inventory.setItem(4, createItem(Material.NETHER_STAR, "<#f5c542><bold>Apexsions Custom Enchants</bold></#f5c542>", List.of(
                "<gray>Versi:</gray> <white>v1.0.0 (Paper 26.2)</white>",
                "<gray>Total Sihir:</gray> <#f5c542>" + plugin.getEnchantmentRegistry().getAllEnchantments().size() + " Enchantments</#f5c542>",
                "<gray>Total Tier:</gray> <#f5c542>7 Tier</#f5c542>",
                "",
                "<gray>Pilih menu admin di bawah untuk mengelola sistem sihir.</gray>"
        )));

        // Slot 20: Katalog Enchants (/ace enchants)
        inventory.setItem(20, createItem(Material.ENCHANTED_BOOK, "<aqua><bold>Katalog Enchants</bold></aqua> <dark_gray>(/ace enchants)</dark_gray>", List.of(
                "<gray>Kelola daftar seluruh custom enchantment:</gray>",
                "<dark_gray>·</dark_gray> <white>Katalog 45 slot per halaman dan pencarian</white>",
                "<dark_gray>·</dark_gray> <white>Klik sihir untuk membuka submenu buku per level</white>",
                "<dark_gray>·</dark_gray> <white>Klik Kiri: Ambil buku ke inventaris</white>",
                "<dark_gray>·</dark_gray> <white>Klik Kanan: Pasang langsung ke item di tangan</white>",
                "",
                "<#f5c542>Klik untuk membuka Katalog Enchants.</#f5c542>"
        )));

        // Slot 21: Admin Item Creator GUI (/ace create)
        inventory.setItem(21, createItem(Material.ANVIL, "<#f5c542><bold>Item Creator</bold></#f5c542> <dark_gray>(/ace create)</dark_gray>", List.of(
                "<gray>Buat senjata, alat, dan armor lewat GUI:</gray>",
                "<dark_gray>·</dark_gray> <white>Pilih equipment dasar</white>",
                "<dark_gray>·</dark_gray> <white>Gabungkan Custom Enchants dan Vanilla Enchants</white>",
                "<dark_gray>·</dark_gray> <white>Atur Armor Set Bonus kustom</white>",
                "",
                "<#f5c542>Klik untuk membuka Item Creator.</#f5c542>"
        )));

        // Slot 22: Tier Pricing & Currency Settings (/ace pricing)
        inventory.setItem(22, createItem(Material.GOLD_INGOT, "<green><bold>Harga & Peluang Tier</bold></green> <dark_gray>(/ace pricing)</dark_gray>", List.of(
                "<gray>Pengaturan harga dan mata uang Enchanter:</gray>",
                "<dark_gray>·</dark_gray> <green>Ubah jenis pembayaran (Rupiah / Diamond)</green>",
                "<dark_gray>·</dark_gray> <green>Atur harga gacha acak per tier</green>",
                "<dark_gray>·</dark_gray> <green>Atur pengali harga toko buku spesifik dan peluang</green>",
                "",
                "<#f5c542>Klik untuk membuka Pengaturan Harga.</#f5c542>"
        )));

        // Slot 23: Enchanter Player View Preview (/ce)
        inventory.setItem(23, createItem(Material.ENDER_EYE, "<aqua><bold>Pratinjau Menu Enchanter</bold></aqua> <dark_gray>(/ce)</dark_gray>", List.of(
                "<gray>Buka tampilan menu Enchanter seperti</gray>",
                "<gray>yang dilihat pemain.</gray>",
                "",
                "<#f5c542>Klik untuk uji coba menu /ce.</#f5c542>"
        )));

        // Slot 24: Beri Paket Magic Items
        inventory.setItem(24, createItem(Material.CHEST, "<#f5c542><bold>Paket Magic Items</bold></#f5c542>", List.of(
                "<gray>Ambil paket utilitas sihir secara langsung:</gray>",
                "<dark_gray>·</dark_gray> <white>1x White Scroll (Proteksi Kehancuran)</white>",
                "<dark_gray>·</dark_gray> <white>1x Black Scroll (Ekstraksi Sihir)</white>",
                "<dark_gray>·</dark_gray> <white>5x Mystery Dust (Penambah Peluang)</white>",
                "",
                "<#f5c542>Klik untuk mengambil ke inventaris.</#f5c542>"
        )));

        // Slot 30: Presets GUI (/ace presets)
        inventory.setItem(30, createItem(Material.CHEST_MINECART, "<light_purple><bold>Preset Armor & Tools</bold></light_purple> <dark_gray>(/ace presets)</dark_gray>", List.of(
                "<gray>Kelola set equipment yang tersimpan:</gray>",
                "<dark_gray>·</dark_gray> <white>Ambil seluruh item set armor dan tools</white>",
                "<dark_gray>·</dark_gray> <white>Hapus preset yang sudah tidak dipakai</white>",
                "",
                "<#f5c542>Klik untuk membuka menu Preset.</#f5c542>"
        )));

        // Slot 31: Reload Configurations
        inventory.setItem(31, createItem(Material.REDSTONE, "<red><bold>Muat Ulang Konfigurasi</bold></red>", List.of(
                "<gray>Muat ulang seluruh berkas konfigurasi:</gray>",
                "<dark_gray>·</dark_gray> <white>config.yml, groups.yml, enchantments.yml</white>",
                "",
                "<#f5c542>Klik untuk memuat ulang plugin.</#f5c542>"
        )));

        // Slot 40: Close
        inventory.setItem(40, createItem(Material.BARRIER, "<red><bold>Tutup</bold></red>", List.of("<gray>Keluar dari panel admin.</gray>")));
    }

    private ItemStack createItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            if (loreLines != null) {
                List<Component> cList = new ArrayList<>();
                for (String l : loreLines) {
                    cList.add(mm.deserialize(l));
                }
                meta.lore(cList);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 40) { // Close
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 20) { // Catalog Enchants
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AceEnchantsCatalogGUI(plugin, player, 1, null).open();
            return;
        }

        if (slot == 21) { // Item Creator
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminItemCreatorGUI(plugin, player).open();
            return;
        }

        if (slot == 22) { // Tier Pricing
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminTierPricingGUI(plugin, player).open();
            return;
        }

        if (slot == 23) { // Enchanter Preview
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new EnchanterGUI(plugin, player).open();
            return;
        }

        if (slot == 24) { // Give Magic Items
            player.getInventory().addItem(plugin.getScrollManager().createWhiteScroll());
            player.getInventory().addItem(plugin.getScrollManager().createBlackScroll());
            for (int i = 0; i < 5; i++) {
                player.getInventory().addItem(plugin.getMagicDustManager().createMysteryDust());
            }
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
            player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <green>Paket Magic Items berhasil ditambahkan ke inventaris.</green>"));
            return;
        }

        if (slot == 30) { // Presets GUI
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminPresetsGUI(plugin, player, this).open();
            return;
        }

        if (slot == 31) { // Reload
            plugin.reload();
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <green>Konfigurasi ApexsionsCustomEnchants berhasil dimuat ulang.</green>"));
            buildGUI();
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
