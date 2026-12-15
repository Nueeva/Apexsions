package com.apexsions.economy.gui;

import com.apexsions.economy.gui.core.Gui;
import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.economy.gui.navigation.BackButton;
import com.apexsions.economy.gui.util.ItemBuilder;
import com.apexsions.core.util.ItemSerializer;
import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.util.NumberFormatUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class AuctionCreateMenu extends Gui {

    private final ApexsionsEconomy plugin;
    private Currency currency;
    private double price = 1000.0;
    private int durationHours = 24;

    public AuctionCreateMenu(ApexsionsEconomy plugin, Player player, Gui parent) {
        super(null, player, "&8[ &2&lPASANG BARANG LELANG &8]", 36, parent);
        this.plugin = plugin;
        this.currency = plugin.getCurrencyRegistry().getDefault();
    }

    @Override
    public void initialize() {
        fillBackground();

        // 1. Info Banner (Slot 4)
        setButton(4, new GuiButton(new ItemBuilder(Material.HOPPER)
                .name("&6&lPASANG BARANG KE AUCTION HOUSE")
                .lore(List.of(
                        "&7Letakkan barang dari inventory Anda ke slot 13.",
                        "&7Atur mata uang, harga, dan durasi lelang.",
                        " ",
                        "&7Item akan disimpan secara aman di sistem escrow."
                ))
                .build()));

        // Preserve item placed in Slot 13 across UI redraws
        ItemStack existingInput = inventory.getItem(13);
        if (existingInput == null || existingInput.getType() == Material.GRAY_STAINED_GLASS_PANE || existingInput.getType() == Material.BLACK_STAINED_GLASS_PANE) {
            inventory.setItem(13, null);
        }

        // 2. Select Currency (Slot 19)
        setButton(19, new GuiButton(new ItemBuilder(currency.getIcon())
                .name("&a&lMATA UANG: &e" + currency.getDisplayName())
                .lore(List.of(
                        "&7Pilih mata uang yang diinginkan untuk pembayaran.",
                        " ",
                        "&aKlik untuk beralih (Rupiah / Diamond)"
                ))
                .build(), event -> {
            Currency rup = plugin.getCurrencyRegistry().get("rupiah");
            Currency dia = plugin.getCurrencyRegistry().get("diamond");
            this.currency = (this.currency == rup && dia != null) ? dia : rup;
            open();
        }));

        // 3. Set Price (Slot 20)
        setButton(20, new GuiButton(new ItemBuilder(Material.GOLD_INGOT)
                .name("&e&lHARGA: &f" + NumberFormatUtil.format(price, currency))
                .lore(List.of(
                        "&7Harga pembelian langsung (Instant Buyout).",
                        " ",
                        "&eKlik untuk mengubah harga via GUI >"
                ))
                .build(), event -> {
            ItemStack current = inventory.getItem(13);
            if (current != null && !current.getType().isAir()
                    && current.getType() != Material.GRAY_STAINED_GLASS_PANE
                    && current.getType() != Material.BLACK_STAINED_GLASS_PANE) {
                stashedInputItem = current.clone();
                inventory.setItem(13, null);
            }
            reopening = true;
            plugin.getChatInputManager().startInput(player, "Masukkan harga lelang (contoh: 1000, 10k, 1.5jt, 2m):", input -> {
                try {
                    double p = NumberFormatUtil.parse(input);
                    if (p > 0) this.price = p;
                    open();
                } catch (Exception e) {
                    player.sendMessage("§cFormat harga tidak valid!");
                    open();
                }
            }, this::open);
        }));

        // 4. Select Duration (Slot 21)
        setButton(21, new GuiButton(new ItemBuilder(Material.CLOCK)
                .name("&b&lDURASI LELANG: &f" + durationHours + " Jam")
                .lore(List.of(
                        "&7Lama barang ditampilkan di pasar lelang.",
                        " ",
                        "&bKlik untuk beralih durasi (12j, 24j, 48j) >"
                ))
                .build(), event -> {
            if (durationHours == 12) durationHours = 24;
            else if (durationHours == 24) durationHours = 48;
            else durationHours = 12;
            open();
        }));

        // 5. Confirm & List Button (Slot 23)
        setButton(23, new GuiButton(new ItemBuilder(Material.LIME_CONCRETE)
                .name("&a&l[✔] KONFIRMASI & PASANG LELANG")
                .lore(List.of(
                        "&7Klik untuk memasang barang ke pasar lelang.",
                        " ",
                        "&aKlik untuk pasang sekarang >"
                ))
                .build(), event -> {
            ItemStack placed = inventory.getItem(13);
            if (placed == null || placed.getType() == Material.AIR) {
                player.sendMessage("§c[!] Harap letakkan barang ke dalam Slot 13 terlebih dahulu!");
                return;
            }

            ItemStack finalItem = placed.clone();
            inventory.setItem(13, null); // Clear slot before passing to escrow
            boolean created = plugin.getAuctionService().createAuction(player, finalItem, currency, price, durationHours, false);
            if (!created) {
                var overflow = player.getInventory().addItem(finalItem);
                for (ItemStack drop : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
            }
            if (parent != null) parent.open();
        }));

        // Back Button (Returns item if placed)
        setButton(18, new GuiButton(new ItemBuilder(Material.ARROW).name("&c&l« Kembali").build(), ev -> {
            returnPlacedItem();
            if (parent != null) parent.open();
            else player.closeInventory();
        }));
    }

    private ItemStack stashedInputItem;
    private boolean reopening = false;

    @Override
    public void open() {
        ItemStack current = inventory.getItem(13);
        if (current != null && !current.getType().isAir()
                && current.getType() != Material.GRAY_STAINED_GLASS_PANE
                && current.getType() != Material.BLACK_STAINED_GLASS_PANE) {
            stashedInputItem = current.clone();
        }
        reopening = true;
        try {
            super.open();
            if (stashedInputItem != null && !stashedInputItem.getType().isAir()) {
                inventory.setItem(13, stashedInputItem);
                stashedInputItem = null;
            }
        } finally {
            reopening = false;
        }
    }

    private void returnPlacedItem() {
        ItemStack placed = inventory.getItem(13);
        if (placed != null && !placed.getType().isAir()
                && placed.getType() != Material.GRAY_STAINED_GLASS_PANE
                && placed.getType() != Material.BLACK_STAINED_GLASS_PANE) {
            inventory.setItem(13, null);
            var overflow = player.getInventory().addItem(placed);
            for (ItemStack drop : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
        if (stashedInputItem != null && !stashedInputItem.getType().isAir()) {
            ItemStack stashed = stashedInputItem;
            stashedInputItem = null;
            var overflow = player.getInventory().addItem(stashed);
            for (ItemStack drop : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int rawSlot = event.getRawSlot();
        if (rawSlot == 13 || rawSlot >= size) {
            event.setCancelled(false);
            return;
        }
        super.handleClick(event);
    }

    @Override
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!reopening) {
            returnPlacedItem();
        }
    }
}
