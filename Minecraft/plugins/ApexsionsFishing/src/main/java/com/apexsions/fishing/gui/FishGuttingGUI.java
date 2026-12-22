package com.apexsions.fishing.gui;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.RodAugment;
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
import java.util.Map;

/**
 * PyroFishingPro-inspired Fish Gutting Station (/fish gut).
 * Dissolves caught fish into Fishing Entropy used to socket Rod Augments (/fish augment).
 * Mirrors FishSellGUI anti-dupe guarantees (fish-only drop box, SWAP_OFFHAND blocked,
 * safe return on close, protects Legendary/Secret fish during Quick-Gut).
 */
public class FishGuttingGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int DROP_SLOTS_COUNT = 45;
    public static final int SLOT_BACK = 45;
    public static final int SLOT_QUICK_GUT = 47;
    public static final int SLOT_PREVIEW = 49;
    public static final int SLOT_CONFIRM = 51;
    public static final int SLOT_CANCEL = 53;

    public FishGuttingGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                mm.deserialize("<#c084fc><bold>Potong Ikan (Entropy)</bold></#c084fc>")
        );
        renderBottomBar();
    }

    public void open() {
        renderBottomBar();
        player.openInventory(inventory);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    private boolean hasPrecisionCuttingHeld() {
        return plugin.getRodManager().hasAugment(player.getInventory().getItemInMainHand(), RodAugment.PRECISION_CUTTING)
                || plugin.getRodManager().hasAugment(player.getInventory().getItemInOffHand(), RodAugment.PRECISION_CUTTING);
    }

    public void renderBottomBar() {
        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembalikan ikan di kotak & buka /fish.</gray>")));

        inventory.setItem(SLOT_QUICK_GUT, createGuiItem(Material.AMETHYST_CLUSTER,
                "<light_purple><bold>Potong Cepat dari Inventori</bold></light_purple>",
                List.of(
                        "<gray>Ubah semua ikan <white>Common–Epic</white> di tas utama</gray>",
                        "<gray>menjadi saldo <light_purple>Entropy</light_purple>.</gray>",
                        "<dark_gray>(Ikan Legendary, Secret & Offhand tetap dilindungi!)</dark_gray>",
                        "",
                        "<yellow>Klik untuk potong cepat</yellow>"
                )));

        updatePreview();

        inventory.setItem(SLOT_CONFIRM, createGuiItem(Material.LIME_CONCRETE,
                "<green><bold>Konfirmasi Potong Isi Kotak</bold></green>",
                List.of(
                        "<gray>Ubah seluruh ikan yang Anda taruh</gray>",
                        "<gray>di kotak atas menjadi <light_purple>Entropy</light_purple>.</gray>",
                        "",
                        "<green>Klik untuk memanen Entropy</green>"
                )));

        inventory.setItem(SLOT_CANCEL, createGuiItem(Material.RED_CONCRETE,
                "<red><bold>Kembalikan Semua Ikan</bold></red>",
                List.of("<gray>Kembalikan ikan di kotak ke inventori Anda.</gray>")));

        ItemStack border = createGuiItem(Material.BLUE_STAINED_GLASS_PANE, " ", List.of());
        for (int s : new int[]{46, 48, 50, 52}) {
            inventory.setItem(s, border);
        }
    }

    public void updatePreview() {
        int fishCount = 0;
        long totalEntropy = 0L;
        boolean prec = hasPrecisionCuttingHeld();

        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                fishCount += item.getAmount();
                totalEntropy += plugin.getLootGenerator().calculateGuttingEntropy(item, prec);
            }
        }
        long currentBal = plugin.getVaultStorage().getStats(player.getUniqueId()).getEntropy();

        inventory.setItem(SLOT_PREVIEW, createGuiItem(Material.GLISTERING_MELON_SLICE,
                "<light_purple><bold>Estimasi Panen Entropy</bold></light_purple>",
                List.of(
                        "<gray>Ikan di kotak:</gray> <white><bold>" + fishCount + " ekor</bold></white>",
                        "<gray>Precision Cutting:</gray> " + (prec ? "<green>AKTIF (+30%)</green>" : "<dark_gray>Tidak terpasang</dark_gray>"),
                        "",
                        "<gray>Perolehan:</gray> <light_purple><bold>+" + String.format("%,d", totalEntropy) + " Entropy</bold></light_purple>",
                        "<gray>Saldo Anda:</gray> <aqua>" + String.format("%,d", currentBal) + " Entropy</aqua>"
                )));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            event.setCancelled(true);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot >= DROP_SLOTS_COUNT && rawSlot < 54) {
            event.setCancelled(true);
            handleActionBarClick(rawSlot);
            return;
        }

        if (rawSlot >= 0 && rawSlot < DROP_SLOTS_COUNT) {
            ItemStack cursor = event.getCursor();
            if (cursor != null && !cursor.getType().isAir() && !plugin.getLootGenerator().isFish(cursor)) {
                event.setCancelled(true);
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Stasiun Potong hanya menerima ikan segar hasil tangkapan.</red>"));
                return;
            }
            if (event.getClick() == ClickType.NUMBER_KEY) {
                int hb = event.getHotbarButton();
                if (hb >= 0 && hb < 9) {
                    ItemStack hbItem = player.getInventory().getItem(hb);
                    if (hbItem != null && !hbItem.getType().isAir() && !plugin.getLootGenerator().isFish(hbItem)) {
                        event.setCancelled(true);
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                        return;
                    }
                }
            }
            Bukkit.getScheduler().runTask(plugin, this::updatePreview);
            return;
        }

        if (event.isShiftClick() && event.getView().getBottomInventory().equals(event.getClickedInventory())) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked != null && !clicked.getType().isAir() && !plugin.getLootGenerator().isFish(clicked)) {
                event.setCancelled(true);
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(plugin.prefixedMessage("<red>Item ini bukan ikan segar.</red>"));
                return;
            }
            Bukkit.getScheduler().runTask(plugin, this::updatePreview);
        }
    }

    public void handleDrag(@NotNull InventoryDragEvent event) {
        for (int slot : event.getRawSlots()) {
            if (slot >= DROP_SLOTS_COUNT && slot < 54) {
                event.setCancelled(true);
                return;
            }
        }
        ItemStack oldCursor = event.getOldCursor();
        if (oldCursor != null && !oldCursor.getType().isAir() && !plugin.getLootGenerator().isFish(oldCursor)) {
            event.setCancelled(true);
            return;
        }
        Bukkit.getScheduler().runTask(plugin, this::updatePreview);
    }

    public void handleClose(@NotNull InventoryCloseEvent event) {
        returnBoxItems();
    }

    private void handleActionBarClick(int slot) {
        switch (slot) {
            case SLOT_BACK -> {
                returnBoxItems();
                new FishingProfileGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_CANCEL -> {
                returnBoxItems();
                updatePreview();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 0.9f);
            }
            case SLOT_CONFIRM -> confirmGutBox();
            case SLOT_QUICK_GUT -> quickGutInventory();
            default -> {}
        }
    }

    private void confirmGutBox() {
        boolean prec = hasPrecisionCuttingHeld();
        int count = 0;
        long totalEntropy = 0L;

        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                count += item.getAmount();
                totalEntropy += plugin.getLootGenerator().calculateGuttingEntropy(item, prec);
                inventory.setItem(i, null);
            }
        }

        if (count == 0 || totalEntropy <= 0L) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<yellow>Letakkan minimal 1 ikan segar di kotak terlebih dahulu.</yellow>"));
            return;
        }

        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        stats.addEntropy(totalEntropy);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (plugin.getGuideService() != null) {
            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_SELL_GUT);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.25f);
        player.sendMessage(plugin.prefixedMessage("<light_purple><bold>Stasiun Potong!</bold></light_purple> <gray>Berhasil memanen <light_purple><bold>+"
                + String.format("%,d", totalEntropy) + " Entropy</bold></light_purple> dari <white>" + count + " ekor</white> ikan. "
                + "Total saldo: <aqua>" + String.format("%,d", stats.getEntropy()) + " Entropy</aqua>."));
        updatePreview();
    }

    private void quickGutInventory() {
        boolean prec = hasPrecisionCuttingHeld();
        int count = 0;
        long totalEntropy = 0L;
        int protectedTrophies = 0;

        ItemStack[] storage = player.getInventory().getStorageContents();
        for (int i = 0; i < storage.length; i++) {
            ItemStack item = storage[i];
            if (item == null || item.getType().isAir() || !plugin.getLootGenerator().isFish(item)) continue;
            FishRarity rarity = plugin.getLootGenerator().getFishRarity(item);
            if (rarity == FishRarity.LEGENDARY || rarity == FishRarity.SECRET) {
                protectedTrophies += item.getAmount();
                continue;
            }
            count += item.getAmount();
            totalEntropy += plugin.getLootGenerator().calculateGuttingEntropy(item, prec);
            storage[i] = null;
        }

        if (count == 0 || totalEntropy <= 0L) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            String msg = protectedTrophies > 0
                    ? "<yellow>Tidak ada ikan Common–Epic di tas. (" + protectedTrophies + " trofi Legendary/Secret dilindungi!)</yellow>"
                    : "<yellow>Tidak ada ikan segar di inventori utama Anda.</yellow>";
            player.sendMessage(plugin.prefixedMessage(msg));
            return;
        }

        player.getInventory().setStorageContents(storage);
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        stats.addEntropy(totalEntropy);
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (plugin.getGuideService() != null) {
            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_SELL_GUT);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.35f);
        String protNote = protectedTrophies > 0 ? " <dark_gray>(" + protectedTrophies + " trofi dilindungi)</dark_gray>" : "";
        player.sendMessage(plugin.prefixedMessage("<light_purple><bold>Potong Cepat!</bold></light_purple> <gray>Memanen <light_purple><bold>+"
                + String.format("%,d", totalEntropy) + " Entropy</bold></light_purple> dari <white>" + count + " ekor</white> ikan." + protNote));
        updatePreview();
    }

    private void returnBoxItems() {
        for (int i = 0; i < DROP_SLOTS_COUNT; i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && !item.getType().isAir()) {
                inventory.setItem(i, null);
                Map<Integer, ItemStack> left = player.getInventory().addItem(item);
                for (ItemStack ov : left.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), ov);
                }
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
