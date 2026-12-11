package com.apexsions.customenchants.gui;

import com.apexsions.core.kit.KitStatType;
import com.apexsions.customenchants.ApexsionsCustomEnchantsPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Dedicated GUI for configuring a specific Armor Set Bonus Tier (2-Piece Half Set or 4-Piece Full Set).
 * Each stat opens its own StatValuePickerGUI when clicked.
 */
public class ArmorSetBonusTierGUI implements InventoryHolder {

    private final ApexsionsCustomEnchantsPlugin plugin;
    private final Player player;
    private final int tierPieces; // 2 or 4
    private final Map<KitStatType, Double> tierStats;
    private final ArmorSetBonusPickerGUI hubGUI;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ArmorSetBonusTierGUI(ApexsionsCustomEnchantsPlugin plugin, Player player, int tierPieces,
                                Map<KitStatType, Double> tierStats, ArmorSetBonusPickerGUI hubGUI) {
        this.plugin = plugin;
        this.player = player;
        this.tierPieces = tierPieces;
        this.tierStats = tierStats;
        this.hubGUI = hubGUI;
        String title = tierPieces == 2
                ? "<aqua><bold>Bonus 2-Piece (Half Set)</bold></aqua>"
                : "<#f5c542><bold>Bonus 4-Piece (Full Set)</bold></#f5c542>";
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize(title));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createItem(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>", null, false);
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, border);
        }

        // Slot 4: Info Header
        Material headerMat = tierPieces == 2 ? Material.CHAINMAIL_CHESTPLATE : Material.NETHERITE_CHESTPLATE;
        String tierName = tierPieces == 2 ? "2 Pieces (Half Set)" : "4 Pieces (Full Set)";
        inventory.setItem(4, createItem(headerMat,
                "<#f5c542><bold>Pengaturan Bonus Tier: " + tierName + "</bold></#f5c542>",
                List.of(
                        mm.deserialize("<gray>Syarat Aktif: Memakai minimal <#f5c542>" + tierPieces + " bagian armor</#f5c542> set ini.</gray>"),
                        mm.deserialize("<gray>Stat aktif saat ini: <white>" + tierStats.size() + " Stat</white></gray>"),
                        Component.empty(),
                        mm.deserialize("<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Atur nilai stat</white>"),
                        mm.deserialize("<red>Klik Kanan</red> <dark_gray>·</dark_gray> <white>Nonaktifkan stat</white>")
                ), true));

        // 5 Defensive Stat Buttons (Slots 11..15)
        addStatButton(11, KitStatType.DAMAGE_REDUCTION, Material.SHIELD);
        addStatButton(12, KitStatType.CRITICAL_DAMAGE_REDUCTION, Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        addStatButton(13, KitStatType.DODGE_CHANCE, Material.FEATHER);
        addStatButton(14, KitStatType.EXTRA_MAX_HEALTH, Material.GOLDEN_APPLE);
        addStatButton(15, KitStatType.MOVEMENT_SPEED_BOOST, Material.SUGAR);

        // Slot 40: Clear All in this tier
        inventory.setItem(40, createItem(Material.LAVA_BUCKET,
                "<red><bold>Hapus Semua Stat Tier Ini</bold></red>",
                List.of(
                        mm.deserialize("<gray>Kosongkan semua efek bonus untuk tier " + tierPieces + "-Piece ini.</gray>"),
                        Component.empty(),
                        mm.deserialize("<red>Klik untuk mengosongkan tier ini.</red>")
                ), false));

        // Slot 45: Back to Hub
        inventory.setItem(45, createItem(Material.ARROW,
                "<gray><bold>Simpan & Kembali</bold></gray>",
                List.of(
                        mm.deserialize("<gray>Kembali ke menu pemilihan set bonus.</gray>")
                ), false));
    }

    private void addStatButton(int slot, KitStatType type, Material icon) {
        boolean isActive = tierStats.containsKey(type);
        double val = tierStats.getOrDefault(type, 0.0);

        List<Component> lore = new ArrayList<>();
        lore.add(mm.deserialize("<gray>Stat: <gold>" + type.getDisplayName() + "</gold></gray>"));
        lore.add(Component.empty());
        if (isActive) {
            lore.add(mm.deserialize("<green>● Status: AKTIF (<gold>" + type.formatValue(val) + "</gold>)</green>"));
        } else {
            lore.add(mm.deserialize("<dark_gray>● Status: Non-aktif</dark_gray>"));
        }
        lore.add(Component.empty());
        lore.add(mm.deserialize("<green>Klik Kiri</green> <dark_gray>·</dark_gray> <white>Atur nilai / persentase</white>"));
        if (isActive) {
            lore.add(mm.deserialize("<red>Klik Kanan</red> <dark_gray>·</dark_gray> <white>Hapus stat ini</white>"));
        }

        String title = (isActive ? "<green><bold>[Aktif] " : "<gray>") + type.getDisplayName() + (isActive ? "</bold></green>" : "</gray>");
        inventory.setItem(slot, createItem(icon, title, lore, isActive));
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        ClickType click = event.getClick();

        // Back
        if (slot == 45) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            hubGUI.open();
            return;
        }

        // Clear All
        if (slot == 40) {
            tierStats.clear();
            player.playSound(player.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1.0f, 1.0f);
            player.sendMessage(mm.deserialize("<red>Seluruh stat bonus untuk tier " + tierPieces + "-Pieces berhasil dikosongkan.</red>"));
            buildGUI();
            return;
        }

        // Stat Selection (5 Defensive Stats)
        KitStatType type = switch (slot) {
            case 11 -> KitStatType.DAMAGE_REDUCTION;
            case 12 -> KitStatType.CRITICAL_DAMAGE_REDUCTION;
            case 13 -> KitStatType.DODGE_CHANCE;
            case 14 -> KitStatType.EXTRA_MAX_HEALTH;
            case 15 -> KitStatType.MOVEMENT_SPEED_BOOST;
            default -> null;
        };

        if (type != null) {
            if (click.isRightClick()) {
                if (tierStats.containsKey(type)) {
                    tierStats.remove(type);
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
                    player.sendMessage(mm.deserialize("<red>Stat <gold>" + type.getDisplayName() + "</gold> dihapus dari tier ini.</red>"));
                    buildGUI();
                }
            } else {
                // Left-click: Open dedicated StatValuePickerGUI!
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                double current = tierStats.getOrDefault(type, 0.0); // 0.0 = not yet configured!
                new StatValuePickerGUI(plugin, player, type, current, this, selectedVal -> {
                    if (selectedVal <= 0.0) {
                        tierStats.remove(type);
                    } else {
                        tierStats.put(type, selectedVal);
                    }
                }).open();
            }
        }
    }

    private ItemStack createItem(Material mat, String name, List<Component> lore, boolean glow) {
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();
        if (meta != null) {
            if (name != null) meta.displayName(mm.deserialize(name));
            if (lore != null) meta.lore(lore);
            if (glow) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            is.setItemMeta(meta);
        }
        return is;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
