package com.apexsions.fishing.gui;

import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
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
import java.util.Locale;
import java.util.Map;

/**
 * Fish Selling GUI.
 * Strictly accepts ONLY fish items (CatchType.FISH), blocks SWAP_OFFHAND,
 * verifies economy deposit succeeds BEFORE consuming fish, and protects offhand trophy fish during quick-sell.
 */
public class FishSellGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int DROP_SLOTS_COUNT = 45; // Slots 0 to 44
    public static final int SLOT_BACK = 45;
    public static final int SLOT_QUICK_SELL = 47;
    public static final int SLOT_APPRAISAL = 49;
    public static final int SLOT_CONFIRM_SELL = 51;
    public static final int SLOT_CANCEL = 53;

    public FishSellGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<gold><bold>Pasar Jual Ikan</bold></gold>"));
        renderBottomBar();
    }

    public void open() {
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void renderBottomBar() {
        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Brankas</bold></yellow>",
                List.of("<gray>Tutup meja jual dan kembali ke brankas.</gray>")));

        inventory.setItem(SLOT_QUICK_SELL, createGuiItem(Material.GOLD_BLOCK,
                "<gold><bold>Jual Cepat dari Inventori</bold></gold>",
                List.of(
                        "<gray>Jual semua ikan segar di inventori utama Anda.</gray>",
                        "<dark_gray>(Ikan di tangan kiri / offhand tidak ikut terjual)</dark_gray>",
                        "",
                        "<yellow>Klik untuk menjual sekarang</yellow>"
                )));

        updateAppraisal();

        inventory.setItem(SLOT_CONFIRM_SELL, createGuiItem(Material.LIME_CONCRETE,
                "<green><bold>Konfirmasi Jual Isi Kotak</bold></green>",
                List.of(
                        "<gray>Jual seluruh ikan yang Anda letakkan</gray>",
                        "<gray>pada kotak di atas ke saldo Rupiah.</gray>",
                        "",
                        "<green>Klik untuk konfirmasi penjualan</green>"
                )));

        inventory.setItem(SLOT_CANCEL, createGuiItem(Material.RED_CONCRETE,
                "<red><bold>Kembalikan Semua Ikan</bold></red>",
                List.of("<gray>Kembalikan ikan di kotak ke inventori Anda.</gray>")));

        ItemStack grayGlass = createGuiItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        int[] decors = {46, 48, 50, 52};
        for (int d : decors) {
            inventory.setItem(d, grayGlass);
        }
    }

    public void updateAppraisal() {
        int fishCount = 0;
        int primeCount = 0;
        double totalWeight = 0.0;
        double totalPrice = 0.0;

        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                fishCount += item.getAmount();
                totalWeight += plugin.getLootGenerator().getFishWeight(item) * item.getAmount();
                double base = plugin.getLootGenerator().getFishPrice(item);
                double eff = plugin.getLootGenerator().getEffectiveSellPrice(item);
                if (eff > base + 0.01) primeCount += item.getAmount();
                totalPrice += eff;
            }
        }

        List<String> appLore = new ArrayList<>();
        appLore.add("<gray>Ikan di kotak: <gold><bold>" + fishCount + " ekor</bold></gold></gray>");
        appLore.add("<gray>Total bobot: <yellow>" + String.format(Locale.US, "%.2f", totalWeight) + " kg</yellow></gray>");
        if (primeCount > 0) {
            appLore.add("<gold>★ Termasuk " + primeCount + " Ikan Primadona (x1.5)!</gold>");
        }
        appLore.add("");
        appLore.add("<yellow>Total pendapatan: <gold><bold>Rp " + String.format("%,d", Math.round(totalPrice)) + "</bold></gold></yellow>");
        inventory.setItem(SLOT_APPRAISAL, createGuiItem(Material.EMERALD,
                "<#38bdf8><bold>Taksiran Harga Jual</bold></#38bdf8>",
                appLore));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        // Block F-key offhand swap on all clicks to prevent bypass/duplication
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            event.setCancelled(true);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        int rawSlot = event.getRawSlot();

        // 1. Clicks on Bottom Action Bar (Slots 45-53)
        if (rawSlot >= DROP_SLOTS_COUNT && rawSlot < 54) {
            event.setCancelled(true);
            handleActionBarClick(rawSlot);
            return;
        }

        // 2. Placing item into Top Drop Slots (Slots 0-44)
        if (rawSlot >= 0 && rawSlot < DROP_SLOTS_COUNT) {
            ItemStack cursorItem = event.getCursor();
            if (cursorItem != null && !cursorItem.getType().isAir()) {
                if (!plugin.getLootGenerator().isFish(cursorItem)) {
                    event.setCancelled(true);
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Meja jual hanya menerima ikan segar hasil tangkapan.</red>"));
                    return;
                }
            }

            if (event.getClick() == ClickType.NUMBER_KEY) {
                int hotbarSlot = event.getHotbarButton();
                if (hotbarSlot >= 0 && hotbarSlot < 9) {
                    ItemStack hotbarItem = player.getInventory().getItem(hotbarSlot);
                    if (hotbarItem != null && !hotbarItem.getType().isAir() && !plugin.getLootGenerator().isFish(hotbarItem)) {
                        event.setCancelled(true);
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                        player.sendMessage(plugin.prefixedMessage("<red>Item dari hotbar bukan ikan segar hasil tangkapan.</red>"));
                        return;
                    }
                }
            }

            if (event.getClick() == ClickType.DOUBLE_CLICK) {
                if (cursorItem != null && !cursorItem.getType().isAir() && !plugin.getLootGenerator().isFish(cursorItem)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }

        // 3. Shift-Clicking from player inventory into sell box
        if (event.isShiftClick() && event.getView().getBottomInventory().equals(event.getClickedInventory())) {
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && !clickedItem.getType().isAir()) {
                if (!plugin.getLootGenerator().isFish(clickedItem)) {
                    event.setCancelled(true);
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Item ini bukan ikan segar dan tidak dapat dijual di sini.</red>"));
                    return;
                }
            }
        }

        Bukkit.getScheduler().runTask(plugin, this::updateAppraisal);
    }

    public void handleDrag(@NotNull InventoryDragEvent event) {
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= DROP_SLOTS_COUNT && rawSlot < 54) {
                event.setCancelled(true);
                return;
            }
            if (rawSlot >= 0 && rawSlot < DROP_SLOTS_COUNT) {
                ItemStack item = event.getOldCursor();
                if (!plugin.getLootGenerator().isFish(item)) {
                    event.setCancelled(true);
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Meja jual hanya menerima ikan segar hasil tangkapan.</red>"));
                    return;
                }
            }
        }
        Bukkit.getScheduler().runTask(plugin, this::updateAppraisal);
    }

    public void handleClose(@NotNull InventoryCloseEvent event) {
        returnRemainingItems();
    }

    private void handleActionBarClick(int slot) {
        switch (slot) {
            case SLOT_BACK -> {
                returnRemainingItems();
                new FishingVaultGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_QUICK_SELL -> quickSellAllFromInventory();
            case SLOT_CONFIRM_SELL -> confirmSellBox();
            case SLOT_CANCEL -> {
                returnRemainingItems();
                updateAppraisal();
                player.playSound(player.getLocation(), Sound.BLOCK_CHEST_CLOSE, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<yellow>Semua ikan di kotak dikembalikan ke inventori Anda.</yellow>"));
            }
            default -> {}
        }
    }

    private void confirmSellBox() {
        List<Integer> slotsToSell = new ArrayList<>();
        int count = 0;
        double totalRevenue = 0.0;
        double totalWeight = 0.0;

        // 1. Inspect and total WITHOUT removing any items yet
        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                double price = plugin.getLootGenerator().getEffectiveSellPrice(item);
                if (price <= 0.0) continue;
                slotsToSell.add(i);
                count += item.getAmount();
                totalWeight += plugin.getLootGenerator().getFishWeight(item) * item.getAmount();
                totalRevenue += price;
            }
        }

        if (count == 0 || totalRevenue <= 0.0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.configMessage("sell-no-fish", "<yellow>Tidak ada ikan yang dapat dijual.</yellow>"));
            return;
        }

        // 2. Verify economy is available and deposit succeeds BEFORE consuming fish
        if (!depositRupiahSafely(totalRevenue)) {
            return;
        }

        // 3. Consume sold fish only after confirmed deposit
        for (int slot : slotsToSell) {
            inventory.setItem(slot, null);
        }
        if (plugin.getGuideService() != null) {
            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_SELL_GUT);
        }

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        player.sendMessage(plugin.configMessage(
                "sell-success",
                "<green>Berhasil menjual <gold>%d ekor ikan</gold> (<yellow>%.2f kg</yellow>) seharga <gold><bold>Rp %s</bold></gold>.</green>",
                count,
                totalWeight,
                String.format("%,d", Math.round(totalRevenue))
        ));

        updateAppraisal();
    }

    private void quickSellAllFromInventory() {
        List<Integer> slotsToSell = new ArrayList<>();
        int count = 0;
        double totalRevenue = 0.0;
        double totalWeight = 0.0;

        // Scan ONLY main storage slots (0..35) so offhand (slot 40) trophy fish are never silently sold
        Inventory pInv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack item = pInv.getItem(i);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                double price = plugin.getLootGenerator().getEffectiveSellPrice(item);
                if (price <= 0.0) continue;
                slotsToSell.add(i);
                count += item.getAmount();
                totalWeight += plugin.getLootGenerator().getFishWeight(item) * item.getAmount();
                totalRevenue += price;
            }
        }

        if (count == 0 || totalRevenue <= 0.0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.configMessage("sell-no-fish", "<yellow>Tidak ada ikan yang dapat dijual.</yellow>"));
            return;
        }

        // Verify economy is available and deposit succeeds BEFORE removing fish from inventory
        if (!depositRupiahSafely(totalRevenue)) {
            return;
        }

        for (int slot : slotsToSell) {
            pInv.setItem(slot, null);
        }

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f);
        player.sendMessage(plugin.configMessage(
                "sell-success",
                "<green>Berhasil menjual <gold>%d ekor ikan</gold> (<yellow>%.2f kg</yellow>) seharga <gold><bold>Rp %s</bold></gold>.</green>",
                count,
                totalWeight,
                String.format("%,d", Math.round(totalRevenue))
        ));
    }

    private boolean depositRupiahSafely(double amount) {
        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia. Ikan Anda tidak dihapus.</red>"));
            return false;
        }
        try {
            ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
            if (eco.getCurrency("rupiah") == null) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Mata uang Rupiah sedang tidak aktif. Transaksi dibatalkan.</red>"));
                return false;
            }
            eco.deposit(player.getUniqueId(), "rupiah", amount);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().severe("Gagal menyetor hasil penjualan ikan untuk " + player.getName() + ": " + t.getMessage());
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses pembayaran. Ikan Anda tetap aman.</red>"));
            return false;
        }
    }

    private void returnRemainingItems() {
        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir()) {
                inventory.setItem(i, null);
                Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
                for (ItemStack drop : leftover.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
            }
        }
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
