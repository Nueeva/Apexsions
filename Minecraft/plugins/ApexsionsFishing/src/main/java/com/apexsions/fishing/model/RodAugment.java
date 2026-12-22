package com.apexsions.fishing.model;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * PyroFishingPro-inspired socketable Rod Augments powered by Fishing Entropy.
 * Each fishing rod supports up to {@link #MAX_SLOTS_PER_ROD} unique augments stored in PDC.
 */
public enum RodAugment {

    SOLAR_RAGE(
            "solar_rage",
            "<#f59e0b><bold>Solar Rage</bold></#f59e0b>",
            Material.BLAZE_POWDER,
            350L,
            "+18% Luck di Siang Cerah",
            List.of(
                    "<gray>Menyalurkan panas mentari ke ujung joran.</gray>",
                    "<gray>Efek:</gray> <yellow>+18% Keberuntungan</yellow> <gray>saat siang hari cerah.</gray>"
            )
    ),
    CALL_OF_THE_STORM(
            "call_of_the_storm",
            "<#38bdf8><bold>Call of the Storm</bold></#38bdf8>",
            Material.HEART_OF_THE_SEA,
            400L,
            "+25% Luck saat Hujan/Badai",
            List.of(
                    "<gray>Memanggil arus badai untuk ikan langka.</gray>",
                    "<gray>Efek:</gray> <aqua>+25% Keberuntungan</aqua> <gray>saat hujan atau badai petir.</gray>"
            )
    ),
    PRECISION_CUTTING(
            "precision_cutting",
            "<#a855f7><bold>Precision Cutting</bold></#a855f7>",
            Material.SHEARS,
            350L,
            "+30% Bonus Entropy",
            List.of(
                    "<gray>Teknik sayatan halus untuk memanen lebih banyak Entropy.</gray>",
                    "<gray>Efek:</gray> <light_purple>+30% Entropy</light_purple> <gray>dari tangkapan & Stasiun Potong.</gray>"
            )
    ),
    HOT_SPOT(
            "hot_spot",
            "<#ef4444><bold>Hot Spot</bold></#ef4444>",
            Material.MAGMA_CREAM,
            450L,
            "+20% Bobot Ikan",
            List.of(
                    "<gray>Menarik ikan berukuran jumbo dari kedalaman.</gray>",
                    "<gray>Efek:</gray> <gold>+20% Bobot Tangkapan</gold> <gray>(harga jual & rekor naik).</gray>"
            )
    ),
    MASTER_ANGLER(
            "master_angler",
            "<#22c55e><bold>Master Angler</bold></#22c55e>",
            Material.NAUTILUS_SHELL,
            500L,
            "+6% Control & +10% Resilience",
            List.of(
                    "<gray>Menstabilkan ketegangan tali saat minigame.</gray>",
                    "<gray>Efek:</gray> <green>+6% Control Bar</green> <dark_gray>&</dark_gray> <aqua>+10% Resilience</aqua>."
            )
    ),
    TROPHY_HUNTER(
            "trophy_hunter",
            "<#facc15><bold>Trophy Hunter</bold></#facc15>",
            Material.GOLDEN_APPLE,
            650L,
            "+15% Peluang Rare–Secret",
            List.of(
                    "<gray>Meningkatkan daya tarik ikan legendaris & rahasia.</gray>",
                    "<gray>Efek:</gray> <gold>+15% Keberuntungan</gold> <gray>khusus ikan Rare hingga Secret.</gray>"
            )
    ),
    SWIFT_LINE(
            "swift_line",
            "<#06b6d4><bold>Swift Line</bold></#06b6d4>",
            Material.FEATHER,
            450L,
            "-15% Waktu Tunggu Gigitan",
            List.of(
                    "<gray>Senar sutra ringan yang mempercepat sambaran ikan.</gray>",
                    "<gray>Efek:</gray> <aqua>-15% Waktu Tunggu</aqua> <gray>(berlaku Manual & Auto-Catch).</gray>"
            )
    ),
    TIDAL_GREED(
            "tidal_greed",
            "<#10b981><bold>Tidal Greed</bold></#10b981>",
            Material.EMERALD,
            600L,
            "+15% Nilai Jual Ikan",
            List.of(
                    "<gray>Menyisipkan kilau mutiara pada setiap ikan tertangkap.</gray>",
                    "<gray>Efek:</gray> <green>+15% Harga Jual Dasar</green> <gray>untuk semua tangkapan ikan.</gray>"
            )
    ),
    TWIN_CAST(
            "twin_cast",
            "<#f97316><bold>Twin Cast</bold></#f97316>",
            Material.FISHING_ROD,
            700L,
            "+1–2 Kail Ganda (Multi-Bobber)",
            List.of(
                    "<gray>Melempar kail tambahan dalam formasi kipas untuk</gray>",
                    "<gray>peluang tangkapan ekstra (2 kail, 3 di joran Legendary+).</gray>"
            )
    ),
    ABYSSAL_CALL(
            "abyssal_call",
            "<#c084fc><bold>Abyssal Call</bold></#c084fc>",
            Material.ENDER_EYE,
            650L,
            "+12% Sea Creature & +18% Lava/Void Luck",
            List.of(
                    "<gray>Memanggil makhluk laut dalam & memperbesar keberuntungan</gray>",
                    "<gray>saat memancing di perairan <gold>Lava</gold> atau <light_purple>Void</light_purple>.</gray>"
            )
    );

    public static final int MAX_SLOTS_PER_ROD = 3;

    private final String id;
    private final String displayName;
    private final Material icon;
    private final long entropyCost;
    private final String shortEffect;
    private final List<String> descriptionLines;

    RodAugment(String id, String displayName, Material icon, long entropyCost, String shortEffect, List<String> descriptionLines) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.entropyCost = entropyCost;
        this.shortEffect = shortEffect;
        this.descriptionLines = descriptionLines;
    }

    public @NotNull String getId() {
        return id;
    }

    public @NotNull String getDisplayName() {
        return displayName;
    }

    public @NotNull Material getIcon() {
        return icon;
    }

    public long getEntropyCost() {
        return entropyCost;
    }

    public @NotNull String getShortEffect() {
        return shortEffect;
    }

    public @NotNull List<String> getDescriptionLines() {
        return descriptionLines;
    }

    public static @Nullable RodAugment fromId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (RodAugment aug : values()) {
            if (aug.id.equals(norm) || aug.name().equalsIgnoreCase(norm)) {
                return aug;
            }
        }
        return null;
    }

    public static @NotNull List<RodAugment> parseList(@Nullable String serialized) {
        if (serialized == null || serialized.isBlank()) {
            return List.of();
        }
        Set<RodAugment> unique = new LinkedHashSet<>();
        for (String part : serialized.split(",")) {
            RodAugment aug = fromId(part);
            if (aug != null && unique.size() < MAX_SLOTS_PER_ROD) {
                unique.add(aug);
            }
        }
        return new ArrayList<>(unique);
    }

    public static @NotNull String serializeList(@Nullable List<RodAugment> augments) {
        if (augments == null || augments.isEmpty()) {
            return "";
        }
        Set<String> ids = new LinkedHashSet<>();
        for (RodAugment aug : augments) {
            if (aug != null && ids.size() < MAX_SLOTS_PER_ROD) {
                ids.add(aug.id);
            }
        }
        return String.join(",", ids);
    }
}
