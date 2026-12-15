package com.apexsions.chat.command;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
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

/**
 * Command allowing players and staff to resolve the real Minecraft account behind any active nickname.
 */
public class RealNameCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public RealNameCommand(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(miniMessage.deserialize("<red>Penggunaan: <yellow>/realname <nickname></yellow></red>"));
            return true;
        }

        String query = args[0].replace("~", "").trim();

        plugin.getNicknameService().findRealName(query).thenAccept(opt -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (opt.isPresent()) {
                    String realName = opt.get();
                    Player target = Bukkit.getPlayerExact(realName);
                    boolean canSeeVanish = !(sender instanceof Player) || sender.hasPermission(Permissions.VANISH_SEE);
                    boolean isOnline = target != null && target.isOnline() && (canSeeVanish || (!(sender instanceof Player sp) || (sp.canSee(target) && !target.hasMetadata("vanished") && !target.hasMetadata("vanish"))));

                    boolean senderHasPack = sender instanceof Player sp && plugin.getApexsionsCoreHook() != null
                            && plugin.getApexsionsCoreHook().hasCustomResourcePack(sp.getUniqueId());
                    String targetRank = (target != null && plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable())
                            ? plugin.getApexsionsCoreHook().getPlayerRankKey(target.getUniqueId())
                            : null;
                    String rankLine = targetRank != null
                            ? "<gray>Rank:</gray> " + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(targetRank, senderHasPack) + "\n"
                            : "";
                    sender.sendMessage(miniMessage.deserialize(
                            "<#f5c542>Realname</#f5c542> <dark_gray>·</dark_gray> <white>Identitas Pemain</white>\n" +
                            "<gray>Nickname:</gray> <yellow>" + miniMessage.escapeTags(query) + "</yellow>\n" +
                            "<gray>Akun Asli:</gray> <white><bold>" + miniMessage.escapeTags(realName) + "</bold></white>\n" +
                            rankLine +
                            "<gray>Status:</gray> " + (isOnline ? "<green>Online</green>" : "<gray>Offline</gray>")
                    ));
                } else {
                    sender.sendMessage(miniMessage.deserialize("<#f5c542>Realname</#f5c542> <dark_gray>·</dark_gray> <red>Tidak ditemukan pemain dengan nickname <white>" + miniMessage.escapeTags(query) + "</white>.</red>"));
                }
            });
        });

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            boolean canSeeVanish = !(sender instanceof Player) || sender.hasPermission(Permissions.VANISH_SEE);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (sender instanceof Player sp && !canSeeVanish && (!sp.canSee(p) || p.hasMetadata("vanished") || p.hasMetadata("vanish"))) {
                    continue;
                }
                var data = plugin.getNicknameService().getNicknameData(p.getUniqueId());
                if (data.hasNickname()) {
                    list.add(data.getNicknameRaw());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
