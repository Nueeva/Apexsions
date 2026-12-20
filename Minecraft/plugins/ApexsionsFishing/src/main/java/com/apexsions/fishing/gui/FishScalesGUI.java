package com.apexsions.fishing.gui;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.ScalesRiskTier;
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
import java.util.concurrent.ThreadLocalRandom;

/**
 * PyroFishingPro-inspired Fish Scales (Timbangan Risiko) GUI (/fish scales).
 * Lets players wager 1 un-weighed custom fish on 4 risk tiers (Low -> Extreme) to multiply its
 * sell price & weight up to x4.0. Strictly enforces single-weigh PDC anti-exploit & safe item return.
 */
public class FishScalesGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int SLOT_FISH = 13;
    public static final int SLOT_LOW = 28;
    public static final int SLOT_MEDIUM = 30;
    public static final int SLOT_HIGH = 32;
    public static final int SLOT_EXTREME = 34;
    public static final int SLOT_BACK = 36;
    public static final int SLOT_INFO = 40;
    public static final int SLOT_CLOSE = 44;

    public FishScalesGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = resolveHasCustomPack(player);
        this.inventory = Bukkit.createInventory(
                this,
                45,
                resolveTitle(player, viewerHasPack)
        );
        renderFrame();
    }

    private static boolean resolveHasCustomPack(@NotNull Player player) {
        try {
            var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Component resolveTitle(@NotNull Player player, boolean hasPack) {
        if (hasPack) {
            try {
                var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
                if (api != null) {
                    return api.buildPaintedMenuTitle("scales", "<#1e293b><bold>Timbangan Ikan (Scales)</bold></#1e293b>", player.getUniqueId());
                }
            } catch (Throwable ignored) {}
        }
        return mm.deserialize("<#1e293b><bold>Timbangan Ikan (Scales)</bold></#1e293b>");
    }

    private ItemStack createFrameFiller(@NotNull Material fallbackGlass) {
        if (viewerHasPack) {
            try {
                var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
                if (api != null) {
                    return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
                }
            } catch (Throwable ignored) {}
        }
        return createGuiItem(fallbackGlass, " ", List.of());
    }

    public void open() {
        renderFrame();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void renderFrame() {
        ItemStack blackGlass = createFrameFiller(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack blueGlass = createFrameFiller(Material.BLUE_STAINED_GLASS_PANE);
        ItemStack cyanGlass = createFrameFiller(Material.CYAN_STAINED_GLASS_PANE);
        ItemStack lightGlass = createFrameFiller(Material.LIGHT_BLUE_STAINED_GLASS_PANE);

        for (int i = 0; i < 45; i++) {
            if (i == SLOT_FISH) continue;
            if (i == 0 || i == 8 || i == 36 || i == 44) {
                inventory.setItem(i, blackGlass);
            } else if (i < 9 || i >= 36 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, blueGlass);
            } else if (i == 12 || i == 14 || i == 4 || i == 22) {
                inventory.setItem(i, lightGlass);
            } else {
                inventory.setItem(i, cyanGlass);
            }
        }

        renderRiskButtons();

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembalikan ikan (jika ada) & buka /fish.</gray>")));

        inventory.setItem(SLOT_INFO, createGuiItem(Material.ANVIL,
                "<#38bdf8><bold>Cara Kerja Timbangan</bold></#38bdf8>",
                List.of(
                        "<gray>1. Letakkan <white>1 ekor ikan</white> di slot tengah atas.</gray>",
                        "<gray>2. Pilih tingkat risiko (<green>Rendah</green> sampai <red>Ekstrem</red>).</gray>",
                        "<gray>3. Jika menang, bobot & harga ikan melonjak hingga <gold>x4.0</gold>!</gray>",
                        "",
                        "<dark_gray>Setiap ikan hanya dapat ditimbang 1 kali.</dark_gray>"
                )));

        inventory.setItem(SLOT_CLOSE, createGuiItem(Material.BARRIER,
                "<red><bold>Tutup Timbangan</bold></red>",
                List.of("<gray>Ikan di slot tengah akan dikembalikan aman.</gray>")));
    }

    private void renderRiskButtons() {
        ItemStack placed = inventory.getItem(SLOT_FISH);
        boolean hasValidFish = placed != null && !placed.getType().isAir()
                && plugin.getLootGenerator().isFish(placed)
                && !plugin.getLootGenerator().isFishWeighed(placed);
        double unitPrice = (hasValidFish && placed.getAmount() > 0)
                ? plugin.getLootGenerator().getFishPrice(placed) / placed.getAmount()
                : 0.0;

        inventory.setItem(SLOT_LOW, buildTierButton(ScalesRiskTier.LOW, hasValidFish, unitPrice));
        inventory.setItem(SLOT_MEDIUM, buildTierButton(ScalesRiskTier.MEDIUM, hasValidFish, unitPrice));
        inventory.setItem(SLOT_HIGH, buildTierButton(ScalesRiskTier.HIGH, hasValidFish, unitPrice));
        inventory.setItem(SLOT_EXTREME, buildTierButton(ScalesRiskTier.EXTREME, hasValidFish, unitPrice));
    }

    private ItemStack buildTierButton(ScalesRiskTier tier, boolean ready, double unitPrice) {
        int pct = (int) Math.round(tier.getWinChance() * 100.0);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Peluang Menang:</gray> <white><bold>" + pct + "%</bold></white>");
        lore.add("<gray>Jika Menang:</gray> <green><bold>x" + String.format(Locale.US, "%.2f", tier.getWinMultiplier()) + "</bold></green> <gray>Harga & Bobot</gray>");
        lore.add("<gray>Jika Kalah:</gray> <red><bold>x" + String.format(Locale.US, "%.2f", tier.getLoseMultiplier()) + "</bold></red> <gray>Harga & Bobot</gray>");
        lore.add("");
        if (ready && unitPrice > 0.0) {
            long winVal = Math.max(1L, Math.round(unitPrice * tier.getWinMultiplier()));
            long loseVal = Math.max(1L, Math.round(unitPrice * tier.getLoseMultiplier()));
            lore.add("<gray>Estimasi Menang:</gray> <gold><bold>Rp " + String.format("%,d", winVal) + "</bold></gold>");
            lore.add("<gray>Estimasi Kalah:</gray> <red>Rp " + String.format("%,d", loseVal) + "</red>");
            lore.add("");
            lore.add("<yellow>Klik untuk mulai menimbang!</yellow>");
        } else {
            lore.add("<gray>Taruh ikan segar (belum ditimbang) di slot tengah dulu.</gray>");
        }
        return createGuiItem(tier.getIcon(), tier.getDisplayName(), lore);
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            event.setCancelled(true);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        int rawSlot = event.getRawSlot();

        // Top inventory interactions
        if (rawSlot >= 0 && rawSlot < 45) {
            if (rawSlot == SLOT_FISH) {
                ItemStack cursor = event.getCursor();
                if (cursor != null && !cursor.getType().isAir()) {
                    if (!validateFishForScales(cursor)) {
                        event.setCancelled(true);
                        return;
                    }
                }
                if (event.getClick() == ClickType.NUMBER_KEY) {
                    int hb = event.getHotbarButton();
                    if (hb >= 0 && hb < 9) {
                        ItemStack hbItem = player.getInventory().getItem(hb);
                        if (hbItem != null && !hbItem.getType().isAir() && !validateFishForScales(hbItem)) {
                            event.setCancelled(true);
                            return;
                        }
                    }
                }
                Bukkit.getScheduler().runTask(plugin, this::renderRiskButtons);
                return;
            }

            event.setCancelled(true);
            switch (rawSlot) {
                case SLOT_LOW -> executeWeigh(ScalesRiskTier.LOW);
                case SLOT_MEDIUM -> executeWeigh(ScalesRiskTier.MEDIUM);
                case SLOT_HIGH -> executeWeigh(ScalesRiskTier.HIGH);
                case SLOT_EXTREME -> executeWeigh(ScalesRiskTier.EXTREME);
                case SLOT_BACK -> {
                    returnFishToPlayer();
                    new FishingProfileGUI(plugin, player).open();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
                case SLOT_CLOSE -> {
                    player.closeInventory();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
                default -> {}
            }
            return;
        }

        // Shift-click from bottom player inventory into SLOT_FISH
        if (event.isShiftClick() && event.getView().getBottomInventory().equals(event.getClickedInventory())) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) return;
            event.setCancelled(true);
            if (!validateFishForScales(clicked)) return;
            ItemStack existing = inventory.getItem(SLOT_FISH);
            if (existing != null && !existing.getType().isAir()) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<yellow>Slot timbangan sudah terisi. Ambil dulu ikan di slot tengah.</yellow>"));
                return;
            }
            ItemStack single = clicked.clone();
            single.setAmount(1);
            if (clicked.getAmount() > 1) {
                clicked.setAmount(clicked.getAmount() - 1);
            } else {
                event.setCurrentItem(null);
            }
            inventory.setItem(SLOT_FISH, single);
            player.playSound(player.getLocation(), Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.8f, 1.2f);
            renderRiskButtons();
        }
    }

    public void handleDrag(@NotNull InventoryDragEvent event) {
        for (int slot : event.getRawSlots()) {
            if (slot < 45 && slot != SLOT_FISH) {
                event.setCancelled(true);
                return;
            }
        }
        ItemStack oldCursor = event.getOldCursor();
        if (oldCursor != null && !oldCursor.getType().isAir() && !validateFishForScales(oldCursor)) {
            event.setCancelled(true);
            return;
        }
        Bukkit.getScheduler().runTask(plugin, this::renderRiskButtons);
    }

    public void handleClose(@NotNull InventoryCloseEvent event) {
        returnFishToPlayer();
    }

    private boolean validateFishForScales(@NotNull ItemStack item) {
        if (!plugin.getLootGenerator().isFish(item)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Timbangan hanya menerima ikan segar hasil tangkapan.</red>"));
            return false;
        }
        if (plugin.getLootGenerator().isFishWeighed(item)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Ikan ini sudah pernah ditimbang sebelumnya (maksimal 1x per ikan).</red>"));
            return false;
        }
        return true;
    }

    private void executeWeigh(@NotNull ScalesRiskTier tier) {
        ItemStack slotItem = inventory.getItem(SLOT_FISH);
        if (slotItem == null || slotItem.getType().isAir() || !validateFishForScales(slotItem)) {
            return;
        }

        // Weigh strictly 1 fish at a time even if stacked
        ItemStack targetFish = slotItem.clone();
        targetFish.setAmount(1);
        ItemStack remainder = null;
        if (slotItem.getAmount() > 1) {
            remainder = slotItem.clone();
            remainder.setAmount(slotItem.getAmount() - 1);
        }

        ScalesRiskTier.ScaleRollOutcome outcome = tier.evaluateRoll(ThreadLocalRandom.current().nextDouble());
        long newPrice = plugin.getLootGenerator().applyScaleResult(targetFish, tier, outcome.won(), outcome.multiplier());
        if (newPrice < 0L) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Put weighed fish back in slot (or return remainder cleanly to inventory)
        inventory.setItem(SLOT_FISH, targetFish);
        if (remainder != null) {
            Map<Integer, ItemStack> left = player.getInventory().addItem(remainder);
            for (ItemStack ov : left.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), ov);
            }
        }

        if (outcome.won()) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.35f);
            player.sendMessage(plugin.prefixedMessage("<green><bold>TIMBANGAN MENANG!</bold></green> "
                    + "<gray>(" + tier.getShortLabel() + ") Harga ikan melonjak <gold><bold>x"
                    + String.format(Locale.US, "%.2f", outcome.multiplier()) + "</bold></gold> menjadi "
                    + "<yellow><bold>Rp " + String.format("%,d", newPrice) + "</bold></yellow>!"));
        } else {
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.85f, 0.8f);
            player.sendMessage(plugin.prefixedMessage("<red><bold>TIMBANGAN MELESET!</bold></red> "
                    + "<gray>(" + tier.getShortLabel() + ") Harga ikan turun <red>x"
                    + String.format(Locale.US, "%.2f", outcome.multiplier()) + "</red> menjadi "
                    + "<yellow>Rp " + String.format("%,d", newPrice) + "</yellow>."));
        }
        renderRiskButtons();
    }

    private void returnFishToPlayer() {
        ItemStack item = inventory.getItem(SLOT_FISH);
        if (item != null && !item.getType().isAir()) {
            inventory.setItem(SLOT_FISH, null);
            Map<Integer, ItemStack> left = player.getInventory().addItem(item);
            for (ItemStack ov : left.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), ov);
            }
        }
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
