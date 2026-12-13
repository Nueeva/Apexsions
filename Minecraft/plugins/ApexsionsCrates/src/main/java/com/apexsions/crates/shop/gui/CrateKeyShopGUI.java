package com.apexsions.crates.shop.gui;

import com.apexsions.crates.ApexsionsCratesPlugin;
import com.apexsions.crates.key.CrateKey;
import com.apexsions.crates.shop.CrateKeyShopManager;
import com.apexsions.crates.shop.KeyShopEntry;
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

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Player-facing Crate Key Shop GUI.
 * Uses a single-tap flow with a clickable 1x / 5x / 10x quantity toggle for Bedrock & Java parity.
 */
public class CrateKeyShopGUI implements InventoryHolder {

    private static final int SLOT_QTY_TOGGLE = 51;
    private static final Map<UUID, Integer> PLAYER_BUY_AMOUNTS = new ConcurrentHashMap<>();

    private static final int[] CONTENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final ApexsionsCratesPlugin plugin;
    private final Player player;
    private final CrateKeyShopManager shopManager;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Inventory inventory;
    private final Map<Integer, String> slotKeyMap = new HashMap<>();
    private int page = 1;

    public CrateKeyShopGUI(@NotNull ApexsionsCratesPlugin plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.shopManager = plugin.getKeyShopManager();
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<gradient:#f39c12:#e74c3c><bold>Toko Kunci Crate</bold></gradient>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();
        slotKeyMap.clear();

        ItemStack borderPane = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decorPane = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        // Fill borders
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderPane);
            }
        }
        inventory.setItem(1, decorPane);
        inventory.setItem(7, decorPane);
        inventory.setItem(46, decorPane);
        inventory.setItem(52, decorPane);

        // Header slot 4: Info Beacon
        inventory.setItem(4, createHeaderItem());

        // Keys list
        List<KeyShopEntry> enabledEntries = shopManager.getEnabledEntries();
        int itemsPerPage = CONTENT_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) enabledEntries.size() / itemsPerPage));
        if (page > totalPages) page = totalPages;

        int startIndex = (page - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, enabledEntries.size());

        for (int i = startIndex; i < endIndex; i++) {
            int slot = CONTENT_SLOTS[i - startIndex];
            KeyShopEntry entry = enabledEntries.get(i);
            CrateKey crateKey = plugin.getKeyManager().getKeyById(entry.getKeyId());
            if (crateKey == null) continue;

            slotKeyMap.put(slot, entry.getKeyId());
            inventory.setItem(slot, createKeyShopItem(entry, crateKey));
        }

        // Navigation controls
        if (page > 1) {
            inventory.setItem(48, createNavButton(Material.ARROW, "<yellow>◀ Halaman " + (page - 1) + "</yellow>"));
        }
        if (page < totalPages) {
            inventory.setItem(50, createNavButton(Material.ARROW, "<yellow>Halaman " + (page + 1) + " ▶</yellow>"));
        }

        // Slot 49: Close
        ItemStack closeBtn = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeBtn.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(mm.deserialize("<red><bold>Tutup</bold></red>"));
            closeBtn.setItemMeta(closeMeta);
        }
        inventory.setItem(49, closeBtn);

        // Slot 51: Tap-friendly Quantity Toggle (1x / 5x / 10x)
        int buyAmount = getBuyAmount();
        ItemStack qtyBtn = new ItemStack(Material.HOPPER);
        ItemMeta qtyMeta = qtyBtn.getItemMeta();
        if (qtyMeta != null) {
            qtyMeta.displayName(mm.deserialize("<yellow><bold>Jumlah Beli: <aqua>" + buyAmount + "x</aqua></bold></yellow>"));
            qtyMeta.lore(List.of(
                    mm.deserialize("<gray>Atur jumlah kunci untuk setiap 1x tap.</gray>"),
                    Component.empty(),
                    mm.deserialize((buyAmount == 1 ? "<green>▶ 1x</green>" : "<dark_gray>  1x</dark_gray>")
                            + " <dark_gray>|</dark_gray> "
                            + (buyAmount == 5 ? "<green>▶ 5x</green>" : "<dark_gray>  5x</dark_gray>")
                            + " <dark_gray>|</dark_gray> "
                            + (buyAmount == 10 ? "<green>▶ 10x</green>" : "<dark_gray>  10x</dark_gray>")),
                    Component.empty(),
                    mm.deserialize("<yellow>Tap / Klik untuk ganti (1x → 5x → 10x)</yellow>")
            ));
            qtyBtn.setItemMeta(qtyMeta);
        }
        inventory.setItem(SLOT_QTY_TOGGLE, qtyBtn);
    }

    private int getBuyAmount() {
        int val = PLAYER_BUY_AMOUNTS.getOrDefault(player.getUniqueId(), 1);
        return (val == 5 || val == 10) ? val : 1;
    }

    private int cycleBuyAmount() {
        int cur = getBuyAmount();
        int next = (cur == 1) ? 5 : (cur == 5 ? 10 : 1);
        PLAYER_BUY_AMOUNTS.put(player.getUniqueId(), next);
        return next;
    }

    private ItemStack createHeaderItem() {
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<gradient:#e67e22:#f1c40f><bold>Toko Kunci Crate Apexsions</bold></gradient>"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Beli kunci crate menggunakan saldo dalam game.</gray>"));
            lore.add(Component.empty());

            double rupiahBal = shopManager.getPlayerBalance(player, "rupiah");
            double diamondBal = shopManager.getPlayerBalance(player, "diamond");
            double coinsBal = shopManager.getPlayerBalance(player, "battle_coins");

            lore.add(mm.deserialize("<gray>Saldo Rupiah:</gray> <green><bold>" + shopManager.formatPrice(rupiahBal, "rupiah") + "</bold></green>"));
            lore.add(mm.deserialize("<gray>Saldo Diamond:</gray> <aqua><bold>" + (long) diamondBal + " Diamond</bold></aqua>"));
            lore.add(mm.deserialize("<gray>Saldo Battle Coins:</gray> <yellow><bold>" + (long) coinsBal + " Koin</bold></yellow>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<yellow>Tap / Klik kunci di bawah untuk beli <aqua>" + getBuyAmount() + "x</aqua>.</yellow>"));
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createKeyShopItem(KeyShopEntry entry, CrateKey crateKey) {
        ItemStack base = crateKey.getItemStack();
        if (base.getType().isAir()) {
            base = new ItemStack(Material.TRIPWIRE_HOOK);
        } else {
            base = base.clone();
        }

        ItemMeta meta = base.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<gradient:#f39c12:#f1c40f><bold>" + crateKey.getName() + "</bold></gradient>"));

            int buyAmount = getBuyAmount();
            double unitPrice = entry.getPrice();
            String currency = entry.getCurrency();
            String unitFormatted = shopManager.formatPrice(unitPrice, currency);
            String totalFormatted = shopManager.formatPrice(unitPrice * buyAmount, currency);

            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Tipe Kunci: <yellow>" + (crateKey.isVirtual() ? "Virtual" : "Item Fisik") + "</yellow></gray>"));
            String currTag = "diamond".equalsIgnoreCase(currency) ? "Diamond" : (("battle_coins".equalsIgnoreCase(currency) || "battlecoins".equalsIgnoreCase(currency)) ? "Battle Coins" : "Rupiah (Rp)");
            lore.add(mm.deserialize("<gray>Mata Uang: <gold>" + currTag + "</gold></gray>"));
            lore.add(mm.deserialize("<gray>Harga Satuan:</gray> <gold>" + unitFormatted + "</gold>"));
            lore.add(mm.deserialize("<gray>Total (" + buyAmount + "x):</gray> <gold><bold>" + totalFormatted + "</bold></gold>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<yellow>Tap / Klik:</yellow> <white>Beli <aqua>" + buyAmount + "x</aqua> kunci</white>"));

            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            base.setItemMeta(meta);
        }
        return base;
    }

    private ItemStack createNavButton(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createGlass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();

        if (slot == 49) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }

        if (slot == SLOT_QTY_TOGGLE) {
            cycleBuyAmount();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.25f);
            buildGUI();
            return;
        }

        if (slot == 48 && page > 1) {
            page--;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            buildGUI();
            return;
        }

        if (slot == 50) {
            page++;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            buildGUI();
            return;
        }

        String keyId = slotKeyMap.get(slot);
        if (keyId != null) {
            boolean bought = shopManager.buyKey(player, keyId, getBuyAmount());
            if (bought) {
                buildGUI(); // Refresh balance and display
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
