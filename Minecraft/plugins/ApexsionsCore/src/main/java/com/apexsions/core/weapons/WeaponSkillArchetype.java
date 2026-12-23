package com.apexsions.core.weapons;

/**
 * Choreographed Brutal-Legends / Viva-Fantasy / MMOItems-Pack Weapon Skill Archetypes
 * and Signature Passives mapped across all 31 Apexsions Legendary Weapons.
 */
public enum WeaponSkillArchetype {
    /** Launches a gliding 3D elemental slash wave 14 blocks forward, slicing everything in path. */
    CRESCENT_WAVE,
    /** High-speed forward shadow/warp dash leaving warp portals & rapid 3x X-slash afterimages. */
    SHADOW_DASH,
    /** Spins a 3D ground magic circle then rains 5 giant 3D sky swords / thunder pillars from above. */
    SKY_SWORD_RAIN,
    /** Summons 3 flaming/cosmic 3D meteors plummeting diagonally onto a target magic seal + shatter crater. */
    METEOR_CRASH,
    /** Opens a spinning 3D Black Hole singularity pulling nearby foes inward for 1.8s then detonating. */
    BLACK_HOLE,
    /** Heroic upward leap (anti-cheat & NoFall graced) -> ground slam -> 4 expanding shockwave rings. */
    SEISMIC_LEAP,
    /** Casts an arcane seal & erupts a ring of 8 rising 3D Ice Spikes / Emerald Thorn Spires around foes. */
    PILLAR_DOMAIN,
    /** 3 rapid 360-degree spinning cleave sweeps + bloodburst/coin fountain + stacking Hemorrhage Bleed. */
    WHIRLWIND_BURST,
    /** Fan-spread homing/piercing arcane bolts (scepter/wand) or lightning/meteor volley on bow/crossbow shot. */
    ARCANE_VOLLEY,
    /** Launches a sweeping tidal wave forward with foam/elemental dust crest. */
    TIDAL_WAVE,
    /** High-velocity 6-frame forward spear/lance thrust piercing targets in a line. */
    PIERCE_IMPALE,
    /** Fires a 5-frame spectral chain hook that pulls nearby foes inward. */
    CHAIN_PULL,
    /** Purely cosmetic sparkle pulse for non-combat Galaxy tools (100% Non-P2W). */
    COSMETIC_PULSE;

    public enum ForbiddenArt {
        NONE,
        JUDGMENT_CUT_END,
        CELESTIAL_ORBITAL_SANCTUM,
        CATACLYSM_METEOR_BARRAGE,
        ABYSSAL_TIDAL_VORTEX,
        GAIA_SOVEREIGN_PILLAR_STORM
    }

    public enum SignaturePassive {
        NONE,
        CHAIN_LIGHTNING,
        HEMORRHAGE_BLEED,
        STARMARKED_EXPLOSION,
        LIFESTEAL_DEVOUR,
        EXECUTE_BELOW_30,
        MIDAS_GOLD_SPARK
    }
}
