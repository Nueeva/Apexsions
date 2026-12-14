package com.apexsions.core.command;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.gui.input.BedrockFormAdapter;
import com.apexsions.core.util.PlayerResolver;
import com.apexsions.core.vote.VotePartyManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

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
        if (args.length >= 1) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "party", "status", "progress" -> {
                    sendVotePartyStatus(sender);
                    return true;
                }
                case "trigger", "give", "add" -> {
                    if (!sender.hasPermission("apexsions.vote.admin")) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                        return true;
                    }
                    if (args.length < 2) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/vote trigger <pemain> [sumber]</white></gray>"));
                        return true;
                    }
                    VotePartyManager vp = plugin.getVotePartyManager();
                    if (vp == null) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <red>VotePartyManager belum aktif.</red>"));
                        return true;
                    }
                    String target = args[1];
                    String source = args.length >= 3 ? args[2] : "Admin";
                    vp.processInboundVote(target, source, "admin", null);
                    sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <green>Vote untuk <white><target></white> diproses (Vote Party: <gold>"
                            + vp.getCurrentVotes() + "/" + vp.getThreshold() + "</gold>).</green>",
                            Placeholder.unparsed("target", target)));
                    return true;
                }
                case "startparty", "forceparty" -> {
                    if (!sender.hasPermission("apexsions.vote.admin")) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                        return true;
                    }
                    VotePartyManager vp = plugin.getVotePartyManager();
                    if (vp != null) {
                        vp.forceStartVoteParty(sender.getName());
                    }
                    return true;
                }
                case "settarget", "threshold" -> {
                    if (!sender.hasPermission("apexsions.vote.admin")) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
                        return true;
                    }
                    if (args.length < 2) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <gray>Penggunaan: <white>/vote settarget <angka></white></gray>"));
                        return true;
                    }
                    try {
                        int target = Integer.parseInt(args[1]);
                        if (target < 1 || target > 1000) throw new NumberFormatException();
                        VotePartyManager vp = plugin.getVotePartyManager();
                        if (vp != null) {
                            vp.setThreshold(target);
                            sender.sendMessage(mm.deserialize("<#f5c542>Vote Party</#f5c542> <dark_gray>·</dark_gray> <green>Target Vote Party diubah menjadi <gold>" + target + "</gold> vote.</green>"));
                        }
                    } catch (NumberFormatException e) {
                        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <red>Masukkan angka valid (1–1000).</red>"));
                    }
                    return true;
                }
                default -> {}
            }
        }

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

    private void sendVotePartyStatus(CommandSender sender) {
        VotePartyManager vp = plugin.getVotePartyManager();
        if (vp == null) {
            sender.sendMessage(mm.deserialize("<#f5c542>Vote Party</#f5c542> <dark_gray>·</dark_gray> <red>Sistem Vote Party belum aktif.</red>"));
            return;
        }
        sender.sendMessage(mm.deserialize(
                "<#f5c542>Vote Party</#f5c542> <dark_gray>·</dark_gray> " + vp.renderProgressBar()
                        + " <gold>" + vp.getCurrentVotes() + "/" + vp.getThreshold() + "</gold> "
                        + "<dark_gray>(" + vp.getRemainingVotes() + " vote lagi)</dark_gray>"
        ));
        sender.sendMessage(mm.deserialize(
                "<gray>Hadiah saat aktif:</gray> <gold>2x Vote Key</gold> <dark_gray>+</dark_gray> <green>Rp 5.000</green> "
                        + "<dark_gray>+</dark_gray> <aqua>250 XP</aqua> <dark_gray>+</dark_gray> <aqua>Global Fishing Surge 10 Menit</aqua>!"
        ));
    }

    private void sendJavaChatMessage(Player player) {
        Component header = mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <gray>Hadiah tiap vote: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green> (otomatis masuk).</gray>");
        Component directVoteButton = mm.deserialize("<click:open_url:'" + DIRECT_VOTE_URL + "'>"
                + "<hover:show_text:'<green>Buka tautan vote Minecraft-MP</green>'>"
                + "<green>[Vote Minecraft-MP]</green></hover></click>");
        Component webPortalButton = mm.deserialize("<click:open_url:'" + WEB_PORTAL_URL + "'>"
                + "<hover:show_text:'<yellow>Buka halaman vote di web Apexsions</yellow>'>"
                + "<yellow>[Portal Vote Web]</yellow></hover></click>");
        player.sendMessage(header);
        player.sendMessage(Component.text(" ").append(directVoteButton).append(Component.text("  ")).append(webPortalButton));
        if (plugin.getVotePartyManager() != null) {
            VotePartyManager vp = plugin.getVotePartyManager();
            player.sendMessage(mm.deserialize(
                    "<gray>Vote Party:</gray> " + vp.renderProgressBar() + " <gold>" + vp.getCurrentVotes() + "/" + vp.getThreshold() + "</gold> "
                            + "<dark_gray>(ketik /vote party)</dark_gray>"
            ));
        }
    }

    private void sendBedrockChatMessage(Player player) {
        player.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <gray>Hadiah: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green> (otomatis).</gray>"));
        player.sendMessage(mm.deserialize("<gray>1. Minecraft-MP:</gray> <aqua>" + DIRECT_VOTE_URL + "</aqua>"));
        player.sendMessage(mm.deserialize("<gray>2. Portal Web:</gray> <aqua>" + WEB_PORTAL_URL + "</aqua>"));
        player.sendMessage(mm.deserialize("<gray>Username:</gray> <white>" + mm.escapeTags(player.getName()) + "</white>"));
        if (plugin.getVotePartyManager() != null) {
            VotePartyManager vp = plugin.getVotePartyManager();
            player.sendMessage(mm.deserialize("<gray>Vote Party:</gray> <gold>" + vp.getCurrentVotes() + "/" + vp.getThreshold() + "</gold> <dark_gray>(/vote party)</dark_gray>"));
        }
    }

    private void sendUniversalChatMessage(CommandSender sender) {
        sender.sendMessage(mm.deserialize("<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <gray>Hadiah: <yellow>3x Vote Key</yellow> & <green>Rp 1.000</green></gray>"));
        sender.sendMessage(mm.deserialize("<gray>Vote:</gray> <aqua>" + DIRECT_VOTE_URL + "</aqua> <dark_gray>·</dark_gray> <gray>Web:</gray> <aqua>" + WEB_PORTAL_URL + "</aqua>"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> opts = new ArrayList<>();
            opts.add("party");
            if (sender.hasPermission("apexsions.vote.admin")) {
                opts.add("trigger");
                opts.add("startparty");
                opts.add("settarget");
            }
            return opts.stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("trigger") && sender.hasPermission("apexsions.vote.admin")) {
            return PlayerResolver.completePlayerNames(sender, args[1]);
        }
        return Collections.emptyList();
    }
}
