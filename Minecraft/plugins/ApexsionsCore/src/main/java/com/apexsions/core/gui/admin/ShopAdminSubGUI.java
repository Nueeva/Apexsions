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
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 54-Slot Interactive Sub-Menu for ApexsionsShop administration and market manipulation.
 */
public class ShopAdminSubGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ShopAdminSubGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Apexsions Shop & Pasar</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decor = createGlass(Material.YELLOW_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }
        inventory.setItem(1, decor);
        inventory.setItem(7, decor);
        inventory.setItem(46, decor);
        inventory.setItem(52, decor);

        // Header Slot 4: Overview
        ItemStack header = new ItemStack(Material.EMERALD);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<#f5c542><bold>Sistem Pasar Dinamis Apexsions</bold></#f5c542>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>Plugin:</gray> <#f5c542>ApexsionsShop v1.0.0</#f5c542>"),
                    mm.deserialize("<gray>Mekanisme:</gray> <white>Harga Dinamis + Bonus Kerajaan</white>"),
                    mm.deserialize("<gray>Pajak Kerajaan:</gray> <aqua>Zenithar 18% | Solterra 20% | Sylvamoor 15%</aqua>"),
                    Component.empty(),
                    mm.deserialize("<gray>Pilih opsi di bawah untuk mengatur dinamika pasar.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Slot 19: Inspect 3 Kingdom Shops (/shopadmin)
        inventory.setItem(19, createActionItem(Material.GOLDEN_HELMET, "<#f5c542><bold>Inspeksi Toko 3 Kerajaan</bold></#f5c542>",
                List.of("<gray>Lihat katalog toko dan harga unik tiap kerajaan:</gray>",
                        "<dark_gray>·</dark_gray> <#f5c542>Zenithar</#f5c542> <gray>(Pajak 18%, Diskon Blok Istana 15%)</gray>",
                        "<dark_gray>·</dark_gray> <red>Solterra</red> <gray>(Pajak 20%, Ore Stabil & 30% Jual)</gray>",
                        "<dark_gray>·</dark_gray> <green>Sylvamoor</green> <gray>(Pajak 15%, Diskon Agrikultur)</gray>",
                        "",
                        "<#f5c542>Klik untuk membuka /shopadmin.</#f5c542>")));

        // Slot 20: Open Kingdom Shop GUI (/shop)
        inventory.setItem(20, createActionItem(Material.CHEST, "<#f5c542><bold>Buka Toko Utama (/shop)</bold></#f5c542>",
                List.of("<gray>Inspeksi katalog toko, kategori, dan harga dinamis.</gray>", "<#f5c542>Klik untuk membuka /shop.</#f5c542>")));

        // Slot 21: Restricted Mob Drops Status
        inventory.setItem(21, createActionItem(Material.SHULKER_SHELL, "<light_purple><bold>Status Mob Drops Langka</bold></light_purple>",
                List.of("<gray>Status: <#f5c542>Khusus Jual (Pembelian Ditutup)</#f5c542></gray>",
                        "<gray>Item:</gray> <white>Ender Pearl, Blaze Rod, Ghast Tear, Shulker Shell</white>",
                        "",
                        "<green>Proteksi Ekonomi Berjalan Normal</green>")));

        // Slot 22: Trigger Market Boom (+50% sell price)
        inventory.setItem(22, createActionItem(Material.GOLD_BLOCK, "<green><bold>Picu Market Boom (+50%)</bold></green>",
                List.of("<gray>Picu tren pasar melonjak drastis:</gray>",
                        "<dark_gray>·</dark_gray> <green>Harga jual komoditas naik +50%</green>",
                        "",
                        "<#f5c542>Klik untuk membuka pengaturan pasar.</#f5c542>")));

        // Slot 23: Trigger Market Dip (-30% price)
        inventory.setItem(23, createActionItem(Material.COAL_BLOCK, "<red><bold>Picu Market Resesi (-30%)</bold></red>",
                List.of("<gray>Simulasikan penurunan daya beli pasar komoditas.</gray>",
                        "",
                        "<#f5c542>Klik untuk membuka pengaturan pasar.</#f5c542>")));

        // Slot 24: Reset Dynamic Prices
        inventory.setItem(24, createActionItem(Material.WATER_BUCKET, "<aqua><bold>Reset Harga Dinamis</bold></aqua>",
                List.of("<gray>Kembalikan harga pasar ke nilai dasar.</gray>", "<#f5c542>Klik untuk reset fluktuasi pasar.</#f5c542>")));

        // Slot 31: Reload Shop Config
        inventory.setItem(31, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>Muat Ulang ApexsionsShop</bold></red>",
                List.of("<gray>Muat ulang seluruh item, kategori, dan pasar.</gray>", "<#f5c542>Klik untuk memuat ulang.</#f5c542>")));

        // Slot 49: Back Button
        ItemStack backBtn = createActionItem(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                List.of("<gray>Kembali ke menu utama panel administrasi.</gray>"));
        inventory.setItem(49, backBtn);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 49) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new MasterAdminGUI(plugin, player).open();
            return;
        }

        if (slot == 19) { // Inspect 3 Kingdom Shops
            player.closeInventory();
            player.performCommand("shopadmin");
            return;
        }

        if (slot == 20) { // Open Shop
            player.closeInventory();
            player.performCommand("shop");
            return;
        }

        if (slot == 22 || slot == 23 || slot == 24) {
            player.closeInventory();
            player.sendMessage(mm.deserialize("<#f5c542>Toko</#f5c542> <dark_gray>·</dark_gray> <gray>Kelola event pasar dinamis dan harga langsung lewat <#f5c542>/shopadmin</#f5c542>.</gray>"));
            player.performCommand("shopadmin");
            return;
        }

        if (slot == 31) { // Reload
            player.performCommand("shop reload");
            player.sendMessage(mm.deserialize("<#f5c542>Toko</#f5c542> <dark_gray>·</dark_gray> <green>ApexsionsShop berhasil dimuat ulang.</green>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
        }
    }

    private ItemStack createActionItem(Material mat, String name, List<String> loreLines) {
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

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
