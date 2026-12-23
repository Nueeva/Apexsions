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
            "apexsions:combat.warrior_slash",
            "apexsions:combat.warrior_pierce",
            "apexsions:combat.judgement_smash"
    ),
    SOLAR(
            VfxModel.SLASH_FIRE,
            VfxModel.IMPACT_SLASH_ORANGE,
            VfxModel.IMPACT_CROSS_ORANGE,
            VfxModel.FIRE_BURST,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_FIRE,
            Particle.FLAME,
            "apexsions:combat.warrior_slash",
            "apexsions:combat.judgement_smash",
            "apexsions:combat.judgement_leap"
    ),
    VERDANT(
            VfxModel.SLASH_VERDANT,
            VfxModel.IMPACT_CLEAVE_YELLOW,
            VfxModel.IMPACT_CROSS_GREEN,
            VfxModel.SPELL_THORNS,
            VfxModel.SPELL_HEAL,
            VfxModel.SHATTER_VERDANT,
            Particle.HAPPY_VILLAGER,
            "apexsions:combat.soul_swing",
            "apexsions:combat.whirlwind",
            "apexsions:combat.soul_stomp"
    ),
    VOID(
            VfxModel.SLASH_VOID,
            VfxModel.IMPACT_CROSS_VIOLET,
            VfxModel.IMPACT_CROSS_VIOLET,
            VfxModel.ARCANE_ABSORB,
            VfxModel.VOID_SKULL,
            VfxModel.SHATTER_VOID,
            Particle.PORTAL,
            "apexsions:combat.abyssion_slash",
            "apexsions:combat.soul_skill",
            "apexsions:combat.abyssion_wave"
    ),
    COSMIC(
            VfxModel.SLASH_STORM,
            VfxModel.IMPACT_CLEAVE_BLUE,
            VfxModel.SPARKLE_BURST,
            VfxModel.ARCANE_ABSORB,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_VOID,
            Particle.END_ROD,
            "apexsions:combat.abyssion_slash",
            "apexsions:combat.abyssion_splash_big",
            "apexsions:combat.judgement_smash"
    ),
    CRIMSON(
            VfxModel.SLASH_FIRE,
            VfxModel.IMPACT_SLASH_ORANGE,
            VfxModel.IMPACT_CROSS_ORANGE,
            VfxModel.FIRE_BURST,
            VfxModel.NOVA_EXPLOSION,
            VfxModel.SHATTER_FIRE,
            Particle.CRIMSON_SPORE,
            "apexsions:combat.soul_swing",
            "apexsions:combat.soul_weaponsmash",
            "apexsions:combat.rampage"
    ),
    FROST(
            VfxModel.SLASH_STORM,
            VfxModel.IMPACT_CLEAVE_BLUE,
            VfxModel.IMPACT_CROSS_BLUE,
            VfxModel.SPELL_ICE,
            VfxModel.SPELL_ICE,
            VfxModel.SHATTER_STORM,
            Particle.SNOWFLAKE,
            "apexsions:combat.abyssion_slash",
            "apexsions:combat.abyssion_splash",
            "apexsions:combat.abyssion_wave"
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
