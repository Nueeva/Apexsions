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
 * 54-Slot Interactive Sub-Menu for ApexsionsChat administration.
 */
public class ChatAdminSubGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ChatAdminSubGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<aqua><bold>Kontrol ApexsionsChat</bold></aqua>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decor = createGlass(Material.CYAN_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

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
        ItemStack header = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta hMeta = header.getItemMeta();
        if (hMeta != null) {
            hMeta.displayName(mm.deserialize("<aqua><bold>Pusat Moderasi & Chat Apexsions</bold></aqua>"));
            hMeta.lore(List.of(
                    mm.deserialize("<gray>Plugin:</gray> <aqua>ApexsionsChat v1.0.0</aqua>"),
                    mm.deserialize("<gray>Saluran:</gray> <white>Global, Kingdom, Local, Staff</white>"),
                    mm.deserialize("<gray>Filter:</gray> <green>Moderasi 3 Lapis Aktif</green>"),
                    Component.empty(),
                    mm.deserialize("<gray>Pilih kontrol obrolan di bawah.</gray>")
            ));
            header.setItemMeta(hMeta);
        }
        inventory.setItem(4, header);

        // Slot 20: Open Staff Reports GUI (/reports)
        inventory.setItem(20, createActionItem(Material.BOOK, "<red><bold>Kotak Masuk Laporan</bold></red>",
                List.of("<gray>Buka daftar tiket laporan pemain.</gray>", "<#f5c542>Klik untuk membuka menu laporan.</#f5c542>")));

        // Slot 21: Toggle Global Mute
        inventory.setItem(21, createActionItem(Material.BELL, "<#f5c542><bold>Ubah Mute Global</bold></#f5c542>",
                List.of("<gray>Kunci atau buka seluruh saluran chat publik.</gray>", "<#f5c542>Klik untuk mengubah status mute.</#f5c542>")));

        // Slot 22: Clear Global Chat
        inventory.setItem(22, createActionItem(Material.BUCKET, "<#f5c542><bold>Bersihkan Obrolan Global</bold></#f5c542>",
                List.of("<gray>Bersihkan riwayat obrolan di layar semua pemain.</gray>", "<#f5c542>Klik untuk membersihkan chat.</#f5c542>")));

        // Slot 23: Broadcast Global Announcement (GUI Input)
        inventory.setItem(23, createActionItem(Material.OAK_SIGN, "<#f5c542><bold>Siarkan Pengumuman</bold></#f5c542>",
                List.of("<gray>Kirim pengumuman resmi ke seluruh server.</gray>", "<#f5c542>Klik untuk input pesan.</#f5c542>")));

        // Slot 24: Start Chat Game
        inventory.setItem(24, createActionItem(Material.FIREWORK_ROCKET, "<green><bold>Mulai Chat Mini-Game</bold></green>",
                List.of("<gray>Picu event tebak kata atau matematika di chat.</gray>", "<#f5c542>Klik untuk memulai chat game.</#f5c542>")));

        // Slot 31: Reload Chat Plugin
        inventory.setItem(31, createActionItem(Material.REDSTONE_BLOCK, "<red><bold>Muat Ulang ApexsionsChat</bold></red>",
                List.of("<gray>Muat ulang saluran, filter kata, dan pesan chat.</gray>", "<#f5c542>Klik untuk memuat ulang.</#f5c542>")));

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

        if (slot == 20) { // Reports
            player.closeInventory();
            player.performCommand("reports");
            return;
        }

        if (slot == 21) { // Mute Chat
            player.performCommand("apexsionschat mute");
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.5f);
            return;
        }

        if (slot == 22) { // Clear Chat
            player.performCommand("apexsionschat clear");
            player.sendMessage(mm.deserialize("<#f5c542>Chat</#f5c542> <dark_gray>·</dark_gray> <green>Obrolan global berhasil dibersihkan.</green>"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
            return;
        }

        if (slot == 23) { // Broadcast
            plugin.getAdminChatInputManager().startSession(player,
                    "Ketik pesan pengumuman yang ingin disiarkan ke seluruh server:",
                    broadcastText -> {
                        Bukkit.broadcast(mm.deserialize("<#f5c542><bold>Pengumuman</bold></#f5c542> <dark_gray>·</dark_gray> <white>" + broadcastText + "</white>"));
                        for (Player online : Bukkit.getOnlinePlayers()) {
                            online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
                        }
                        open();
                    },
                    this::open
            );
            return;
        }

        if (slot == 24) { // Start Chat Game
            player.performCommand("apexsionschat game start");
            player.sendMessage(mm.deserialize("<#f5c542>Chat</#f5c542> <dark_gray>·</dark_gray> <green>Event chat mini-game dimulai.</green>"));
            player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.8f, 1.2f);
            return;
        }

        if (slot == 31) { // Reload
            player.performCommand("apexsionschat reload");
            player.sendMessage(mm.deserialize("<#f5c542>Chat</#f5c542> <dark_gray>·</dark_gray> <green>ApexsionsChat berhasil dimuat ulang.</green>"));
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
