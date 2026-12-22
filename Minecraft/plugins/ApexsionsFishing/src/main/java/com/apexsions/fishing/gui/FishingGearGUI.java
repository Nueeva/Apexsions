package com.apexsions.fishing.gui;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.FishLeapAnimator;
import com.apexsions.fishing.service.FishTrapService;
import com.apexsions.fishing.service.FishingGearService;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Painted 45-slot Angler Gear, Fishfinder Radar (CMD 2201), Fish Trap (CMD 2202) & Totem Guide GUI (/fish gear, U+E453).
 * Left-Click purchases with Rupiah; Right-Click purchases with Entropy.
 */
public class FishingGearGUI implements InventoryHolder {

    private static final int SLOT_INFO = 4;
    private static final int[] ARMOR_SLOTS = {19, 21, 23, 25};
    private static final int SLOT_FISHFINDER = 29;
    private static final int SLOT_TOTEM_GUIDE = 31;
    private static final int SLOT_TRAP = 33;
    private static final int SLOT_BACK = 40;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, FishingGearService.AnglerPiece> slotToArmor = new HashMap<>();

    public FishingGearGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = resolveHasPack(player);
        this.inventory = Bukkit.createInventory(this, 45, resolveTitle());
        render();
    }

    private static boolean resolveHasPack(@NotNull Player player) {
        try {
            var api = ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Component resolveTitle() {
        String fallback = "<#38bdf8><bold>Peralatan & Radar Nelayan</bold></#38bdf8>";
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.buildPaintedMenuTitle("fish_gear", fallback, player.getUniqueId());
            } catch (Throwable ignored) {}
        }
        return mm.deserialize(fallback);
    }

    private ItemStack createFiller(@NotNull Material fallbackGlass) {
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
            } catch (Throwable ignored) {}
        }
        return createItem(fallbackGlass, " ", List.of(), 0);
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
        slotToArmor.clear();

        ItemStack bg = createFiller(Material.BLUE_STAINED_GLASS_PANE);
        ItemStack corner = createFiller(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, (i == 0 || i == 8 || i == 36 || i == 44) ? corner : bg);
        }

        FishingGearService gearSvc = plugin.getGearService();
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        double balRp = ApexsionsEconomyProvider.isAvailable()
                ? ApexsionsEconomyProvider.get().getBalance(player.getUniqueId(), "rupiah") : 0.0;
        int worn = gearSvc != null ? gearSvc.countEquippedAnglerPieces(player) : 0;

        inventory.setItem(SLOT_INFO, createItem(Material.ARMOR_STAND,
                "<#38bdf8><bold>Perlengkapan Nelayan Aether</bold></#38bdf8>",
                List.of(
                        "<gray>Set Armor Terpasang:</gray> <gold>" + worn + " / 4 pcs</gold>",
                        "<gray>Saldo Rupiah:</gray> <green>Rp " + String.format("%,d", (long) balRp) + "</green>",
                        "<gray>Saldo Entropy:</gray> <light_purple>" + String.format("%,d", stats.getEntropy()) + "</light_purple>",
                        "",
                        "<aqua>Klik Kiri:</aqua> <white>Beli dgn Rupiah</white>",
                        "<light_purple>Klik Kanan:</light_purple> <white>Beli dgn Entropy</white>"
                ), 0));

        FishingGearService.AnglerPiece[] pieces = FishingGearService.AnglerPiece.values();
        for (int i = 0; i < pieces.length && i < ARMOR_SLOTS.length; i++) {
            FishingGearService.AnglerPiece p = pieces[i];
            slotToArmor.put(ARMOR_SLOTS[i], p);
            inventory.setItem(ARMOR_SLOTS[i], createItem(
                    p.getMaterial(),
                    p.getDisplayName(),
                    List.of(
                            "<gray>Bagian dari <aqua>Set Armor Nelayan Aether</aqua></gray>",
                            "<dark_gray>Bonus 2/3/4 pcs: Luck, Bobot, Entropy & XP</dark_gray>",
                            "",
                            "<gray>Harga Rupiah:</gray> <green>Rp " + String.format("%,d", p.getPriceRupiah()) + "</green>",
                            "<gray>Harga Entropy:</gray> <light_purple>" + String.format("%,d", p.getPriceEntropy()) + " Entropy</light_purple>",
                            "",
                            "<yellow>▸ Kiri: Rupiah · Kanan: Entropy</yellow>"
                    ), 0
            ));
        }

        inventory.setItem(SLOT_FISHFINDER, createItem(Material.COMPASS,
                "<#38bdf8><bold>Fishfinder Radar</bold></#38bdf8>",
                List.of(
                        "<gray>Pindai bioma, perairan, Spot Chum,</gray>",
                        "<gray>Totem, Surge & Primadona 1.5x lewat Dialog!</gray>",
                        "",
                        "<gray>Harga Rupiah:</gray> <green>Rp " + String.format("%,d", FishingGearService.FISHFINDER_PRICE_RUPIAH) + "</green>",
                        "<gray>Harga Entropy:</gray> <light_purple>" + String.format("%,d", FishingGearService.FISHFINDER_PRICE_ENTROPY) + " Entropy</light_purple>",
                        "",
                        "<yellow>▸ Kiri: Rupiah · Kanan: Entropy</yellow>"
                ), FishingGearService.FISHFINDER_CMD));

        inventory.setItem(SLOT_TOTEM_GUIDE, createItem(Material.SEA_LANTERN,
                "<gold><bold>Panduan Fishing Totem</bold></gold>",
                List.of(
                        "<gray>Struktur 3 blok vertikal untuk aura Luck</gray>",
                        "<gray>& Bobot selama 15 menit (radius 16m).</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka dialog panduan</yellow>"
                ), 0));

        inventory.setItem(SLOT_TRAP, createItem(Material.BARREL,
                "<#f59e0b><bold>Perangkap Ikan (Fish Trap)</bold></#f59e0b>",
                List.of(
                        "<gray>Pasang di Air/Lava untuk menangkap ikan</gray>",
                        "<gray>pasif 0-lag! Kelola lewat <yellow>/fish trap</yellow>.</gray>",
                        "",
                        "<gray>Harga Rupiah:</gray> <green>Rp " + String.format("%,d", FishTrapService.TRAP_PRICE_RUPIAH) + "</green>",
                        "<gray>Harga Entropy:</gray> <light_purple>" + String.format("%,d", FishTrapService.TRAP_PRICE_ENTROPY) + " Entropy</light_purple>",
                        "",
                        "<yellow>▸ Kiri: Rupiah · Kanan: Entropy</yellow>"
                ), FishTrapService.TRAP_CMD));

        inventory.setItem(SLOT_BACK, createItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembali ke /fish</gray>"), 0));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        boolean useEntropy = event.isRightClick();

        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        if (slot == SLOT_TOTEM_GUIDE) {
            if (plugin.getTotemService() != null) {
                plugin.getTotemService().showTotemGuideDialog(player);
            }
            return;
        }
        if (slot == SLOT_FISHFINDER && plugin.getGearService() != null) {
            if (chargeAndDeliver(FishingGearService.FISHFINDER_PRICE_RUPIAH, FishingGearService.FISHFINDER_PRICE_ENTROPY,
                    useEntropy, plugin.getGearService().createFishfinderItem(), "Fishfinder Radar")) {
                render();
            }
            return;
        }
        if (slot == SLOT_TRAP && plugin.getTrapService() != null) {
            if (chargeAndDeliver(FishTrapService.TRAP_PRICE_RUPIAH, FishTrapService.TRAP_PRICE_ENTROPY,
                    useEntropy, plugin.getTrapService().createTrapItem(1), "Perangkap Ikan")) {
                render();
            }
            return;
        }
        FishingGearService.AnglerPiece piece = slotToArmor.get(slot);
        if (piece != null && plugin.getGearService() != null) {
            if (chargeAndDeliver(piece.getPriceRupiah(), piece.getPriceEntropy(),
                    useEntropy, plugin.getGearService().createAnglerArmorItem(piece), piece.getDisplayName())) {
                render();
            }
        }
    }

    private boolean chargeAndDeliver(long rpCost, long entCost, boolean useEntropy, @NotNull ItemStack reward, @NotNull String label) {
        if (useEntropy) {
            var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
            if (!stats.spendEntropy(entCost)) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Entropy kurang! Butuh <light_purple>" + String.format("%,d", entCost) + "</light_purple>.</red>"));
                return false;
            }
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        } else {
            if (!ApexsionsEconomyProvider.isAvailable()) {
                player.sendMessage(plugin.prefixedMessage("<red>Sistem ekonomi sedang tidak tersedia.</red>"));
                return false;
            }
            var eco = ApexsionsEconomyProvider.get();
            if (!eco.has(player.getUniqueId(), "rupiah", rpCost) || !eco.withdraw(player.getUniqueId(), "rupiah", rpCost)) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Saldo Rupiah tidak cukup! Butuh <gold>Rp " + String.format("%,d", rpCost) + "</gold>.</red>"));
                return false;
            }
        }
        FishLeapAnimator.deliverSafely(player, reward, plugin);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.85f, 1.25f);
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli </green>" + label + "<green>!</green>"));
        return true;
    }

    private ItemStack createItem(Material mat, String name, List<String> lore, int cmd) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (cmd > 0) meta.setCustomModelData(cmd);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            List<Component> out = new ArrayList<>();
            for (String l : lore) out.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            meta.lore(out);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
