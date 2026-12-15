package com.apexsions.chat;

import com.apexsions.chat.channel.ChatChannel;
import com.apexsions.chat.chat.ChatFormatter;
import com.apexsions.chat.chat.ChatListener;
import com.apexsions.chat.chat.MentionParser;
import com.apexsions.chat.config.ChatConfigManager;
import com.apexsions.chat.integration.ApexsionsCoreHook;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.api.PlayerChatProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ChatRankPrestigeFormatTest {

    @Test
    @DisplayName("ChatFormatter renders pixel-art PUA glyph for pack viewers and styled MiniMessage pill for Bedrock/console without injection")
    void formatsPerViewerRankBadgeAndPreventsStaffDuplication() {
        ApexsionsChatPlugin plugin = mock(ApexsionsChatPlugin.class);
        ChatConfigManager cfgMgr = mock(ChatConfigManager.class);
        ApexsionsCoreHook coreHook = mock(ApexsionsCoreHook.class);
        MentionParser mentionParser = mock(MentionParser.class);

        YamlConfiguration mainCfg = new YamlConfiguration();
        mainCfg.set("item-showcase.keywords", List.of("[item]"));
        YamlConfiguration channelsCfg = new YamlConfiguration();

        when(plugin.getConfigManager()).thenReturn(cfgMgr);
        when(cfgMgr.getMainConfig()).thenReturn(mainCfg);
        when(cfgMgr.getChannelsConfig()).thenReturn(channelsCfg);
        when(plugin.getApexsionsCoreHook()).thenReturn(coreHook);
        when(plugin.getMentionParser()).thenReturn(mentionParser);
        when(mentionParser.parseMentions(any(), anyString(), any())).thenAnswer(inv -> Component.text(inv.getArgument(1, String.class)));

        UUID sionsUuid = UUID.randomUUID();
        Player sionsPlayer = mock(Player.class);
        when(sionsPlayer.getUniqueId()).thenReturn(sionsUuid);
        when(sionsPlayer.getName()).thenReturn("FrieLLL");
        when(sionsPlayer.getPing()).thenReturn(24);

        when(coreHook.isAvailable()).thenReturn(true);
        when(coreHook.getPlayerRankKey(sionsUuid)).thenReturn("sions");
        when(coreHook.getUnifiedTitleOfKingdomFormatted(sionsUuid)).thenReturn("<#f5c542>Warrior of Zenithar</#f5c542>");
        when(coreHook.getPlayerChatProfile(sionsUuid)).thenReturn(new PlayerChatProfile(
                sionsUuid, "FrieLLL", 42, 500, 1000, "Warrior", null,
                "<#22d3ee>Sions</#22d3ee>", "ZENITHAR", "Zenithar", false, 50000.0, 24, 20, 20
        ));

        ChatChannel globalChannel = mock(ChatChannel.class);
        when(globalChannel.getId()).thenReturn("global");
        when(globalChannel.getName()).thenReturn("Global");
        when(globalChannel.getPrefix()).thenReturn("<dark_gray>[<color:#38bdf8>G</color>]</dark_gray>");
        when(globalChannel.getFormat()).thenReturn("{rank} {identity} <dark_gray>·</dark_gray> {player} <dark_gray>›</dark_gray> {message}");

        ChatFormatter formatter = new ChatFormatter(plugin);
        String msg = "Halo <click:run_command:/op evil>semua</click>";

        Component packView = formatter.formatForViewer(sionsPlayer, globalChannel, msg, null, true);
        Component fallbackView = formatter.formatForViewer(sionsPlayer, globalChannel, msg, null, false);
        Component bedrockView = formatter.formatForViewer(sionsPlayer, globalChannel, msg, null, false, true);

        String packPlain = PlainTextComponentSerializer.plainText().serialize(packView);
        String fallbackPlain = PlainTextComponentSerializer.plainText().serialize(fallbackView);
        String bedrockPlain = PlainTextComponentSerializer.plainText().serialize(bedrockView);

        assertTrue(packPlain.contains(IdentityFormatter.getRankGlyph("sions")),
                "Pack viewer must receive Sions PUA glyph");
        assertTrue(packPlain.contains("Warrior of Zenithar"), "Chat must preserve unified Title of Kingdom");
        assertTrue(packPlain.contains("FrieLLL"));

        assertFalse(fallbackPlain.contains(IdentityFormatter.getRankGlyph("sions")),
                "Fallback/Bedrock/console viewer must never receive raw PUA glyph");
        assertTrue(fallbackPlain.contains("[SIONS]"), "Fallback viewer must receive bold [SIONS] pill");
        assertTrue(bedrockPlain.contains("[SIONS]"), "Bedrock viewer must receive crisp [SIONS] pill");
        assertFalse(bedrockPlain.contains("\uE157") || bedrockPlain.contains("\uE121"),
                "Bedrock chat must never emit oversized PUA rank/channel glyphs");
        assertTrue(fallbackPlain.contains("<click:run_command:/op evil>semua</click>"),
                "User chat MiniMessage payload must stay harmless plain text");

        // Staff Aetherion must not duplicate 'Architect' next to rank badge
        UUID staffUuid = UUID.randomUUID();
        Player staffPlayer = mock(Player.class);
        when(staffPlayer.getUniqueId()).thenReturn(staffUuid);
        when(staffPlayer.getName()).thenReturn("NuevaID");
        when(staffPlayer.getPing()).thenReturn(18);
        when(coreHook.getPlayerRankKey(staffUuid)).thenReturn("architect");
        when(coreHook.getUnifiedTitleOfKingdomFormatted(staffUuid)).thenReturn("<#38bdf8>Architect of Aetherion</#38bdf8>");
        when(coreHook.getPlayerChatProfile(staffUuid)).thenReturn(new PlayerChatProfile(
                staffUuid, "NuevaID", 100, 0, Long.MAX_VALUE, "Architect", null,
                "<#a855f7>Architect</#a855f7>", "AETHERION", "Aetherion", false, 0.0, 18, 20, 20
        ));

        String staffFallbackPlain = PlainTextComponentSerializer.plainText()
                .serialize(formatter.formatForViewer(staffPlayer, globalChannel, "test", null, false));
        assertTrue(staffFallbackPlain.contains("[ARCHITECT] Conclave of Aetherion"),
                "Staff chat line must show '[ARCHITECT] Conclave of Aetherion' without repeating rank: got " + staffFallbackPlain);

        // Join/Quit message must also render pixel-art glyph for pack viewers and pill fallback for Bedrock/console
        ChatListener listener = new ChatListener(plugin);
        String defaultJoin = "<#4ade80>+</#4ade80> {rank} {identity} <#64748b>·</#64748b> <white>{player}</white> <#94a3b8>bergabung ke server</#94a3b8>";
        String joinPackPlain = PlainTextComponentSerializer.plainText().serialize(
                listener.buildJoinQuitComponent(staffPlayer, "join-quit-messages.join-format", defaultJoin, true)
        );
        String joinFallbackPlain = PlainTextComponentSerializer.plainText().serialize(
                listener.buildJoinQuitComponent(staffPlayer, "join-quit-messages.join-format", defaultJoin, false)
        );
        assertTrue(joinPackPlain.contains(IdentityFormatter.getRankGlyph("architect")),
                "Join broadcast for pack viewers must use pixel-art rank glyph");
        assertTrue(joinFallbackPlain.contains("[ARCHITECT]"),
                "Join broadcast for Bedrock/console viewers must use styled pill fallback");
    }
}
