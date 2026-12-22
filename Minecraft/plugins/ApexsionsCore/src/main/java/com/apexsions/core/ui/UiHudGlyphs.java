package com.apexsions.core.ui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Canonical Unicode glyph map & pixel-accurate rendering helpers for Apexsions RP V5.5
 * (`apexsions:ui_hud`, U+E400..U+E4FF + native Mojang space shifts U+F100..U+F118).
 *
 * Strictly isolated from `minecraft:default` rank badges (U+E101..U+E206) and
 * `apexsions:fishing_hud` minigame bars (U+E300..U+E340).
 */
public final class UiHudGlyphs {

    public static final Key FONT_UI_HUD = Key.key("apexsions", "ui_hud");
    public static final String SHIFT_NEG_8 = "\uF103";
    public static final int INVISIBLE_FILLER_CMD = 9901;

    // 8 Full-Container Painted Chest Menus (height=256, ascent=13)
    public static final String MENU_HUB_27 = "\uE400";
    public static final String MENU_KINGDOM_45 = "\uE401";
    public static final String MENU_DAILY_27 = "\uE402";
    public static final String MENU_SCALES_45 = "\uE403";
    public static final String MENU_COSMETICS_54 = "\uE404";
    public static final String MENU_BATTLEPASS_45 = "\uE405";
    public static final String MENU_HUD_27 = "\uE406";
    public static final String MENU_EMOJI_27 = "\uE407";
    public static final String MENU_BP_REWARDS_54 = "\uE40D";
    public static final String MENU_BP_QUESTS_36 = "\uE40E";

    // V5.9 Ultimate Fishing Painted Chest Menus (U+E450..U+E454, clear of U+E440..E44F chat emojis)
    public static final String MENU_FISH_HUB_54 = "\uE450";
    public static final String MENU_FISH_SKILLS_36 = "\uE451";
    public static final String MENU_FISH_DELIVERY_36 = "\uE452";
    public static final String MENU_FISH_GEAR_45 = "\uE453";
    public static final String MENU_FISH_TRAP_36 = "\uE454";

    // V5.8 Jeqo BattlePass UI Icons (PAPER CMDs 9910..9917)
    public static final int BP_ICON_QUESTBOOK = 9910;
    public static final int BP_ICON_QUESTBOOK_GRAY = 9911;
    public static final int BP_ICON_REWARD_CLAIMED = 9912;
    public static final int BP_ICON_REWARD_UNCLAIMED = 9913;
    public static final int BP_ICON_REWARD_LOCKED_GRAY = 9914;
    public static final int BP_ICON_REWARD_LOCKED_GREEN = 9915;
    public static final int BP_ICON_LOCK = 9916;
    public static final int BP_ICON_UNLOCK = 9917;

    // 5 Top HUD Micro-Icons
    public static final String ICON_SUN = "\uE408";
    public static final String ICON_MOON = "\uE409";
    public static final String ICON_RAIN = "\uE40A";
    public static final String ICON_STORM = "\uE40B";
    public static final String ICON_CREST = "\uE40C";

    // 16 RPG Compass Frames (U+E410..U+E41F, 0=N .. 15=NNW)
    public static final int COMPASS_BASE_CODEPOINT = 0xE410;
    private static final String[] COMPASS_LABELS = {
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW"
    };

    // 3 Currency Micro-Icons (dual-registered in apexsions:ui_hud + minecraft:default for TAB Scoreboard)
    public static final String CUR_RUPIAH = "\uE420";
    public static final String CUR_DIAMOND = "\uE421";
    public static final String CUR_ENTROPY = "\uE422";

    // 7 Wide Pixel-Art Ribbon Banners (192x32, height=16, ascent=12 for 4x Title screen)
    public static final String BANNER_ZENITHAR = "\uE430";
    public static final String BANNER_SOLTERRA = "\uE431";
    public static final String BANNER_SYLVAMOOR = "\uE432";
    public static final String BANNER_SIONS = "\uE433";
    public static final String BANNER_LOBBY = "\uE434";
    public static final String BANNER_FISHING = "\uE435";
    public static final String BANNER_BOSS = "\uE436";

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private UiHudGlyphs() {}

    /**
     * Resolves a canonical menu key ("hub", "kingdom", "daily", "scales", "cosmetics", "battlepass", "hud", "emoji")
     * into its V5.5 painted chest glyph, or null if unrecognized.
     */
    public static @Nullable String resolveMenuGlyph(@Nullable String menuKey) {
        if (menuKey == null || menuKey.isBlank()) return null;
        return switch (menuKey.toLowerCase(Locale.ROOT).trim()) {
            case "hub", "menu" -> MENU_HUB_27;
            case "kingdom", "region" -> MENU_KINGDOM_45;
            case "daily", "streak" -> MENU_DAILY_27;
            case "scales", "fish_scales" -> MENU_SCALES_45;
            case "cosmetics", "wardrobe" -> MENU_COSMETICS_54;
            case "battlepass", "bp" -> MENU_BATTLEPASS_45;
            case "hud", "hud_toggle" -> MENU_HUD_27;
            case "emoji", "emojis" -> MENU_EMOJI_27;
            case "bp_rewards", "battlepass_rewards" -> MENU_BP_REWARDS_54;
            case "bp_quests", "battlepass_quests" -> MENU_BP_QUESTS_36;
            case "fish_hub", "fishing_hub" -> MENU_FISH_HUB_54;
            case "fish_skills", "fishing_skills" -> MENU_FISH_SKILLS_36;
            case "fish_delivery", "fishing_delivery" -> MENU_FISH_DELIVERY_36;
            case "fish_gear", "fishing_gear" -> MENU_FISH_GEAR_45;
            case "fish_trap", "fishing_trap" -> MENU_FISH_TRAP_36;
            default -> null;
        };
    }

    /**
     * Builds either the pixel-aligned V5.5 painted chest title (for Java RP viewers) or a clean
     * MiniMessage title fallback (for Bedrock / non-RP clients).
     */
    public static @NotNull Component buildPaintedMenuTitle(
            @Nullable String menuKey,
            @NotNull String fallbackMiniMessage,
            boolean viewerHasPack
    ) {
        if (viewerHasPack) {
            String glyph = resolveMenuGlyph(menuKey);
            if (glyph != null) {
                return Component.text(SHIFT_NEG_8 + glyph)
                        .color(NamedTextColor.WHITE)
                        .font(FONT_UI_HUD);
            }
        }
        return MM.deserialize(fallbackMiniMessage);
    }

    /**
     * Creates a completely transparent, tooltip-hidden filler item (PAPER CMD 9901) for Java RP painted menus,
     * or a standard unnamed stained glass pane for Bedrock / non-RP clients.
     */
    public static @NotNull ItemStack createMenuFiller(boolean viewerHasPack, @NotNull Material fallbackGlass) {
        ItemStack stack = new ItemStack(viewerHasPack ? Material.PAPER : fallbackGlass);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            if (viewerHasPack) {
                meta.setCustomModelData(INVISIBLE_FILLER_CMD);
                try {
                    meta.setHideTooltip(true);
                } catch (Throwable ignored) {
                    // Safe fallback on older mock/API runtimes
                }
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /**
     * Maps Bukkit player yaw (0=South, 90=West, 180=North, 270=East) into a 16-sector heading index (0=N .. 15=NNW).
     */
    public static int yawToCompassIndex(float yaw) {
        double normalized = ((yaw % 360.0) + 360.0) % 360.0;
        double northBased = (normalized + 180.0) % 360.0;
        return ((int) Math.floor((northBased + 11.25) / 22.5)) % 16;
    }

    public static @NotNull String compassGlyphForYaw(float yaw) {
        return String.valueOf((char) (COMPASS_BASE_CODEPOINT + yawToCompassIndex(yaw)));
    }

    public static @NotNull String compassLabelForYaw(float yaw) {
        return COMPASS_LABELS[yawToCompassIndex(yaw)];
    }

    /**
     * Converts Minecraft world time ticks (0..23999, where 0 = 06:00 and 6000 = 12:00) into HH:mm.
     */
    public static @NotNull String formatWorldTime(long worldTimeTicks) {
        long dayTicks = ((worldTimeTicks % 24000L) + 24000L) % 24000L;
        int totalMinutes = (int) (((dayTicks + 6000L) % 24000L) * 60L / 1000L);
        int hours = (totalMinutes / 60) % 24;
        int minutes = totalMinutes % 60;
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    /**
     * Resolves weather/time HUD icon glyph for Java RP viewers.
     */
    public static @NotNull String resolveWeatherIconGlyph(long worldTimeTicks, boolean storm, boolean thundering) {
        if (thundering) return ICON_STORM;
        if (storm) return ICON_RAIN;
        long dayTicks = ((worldTimeTicks % 24000L) + 24000L) % 24000L;
        return (dayTicks >= 12500L && dayTicks < 23500L) ? ICON_MOON : ICON_SUN;
    }

    public static @NotNull String resolveWeatherLabel(long worldTimeTicks, boolean storm, boolean thundering) {
        if (thundering) return "Badai";
        if (storm) return "Hujan";
        long dayTicks = ((worldTimeTicks % 24000L) + 24000L) % 24000L;
        return (dayTicks >= 12500L && dayTicks < 23500L) ? "Malam" : "Cerah";
    }

    public static @Nullable String resolveRegionBannerGlyph(@Nullable String zoneKey) {
        if (zoneKey == null || zoneKey.isBlank()) return null;
        return switch (zoneKey.toUpperCase(Locale.ROOT).trim()) {
            case "ZENITHAR" -> BANNER_ZENITHAR;
            case "SOLTERRA" -> BANNER_SOLTERRA;
            case "SYLVAMOOR" -> BANNER_SYLVAMOOR;
            case "SIONS" -> BANNER_SIONS;
            case "LOBBY" -> BANNER_LOBBY;
            case "FISHING" -> BANNER_FISHING;
            case "BOSS" -> BANNER_BOSS;
            default -> null;
        };
    }

    public static @NotNull Component uiGlyph(@NotNull String glyph) {
        return Component.text(glyph).color(NamedTextColor.WHITE).font(FONT_UI_HUD);
    }
}
