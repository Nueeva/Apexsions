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
 * 54-Slot Sub-GUI for ApexsionsMedia Administration.
 */
public class MediaAdminSubGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player admin;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MediaAdminSubGUI(ApexsionsCorePlugin plugin, Player admin) {
        this.plugin = plugin;
        this.admin = admin;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Dasbor Media & Banner</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        admin.openInventory(inventory);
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

        // Header Slot 4: Media Info
        ItemStack header = new ItemStack(Material.PAINTING);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<#f5c542><bold>Sistem Banner & Media Apexsions</bold></#f5c542>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>Plugin:</gray> <#f5c542>ApexsionsMedia v1.0.0</#f5c542>"),
                    mm.deserialize("<gray>Raytrace Engine:</gray> <green>Hover Glow Aktif</green>"),
                    mm.deserialize("<gray>Fungsi:</gray> <white>Map Banner Interaktif & Tautan URL</white>"),
                    Component.empty(),
                    mm.deserialize("<gray>Pilih opsi di bawah untuk mengelola banner media.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Actions (Slots 20, 21, 22, 23, 31)
        inventory.setItem(20, createActionItem(Material.ITEM_FRAME, "<#f5c542><bold>Buat Banner Interaktif</bold></#f5c542>",
                List.of("<gray>Buat banner baru pada lokasimu saat ini.</gray>", "<#f5c542>Klik untuk input nama file.</#f5c542>")));

        inventory.setItem(21, createActionItem(Material.GLOW_ITEM_FRAME, "<aqua><bold>Daftar Banner Aktif</bold></aqua>",
                List.of("<gray>Buka panel daftar banner aktif yang terpasang.</gray>", "<#f5c542>Klik untuk membuka Media Admin.</#f5c542>")));

        inventory.setItem(22, createActionItem(Material.COMPASS, "<light_purple><bold>Atur Tautan URL Banner</bold></light_purple>",
                List.of("<gray>Atur tautan web / Discord / Store saat banner diklik.</gray>", "<#f5c542>Klik untuk mengatur URL.</#f5c542>")));

        inventory.setItem(23, createActionItem(Material.GLOWSTONE_DUST, "<#f5c542><bold>Ubah Mode Raytrace Glow</bold></#f5c542>",
                List.of("<gray>Aktifkan atau nonaktifkan efek hover glow saat disorot.</gray>", "<#f5c542>Klik untuk mengubah status.</#f5c542>")));

        inventory.setItem(31, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>Muat Ulang ApexsionsMedia</bold></red>",
                List.of("<gray>Muat ulang gambar, cache map, dan konfigurasi media.</gray>", "<#f5c542>Klik untuk memuat ulang.</#f5c542>")));

        // Bottom Slot 49: Back to Master Hub
        ItemStack backHub = createActionItem(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                List.of("<gray>Kembali ke menu utama panel administrasi.</gray>"));
        inventory.setItem(49, backHub);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 20) { // Create Banner
            plugin.getAdminChatInputManager().startSession(admin,
                    "Ketik nama file image untuk banner baru (contoh: logo.png):",
                    imageFile -> {
                        admin.performCommand("media create " + imageFile);
                        admin.sendMessage(mm.deserialize("<#f5c542>Media</#f5c542> <dark_gray>·</dark_gray> <green>Perintah buat banner dijalankan untuk <white>" + imageFile + "</white>.</green>"));
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 21) { // List Banners GUI
            admin.closeInventory();
            admin.performCommand("media gui");
            return;
        }

        if (slot == 22) { // Set Link
            plugin.getAdminChatInputManager().startSession(admin,
                    "Ketik ID Banner dan URL Link (format: <id> <url>):",
                    input -> {
                        String[] parts = input.split(" ");
                        if (parts.length >= 2) {
                            admin.performCommand("media setlink " + parts[0] + " " + parts[1]);
                            admin.sendMessage(mm.deserialize("<#f5c542>Media</#f5c542> <dark_gray>·</dark_gray> <green>URL banner <white>" + parts[0] + "</white> diatur ke <#f5c542>" + parts[1] + "</#f5c542>.</green>"));
                        } else {
                            admin.sendMessage(mm.deserialize("<red>Format salah! Gunakan: <id> <url></red>"));
                        }
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 23) { // Toggle Glow
            admin.performCommand("media toggleglow");
            admin.sendMessage(mm.deserialize("<#f5c542>Media</#f5c542> <dark_gray>·</dark_gray> <green>Status Raytrace Glow diubah.</green>"));
            admin.playSound(admin.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.5f);
            return;
        }

        if (slot == 31) { // Reload
            admin.performCommand("media reload");
            admin.sendMessage(mm.deserialize("<#f5c542>Media</#f5c542> <dark_gray>·</dark_gray> <green>ApexsionsMedia berhasil dimuat ulang.</green>"));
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
