package com.apexsions.economy.gui;

import com.apexsions.economy.gui.core.Gui;
import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.economy.gui.util.ItemBuilder;
import com.apexsions.core.util.ItemSerializer;
import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.auction.AuctionListing;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.util.NumberFormatUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class AuctionBuyConfirmMenu extends Gui {

    private final ApexsionsEconomy plugin;
    private final AuctionListing listing;

    public AuctionBuyConfirmMenu(ApexsionsEconomy plugin, Player player, AuctionListing listing, Gui parent) {
        super(null, player, "&8[ &2&lKONFIRMASI BELI LELANG &8]", 36, parent);
        this.plugin = plugin;
        this.listing = listing;
    }

    @Override
    public void open() {
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                ItemStack item = listing.getItemStack();
                Currency curr = plugin.getCurrencyRegistry().get(listing.getCurrencyId());
                String itemName = item != null ? ItemSerializer.getItemDisplayName(item) : "Item";
                String priceStr = NumberFormatUtil.format(listing.getPrice(), curr);
                com.apexsions.core.api.ApexsionsCoreProvider.get().showConfirmDialog(
                        player,
                        "<#4ade80><bold>Konfirmasi Beli Lelang</bold></#4ade80>",
                        List.of(
                                "<gray>Barang: <yellow>" + itemName + "</yellow></gray>",
                                "<gray>Penjual: <white>" + listing.getSellerName() + "</white></gray>",
                                "<gray>Harga: <green><bold>" + priceStr + "</bold></green></gray>"
                        ),
                        item,
                        "<green><bold>✓ Beli Sekarang</bold></green>",
                        () -> {
                            plugin.getAuctionService().buyAuction(player, listing.getId());
                            if (parent != null) parent.open();
                        },
                        "<red>✖ Kembali</red>",
                        () -> { if (parent != null) parent.open(); },
                        super::open
                );
                return;
            }
        } catch (Throwable ignored) {}
        super.open();
    }

    @Override
    public void initialize() {
        fillBackground();

        ItemStack item = listing.getItemStack();
        Currency curr = plugin.getCurrencyRegistry().get(listing.getCurrencyId());
        String itemName = item != null ? ItemSerializer.getItemDisplayName(item) : "Item";

        // 1. Item Preview (Slot 13)
        setButton(13, new GuiButton(new ItemBuilder(item != null ? item : new ItemStack(Material.CHEST))
                .name("&e&l" + itemName)
                .lore(List.of(
                        "&7Penjual: &e" + listing.getSellerName(),
                        "&7Harga: &a&l" + NumberFormatUtil.format(listing.getPrice(), curr) + " &7(" + NumberFormatUtil.formatFull(listing.getPrice(), curr) + ")",
                        " ",
                        "&7Apakah Anda yakin ingin membeli barang ini sekarang?"
                ))
                .build()));

        // 2. Confirm Buy Button (Slot 20)
        setButton(20, new GuiButton(new ItemBuilder(Material.LIME_CONCRETE)
                .name("&a&l[✔] YA, BELI SEKARANG")
                .lore(List.of(
                        "&7Saldo Anda akan dipotong &e" + NumberFormatUtil.format(listing.getPrice(), curr) + "&7.",
                        " ",
                        "&aKlik untuk konfirmasi pembelian >"
                ))
                .build(), event -> {
            plugin.getAuctionService().buyAuction(player, listing.getId());
            if (parent != null) parent.open();
        }));

        // 3. Cancel Button (Slot 24)
        setButton(24, new GuiButton(new ItemBuilder(Material.RED_CONCRETE)
                .name("&c&l[✖] BATALKAN")
                .lore(List.of(
                        "&7Kembali ke pasar lelang tanpa membeli.",
                        " ",
                        "&eKlik untuk kembali >"
                ))
                .build(), event -> {
            if (parent != null) parent.open();
            else player.closeInventory();
        }));
    }
}
