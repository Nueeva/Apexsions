package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.gui.input.BedrockFormAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * Handles /vote command for Apexsions civilization support.
 * Crossplay Architecture:
 * - Detects Java Edition vs Bedrock Edition (via Floodgate / Geyser / prefix / UUID).
 * - Java Experience: Clean MiniMessage interactive text with clickable URL + short URL fallback.
 * - Bedrock Experience: Bedrock-compatible native Cumulus SimpleForm + Bedrock-safe chat layout fallback.
 * - Guaranteed Rewards: 3x Vote Keys + Rp 1.000.
 */
public class VoteCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private static final String DIRECT_VOTE_URL = "https://minecraft-mp.com/server/363636/vote/";
    private static final String WEB_PORTAL_URL = "https://web.apexsions.com/vote";

    public VoteCommand(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (sender instanceof Player player) {
            if (BedrockFormAdapter.isBedrockPlayer(player)) {
                // Bedrock Experience: Open SimpleForm first
                boolean opened = BedrockFormAdapter.openVoteForm(plugin, player, DIRECT_VOTE_URL, WEB_PORTAL_URL);
                if (!opened) {
                    // Bedrock Chat Fallback (No misleading clickable prompt)
                    sendBedrockChatMessage(player);
                }
                return true;
            } else {
                // Java Experience: MiniMessage interactive clickable link + short URL
                sendJavaChatMessage(player);
                return true;
            }
        }

        // Console / Non-player fallback
        sendUniversalChatMessage(sender);
        return true;
    }

    private void sendJavaChatMessage(Player player) {
        Component header = mm.deserialize("<#f5c542>Vote Apexsions</#f5c542> <dark_gray>›</dark_gray> <gray>Hadiah tiap vote: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green> (otomatis masuk).</gray>");
        Component directVoteButton = mm.deserialize("<click:open_url:'" + DIRECT_VOTE_URL + "'>"
                + "<hover:show_text:'<green>Buka tautan vote Minecraft-MP</green>'>"
                + "<green>[Vote Minecraft-MP]</green></hover></click>");
        Component webPortalButton = mm.deserialize("<click:open_url:'" + WEB_PORTAL_URL + "'>"
                + "<hover:show_text:'<yellow>Buka halaman vote di web Apexsions</yellow>'>"
                + "<yellow>[Portal Vote Web]</yellow></hover></click>");
        player.sendMessage(header);
        player.sendMessage(Component.text(" ").append(directVoteButton).append(Component.text("  ")).append(webPortalButton));
    }

    private void sendBedrockChatMessage(Player player) {
        player.sendMessage(mm.deserialize("<#f5c542>Vote Apexsions</#f5c542> <dark_gray>›</dark_gray> <gray>Hadiah: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green> (otomatis).</gray>"));
        player.sendMessage(mm.deserialize("<gray>1. Minecraft-MP:</gray> <aqua>" + DIRECT_VOTE_URL + "</aqua>"));
        player.sendMessage(mm.deserialize("<gray>2. Portal Web:</gray> <aqua>" + WEB_PORTAL_URL + "</aqua>"));
        player.sendMessage(mm.deserialize("<gray>Username:</gray> <white>" + mm.escapeTags(player.getName()) + "</white>"));
    }

    private void sendUniversalChatMessage(CommandSender sender) {
        sender.sendMessage(mm.deserialize("<#f5c542>Vote Apexsions</#f5c542> <dark_gray>›</dark_gray> <gray>Hadiah: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green></gray>"));
        sender.sendMessage(mm.deserialize("<gray>Vote:</gray> <aqua>" + DIRECT_VOTE_URL + "</aqua> <dark_gray>·</dark_gray> <gray>Web:</gray> <aqua>" + WEB_PORTAL_URL + "</aqua>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
