package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.daily.DailyRewardManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 54-Slot Admin GUI for managing 7-day Daily Login Streak rewards (/daily admin).
 * Styled identically to {@link CoreAdminSubGUI}.
 */
public class AdminDailyRewardListGUI implements InventoryHolder {

    private static final int[] DAY_SLOTS = {19, 20, 21, 22, 23, 24, 25};

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public AdminDailyRewardListGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#1e293b><bold>Editor Hadiah Daily</bold></#1e293b>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decor = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack fill = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, fill);
            }
        }
        inventory.setItem(1, decor);
        inventory.setItem(7, decor);
        inventory.setItem(46, decor);
        inventory.setItem(52, decor);

        DailyRewardManager manager = plugin.getDailyRewardManager();

        // Header Slot 4: Overview
        inventory.setItem(4, createActionItem(
                Material.SUNFLOWER,
                "<#f5c542><bold>Kelola Hadiah Daily (7-Hari Streak)</bold></#f5c542>",
                List.of(
                        "<gray>Berkas Config:</gray> <white>daily-rewards-config.yml</white>",
                        "<gray>Data Streak:</gray> <white>daily-rewards.yml</white> <dark_gray>(terpisah & aman)</dark_gray>",
                        "<gray>Reset Harian:</gray> <aqua>00:00 WIB</aqua>",
                        "",
                        "<gray>Pilih hari di bawah untuk mengatur hadiah.</gray>",
                        "<gray>Setiap perubahan langsung tersimpan otomatis.</gray>"
                )
        ));

        if (manager != null) {
            List<DailyRewardManager.DailyRewardTier> tiers = manager.getTiers();
            for (int i = 0; i < Math.min(DAY_SLOTS.length, tiers.size()); i++) {
                DailyRewardManager.DailyRewardTier tier = tiers.get(i);
                int day = tier.day();
                boolean isPeak = day == 7;
                Material mat = isPeak ? Material.ENDER_CHEST : Material.CHEST;
                String titleColor = isPeak ? "<#f5c542><bold>Hari ke-" + day + " (Puncak)</bold></#f5c542>"
                        : "<aqua><bold>Hari ke-" + day + "</bold></aqua>";

                List<String> lore = new ArrayList<>();
                lore.add("<dark_gray>" + mm.escapeTags(tier.highlightLabel()) + "</dark_gray>");
                lore.add("");
                lore.add("<gray>Hadiah Saat Ini:</gray>");
                lore.add("<dark_gray>·</dark_gray> <green>Rupiah:</green> <white>Rp " + String.format("%,d", tier.rupiah()) + "</white>");
                lore.add("<dark_gray>·</dark_gray> <aqua>Core XP:</aqua> <white>" + tier.coreXp() + " XP</white>");
                lore.add("<dark_gray>·</dark_gray> <yellow>Umpan Virtual:</yellow> <white>" + tier.virtualBait() + "</white>");
                String keyText = (tier.crateKeyId() != null && tier.crateKeyAmount() > 0)
                        ? tier.crateKeyAmount() + "x " + mm.escapeTags(tier.crateKeyId())
                        : "Tidak Ada";
                lore.add("<dark_gray>·</dark_gray> <light_purple>Crate Key:</light_purple> <white>" + keyText + "</white>");
                lore.add("<dark_gray>·</dark_gray> <gold>Bonus Vote Key:</gold> <white>" + tier.bonusVoteKeys() + "x</white>");
                lore.add("");
                lore.add("<#f5c542>▸ Klik</#f5c542> <white>Edit hadiah Hari ke-" + day + "</white>");

                inventory.setItem(DAY_SLOTS[i], createActionItem(mat, titleColor, lore));
            }
        }

        // Row 5 Actions
        // Slot 39: Reload config from YAML
        inventory.setItem(39, createActionItem(
                Material.CLOCK,
                "<aqua><bold>Muat Ulang Config Daily</bold></aqua>",
                List.of(
                        "<gray>Muat ulang hadiah dari <white>daily-rewards-config.yml</white>.</gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Muat ulang sekarang</white>"
                )
        ));

        // Slot 41: Reset all days to default (Shift + Left Click guard)
        inventory.setItem(41, createActionItem(
                Material.REDSTONE_TORCH,
                "<red><bold>Reset Semua ke Default</bold></red>",
                List.of(
                        "<gray>Mengembalikan hadiah Hari 1–7 ke nilai bawaan.</gray>",
                        "<gray>Data streak pemain <green>tidak</green> akan terhapus.</gray>",
                        "",
                        "<red>▸ Shift + Klik Kiri</red> <white>Reset seluruh hari</white>"
                )
        ));

        // Slot 49: Back to Core Admin Panel
        inventory.setItem(49, createActionItem(
                Material.OAK_DOOR,
                "<gray><bold>Kembali ke Panel Core</bold></gray>",
                List.of("<gray>Kembali ke panel ApexsionsCore.</gray>")
        ));

        // Slot 53: Close
        inventory.setItem(53, createActionItem(
                Material.BARRIER,
                "<red><bold>Tutup</bold></red>",
                List.of("<gray>Tutup menu editor.</gray>")
        ));
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!player.hasPermission("apexsions.daily.admin")) {
            player.closeInventory();
            player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
            return;
        }

        int slot = event.getRawSlot();
        DailyRewardManager manager = plugin.getDailyRewardManager();

        if (slot == 53) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == 49) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new CoreAdminSubGUI(plugin, player).open();
            return;
        }

        if (manager == null) return;

        if (slot == 39) {
            manager.loadRewardsConfig();
            player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Config <white>daily-rewards-config.yml</white> dimuat ulang.</green>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
            buildGUI();
            return;
        }

        if (slot == 41) {
            if (event.isShiftClick() && event.isLeftClick()) {
                manager.resetAllTiersToDefault();
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Seluruh hadiah Hari 1–7 dikembalikan ke default.</green>"));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.2f);
                buildGUI();
            } else {
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <yellow>Gunakan <white>Shift + Klik Kiri</white> untuk konfirmasi reset semua hari.</yellow>"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            }
            return;
        }

        for (int i = 0; i < DAY_SLOTS.length; i++) {
            if (slot == DAY_SLOTS[i]) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                new AdminDailyRewardEditorGUI(plugin, player, i + 1).open();
                return;
            }
        }
    }

    private ItemStack createActionItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            List<Component> components = new ArrayList<>();
            for (String l : loreLines) {
                components.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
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
