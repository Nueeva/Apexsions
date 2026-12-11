package com.apexsions.core.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Single source of truth for Apexsions player identity formatting across Chat,
 * Floating Nameplates, TAB/PlaceholderAPI, Vanish, and GUIs.
 *
 * Enforces the unified "{Title} of {Kingdom}" format (e.g. "Warrior of Zenithar")
 * with a consistent, Bedrock-crisp color palette and zero emoji/small-caps clutter.
 */
public final class IdentityFormatter {

    private static final Pattern MINIMESSAGE_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern LEGACY_CODE = Pattern.compile("[&§][0-9a-fA-Fk-oK-OrRxX]");
    private static final Pattern DECORATIVE_SYMBOLS = Pattern.compile("[✦👑⚡🔥⚔🌿⚜💰📐👁🛡📜💎☘★☆🔱❖]+");

    private IdentityFormatter() {}

    public static @NotNull String getKingdomHex(@Nullable String kingdomKey) {
        if (kingdomKey == null) return "#94a3b8";
        return switch (kingdomKey.toUpperCase(Locale.ROOT).trim()) {
            case "ZENITHAR" -> "#f5c542";
            case "SOLTERRA" -> "#ef5350";
            case "SYLVAMOOR" -> "#2ecc71";
            case "AETHERION" -> "#38bdf8";
            default -> "#94a3b8";
        };
    }

    public static @NotNull String getKingdomPlainName(@Nullable String kingdomKey, @Nullable String fallbackDisplay) {
        if (kingdomKey == null || kingdomKey.isBlank() || kingdomKey.equalsIgnoreCase("NONE")) {
            return "";
        }
        return switch (kingdomKey.toUpperCase(Locale.ROOT).trim()) {
            case "ZENITHAR" -> "Zenithar";
            case "SOLTERRA" -> "Solterra";
            case "SYLVAMOOR" -> "Sylvamoor";
            case "AETHERION" -> "Aetherion";
            default -> {
                String clean = stripFormatting(fallbackDisplay);
                yield clean.isBlank() ? kingdomKey : clean;
            }
        };
    }

    public static @NotNull String getRankHex(@Nullable String rankKey) {
        if (rankKey == null) return "#94a3b8";
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> "#e53935";
            case "architect" -> "#a855f7";
            case "overseer" -> "#f59e0b";
            case "warden", "admin", "headadmin" -> "#3b82f6";
            case "herald", "mod", "moderator" -> "#f43f5e";
            case "sions" -> "#22d3ee";
            case "emperor" -> "#ef4444";
            case "sovereign" -> "#f59e0b";
            case "archon" -> "#38bdf8";
            case "ascendant" -> "#34d399";
            default -> "#94a3b8";
        };
    }

    public static @NotNull String getRankPlainName(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) return "Wanderer";
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> "Ancestor";
            case "architect" -> "Architect";
            case "overseer" -> "Overseer";
            case "warden", "admin", "headadmin" -> "Warden";
            case "herald", "mod", "moderator" -> "Herald";
            case "sions" -> "Sions";
            case "emperor" -> "Emperor";
            case "sovereign" -> "Sovereign";
            case "archon" -> "Archon";
            case "ascendant" -> "Ascendant";
            default -> "Wanderer";
        };
    }

    public static boolean isElevatedRank(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) return false;
        String k = rankKey.toLowerCase(Locale.ROOT).trim();
        return !k.equals("wanderer") && !k.equals("default") && !k.equals("member");
    }

    public static @NotNull String formatRankBadgeMiniMessage(@Nullable String rankKey) {
        String hex = getRankHex(rankKey);
        String name = getRankPlainName(rankKey);
        return "<" + hex + ">" + name + "</" + hex + ">";
    }

    /**
     * Strips MiniMessage tags, legacy color codes, and decorative symbols into clean plain text.
     */
    public static @NotNull String stripFormatting(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return "";
        String s = MINIMESSAGE_TAG.matcher(raw).replaceAll("");
        s = LEGACY_CODE.matcher(s).replaceAll("");
        s = DECORATIVE_SYMBOLS.matcher(s).replaceAll("");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    /**
     * Builds the unified "{Title} of {Kingdom}" plain string.
     *
     * Examples:
     * - Warrior + ZENITHAR -> "Warrior of Zenithar"
     * - Monarch + SOLTERRA -> "Monarch of Solterra"
     * - Architect + AETHERION -> "Architect of Aetherion"
     * - Novice + NONE -> "Novice"
     */
    public static @NotNull String formatTitleOfKingdomPlain(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            @Nullable String rankKey,
            boolean isMonarch
    ) {
        String kKey = kingdomKey != null ? kingdomKey.toUpperCase(Locale.ROOT).trim() : "NONE";
        String cleanTitle = stripFormatting(activeOrLevelTitle);

        if ("AETHERION".equals(kKey)) {
            return getRankPlainName(rankKey) + " of Aetherion";
        }

        String kingdomName = getKingdomPlainName(kKey, kingdomDisplayFallback);
        if (kingdomName.isEmpty()) {
            return cleanTitle.isEmpty() ? "Wanderer" : cleanTitle;
        }

        if (isMonarch) {
            return "Monarch of " + kingdomName;
        }

        if (cleanTitle.isEmpty() || cleanTitle.equalsIgnoreCase("none")) {
            return "Citizen of " + kingdomName;
        }

        // Prevent duplication like "Emperor of Zenithar of Zenithar" or "Raja Solterra of Solterra"
        String lowerTitle = cleanTitle.toLowerCase(Locale.ROOT);
        String lowerKingdom = kingdomName.toLowerCase(Locale.ROOT);
        if (lowerTitle.contains(lowerKingdom)) {
            return cleanTitle;
        }
        // Also avoid "Acolyte of Zenith of Zenithar"
        if (lowerTitle.contains(" of ")) {
            return cleanTitle;
        }

        return cleanTitle + " of " + kingdomName;
    }

    /**
     * Builds the MiniMessage-formatted "{Title} of {Kingdom}" using the single kingdom color palette.
     */
    public static @NotNull String formatTitleOfKingdomMiniMessage(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            @Nullable String rankKey,
            boolean isMonarch
    ) {
        String plain = formatTitleOfKingdomPlain(activeOrLevelTitle, kingdomKey, kingdomDisplayFallback, rankKey, isMonarch);
        String hex = getKingdomHex(kingdomKey);
        return "<" + hex + ">" + plain + "</" + hex + ">";
    }

    /**
     * Builds Line 1 of the overhead floating nameplate: "{Title} of {Kingdom} · Lv. {level}".
     * For Aetherion staff, renders "Conclave of Aetherion · Lv. {level}" so the rank on Line 2 is never repeated.
     */
    public static @NotNull String formatNameplateLine1MiniMessage(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            int level,
            boolean isMonarch
    ) {
        String kKey = kingdomKey != null ? kingdomKey.toUpperCase(Locale.ROOT).trim() : "NONE";
        String hex = getKingdomHex(kKey);
        String identity;
        if ("AETHERION".equals(kKey)) {
            identity = "Conclave of Aetherion";
        } else {
            identity = formatTitleOfKingdomPlain(activeOrLevelTitle, kKey, kingdomDisplayFallback, null, isMonarch);
        }
        return "<" + hex + ">" + identity + "</" + hex + "> <dark_gray>·</dark_gray> <gray>Lv. " + Math.max(1, level) + "</gray>";
    }

    /**
     * Builds Line 2 of the overhead floating nameplate: "{Rank} · {playerName}".
     * Player name must be appended via Component.text(playerName) by caller to keep injection safety.
     */
    public static @NotNull String formatNameplateRankPrefixMiniMessage(@Nullable String rankKey) {
        String hex = getRankHex(rankKey);
        String rankName = getRankPlainName(rankKey);
        return "<" + hex + ">" + rankName + "</" + hex + "> <dark_gray>·</dark_gray> ";
    }
}
