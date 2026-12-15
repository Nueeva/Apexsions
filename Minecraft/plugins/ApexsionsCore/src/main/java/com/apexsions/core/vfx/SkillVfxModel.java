package com.apexsions.core.vfx;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Registry of all 24 V5.2 Skill VFX Animations (CMD 6037..6052 from effects1.zip)
 * and 8 Custom Sculpted 3D Skill Props (CMD 6053..6060) on minecraft:amethyst_shard.
 *
 * Kept separate from VfxModel (6001..6036) to preserve 100% compatibility with V5 contracts.
 */
public enum SkillVfxModel {
    // 16 New effects1.zip 20FPS Skill Animations (CMD 6037..6052)
    LIGHTNING_PILLAR(6037),
    LIGHTNING_PILLAR_GOLD(6038),
    WARP_PORTAL_VIOLET(6039),
    WARP_PORTAL_CYAN(6040),
    CHARGE_RING_VIOLET(6041),
    CHARGE_RING_GOLD(6042),
    EXPLOSION_CRIMSON(6043),
    EXPLOSION_COSMIC(6044),
    EXPLOSION_SOLAR(6045),
    FIRE_WAVE(6046),
    DEATH_MARK(6047),
    REAPER_SEAL(6048),
    BUFF_ATTACK(6049),
    BUFF_HASTE(6050),
    BLOOD_SPLATTER(6051),
    RADIANT_BURST(6052),

    // 8 Custom Sculpted 3D Skill Props (CMD 6053..6060)
    MAGIC_CIRCLE_GOLD(6053),
    MAGIC_CIRCLE_VOID(6054),
    METEOR_FIRE(6055),
    METEOR_COSMIC(6056),
    FALLING_SWORD(6057),
    ICE_SPIKE(6058),
    THORN_SPIRE(6059),
    VORTEX_RING(6060);

    private final int customModelData;

    SkillVfxModel(int customModelData) {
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
