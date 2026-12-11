package com.apexsions.fishing.gui;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.PlayerVaultData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Interactive Fishing Vault GUI with bottom navigation bar (Slots 45-53),
 * strict fishing-only item enforcement (Slots 0-44), SWAP_OFFHAND protection,
 * and concurrent session locking to prevent duplication or auto-deposit overwrite.
 */
public class FishingVaultGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final UUID targetUuid;
    private final String targetName;
    private final boolean adminMode;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private int currentPage;
    private final int totalUnlockedPages;
    private final int maxPages;

    public static final int SLOT_PREV = 45;
    public static final int SLOT_SHOP = 46;
    public static final int SLOT_SELL = 47;
    public static final int SLOT_JUMP = 48;
    public static final int SLOT_INFO = 49;
    public static final int SLOT_SORT = 50;
    public static final int SLOT_DEPOSIT_ALL = 51;
    public static final int SLOT_STATUS = 52;
    public static final int SLOT_NEXT = 53;

    public FishingVaultGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this(plugin, player, player.getUniqueId(), player.getName(), 1, false);
    }

    public FishingVaultGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player, int page) {
        this(plugin, player, player.getUniqueId(), player.getName(), page, false);
    }

    public FishingVaultGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player, @NotNull UUID targetUuid, @NotNull String targetName, int page, boolean adminMode) {
        this.plugin = plugin;
        this.player = player;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.adminMode = adminMode;

        this.maxPages = plugin.getMaxVaultPages();
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(targetUuid);
        this.totalUnlockedPages = Math.max(1, Math.min(vaultData.getUnlockedPages(), maxPages));
        this.currentPage = Math.max(1, Math.min(page, totalUnlockedPages));

        String title = adminMode
                ? "<dark_red><bold>Admin Brankas:</bold></dark_red> <yellow>" + targetName + "</yellow> <gray>(Hal. " + currentPage + "/" + totalUnlockedPages + ")</gray>"
                : "<gold><bold>Brankas Mancing</bold></gold> <dark_gray>|</dark_gray> <yellow>Hal. " + currentPage + "/" + totalUnlockedPages + "</yellow>";

        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize(title));
    }

    public boolean open() {
        FishingVaultGUI existing = plugin.getVaultStorageManager().getActiveVaultSession(targetUuid);
        if (existing != null && existing != this && existing.isViewerStillViewing()) {
            if (!existing.getViewerUuid().equals(player.getUniqueId())) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Brankas ini sedang dibuka oleh pemain lain atau admin. Tunggu hingga ditutup.</red>"));
                return false;
            }
            // Same viewer switching pages: flush existing page before loading next
            existing.saveCurrentPageToMemory();
        }

        loadPage(currentPage);
        player.openInventory(inventory);
        plugin.getVaultStorageManager().registerVaultSession(targetUuid, this);
        return true;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public @NotNull UUID getViewerUuid() {
        return player.getUniqueId();
    }

    public @NotNull UUID getTargetUuid() {
        return targetUuid;
    }

    public boolean isViewerStillViewing() {
        return player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == this;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void loadPage(int page) {
        this.currentPage = Math.max(1, Math.min(page, totalUnlockedPages));
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(targetUuid);
        ItemStack[] items = vaultData.getPage(currentPage);

        for (int i = 0; i < PlayerVaultData.SLOTS_PER_PAGE; i++) {
            inventory.setItem(i, items[i] != null ? items[i].clone() : null);
        }

        renderNavigationBar();
    }

    private void renderNavigationBar() {
        // Slot 45: Prev Page
        if (currentPage > 1) {
            inventory.setItem(SLOT_PREV, createGuiItem(Material.ARROW,
                    "<yellow><bold>Halaman Sebelumnya</bold></yellow>",
                    List.of(
                            "<gray>Pindah ke Halaman <gold>" + (currentPage - 1) + "</gold>.</gray>"
                    )));
        } else {
            inventory.setItem(SLOT_PREV, createGuiItem(Material.GRAY_STAINED_GLASS_PANE,
                    "<dark_gray>Halaman Pertama</dark_gray>",
                    List.of("<gray>Anda sedang berada di halaman pertama.</gray>")));
        }

        // Slot 46: Vault Expansion Shop
        inventory.setItem(SLOT_SHOP, createGuiItem(Material.EMERALD,
                "<green><bold>Beli Tambahan Halaman</bold></green>",
                List.of(
                        "<gray>Buka kapasitas hingga " + maxPages + " halaman.</gray>",
                        "<gray>Mendukung pembayaran Rupiah dan Diamond.</gray>",
                        "",
                        "<yellow>Klik untuk membuka Toko Brankas</yellow>"
                )));

        // Slot 47: Quick Sell Fish
        inventory.setItem(SLOT_SELL, createGuiItem(Material.GOLD_INGOT,
                "<gold><bold>Jual Ikan</bold></gold>",
                List.of(
                        "<gray>Jual hasil tangkapan ikan segar</gray>",
                        "<gray>untuk mendapatkan Rupiah.</gray>",
                        "",
                        "<yellow>Klik untuk membuka Menu Jual</yellow>"
                )));

        // Slot 48: Jump Page
        inventory.setItem(SLOT_JUMP, createGuiItem(Material.COMPASS,
                "<aqua><bold>Lompat Halaman</bold></aqua>",
                List.of(
                        "<gray>Halaman aktif: <gold>" + currentPage + " / " + totalUnlockedPages + "</gold></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <gray>Maju +5 halaman</gray>",
                        "<yellow>Klik Kanan:</yellow> <gray>Mundur -5 halaman</gray>",
                        "<yellow>Shift + Klik:</yellow> <gray>Halaman pertama / terakhir</gray>"
                )));

        // Slot 49: Info Status
        inventory.setItem(SLOT_INFO, createGuiItem(Material.BOOK,
                "<yellow><bold>Informasi Brankas</bold></yellow>",
                List.of(
                        "<gray>Pemilik: <white>" + targetName + "</white></gray>",
                        "<gray>Halaman aktif: <gold>" + currentPage + " / " + totalUnlockedPages + "</gold></gray>",
                        "<gray>Batas maksimal: <aqua>" + maxPages + " halaman</aqua></gray>",
                        "",
                        "<green>Khusus barang memancing</green>",
                        "<dark_gray>(Ikan, sampah laut, harta karun, pancingan)</dark_gray>"
                )));

        // Slot 50: Sort Vault
        inventory.setItem(SLOT_SORT, createGuiItem(Material.HOPPER,
                "<light_purple><bold>Urutkan Halaman Ini</bold></light_purple>",
                List.of(
                        "<gray>Urutkan ikan di halaman ini</gray>",
                        "<gray>berdasarkan harga dan bobot tertinggi.</gray>",
                        "",
                        "<yellow>Klik untuk mengurutkan</yellow>"
                )));

        // Slot 51: Deposit All from Inventory
        inventory.setItem(SLOT_DEPOSIT_ALL, createGuiItem(Material.CHEST,
                "<gold><bold>Masukkan Semua Hasil Mancing</bold></gold>",
                List.of(
                        "<gray>Pindahkan semua ikan dan hasil pancingan</gray>",
                        "<gray>dari inventori ke halaman ini.</gray>",
                        "<dark_gray>(Pancingan dan item di tangan tetap aman)</dark_gray>",
                        "",
                        "<yellow>Klik untuk memindahkan</yellow>"
                )));

        // Slot 52: Status Indicator
        inventory.setItem(SLOT_STATUS, createGuiItem(Material.LIME_STAINED_GLASS_PANE,
                "<green><bold>Halaman Terbuka</bold></green>",
                List.of(
                        "<gray>Kapasitas: <yellow>45 slot per halaman</yellow></gray>"
                )));

        // Slot 53: Next Page (properly handles final max page without showing "Halaman 31")
        if (currentPage < totalUnlockedPages) {
            inventory.setItem(SLOT_NEXT, createGuiItem(Material.ARROW,
                    "<yellow><bold>Halaman Berikutnya</bold></yellow>",
                    List.of(
                            "<gray>Pindah ke Halaman <gold>" + (currentPage + 1) + "</gold>.</gray>"
                    )));
        } else if (currentPage >= maxPages) {
            inventory.setItem(SLOT_NEXT, createGuiItem(Material.GRAY_STAINED_GLASS_PANE,
                    "<dark_gray>Halaman Terakhir</dark_gray>",
                    List.of("<gray>Anda sudah mencapai batas maksimal (" + maxPages + " halaman).</gray>")));
        } else {
            inventory.setItem(SLOT_NEXT, createGuiItem(Material.BARRIER,
                    "<red><bold>Halaman " + (currentPage + 1) + " Terkunci</bold></red>",
                    List.of(
                            "<gray>Buka halaman berikutnya di Toko Brankas.</gray>",
                            "<yellow>Klik untuk membuka Toko Brankas</yellow>"
                    )));
        }
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        // Block F-key offhand swap everywhere to prevent filter bypass & duplication
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            event.setCancelled(true);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        int rawSlot = event.getRawSlot();

        // 1. Clicks on Navigation Bar (Slots 45-53)
        if (rawSlot >= 45 && rawSlot < 54) {
            event.setCancelled(true);
            handleNavClick(rawSlot, event.getClick());
            return;
        }

        // 2. Clicks in Top Inventory (Slots 0-44)
        if (rawSlot >= 0 && rawSlot < 45) {
            ItemStack cursorItem = event.getCursor();
            if (cursorItem != null && !cursorItem.getType().isAir()) {
                if (!plugin.getLootGenerator().isFishingItem(cursorItem)) {
                    event.setCancelled(true);
                    sendInvalidItemFeedback();
                    return;
                }
            }

            if (event.getClick() == ClickType.NUMBER_KEY) {
                int hotbarSlot = event.getHotbarButton();
                if (hotbarSlot >= 0 && hotbarSlot < 9) {
                    ItemStack hotbarItem = player.getInventory().getItem(hotbarSlot);
                    if (hotbarItem != null && !hotbarItem.getType().isAir() && !plugin.getLootGenerator().isFishingItem(hotbarItem)) {
                        event.setCancelled(true);
                        sendInvalidItemFeedback();
                        return;
                    }
                }
            }

            if (event.getClick() == ClickType.DOUBLE_CLICK) {
                if (cursorItem != null && !cursorItem.getType().isAir() && !plugin.getLootGenerator().isFishingItem(cursorItem)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }

        // 3. Shift-Clicking from player inventory into vault
        if (event.isShiftClick() && event.getView().getBottomInventory().equals(event.getClickedInventory())) {
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && !clickedItem.getType().isAir()) {
                if (!plugin.getLootGenerator().isFishingItem(clickedItem)) {
                    event.setCancelled(true);
                    sendInvalidItemFeedback();
                    return;
                }
            }
        }

        Bukkit.getScheduler().runTask(plugin, this::saveCurrentPageToMemory);
    }

    private void sendInvalidItemFeedback() {
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
        player.sendMessage(plugin.configMessage(
                "vault-invalid-item",
                "<red>Brankas hanya menerima ikan, hasil pancingan, dan alat pancing.</red>"
        ));
    }

    public void handleDrag(@NotNull InventoryDragEvent event) {
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= 45 && rawSlot < 54) {
                event.setCancelled(true);
                return;
            }
            if (rawSlot >= 0 && rawSlot < 45) {
                ItemStack item = event.getOldCursor();
                if (!plugin.getLootGenerator().isFishingItem(item)) {
                    event.setCancelled(true);
                    sendInvalidItemFeedback();
                    return;
                }
            }
        }
        Bukkit.getScheduler().runTask(plugin, this::saveCurrentPageToMemory);
    }

    public void handleClose(@NotNull InventoryCloseEvent event) {
        saveCurrentPageToMemory();
        plugin.getVaultStorageManager().unregisterVaultSession(targetUuid, this);
        plugin.getVaultStorageManager().savePlayerData(targetUuid);
    }

    private void handleNavClick(int slot, ClickType click) {
        switch (slot) {
            case SLOT_PREV -> {
                if (currentPage > 1) {
                    saveCurrentPageToMemory();
                    new FishingVaultGUI(plugin, player, targetUuid, targetName, currentPage - 1, adminMode).open();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                }
            }
            case SLOT_NEXT -> {
                if (currentPage < totalUnlockedPages) {
                    saveCurrentPageToMemory();
                    new FishingVaultGUI(plugin, player, targetUuid, targetName, currentPage + 1, adminMode).open();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                } else if (currentPage < maxPages) {
                    saveCurrentPageToMemory();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    new VaultShopGUI(plugin, player).open();
                } else {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.9f);
                }
            }
            case SLOT_SHOP -> {
                saveCurrentPageToMemory();
                new VaultShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            }
            case SLOT_SELL -> {
                saveCurrentPageToMemory();
                new FishSellGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            }
            case SLOT_JUMP -> {
                saveCurrentPageToMemory();
                int target;
                if (click.isShiftClick()) {
                    target = (currentPage == 1) ? totalUnlockedPages : 1;
                } else if (click.isRightClick()) {
                    target = Math.max(1, currentPage - 5);
                } else {
                    target = Math.min(totalUnlockedPages, currentPage + 5);
                }
                if (target != currentPage) {
                    new FishingVaultGUI(plugin, player, targetUuid, targetName, target, adminMode).open();
                    player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
                }
            }
            case SLOT_SORT -> sortVaultItems();
            case SLOT_DEPOSIT_ALL -> depositAllFromInventory();
            default -> {}
        }
    }

    private void sortVaultItems() {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < PlayerVaultData.SLOTS_PER_PAGE; i++) {
            ItemStack is = inventory.getItem(i);
            if (is != null && !is.getType().isAir()) {
                items.add(is);
            }
        }

        items.sort((a, b) -> {
            double priceA = plugin.getLootGenerator().getFishPrice(a);
            double priceB = plugin.getLootGenerator().getFishPrice(b);
            if (Double.compare(priceB, priceA) != 0) {
                return Double.compare(priceB, priceA);
            }
            double wA = plugin.getLootGenerator().getFishWeight(a);
            double wB = plugin.getLootGenerator().getFishWeight(b);
            return Double.compare(wB, wA);
        });

        for (int i = 0; i < PlayerVaultData.SLOTS_PER_PAGE; i++) {
            inventory.setItem(i, i < items.size() ? items.get(i) : null);
        }

        saveCurrentPageToMemory();
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.4f);
        player.sendMessage(plugin.prefixedMessage("<green>Brankas Halaman " + currentPage + " berhasil diurutkan.</green>"));
    }

    private void depositAllFromInventory() {
        int moved = 0;
        Inventory pInv = player.getInventory();
        int heldSlot = player.getInventory().getHeldItemSlot();

        for (int s = 0; s < 36; s++) {
            if (s == heldSlot) continue;

            ItemStack item = pInv.getItem(s);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFishingItem(item)) {
                if (item.getType() == Material.FISHING_ROD) continue;

                for (int vSlot = 0; vSlot < PlayerVaultData.SLOTS_PER_PAGE; vSlot++) {
                    ItemStack vItem = inventory.getItem(vSlot);
                    if (vItem == null || vItem.getType().isAir()) {
                        inventory.setItem(vSlot, item);
                        pInv.setItem(s, null);
                        moved++;
                        break;
                    }
                }
            }
        }

        if (moved > 0) {
            saveCurrentPageToMemory();
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
            player.sendMessage(plugin.prefixedMessage("<green>Berhasil memindahkan <gold>" + moved + " item pancingan</gold> ke brankas.</green>"));
        } else {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Tidak ada hasil pancingan yang dapat dipindahkan atau halaman ini penuh.</yellow>"));
        }
    }

    public void saveCurrentPageToMemory() {
        ItemStack[] items = new ItemStack[PlayerVaultData.SLOTS_PER_PAGE];
        for (int i = 0; i < PlayerVaultData.SLOTS_PER_PAGE; i++) {
            items[i] = inventory.getItem(i);
        }
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(targetUuid);
        vaultData.setPage(currentPage, items);
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(mm.deserialize(l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
