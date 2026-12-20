package com.apexsions.chat.chat;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.channel.ChatChannel;
import com.apexsions.chat.moderation.ModerationResult;
import com.apexsions.core.api.IdentityFormatter;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class ChatListener implements Listener {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChatListener(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String rawMessage = PlainTextComponentSerializer.plainText().serialize(event.message());

        if (plugin.getGameManager() != null && plugin.getGameManager().checkAnswer(player, rawMessage)) {
            event.setCancelled(true);
            return;
        }

        ChatChannel channel = plugin.getChannelManager().getPlayerChannel(player);
        if (!channel.canSpeak(player)) {
            player.sendMessage(miniMessage.deserialize(
                    "<red>Kamu tidak memiliki izin untuk mengirim pesan di kanal <channel>.</red>",
                    Placeholder.unparsed("channel", channel.getName())
            ));
            event.setCancelled(true);
            return;
        }

        if (isVanishBlocked(player, channel)) {
            sendVanishBlockWarning(player);
            event.setCancelled(true);
            return;
        }

        ModerationResult modResult = plugin.getModerationEngine().process(player, rawMessage, channel.getId());
        if (modResult.isBlocked()) {
            player.sendMessage(miniMessage.deserialize(
                    "<red>Pesan diblokir: <reason></red>",
                    Placeholder.unparsed("reason", modResult.getReason() != null ? modResult.getReason() : "Melanggar aturan chat.")
            ));
            event.setCancelled(true);
            return;
        }

        String finalMessage = modResult.getMessage() != null ? modResult.getMessage() : rawMessage;
        Component fallbackComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, null, false, false, false);
        Component packComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, null, true, false, true);
        Component packNoEmojiComponent = com.apexsions.chat.emoji.ChatEmojiRegistry.containsEmojiCode(finalMessage)
                ? plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, null, true, false, false)
                : packComponent;
        Component bedrockComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, null, false, true, false);

        // Cancel AsyncChatEvent on private channels (staff, kingdom) so third-party bridges
        // like DiscordSRV never leak private messages to public Discord channels.
        if (!"global".equalsIgnoreCase(channel.getId())) {
            event.setCancelled(true);
            deliverToChannelRecipients(player, channel, packComponent, packNoEmojiComponent, bedrockComponent, fallbackComponent);
            return;
        }

        event.viewers().removeIf(audience -> {
            if (audience instanceof Player recipient) {
                return !channel.canReceive(recipient, player);
            }
            return false;
        });

        event.renderer((source, sourceDisplayName, message, viewer) -> {
            if (viewer instanceof Player viewerPlayer) {
                if (hasCustomPack(viewerPlayer)) {
                    return allowsPixelEmojis(viewerPlayer) ? packComponent : packNoEmojiComponent;
                }
                if (isBedrockViewer(viewerPlayer)) {
                    return bedrockComponent;
                }
            }
            return fallbackComponent;
        });
    }

    /**
     * Routes a one-shot direct command message (/sc, /kchat, /g) directly through the target
     * channel pipeline without touching the player's active channel or leaking to Global chat.
     */
    public boolean dispatchDirectChannelMessage(Player player, ChatChannel channel, String rawMessage) {
        if (player == null || channel == null || rawMessage == null || rawMessage.isBlank()) {
            return false;
        }

        if (!channel.canSpeak(player)) {
            player.sendMessage(miniMessage.deserialize(
                    "<red>Kamu tidak memiliki izin untuk mengirim pesan di kanal <channel>.</red>",
                    Placeholder.unparsed("channel", channel.getName())
            ));
            return false;
        }

        if (isVanishBlocked(player, channel)) {
            sendVanishBlockWarning(player);
            return false;
        }

        ModerationResult modResult = plugin.getModerationEngine().process(player, rawMessage, channel.getId());
        if (modResult.isBlocked()) {
            player.sendMessage(miniMessage.deserialize(
                    "<red>Pesan diblokir: <reason></red>",
                    Placeholder.unparsed("reason", modResult.getReason() != null ? modResult.getReason() : "Melanggar aturan chat.")
            ));
            return false;
        }

        String finalMessage = modResult.getMessage() != null ? modResult.getMessage() : rawMessage;
        ItemStack heldItem = null;
        if (Bukkit.isPrimaryThread()) {
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            heldItem = mainHand != null ? mainHand.clone() : null;
        }

        Component fallbackComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, heldItem, false, false, false);
        Component packComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, heldItem, true, false, true);
        Component packNoEmojiComponent = com.apexsions.chat.emoji.ChatEmojiRegistry.containsEmojiCode(finalMessage)
                ? plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, heldItem, true, false, false)
                : packComponent;
        Component bedrockComponent = plugin.getChatFormatter().formatForViewer(player, channel, finalMessage, heldItem, false, true, false);
        deliverToChannelRecipients(player, channel, packComponent, packNoEmojiComponent, bedrockComponent, fallbackComponent);
        return true;
    }

    private void deliverToChannelRecipients(
            Player sender,
            ChatChannel channel,
            Component packComponent,
            Component packNoEmojiComponent,
            Component bedrockComponent,
            Component fallbackComponent
    ) {
        for (Player recipient : Bukkit.getOnlinePlayers()) {
            if (channel.canReceive(recipient, sender)) {
                if (hasCustomPack(recipient)) {
                    recipient.sendMessage(allowsPixelEmojis(recipient) ? packComponent : packNoEmojiComponent);
                } else if (isBedrockViewer(recipient)) {
                    recipient.sendMessage(bedrockComponent);
                } else {
                    recipient.sendMessage(fallbackComponent);
                }
            }
        }
        Bukkit.getConsoleSender().sendMessage(fallbackComponent);
    }

    private boolean allowsPixelEmojis(Player viewer) {
        return viewer == null
                || plugin.getApexsionsCoreHook() == null
                || plugin.getApexsionsCoreHook().isHudChatEmojiEnabled(viewer.getUniqueId());
    }

    private boolean isBedrockViewer(Player viewer) {
        return viewer != null && com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId());
    }

    private boolean hasCustomPack(Player viewer) {
        return viewer != null
                && plugin.getApexsionsCoreHook() != null
                && plugin.getApexsionsCoreHook().hasCustomResourcePack(viewer.getUniqueId());
    }

    private boolean isVanishBlocked(Player player, ChatChannel channel) {
        return plugin.getApexsionsCoreHook() != null
                && plugin.getApexsionsCoreHook().isPlayerVanished(player.getUniqueId())
                && !"staff".equalsIgnoreCase(channel.getId());
    }

    private void sendVanishBlockWarning(Player player) {
        player.sendMessage(miniMessage.deserialize(
                "<red>Kamu sedang dalam mode vanish. Pesan ke chat publik diblokir.</red>\n"
                + "<gray>Gunakan <yellow>/sc <pesan></yellow> untuk chat staf atau <yellow>/vanish</yellow> untuk tampil kembali.</gray>"
        ));
    }

    private final java.util.Set<UUID> announcedJoins = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoinPre(PlayerJoinEvent event) {
        if (plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.enabled", true)
                && plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.delay-until-login", true)
                && plugin.getAuthMeHook() != null && plugin.getAuthMeHook().isAvailable()
                && !plugin.getAuthMeHook().isAuthenticated(event.getPlayer())) {
            event.joinMessage(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.enabled", true)) {
            event.joinMessage(null);
            checkUnreadMail(player);
            return;
        }

        boolean delayUntilLogin = plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.delay-until-login", true);
        if (delayUntilLogin && plugin.getAuthMeHook() != null && plugin.getAuthMeHook().isAvailable()) {
            if (!plugin.getAuthMeHook().isAuthenticated(player)) {
                event.joinMessage(null);
                return;
            }
        }

        broadcastJoin(player, event);
    }

    public void broadcastJoin(Player player) {
        broadcastJoin(player, null);
    }

    public void broadcastJoin(Player player, PlayerJoinEvent event) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();

        if (!announcedJoins.add(uuid)) {
            return;
        }

        if (plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isPlayerVanished(uuid)) {
            if (event != null) {
                event.joinMessage(null);
            }
            return;
        }

        if (plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.enabled", true)) {
            String defaultJoin = "<#4ade80>+</#4ade80> {rank} {identity} <#64748b>·</#64748b> <white>{player}</white> <#94a3b8>bergabung ke server</#94a3b8>";
            Component packComp = buildJoinQuitComponent(player, "join-quit-messages.join-format", defaultJoin, true, false);
            Component bedrockComp = buildJoinQuitComponent(player, "join-quit-messages.join-format", defaultJoin, false, true);
            Component fallbackComp = buildJoinQuitComponent(player, "join-quit-messages.join-format", defaultJoin, false, false);
            if (event != null) {
                event.joinMessage(null);
            }
            deliverBroadcast(packComp, bedrockComp, fallbackComp);
        }

        checkUnreadMail(player);
    }

    private void deliverBroadcast(Component packComponent, Component fallbackComponent) {
        deliverBroadcast(packComponent, fallbackComponent, fallbackComponent);
    }

    private void deliverBroadcast(Component packComponent, Component bedrockComponent, Component fallbackComponent) {
        for (Player recipient : Bukkit.getOnlinePlayers()) {
            if (hasCustomPack(recipient)) {
                recipient.sendMessage(packComponent);
            } else if (isBedrockViewer(recipient)) {
                recipient.sendMessage(bedrockComponent);
            } else {
                recipient.sendMessage(fallbackComponent);
            }
        }
        Bukkit.getConsoleSender().sendMessage(fallbackComponent);
    }

    public Component buildJoinQuitComponent(Player player, String configPath, String defaultTemplate, boolean viewerHasPack) {
        return buildJoinQuitComponent(player, configPath, defaultTemplate, viewerHasPack, false);
    }

    public Component buildJoinQuitComponent(Player player, String configPath, String defaultTemplate, boolean viewerHasPack, boolean viewerIsBedrock) {
        UUID uuid = player.getUniqueId();
        boolean coreAvailable = plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable();

        String rankKey = coreAvailable
                ? plugin.getApexsionsCoreHook().getPlayerRankKey(uuid)
                : (plugin.getLuckPermsHook() != null ? plugin.getLuckPermsHook().getPlayerRankKey(player) : "wanderer");
        String rank = IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, viewerIsBedrock);
        String kingdom = "Belum Memilih";
        String identity;

        if (coreAvailable) {
            var prof = plugin.getApexsionsCoreHook().getPlayerChatProfile(uuid);
            String kKey = prof != null ? prof.kingdomKey() : "NONE";
            String rawTitle = prof != null && prof.activeTitle() != null ? prof.activeTitle() : (prof != null ? prof.levelTitle() : "Wanderer");
            identity = IdentityFormatter.formatChatIdentityMiniMessage(
                    rawTitle,
                    kKey,
                    prof != null ? prof.kingdomDisplayName() : null,
                    rankKey,
                    prof != null && prof.isMonarch()
            );
            if (prof != null && prof.kingdomDisplayName() != null) {
                kingdom = prof.kingdomDisplayName();
            }
        } else {
            identity = IdentityFormatter.formatTitleOfKingdomMiniMessage("Novice", "NONE", null, rankKey, false);
        }

        String template = plugin.getConfigManager().getMainConfig().getString(configPath, defaultTemplate)
                .replace("{identity}", "<identity>")
                .replace("{rank}", "<rank>")
                .replace("{player}", "<player>")
                .replace("{kingdom}", "<kingdom>");

        return miniMessage.deserialize(
                template,
                Placeholder.parsed("identity", identity),
                Placeholder.parsed("rank", rank),
                Placeholder.unparsed("player", player.getName()),
                Placeholder.parsed("kingdom", kingdom)
        );
    }

    private void checkUnreadMail(Player player) {
        UUID uuid = player.getUniqueId();
        plugin.getMailRepository().countUnreadMailAsync(uuid).thenAccept(unreadCount -> {
            if (unreadCount > 0 && player.isOnline()) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) {
                        player.sendMessage(miniMessage.deserialize(
                                "<gold>Surat:</gold> <gray>Kamu punya</gray> <yellow><count></yellow> <gray>pesan belum dibaca. Ketik</gray> <yellow>/mail</yellow><gray>.</gray>",
                                Placeholder.unparsed("count", String.valueOf(unreadCount))
                        ));
                        try {
                            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
                        } catch (Exception ignored) {}
                    }
                }, 40L);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        boolean wasAnnounced = announcedJoins.remove(uuid);

        if (plugin.getModerationEngine() != null && plugin.getModerationEngine().getSpamChecker() != null) {
            plugin.getModerationEngine().getSpamChecker().clearPlayer(uuid);
        }
        if (plugin.getChannelManager() != null) {
            plugin.getChannelManager().clearPlayer(uuid);
        }
        if (plugin.getMentionParser() != null) {
            plugin.getMentionParser().clearPlayer(uuid);
        }

        if (plugin.getAuthMeHook() != null && plugin.getAuthMeHook().isAvailable()) {
            if (!plugin.getAuthMeHook().isAuthenticated(player) && !wasAnnounced) {
                event.quitMessage(null);
                return;
            }
        }

        if (plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isPlayerVanished(uuid)) {
            event.quitMessage(null);
            return;
        }

        if (plugin.getConfigManager().getMainConfig().getBoolean("join-quit-messages.enabled", true)) {
            String defaultQuit = "<#f87171>-</#f87171> {rank} {identity} <#64748b>·</#64748b> <white>{player}</white> <#94a3b8>meninggalkan server</#94a3b8>";
            Component packComp = buildJoinQuitComponent(player, "join-quit-messages.quit-format", defaultQuit, true);
            Component fallbackComp = buildJoinQuitComponent(player, "join-quit-messages.quit-format", defaultQuit, false);
            event.quitMessage(null);
            deliverBroadcast(packComp, fallbackComp);
        }
    }
}
