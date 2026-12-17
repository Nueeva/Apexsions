package com.apexsions.fishing.model;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 10 Fisch-inspired 3D Cosmetic Bobbers (pelampung 3D di air) rendered via Paper ItemDisplay
 * on Material.CLAY_BALL (CMD 2101..2110). Supports AUTO mode (matches held custom rod)
 * or standalone cosmetic override (Black Hole, Golden Duck, Sakura Lantern, Royal Crown, etc.).
 */
public enum BobberCosmetic {

    AQUA_ORB(
            "aqua_orb", "<aqua><bold>Aqua Buoy</bold></aqua>", 2101,
            "standard_autocatch", 0L, 0, 0, "",
            "Pelampung bola aqua-emas klasik bawaan Steady Craft Rod.", true
    ),
    CLOVER_COIN(
            "clover_coin", "<green><bold>Lucky Clover</bold></green>", 2102,
            "lucky_autocatch", 10_000L, 15, 0, "",
            "Koin semanggi zamrud berputar khas Fortune Gilded Rod.", true
    ),
    ATLANTEAN(
            "atlantean", "<#22d3ee><bold>Atlantean Compass</bold></#22d3ee>", 2103,
            "trident_rod", 20_000L, 30, 0, "",
            "Kompas rune lautan berkilau khas Trident Rod.", true
    ),
    GHOST_LANTERN(
            "ghost_lantern", "<light_purple><bold>Abyssal Ghost Lantern</bold></light_purple>", 2104,
            "rod_of_the_depths", 35_000L, 60, 0, "",
            "Sangkar tulang berapi arwah ungu khas Rod of the Depths.", true
    ),
    HALO_PEARL(
            "halo_pearl", "<#f5c542><bold>Seraphic Halo Pearl</bold></#f5c542>", 2105,
            "destiny_rod", 55_000L, 90, 0, "",
            "Mutiara bersayap dengan cincin Halo emas khas Destiny Rod.", true
    ),
    FROST_STAR(
            "frost_star", "<white><bold>Celestial Frost Star</bold></white>", 2106,
            "heavens_rod", 75_000L, 120, 0, "",
            "Bintang kristal es bercahaya khas Heaven's Rod.", true
    ),
    GOLDEN_DUCK(
            "golden_duck", "<yellow><bold>Golden Duck</bold></yellow>", 2110,
            null, 15_000L, 10, 0, "apexsions.rank.ascendant",
            "Pelampung bebek karet emas ikonik ala Fisch yang ceria di air.", false
    ),
    SAKURA_LANTERN(
            "sakura_lantern", "<#f472b6><bold>Sakura Water Lantern</bold></#f472b6>", 2109,
            null, 45_000L, 50, 0, "apexsions.rank.ascendant",
            "Lentera bunga sakura apung bercahaya lembut dengan kelopak jatuh.", true
    ),
    BLACK_HOLE(
            "black_hole", "<gradient:#a855f7:#f97316><bold>Black Hole Singularity</bold></gradient>", 2107,
            null, 120_000L, 150, 20, "apexsions.rank.archon",
            "Singularitas lubang hitam berputar dengan cincin akresi & pusaran portal!", true
    ),
    ROYAL_CROWN(
            "royal_crown", "<gold><bold>Crown of Apexsions</bold></gold>", 2108,
            null, 250_000L, 0, 30, "apexsions.rank.sions",
            "Mahkota emas bertahta berlian biru untuk kolektor puncak Apexsions.", true
    );

    public static final String MODE_AUTO = "AUTO";
    public static final Material ITEM_MATERIAL = Material.CLAY_BALL;

    private final String id;
    private final String displayName;
    private final int customModelData;
    private final @Nullable String matchedRodId;
    private final long priceRupiah;
    private final int requiredCatches;
    private final int requiredSpecies;
    private final String unlockPermission;
    private final String description;
    private final boolean emissiveGlow;

    BobberCosmetic(String id, String displayName, int customModelData, @Nullable String matchedRodId,
                   long priceRupiah, int requiredCatches, int requiredSpecies,
                   String unlockPermission, String description, boolean emissiveGlow) {
        this.id = id;
        this.displayName = displayName;
        this.customModelData = customModelData;
        this.matchedRodId = matchedRodId;
        this.priceRupiah = priceRupiah;
        this.requiredCatches = requiredCatches;
        this.requiredSpecies = requiredSpecies;
        this.unlockPermission = unlockPermission;
        this.description = description;
        this.emissiveGlow = emissiveGlow;
    }

    public @NotNull String getId() {
        return id;
    }

    public @NotNull String getDisplayName() {
        return displayName;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public @Nullable String getMatchedRodId() {
        return matchedRodId;
    }

    public long getPriceRupiah() {
        return priceRupiah;
    }

    public int getRequiredCatches() {
        return requiredCatches;
    }

    public int getRequiredSpecies() {
        return requiredSpecies;
    }

    public @NotNull String getUnlockPermission() {
        return unlockPermission;
    }

    public @NotNull String getDescription() {
        return description;
    }

    public boolean isEmissiveGlow() {
        return emissiveGlow;
    }

    public static @Nullable BobberCosmetic fromId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        for (BobberCosmetic b : values()) {
            if (b.id.equals(clean)) {
                return b;
            }
        }
        return null;
    }

    public static @NotNull BobberCosmetic forRodId(@Nullable String rodId) {
        if (rodId != null && !rodId.isBlank()) {
            String clean = rodId.trim().toLowerCase(Locale.ROOT);
            for (BobberCosmetic b : values()) {
                if (clean.equals(b.matchedRodId)) {
                    return b;
                }
            }
            return switch (clean) {
                case "galaxy_astral_rod", "stellar_nebula_rod" -> BLACK_HOLE;
                case "verdant_earth_rod", "emerald_emissary_rod", "jade_mystic_rod" -> CLOVER_COIN;
                case "crimson_rose_rod" -> SAKURA_LANTERN;
                case "solterra_sunfire_rod" -> HALO_PEARL;
                case "wukong_imperial_rod", "dragonic_born_rod" -> ROYAL_CROWN;
                default -> AQUA_ORB;
            };
        }
        return AQUA_ORB;
    }

    public boolean isUnlockedFor(@Nullable Player player, @Nullable PlayerFishingStats stats) {
        if (this == AQUA_ORB) return true;
        if (stats != null) {
            if (stats.hasUnlockedBobber(this.id)) return true;
            if (requiredCatches > 0 && stats.getTotalFishCaught() >= requiredCatches) return true;
            if (requiredSpecies > 0 && stats.getPersonalBestPerSpecies().size() >= requiredSpecies) return true;
        }
        if (player != null) {
            if (player.hasPermission("apexsions.fishing.admin")) return true;
            if (!unlockPermission.isEmpty() && player.hasPermission(unlockPermission)) return true;
        }
        return false;
    }

    public @NotNull String formatUnlockRequirement() {
        if (this == AQUA_ORB) return "Gratis untuk semua pemain";
        StringBuilder sb = new StringBuilder();
        if (requiredCatches > 0) {
            sb.append(requiredCatches).append(" tangkapan");
        }
        if (requiredSpecies > 0) {
            if (!sb.isEmpty()) sb.append(" / ");
            sb.append(requiredSpecies).append(" spesies Jurnal");
        }
        if (!unlockPermission.isEmpty()) {
            String rank = unlockPermission.replace("apexsions.rank.", "");
            String label = rank.isEmpty() ? "Donator" : Character.toUpperCase(rank.charAt(0)) + rank.substring(1) + "+";
            if (!sb.isEmpty()) sb.append(" / ");
            sb.append("Rank ").append(label);
        }
        if (priceRupiah > 0) {
            if (!sb.isEmpty()) sb.append(" / ");
            sb.append("Rp ").append(String.format("%,d", priceRupiah));
        }
        return sb.toString();
    }
}
