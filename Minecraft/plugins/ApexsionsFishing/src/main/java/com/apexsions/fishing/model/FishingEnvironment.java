package com.apexsions.fishing.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Fishing liquid/realm environment governing loot pools, bobber physics,
 * and pixel-art minigame HUD theming (Water / Lava / Void).
 */
public enum FishingEnvironment {
    WATER("Air", "#38bdf8"),
    LAVA("Lava", "#fb923c"),
    VOID("Void", "#c084fc");

    private final String displayName;
    private final String accentHex;

    FishingEnvironment(String displayName, String accentHex) {
        this.displayName = displayName;
        this.accentHex = accentHex;
    }

    public @NotNull String getDisplayName() {
        return displayName;
    }

    public @NotNull String getAccentHex() {
        return accentHex;
    }

    public static @NotNull FishingEnvironment fromString(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return WATER;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "LAVA", "MAGMA", "NETHER" -> LAVA;
            case "VOID", "END", "ABYSS" -> VOID;
            default -> WATER;
        };
    }
}
