package com.apexsions.chat.chat;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.channel.ChatChannel;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.api.PlayerChatProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ChatFormatter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChatFormatter(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    public Component format(Player player, ChatChannel channel, String rawMessage) {
        return formatForViewer(player, channel, rawMessage, null, false);
    }

    public Component format(Player player, ChatChannel channel, String rawMessage, ItemStack heldItemSnapshot) {
        return formatForViewer(player, channel, rawMessage, heldItemSnapshot, false);
    }

    /**
     * Renders a chat message tailored to whether the viewing client has the custom Apexsions-RP
     * resource pack loaded. Java clients with the pack see pixel-art rank/channel badges;
     * Bedrock, console, Discord bridges, and pack-less clients receive styled MiniMessage pills.
     */
    public Component formatForViewer(
            Player player,
            ChatChannel channel,
            String rawMessage,
            ItemStack heldItemSnapshot,
            boolean viewerHasPack
    ) {
        return formatForViewer(player, channel, rawMessage, heldItemSnapshot, viewerHasPack, false);
    }

    public Component formatForViewer(
            Player player,
            ChatChannel channel,
            String rawMessage,
            ItemStack heldItemSnapshot,
            boolean viewerHasPack,
            boolean viewerIsBedrock
    ) {
        return formatForViewer(player, channel, rawMessage, heldItemSnapshot, viewerHasPack, viewerIsBedrock, viewerHasPack && !viewerIsBedrock);
    }

    public Component formatForViewer(
            Player player,
            ChatChannel channel,
            String rawMessage,
            ItemStack heldItemSnapshot,
            boolean viewerHasPack,
            boolean viewerIsBedrock,
            boolean usePixelEmojis
    ) {
        UUID uuid = player.getUniqueId();

        boolean coreAvailable = plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable();
        PlayerChatProfile profile = coreAvailable ? plugin.getApexsionsCoreHook().getPlayerChatProfile(uuid) : null;

        String rawTitle = profile != null && profile.activeTitle() != null
                ? profile.activeTitle()
                : (profile != null ? profile.levelTitle() : "Wanderer");
        String rankKey = resolveRankKey(player, uuid, coreAvailable);
        String rankBadge = IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, viewerIsBedrock);
        String channelPrefix = IdentityFormatter.formatChannelPrefixForViewer(channel.getId(), channel.getPrefix(), viewerHasPack && !viewerIsBedrock);
        int level = profile != null ? profile.level() : 1;
        String regionKey = profile != null ? profile.kingdomKey() : "NONE";
        String kingdomTag = getKingdomTag(regionKey);

        String chatIdentityFormatted = IdentityFormatter.formatChatIdentityMiniMessage(
                rawTitle,
                regionKey,
                profile != null ? profile.kingdomDisplayName() : null,
                rankKey,
                profile != null && profile.isMonarch()
        );
        String hoverIdentityFormatted = coreAvailable
                ? plugin.getApexsionsCoreHook().getUnifiedTitleOfKingdomFormatted(uuid)
                : IdentityFormatter.formatTitleOfKingdomMiniMessage(
                        rawTitle,
                        regionKey,
                        profile != null ? profile.kingdomDisplayName() : null,
                        rankKey,
                        profile != null && profile.isMonarch()
                );

        Component playerComponent = buildInteractivePlayerComponent(player, profile, rankKey, hoverIdentityFormatted, viewerHasPack && !viewerIsBedrock);
        Component rawMessageComponent = buildMessageComponent(player, rawMessage, heldItemSnapshot, usePixelEmojis);
        Component styledMessageComponent = "global".equalsIgnoreCase(channel.getId())
                ? miniMessage.deserialize(
                        "<" + IdentityFormatter.getChatMessageColorHex(rankKey) + "><msg></" + IdentityFormatter.getChatMessageColorHex(rankKey) + ">",
                        Placeholder.component("msg", rawMessageComponent)
                )
                : rawMessageComponent;

        String template = channel.getFormat()
                .replace("{channel_prefix}", "<channel_prefix>")
                .replace("{channel_name}", "<channel_name>")
                .replace("{identity}", "<identity>")
                .replace("{level}", "<level>")
                .replace("{title}", "<title>")
                .replace("{rank}", "<rank>")
                .replace("{kingdom}", "<kingdom>")
                .replace("{player}", "<player>")
                .replace("{message}", "<message>");

        return miniMessage.deserialize(
                template,
                Placeholder.parsed("channel_prefix", channelPrefix),
                Placeholder.parsed("channel_name", channel.getName()),
                Placeholder.parsed("identity", chatIdentityFormatted),
                Placeholder.unparsed("level", String.valueOf(level)),
                Placeholder.parsed("title", rawTitle),
                Placeholder.parsed("rank", rankBadge),
                Placeholder.parsed("kingdom", kingdomTag),
                Placeholder.component("player", playerComponent),
                Placeholder.component("message", styledMessageComponent)
        );
    }

    private String resolveRankKey(Player player, UUID uuid, boolean coreAvailable) {
        if (coreAvailable) {
            String key = plugin.getApexsionsCoreHook().getPlayerRankKey(uuid);
            if (key != null && !key.isBlank()) {
                return key;
            }
        }
        if (plugin.getLuckPermsHook() != null) {
            return plugin.getLuckPermsHook().getPlayerRankKey(player);
        }
        return player.isOp() ? "ancestor" : "wanderer";
    }

    private Component buildInteractivePlayerComponent(Player player, PlayerChatProfile profile, String rankKey, String identityFormatted, boolean viewerHasPack) {
        String pName = profile != null && profile.playerName() != null ? profile.playerName() : player.getName();
        int level = profile != null ? profile.level() : 1;
        long xp = profile != null ? profile.xp() : 0;
        long reqXp = profile != null ? profile.requiredNextXp() : 1000;
        int ping = profile != null ? profile.ping() : player.getPing();
        String rankBadge = IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack);

        var nickData = plugin.getNicknameService() != null ? plugin.getNicknameService().getNicknameData(player.getUniqueId()) : null;
        boolean hasNick = nickData != null && nickData.hasNickname();

        Component baseNameComponent = plugin.getNicknameService() != null
                ? plugin.getNicknameService().getFormattedNickname(player)
                : Component.text(player.getName());

        Component styledNameComponent;
        if (hasNick) {
            styledNameComponent = baseNameComponent;
        } else {
            String[] nameTags = IdentityFormatter.getChatPlayerNameTags(rankKey);
            styledNameComponent = miniMessage.deserialize(
                    nameTags[0] + "<pname>" + nameTags[1],
                    Placeholder.unparsed("pname", pName)
            );
        }

        String headerLine = hasNick
                ? "<white><bold><player_name></bold></white> <dark_gray>(~<nick_name>)</dark_gray>\n"
                : "<white><bold><player_name></bold></white>\n";

        String reqXpText = reqXp == Long.MAX_VALUE ? "MAX" : String.valueOf(reqXp);
        String hoverTemplate = headerLine
                + "<gray>Identitas:</gray> <identity>\n"
                + "<gray>Rank:</gray> <rank_badge>\n"
                + "<gray>Level:</gray> <yellow>Lv. <level></yellow> <dark_gray>(<xp>/<req_xp> XP)</dark_gray>\n"
                + "<gray>Ping:</gray> <green><ping>ms</green>\n"
                + "<dark_gray>Klik untuk membuka profil pemain</dark_gray>";

        Component hoverComponent = miniMessage.deserialize(
                hoverTemplate,
                Placeholder.unparsed("player_name", pName),
                Placeholder.unparsed("nick_name", hasNick ? nickData.getNicknameRaw() : ""),
                Placeholder.parsed("identity", identityFormatted),
                Placeholder.parsed("rank_badge", rankBadge),
                Placeholder.unparsed("level", String.valueOf(level)),
                Placeholder.unparsed("xp", String.valueOf(xp)),
                Placeholder.unparsed("req_xp", reqXpText),
                Placeholder.unparsed("ping", String.valueOf(ping))
        );

        return styledNameComponent
                .hoverEvent(HoverEvent.showText(hoverComponent))
                .clickEvent(ClickEvent.runCommand("/channel profile " + player.getName()));
    }

    public Component buildMessageComponent(Player player, String rawMessage) {
        return buildMessageComponent(player, rawMessage, null);
    }

    public Component buildMessageComponent(Player player, String rawMessage, ItemStack heldItemSnapshot) {
        return buildMessageComponent(player, rawMessage, heldItemSnapshot, false);
    }

    public Component buildMessageComponent(Player player, String rawMessage, ItemStack heldItemSnapshot, boolean usePixelEmojis) {
        if (rawMessage == null || rawMessage.trim().isEmpty()) {
            return Component.empty();
        }

        List<String> itemKeywords = plugin.getConfigManager().getMainConfig().getStringList("item-showcase.keywords");
        ItemStack mainHand = heldItemSnapshot;
        if (mainHand == null && org.bukkit.Bukkit.getServer() != null && org.bukkit.Bukkit.isPrimaryThread()) {
            mainHand = player.getInventory().getItemInMainHand();
        } else if (mainHand == null) {
            // Only inspect main-hand item when message actually contains an item keyword
            boolean mentionsItem = false;
            for (String token : rawMessage.split(" ")) {
                if (isItemKeyword(token, itemKeywords)) {
                    mentionsItem = true;
                    break;
                }
            }
            if (mentionsItem) {
                try {
                    ItemStack current = player.getInventory().getItemInMainHand();
                    mainHand = current != null ? current.clone() : null;
                } catch (Throwable ignored) {
                    mainHand = null;
                }
            }
        }
        boolean hasHeldItem = mainHand != null && mainHand.getType() != Material.AIR;

        String[] tokens = rawMessage.split(" ");
        Component result = null;
        Set<UUID> notifiedPlayers = new HashSet<>();

        for (String token : tokens) {
            Component tokenComponent;

            if (isItemKeyword(token, itemKeywords) && hasHeldItem) {
                tokenComponent = plugin.getItemShowcaseService().buildShowcaseComponent(player, mainHand);
            } else if (!token.startsWith("@") && com.apexsions.chat.emoji.ChatEmojiRegistry.containsEmojiCode(token)) {
                tokenComponent = com.apexsions.chat.emoji.ChatEmojiRegistry.renderTextWithEmojis(token, usePixelEmojis);
            } else {
                tokenComponent = plugin.getMentionParser().parseMentions(player, token, notifiedPlayers);
            }

            if (result == null) {
                result = tokenComponent;
            } else {
                result = result.append(Component.space()).append(tokenComponent);
            }
        }

        return result != null ? result : Component.empty();
    }

    private boolean isItemKeyword(String token, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) return token.equalsIgnoreCase("[item]");
        for (String k : keywords) {
            if (token.equalsIgnoreCase(k)) return true;
        }
        return false;
    }

    private String getKingdomTag(String regionKey) {
        FileConfiguration config = plugin.getConfigManager().getChannelsConfig();
        if (regionKey == null || regionKey.isEmpty() || regionKey.equalsIgnoreCase("NONE")) {
            return config.getString("kingdom-tags.none", "<#94a3b8>[Unpledged]</#94a3b8>");
        }
        String key = regionKey.toUpperCase();
        String hex = IdentityFormatter.getKingdomHex(key);
        String name = IdentityFormatter.getKingdomPlainName(key, key);
        return config.getString("kingdom-tags." + key, "<" + hex + ">[" + name + "]</" + hex + ">");
    }
}
