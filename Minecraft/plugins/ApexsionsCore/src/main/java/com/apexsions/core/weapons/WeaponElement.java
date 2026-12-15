package com.apexsions.core.weapons;

import com.apexsions.core.vfx.VfxModel;
import org.bukkit.Particle;

/**
 * Elemental visual & audio profiles mapping every Apexsions legendary weapon
 * cleanly to its 4-layer pixel-art VFX models and LittleRoom/vanilla sound cues.
 */
public enum WeaponElement {
    STORM(
            VfxModel.SLASH_STORM,
            VfxModel.IMPACT_CLEAVE_BLUE,
            VfxModel.IMPACT_CROSS_BLUE,
            VfxModel.LIGHTNING_STRIKE,
            VfxModel.LIGHTNING_AURA,
            VfxModel.SHATTER_STORM,
            Particle.ELECTRIC_SPARK,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_crownsplitter:halberd_strike",
            "littleroom_crownsplitter:aoe_spell"
    ),
    SOLAR(
            VfxModel.SLASH_FIRE,
            VfxModel.IMPACT_SLASH_ORANGE,
            VfxModel.IMPACT_CROSS_ORANGE,
            VfxModel.FIRE_BURST,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_FIRE,
            Particle.FLAME,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_oathbreaker:sword_impact",
            "littleroom_oathbreaker:ground_slash"
    ),
    VERDANT(
            VfxModel.SLASH_VERDANT,
            VfxModel.IMPACT_CLEAVE_YELLOW,
            VfxModel.IMPACT_CROSS_GREEN,
            VfxModel.SPELL_THORNS,
            VfxModel.SPELL_HEAL,
            VfxModel.SHATTER_VERDANT,
            Particle.HAPPY_VILLAGER,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_oathbreaker:sword_impact",
            "littleroom_crownsplitter:spell_1"
    ),
    VOID(
            VfxModel.SLASH_VOID,
            VfxModel.IMPACT_CROSS_VIOLET,
            VfxModel.IMPACT_CROSS_VIOLET,
            VfxModel.ARCANE_ABSORB,
            VfxModel.VOID_SKULL,
            VfxModel.SHATTER_VOID,
            Particle.PORTAL,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_oathbreaker:ghostsword_strike",
            "littleroom_oathbreaker:ground_break"
    ),
    COSMIC(
            VfxModel.SLASH_STORM,
            VfxModel.IMPACT_CLEAVE_BLUE,
            VfxModel.SPARKLE_BURST,
            VfxModel.ARCANE_ABSORB,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_VOID,
            Particle.END_ROD,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_oathbreaker:ghostsword_strike",
            "littleroom_crownsplitter:aoe_spell"
    ),
    CRIMSON(
            VfxModel.SLASH_FIRE,
            VfxModel.IMPACT_SLASH_ORANGE,
            VfxModel.IMPACT_CROSS_ORANGE,
            VfxModel.FIRE_BURST,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_FIRE,
            Particle.CRIMSON_SPORE,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_crownsplitter:halberd_strike",
            "littleroom_oathbreaker:ground_break"
    ),
    FROST(
            VfxModel.SLASH_STORM,
            VfxModel.IMPACT_CLEAVE_BLUE,
            VfxModel.IMPACT_CROSS_BLUE,
            VfxModel.SPELL_ICE,
            VfxModel.SPELL_ICE,
            VfxModel.SHATTER_STORM,
            Particle.SNOWFLAKE,
            "littleroom_oathbreaker:sword_swing",
            "littleroom_crownsplitter:spell_2",
            "littleroom_crownsplitter:ground_break"
    );

    public final VfxModel slash;
    public final VfxModel hitImpact;
    public final VfxModel critImpact;
    public final VfxModel skill1Vfx;
    public final VfxModel skill2Vfx;
    public final VfxModel shatter;
    public final Particle particle;
    public final String swingSound;
    public final String impactSound;
    public final String ultimateSound;

    WeaponElement(VfxModel slash, VfxModel hitImpact, VfxModel critImpact,
                  VfxModel skill1Vfx, VfxModel skill2Vfx, VfxModel shatter,
                  Particle particle, String swingSound, String impactSound, String ultimateSound) {
        this.slash = slash;
        this.hitImpact = hitImpact;
        this.critImpact = critImpact;
        this.skill1Vfx = skill1Vfx;
        this.skill2Vfx = skill2Vfx;
        this.shatter = shatter;
        this.particle = particle;
        this.swingSound = swingSound;
        this.impactSound = impactSound;
        this.ultimateSound = ultimateSound;
    }
}
