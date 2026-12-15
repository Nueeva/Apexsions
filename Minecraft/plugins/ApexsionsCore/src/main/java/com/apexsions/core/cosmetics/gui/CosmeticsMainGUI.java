package com.apexsions.core.cosmetics.gui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.CosmeticItem;
import com.apexsions.core.cosmetics.CosmeticType;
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

import java.util.*;

/**
 * 54-Slot Paginated 6-Tab Cosmetics GUI for 3D Wings/Capes, 3D Crowns/Halos,
 * Native 1.21.4+ Armor Skins, Pixel/Particle Auras, Sprint Trails, and Kill FX.
 */
public class CosmeticsMainGUI implements InventoryHolder {

    private static final int[] DISPLAY_SLOTS = new int[]{
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private CosmeticType activeTab = CosmeticType.WINGS;
    private int page = 0;
    private final Map<Integer, CosmeticItem> slotItemMap = new HashMap<>();

    public CosmeticsMainGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Koleksi Kosmetik 3D Apexsions</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();
        slotItemMap.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }

        // --- 6 CATEGORY TABS (Top Row: Slots 1, 2, 3, 5, 6, 7) ---
        inventory.setItem(1, createTabItem(Material.PAPER, 7001, "<#f5c542><bold>Sayap & Jubah 3D</bold></#f5c542>", activeTab == CosmeticType.WINGS));
        inventory.setItem(2, createTabItem(Material.PAPER, 7101, "<gold><bold>Mahkota & Halo 3D</bold></gold>", activeTab == CosmeticType.HEAD));
        inventory.setItem(3, createTabItem(Material.NETHERITE_CHESTPLATE, 0, "<light_purple><bold>Skin Armor</bold></light_purple>", activeTab == CosmeticType.ARMOR_SKIN));
        inventory.setItem(5, createTabItem(Material.GLOWSTONE, 0, "<yellow><bold>Aura Tubuh</bold></yellow>", activeTab == CosmeticType.AURA));
        inventory.setItem(6, createTabItem(Material.LEATHER_BOOTS, 0, "<aqua><bold>Jejak Kaki</bold></aqua>", activeTab == CosmeticType.TRAIL));
        inventory.setItem(7, createTabItem(Material.DIAMOND_SWORD, 0, "<red><bold>Efek Kill</bold></red>", activeTab == CosmeticType.KILL_EFFECT));

        String currentActiveId = plugin.getCosmeticsManager().getActiveCosmeticId(player.getUniqueId(), activeTab);
        List<CosmeticItem> items = plugin.getCosmeticsManager().getCosmeticsByType(activeTab);
        int perPage = DISPLAY_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) perPage));
        page = Math.max(0, Math.min(page, totalPages - 1));

        int start = page * perPage;
        for (int i = 0; i < perPage && (start + i) < items.size(); i++) {
            int slot = DISPLAY_SLOTS[i];
            CosmeticItem item = items.get(start + i);
            slotItemMap.put(slot, item);

            boolean unlocked = plugin.getCosmeticsManager().isCosmeticUnlocked(player, item);
            boolean equipped = (currentActiveId != null && currentActiveId.equalsIgnoreCase(item.getId()));

            ItemStack displayItem = new ItemStack(item.getIcon() != null ? item.getIcon() : Material.PAPER);
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                if (item.getCustomModelData() > 0) {
                    meta.setCustomModelData(item.getCustomModelData());
                }
                meta.displayName(mm.deserialize("<!i>" + item.getDisplayName()));
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<!i><gray>" + item.getDescription() + "</gray>"));
                lore.add(Component.empty());

                if (item.getCondition() != null) {
                    lore.add(mm.deserialize("<!i>" + item.getCondition().getDescription()));
                }
                lore.add(Component.empty());
                if (equipped) {
                    lore.add(mm.deserialize("<!i><green><bold>Sedang Dipakai</bold></green>"));
                    lore.add(mm.deserialize("<!i><yellow>Klik untuk melepas kosmetik ini</yellow>"));
                } else if (unlocked) {
                    lore.add(mm.deserialize("<!i><aqua><bold>Terbuka</bold></aqua>"));
                    lore.add(mm.deserialize("<!i><yellow>Klik untuk memakai kosmetik ini</yellow>"));
                } else {
                    lore.add(mm.deserialize("<!i><red><bold>Terkunci</bold></red>"));
                    lore.add(mm.deserialize("<!i><gray>Buka via syarat di atas, Crate Key, atau Webstore.</gray>"));
                }
                meta.lore(lore);
                displayItem.setItemMeta(meta);
            }
            inventory.setItem(slot, displayItem);
        }

        // Pagination buttons (Slots 46 & 52)
        if (page > 0) {
            inventory.setItem(46, createSimpleBtn(Material.ARROW, "<yellow><bold>Halaman Sebelumnya</bold></yellow>", "<gray>Hal " + page + " / " + totalPages + "</gray>"));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(52, createSimpleBtn(Material.ARROW, "<yellow><bold>Halaman Berikutnya</bold></yellow>", "<gray>Hal " + (page + 2) + " / " + totalPages + "</gray>"));
        }

        // Slot 48: Clear Active
        inventory.setItem(48, createSimpleBtn(Material.LAVA_BUCKET, "<red><bold>Lepas Kategori Ini</bold></red>",
                "<gray>Matikan kosmetik yang aktif di tab ini (Hal " + (page + 1) + "/" + totalPages + ").</gray>"));
        // Slot 50: Close
        inventory.setItem(50, createSimpleBtn(Material.OAK_DOOR, "<red><bold>Tutup Menu</bold></red>", "<gray>Kembali ke permainan.</gray>"));
    }

    private ItemStack createTabItem(Material mat, int cmd, String name, boolean selected) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (cmd > 0) meta.setCustomModelData(cmd);
            meta.displayName(mm.deserialize("<!i>" + name));
            meta.lore(List.of(mm.deserialize(selected ? "<!i><green><bold>Tab Aktif</bold></green>" : "<!i><gray>Klik untuk membuka kategori ini.</gray>")));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createSimpleBtn(Material mat, String title, String subtitle) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + title));
            meta.lore(List.of(mm.deserialize("<!i>" + subtitle)));
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 50) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }
        if (slot == 46 && page > 0) {
            page--;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
            buildGUI();
            return;
        }
        if (slot == 52) {
            page++;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
            buildGUI();
            return;
        }

        // Tab Switching
        CosmeticType clickedTab = switch (slot) {
            case 1 -> CosmeticType.WINGS;
            case 2 -> CosmeticType.HEAD;
            case 3 -> CosmeticType.ARMOR_SKIN;
            case 5 -> CosmeticType.AURA;
            case 6 -> CosmeticType.TRAIL;
            case 7 -> CosmeticType.KILL_EFFECT;
            default -> null;
        };
        if (clickedTab != null) {
            activeTab = clickedTab;
            page = 0;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        if (slot == 48) {
            plugin.getCosmeticsManager().clearCosmetic(player, activeTab);
            player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Kosmetik pada kategori ini telah dilepas.</yellow>"));
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        if (slotItemMap.containsKey(slot)) {
            CosmeticItem item = slotItemMap.get(slot);
            if (!plugin.getCosmeticsManager().isCosmeticUnlocked(player, item)) {
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <red>Kosmetik ini masih terkunci.</red>"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                return;
            }

            String currentId = plugin.getCosmeticsManager().getActiveCosmeticId(player.getUniqueId(), activeTab);
            if (currentId != null && currentId.equalsIgnoreCase(item.getId())) {
                plugin.getCosmeticsManager().clearCosmetic(player, activeTab);
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Kosmetik dilepas.</yellow>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 1.2f);
            } else {
                plugin.getCosmeticsManager().setCosmetic(player, item);
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <green>Kosmetik </green>" + item.getDisplayName() + "<green> aktif!</green>"));
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.4f);
            }
            buildGUI();
        }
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

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
