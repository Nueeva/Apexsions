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
 * 54-Slot Sub-GUI for ApexsionsBattlepass Administration.
 */
public class BattlePassAdminSubGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player admin;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public BattlePassAdminSubGUI(ApexsionsCorePlugin plugin, Player admin) {
        this.plugin = plugin;
        this.admin = admin;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<light_purple><bold>Kontrol BattlePass</bold></light_purple>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        admin.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack borderPane = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decorPane = createGlass(Material.PURPLE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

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

        // Header Slot 4: Season Info
        ItemStack header = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<#f5c542><bold>Status Musim BattlePass</bold></#f5c542>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>Plugin:</gray> <light_purple>ApexsionsBattlepass v1.0.0</light_purple>"),
                    mm.deserialize("<gray>Status Sistem:</gray> <green>Berjalan Normal</green>"),
                    mm.deserialize("<gray>Tipe Akses:</gray> <white>Pass dan Otomasi Quest</white>"),
                    Component.empty(),
                    mm.deserialize("<gray>Pilih opsi di bawah untuk mengelola BattlePass.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Actions (Slots 20, 21, 22, 23, 24, 31)
        inventory.setItem(20, createActionItem(Material.GOLD_BLOCK, "<#f5c542><bold>Berikan Sio / Exsio Pass</bold></#f5c542>",
                List.of("<gray>Beri Sio atau Exsio Pass ke pemain aktif.</gray>", "<#f5c542>Klik untuk memilih pemain.</#f5c542>")));

        inventory.setItem(21, createActionItem(Material.EXPERIENCE_BOTTLE, "<#f5c542><bold>Atur Tier BattlePass Pemain</bold></#f5c542>",
                List.of("<gray>Atur pencapaian tier BattlePass pemain.</gray>", "<#f5c542>Klik untuk mengatur tier.</#f5c542>")));

        inventory.setItem(22, createActionItem(Material.CLOCK, "<aqua><bold>Reset Refresh Toko (Semua)</bold></aqua>",
                List.of("<gray>Reset hitungan refresh toko seluruh pemain hari ini.</gray>", "<#f5c542>Klik untuk mereset.</#f5c542>")));

        inventory.setItem(23, createActionItem(Material.CHEST, "<green><bold>Pratinjau Daftar Hadiah BP</bold></green>",
                List.of("<gray>Buka katalog hadiah level BattlePass.</gray>", "<#f5c542>Klik untuk membuka menu hadiah.</#f5c542>")));

        inventory.setItem(24, createActionItem(Material.ENCHANTED_BOOK, "<light_purple><bold>Buka Panel Penuh (/abp)</bold></light_purple>",
                List.of("<gray>Buka panel kontrol lengkap BattlePass bawaan.</gray>", "<#f5c542>Klik untuk membuka /abp.</#f5c542>")));

        inventory.setItem(31, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>Muat Ulang ApexsionsBattlepass</bold></red>",
                List.of("<gray>Muat ulang seluruh berkas konfigurasi dan quest BP.</gray>", "<#f5c542>Klik untuk memuat ulang.</#f5c542>")));

        // Bottom Slot 49: Back to Master Hub
        ItemStack backHub = createActionItem(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                List.of("<gray>Kembali ke menu utama panel administrasi.</gray>"));
        inventory.setItem(49, backHub);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 20) { // Give Pass GUI
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new BattlePassGivePassGUI(plugin, admin).open();
            return;
        }

        if (slot == 21) { // Set Tier GUI
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new BattlePassSetTierGUI(plugin, admin).open();
            return;
        }

        if (slot == 22) { // Reset Refresh All
            admin.performCommand("abp resetrefresh all");
            admin.sendMessage(mm.deserialize("<#f5c542>BattlePass</#f5c542> <dark_gray>·</dark_gray> <green>Seluruh hitungan refresh harian toko BP berhasil direset.</green>"));
            admin.playSound(admin.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.5f);
            return;
        }

        if (slot == 23) { // Preview BP Rewards
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            admin.closeInventory();
            admin.performCommand("bp");
            return;
        }

        if (slot == 24) { // Open Full ABP Admin Panel
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            admin.closeInventory();
            admin.performCommand("abp");
            return;
        }

        if (slot == 31) { // Reload
            admin.performCommand("abp reload");
            admin.sendMessage(mm.deserialize("<#f5c542>BattlePass</#f5c542> <dark_gray>·</dark_gray> <green>ApexsionsBattlepass berhasil dimuat ulang.</green>"));
            admin.playSound(admin.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            return;
        }

        if (slot == 49) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new MasterAdminGUI(plugin, admin).open();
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
