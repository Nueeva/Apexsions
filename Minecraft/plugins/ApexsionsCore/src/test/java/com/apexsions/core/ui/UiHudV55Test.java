package com.apexsions.core.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies V5.5 Custom HUD compass heading math, Minecraft clock formatting,
 * painted menu title/Bedrock fallback behavior, ribbon banner routing, and /hud YAML persistence.
 */
class UiHudV55Test {

    @Test
    void yawMapsAccuratelyAcrossCardinalAndIntercardinalHeadings() {
        // Bukkit convention: 0=South, 90=West, 180/-180=North, 270/-90=East
        assertEquals(0, UiHudGlyphs.yawToCompassIndex(180f));
        assertEquals("N", UiHudGlyphs.compassLabelForYaw(180f));
        assertEquals("\uE410", UiHudGlyphs.compassGlyphForYaw(-180f));

        assertEquals(4, UiHudGlyphs.yawToCompassIndex(-90f));
        assertEquals("E", UiHudGlyphs.compassLabelForYaw(270f));
        assertEquals("\uE414", UiHudGlyphs.compassGlyphForYaw(270f));

        assertEquals(8, UiHudGlyphs.yawToCompassIndex(0f));
        assertEquals("S", UiHudGlyphs.compassLabelForYaw(0f));
        assertEquals("\uE418", UiHudGlyphs.compassGlyphForYaw(360f));

        assertEquals(12, UiHudGlyphs.yawToCompassIndex(90f));
        assertEquals("W", UiHudGlyphs.compassLabelForYaw(90f));
        assertEquals("\uE41C", UiHudGlyphs.compassGlyphForYaw(-270f));

        // Intercardinal diagonals
        assertEquals("NE", UiHudGlyphs.compassLabelForYaw(225f));
        assertEquals("SE", UiHudGlyphs.compassLabelForYaw(315f));
        assertEquals("SW", UiHudGlyphs.compassLabelForYaw(45f));
        assertEquals("NW", UiHudGlyphs.compassLabelForYaw(135f));

        // Wrap-around near North boundary (179° and -179°)
        assertEquals("N", UiHudGlyphs.compassLabelForYaw(179f));
        assertEquals("N", UiHudGlyphs.compassLabelForYaw(-179f));
    }

    @Test
    void worldTimeAndWeatherIconsResolveCleanly() {
        assertEquals("06:00", UiHudGlyphs.formatWorldTime(0L));
        assertEquals("12:00", UiHudGlyphs.formatWorldTime(6000L));
        assertEquals("18:00", UiHudGlyphs.formatWorldTime(12000L));
        assertEquals("00:00", UiHudGlyphs.formatWorldTime(18000L));
        assertEquals("12:30", UiHudGlyphs.formatWorldTime(6500L));

        assertEquals(UiHudGlyphs.ICON_SUN, UiHudGlyphs.resolveWeatherIconGlyph(6000L, false, false));
        assertEquals(UiHudGlyphs.ICON_MOON, UiHudGlyphs.resolveWeatherIconGlyph(18000L, false, false));
        assertEquals(UiHudGlyphs.ICON_RAIN, UiHudGlyphs.resolveWeatherIconGlyph(6000L, true, false));
        assertEquals(UiHudGlyphs.ICON_STORM, UiHudGlyphs.resolveWeatherIconGlyph(6000L, true, true));
    }

    @Test
    void paintedMenuTitlesRenderGlyphForJavaPackAndCleanFallbackForBedrock() {
        Component packTitle = UiHudGlyphs.buildPaintedMenuTitle("hub", "<#1e293b><bold>Menu Utama</bold></#1e293b>", true);
        String packPlain = PlainTextComponentSerializer.plainText().serialize(packTitle);
        assertEquals(UiHudGlyphs.SHIFT_NEG_8 + UiHudGlyphs.MENU_HUB_27, packPlain);
        assertEquals(UiHudGlyphs.FONT_UI_HUD, packTitle.font());

        Component bedrockTitle = UiHudGlyphs.buildPaintedMenuTitle("hub", "<#1e293b><bold>Menu Utama</bold></#1e293b>", false);
        String bedrockPlain = PlainTextComponentSerializer.plainText().serialize(bedrockTitle);
        assertEquals("Menu Utama", bedrockPlain);
        assertFalse(bedrockPlain.contains(UiHudGlyphs.MENU_HUB_27), "Bedrock fallback must never emit PUA menu glyph");

        // All 8 painted menus resolve cleanly
        assertEquals(UiHudGlyphs.MENU_KINGDOM_45, UiHudGlyphs.resolveMenuGlyph("kingdom"));
        assertEquals(UiHudGlyphs.MENU_DAILY_27, UiHudGlyphs.resolveMenuGlyph("daily"));
        assertEquals(UiHudGlyphs.MENU_SCALES_45, UiHudGlyphs.resolveMenuGlyph("scales"));
        assertEquals(UiHudGlyphs.MENU_COSMETICS_54, UiHudGlyphs.resolveMenuGlyph("cosmetics"));
        assertEquals(UiHudGlyphs.MENU_BATTLEPASS_45, UiHudGlyphs.resolveMenuGlyph("battlepass"));
        assertEquals(UiHudGlyphs.MENU_HUD_27, UiHudGlyphs.resolveMenuGlyph("hud"));
        assertEquals(UiHudGlyphs.MENU_EMOJI_27, UiHudGlyphs.resolveMenuGlyph("emoji"));
        assertEquals(UiHudGlyphs.MENU_BP_REWARDS_54, UiHudGlyphs.resolveMenuGlyph("bp_rewards"));
        assertEquals(UiHudGlyphs.MENU_BP_QUESTS_36, UiHudGlyphs.resolveMenuGlyph("bp_quests"));
        assertEquals("\uE450", UiHudGlyphs.MENU_FISH_HUB_54);
        assertEquals("\uE451", UiHudGlyphs.MENU_FISH_SKILLS_36);
        assertEquals("\uE452", UiHudGlyphs.MENU_FISH_DELIVERY_36);
        assertEquals("\uE453", UiHudGlyphs.MENU_FISH_GEAR_45);
        assertEquals("\uE454", UiHudGlyphs.MENU_FISH_TRAP_36);
        assertEquals(UiHudGlyphs.MENU_FISH_HUB_54, UiHudGlyphs.resolveMenuGlyph("fish_hub"));
        assertEquals(UiHudGlyphs.MENU_FISH_SKILLS_36, UiHudGlyphs.resolveMenuGlyph("fish_skills"));
        assertEquals(UiHudGlyphs.MENU_FISH_DELIVERY_36, UiHudGlyphs.resolveMenuGlyph("fish_delivery"));
        assertEquals(UiHudGlyphs.MENU_FISH_GEAR_45, UiHudGlyphs.resolveMenuGlyph("fish_gear"));
        assertEquals(UiHudGlyphs.MENU_FISH_TRAP_36, UiHudGlyphs.resolveMenuGlyph("fish_trap"));
        String fishBedrock = PlainTextComponentSerializer.plainText().serialize(
                UiHudGlyphs.buildPaintedMenuTitle("fish_hub", "<aqua><bold>Hub Memancing</bold></aqua>", false));
        assertEquals("Hub Memancing", fishBedrock);
        assertFalse(fishBedrock.contains(UiHudGlyphs.MENU_FISH_HUB_54), "Bedrock fallback must never emit V5.9 fishing PUA glyph");
        assertEquals(9910, UiHudGlyphs.BP_ICON_QUESTBOOK);
        assertEquals(9917, UiHudGlyphs.BP_ICON_UNLOCK);
    }

    @Test
    void hudPreferenceStorePersistsAndReloadsCleanly(@TempDir Path tempDir) {
        File yamlFile = tempDir.resolve("hud-preferences.yml").toFile();
        UUID playerUuid = UUID.randomUUID();

        HudPreferenceStore store1 = new HudPreferenceStore(yamlFile);
        HudPreferenceStore.Prefs prefs = store1.get(playerUuid);
        assertTrue(prefs.isCompassEnabled());
        assertFalse(prefs.isMinimalMode());

        prefs.setCompassEnabled(false);
        prefs.setChatEmojiEnabled(false);
        prefs.setCurrencyIconsEnabled(false);
        store1.saveSync();

        HudPreferenceStore store2 = new HudPreferenceStore(yamlFile);
        HudPreferenceStore.Prefs reloaded = store2.get(playerUuid);
        assertFalse(reloaded.isCompassEnabled());
        assertFalse(reloaded.isChatEmojiEnabled());
        assertFalse(reloaded.isCurrencyIconsEnabled());
        assertTrue(reloaded.isClockEnabled());

        reloaded.setMinimalMode(true);
        assertTrue(reloaded.isMinimalMode());
        assertFalse(reloaded.hasTopBarEnabled());
    }

    @Test
    void regionBannersResolveAllSevenZonesWithoutNull() {
        assertEquals(UiHudGlyphs.BANNER_ZENITHAR, UiHudGlyphs.resolveRegionBannerGlyph("zenithar"));
        assertEquals(UiHudGlyphs.BANNER_SOLTERRA, UiHudGlyphs.resolveRegionBannerGlyph("SOLTERRA"));
        assertEquals(UiHudGlyphs.BANNER_SYLVAMOOR, UiHudGlyphs.resolveRegionBannerGlyph("Sylvamoor"));
        assertEquals(UiHudGlyphs.BANNER_SIONS, UiHudGlyphs.resolveRegionBannerGlyph("sions"));
        assertEquals(UiHudGlyphs.BANNER_LOBBY, UiHudGlyphs.resolveRegionBannerGlyph("lobby"));
        assertEquals(UiHudGlyphs.BANNER_FISHING, UiHudGlyphs.resolveRegionBannerGlyph("fishing"));
        assertEquals(UiHudGlyphs.BANNER_BOSS, UiHudGlyphs.resolveRegionBannerGlyph("boss"));
        assertNull(UiHudGlyphs.resolveRegionBannerGlyph("unknown_zone"));
    }

    @Test
    void topBarAsciiTextNeverInheritsUiHudFont() {
        ApexsionsHudManager hud = new ApexsionsHudManager(
                org.mockito.Mockito.mock(com.apexsions.core.ApexsionsCorePlugin.class),
                new HudPreferenceStore(new File(System.getProperty("java.io.tmpdir"), "hud-font-test.yml"))
        );
        HudPreferenceStore.Prefs prefs = new HudPreferenceStore.Prefs();
        Component bar = hud.buildTopBarComponent(
                true, prefs, 180f, 6500L, false, false,
                new ApexsionsHudManager.ZoneInfo("LOBBY", "Lobby Apexsions", "#f5c542")
        );
        // Walk component tree and assert every ASCII text node does NOT inherit apexsions:ui_hud font!
        assertAsciiNeverUsesUiHudFont(bar, null);
    }

    private void assertAsciiNeverUsesUiHudFont(Component comp, net.kyori.adventure.key.Key inheritedFont) {
        net.kyori.adventure.key.Key effective = comp.font() != null ? comp.font() : inheritedFont;
        if (comp instanceof net.kyori.adventure.text.TextComponent tc) {
            String content = tc.content();
            if (!content.isBlank() && content.chars().anyMatch(c -> c >= 0x21 && c <= 0x7E)) {
                assertNotEquals(UiHudGlyphs.FONT_UI_HUD, effective,
                        "Readable ASCII HUD text must NOT inherit apexsions:ui_hud font: '" + content + "'");
            }
        }
        for (Component child : comp.children()) {
            assertAsciiNeverUsesUiHudFont(child, effective);
        }
    }
}
