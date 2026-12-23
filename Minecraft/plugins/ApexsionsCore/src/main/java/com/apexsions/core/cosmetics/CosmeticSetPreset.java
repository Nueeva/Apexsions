package com.apexsions.core.cosmetics;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Curated Full-Set Wardrobe Presets for 1-click synchronized cosmetic equipping
 * (Wings + Head + Armor Skin + Aura + Trail). Every piece ID maps 1:1 to CosmeticsManager.
 */
public record CosmeticSetPreset(
        @NotNull String id,
        @NotNull String displayName,
        @NotNull String subtitle,
        @NotNull Material bedrockIcon,
        int javaIconCmd,
        @Nullable String wingsId,
        @Nullable String headId,
        @Nullable String armorSkinId,
        @Nullable String auraId,
        @Nullable String trailId
) {

    public List<String> allPieceIds() {
        List<String> out = new ArrayList<>(5);
        if (wingsId != null) out.add(wingsId);
        if (headId != null) out.add(headId);
        if (armorSkinId != null) out.add(armorSkinId);
        if (auraId != null) out.add(auraId);
        if (trailId != null) out.add(trailId);
        return out;
    }

    private static final List<CosmeticSetPreset> ALL_PRESETS = List.of(
            new CosmeticSetPreset(
                    "vel_crimson_set",
                    "<gradient:#dc2626:#f59e0b><bold>Set Crimson Sovereign</bold></gradient>",
                    "Jubah & tudung api Vel dengan aura bara surya.",
                    Material.CRIMSON_NYLIUM, 7008,
                    "cape_vel_crimson", "head_flame_veil", "armor_vel_crimson", "aura_solar_ember", "flame_step"
            ),
            new CosmeticSetPreset(
                    "sloth_evo_set",
                    "<gradient:#a855f7:#f472b6><bold>Set Sloth Evolution</bold></gradient>",
                    "Jubah rune Sloth, topi mistik, & perisai Dark Matter.",
                    Material.AMETHYST_BLOCK, 7007,
                    "cape_sloth_rune", "head_sloth_hat", "armor_sloth_evo", "aura_abyssal_void", "rune_step"
            ),
            new CosmeticSetPreset(
                    "envy_knight_set",
                    "<gradient:#10b981:#38bdf8><bold>Set Envy Knight</bold></gradient>",
                    "Zirah ksatria zamrud, sayap badai, & kilat cepat.",
                    Material.EMERALD_BLOCK, 7151,
                    "wings_storm_valkyrie", "head_tempest_horns", "armor_envy_knight", "aura_tempest_lightning", "spark_step"
            ),
            new CosmeticSetPreset(
                    "the_earth_set",
                    "<gradient:#22c55e:#a3e635><bold>Set Gaia The Earth</bold></gradient>",
                    "Sayap alam, mahkota zamrud, & zirah Gaia Bulwark.",
                    Material.MOSS_BLOCK, 7022,
                    "wings_the_earth", "head_earth_crown", "armor_the_earth", "aura_verdant_thorns", "cherry_step"
            ),
            new CosmeticSetPreset(
                    "zero_brutal_set",
                    "<gradient:#6366f1:#38bdf8><bold>Set Zero Night</bold></gradient>",
                    "Sayap Zero menyala dengan aura kehampaan gelap.",
                    Material.OBSIDIAN, 7027,
                    "wings_zero_brutal", "head_void_antlers", null, "aura_abyssal_void", "rune_step"
            ),
            new CosmeticSetPreset(
                    "seraphim_angel_set",
                    "<gradient:#fbbf24:#fef08a><bold>Set Seraphim Sovereign</bold></gradient>",
                    "Enam sayap emas surgawi dengan mahkota halo surya.",
                    Material.GOLD_BLOCK, 7028,
                    "wings_seraphim_brutal", "head_solar_halo", null, "aura_solar_ember", "gold_step"
            ),
            new CosmeticSetPreset(
                    "maji_radiant_set",
                    "<gradient:#38bdf8:#fef08a><bold>Set Radiant Dawn</bold></gradient>",
                    "Sayap kristal fajar & halo bintang emas suci.",
                    Material.GLOWSTONE, 7029,
                    "wings_maji_radiant", "head_maji_radiant_halo", null, "aura_celestial_stars", "gold_step"
            ),
            new CosmeticSetPreset(
                    "galaxy_cosmic_set",
                    "<gradient:#818cf8:#f472b6><bold>Set Galaxy Nebula</bold></gradient>",
                    "Sayap nebula, helm astral, & kilau bintang kosmik.",
                    Material.END_STONE, 7009,
                    "wings_galaxy_nebula", "head_galaxy_helm", null, "aura_celestial_stars", "rune_step"
            )
    );

    public static List<CosmeticSetPreset> getAllPresets() {
        return Collections.unmodifiableList(ALL_PRESETS);
    }
}
