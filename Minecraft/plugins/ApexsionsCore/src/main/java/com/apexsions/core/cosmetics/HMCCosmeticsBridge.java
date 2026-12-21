package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;

/**
 * Reflection bridge to HibiscusMC/HMCCosmetics (2.9.x Remapped) with zero compile-time coupling.
 *
 * When HMCCosmetics is installed and enabled on Paper 26.3, it owns all 3D visual rendering for:
 *  - Wings/Backpacks (slot BACKPACK -> exact native ArmorStand passenger + smooth body yaw)
 *  - Crowns/Hats/Masks (slot HELMET -> exact player HEAD equipment packet, zero lag)
 *  - Native 1.21.4+ Armor Skins (CHESTPLATE/LEGGINGS/BOOTS + HELMET when no 3D head cosmetic is worn)
 *
 * ApexsionsCore retains ownership of:
 *  - /cosmetics GUI & unlocks
 *  - Wing Dash abilities, Armor Set Passives, Auras, Trails, and Kill FX
 *  - Bedrock zero-paper packet filtering (via PacketEventsPassengerBridge)
 *  - Automatic Opsi 3 fallback (CosmeticDisplayManager) whenever HMCCosmetics is absent.
 */
public class HMCCosmeticsBridge {

    private final ApexsionsCorePlugin plugin;
    private volatile boolean active = false;

    private Method apiGetUser;
    private Method apiGetCosmetic;
    private Method apiEquipCosmetic;
    private Method apiUnequipCosmetic;
    private Method apiOpenMenu;
    private Class<?> cosmeticSlotClass;
    private Object slotBackpack;
    private Object slotHelmet;
    private Object slotChestplate;
    private Object slotLeggings;
    private Object slotBoots;
    private Method userUpdateCosmetic;
    private Method userHasCosmeticInSlot;

    public HMCCosmeticsBridge(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        initReflection();
    }

    private void initReflection() {
        try {
            if (Bukkit.getServer() == null || !Bukkit.getPluginManager().isPluginEnabled("HMCCosmetics")) {
                this.active = false;
                return;
            }
            Class<?> apiClass = Class.forName("com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI");
            Class<?> userClass = Class.forName("com.hibiscusmc.hmccosmetics.user.CosmeticUser");
            Class<?> cosmeticClass = Class.forName("com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic");
            this.cosmeticSlotClass = Class.forName("com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot");

            this.apiGetUser = apiClass.getMethod("getUser", UUID.class);
            this.apiGetCosmetic = apiClass.getMethod("getCosmetic", String.class);

            // Resolve equip/unequip methods safely across 2.8/2.9 API signatures
            try {
                this.apiEquipCosmetic = apiClass.getMethod("equipCosmetic", userClass, cosmeticClass);
            } catch (NoSuchMethodException ignored) {
                try {
                    this.apiEquipCosmetic = userClass.getMethod("addCosmetic", cosmeticClass);
                } catch (NoSuchMethodException ignored2) {
                    this.apiEquipCosmetic = userClass.getMethod("addPlayerCosmetic", cosmeticClass);
                }
            }
            try {
                this.apiUnequipCosmetic = apiClass.getMethod("unequipCosmetic", userClass, cosmeticSlotClass);
            } catch (NoSuchMethodException ignored) {
                this.apiUnequipCosmetic = userClass.getMethod("removeCosmeticSlot", cosmeticSlotClass);
            }
            try {
                this.apiOpenMenu = apiClass.getMethod("openMenu", Player.class);
            } catch (NoSuchMethodException ignored) {
                this.apiOpenMenu = null;
            }
            try {
                this.userUpdateCosmetic = userClass.getMethod("updateCosmetic");
            } catch (NoSuchMethodException ignored) {
                this.userUpdateCosmetic = null;
            }
            try {
                this.userHasCosmeticInSlot = userClass.getMethod("hasCosmeticInSlot", cosmeticSlotClass);
            } catch (NoSuchMethodException ignored) {
                this.userHasCosmeticInSlot = null;
            }

            this.slotBackpack = resolveSlot(cosmeticSlotClass, "BACKPACK");
            this.slotHelmet = resolveSlot(cosmeticSlotClass, "HELMET");
            this.slotChestplate = resolveSlot(cosmeticSlotClass, "CHESTPLATE");
            this.slotLeggings = resolveSlot(cosmeticSlotClass, "LEGGINGS");
            this.slotBoots = resolveSlot(cosmeticSlotClass, "BOOTS");

            this.active = (slotBackpack != null && slotHelmet != null && slotChestplate != null
                    && slotLeggings != null && slotBoots != null
                    && apiEquipCosmetic != null && apiUnequipCosmetic != null);
            if (this.active) {
                plugin.getLogger().info("[Cosmetics] HMCCosmetics 2.9.x native bridge ACTIVE (Wings/Heads/Armor Skins delegated).");
            } else {
                plugin.getLogger().warning("[Cosmetics] HMCCosmetics detected but API slots/methods incomplete; falling back to CosmeticDisplayManager.");
            }
        } catch (Throwable t) {
            this.active = false;
            plugin.getLogger().warning("[Cosmetics] HMCCosmetics bridge inactive (" + t.getMessage() + "), using CosmeticDisplayManager fallback.");
        }
    }

    static Object resolveSlot(Class<?> slotClass, String name) {
        if (slotClass == null || name == null) return null;
        try {
            Object fieldVal = slotClass.getField(name.toUpperCase(Locale.ROOT)).get(null);
            if (fieldVal != null) return fieldVal;
        } catch (ReflectiveOperationException ignored) {}
        try {
            Object val = slotClass.getMethod("valueOf", String.class).invoke(null, name.toUpperCase(Locale.ROOT));
            if (val != null) return val;
        } catch (ReflectiveOperationException ignored) {}
        Object[] constants = slotClass.getEnumConstants();
        if (constants != null) {
            for (Object c : constants) {
                if (c instanceof Enum<?> e && e.name().equalsIgnoreCase(name)) {
                    return c;
                }
            }
        }
        return null;
    }

    public boolean isActive() {
        return active;
    }

    // --- Pure Testable ID Mapping Helpers ---

    public static String toHmcWingId(String coreId) {
        return coreId == null ? null : coreId.trim().toLowerCase(Locale.ROOT);
    }

    public static String toHmcHeadId(String coreId) {
        return coreId == null ? null : coreId.trim().toLowerCase(Locale.ROOT);
    }

    public static String toHmcArmorPieceId(String armorSkinAssetId, EquipmentSlot slot) {
        if (armorSkinAssetId == null || armorSkinAssetId.isBlank() || slot == null) return null;
        String suffix = switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            case FEET -> "boots";
            default -> null;
        };
        if (suffix == null) return null;
        return "armor_" + armorSkinAssetId.trim().toLowerCase(Locale.ROOT) + "_" + suffix;
    }

    public void syncSlot(Player player, CosmeticType type, CosmeticsManager cm) {
        if (!active || player == null || !player.isOnline() || cm == null) return;
        if (ResourcePackTracker.isBedrockPlayer(player.getUniqueId())) return;
        try {
            Object user = apiGetUser.invoke(null, player.getUniqueId());
            if (user == null) return;
            UUID uuid = player.getUniqueId();

            switch (type) {
                case WINGS -> {
                    CosmeticItem wing = cm.getActiveCosmeticItem(uuid, CosmeticType.WINGS);
                    if (wing != null) {
                        equipById(user, toHmcWingId(wing.getId()));
                    } else {
                        unequipSlot(user, slotBackpack);
                    }
                }
                case HEAD -> {
                    CosmeticItem head = cm.getActiveCosmeticItem(uuid, CosmeticType.HEAD);
                    if (head != null) {
                        equipById(user, toHmcHeadId(head.getId()));
                    } else {
                        CosmeticItem skin = cm.getActiveCosmeticItem(uuid, CosmeticType.ARMOR_SKIN);
                        if (skin != null && skin.getEquipmentAssetId() != null) {
                            equipById(user, toHmcArmorPieceId(skin.getEquipmentAssetId(), EquipmentSlot.HEAD));
                        } else {
                            unequipSlot(user, slotHelmet);
                        }
                    }
                }
                case ARMOR_SKIN -> {
                    CosmeticItem skin = cm.getActiveCosmeticItem(uuid, CosmeticType.ARMOR_SKIN);
                    CosmeticItem head = cm.getActiveCosmeticItem(uuid, CosmeticType.HEAD);
                    if (skin != null && skin.getEquipmentAssetId() != null) {
                        String aid = skin.getEquipmentAssetId();
                        equipById(user, toHmcArmorPieceId(aid, EquipmentSlot.CHEST));
                        equipById(user, toHmcArmorPieceId(aid, EquipmentSlot.LEGS));
                        equipById(user, toHmcArmorPieceId(aid, EquipmentSlot.FEET));
                        if (head == null) {
                            equipById(user, toHmcArmorPieceId(aid, EquipmentSlot.HEAD));
                        }
                    } else {
                        unequipSlot(user, slotChestplate);
                        unequipSlot(user, slotLeggings);
                        unequipSlot(user, slotBoots);
                        if (head == null) {
                            unequipSlot(user, slotHelmet);
                        }
                    }
                }
                default -> {}
            }
            if (userUpdateCosmetic != null) {
                userUpdateCosmetic.invoke(user);
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("[Cosmetics] HMCCosmetics syncSlot error for " + player.getName() + ": " + t.getMessage());
        }
    }

    public void syncPlayerFromCore(Player player, CosmeticsManager cm) {
        if (!active || player == null || !player.isOnline() || cm == null) return;
        if (ResourcePackTracker.isBedrockPlayer(player.getUniqueId())) return;
        syncSlot(player, CosmeticType.WINGS, cm);
        syncSlot(player, CosmeticType.ARMOR_SKIN, cm);
        syncSlot(player, CosmeticType.HEAD, cm);
    }

    public void clearAll(Player player) {
        if (!active || player == null || !player.isOnline()) return;
        try {
            Object user = apiGetUser.invoke(null, player.getUniqueId());
            if (user == null) return;
            unequipSlot(user, slotBackpack);
            unequipSlot(user, slotHelmet);
            unequipSlot(user, slotChestplate);
            unequipSlot(user, slotLeggings);
            unequipSlot(user, slotBoots);
            if (userUpdateCosmetic != null) {
                userUpdateCosmetic.invoke(user);
            }
        } catch (Throwable ignored) {}
    }

    public boolean openWardrobe(Player player) {
        if (!active || player == null || !player.isOnline()) return false;
        player.closeInventory();
        return Bukkit.dispatchCommand(player, "hmccosmetics wardrobe")
                || (tryOpenMenu(player));
    }

    private boolean tryOpenMenu(Player player) {
        if (apiOpenMenu == null) return false;
        try {
            apiOpenMenu.invoke(null, player);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void equipById(Object user, String hmcId) throws ReflectiveOperationException {
        if (hmcId == null || hmcId.isBlank()) return;
        Object cosmetic = apiGetCosmetic.invoke(null, hmcId);
        if (cosmetic == null) return;
        if (apiEquipCosmetic.getParameterCount() == 2) {
            apiEquipCosmetic.invoke(null, user, cosmetic);
        } else {
            apiEquipCosmetic.invoke(user, cosmetic);
        }
    }

    private void unequipSlot(Object user, Object slotEnum) throws ReflectiveOperationException {
        if (slotEnum == null) return;
        if (apiUnequipCosmetic.getParameterCount() == 2) {
            apiUnequipCosmetic.invoke(null, user, slotEnum);
        } else {
            apiUnequipCosmetic.invoke(user, slotEnum);
        }
    }
}
