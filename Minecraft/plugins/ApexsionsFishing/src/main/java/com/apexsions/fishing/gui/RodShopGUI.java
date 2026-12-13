package com.apexsions.fishing.gui;

import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.AutoCatchMode;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.service.AutoCatchRodManager;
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
import java.util.Objects;

/**
 * Official Fishing Rod Shop GUI.
 * Supports Bedrock tap via clickable Currency Mode toggle + Java Right-Click shortcut,
 * validates cost > 0 & eco.withdraw() return value, and respects bypasslevel permission.
 */
public class RodShopGUI implements InventoryHolder {

    private static final int SLOT_BAIT_SHOP = 29;
    private static final int SLOT_BACK = 31;
    private static final int SLOT_CURRENCY_TOGGLE = 33;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<Integer, FishingRodData> slotToRod = new HashMap<>();

    public RodShopGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 36, mm.deserialize("<#38bdf8><bold>Toko Pancingan Apexsions</bold></#38bdf8>"));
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
        slotToRod.clear();

        boolean diamondMode = plugin.getVaultStorage().getStats(player.getUniqueId()).isPreferDiamondCurrency();

        ItemStack cyanGlass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, cyanGlass);
            }
        }

        // Slot 4: Header Info
        inventory.setItem(4, createGuiItem(Material.NETHER_STAR,
                "<#38bdf8><bold>Katalog Pancingan Resmi</bold></#38bdf8>",
                List.of(
                        "<gray>Pancingan resmi bergaya Fisch dengan skill pasif,</gray>",
                        "<gray>dukungan Auto-Catch, dan upgrade Anvil.</gray>",
                        "",
                        "<gray>Mode bayar aktif:</gray> " + (diamondMode ? "<aqua><bold>Diamond</bold></aqua>" : "<gold><bold>Rupiah</bold></gold>")
                )));

        int[] displaySlots = {10, 11, 12, 13, 14, 15, 16};
        int index = 0;

        for (FishingRodData rod : plugin.getRodManager().getAllRods()) {
            if (index >= displaySlots.length) break;
            int slot = displaySlots[index++];
            slotToRod.put(slot, rod);

            ItemStack preview = plugin.getRodManager().createRod(rod);
            ItemMeta meta = preview.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.hasLore() ? new ArrayList<>(Objects.requireNonNull(meta.lore())) : new ArrayList<>();
                lore.add(Component.empty());
                if (rod.getAutoMode() == AutoCatchMode.NATIVE) {
                    lore.add(mm.deserialize("<green>✓ Auto-Catch Umum (butuh kuota /fish bait)</green>"));
                } else if (rod.getAutoMode() == AutoCatchMode.RANK_HYBRID) {
                    boolean unlocked = plugin.getRodManager().canPlayerAutoCatch(player, preview);
                    String rankLbl = AutoCatchRodManager.formatRequiredRankLabel(rod.getAutofishPermission());
                    if (unlocked) {
                        lore.add(mm.deserialize("<green>✓ Auto-Catch Hybrid terbuka oleh Rank Anda</green>"));
                    } else {
                        lore.add(mm.deserialize("<gold>★ Mode Manual Fisch</gold> <dark_gray>(Auto-Catch mulai Rank <yellow>" + rankLbl + "</yellow>)</dark_gray>"));
                    }
                } else {
                    lore.add(mm.deserialize("<light_purple>◆ Prestige Eksklusif Manual Fisch Minigame</light_purple>"));
                }
                if (rod.getPriceRupiah() > 0) {
                    lore.add(mm.deserialize("<gray>Harga Rupiah:</gray> <gold><bold>Rp " + String.format("%,d", (long) rod.getPriceRupiah()) + "</bold></gold>"));
                }
                if (rod.getPriceDiamond() > 0) {
                    lore.add(mm.deserialize("<gray>Harga Diamond:</gray> <aqua><bold>" + String.format("%,d", (long) rod.getPriceDiamond()) + " Diamond</bold></aqua>"));
                }
                lore.add(Component.empty());
                lore.add(mm.deserialize("<yellow>Tap / Klik:</yellow> <white>Beli dengan " + (diamondMode ? "<aqua>Diamond</aqua>" : "<gold>Rupiah</gold>") + "</white>"));

                meta.lore(lore);
                preview.setItemMeta(meta);
            }
            inventory.setItem(slot, preview);
        }

        // Slot 29: Bait Shop shortcut
        ItemStack baitBtn = createGuiItem(Material.GLOW_BERRIES,
                "<#38bdf8><bold>Toko Kuota Umpan</bold></#38bdf8>",
                List.of(
                        "<gray>Isi ulang kuota umpan virtual untuk Auto-Catch.</gray>",
                        "",
                        "<yellow>Klik untuk membuka Toko Umpan</yellow>"
                ));
        ItemMeta baitMeta = baitBtn.getItemMeta();
        if (baitMeta != null) {
            baitMeta.setCustomModelData(2002);
            baitBtn.setItemMeta(baitMeta);
        }
        inventory.setItem(SLOT_BAIT_SHOP, baitBtn);

        // Slot 31: Back button to FishingProfileGUI
        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Kembali ke menu utama memancing.</gray>")));

        // Slot 33: Persistent Tap-Friendly Currency Toggle
        inventory.setItem(SLOT_CURRENCY_TOGGLE, createGuiItem(
                diamondMode ? Material.DIAMOND : Material.GOLD_INGOT,
                "<yellow><bold>Mata Uang Aktif: " + (diamondMode ? "<aqua>Diamond</aqua>" : "<gold>Rupiah</gold>") + "</bold></yellow>",
                List.of(
                        "<gray>Pilih mata uang untuk membeli dengan 1x Tap/Klik.</gray>",
                        "",
                        "<yellow>Tap / Klik untuk ganti mata uang</yellow>"
                )));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();

        if (slot == SLOT_BAIT_SHOP) {
            new BaitShopGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (slot == SLOT_CURRENCY_TOGGLE) {
            boolean next = !stats.isPreferDiamondCurrency();
            stats.setPreferDiamondCurrency(next);
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, next ? 1.3f : 1.0f);
            render();
            return;
        }

        FishingRodData rod = slotToRod.get(slot);
        if (rod == null) {
            return;
        }

        // Check level requirement (honoring apexsions.fishing.bypasslevel)
        if (rod.getMinLevel() > 0 && !plugin.canBypassRodLevel(player)) {
            int playerLevel = plugin.getPlayerCoreLevel(player);
            if (playerLevel < rod.getMinLevel()) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Level belum mencukupi. Dibutuhkan minimal <yellow>Level "
                        + rod.getMinLevel() + "</yellow> (Level Anda: " + playerLevel + ").</red>"));
                return;
            }
        }

        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();

        boolean buyWithDiamond = stats.isPreferDiamondCurrency();
        double cost = buyWithDiamond ? rod.getPriceDiamond() : rod.getPriceRupiah();
        String currencyId = buyWithDiamond ? "diamond" : "rupiah";
        String currencyLabel = buyWithDiamond ? "Diamond" : "Rupiah";

        if (cost <= 0.0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Pancingan ini tidak dijual menggunakan " + currencyLabel + ".</red>"));
            return;
        }

        String formattedCost = buyWithDiamond
                ? String.format("%,d Diamond", (long) cost)
                : "Rp " + String.format("%,d", (long) cost);

        if (!eco.has(player.getUniqueId(), currencyId, cost)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Saldo " + currencyLabel + " tidak mencukupi. Dibutuhkan <yellow>" + formattedCost + "</yellow>.</red>"));
            return;
        }

        if (player.getInventory().firstEmpty() == -1) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Inventori penuh. Kosongkan minimal 1 slot sebelum membeli pancingan.</red>"));
            return;
        }

        boolean withdrawn = eco.withdraw(player.getUniqueId(), currencyId, cost);
        if (!withdrawn) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses penarikan " + currencyLabel + ". Pembelian dibatalkan.</red>"));
            return;
        }

        ItemStack item = plugin.getRodManager().createRod(rod);
        player.getInventory().addItem(item);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli </green>")
                .append(mm.deserialize(rod.getDisplayName()))
                .append(mm.deserialize("<green> seharga <yellow>" + formattedCost + "</yellow>.</green>")));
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
