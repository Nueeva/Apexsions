package com.apexsions.chat.moderation;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.chat.model.ModerationLogEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class ModerationEngine {

    private record CompiledCustomRule(String name, Pattern pattern, String reason) {}

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private final SpamChecker spamChecker;
    private final AdvertisementChecker advertisementChecker;
    private final ProfanityChecker profanityChecker;
    private final HateSpeechChecker hateSpeechChecker;

    private final AtomicBoolean globalMuted = new AtomicBoolean(false);
    private volatile List<CompiledCustomRule> compiledCustomRules = Collections.emptyList();

    public ModerationEngine(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
        this.spamChecker = new SpamChecker(plugin);
        this.advertisementChecker = new AdvertisementChecker(plugin);
        this.profanityChecker = new ProfanityChecker(plugin);
        this.hateSpeechChecker = new HateSpeechChecker(plugin);
        reloadCustomRules();
    }

    public void reloadCustomRules() {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getModerationConfig() == null) {
            this.compiledCustomRules = Collections.emptyList();
            return;
        }
        FileConfiguration config = plugin.getConfigManager().getModerationConfig();
        List<Map<?, ?>> rawRules = config.getMapList("custom-rules.rules");
        List<CompiledCustomRule> compiled = new ArrayList<>();
        for (Map<?, ?> ruleMap : rawRules) {
            Object patternObj = ruleMap.get("pattern");
            if (!(patternObj instanceof String patternStr) || patternStr.isBlank()) continue;
            String ruleName = ruleMap.get("name") instanceof String s ? s : "CUSTOM_RULE";
            String reason = ruleMap.get("reason") instanceof String s ? s : "Pola pesan terlarang terdeteksi.";
            try {
                compiled.add(new CompiledCustomRule(ruleName, Pattern.compile(patternStr), reason));
            } catch (PatternSyntaxException e) {
                if (plugin.getLogger() != null) {
                    plugin.getLogger().warning("Regex custom rule '" + ruleName + "' tidak valid: " + e.getMessage());
                }
            }
        }
        this.compiledCustomRules = Collections.unmodifiableList(compiled);
    }

    public boolean shouldBypass(Player player, String specificBypassPermission) {
        if (player == null) return false;
        if (player.hasPermission("apexsionschat.bypass.all") || player.hasPermission(specificBypassPermission)) {
            return true;
        }
        boolean opBypass = plugin.getConfigManager().getModerationConfig().getBoolean("general.bypass-for-op", false);
        return opBypass && player.isOp();
    }

    public ModerationResult process(Player player, String message, String channelName) {
        FileConfiguration config = plugin.getConfigManager().getModerationConfig();

        if (globalMuted.get() && !player.hasPermission("apexsionschat.staff.mutebypass")) {
            String muteMsg = config.getString("general.global-mute.message", "Chat global sedang dibisukan oleh staf.");
            return ModerationResult.block(ModerationRule.NONE, muteMsg);
        }

        ModerationResult spamRes = spamChecker.check(player, message);
        if (spamRes.isBlocked()) {
            handleViolationFeedback(player, message, channelName, spamRes);
            return spamRes;
        }
        String currentMsg = spamRes.getMessage() != null ? spamRes.getMessage() : message;

        ModerationResult hateRes = hateSpeechChecker.check(player, currentMsg);
        if (hateRes.isBlocked()) {
            handleViolationFeedback(player, currentMsg, channelName, hateRes);
            return hateRes;
        }

        ModerationResult adRes = advertisementChecker.check(player, currentMsg);
        if (adRes.isBlocked()) {
            handleViolationFeedback(player, currentMsg, channelName, adRes);
            return adRes;
        }

        if (config.getBoolean("custom-rules.enabled", true)) {
            for (CompiledCustomRule rule : compiledCustomRules) {
                if (rule.pattern().matcher(currentMsg).find()) {
                    ModerationResult customRes = ModerationResult.block(ModerationRule.PROFANITY, rule.reason());
                    handleViolationFeedback(player, currentMsg, channelName, customRes);
                    return customRes;
                }
            }
        }

        ModerationResult profRes = profanityChecker.check(player, currentMsg);
        if (profRes.isBlocked()) {
            handleViolationFeedback(player, currentMsg, channelName, profRes);
            return profRes;
        }

        if (profRes.getAction() == ModerationAction.REPLACE) {
            logViolation(player, currentMsg, channelName, profRes.getRuleViolated(), "CENSORED");
            return profRes;
        }

        return ModerationResult.allow(currentMsg);
    }

    public Component buildStaffAlertComponent(String template, String playerName, String rule, String rawMessage) {
        String safeTemplate = (template != null ? template :
                "<dark_gray>[<red>Moderasi</red>]</dark_gray> <yellow><player></yellow> <gray>(<rule>):</gray> <color:#fca5a5><message></color>")
                .replace("{player}", "<player>")
                .replace("{rule}", "<rule>")
                .replace("{message}", "<message>");

        return miniMessage.deserialize(
                safeTemplate,
                Placeholder.unparsed("player", playerName != null ? playerName : "Unknown"),
                Placeholder.unparsed("rule", rule != null ? rule : "UNKNOWN"),
                Placeholder.unparsed("message", rawMessage != null ? rawMessage : "")
        );
    }

    private void handleViolationFeedback(Player player, String message, String channel, ModerationResult result) {
        logViolation(player, message, channel, result.getRuleViolated(), result.getAction().name());

        FileConfiguration config = plugin.getConfigManager().getModerationConfig();

        if (config.getBoolean("general.sound-alerts.enabled", true)) {
            String soundName = config.getString("general.sound-alerts.sound", "BLOCK_NOTE_BLOCK_BASS");
            float vol = (float) config.getDouble("general.sound-alerts.volume", 1.0);
            float pitch = (float) config.getDouble("general.sound-alerts.pitch", 0.8);
            Runnable playTask = () -> {
                try {
                    if (player.isOnline()) {
                        player.playSound(player.getLocation(), Sound.valueOf(soundName), vol, pitch);
                    }
                } catch (Exception ignored) {}
            };
            if (Bukkit.isPrimaryThread()) {
                playTask.run();
            } else if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, playTask);
            }
        }

        if (config.getBoolean("general.staff-alerts.enabled", true)) {
            String staffPerm = config.getString("general.staff-alerts.permission", "apexsionschat.staff.alerts");
            String template = config.getString("general.staff-alerts.format",
                    "<dark_gray>[<red>Moderasi</red>]</dark_gray> <yellow>{player}</yellow> <gray>({rule}):</gray> <color:#fca5a5>{message}</color>");

            Component alertComponent = buildStaffAlertComponent(template, player.getName(), result.getRuleViolated(), message);
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission(staffPerm)) {
                    staff.sendMessage(alertComponent);
                }
            }
        }
    }

    private void logViolation(Player player, String message, String channel, String rule, String action) {
        if (plugin.getModerationLogRepository() == null) return;
        ModerationLogEntry entry = new ModerationLogEntry(
                player.getUniqueId(),
                player.getName(),
                message.length() > 100 ? message.substring(0, 100) + "..." : message,
                channel,
                rule != null ? rule : "UNKNOWN",
                action
        );
        plugin.getModerationLogRepository().logAsync(entry);
    }

    public boolean isGlobalMuted() {
        return globalMuted.get();
    }

    public void setGlobalMuted(boolean muted) {
        globalMuted.set(muted);
    }

    public SpamChecker getSpamChecker() { return spamChecker; }
    public AdvertisementChecker getAdvertisementChecker() { return advertisementChecker; }
    public ProfanityChecker getProfanityChecker() { return profanityChecker; }
    public HateSpeechChecker getHateSpeechChecker() { return hateSpeechChecker; }
}
