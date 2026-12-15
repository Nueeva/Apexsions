package com.apexsions.shop.gui;

import com.apexsions.shop.ApexsionsShop;
import com.apexsions.shop.category.ShopItem;
import com.apexsions.shop.dynamic.DynamicPriceCalculator.PriceResult;
import com.apexsions.shop.gui.core.ShopGui;
import com.apexsions.shop.gui.core.ShopGuiButton;
import com.apexsions.shop.gui.core.ShopItemBuilder;
import com.apexsions.shop.gui.navigation.BackButton;
import com.apexsions.shop.util.InventoryUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class QuantitySelectMenu extends ShopGui {

    private final ShopItem shopItem;
    private final String kingdomOverride;

    public QuantitySelectMenu(ApexsionsShop plugin, Player player, ShopItem shopItem, ShopGui parent) {
        this(plugin, player, shopItem, parent, null);
    }

    public QuantitySelectMenu(ApexsionsShop plugin, Player player, ShopItem shopItem, ShopGui parent, String kingdomOverride) {
        super(plugin, player, "<dark_gray>[ TRANSAKSI: " + shopItem.getDisplayName() + (kingdomOverride != null ? " (" + kingdomOverride.toUpperCase() + ")" : "") + " ]</dark_gray>", 45, parent);
        this.shopItem = shopItem;
        this.kingdomOverride = kingdomOverride;
    }

    @Override
    public void initialize() {
        fillBorder();

        PriceResult buy1 = plugin.getDynamicPriceCalculator().calculateBuyPrice(shopItem, player, 1, kingdomOverride);
        PriceResult buy64 = plugin.getDynamicPriceCalculator().calculateBuyPrice(shopItem, player, 64, kingdomOverride);
        PriceResult sell1 = plugin.getDynamicPriceCalculator().calculateSellPrice(shopItem, player, 1, kingdomOverride);
        PriceResult sell64 = plugin.getDynamicPriceCalculator().calculateSellPrice(shopItem, player, 64, kingdomOverride);

        int playerHas = InventoryUtil.countItems(player, shopItem.getMaterial());
        double balance = plugin.getEconomyHook().getBalance(player);

        // 1. Center Item Preview Card (Slot 4)
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Kategori: <gold>" + shopItem.getCategory().getDisplayName() + "</gold></gray>");
        lore.add(" ");
        lore.add("<green>Harga Beli: <gold>" + plugin.getEconomyHook().format(buy1.finalTotalPrice()) + "</gold> <gray>(64x: " + plugin.getEconomyHook().format(buy64.finalTotalPrice()) + ")</gray></green>");
        lore.add("<red>Harga Jual: <gold>" + plugin.getEconomyHook().format(sell1.finalTotalPrice()) + "</gold> <gray>(64x: " + plugin.getEconomyHook().format(sell64.finalTotalPrice()) + ")</gray></red>");
        lore.add(" ");
        lore.add("<gray>Saldo Kamu: <yellow>" + plugin.getEconomyHook().format(balance) + "</yellow></gray>");
        lore.add("<gray>Dimiliki di Tas: <yellow>" + playerHas + " item</yellow></gray>");
        lore.add("<gray>Pajak Kerajaan: <red>" + String.format("%.1f", buy1.taxPercent()) + "%</red></gray>");

        setButton(4, new ShopGuiButton(new ShopItemBuilder(shopItem.getMaterial())
                .name(shopItem.getDisplayName())
                .lore(lore)
                .hideAttributes()
                .build()));

        // 2. Buy Buttons (Row 2: Slots 10, 11, 12, 13, 14)
        if (shopItem.isBuyEnabled()) {
            int[] buyAmounts = { 1, 16, 32, 64 };
            int[] buySlots = { 10, 11, 12, 13 };

            for (int i = 0; i < buyAmounts.length; i++) {
                int qty = buyAmounts[i];
                int slot = buySlots[i];
                PriceResult res = plugin.getDynamicPriceCalculator().calculateBuyPrice(shopItem, player, qty);

                setButton(slot, new ShopGuiButton(new ShopItemBuilder(Material.LIME_DYE, Math.min(64, qty))
                        .name("<green><bold>BELI " + qty + "x</bold></green>")
                        .lore(List.of(
                                "<gray>Total Biaya: <gold>" + plugin.getEconomyHook().format(res.finalTotalPrice()) + "</gold></gray>",
                                "<dark_gray>Termasuk Pajak (" + String.format("%.1f", res.taxPercent()) + "%): " + plugin.getEconomyHook().format(res.taxAmount()) + "</dark_gray>",
                                " ",
                                "<yellow>Sentuh / Klik untuk Beli ▶</yellow>"
                        ))
                        .build(), event -> {
                    buy(qty);
                }));
            }

            // Buy Max Button (Slot 14) - capped to available inventory space
            int rawAffordable = buy1.effectiveUnitPrice() > 0 ? (int) (balance / (buy1.effectiveUnitPrice() * (1.0 + buy1.taxPercent() / 100.0))) : 0;
            int freeSpace = InventoryUtil.getFreeSpace(player, shopItem.getMaterial());
            final int maxAffordable = Math.max(0, Math.min(rawAffordable, freeSpace));
            PriceResult maxBuyRes = plugin.getDynamicPriceCalculator().calculateBuyPrice(shopItem, player, Math.max(1, maxAffordable), kingdomOverride);
            setButton(14, new ShopGuiButton(new ShopItemBuilder(Material.EMERALD)
                    .name("<green><bold>BELI MAKSIMAL (" + maxAffordable + "x)</bold></green>")
                    .lore(List.of(
                            "<gray>Mampu Dibeli: <yellow>" + maxAffordable + " butir</yellow></gray>",
                            "<gray>Total Biaya: <gold>" + plugin.getEconomyHook().format(maxAffordable > 0 ? maxBuyRes.finalTotalPrice() : 0) + "</gold></gray>",
                            " ",
                            "<yellow>Sentuh / Klik untuk Beli Semua ▶</yellow>"
                    ))
                    .build(), event -> {
                if (maxAffordable > 0) buy(maxAffordable);
                else {
                    player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("not-enough-money", "<red>Saldo tidak cukup!</red>")
                            .replace("%required%", plugin.getEconomyHook().format(buy1.finalTotalPrice()))));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                }
            }));
        } else {
            // Purchase disabled banner (Sell-Only commodity)
            setButton(12, new ShopGuiButton(new ShopItemBuilder(Material.BARRIER)
                    .name("<red><bold>Pembelian Ditutup (Khusus Jual)</bold></red>")
                    .lore(List.of(
                            "<gray>Komoditas langka ini tidak dapat dibeli dari pasar.</gray>",
                            "<gray>Anda hanya dapat menjual item ini dari hasil jarahan.</gray>"
                    ))
                    .build()));
        }

        // 3. Sell Buttons (Row 3: Slots 19, 20, 21, 22, 23)
        int[] sellAmounts = { 1, 16, 32, 64 };
        int[] sellSlots = { 19, 20, 21, 22 };

        for (int i = 0; i < sellAmounts.length; i++) {
            int qty = sellAmounts[i];
            int slot = sellSlots[i];
            PriceResult res = plugin.getDynamicPriceCalculator().calculateSellPrice(shopItem, player, qty, kingdomOverride);

            setButton(slot, new ShopGuiButton(new ShopItemBuilder(Material.RED_DYE, Math.min(64, qty))
                    .name("<red><bold>JUAL " + qty + "x</bold></red>")
                    .lore(List.of(
                            "<gray>Hasil Jual: <gold>" + plugin.getEconomyHook().format(res.finalTotalPrice()) + "</gold></gray>",
                            "<dark_gray>Potongan Pajak (" + String.format("%.1f", res.taxPercent()) + "%): " + plugin.getEconomyHook().format(res.taxAmount()) + "</dark_gray>",
                            " ",
                            "<yellow>Sentuh / Klik untuk Jual ▶</yellow>"
                    ))
                    .build(), event -> {
                sell(qty);
            }));
        }

        // Sell All Button (Slot 23)
        PriceResult maxSellRes = plugin.getDynamicPriceCalculator().calculateSellPrice(shopItem, player, Math.max(1, playerHas), kingdomOverride);
        setButton(23, new ShopGuiButton(new ShopItemBuilder(Material.CHEST)
                .name("<red><bold>JUAL SEMUA (" + playerHas + "x)</bold></red>")
                .lore(List.of(
                        "<gray>Total Dimiliki: <yellow>" + playerHas + " butir</yellow></gray>",
                        "<gray>Hasil Jual: <gold>" + plugin.getEconomyHook().format(playerHas > 0 ? maxSellRes.finalTotalPrice() : 0) + "</gold></gray>",
                        " ",
                        "<yellow>Sentuh / Klik untuk Jual Semua ▶</yellow>"
                ))
                .build(), event -> {
            sell(playerHas);
        }));

        // 4. Navigation (Bottom Row: Slot 40)
        setButton(40, new BackButton(this, parent));
    }

    private void buy(int quantity) {
        if (!shopItem.isBuyEnabled()) {
            player.sendMessage(MM.deserialize("<red>Komoditas langka ini tidak dapat dibeli dari toko!</red>"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        PriceResult result = plugin.getDynamicPriceCalculator().calculateBuyPrice(shopItem, player, quantity, kingdomOverride);
        double totalCost = result.finalTotalPrice();

        if (!plugin.getEconomyHook().has(player, totalCost)) {
            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("not-enough-money",
                    "<red>Saldo tidak cukup!</red>")
                            .replace("%required%", plugin.getEconomyHook().format(totalCost))));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (InventoryUtil.getFreeSpace(player, shopItem.getMaterial()) < quantity) {
            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("inventory-full",
                    "<red>Inventori penuh!</red>")));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (plugin.getEconomyHook().withdraw(player, totalCost)) {
            InventoryUtil.giveItems(player, shopItem.getMaterial(), quantity);
            long xpEarned = Math.min(20, Math.max(1, (long) (totalCost / 1000.0)));
            plugin.getKingdomCoreHook().addXp(player.getUniqueId(), xpEarned);

            String kingdomKey = kingdomOverride != null ? kingdomOverride : plugin.getKingdomCoreHook().getPlayerKingdom(player);
            plugin.getSupplyScannerService().recordPurchase(kingdomKey, shopItem.getMaterial(), quantity);

            if (result.taxAmount() > 0 && !kingdomKey.equalsIgnoreCase("NONE")) {
                plugin.getEconomyHook().depositKingdomTreasury(kingdomKey, result.taxAmount());
                org.bukkit.Bukkit.getPluginManager().callEvent(new com.apexsions.shop.api.event.KingdomTaxCollectEvent(player, kingdomKey, result.taxAmount()));
            }

            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("buy-success",
                    "<green>Beli berhasil!</green>")
                            .replace("%amount%", String.valueOf(quantity))
                            .replace("%item%", shopItem.getDisplayName())
                            .replace("%price%", plugin.getEconomyHook().format(totalCost))
                            .replace("%tax%", plugin.getEconomyHook().format(result.taxAmount())) +
                    " <gray>(+<yellow>" + xpEarned + " XP</yellow>)</gray>"));
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
            open();
        }
    }

    private void sell(int quantity) {
        if (quantity <= 0) {
            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("not-enough-items",
                    "<red>Kamu tidak memiliki item!</red>")
                            .replace("%item%", shopItem.getDisplayName())));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        int playerHas = InventoryUtil.countItems(player, shopItem.getMaterial());
        int actualQuantity = Math.min(quantity, playerHas);
        if (actualQuantity <= 0) {
            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("not-enough-items",
                    "<red>Kamu tidak memiliki item!</red>")
                            .replace("%item%", shopItem.getDisplayName())));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        PriceResult result = plugin.getDynamicPriceCalculator().calculateSellPrice(shopItem, player, actualQuantity, kingdomOverride);
        double payout = result.finalTotalPrice();

        // C-3: simpan salinan item yang akan dihapus agar bisa dikembalikan utuh (jumlah & metadata) bila deposit gagal
        List<ItemStack> removedSnapshot = new ArrayList<>();
        int toSnapshot = actualQuantity;
        for (ItemStack is : player.getInventory().getStorageContents()) {
            if (toSnapshot <= 0) break;
            if (is != null && is.getType() == shopItem.getMaterial()) {
                ItemStack copy = is.clone();
                copy.setAmount(Math.min(toSnapshot, is.getAmount()));
                removedSnapshot.add(copy);
                toSnapshot -= copy.getAmount();
            }
        }

        InventoryUtil.removeItems(player, shopItem.getMaterial(), actualQuantity);
        if (!plugin.getEconomyHook().deposit(player, payout)) {
            // C-3: deposit gagal — kembalikan item utuh, batalkan penjualan
            for (ItemStack refund : removedSnapshot) {
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(refund);
                for (ItemStack drop : leftover.values()) {
                    player.getWorld().dropItem(player.getLocation(), drop);
                }
            }
            player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("sell-failed",
                    "<red>Penjualan gagal: pembayaran tidak dapat diproses. Item kamu telah dikembalikan.</red>")));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        String kingdomKey = kingdomOverride != null ? kingdomOverride : plugin.getKingdomCoreHook().getPlayerKingdom(player);
        plugin.getSupplyScannerService().recordSale(kingdomKey, shopItem.getMaterial(), actualQuantity);

        long xpEarned = Math.min(20, Math.max(1, (long) (payout / 1000.0)));
        plugin.getKingdomCoreHook().addXp(player.getUniqueId(), xpEarned);

        if (result.taxAmount() > 0 && !kingdomKey.equalsIgnoreCase("NONE")) {
            plugin.getEconomyHook().depositKingdomTreasury(kingdomKey, result.taxAmount());
            org.bukkit.Bukkit.getPluginManager().callEvent(new com.apexsions.shop.api.event.KingdomTaxCollectEvent(player, kingdomKey, result.taxAmount()));
        }

        player.sendMessage(MM.deserialize(plugin.getConfigManager().getMessage("sell-success",
                "<green>Jual berhasil!</green>")
                        .replace("%amount%", String.valueOf(actualQuantity))
                        .replace("%item%", shopItem.getDisplayName())
                        .replace("%price%", plugin.getEconomyHook().format(payout))
                        .replace("%tax%", plugin.getEconomyHook().format(result.taxAmount())) +
                " <gray>(+<yellow>" + xpEarned + " XP</yellow>)</gray>"));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
        open();
    }
}
