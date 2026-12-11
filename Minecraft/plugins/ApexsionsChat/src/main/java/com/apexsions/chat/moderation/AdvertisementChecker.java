package com.apexsions.chat.moderation;

import com.apexsions.chat.ApexsionsChatPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdvertisementChecker {

    private final ApexsionsChatPlugin plugin;
    private final Pattern ipPattern = Pattern.compile("(?i)\\b(?:\\d{1,3}[.,\\s]){3}\\d{1,3}(?::\\d{1,5})?\\b");
    private final Pattern domainPattern = Pattern.compile("(?i)\\b(?:https?://|www\\.)?(?:[a-zA-Z0-9-]+\\.)+(?:com|net|org|io|gg|me|xyz|co|tv|app|dev|ru|de|uk|my\\.id|web\\.id|id|site|online|cloud|top|biz|info)(?:/[a-zA-Z0-9._~:/?#\\[\\]@!$&'()*+,;=-]*)?\\b");
    private final Pattern discordPattern = Pattern.compile("(?i)(?:discord(?:\\.gg|\\.com/invite)/[a-zA-Z0-9-]+)");

    public AdvertisementChecker(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    public ModerationResult check(Player player, String message) {
        FileConfiguration config = plugin.getConfigManager().getModerationConfig();
        if (!config.getBoolean("advertising.enabled", true)) {
            return ModerationResult.allow(message);
        }

        if (plugin.getModerationEngine().shouldBypass(player, "apexsionschat.bypass.advertising")) {
            return ModerationResult.allow(message);
        }

        List<String> whitelist = config.getStringList("advertising.whitelisted-domains");

        if (config.getBoolean("advertising.block-discord-invites", true)) {
            Matcher m = discordPattern.matcher(message);
            while (m.find()) {
                if (!isMatchWhitelisted(m.group(), whitelist, true)) {
                    return ModerationResult.block(ModerationRule.ADVERTISEMENT, "Dilarang membagikan tautan undangan Discord lain.");
                }
            }
        }

        if (config.getBoolean("advertising.block-ip-addresses", true)) {
            Matcher m = ipPattern.matcher(message);
            while (m.find()) {
                if (!isMatchWhitelisted(m.group(), whitelist, false)) {
                    return ModerationResult.block(ModerationRule.ADVERTISEMENT, "Dilarang membagikan alamat IP server lain.");
                }
            }
        }

        if (config.getBoolean("advertising.block-domains", true)) {
            Matcher m = domainPattern.matcher(message);
            while (m.find()) {
                String match = m.group();
                // Skip matches that are already validated as whitelisted Discord invites
                if (discordPattern.matcher(match).find() && isMatchWhitelisted(match, whitelist, true)) {
                    continue;
                }
                if (!isMatchWhitelisted(match, whitelist, false)) {
                    return ModerationResult.block(ModerationRule.ADVERTISEMENT, "Dilarang membagikan tautan situs eksternal.");
                }
            }
        }

        return ModerationResult.allow(message);
    }

    private boolean isMatchWhitelisted(String matched, List<String> whitelist, boolean isDiscordInvite) {
        if (matched == null || whitelist == null || whitelist.isEmpty()) return false;
        String cleanMatch = normalizeHostOrInvite(matched, isDiscordInvite);
        if (cleanMatch.isEmpty()) return false;

        for (String allowed : whitelist) {
            if (allowed == null || allowed.isBlank()) continue;
            String cleanAllowed = normalizeHostOrInvite(allowed, isDiscordInvite);
            if (cleanAllowed.isEmpty()) continue;

            if (isDiscordInvite) {
                if (cleanMatch.equals(cleanAllowed)) {
                    return true;
                }
            } else {
                // Exact host match or strict subdomain match (blocks "evilapexsions.com" bypass)
                if (cleanMatch.equals(cleanAllowed) || cleanMatch.endsWith("." + cleanAllowed)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String normalizeHostOrInvite(String raw, boolean preservePath) {
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("https://")) s = s.substring(8);
        else if (s.startsWith("http://")) s = s.substring(7);
        if (s.startsWith("www.")) s = s.substring(4);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (!preservePath) {
            int slash = s.indexOf('/');
            if (slash >= 0) s = s.substring(0, slash);
        }
        return s;
    }
}
