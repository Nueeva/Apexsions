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
            case "duke" -> "#ec4899";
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
            case "duke" -> "Duke";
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

    public static int getRankWeight(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) return 10;
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> 100;
            case "architect", "overseer", "duke" -> 95;
            case "warden", "admin", "headadmin" -> 90;
            case "herald", "mod", "moderator" -> 80;
            case "sions" -> 70;
            case "emperor" -> 60;
            case "sovereign" -> 50;
            case "archon" -> 40;
            case "ascendant" -> 30;
            default -> 10;
        };
    }

    /**
     * Private Use Area (PUA) bitmap glyph matching Apexsions-RP assets/minecraft/font/default.json.
     */
    public static @NotNull String getRankGlyph(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) return "\uE10B";
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> "\uE101";
            case "architect" -> "\uE102";
            case "overseer" -> "\uE103";
            case "duke" -> "\uE10C";
            case "warden", "admin", "headadmin" -> "\uE104";
            case "herald", "mod", "moderator" -> "\uE105";
            case "sions" -> "\uE106";
            case "emperor" -> "\uE107";
            case "sovereign" -> "\uE108";
            case "archon" -> "\uE109";
            case "ascendant" -> "\uE10A";
            default -> "\uE10B";
        };
    }

    public static @NotNull String getKingdomGlyph(@Nullable String kingdomKey) {
        if (kingdomKey == null || kingdomKey.isBlank()) return "";
        return switch (kingdomKey.toUpperCase(Locale.ROOT).trim()) {
            case "ZENITHAR" -> "\uE111";
            case "SOLTERRA" -> "\uE112";
            case "SYLVAMOOR" -> "\uE113";
            case "AETHERION" -> "\uE114";
            default -> "";
        };
    }

    public static @NotNull String getChannelGlyph(@Nullable String channelId) {
        if (channelId == null) return "\uE121";
        return switch (channelId.toLowerCase(Locale.ROOT).trim()) {
            case "kingdom" -> "\uE122";
            case "staff" -> "\uE123";
            default -> "\uE121";
        };
    }

    /**
     * Renders the pixel-art rank badge glyph wrapped in pure white so Minecraft preserves true PNG colors.
     */
    public static @NotNull String formatRankBadgeGlyphMiniMessage(@Nullable String rankKey) {
        return "<white>" + getRankGlyph(rankKey) + "</white>";
    }

    /**
     * Styled MiniMessage pill fallback for Bedrock clients, console, DiscordSRV, and players without the pack.
     * Clearly differentiates Staff & high Donators from Wanderer without emoji/small-caps clutter.
     */
    public static @NotNull String formatRankPillFallbackMiniMessage(@Nullable String rankKey) {
        String hex = getRankHex(rankKey);
        String name = getRankPlainName(rankKey);
        int weight = getRankWeight(rankKey);
        if (weight >= 50) {
            return "<#64748b>[</#64748b><" + hex + "><bold>" + name.toUpperCase(Locale.ROOT) + "</bold></" + hex + "><#64748b>]</#64748b>";
        }
        if (weight >= 30) {
            return "<#64748b>[</#64748b><" + hex + ">" + name + "</" + hex + "><#64748b>]</#64748b>";
        }
        return "<#64748b>[" + name + "]</#64748b>";
    }

    /**
     * Multi-tile PUA bitmap glyph sequence matching Apexsions-Bedrock-RP.mcpack font/glyph_E1.png
     * (each rank card sliced cleanly into 3-5 square 64x64 tiles for crisp Bedrock Edition rendering).
     */
    public static @NotNull String getBedrockRankCardGlyphs(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) return "\uE16C\uE16D\uE16E\uE16F";
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> "\uE140\uE141\uE142\uE143\uE144";
            case "architect" -> "\uE145\uE146\uE147\uE148\uE149";
            case "overseer" -> "\uE14A\uE14B\uE14C\uE14D\uE14E";
            case "duke" -> "\uE170\uE171\uE172";
            case "warden", "admin", "headadmin" -> "\uE14F\uE150\uE151\uE152";
            case "herald", "mod", "moderator" -> "\uE153\uE154\uE155\uE156";
            case "sions" -> "\uE157\uE158\uE159";
            case "emperor" -> "\uE15A\uE15B\uE15C\uE15D";
            case "sovereign" -> "\uE15E\uE15F\uE160\uE161\uE162";
            case "archon" -> "\uE163\uE164\uE165\uE166";
            case "ascendant" -> "\uE167\uE168\uE169\uE16A\uE16B";
            default -> "\uE16C\uE16D\uE16E\uE16F";
        };
    }

    /**
     * Renders the Bedrock multi-tile pixel-art rank card wrapped in pure white for true PNG colors.
     */
    public static @NotNull String formatBedrockRankCardMiniMessage(@Nullable String rankKey) {
        return "<white>" + getBedrockRankCardGlyphs(rankKey) + "</white>";
    }

    /**
     * Per-viewer rank badge: Java pixel-art glyph if viewer loaded Java RP,
     * otherwise crisp styled MiniMessage pill fallback (for Bedrock, console, DiscordSRV,
     * and non-pack Java clients — prevents oversized multi-tile Bedrock PUA overlap & truncation).
     */
    public static @NotNull String formatRankBadgeForViewer(@Nullable String rankKey, boolean viewerHasPack) {
        return viewerHasPack ? formatRankBadgeGlyphMiniMessage(rankKey) : formatRankPillFallbackMiniMessage(rankKey);
    }

    public static @NotNull String formatRankBadgeForViewer(@Nullable String rankKey, boolean viewerHasJavaPack, boolean viewerIsBedrock) {
        if (viewerHasJavaPack && !viewerIsBedrock) {
            return formatRankBadgeGlyphMiniMessage(rankKey);
        }
        return formatRankPillFallbackMiniMessage(rankKey);
    }

    public static @NotNull String formatChannelPrefixForViewer(@Nullable String channelId, @NotNull String fallbackPrefix, boolean viewerHasPack) {
        if (viewerHasPack) {
            return "<white>" + getChannelGlyph(channelId) + "</white>";
        }
        return fallbackPrefix;
    }

    /**
     * Builds the MiniMessage "{Title} of {Kingdom}" segment for chat lines that already display a Rank Badge.
     * Uses "Conclave of Aetherion" for Aetherion staff so rank names never repeat twice in chat.
     */
    public static @NotNull String formatChatIdentityMiniMessage(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            @Nullable String rankKey,
            boolean isMonarch
    ) {
        String kKey = kingdomKey != null ? kingdomKey.toUpperCase(Locale.ROOT).trim() : "NONE";
        String hex = getKingdomHex(kKey);
        if ("AETHERION".equals(kKey)) {
            return "<" + hex + ">Conclave of Aetherion</" + hex + ">";
        }
        String plain = formatTitleOfKingdomPlain(activeOrLevelTitle, kKey, kingdomDisplayFallback, rankKey, isMonarch);
        return "<" + hex + ">" + plain + "</" + hex + ">";
    }

    /**
     * Returns opening/closing MiniMessage wrapper tags giving higher ranks distinctive visual prominence in chat.
     */
    public static @NotNull String[] getChatPlayerNameTags(@Nullable String rankKey) {
        if (rankKey == null || rankKey.isBlank()) {
            return new String[]{"<#e2e8f0>", "</#e2e8f0>"};
        }
        return switch (rankKey.toLowerCase(Locale.ROOT).trim()) {
            case "ancestor", "owner" -> new String[]{"<gradient:#f5c542:#ef4444><bold>", "</bold></gradient>"};
            case "architect" -> new String[]{"<gradient:#c084fc:#818cf8><bold>", "</bold></gradient>"};
            case "overseer" -> new String[]{"<gradient:#fbbf24:#f59e0b><bold>", "</bold></gradient>"};
            case "duke" -> new String[]{"<gradient:#f472b6:#ec4899><bold>", "</bold></gradient>"};
            case "warden", "admin", "headadmin" -> new String[]{"<#60a5fa><bold>", "</bold></#60a5fa>"};
            case "herald", "mod", "moderator" -> new String[]{"<#fb7185><bold>", "</bold></#fb7185>"};
            case "sions" -> new String[]{"<gradient:#22d3ee:#f5c542><bold>", "</bold></gradient>"};
            case "emperor" -> new String[]{"<gradient:#ef4444:#f59e0b><bold>", "</bold></gradient>"};
            case "sovereign" -> new String[]{"<#fbbf24><bold>", "</bold></#fbbf24>"};
            case "archon" -> new String[]{"<#7dd3fc>", "</#7dd3fc>"};
            case "ascendant" -> new String[]{"<#6ee7b7>", "</#6ee7b7>"};
            default -> new String[]{"<#cbd5e1>", "</#cbd5e1>"};
        };
    }

    /**
     * Returns tiered chat message color hex: pure crisp white for Staff & Sovereign+,
     * bright off-white for Ascendant/Archon, and soft slate for Wanderer so ranked players clearly stand out.
     */
    public static @NotNull String getChatMessageColorHex(@Nullable String rankKey) {
        int weight = getRankWeight(rankKey);
        if (weight >= 50) return "#ffffff";
        if (weight >= 30) return "#f1f5f9";
        return "#cbd5e1";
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

        String kingdomName = getKingdomPlainName(kKey, kingdomDisplayFallback);
        if (kingdomName.isEmpty()) {
            return cleanTitle.isEmpty() ? "Novice" : cleanTitle;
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
     * Builds a progressive RPG visual "{Title} of {Kingdom}" whose MiniMessage palette
     * evolves with the player's level tier (1-20 clean tint, 21-60 kingdom gradient,
     * 61-80 luminous bold gradient, 81-100 royal gold-infused apex gradient).
     * 100% MiniMessage (crisp on both Java & Bedrock, zero PUA boxes or emoji clutter).
     */
    public static @NotNull String formatTieredTitleOfKingdomMiniMessage(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            @Nullable String rankKey,
            int level,
            boolean isMonarch
    ) {
        String plain = formatTitleOfKingdomPlain(activeOrLevelTitle, kingdomKey, kingdomDisplayFallback, rankKey, isMonarch);
        String kKey = kingdomKey != null ? kingdomKey.toUpperCase(Locale.ROOT).trim() : "NONE";
        int lvl = Math.max(1, level);

        if (isMonarch) {
            return "<gradient:#fef08a:#f5c542:#ea580c><bold>" + plain + "</bold></gradient>";
        }
        if ("AETHERION".equals(kKey)) {
            return "<gradient:#7dd3fc:#38bdf8:#818cf8><bold>" + plain + "</bold></gradient>";
        }

        String[] grad = switch (kKey) {
            case "ZENITHAR" -> lvl >= 81 ? new String[]{"#fef9c3", "#f5c542", "#38bdf8"}
                    : lvl >= 61 ? new String[]{"#fde047", "#f59e0b", "#fbbf24"}
                    : lvl >= 21 ? new String[]{"#fde68a", "#f5c542"}
                    : null;
            case "SOLTERRA" -> lvl >= 81 ? new String[]{"#fef08a", "#f97316", "#ef4444"}
                    : lvl >= 61 ? new String[]{"#fb923c", "#ef4444", "#dc2626"}
                    : lvl >= 21 ? new String[]{"#fca5a5", "#ef5350"}
                    : null;
            case "SYLVAMOOR" -> lvl >= 81 ? new String[]{"#fef08a", "#34d399", "#059669"}
                    : lvl >= 61 ? new String[]{"#6ee7b7", "#2ecc71", "#10b981"}
                    : lvl >= 21 ? new String[]{"#86efac", "#2ecc71"}
                    : null;
            default -> lvl >= 81 ? new String[]{"#fef08a", "#cbd5e1", "#94a3b8"}
                    : lvl >= 61 ? new String[]{"#e2e8f0", "#94a3b8"}
                    : null;
        };

        if (grad == null) {
            String hex = getKingdomHex(kKey);
            return "<" + hex + ">" + plain + "</" + hex + ">";
        }
        String tag = "<gradient:" + String.join(":", grad) + ">";
        return lvl >= 61 ? tag + "<bold>" + plain + "</bold></gradient>" : tag + plain + "</gradient>";
    }

    /**
     * Builds Line 1 of the overhead floating nameplate with progressive RPG level-tier visuals.
     */
    public static @NotNull String formatTieredNameplateLine1MiniMessage(
            @Nullable String activeOrLevelTitle,
            @Nullable String kingdomKey,
            @Nullable String kingdomDisplayFallback,
            int level,
            boolean isMonarch
    ) {
        int lvl = Math.max(1, level);
        String lvlTag = lvl >= 81
                ? "<gradient:#fef08a:#f5c542><bold>Lv. " + lvl + "</bold></gradient>"
                : lvl >= 51
                ? "<#f5c542><bold>Lv. " + lvl + "</bold></#f5c542>"
                : "<#f5c542>Lv. " + lvl + "</#f5c542>";
        String styledIdentity = formatTieredTitleOfKingdomMiniMessage(
                activeOrLevelTitle, kingdomKey, kingdomDisplayFallback, null, lvl, isMonarch
        );
        return lvlTag + " <#94a3b8>·</#94a3b8> " + styledIdentity;
    }

    /**
     * Builds Line 1 of the overhead floating nameplate: "Lv. {level} · {Title} of {Kingdom}".
     * Places Level cleanly upfront in warm gold so players immediately spot progression without clutter.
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
        String identity = formatTitleOfKingdomPlain(activeOrLevelTitle, kKey, kingdomDisplayFallback, null, isMonarch);
        return "<#f5c542>Lv. " + Math.max(1, level) + "</#f5c542> <#94a3b8>·</#94a3b8> <" + hex + ">" + identity + "</" + hex + ">";
    }

    /**
     * Builds Line 2 of the overhead floating nameplate: "{Rank} · {playerName}".
     * Player name must be appended via Component.text(playerName) by caller to keep injection safety.
     */
    public static @NotNull String formatNameplateRankPrefixMiniMessage(@Nullable String rankKey) {
        String hex = getRankHex(rankKey);
        String rankName = getRankPlainName(rankKey);
        String styledRank = getRankWeight(rankKey) >= 50
                ? "<" + hex + "><bold>" + rankName + "</bold></" + hex + ">"
                : "<" + hex + ">" + rankName + "</" + hex + ">";
        return styledRank + " <#94a3b8>·</#94a3b8> ";
    }

    /**
     * Builds Line 2 of the overhead floating nameplate with the pixel-art rank card glyph
     * when {@code useCardGlyph} is true (Java RP viewers), or clean styled text fallback
     * when false (Bedrock / non-RP viewers).
     */
    public static @NotNull String formatNameplateRankPrefixMiniMessage(@Nullable String rankKey, boolean useCardGlyph) {
        if (useCardGlyph) {
            return formatRankBadgeGlyphMiniMessage(rankKey) + " ";
        }
        return formatNameplateRankPrefixMiniMessage(rankKey);
    }

    public static @NotNull String formatNameplateRankPrefixMiniMessage(@Nullable String rankKey, boolean useJavaCard, boolean useBedrockCard) {
        if (useJavaCard && !useBedrockCard) {
            return formatRankBadgeGlyphMiniMessage(rankKey) + " ";
        }
        return formatNameplateRankPrefixMiniMessage(rankKey);
    }
}
