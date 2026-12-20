package com.apexsions.chat.chat;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.util.PlayerResolver;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MentionParser {

    private static final Pattern MENTION_SPLIT = Pattern.compile("^([a-zA-Z0-9_.*]+)(.*)$");

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final Map<UUID, Long> allMentionCooldowns = new ConcurrentHashMap<>();

    public MentionParser(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    public Component parseMentions(Player sender, String word, Set<UUID> notifiedPlayers) {
        FileConfiguration config = plugin.getConfigManager().getModerationConfig();

        if (word.equalsIgnoreCase("@all") || word.equalsIgnoreCase("@everyone")) {
            if (config.getBoolean("mentions.all.enabled", true) && canUseAllMention(sender)) {
                recordAllMentionUsage(sender);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!p.equals(sender) && !notifiedPlayers.contains(p.getUniqueId())) {
                        notifiedPlayers.add(p.getUniqueId());
                        notifyPlayer(p, sender);
                    }
                }
                String highlightFmt = config.getString("mentions.all.highlight-format", "<color:#f59e0b><bold>@all</bold></color>");
                return miniMessage.deserialize(highlightFmt);
            }
            return Component.text(word);
        }

        if (word.startsWith("@") && word.length() > 1) {
            String targetName = word.substring(1);
            Matcher matcher = MENTION_SPLIT.matcher(targetName);
            if (!matcher.matches()) {
                return Component.text(word);
            }
            String cleanName = matcher.group(1);
            String punctuation = matcher.group(2);

            Player target = PlayerResolver.resolveOnline(cleanName);
            boolean canSeeVanish = sender.hasPermission(Permissions.VANISH_SEE);
            boolean vanished = target != null
                    && plugin.getApexsionsCoreHook() != null
                    && plugin.getApexsionsCoreHook().isPlayerVanished(target.getUniqueId());
            boolean visible = target != null && (canSeeVanish || !vanished);

            if (target != null && target.isOnline() && !target.equals(sender) && visible) {
                if (!notifiedPlayers.contains(target.getUniqueId())) {
                    notifiedPlayers.add(target.getUniqueId());
                    notifyPlayer(target, sender);
                }

                boolean useRankColor = config.getBoolean("mentions.player.use-rank-color", true);
                String highlightFmt;
                if (useRankColor && plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isAvailable()) {
                    highlightFmt = plugin.getLuckPermsHook().getPlayerRankMentionFormat(target);
                } else {
                    highlightFmt = config.getString("mentions.player.highlight-format", "<color:#38bdf8><bold>@{player}</bold></color>");
                }

                Component highlighted = miniMessage.deserialize(
                        highlightFmt.replace("{player}", "<player>"),
                        Placeholder.unparsed("player", target.getName())
                );
                if (!punctuation.isEmpty()) {
                    return highlighted.append(Component.text(punctuation));
                }
                return highlighted;
            }
        }

        return Component.text(word);
    }

    private void notifyPlayer(Player target, Player sender) {
        Component actionBar = miniMessage.deserialize(
                "<gold><sender></gold> <gray>menyebutmu di chat</gray>",
                Placeholder.unparsed("sender", sender.getName())
        );

        Runnable notifyTask = () -> {
            if (!target.isOnline()) return;
            try {
                if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                    com.apexsions.core.api.ApexsionsCoreProvider.get().sendActionBar(target, 2, actionBar, 35);
                } else {
                    target.sendActionBar(actionBar);
                }
            } catch (Throwable ignored) {
                target.sendActionBar(actionBar);
            }
            FileConfiguration config = plugin.getConfigManager().getMainConfig();
            if (config.getBoolean("sounds.mention.enabled", true)) {
                String soundName = config.getString("sounds.mention.sound", "ENTITY_EXPERIENCE_ORB_PICKUP");
                float volume = (float) config.getDouble("sounds.mention.volume", 1.0);
                float pitch = (float) config.getDouble("sounds.mention.pitch", 1.2);
                try {
                    target.playSound(target.getLocation(), Sound.valueOf(soundName), volume, pitch);
                } catch (Exception ignored) {}
            }
        };

        if (Bukkit.isPrimaryThread()) {
            notifyTask.run();
        } else if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, notifyTask);
        }
    }

    public boolean canUseAllMention(Player sender) {
        if (sender == null || !sender.hasPermission("apexsionschat.mention.all")) {
            return false;
        }
        if (sender.hasPermission("apexsionschat.admin")) {
            return true;
        }
        long now = System.currentTimeMillis();
        long last = allMentionCooldowns.getOrDefault(sender.getUniqueId(), 0L);
        int cdSec = plugin.getConfigManager().getModerationConfig().getInt("mentions.all.cooldown-seconds", 60);
        return (now - last) >= (cdSec * 1000L);
    }

    private void recordAllMentionUsage(Player sender) {
        if (sender != null && !sender.hasPermission("apexsionschat.admin")) {
            allMentionCooldowns.put(sender.getUniqueId(), System.currentTimeMillis());
        }
    }

    public void clearPlayer(UUID uuid) {
        if (uuid != null) {
            allMentionCooldowns.remove(uuid);
        }
    }
}
