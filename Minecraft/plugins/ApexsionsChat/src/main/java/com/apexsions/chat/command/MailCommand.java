package com.apexsions.chat.command;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.gui.MailListGUI;
import com.apexsions.chat.model.Mail;
import com.apexsions.chat.util.PlayerResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MailCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, Long> sendCooldowns = new ConcurrentHashMap<>();

    public MailCommand(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain di dalam game.</red>"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("read") || args[0].equalsIgnoreCase("inbox")) {
            new MailListGUI(plugin, 1).loadAndOpen(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("send")) {
            if (args.length < 3) {
                player.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/mail send <pemain> <pesan></yellow></red>"));
                return true;
            }

            int cdSec = plugin.getConfigManager().getMailConfig().getInt("mail.cooldown-seconds", 15);
            long last = sendCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if ((System.currentTimeMillis() - last) < (cdSec * 1000L)) {
                long remaining = Math.max(1, (cdSec * 1000L - (System.currentTimeMillis() - last)) / 1000);
                player.sendMessage(miniMessage.deserialize("<red>Tunggu " + remaining + " detik sebelum mengirim surat lagi.</red>"));
                return true;
            }

            String targetName = args[1];
            Player target = PlayerResolver.resolveOnline(targetName);
            UUID targetUuid;
            String finalTargetName;

            if (target != null) {
                targetUuid = target.getUniqueId();
                finalTargetName = target.getName();
            } else {
                OfflinePlayer offline = PlayerResolver.resolveOffline(targetName, false);
                if (offline != null && (offline.hasPlayedBefore() || offline.isOnline())) {
                    targetUuid = offline.getUniqueId();
                    finalTargetName = offline.getName() != null ? offline.getName() : targetName;
                } else {
                    player.sendMessage(miniMessage.deserialize(
                            "<red>Pemain '<target>' tidak ditemukan.</red>",
                            Placeholder.unparsed("target", targetName)
                    ));
                    return true;
                }
            }

            StringBuilder bodyBuilder = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                bodyBuilder.append(args[i]).append(" ");
            }
            String body = bodyBuilder.toString().trim();

            int maxBody = plugin.getConfigManager().getMailConfig().getInt("mail.max-body-length", 512);
            if (body.length() > maxBody) {
                body = body.substring(0, maxBody);
            }

            String subject = "Surat dari " + player.getName();
            Mail mail = new Mail(
                    player.getUniqueId(),
                    player.getName(),
                    targetUuid,
                    finalTargetName,
                    subject,
                    body
            );

            plugin.getMailRepository().sendMailAsync(mail).thenAccept(mailId -> {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (mailId > 0) {
                        sendCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                        player.sendMessage(miniMessage.deserialize(
                                "<green>Surat terkirim ke <yellow><target></yellow>.</green>",
                                Placeholder.unparsed("target", finalTargetName)
                        ));

                        if (target != null && target.isOnline()) {
                            String senderRank = (plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable())
                                    ? plugin.getApexsionsCoreHook().getPlayerRankKey(player.getUniqueId())
                                    : "wanderer";
                            boolean targetHasPack = plugin.getApexsionsCoreHook() != null
                                    && plugin.getApexsionsCoreHook().hasCustomResourcePack(target.getUniqueId());
                            String senderBadge = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(senderRank, targetHasPack);
                            target.sendMessage(miniMessage.deserialize(
                                    "<gold>Surat:</gold> <gray>Kamu menerima surat baru dari</gray> " + senderBadge + " <yellow><sender></yellow><gray>. Ketik</gray> <yellow>/mail</yellow> <gray>untuk membaca.</gray>",
                                    Placeholder.unparsed("sender", player.getName())
                            ));
                            try {
                                target.playSound(target.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
                            } catch (Exception ignored) {}
                        }
                    } else {
                        player.sendMessage(miniMessage.deserialize("<red>Gagal mengirim surat. Silakan coba lagi.</red>"));
                    }
                });
            });

            return true;
        }

        player.sendMessage(miniMessage.deserialize("<gold><bold>Kotak Surat</bold></gold>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/mail</yellow> <gray>- Buka kotak surat</gray>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/mail send <pemain> <pesan></yellow> <gray>- Kirim surat offline</gray>"));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList("read", "send");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("send")) {
            List<String> completions = PlayerResolver.completePlayerNames(sender, args[1]);
            completions.remove(sender.getName());
            completions.remove(PlayerResolver.stripBedrockPrefix(sender.getName()));
            return completions;
        }
        return Collections.emptyList();
    }
}
