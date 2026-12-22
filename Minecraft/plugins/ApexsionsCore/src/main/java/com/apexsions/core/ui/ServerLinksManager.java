package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.ServerLinks;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * V5.6 Native ESC Pause Menu `ServerLinks` Manager (Paper 1.21.4+) + `/links` command.
 *
 * Registers Apexsions official links directly into Minecraft's pause menu on Java and
 * falls back cleanly to clickable chat links on Bedrock / older clients.
 */
public class ServerLinksManager implements Listener, CommandExecutor {

    public record LinkEntry(@NotNull String label, @Nullable ServerLinks.Type type, @NotNull String url) {}

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final List<LinkEntry> configuredLinks = new ArrayList<>();
    private NativeDialogManager dialogManager;

    public ServerLinksManager(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void setDialogManager(@Nullable NativeDialogManager dialogManager) {
        this.dialogManager = dialogManager;
    }

    public void reload() {
        configuredLinks.clear();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("server-links");
        if (sec != null && !sec.getKeys(false).isEmpty()) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection item = sec.getConfigurationSection(key);
                if (item == null) continue;
                String label = item.getString("label", key);
                String url = item.getString("url", "https://web.apexsions.com");
                String typeRaw = item.getString("type", "");
                ServerLinks.Type type = parseType(typeRaw);
                configuredLinks.add(new LinkEntry(label, type, url));
            }
        }
        if (configuredLinks.isEmpty()) {
            configuredLinks.add(new LinkEntry("Website & Webstore Apexsions", ServerLinks.Type.WEBSITE, "https://web.apexsions.com"));
            configuredLinks.add(new LinkEntry("<aqua>Panduan Memancing 3D (Codex)</aqua>", null, "https://web.apexsions.com/guide/fishing"));
            configuredLinks.add(new LinkEntry("Discord Resmi Apexsions", ServerLinks.Type.COMMUNITY, "https://discord.gg/4HzntXKYXg"));
            configuredLinks.add(new LinkEntry("<aqua>Peta 3D Dunia (BlueMap)</aqua>", null, "https://maps.apexsions.com"));
            configuredLinks.add(new LinkEntry("Panduan & Peraturan", ServerLinks.Type.COMMUNITY_GUIDELINES, "https://web.apexsions.com/rules"));
            configuredLinks.add(new LinkEntry("Lapor Bug & Bantuan", ServerLinks.Type.REPORT_BUG, "https://discord.gg/4HzntXKYXg"));
        }
        registerGlobalLinks();
    }

    private @Nullable ServerLinks.Type parseType(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return ServerLinks.Type.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public void registerGlobalLinks() {
        if (Bukkit.getServer() == null) return;
        try {
            ServerLinks links = Bukkit.getServer().getServerLinks();
            if (links == null) return;
            for (ServerLinks.ServerLink existing : new ArrayList<>(links.getLinks())) {
                links.removeLink(existing);
            }
            for (LinkEntry entry : configuredLinks) {
                URI uri = URI.create(entry.url());
                if (entry.type() != null) {
                    links.addLink(entry.type(), uri);
                } else {
                    links.addLink(mm.deserialize(entry.label()), uri);
                }
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("[ServerLinks] Gagal mendaftarkan tautan menu ESC: " + t.getMessage());
        }
    }

    public void pushToPlayer(@NotNull Player player) {
        try {
            if (Bukkit.getServer() != null && Bukkit.getServer().getServerLinks() != null) {
                player.sendLinks(Bukkit.getServer().getServerLinks());
            }
        } catch (Throwable ignored) {}
    }

    public @NotNull List<LinkEntry> getConfiguredLinks() {
        return List.copyOf(configuredLinks);
    }

    public void sendChatLinks(@NotNull Player player) {
        player.sendMessage(mm.deserialize("<#f5c542><bold>✦ TAUTAN RESMI APEXSIONS ✦</bold></#f5c542>"));
        for (LinkEntry entry : configuredLinks) {
            String plainLabel = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(mm.deserialize(entry.label()));
            Component line = mm.deserialize(
                    "<dark_gray> • </dark_gray><click:open_url:'" + entry.url() + "'><hover:show_text:'<yellow>Klik untuk membuka di browser</yellow>'><aqua><underlined>"
                            + mm.escapeTags(plainLabel) + "</underlined></aqua></hover></click> <gray>(" + mm.escapeTags(entry.url()) + ")</gray>"
            );
            player.sendMessage(line);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    pushToPlayer(player);
                }
            }, 40L);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            for (LinkEntry entry : configuredLinks) {
                sender.sendMessage(entry.label() + " -> " + entry.url());
            }
            return true;
        }
        if (dialogManager != null && dialogManager.showServerLinksDialog(player, "<#f5c542><bold>Tautan Resmi Apexsions</bold></#f5c542>", () -> sendChatLinks(player))) {
            return true;
        }
        sendChatLinks(player);
        return true;
    }
}
