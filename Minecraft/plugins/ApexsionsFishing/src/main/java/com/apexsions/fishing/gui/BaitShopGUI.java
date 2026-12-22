package com.apexsions.fishing.gui;

import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.FishLeapAnimator;
import com.apexsions.fishing.service.FishingSpotService;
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
 * Compact 3-row Virtual Bait Quota Shop GUI (/fish bait).
 * Uses cached baits.yml from ShopConfigManager, validates cost > 0 & eco.withdraw(),
 * and supports Bedrock tap via Currency Mode toggle + Back button to FishingProfileGUI.
 */
public class BaitShopGUI implements InventoryHolder {

    private static final int SLOT_INFO = 4;
    private static final int SLOT_CHUM_LUCKY = 20;
    private static final int SLOT_CHUM_FRENZY = 22;
    private static final int SLOT_CHUM_ABYSSAL = 24;
    private static final long PRICE_CHUM_LUCKY = 8_500L;
    private static final long PRICE_CHUM_FRENZY = 14_000L;
    private static final long PRICE_CHUM_ABYSSAL = 18_000L;
    private static final int SLOT_CURRENCY_TOGGLE = 29;
    private static final int SLOT_BACK = 31;
    private static final int SLOT_ROD_SHOP = 33;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<Integer, ShopConfigManager.BaitPackageData> slotToPackage = new HashMap<>();

    public BaitShopGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 36, mm.deserialize("<#38bdf8><bold>Toko Umpan & Chum Spot</bold></#38bdf8>"));
        render();
    }

    private void addChumButton(int slot, FishingSpotService.SpotType type, long priceRp, double balRp) {
        ItemStack icon = createGuiItem(Material.GLOW_BERRIES,
                type.getDisplayName() + " <dark_gray>(Spot Lempar)</dark_gray>",
                List.of(
                        "<gray>Lempar (Q) ke Air/Lava untuk membuat</gray>",
                        "<gray>Fishing Spot bersama (<white>" + type.getInitialCharges() + " tangkapan</white>).</gray>",
                        "",
                        "<gray>Efek:</gray> <" + type.getAccentHex() + ">" + type.getShortEffect() + "</" + type.getAccentHex() + ">",
                        "<gray>Harga:</gray> <green>Rp " + String.format("%,d", priceRp) + "</green> "
                                + (balRp >= priceRp ? "<green>(Cukup)</green>" : "<red>(Kurang)</red>"),
                        "<yellow>▸ Klik untuk beli 1x (Rupiah)</yellow>"
                ));
        ItemMeta m = icon.getItemMeta();
        if (m != null) {
            m.setCustomModelData(type.getCustomModelData());
            icon.setItemMeta(m);
        }
        inventory.setItem(slot, icon);
    }

    private void buyChumBait(FishingSpotService.SpotType type, long priceRp) {
        if (plugin.getSpotService() == null) return;
        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), "rupiah", priceRp) || !eco.withdraw(player.getUniqueId(), "rupiah", priceRp)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Rupiah tidak mencukupi! Butuh <gold>Rp " + String.format("%,d", priceRp) + "</gold>.</red>"));
            return;
        }
        FishLeapAnimator.deliverSafely(player, plugin.getSpotService().createChumItem(type, 1), plugin);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.35f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli 1x </green>" + type.getDisplayName()
                + "<green>! Lempar (Q) ke Air/Lava untuk membuka Spot.</green>"));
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
        slotToPackage.clear();

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        boolean diamondMode = stats.isPreferDiamondCurrency();

        double balRupiah = ApexsionsEconomyProvider.isAvailable()
                ? ApexsionsEconomyProvider.get().getBalance(player.getUniqueId(), "rupiah")
                : 0.0;
        double balDiamond = ApexsionsEconomyProvider.isAvailable()
                ? ApexsionsEconomyProvider.get().getBalance(player.getUniqueId(), "diamond")
                : 0.0;

        ItemStack borderGlass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderGlass);
            }
        }

        // Slot 4: Virtual Bait Balance Info
        inventory.setItem(SLOT_INFO, createGuiItem(Material.NETHER_STAR,
                "<#38bdf8><bold>Saldo Kuota Umpan Virtual</bold></#38bdf8>",
                List.of(
                        "<gray>Pemilik: <white>" + player.getName() + "</white></gray>",
                        "<gray>Saldo umpan: <gold><bold>" + String.format("%,d", stats.getVirtualBait()) + " kuota</bold></gold></gray>",
                        "<gray>Saldo Anda: <green>Rp " + String.format("%,d", (long) balRupiah) + "</green> <dark_gray>|</dark_gray> <aqua>" + String.format("%,d", (long) balDiamond) + " Diamond</aqua></gray>",
                        "",
                        "<dark_gray>- 1 kuota terpotong otomatis saat Auto-Catch berhasil.</dark_gray>",
                        "<dark_gray>- Pancingan manual tidak memerlukan kuota umpan.</dark_gray>"
                )));

        // Cached bait packages from ShopConfigManager (no disk I/O)
        List<ShopConfigManager.BaitPackageData> packages = plugin.getShopConfigManager().getBaitPackages();
        int[] packageSlots = {10, 12, 14, 16, 11, 13, 15};
        int idx = 0;

        for (ShopConfigManager.BaitPackageData pkg : packages) {
            if (idx >= packageSlots.length) break;
            int slot = packageSlots[idx++];
            slotToPackage.put(slot, pkg);

            List<String> lore = new ArrayList<>(pkg.desc());
            lore.add("");
            lore.add("<gray>Jumlah kuota:</gray> <gold><bold>+" + String.format("%,d", pkg.amount()) + " kuota</bold></gold>");
            if (pkg.priceRupiah() > 0) {
                String tag = !diamondMode ? "<green>▶ </green>" : "<dark_gray>  </dark_gray>";
                lore.add(tag + "<gray>Harga Rupiah:</gray> <green>Rp " + String.format("%,d", pkg.priceRupiah()) + "</green>");
            }
            if (pkg.priceDiamond() > 0) {
                String tag = diamondMode ? "<aqua>▶ </aqua>" : "<dark_gray>  </dark_gray>";
                lore.add(tag + "<gray>Harga Diamond:</gray> <aqua>" + String.format("%,d", pkg.priceDiamond()) + " Diamond</aqua>");
            }
            lore.add("");
            if (diamondMode) {
                if (pkg.priceDiamond() <= 0) {
                    lore.add("<red>Tidak tersedia untuk Diamond.</red>");
                } else {
                    boolean enough = balDiamond >= pkg.priceDiamond();
                    lore.add("<yellow>Tap / Klik:</yellow> <white>Beli dengan <aqua>Diamond</aqua></white> " + (enough ? "<green>(Cukup)</green>" : "<red>(Kurang)</red>"));
                }
            } else {
                if (pkg.priceRupiah() <= 0) {
                    lore.add("<red>Tidak tersedia untuk Rupiah.</red>");
                } else {
                    boolean enough = balRupiah >= pkg.priceRupiah();
                    lore.add("<yellow>Tap / Klik:</yellow> <white>Beli dengan <gold>Rupiah</gold></white> " + (enough ? "<green>(Cukup)</green>" : "<red>(Kurang)</red>"));
                }
            }

            ItemStack icon = createGuiItem(pkg.material(), pkg.displayName(), lore);
            if (pkg.customModelData() > 0) {
                ItemMeta m = icon.getItemMeta();
                if (m != null) {
                    m.setCustomModelData(pkg.customModelData());
                    icon.setItemMeta(m);
                }
            }
            inventory.setItem(slot, icon);
        }

        // Row 3: V5.9 Throwable Chum Baits for Fishing Spots
        addChumButton(SLOT_CHUM_LUCKY, FishingSpotService.SpotType.LUCKY_CHUM, PRICE_CHUM_LUCKY, balRupiah);
        addChumButton(SLOT_CHUM_FRENZY, FishingSpotService.SpotType.FRENZY_CHUM, PRICE_CHUM_FRENZY, balRupiah);
        addChumButton(SLOT_CHUM_ABYSSAL, FishingSpotService.SpotType.ABYSSAL_CHUM, PRICE_CHUM_ABYSSAL, balRupiah);

        // Slot 29: Persistent Tap-Friendly Currency Toggle
        inventory.setItem(SLOT_CURRENCY_TOGGLE, createGuiItem(
                diamondMode ? Material.DIAMOND : Material.GOLD_INGOT,
                "<yellow><bold>Mata Uang Aktif: " + (diamondMode ? "<aqua>Diamond</aqua>" : "<gold>Rupiah</gold>") + "</bold></yellow>",
                List.of(
                        "<gray>Semua pembelian hanya perlu 1x Tap/Klik</gray>",
                        "<gray>menggunakan mata uang yang dipilih di sini.</gray>",
                        "",
                        "<gray>Rupiah:</gray> <green>Rp " + String.format("%,d", (long) balRupiah) + "</green>",
                        "<gray>Diamond:</gray> <aqua>" + String.format("%,d", (long) balDiamond) + " Diamond</aqua>",
                        "",
                        "<yellow>Tap / Klik untuk ganti ke " + (diamondMode ? "<gold>Rupiah</gold>" : "<aqua>Diamond</aqua>") + "</yellow>"
                )));

        // Slot 22: Back Button to FishingProfileGUI
        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Kembali ke menu utama memancing.</gray>")));

        // Slot 24: Rod Shop Shortcut
        ItemStack rodBtn = createGuiItem(Material.FISHING_ROD,
                "<#38bdf8><bold>Toko Pancingan</bold></#38bdf8>",
                List.of("<gray>Buka katalog pancingan Auto-Catch.</gray>"));
        ItemMeta rodMeta = rodBtn.getItemMeta();
        if (rodMeta != null) {
            rodMeta.setCustomModelData(1001);
            rodBtn.setItemMeta(rodMeta);
        }
        inventory.setItem(SLOT_ROD_SHOP, rodBtn);
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();

        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        if (slot == SLOT_ROD_SHOP) {
            new RodShopGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (slot == SLOT_CURRENCY_TOGGLE) {
            boolean next = !stats.isPreferDiamondCurrency();
            stats.setPreferDiamondCurrency(next);
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, next ? 1.3f : 1.0f);
            render();
            return;
        }

        if (slot == SLOT_CHUM_LUCKY) {
            buyChumBait(FishingSpotService.SpotType.LUCKY_CHUM, PRICE_CHUM_LUCKY);
            return;
        }
        if (slot == SLOT_CHUM_FRENZY) {
            buyChumBait(FishingSpotService.SpotType.FRENZY_CHUM, PRICE_CHUM_FRENZY);
            return;
        }
        if (slot == SLOT_CHUM_ABYSSAL) {
            buyChumBait(FishingSpotService.SpotType.ABYSSAL_CHUM, PRICE_CHUM_ABYSSAL);
            return;
        }

        ShopConfigManager.BaitPackageData pkg = slotToPackage.get(slot);
        if (pkg == null) return;

        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();

        boolean buyWithDiamond = stats.isPreferDiamondCurrency();

        if (buyWithDiamond) {
            if (pkg.priceDiamond() <= 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Paket ini tidak tersedia untuk pembelian dengan Diamond.</red>"));
                return;
            }
            if (!eco.has(player.getUniqueId(), "diamond", pkg.priceDiamond())) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Diamond tidak mencukupi. Dibutuhkan <aqua>" + String.format("%,d", pkg.priceDiamond()) + " Diamond</aqua>.</red>"));
                return;
            }
            boolean withdrawn = eco.withdraw(player.getUniqueId(), "diamond", pkg.priceDiamond());
            if (!withdrawn) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses penarikan Diamond. Pembelian dibatalkan.</red>"));
                return;
            }
            completePurchase(pkg, String.format("%,d Diamond", pkg.priceDiamond()));
        } else {
            if (pkg.priceRupiah() <= 0) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Paket ini tidak tersedia untuk pembelian dengan Rupiah.</red>"));
                return;
            }
            if (!eco.has(player.getUniqueId(), "rupiah", pkg.priceRupiah())) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Saldo Rupiah tidak mencukupi. Dibutuhkan <yellow>Rp " + String.format("%,d", pkg.priceRupiah()) + "</yellow>.</red>"));
                return;
            }
            boolean withdrawn = eco.withdraw(player.getUniqueId(), "rupiah", pkg.priceRupiah());
            if (!withdrawn) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Gagal memproses penarikan Rupiah. Pembelian dibatalkan.</red>"));
                return;
            }
            completePurchase(pkg, "Rp " + String.format("%,d", pkg.priceRupiah()));
        }
    }

    private void completePurchase(ShopConfigManager.BaitPackageData pkg, String formattedPrice) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        stats.addVirtualBait(pkg.amount());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli </green>")
                .append(mm.deserialize(pkg.displayName()))
                .append(mm.deserialize("<green> seharga <yellow>" + formattedPrice + "</yellow>. Saldo umpan: <gold>"
                        + String.format("%,d", stats.getVirtualBait()) + " kuota</gold>.</green>")));
        render();
    }

    private void addChumButton(int slot, FishingSpotService.SpotType type, long priceRp, double balRp) {
        ItemStack icon = createGuiItem(Material.GLOW_BERRIES,
                type.getDisplayName() + " <dark_gray>(Spot Lempar)</dark_gray>",
                List.of(
                        "<gray>Lempar (Q) ke Air/Lava untuk membuat</gray>",
                        "<gray>Fishing Spot bersama (<white>" + type.getInitialCharges() + " tangkapan</white>).</gray>",
                        "",
                        "<gray>Efek:</gray> <" + type.getAccentHex() + ">" + type.getShortEffect() + "</" + type.getAccentHex() + ">",
                        "<gray>Harga:</gray> <green>Rp " + String.format("%,d", priceRp) + "</green> "
                                + (balRp >= priceRp ? "<green>(Cukup)</green>" : "<red>(Kurang)</red>"),
                        "<yellow>▸ Klik untuk beli 1x (Rupiah)</yellow>"
                ));
        ItemMeta m = icon.getItemMeta();
        if (m != null) {
            m.setCustomModelData(type.getCustomModelData());
            icon.setItemMeta(m);
        }
        inventory.setItem(slot, icon);
    }

    private void buyChumBait(FishingSpotService.SpotType type, long priceRp) {
        if (plugin.getSpotService() == null) return;
        if (!ApexsionsEconomyProvider.isAvailable()) {
            player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), "rupiah", priceRp) || !eco.withdraw(player.getUniqueId(), "rupiah", priceRp)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Rupiah tidak mencukupi! Butuh <gold>Rp " + String.format("%,d", priceRp) + "</gold>.</red>"));
            return;
        }
        FishLeapAnimator.deliverSafely(player, plugin.getSpotService().createChumItem(type, 1), plugin);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.35f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli 1x </green>" + type.getDisplayName()
                + "<green>! Lempar (Q) ke Air/Lava untuk membuka Spot.</green>"));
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
