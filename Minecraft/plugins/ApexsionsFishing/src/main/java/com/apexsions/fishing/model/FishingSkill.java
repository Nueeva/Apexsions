package com.apexsions.fishing.model;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Permanent Entropy-powered passive skills (/fish skills, max level 5 each).
 */
public enum FishingSkill {

    EXPERIENCED_ANGLER(
            "experienced_angler",
            "<aqua><bold>Pemancing Ulung</bold></aqua>",
            Material.EXPERIENCE_BOTTLE,
            250L,
            0.05,
            "+5% Core XP per level",
            List.of("<gray>Meningkatkan perolehan <aqua>Core XP</aqua> dari", "<gray>setiap ikan yang berhasil ditangkap.")
    ),
    TREASURE_HUNTER(
            "treasure_hunter",
            "<gold><bold>Pemburu Harta</bold></gold>",
            Material.CHEST,
            350L,
            0.04,
            "+4% Luck per level",
            List.of("<gray>Meningkatkan keberuntungan tangkapan", "<gray>langka serta peluang peti harta karun.")
    ),
    BIG_CATCH(
            "big_catch",
            "<#f59e0b><bold>Tangkapan Raksasa</bold></#f59e0b>",
            Material.COD,
            300L,
            0.04,
            "+4% Bobot Ikan per level",
            List.of("<gray>Memperbesar bobot alami ikan sehingga", "<gray>rekor pribadi dan nilai jual ikut naik.")
    ),
    ENTROPY_HARVESTER(
            "entropy_harvester",
            "<light_purple><bold>Pemanen Entropy</bold></light_purple>",
            Material.AMETHYST_SHARD,
            350L,
            0.08,
            "+8% Bonus Entropy per level",
            List.of("<gray>Memaksimalkan panen <light_purple>Entropy</light_purple>", "<gray>dari setiap tangkapan ikan segar.")
    ),
    SWIFT_HANDS(
            "swift_hands",
            "<#38bdf8><bold>Tangan Cekatan</bold></#38bdf8>",
            Material.FEATHER,
            300L,
            0.04,
            "-4% Waktu Tunggu per level",
            List.of("<gray>Mempercepat waktu tunggu sambaran ikan", "<gray>di Air, Lava, maupun Void.")
    ),
    MERCHANT_EYE(
            "merchant_eye",
            "<green><bold>Mata Pedagang</bold></green>",
            Material.EMERALD,
            400L,
            0.04,
            "+4% Harga Jual per level",
            List.of("<gray>Menilai ikan tangkapan dengan harga", "<gray>lebih tinggi di pasar jual ikan.")
    );

    public static final int MAX_LEVEL = 5;

    private final String id;
    private final String displayName;
    private final Material icon;
    private final long baseCost;
    private final double bonusPerLevel;
    private final String shortEffect;
    private final List<String> descriptionLines;

    FishingSkill(String id, String displayName, Material icon, long baseCost, double bonusPerLevel,
                 String shortEffect, List<String> descriptionLines) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.baseCost = baseCost;
        this.bonusPerLevel = bonusPerLevel;
        this.shortEffect = shortEffect;
        this.descriptionLines = descriptionLines;
    }

    public @NotNull String getId() { return id; }
    public @NotNull String getDisplayName() { return displayName; }
    public @NotNull Material getIcon() { return icon; }
    public long getBaseCost() { return baseCost; }
    public double getBonusPerLevel() { return bonusPerLevel; }
    public @NotNull String getShortEffect() { return shortEffect; }
    public @NotNull List<String> getDescriptionLines() { return descriptionLines; }

    public double getTotalBonus(int level) {
        return Math.max(0, Math.min(MAX_LEVEL, level)) * bonusPerLevel;
    }

    public long calculateUpgradeCost(int nextLevel) {
        int safeNext = Math.max(1, Math.min(MAX_LEVEL, nextLevel));
        return Math.round(baseCost * Math.pow(1.65, safeNext - 1));
    }

    public static @Nullable FishingSkill fromId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (FishingSkill skill : values()) {
            if (skill.id.equals(norm) || skill.name().equalsIgnoreCase(norm)) {
                return skill;
            }
        }
        return null;
    }
}
