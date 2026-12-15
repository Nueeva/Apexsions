package com.apexsions.core.vfx;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Registry of all verified Apexsions V5 Pixel-Art VFX models compiled into Apexsions-RP
 * (minecraft:amethyst_shard CustomModelData 6001..6036).
 */
public enum VfxModel {
    // 6-Segment 3D Curved Hard-Edged Pixel Slashes (128x128)
    SLASH_FIRE(6001),
    SLASH_STORM(6002),
    SLASH_VERDANT(6003),
    SLASH_VOID(6004),

    // Pixel Ground Fissure Hexadecagon Seals
    FISSURE_FIRE(6005),
    FISSURE_STORM(6006),
    FISSURE_VERDANT(6007),
    FISSURE_VOID(6008),

    // LittleRoom-Inspired 3D Rising Shattered Rock/Magma/Crystal Clusters
    SHATTER_FIRE(6009),
    SHATTER_STORM(6010),
    SHATTER_VERDANT(6011),
    SHATTER_VOID(6012),

    // 24 Compiled effects1.zip 20FPS Frame-by-Frame .mcmeta Pixel Animations
    IMPACT_CROSS_ORANGE(6013),
    IMPACT_CROSS_BLUE(6014),
    IMPACT_CROSS_GREEN(6015),
    IMPACT_CROSS_VIOLET(6016),
    IMPACT_SLASH_ORANGE(6017),
    IMPACT_CLEAVE_YELLOW(6018),
    IMPACT_CLEAVE_BLUE(6019),
    IMPACT_PARRY_WHITE(6020),
    LIGHTNING_STRIKE(6021),
    LIGHTNING_AURA(6022),
    LIGHTNING_BURST(6023),
    FIRE_AURA(6024),
    FIRE_BURST(6025),
    NOVA_EXPLOSION(6026),
    VOID_SKULL(6027),
    ARCANE_ABSORB(6028),
    SPELL_THORNS(6029),
    SPELL_HEAL(6030),
    SPELL_DEFENSE(6031),
    SPELL_FORGE(6032),
    SPELL_ICE(6033),
    BUBBLE_BURST(6034),
    COIN_BURST(6035),
    SPARKLE_BURST(6036);

    private final int customModelData;

    VfxModel(int customModelData) {
        this.customModelData = customModelData;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public ItemStack createDisplayItem() {
        ItemStack stack = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(customModelData);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
