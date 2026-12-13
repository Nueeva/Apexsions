package com.apexsions.fishing.gui;

import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.service.ShopConfigManager;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dual-Currency Vault Expansion Shop GUI.
 * Reads cached prices from ShopConfigManager, validates cost > 0 & eco.withdraw() boolean,
 * and allows Bedrock Left-Click/tap purchases on both Diamond-only pages and via currency toggle.
 */
public class VaultShopGUI implements InventoryHolder {

    private static final int SLOT_CURRENCY_TOGGLE = 47;
    private static final int SLOT_BACK = 49;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<Integer, Integer> slotToPage = new HashMap<>();

    public VaultShopGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<gold><bold>Toko Halaman Brankas</bold></gold>"));
        render();
    }

    public void open() {
        render();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void render() {
        inventory.clear();
        slotToPage.clear();

        int maxPages = plugin.getMaxVaultPages();
        int rupiahLimit = plugin.getRupiahPageLimit();
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(player.getUniqueId());
        boolean diamondMode = plugin.getVaultStorageManager().getStats(player.getUniqueId()).isPreferDiamondCurrency();
        int unlocked = Math.min(vaultData.getUnlockedPages(), maxPages);

        ItemStack grayGlass = createGuiItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, grayGlass);
            }
        }

        int[] contentSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43,
                44
        };

        int pageCount = Math.min(contentSlots.length, Math.max(0, maxPages - 1));
        for (int i = 0; i < pageCount; i++) {
            int pageNum = i + 2;
            int slot = contentSlots[i];
            slotToPage.put(slot, pageNum);

            ShopConfigManager.VaultPagePrice price = plugin.getShopConfigManager().getVaultPagePrice(pageNum);
            long priceRupiah = price != null ? price.priceRupiah() : 0L;
            int priceDiamond = price != null ? price.priceDiamond() : 0;

            if (pageNum <= unlocked) {
                inventory.setItem(slot, createGuiItem(Material.LIME_STAINED_GLASS_PANE,
                        "<green><bold>Halaman " + pageNum + " (Terbuka)</bold></green>",
                        List.of(
                                "<gray>Kapasitas: <yellow>45 slot</yellow></gray>",
                                "<green>Sudah dimiliki dan siap dipakai.</green>"
                        )));
            } else if (pageNum == unlocked + 1) {
                boolean canUseRupiah = (pageNum <= rupiahLimit && priceRupiah > 0);
                List<String> lore = new ArrayList<>();
                lore.add("<gray>Tambah 45 slot baru untuk brankas memancing.</gray>");
                lore.add("");

                if (canUseRupiah) {
                    lore.add("<gray>Harga Rupiah:</gray> <gold><bold>Rp " + String.format("%,d", priceRupiah) + "</bold></gold>");
                    if (priceDiamond > 0) {
                        lore.add("<gray>Harga Diamond:</gray> <aqua><bold>" + String.format("%,d", priceDiamond) + " Diamond</bold></aqua>");
                    }
                    lore.add("");
                    lore.add("<gray>Mode bayar aktif:</gray> " + (diamondMode ? "<aqua><bold>Diamond</bold></aqua>" : "<gold><bold>Rupiah</bold></gold>"));
                    lore.add("<yellow>Tap / Klik:</yellow> <white>Beli dengan " + (diamondMode ? "<aqua>Diamond</aqua>" : "<gold>Rupiah</gold>") + "</white>");
                } else {
                    lore.add("<gray>Khusus mata uang <aqua>Diamond</aqua> (Halaman " + (rupiahLimit + 1) + "-" + maxPages + ").</gray>");
                    lore.add("<gray>Harga:</gray> <aqua><bold>" + String.format("%,d", priceDiamond) + " Diamond</bold></aqua>");
                    lore.add("");
                    lore.add("<aqua>Tap / Klik:</aqua> <white>Beli dengan Diamond</white>");
                }

                Material mat = canUseRupiah ? Material.GOLD_BLOCK : Material.DIAMOND_BLOCK;
                inventory.setItem(slot, createGuiItem(mat,
                        "<gold><bold>Buka Halaman " + pageNum + "</bold></gold>",
                        lore));
            } else {
                inventory.setItem(slot, createGuiItem(Material.BARRIER,
                        "<red><bold>Halaman " + pageNum + " (Terkunci)</bold></red>",
                        List.of("<dark_gray>Buka Halaman " + (pageNum - 1) + " terlebih dahulu.</dark_gray>")));
            }
        }

        // Slot 4: Header Info
        inventory.setItem(4, createGuiItem(Material.CHEST,
                "<gold><bold>Ekspansi Brankas Mancing</bold></gold>",
                List.of(
                        "<gray>Halaman terbuka: <gold><bold>" + unlocked + " / " + maxPages + "</bold></gold></gray>",
                        "<gray>Halaman 2-" + rupiahLimit + ": <yellow>Rupiah / Diamond</yellow></gray>",
                        "<gray>Halaman " + (rupiahLimit + 1) + "-" + maxPages + ": <aqua>Khusus Diamond</aqua></gray>"
                )));

        // Slot 47: Bedrock-friendly Currency Mode Toggle
        inventory.setItem(SLOT_CURRENCY_TOGGLE, createGuiItem(
                diamondMode ? Material.DIAMOND : Material.GOLD_INGOT,
                "<yellow><bold>Mode Bayar: " + (diamondMode ? "<aqua>Diamond</aqua>" : "<gold>Rupiah</gold>") + "</bold></yellow>",
                List.of(
                        "<gray>Berlaku untuk halaman dual-currency (Hal. 2-" + rupiahLimit + ").</gray>",
                        "<gray>Halaman " + (rupiahLimit + 1) + "-" + maxPages + " selalu menggunakan Diamond.</gray>",
                        "",
                        "<yellow>Klik / Tap untuk ganti mata uang</yellow>"
                )));

        // Slot 49: Back Button
        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Brankas</bold></yellow>",
                List.of("<gray>Klik untuk kembali ke penyimpanan.</gray>")));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();

        if (slot == SLOT_BACK) {
            new FishingVaultGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        var stats = plugin.getVaultStorageManager().getStats(player.getUniqueId());
        if (slot == SLOT_CURRENCY_TOGGLE) {
            boolean next = !stats.isPreferDiamondCurrency();
            stats.setPreferDiamondCurrency(next);
            plugin.getVaultStorageManager().savePlayerData(player.getUniqueId());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, next ? 1.3f : 1.0f);
            render();
            return;
        }

        Integer targetPageObj = slotToPage.get(slot);
        if (targetPageObj == null) {
            return;
        }
        int targetPage = targetPageObj;

        int maxPages = plugin.getMaxVaultPages();
        int rupiahLimit = plugin.getRupiahPageLimit();
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(player.getUniqueId());
        boolean diamondMode = plugin.getVaultStorageManager().getStats(player.getUniqueId()).isPreferDiamondCurrency();
        int unlocked = Math.min(vaultData.getUnlockedPages(), maxPages);

        if (targetPage <= unlocked) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Halaman " + targetPage + " sudah Anda miliki.</yellow>"));
            return;
        }

        if (targetPage > unlocked + 1) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Buka Halaman " + (unlocked + 1) + " terlebih dahulu.</red>"));
            return;
        }

        ShopConfigManager.VaultPagePrice price = plugin.getShopConfigManager().getVaultPagePrice(targetPage);
        if (price == null) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Harga Halaman " + targetPage + " belum dikonfigurasi di vault-prices.yml.</red>"));
            return;
        }

        long priceRupiah = price.priceRupiah();
        int priceDiamond = price.priceDiamond();

        // Pages > rupiahLimit: always use Diamond; dual-currency pages obey player's Currency Toggle!
        boolean diamondOnly = targetPage > rupiahLimit || priceRupiah <= 0;
        boolean buyWithDiamond = diamondOnly || stats.isPreferDiamondCurrency();

        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();

        if (buyWithDiamond) {
            if (priceDiamond <= 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Pembelian Halaman " + targetPage + " dengan Diamond tidak tersedia.</red>"));
                return;
            }
            if (!eco.has(player.getUniqueId(), "diamond", priceDiamond)) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Diamond tidak mencukupi. Dibutuhkan <aqua>" + String.format("%,d", priceDiamond) + " Diamond</aqua>.</red>"));
                return;
            }
            boolean withdrawn = eco.withdraw(player.getUniqueId(), "diamond", priceDiamond);
            if (!withdrawn) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses penarikan Diamond. Pembelian dibatalkan.</red>"));
                return;
            }
            completePurchase(targetPage, String.format("%,d Diamond", priceDiamond));
        } else {
            if (priceRupiah <= 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Pembelian Halaman " + targetPage + " dengan Rupiah tidak tersedia.</red>"));
                return;
            }
            if (!eco.has(player.getUniqueId(), "rupiah", priceRupiah)) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Rupiah tidak mencukupi. Dibutuhkan <yellow>Rp " + String.format("%,d", priceRupiah) + "</yellow>.</red>"));
                return;
            }
            boolean withdrawn = eco.withdraw(player.getUniqueId(), "rupiah", priceRupiah);
            if (!withdrawn) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses penarikan Rupiah. Pembelian dibatalkan.</red>"));
                return;
            }
            completePurchase(targetPage, "Rp " + String.format("%,d", priceRupiah));
        }
    }

    private void completePurchase(int page, String formattedCost) {
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(player.getUniqueId());
        vaultData.setUnlockedPages(page);
        plugin.getVaultStorageManager().savePlayerData(player.getUniqueId());

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membuka <gold>Brankas Halaman " + page + "</gold> seharga <yellow>" + formattedCost + "</yellow>.</green>"));
        render();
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
