package com.apexsions.customenchants.listener;

import com.apexsions.customenchants.ApexsionsCustomEnchantsPlugin;
import com.apexsions.customenchants.enchant.CustomEnchant;
import com.apexsions.customenchants.gui.*;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Event listener managing drag-and-drop interactions for Enchant Books, Magic Dust, and Scrolls,
 * including bidirectional clicks, inventory update synchronization, and enchant limits.
 */
public class CustomItemApplyListener implements Listener {

    private final ApexsionsCustomEnchantsPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public CustomItemApplyListener(ApexsionsCustomEnchantsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Do not process in plugin browsing/shop GUIs
        if (event.getInventory().getHolder() instanceof EnchanterGUI ||
                event.getInventory().getHolder() instanceof SpecificBookShopGUI ||
                event.getInventory().getHolder() instanceof ShopCategorySelectGUI ||
                event.getInventory().getHolder() instanceof AdminPresetsGUI ||
                event.getInventory().getHolder() instanceof AdminTierPricingGUI ||
                event.getInventory().getHolder() instanceof AceAdminHubGUI ||
                event.getInventory().getHolder() instanceof AceEnchantsCatalogGUI ||
                event.getInventory().getHolder() instanceof AceBookLevelsSubGUI ||
                event.getInventory().getHolder() instanceof TinkererComingSoonGUI) {
            return;
        }

        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();

        if (cursor == null || cursor.getType().isAir() || current == null || current.getType().isAir()) {
            return;
        }

        // 1. Magic Dust onto Enchantment Book (Bidirectional)
        boolean cursorIsDust = plugin.getMagicDustManager().isMagicDust(cursor);
        boolean currentIsDust = plugin.getMagicDustManager().isMagicDust(current);
        boolean cursorIsBook = plugin.getEnchantBookManager().isEnchantBook(cursor);
        boolean currentIsBook = plugin.getEnchantBookManager().isEnchantBook(current);

        if ((cursorIsDust && currentIsBook) || (cursorIsBook && currentIsDust)) {
            event.setCancelled(true);
            ItemStack dustItem = cursorIsDust ? cursor : current;
            ItemStack bookItem = cursorIsDust ? current : cursor;

            int rate = plugin.getMagicDustManager().getMagicDustRate(dustItem);
            int curSuccess = plugin.getEnchantBookManager().getBookSuccess(bookItem);
            if (curSuccess >= 100) {
                player.sendMessage(mm.deserialize("<red>Buku ini sudah mencapai batas maksimal 100% Success Rate!</red>"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            ItemStack updatedBook = plugin.getEnchantBookManager().updateBookSuccess(bookItem, rate);
            if (cursorIsDust) {
                event.setCurrentItem(updatedBook);
                decrementCursor(cursor, event::setCursor);
            } else {
                event.getView().setCursor(updatedBook);
                decrementSlot(event, current);
            }

            player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.5f);
            player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <green>Magic Dust meningkatkan peluang sukses buku sebesar <#f5c542>+" + rate + "%</#f5c542>.</green>"));
            player.updateInventory();
            return;
        }

        // 2. White Scroll onto Equipment (Bidirectional)
        boolean cursorIsWhite = plugin.getScrollManager().isWhiteScroll(cursor);
        boolean currentIsWhite = plugin.getScrollManager().isWhiteScroll(current);
        boolean cursorIsEquip = isEquipment(cursor);
        boolean currentIsEquip = isEquipment(current);

        if ((cursorIsWhite && currentIsEquip) || (cursorIsEquip && currentIsWhite)) {
            event.setCancelled(true);
            ItemStack scrollItem = cursorIsWhite ? cursor : current;
            ItemStack equipItem = cursorIsWhite ? current : cursor;

            if (plugin.getScrollManager().isProtectedByWhiteScroll(equipItem)) {
                player.sendMessage(mm.deserialize("<red>Item ini sudah dilindungi oleh White Scroll!</red>"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            ItemStack protectedItem = plugin.getScrollManager().applyWhiteScrollProtection(equipItem);
            if (cursorIsWhite) {
                event.setCurrentItem(protectedItem);
                decrementCursor(cursor, event::setCursor);
            } else {
                event.getView().setCursor(protectedItem);
                decrementSlot(event, current);
            }

            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 1.0f, 1.2f);
            player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <aqua>White Scroll diterapkan. Item terlindungi dari 1x risiko kehancuran sihir.</aqua>"));
            player.updateInventory();
            return;
        }

        // 3. Black Scroll onto Enchanted Equipment (Bidirectional)
        boolean cursorIsBlack = plugin.getScrollManager().isBlackScroll(cursor);
        boolean currentIsBlack = plugin.getScrollManager().isBlackScroll(current);

        if ((cursorIsBlack && currentIsEquip) || (cursorIsEquip && currentIsBlack)) {
            ItemStack equipItem = cursorIsBlack ? current : cursor;
            Map<CustomEnchant, Integer> enchants = plugin.getEnchantmentRegistry().getEnchantsOnItem(equipItem);
            if (!enchants.isEmpty()) {
                event.setCancelled(true);
                // Pick the first custom enchant
                Map.Entry<CustomEnchant, Integer> entry = enchants.entrySet().iterator().next();
                CustomEnchant ench = entry.getKey();
                int lvl = entry.getValue();

                // Remove from item
                ItemStack stripped = plugin.getEnchantmentRegistry().removeEnchant(equipItem, ench);
                if (cursorIsBlack) {
                    event.setCurrentItem(stripped);
                    decrementCursor(cursor, event::setCursor);
                } else {
                    event.getView().setCursor(stripped);
                    decrementSlot(event, current);
                }

                // Give 100% success book
                ItemStack book = plugin.getEnchantBookManager().createBook(ench, lvl, 100, 0);
                HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(book);
                if (!overflow.isEmpty()) {
                    for (ItemStack drop : overflow.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), drop);
                    }
                }

                player.playSound(player.getLocation(), Sound.ENTITY_ENDER_EYE_DEATH, 1.0f, 1.0f);
                player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <gray>Black Scroll mengekstrak sihir <#f5c542>" + ench.getDisplayName() + "</#f5c542> menjadi buku 100% sukses.</gray>"));
                player.updateInventory();
                return;
            }
        }

        // 4. Enchantment Book onto Equipment (Bidirectional)
        if ((cursorIsBook && currentIsEquip) || (cursorIsEquip && currentIsBook)) {
            ItemStack bookItem = cursorIsBook ? cursor : current;
            ItemStack equipItem = cursorIsBook ? current : cursor;

            CustomEnchant enchant = plugin.getEnchantBookManager().getBookEnchant(bookItem);
            if (enchant == null) return;

            if (!enchant.canApplyTo(equipItem)) {
                return; // Not compatible, let vanilla behavior
            }

            event.setCancelled(true);

            // Check custom enchant limits
            if (!plugin.getEnchantLimitManager().canApplyEnchant(player, equipItem, enchant)) {
                int limit = plugin.getEnchantLimitManager().getPlayerEnchantLimit(player);
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <red>Batas maksimal tercapai. Item ini sudah mencapai batas <#f5c542>" + limit + " custom enchant</#f5c542>.</red>"));
                return;
            }

            int bookLevel = plugin.getEnchantBookManager().getBookLevel(bookItem);
            int currentLevel = plugin.getEnchantmentRegistry().getEnchantLevel(equipItem, enchant);

            int targetLevel = bookLevel;
            if (currentLevel > 0) {
                if (currentLevel == bookLevel) {
                    if (currentLevel >= enchant.getMaxLevel()) {
                        player.sendMessage(mm.deserialize("<red>Sihir " + enchant.getDisplayName() + " pada item ini sudah mencapai level maksimal!</red>"));
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                        return;
                    }
                    targetLevel = Math.min(enchant.getMaxLevel(), currentLevel + 1);
                } else if (bookLevel < currentLevel) {
                    player.sendMessage(mm.deserialize("<red>Item ini sudah memiliki sihir " + enchant.getDisplayName() + " level lebih tinggi!</red>"));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
            }

            int successRate = plugin.getEnchantBookManager().getBookSuccess(bookItem);
            int destroyRate = plugin.getEnchantBookManager().getBookDestroy(bookItem);

            // Roll Success
            int roll = ThreadLocalRandom.current().nextInt(1, 101);
            if (roll <= successRate) {
                // SUCCESS!
                ItemStack enchantedItem = plugin.getEnchantmentRegistry().applyEnchant(equipItem, enchant, targetLevel);
                if (cursorIsBook) {
                    event.setCurrentItem(enchantedItem);
                    decrementCursor(cursor, event::setCursor);
                } else {
                    event.getView().setCursor(enchantedItem);
                    decrementSlot(event, current);
                }

                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
                player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <green>Sihir <#f5c542>" + enchant.getDisplayName() + " " + CustomEnchant.toRoman(targetLevel) + "</#f5c542> berhasil dipasang ke item.</green>"));
                awardCoreXp(player, enchant, targetLevel);
            } else {
                // FAILED!
                if (cursorIsBook) {
                    decrementCursor(cursor, event::setCursor);
                } else {
                    decrementSlot(event, current);
                }

                // Roll Destroy
                int destroyRoll = ThreadLocalRandom.current().nextInt(1, 101);
                if (destroyRoll <= destroyRate) {
                    // Check White Scroll Protection
                    if (plugin.getScrollManager().isProtectedByWhiteScroll(equipItem)) {
                        ItemStack savedItem = plugin.getScrollManager().removeWhiteScrollProtection(equipItem);
                        if (cursorIsBook) {
                            event.setCurrentItem(savedItem);
                        } else {
                            event.getView().setCursor(savedItem);
                        }

                        player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 1.0f);
                        player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <aqua>White Scroll aktif. Itemmu selamat dari kehancuran, namun scroll telah terpakai.</aqua>"));
                    } else {
                        // Destroyed
                        if (cursorIsBook) {
                            event.setCurrentItem(new ItemStack(Material.AIR));
                        } else {
                            event.getView().setCursor(new ItemStack(Material.AIR));
                        }
                        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 0.8f);
                        player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <red>Penempaan gagal dan item hancur oleh energi sihir.</red>"));
                    }
                } else {
                    player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BREAK, 1.0f, 1.0f);
                    player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <red>Penempaan sihir gagal, tetapi itemmu tetap selamat.</red>"));
                }
            }
            player.updateInventory();
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() == null) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getHand());
        if (item == null || item.getType().isAir()) return;

        if (plugin.getMagicDustManager().isMysteryDust(item)) {
            event.setCancelled(true);
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                player.getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
            }

            ItemStack uncovered = plugin.getMagicDustManager().uncoverMysteryDust();
            HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(uncovered);
            if (!overflow.isEmpty()) {
                for (ItemStack drop : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
            }
            player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
            player.sendMessage(mm.deserialize("<#f5c542>Enchants</#f5c542> <dark_gray>·</dark_gray> <green>Kamu membuka Mystery Dust dan menemukan item sihir.</green>"));
            player.updateInventory();
        }
    }

    private void decrementCursor(ItemStack item, java.util.function.Consumer<ItemStack> setCursor) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
            setCursor.accept(item);
        } else {
            setCursor.accept(new ItemStack(Material.AIR));
        }
    }

    private void decrementSlot(InventoryClickEvent event, ItemStack item) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
            event.setCurrentItem(item);
        } else {
            event.setCurrentItem(new ItemStack(Material.AIR));
        }
    }

    public static boolean isEquipment(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        String name = item.getType().name();
        return name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_PICKAXE") ||
                name.endsWith("_SHOVEL") || name.endsWith("_HOE") || name.endsWith("_HELMET") ||
                name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS") ||
                item.getType() == Material.BOW || item.getType() == Material.CROSSBOW || item.getType() == Material.TRIDENT ||
                item.getType() == Material.MACE || item.getType() == Material.FISHING_ROD || item.getType() == Material.SHEARS ||
                item.getType() == Material.SHIELD || item.getType() == Material.ELYTRA || item.getType() == Material.TURTLE_HELMET;
    }

    private void awardCoreXp(Player player, CustomEnchant enchant, int level) {
        if (player == null || enchant == null) return;
        try {
            com.apexsions.core.api.ApexsionsCoreAPI api = com.apexsions.core.api.ApexsionsCoreProvider.get();
            if (api != null) {
                String group = enchant.getGroup().getId().toUpperCase();
                long baseTierXp = switch (group) {
                    case "SIMPLE" -> 35L;
                    case "UNIQUE" -> 75L;
                    case "ELITE" -> 150L;
                    case "ULTIMATE" -> 300L;
                    case "LEGENDARY" -> 600L;
                    case "FABLED" -> 1200L;
                    case "HEROIC" -> 2500L;
                    default -> 35L;
                };
                long totalXp = baseTierXp * Math.max(1, level);
                api.addXp(player.getUniqueId(), totalXp, com.apexsions.core.level.xp.XpSource.ENCHANTING);
            }
        } catch (Throwable ignored) {}
    }
}
