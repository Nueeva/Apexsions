package com.apexsions.chat;

import com.apexsions.chat.channel.ChannelManager;
import com.apexsions.chat.channel.ChatChannel;
import com.apexsions.chat.chat.ChatListener;
import com.apexsions.chat.chat.MentionParser;
import com.apexsions.chat.command.ChannelCommand;
import com.apexsions.chat.config.ChatConfigManager;
import com.apexsions.chat.moderation.AdvertisementChecker;
import com.apexsions.chat.moderation.ModerationEngine;
import com.apexsions.chat.moderation.ModerationResult;
import com.apexsions.chat.moderation.ProfanityChecker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ChatSecurityAndChannelTest {

    private ApexsionsChatPlugin plugin;
    private ChatConfigManager configManager;
    private YamlConfiguration modConfig;
    private ModerationEngine engine;
    private Player normalPlayer;

    @BeforeEach
    void setUp() {
        plugin = mock(ApexsionsChatPlugin.class);
        configManager = mock(ChatConfigManager.class);
        modConfig = new YamlConfiguration();

        modConfig.set("general.bypass-for-op", false);
        modConfig.set("profanity.enabled", true);
        modConfig.set("profanity.action", "BLOCK");
        modConfig.set("profanity.banned-words", List.of("kontol", "babi", "fuck", "bitch"));
        modConfig.set("profanity.exceptions", List.of("pass", "compass", "grass", "title"));

        modConfig.set("advertising.enabled", true);
        modConfig.set("advertising.block-discord-invites", true);
        modConfig.set("advertising.block-ip-addresses", true);
        modConfig.set("advertising.block-domains", true);
        modConfig.set("advertising.whitelisted-domains", List.of("apexsions.com", "web.apexsions.com", "discord.gg/4HzntXKYXg"));

        modConfig.set("mentions.all.enabled", true);
        modConfig.set("mentions.all.cooldown-seconds", 60);

        when(plugin.getConfigManager()).thenReturn(configManager);
        when(configManager.getModerationConfig()).thenReturn(modConfig);

        engine = new ModerationEngine(plugin);
        when(plugin.getModerationEngine()).thenReturn(engine);

        normalPlayer = mock(Player.class);
        when(normalPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(normalPlayer.getName()).thenReturn("PlayerTest");
        when(normalPlayer.hasPermission(anyString())).thenReturn(false);
        when(normalPlayer.isOp()).thenReturn(false);
    }

    @Test
    void profanityBlocksExceptionBypassPayload() {
        ProfanityChecker checker = engine.getProfanityChecker();

        ModerationResult bypass1 = checker.check(normalPlayer, "pass kontol");
        assertTrue(bypass1.isBlocked(), "Exception word 'pass' must NOT exempt banned word 'kontol'");

        ModerationResult bypass2 = checker.check(normalPlayer, "grass f.u.c.k");
        assertTrue(bypass2.isBlocked(), "Exception word 'grass' must NOT exempt spaced profanity");

        ModerationResult clean = checker.check(normalPlayer, "Please pass me the compass on the grass");
        assertFalse(clean.isBlocked(), "Legitimate message with exception words must be allowed");
    }

    @Test
    void advertisementBlocksMultiDomainAndSubstringBypass() {
        AdvertisementChecker checker = engine.getAdvertisementChecker();

        assertTrue(checker.check(normalPlayer, "join apexsions.com dan evil-server.net").isBlocked(),
                "Whitelisted domain must NOT exempt a second non-whitelisted domain");
        assertTrue(checker.check(normalPlayer, "visit evilapexsions.com now").isBlocked(),
                "Lookalike substring domain must NOT bypass whitelist");
        assertTrue(checker.check(normalPlayer, "discord.gg/4HzntXKYXg discord.gg/fake999").isBlocked(),
                "Official Discord invite must NOT exempt a second unauthorized invite");
        assertTrue(checker.check(normalPlayer, "apexsions.com 192.168.1.50:25565").isBlocked(),
                "Whitelisted domain must NOT exempt a raw IP address");

        assertFalse(checker.check(normalPlayer, "buka web.apexsions.com/store sekarang").isBlocked());
        assertFalse(checker.check(normalPlayer, "main di apexsions.com").isBlocked());
        assertFalse(checker.check(normalPlayer, "join discord.gg/4HzntXKYXg").isBlocked());
    }

    @Test
    void staffAlertEscapesMiniMessageInjection() {
        String payload = "<click:run_command:/op evil><red>click me</red></click>";
        Component alert = engine.buildStaffAlertComponent(
                "<dark_gray>[<red>Moderasi</red>]</dark_gray> <yellow>{player}</yellow> <gray>({rule}):</gray> <color:#fca5a5>{message}</color>",
                "Hacker<bold>",
                "PROFANITY",
                payload
        );

        assertFalse(containsAnyClickEvent(alert), "Staff alert must NEVER contain clickable MiniMessage tags injected by player input");
        String plain = PlainTextComponentSerializer.plainText().serialize(alert);
        assertTrue(plain.contains("<click:run_command:/op evil>"), "Malicious tag should be preserved as harmless plain text");
    }

    @Test
    void directStaffCommandNeverCallsPlayerChatToGlobal() {
        ChannelManager channelManager = mock(ChannelManager.class);
        ChatListener chatListener = mock(ChatListener.class);
        ChatChannel staffChannel = mock(ChatChannel.class);
        Command cmd = mock(Command.class);

        when(plugin.getChannelManager()).thenReturn(channelManager);
        when(plugin.getChatListener()).thenReturn(chatListener);
        when(channelManager.getChannel("staff")).thenReturn(Optional.of(staffChannel));
        when(cmd.getName()).thenReturn("staffchat");

        ChannelCommand executor = new ChannelCommand(plugin);
        executor.onCommand(normalPlayer, cmd, "sc", new String[]{"rahasia", "staf"});

        verify(chatListener, times(1)).dispatchDirectChannelMessage(normalPlayer, staffChannel, "rahasia staf");
        verify(normalPlayer, never()).chat(anyString());
    }

    @Test
    void mentionAllRequiresExplicitPermission() {
        MentionParser parser = new MentionParser(plugin);
        assertFalse(parser.canUseAllMention(normalPlayer), "Regular players without permission must not use @all");

        Player staff = mock(Player.class);
        when(staff.getUniqueId()).thenReturn(UUID.randomUUID());
        when(staff.hasPermission("apexsionschat.mention.all")).thenReturn(true);
        when(staff.hasPermission("apexsionschat.admin")).thenReturn(false);
        assertTrue(parser.canUseAllMention(staff), "Staff with apexsionschat.mention.all must be allowed");
    }

    private boolean containsAnyClickEvent(Component component) {
        if (component.clickEvent() != null) return true;
        for (Component child : component.children()) {
            if (containsAnyClickEvent(child)) return true;
        }
        return false;
    }
}
