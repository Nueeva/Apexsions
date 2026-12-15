package com.apexsions.core.weapons;

import org.bukkit.Material;

/**
 * Immutable catalog definition of a custom Apexsions legendary / Brutal-Legends / Galaxy weapon.
 * Every customModelData value matches scripts/build_vfx_cosmetics_pack.py 1:1.
 */
public record LegendaryWeaponDef(
        String id,
        String displayName,
        Material material,
        int customModelData,
        WeaponElement element,
        int stage,
        String evolvesToId,
        int requiredEvoLevel,
        int requiredEvoKills,
        double bonusDamage,
        String skill1Name,
        int skill1CooldownSec,
        String skill2Name,
        int skill2CooldownSec,
        String loreSubtitle
) {
    public boolean canEvolve() {
        return evolvesToId != null && !evolvesToId.isBlank();
    }

    public boolean hasUltimateUnlocked() {
        return stage >= 2;
    }
}
