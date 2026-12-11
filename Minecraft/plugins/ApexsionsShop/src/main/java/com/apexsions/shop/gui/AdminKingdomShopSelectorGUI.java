package com.apexsions.shop.gui;

import com.apexsions.shop.ApexsionsShop;
import com.apexsions.shop.gui.core.ShopGui;
import com.apexsions.shop.gui.core.ShopGuiButton;
import com.apexsions.shop.gui.core.ShopItemBuilder;
import com.apexsions.shop.gui.navigation.CloseButton;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Interactive Admin GUI for inspecting and previewing all 3 Kingdom Shops
 * (Zenithar 18% tax + 15% block discount, Solterra 20% tax + 30% ore sell ratio, Sylvamoor 15% tax).
 */
public class AdminKingdomShopSelectorGUI extends ShopGui {

    public AdminKingdomShopSelectorGUI(ApexsionsShop plugin, Player player) {
        super(plugin, player, "<gradient:#2ecc71:#f1c40f><bold>Inspeksi Pasar Kerajaan (Admin)</bold></gradient>", 27);
    }

    @Override
    public void initialize() {
        fillBorder();

        // Slot 11: Zenithar
        setButton(11, new ShopGuiButton(new ShopItemBuilder(Material.GOLD_BLOCK)
                .name("<gradient:#ffe900:#f39c12><bold>Pasar Kerajaan Zenithar</bold></gradient>")
                .lore(List.of(
                        "<dark_gray>Celestial & Solar Market</dark_gray>",
                        "",
                        "<gray>Pajak Kerajaan:</gray> <gold><bold>18.0%</bold></gold>",
                        "<gray>Keunggulan:</gray> <green>Diskon 15% Blok Bangunan & Diskon Pajak Lelang</green>",
                        "<gray>Pasar Komoditas:</gray> <yellow>Permintaan Mineral & Pangan +15%</yellow>",
                        "",
                        "<yellow>Klik untuk membuka Toko Zenithar</yellow>"
                ))
                .build(), event -> {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            new ShopMainMenu(plugin, player, "ZENITHAR").open();
        }));

        // Slot 13: Solterra
        setButton(13, new ShopGuiButton(new ShopItemBuilder(Material.REDSTONE_BLOCK)
                .name("<gradient:#ff4d4d:#c0392b><bold>Pasar Kerajaan Solterra</bold></gradient>")
                .lore(List.of(
                        "<dark_gray>Crimson Earth & Fire Empire</dark_gray>",
                        "",
                        "<gray>Pajak Kerajaan:</gray> <gold><bold>20.0%</bold></gold>",
                        "<gray>Keunggulan:</gray> <aqua>Rasio Jual Ore 30% & Harga Mineral Stabil</aqua>",
                        "<gray>Pasar Komoditas:</gray> <yellow>Permintaan Pangan & Hasil Tani +30%</yellow>",
                        "",
                        "<yellow>Klik untuk membuka Toko Solterra</yellow>"
                ))
                .build(), event -> {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            new ShopMainMenu(plugin, player, "SOLTERRA").open();
        }));

        // Slot 15: Sylvamoor
        setButton(15, new ShopGuiButton(new ShopItemBuilder(Material.DIAMOND_BLOCK)
                .name("<gradient:#87ceeb:#3498db><bold>Pasar Kerajaan Sylvamoor</bold></gradient>")
                .lore(List.of(
                        "<dark_gray>Azure Crystal & World Tree Market</dark_gray>",
                        "",
                        "<gray>Pajak Kerajaan:</gray> <gold><bold>15.0%</bold></gold>",
                        "<gray>Keunggulan:</gray> <light_purple>Pajak Terendah & Produk Alam Terjangkau</light_purple>",
                        "<gray>Pasar Komoditas:</gray> <yellow>Permintaan Mineral & Bijih +35%</yellow>",
                        "",
                        "<yellow>Klik untuk membuka Toko Sylvamoor</yellow>"
                ))
                .build(), event -> {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            new ShopMainMenu(plugin, player, "SYLVAMOOR").open();
        }));

        // Slot 22: Close
        setButton(22, new CloseButton());
    }
}
