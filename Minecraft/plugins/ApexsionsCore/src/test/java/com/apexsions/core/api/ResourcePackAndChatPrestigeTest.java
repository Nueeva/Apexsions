package com.apexsions.core.api;

import com.apexsions.core.resourcepack.ResourcePackTracker;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResourcePackAndChatPrestigeTest {

    @Test
    @DisplayName("ResourcePackTracker enables glyphs only for Java players with SUCCESSFULLY_LOADED pack and never for Bedrock")
    void tracksJavaPackStatusAndExemptsBedrock() {
        ResourcePackTracker tracker = new ResourcePackTracker();

        UUID javaUuid = UUID.randomUUID();
        Player javaPlayer = mock(Player.class);
        when(javaPlayer.getUniqueId()).thenReturn(javaUuid);

        assertFalse(tracker.hasLoadedPack(javaUuid), "Unconfirmed Java player must default to fallback");

        PlayerResourcePackStatusEvent loaded = mock(PlayerResourcePackStatusEvent.class);
        when(loaded.getPlayer()).thenReturn(javaPlayer);
        when(loaded.getStatus()).thenReturn(PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED);
        tracker.onResourcePackStatus(loaded);
        assertTrue(tracker.hasLoadedPack(javaUuid), "Loaded Java player must receive pixel-art glyphs");

        PlayerResourcePackStatusEvent declined = mock(PlayerResourcePackStatusEvent.class);
        when(declined.getPlayer()).thenReturn(javaPlayer);
        when(declined.getStatus()).thenReturn(PlayerResourcePackStatusEvent.Status.DECLINED);
        tracker.onResourcePackStatus(declined);
        assertFalse(tracker.hasLoadedPack(javaUuid), "Declined player must fall back to MiniMessage pill");

        tracker.onResourcePackStatus(loaded);
        assertTrue(tracker.hasLoadedPack(javaUuid));
        PlayerQuitEvent quit = mock(PlayerQuitEvent.class);
        when(quit.getPlayer()).thenReturn(javaPlayer);
        tracker.onPlayerQuit(quit);
        assertFalse(tracker.hasLoadedPack(javaUuid), "Quit must clear cached pack state");

        // Bedrock / Floodgate UUID (MSB == 0) must NEVER receive Java PUA bitmap glyphs
        UUID bedrockUuid = new UUID(0L, 0x0009000012345678L);
        Player bedrockPlayer = mock(Player.class);
        when(bedrockPlayer.getUniqueId()).thenReturn(bedrockUuid);
        PlayerResourcePackStatusEvent bedrockLoaded = mock(PlayerResourcePackStatusEvent.class);
        when(bedrockLoaded.getPlayer()).thenReturn(bedrockPlayer);
        when(bedrockLoaded.getStatus()).thenReturn(PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED);
        tracker.onResourcePackStatus(bedrockLoaded);
        assertFalse(tracker.hasLoadedPack(bedrockUuid), "Bedrock player must use MiniMessage fallback instead of Java PUA glyphs");
    }

    @Test
    @DisplayName("All 12 ranks map to unique PUA glyphs and tiered MiniMessage prestige styling")
    void rankGlyphsUniqueAndTieredPrestige() {
        List<String> ranks = List.of(
                "ancestor", "architect", "overseer", "duke", "warden", "herald",
                "sions", "emperor", "sovereign", "archon", "ascendant", "wanderer"
        );
        Set<String> seenGlyphs = new HashSet<>();
        for (String rank : ranks) {
            String glyph = IdentityFormatter.getRankGlyph(rank);
            assertEquals(1, glyph.length(), "Each rank glyph must be a single BMP PUA char: " + rank);
            assertTrue(seenGlyphs.add(glyph), "Duplicate PUA glyph detected for rank: " + rank);
            assertEquals("<white>" + glyph + "</white>", IdentityFormatter.formatRankBadgeForViewer(rank, true));
            assertFalse(IdentityFormatter.formatRankBadgeForViewer(rank, false).contains(glyph),
                    "Fallback pill must never contain raw PUA glyph");
        }

        // Prestige hierarchy check: Sovereign+ & Staff stand out over Ascendant/Archon and Wanderer
        assertEquals("#ffffff", IdentityFormatter.getChatMessageColorHex("ancestor"));
        assertEquals("#ec4899", IdentityFormatter.getRankHex("duke"));
        assertEquals(95, IdentityFormatter.getRankWeight("duke"));
        assertEquals("\uE10C", IdentityFormatter.getRankGlyph("duke"));
        assertEquals("#ffffff", IdentityFormatter.getChatMessageColorHex("sions"));
        assertEquals("#ffffff", IdentityFormatter.getChatMessageColorHex("sovereign"));
        assertEquals("#f1f5f9", IdentityFormatter.getChatMessageColorHex("archon"));
        assertEquals("#f1f5f9", IdentityFormatter.getChatMessageColorHex("ascendant"));
        assertEquals("#cbd5e1", IdentityFormatter.getChatMessageColorHex("wanderer"));

        assertTrue(IdentityFormatter.formatRankPillFallbackMiniMessage("sions").contains("<bold>SIONS</bold>"));
        assertEquals("<#64748b>[Wanderer]</#64748b>", IdentityFormatter.formatRankPillFallbackMiniMessage("wanderer"));

        // Bedrock viewers must always receive clean MiniMessage pills (never oversized multi-tile PUA \uE140..\uE17F)
        String bedrockAncestor = IdentityFormatter.formatRankBadgeForViewer("ancestor", false, true);
        assertTrue(bedrockAncestor.contains("<bold>ANCESTOR</bold>"), "Bedrock rank badge must use clean styled pill");
        assertFalse(bedrockAncestor.contains("\uE140"), "Bedrock rank badge must never emit giant multi-tile PUA glyphs");
        String bedrockNameplate = IdentityFormatter.formatNameplateRankPrefixMiniMessage("ancestor", false, true);
        assertTrue(bedrockNameplate.contains("Ancestor"), "Bedrock nameplate must use crisp styled text rank");
        assertFalse(bedrockNameplate.contains("\uE140"), "Bedrock nameplate must never emit giant PUA billboard glyphs");

        // Staff chat identity avoids repeating rank name next to [ARCHITECT] badge
        assertEquals(
                "<#38bdf8>Conclave of Aetherion</#38bdf8>",
                IdentityFormatter.formatChatIdentityMiniMessage("Novice", "AETHERION", "Aetherion", "architect", false)
        );
        assertEquals(
                "<#f5c542>Warrior of Zenithar</#f5c542>",
                IdentityFormatter.formatChatIdentityMiniMessage("Warrior", "ZENITHAR", "Zenithar", "sions", false)
        );
    }

    @Test
    @DisplayName("ResourcePackTracker detects Paper Configuration-phase required server.properties pack on PlayerJoinEvent")
    void detectsConfigurationPhaseRequiredServerPackOnJoin() {
        ResourcePackTracker tracker = new ResourcePackTracker();
        UUID javaUuid = UUID.randomUUID();
        UUID bedrockUuid = new UUID(0L, 0x0009000087654321L);

        Player javaPlayer = mock(Player.class);
        when(javaPlayer.getUniqueId()).thenReturn(javaUuid);
        when(javaPlayer.getResourcePackStatus()).thenReturn(null);

        Player bedrockPlayer = mock(Player.class);
        when(bedrockPlayer.getUniqueId()).thenReturn(bedrockUuid);
        when(bedrockPlayer.getResourcePackStatus()).thenReturn(PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED);

        Server server = mock(Server.class);
        when(server.isResourcePackRequired()).thenReturn(true);
        when(server.getResourcePack()).thenReturn("https://web.apexsions.com/pack/apexsions-rp.zip");
        when(server.getPlayer(javaUuid)).thenReturn(javaPlayer);
        when(server.getPlayer(bedrockUuid)).thenReturn(bedrockPlayer);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServer).thenReturn(server);

            PlayerJoinEvent joinJava = mock(PlayerJoinEvent.class);
            when(joinJava.getPlayer()).thenReturn(javaPlayer);
            tracker.onPlayerJoin(joinJava);
            assertTrue(tracker.hasLoadedPack(javaUuid),
                    "Java player joining server with require-resource-pack=true must immediately receive pixel-art glyphs");

            PlayerJoinEvent joinBedrock = mock(PlayerJoinEvent.class);
            when(joinBedrock.getPlayer()).thenReturn(bedrockPlayer);
            tracker.onPlayerJoin(joinBedrock);
            assertFalse(tracker.hasLoadedPack(bedrockUuid),
                    "Bedrock player must never receive Java PUA glyphs even when require-resource-pack=true");

            // Explicit decline overrides required-pack assumption
            PlayerResourcePackStatusEvent declined = mock(PlayerResourcePackStatusEvent.class);
            when(declined.getPlayer()).thenReturn(javaPlayer);
            when(declined.getStatus()).thenReturn(PlayerResourcePackStatusEvent.Status.DECLINED);
            tracker.onResourcePackStatus(declined);
            assertFalse(tracker.hasLoadedPack(javaUuid),
                    "Explicit DECLINED status must permanently switch player to MiniMessage fallback until reload/rejoin");
        }
    }

    @Test
    @DisplayName("Bedrock PlayerResolver prioritizes exact raw username (.FrieLLL vs FrieLLL)")
    void playerResolverExactRawMatchBeatsStrippedMatch() {
        Player javaPlayer = mock(Player.class);
        when(javaPlayer.getName()).thenReturn("FrieLLL");
        when(javaPlayer.isOnline()).thenReturn(true);

        Player bedrockPlayer = mock(Player.class);
        when(bedrockPlayer.getName()).thenReturn(".FrieLLL");
        when(bedrockPlayer.isOnline()).thenReturn(true);

        List<Player> online = List.of(javaPlayer, bedrockPlayer);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(online);

            assertEquals(bedrockPlayer, com.apexsions.core.util.PlayerResolver.resolveOnline(".FrieLLL"));
            assertEquals(javaPlayer, com.apexsions.core.util.PlayerResolver.resolveOnline("FrieLLL"));
        }
    }

    @Test
    @DisplayName("Bedrock combat actionbar uses compact text with zero wing tofu emoji")
    void bedrockCombatHudAndNameplateCleanFallback() {
        String wingReady = com.apexsions.core.ui.CombatHudService.formatWingCooldownMiniMessage("Zero Wings", 0.0);
        assertFalse(wingReady.contains("\uD83E\uDEBD"), "Wing cooldown must not emit Unicode 15 wing emoji");
        assertTrue(wingReady.contains("[Sayap]"));

        String bedrockBar = com.apexsions.core.ui.CombatHudService.formatBedrockCombatBar(2, "Judgment Cut", 4.5);
        assertTrue(bedrockBar.contains("Kombo 2/3"));
        assertFalse(bedrockBar.contains("█"));
        assertFalse(bedrockBar.contains("Shift+Kanan"));

        String solidLine = IdentityFormatter.formatNameplateLine1MiniMessage("Novice", "ZENITHAR", "Zenithar", 85, false);
        assertFalse(solidLine.contains("<gradient"), "Bedrock nameplate fallback must avoid per-char gradient tags");
    }
}
