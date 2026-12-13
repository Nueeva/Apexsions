package com.apexsions.core.api;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.security.BedrockIdentityGuardListener;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class IdentityAndAuthGuardTest {

    @Test
    @DisplayName("IdentityFormatter builds clean '{Title} of {Kingdom}' without duplication or emoji clutter")
    void formatsUnifiedTitleOfKingdom() {
        assertEquals(
                "Warrior of Zenithar",
                IdentityFormatter.formatTitleOfKingdomPlain("Warrior", "ZENITHAR", "Zenithar", "wanderer", false)
        );
        assertEquals(
                "<#f5c542>Warrior of Zenithar</#f5c542>",
                IdentityFormatter.formatTitleOfKingdomMiniMessage("<yellow>⚡ Warrior ⚡</yellow>", "ZENITHAR", "Zenithar", "sions", false)
        );
        // Never duplicate kingdom name if title already includes it
        assertEquals(
                "Monarch of Solterra",
                IdentityFormatter.formatTitleOfKingdomPlain("Monarch of Solterra", "SOLTERRA", "Solterra", "emperor", true)
        );
        // Admin/staff in a mortal kingdom renders that kingdom's title cleanly
        assertEquals(
                "Warrior of Zenithar",
                IdentityFormatter.formatTitleOfKingdomPlain("Warrior", "ZENITHAR", "Zenithar", "architect", false)
        );
        // Unpledged player
        assertEquals(
                "Novice",
                IdentityFormatter.formatTitleOfKingdomPlain("Novice", "NONE", "Belum Memilih", "wanderer", false)
        );
    }

    @Test
    @DisplayName("Nameplate lines show Level upfront in gold + Title of Kingdom on Line 1 and Rank + Name on Line 2")
    void formatsNameplateLines() {
        String playerLine1 = IdentityFormatter.formatNameplateLine1MiniMessage("Warrior", "ZENITHAR", "Zenithar", 42, false);
        assertEquals("<#f5c542>Lv. 42</#f5c542> <#94a3b8>·</#94a3b8> <#f5c542>Warrior of Zenithar</#f5c542>", playerLine1);

        String unpledgedLine1 = IdentityFormatter.formatNameplateLine1MiniMessage("Novice", "NONE", "Belum Memilih", 1, false);
        assertEquals("<#f5c542>Lv. 1</#f5c542> <#94a3b8>·</#94a3b8> <#94a3b8>Novice</#94a3b8>", unpledgedLine1);

        String rankPrefix = IdentityFormatter.formatNameplateRankPrefixMiniMessage("sions");
        assertEquals("<#22d3ee><bold>Sions</bold></#22d3ee> <#94a3b8>·</#94a3b8> ", rankPrefix);
    }

    @Test
    @DisplayName("BedrockIdentityGuard blocks non-Floodgate Java players using Bedrock '.' prefix or invalid chars")
    void blocksJavaSpoofingBedrockPrefix() {
        ApexsionsCorePlugin plugin = mock(ApexsionsCorePlugin.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("AuthGuardTest"));
        BedrockIdentityGuardListener guard = new BedrockIdentityGuardListener(plugin);

        // 1. Cracked/Java UUID trying to use Bedrock '.' prefix -> MUST KICK
        UUID javaOfflineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:.FrieLLL".getBytes());
        AsyncPlayerPreLoginEvent spoofEvent = mockPreLogin(".FrieLLL", javaOfflineUuid);
        guard.onPreLogin(spoofEvent);
        verify(spoofEvent).disallow(eq(AsyncPlayerPreLoginEvent.Result.KICK_OTHER), any(Component.class));

        // 2. Verified Floodgate UUID (MSB == 0) using Bedrock '.' prefix -> ALLOWED
        UUID floodgateUuid = new UUID(0L, 0x0009000001234567L);
        AsyncPlayerPreLoginEvent bedrockEvent = mockPreLogin(".FrieLLL", floodgateUuid);
        guard.onPreLogin(bedrockEvent);
        verify(bedrockEvent, never()).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));

        // 3. Normal valid Java player -> ALLOWED
        UUID normalJavaUuid = UUID.nameUUIDFromBytes("OfflinePlayer:FrieLLL".getBytes());
        AsyncPlayerPreLoginEvent javaEvent = mockPreLogin("FrieLLL", normalJavaUuid);
        guard.onPreLogin(javaEvent);
        verify(javaEvent, never()).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));

        // 4. Java player with spaces or illegal symbols -> MUST KICK
        AsyncPlayerPreLoginEvent invalidEvent = mockPreLogin("Bad Name!", normalJavaUuid);
        guard.onPreLogin(invalidEvent);
        verify(invalidEvent).disallow(eq(AsyncPlayerPreLoginEvent.Result.KICK_OTHER), any(Component.class));
    }

    private AsyncPlayerPreLoginEvent mockPreLogin(String name, UUID uuid) {
        AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
        when(event.getLoginResult()).thenReturn(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        when(event.getName()).thenReturn(name);
        when(event.getUniqueId()).thenReturn(uuid);
        return event;
    }
}
