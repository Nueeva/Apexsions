package com.apexsions.core.ui;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/**
 * V5.6 Ornate Nine-Slice Item Tooltip Style Manager (`minecraft:tooltip_style`).
 *
 * Applies one of 6 custom pixel-art rarity borders (`legendary`, `mythic`, `secret`,
 * `boss`, `arcane`, `royal`) via Paper 1.21.4+ DataComponentTypes.TOOLTIP_STYLE.
 *
 * Critical V5.5 safeguard: ALWAYS skips transparent GUI fillers (`HIDE_TOOLTIP` or
 * `PAPER` CMD 9901) so none of the 8 Painted Menus ever display a stray frame!
 */
public class TooltipStyleManager implements Listener {

    public enum TooltipTier {
        LEGENDARY("legendary"),
        MYTHIC("mythic"),
        SECRET("secret"),
        BOSS("boss"),
        ARCANE("arcane"),
        ROYAL("royal");

        private final String key;
        private final Key namespacedKey;

        TooltipTier(String key) {
            this.key = key;
            this.namespacedKey = Key.key("apexsions", key);
        }

        public @NotNull String key() {
            return key;
        }

        public @NotNull Key adventureKey() {
            return namespacedKey;
        }

        public static @Nullable TooltipTier parse(@Nullable String raw) {
            if (raw == null || raw.isBlank()) return null;
            return switch (raw.toLowerCase(Locale.ROOT).trim()) {
                case "legendary", "leg", "gold", "emas" -> LEGENDARY;
                case "mythic", "myth", "unique", "ungu" -> MYTHIC;
                case "secret", "rahasia", "abyss", "abyssal" -> SECRET;
                case "boss", "apex", "apex_boss", "merah" -> BOSS;
                case "arcane", "enchant", "sihir", "biru" -> ARCANE;
                case "royal", "kit", "kingdom", "kerajaan" -> ROYAL;
                default -> null;
            };
        }
    }

    private static final int MAX_LAZY_SCAN_SLOTS = 54;
    private static final Set<String> BOSS_NAMES = Set.of(
            "crownsplitter", "oathbreaker", "valerius", "storm core", "stormcore", "world boss"
    );

    /**
     * Checks whether an item is protected from tooltip styling (air, null, hidden tooltip,
     * or V5.5 transparent painted-menu filler PAPER CMD 9901).
     */
    /** Registry-free air check safe for both live Paper 26.3 and headless JUnit unit tests. */
    public static boolean isAirMaterial(@Nullable Material material) {
        return material == null
                || material == Material.AIR
                || material == Material.CAVE_AIR
                || material == Material.VOID_AIR;
    }

    public static boolean isProtectedFiller(@Nullable ItemStack item) {
        if (item == null || isAirMaterial(item.getType())) {
            return true;
        }
        try {
            if (item.hasData(DataComponentTypes.HIDE_TOOLTIP)) {
                return true;
            }
        } catch (Throwable ignored) {}
        if (!item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        try {
            if (meta.isHideTooltip()) {
                return true;
            }
        } catch (Throwable ignored) {}
        if (item.getType() == Material.PAPER) {
            try {
                if (meta.hasCustomModelData() && meta.getCustomModelData() == UiHudGlyphs.INVISIBLE_FILLER_CMD) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    public static boolean apply(@Nullable ItemStack item, @Nullable TooltipTier tier) {
        if (tier == null || isProtectedFiller(item)) {
            return false;
        }
        try {
            item.setData(DataComponentTypes.TOOLTIP_STYLE, tier.adventureKey());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean applyByKey(@Nullable ItemStack item, @Nullable String tierKey) {
        TooltipTier tier = TooltipTier.parse(tierKey);
        return tier != null && apply(item, tier);
    }

    public static boolean clear(@Nullable ItemStack item) {
        if (item == null || isAirMaterial(item.getType())) {
            return false;
        }
        try {
            item.unsetData(DataComponentTypes.TOOLTIP_STYLE);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasStyle(@Nullable ItemStack item) {
        if (item == null || isAirMaterial(item.getType())) {
            return false;
        }
        try {
            return item.hasData(DataComponentTypes.TOOLTIP_STYLE);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Infers the appropriate V5.6 TooltipTier for existing Apexsions, MMOItems, Fishing,
     * CustomEnchants, or Boss Drop items so players' existing inventories upgrade retroactively.
     */
    public static @Nullable TooltipTier inferTier(@Nullable ItemStack item) {
        if (isProtectedFiller(item) || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }

        // 1. Inspect CustomModelData bands
        try {
            if (meta.hasCustomModelData()) {
                int cmd = meta.getCustomModelData();
                // Apexsions 3D Weapons (5001..5086)
                if (cmd >= 5001 && cmd <= 5086) {
                    if (cmd >= 5085) {
                        return TooltipTier.BOSS;
                    }
                    if (cmd >= 5060 || cmd == 5011 || cmd == 5012 || cmd == 5020 || cmd == 5021) {
                        return TooltipTier.MYTHIC;
                    }
                    if (cmd >= 5040) {
                        return TooltipTier.BOSS;
                    }
                    return TooltipTier.LEGENDARY;
                }
                // Official 3D Fishing Rods (1001..1015)
                if (item.getType() == Material.FISHING_ROD && cmd >= 1001 && cmd <= 1015) {
                    if (cmd >= 1014) return TooltipTier.SECRET;
                    if (cmd >= 1010) return TooltipTier.MYTHIC;
                    if (cmd >= 1005) return TooltipTier.LEGENDARY;
                    return TooltipTier.ARCANE;
                }
                // Bait & Chum items (2001..2007)
                if (cmd >= 2001 && cmd <= 2007) {
                    return TooltipTier.ARCANE;
                }
                // Cosmetic 3D Bobbers (2101..2110)
                if (cmd >= 2101 && cmd <= 2110) {
                    return cmd >= 2108 ? TooltipTier.SECRET : TooltipTier.MYTHIC;
                }
                // Fishfinder Radar & Fish Trap (2201..2202)
                if (cmd == 2201 || cmd == 2202) {
                    return TooltipTier.ROYAL;
                }
                // Paper Cosmetics (wings, heads, armor icons 7001..7199)
                if (item.getType() == Material.PAPER && cmd >= 7001 && cmd <= 7199) {
                    return TooltipTier.MYTHIC;
                }
                // 3D Crate Keys (8001..8013)
                if (cmd >= 8001 && cmd <= 8013) {
                    if (cmd >= 8012 || (cmd >= 8003 && cmd <= 8004)) {
                        return TooltipTier.MYTHIC;
                    }
                    return TooltipTier.LEGENDARY;
                }
            }
        } catch (Throwable ignored) {}

        // 2. Inspect PersistentDataContainer tags across all 9 plugins + MMOItems
        try {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            for (NamespacedKey key : pdc.getKeys()) {
                String k = key.getKey().toLowerCase(Locale.ROOT);
                String ns = key.getNamespace().toLowerCase(Locale.ROOT);

                if (k.equals("guide_compass")) {
                    return TooltipTier.ROYAL;
                }
                if (k.equals("fishing_gear_id")) {
                    return TooltipTier.ARCANE;
                }
                if (k.equals("rod_id") || k.equals("rod_control")) {
                    return TooltipTier.ARCANE;
                }
                if (k.contains("fish_rarity") || (ns.contains("fishing") && k.contains("rarity"))) {
                    String val = readStringSafe(pdc, key);
                    if (val != null) {
                        String u = val.toUpperCase(Locale.ROOT);
                        if (u.contains("SECRET")) return TooltipTier.SECRET;
                        if (u.contains("MYTHIC")) return TooltipTier.MYTHIC;
                        if (u.contains("LEGENDARY")) return TooltipTier.LEGENDARY;
                        if (u.contains("EPIC")) return TooltipTier.ARCANE;
                    }
                }
                if (k.equals("fish_id")) {
                    return TooltipTier.ROYAL;
                }
                if (k.contains("rod_tier") || k.contains("autofish")) {
                    Integer tier = pdc.has(key, PersistentDataType.INTEGER)
                            ? pdc.get(key, PersistentDataType.INTEGER) : null;
                    if (tier != null) {
                        if (tier >= 5) return TooltipTier.MYTHIC;
                        if (tier >= 3) return TooltipTier.LEGENDARY;
                        return TooltipTier.ARCANE;
                    }
                }
                if (k.contains("bobber_id") || k.contains("bobber")) {
                    String val = readStringSafe(pdc, key);
                    if (val != null && (val.contains("black") || val.contains("abyss"))) {
                        return TooltipTier.SECRET;
                    }
                    return TooltipTier.MYTHIC;
                }
                if (k.contains("augment") || k.contains("bait_id")) {
                    return TooltipTier.ARCANE;
                }
                if (k.contains("custom_enchant") || ns.contains("customenchants")) {
                    return TooltipTier.ARCANE;
                }
                if (k.equals("mmoitems_tier")) {
                    String val = readStringSafe(pdc, key);
                    if (val != null) {
                        String u = val.toUpperCase(Locale.ROOT);
                        if (u.contains("MYTHIC") || u.contains("UNIQUE")) return TooltipTier.MYTHIC;
                        if (u.contains("LEGENDARY")) return TooltipTier.LEGENDARY;
                        if (u.contains("BOSS") || u.contains("APEX")) return TooltipTier.BOSS;
                        if (u.contains("EPIC") || u.contains("RARE")) return TooltipTier.ARCANE;
                    }
                }
                if (k.equals("apexsions_kit") || k.contains("kit_id")) {
                    return TooltipTier.ROYAL;
                }
                if (k.contains("crate_key") || k.contains("crates")) {
                    return TooltipTier.LEGENDARY;
                }
            }
        } catch (Throwable ignored) {}

        // 3. Name-based fallback for boss relics and enchanted books
        try {
            if (item.getType() == Material.ENCHANTED_BOOK && meta.hasDisplayName()) {
                return TooltipTier.ARCANE;
            }
            String plain = meta.hasDisplayName()
                    ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                            .serialize(meta.displayName()).toLowerCase(Locale.ROOT)
                    : "";
            if (!plain.isEmpty()) {
                for (String bossName : BOSS_NAMES) {
                    if (plain.contains(bossName)) {
                        return TooltipTier.BOSS;
                    }
                }
            }
        } catch (Throwable ignored) {}

        return null;
    }

    private static @Nullable String readStringSafe(PersistentDataContainer pdc, NamespacedKey key) {
        try {
            if (pdc.has(key, PersistentDataType.STRING)) {
                return pdc.get(key, PersistentDataType.STRING);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public void lazyStamp(@Nullable ItemStack item) {
        if (item == null || isAirMaterial(item.getType()) || hasStyle(item) || isProtectedFiller(item)) {
            return;
        }
        TooltipTier tier = inferTier(item);
        if (tier != null) {
            apply(item, tier);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player) {
            lazyStamp(event.getItem().getItemStack());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        ItemStack next = event.getPlayer().getInventory().getItem(event.getNewSlot());
        lazyStamp(next);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        Inventory top = event.getView().getTopInventory();
        int topCap = Math.min(top.getSize(), MAX_LAZY_SCAN_SLOTS);
        for (int i = 0; i < topCap; i++) {
            lazyStamp(top.getItem(i));
        }
        Inventory playerInv = event.getPlayer().getInventory();
        for (int i = 0; i < Math.min(playerInv.getSize(), 41); i++) {
            lazyStamp(playerInv.getItem(i));
        }
    }
}
