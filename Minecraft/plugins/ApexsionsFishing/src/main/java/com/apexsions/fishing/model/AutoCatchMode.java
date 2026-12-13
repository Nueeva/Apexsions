package com.apexsions.fishing.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Defines how a fishing rod interacts with Apexsions Hybrid Auto-Fish:
 * - NATIVE: Usable for AFK Auto-Catch by all players (requires /fish bait).
 * - RANK_HYBRID: Manual Fisch minigame by default; unlocks AFK Auto-Catch for players holding the rod's rank permission.
 * - MANUAL_ONLY: Strictly manual Fisch minigame (protects endgame mutation/secret economy from 24/7 AFK inflation).
 */
public enum AutoCatchMode {
    NATIVE,
    RANK_HYBRID,
    MANUAL_ONLY;

    public static @NotNull AutoCatchMode fromConfig(@Nullable String rawMode, boolean legacyAutoCatch) {
        if (rawMode != null && !rawMode.isBlank()) {
            String norm = rawMode.trim().toUpperCase(Locale.ROOT);
            return switch (norm) {
                case "NATIVE", "ALWAYS", "PUBLIC", "TRUE" -> NATIVE;
                case "RANK_HYBRID", "HYBRID", "RANK" -> RANK_HYBRID;
                case "MANUAL_ONLY", "MANUAL", "NEVER", "FALSE" -> MANUAL_ONLY;
                default -> legacyAutoCatch ? NATIVE : MANUAL_ONLY;
            };
        }
        return legacyAutoCatch ? NATIVE : MANUAL_ONLY;
    }
}
