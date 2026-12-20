package com.apexsions.fishing.model;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * PyroFishingPro-inspired Fish Scales risk-reward weighing tiers.
 * Each custom fish can only be weighed once (strictly enforced via PDC flag).
 */
public enum ScalesRiskTier {

    LOW(
            "Risiko Rendah",
            "<green><bold>Timbangan Aman (Risiko Rendah)</bold></green>",
            Material.LIME_DYE,
            0.65,
            1.35,
            0.85
    ),
    MEDIUM(
            "Risiko Sedang",
            "<yellow><bold>Timbangan Standar (Risiko Sedang)</bold></yellow>",
            Material.YELLOW_DYE,
            0.50,
            1.75,
            0.70
    ),
    HIGH(
            "Risiko Tinggi",
            "<gold><bold>Timbangan Berani (Risiko Tinggi)</bold></gold>",
            Material.ORANGE_DYE,
            0.35,
            2.50,
            0.50
    ),
    EXTREME(
            "Risiko Ekstrem",
            "<red><bold>Timbangan Dewa (Risiko Ekstrem)</bold></red>",
            Material.NETHER_STAR,
            0.20,
            4.00,
            0.25
    );

    private final String shortLabel;
    private final String displayName;
    private final Material icon;
    private final double winChance;
    private final double winMultiplier;
    private final double loseMultiplier;

    ScalesRiskTier(String shortLabel, String displayName, Material icon,
                   double winChance, double winMultiplier, double loseMultiplier) {
        this.shortLabel = shortLabel;
        this.displayName = displayName;
        this.icon = icon;
        this.winChance = winChance;
        this.winMultiplier = winMultiplier;
        this.loseMultiplier = loseMultiplier;
    }

    public @NotNull String getShortLabel() {
        return shortLabel;
    }

    public @NotNull String getDisplayName() {
        return displayName;
    }

    public @NotNull Material getIcon() {
        return icon;
    }

    public double getWinChance() {
        return winChance;
    }

    public double getWinMultiplier() {
        return winMultiplier;
    }

    public double getLoseMultiplier() {
        return loseMultiplier;
    }

    public record ScaleRollOutcome(boolean won, double multiplier) {}

    /**
     * Pure deterministic evaluator for unit tests & runtime rolls.
     *
     * @param roll01 uniform random value in [0.0, 1.0)
     */
    public @NotNull ScaleRollOutcome evaluateRoll(double roll01) {
        double safe = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.999999;
        boolean won = safe < this.winChance;
        return new ScaleRollOutcome(won, won ? this.winMultiplier : this.loseMultiplier);
    }
}
