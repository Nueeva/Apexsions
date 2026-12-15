package com.apexsions.shop.util;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class InventoryUtil {

    private InventoryUtil() {}

    /**
     * Returns true only for plain vanilla items (no custom name, lore, enchants,
     * CustomModelData, or PersistentDataContainer tags) so /sell and contracts
     * never accidentally destroy crate keys, custom enchanted gear, or custom fish.
     */
    public static boolean isVanillaSellable(ItemStack is) {
        if (is == null || is.getType().isAir()) return false;
        if (!is.hasItemMeta()) return true;
        ItemMeta meta = is.getItemMeta();
        if (meta == null) return true;
        if (meta.hasDisplayName() || meta.hasLore() || meta.hasEnchants() || meta.hasCustomModelData()) {
            return false;
        }
        return meta.getPersistentDataContainer().isEmpty();
    }

    public static int countItems(Player player, Material material) {
        if (player == null || material == null) return 0;
        int count = 0;
        for (ItemStack is : player.getInventory().getStorageContents()) {
            if (is != null && is.getType() == material && isVanillaSellable(is)) {
                count += is.getAmount();
            }
        }
        return count;
    }

    public static int getFreeSpace(Player player, Material material) {
        if (player == null || material == null) return 0;
        ItemStack probe = new ItemStack(material, 1);
        int maxStack = Math.max(1, probe.getMaxStackSize());
        int free = 0;
        for (ItemStack is : player.getInventory().getStorageContents()) {
            if (is == null || is.getType() == Material.AIR) {
                free += maxStack;
            } else if (is.isSimilar(probe)) {
                free += Math.max(0, maxStack - is.getAmount());
            }
        }
        return free;
    }

    public static void giveItems(Player player, Material material, int totalQuantity) {
        if (player == null || material == null || totalQuantity <= 0) return;
        int maxStack = Math.max(1, material.getMaxStackSize());
        int remaining = totalQuantity;
        while (remaining > 0) {
            int chunk = Math.min(remaining, maxStack);
            var overflow = player.getInventory().addItem(new ItemStack(material, chunk));
            for (ItemStack drop : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
            remaining -= chunk;
        }
    }

    public static boolean hasEnoughSpace(Player player, ItemStack item) {
        if (player == null || item == null) return false;
        int free = 0;
        for (ItemStack is : player.getInventory().getStorageContents()) {
            if (is == null || is.getType() == Material.AIR) {
                free += item.getMaxStackSize();
            } else if (is.isSimilar(item)) {
                free += Math.max(0, item.getMaxStackSize() - is.getAmount());
            }
        }
        return free >= item.getAmount();
    }

    public static void removeItems(Player player, Material material, int amount) {
        if (player == null || material == null || amount <= 0) return;
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack is = contents[i];
            if (is != null && is.getType() == material && isVanillaSellable(is)) {
                if (is.getAmount() <= remaining) {
                    remaining -= is.getAmount();
                    contents[i] = null;
                } else {
                    is.setAmount(is.getAmount() - remaining);
                    remaining = 0;
                    break;
                }
            }
        }
        player.getInventory().setStorageContents(contents);
    }
}
