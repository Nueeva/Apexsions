package com.apexsions.chat.moderation;

import com.apexsions.chat.ApexsionsChatPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class ProfanityChecker {

    private final ApexsionsChatPlugin plugin;

    public ProfanityChecker(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    public ModerationResult check(Player player, String rawMessage) {
        FileConfiguration config = plugin.getConfigManager().getModerationConfig();
        if (!config.getBoolean("profanity.enabled", true)) {
            return ModerationResult.allow(rawMessage);
        }

        if (plugin.getModerationEngine().shouldBypass(player, "apexsionschat.bypass.profanity")) {
            return ModerationResult.allow(rawMessage);
        }

        List<String> bannedWords = config.getStringList("profanity.banned-words");
        if (bannedWords.isEmpty()) {
            return ModerationResult.allow(rawMessage);
        }

        List<String> exceptions = config.getStringList("profanity.exceptions");
        Set<String> exceptionSet = new HashSet<>();
        for (String ex : exceptions) {
            exceptionSet.add(ex.toLowerCase().trim());
        }

        String action = config.getString("profanity.action", "BLOCK").toUpperCase();
        String mask = config.getString("profanity.replacement-mask", "***");

        String normalizedInspection = TextNormalizer.normalizeForInspection(rawMessage);
        // Strip whitelisted exception tokens individually so an exception word cannot exempt
        // banned words elsewhere in the same message (e.g. "pass kontol").
        String cleanedNormalized = removeExceptionTokens(normalizedInspection, exceptionSet);
        String denseInspection = TextNormalizer.stripSeparators(cleanedNormalized);

        boolean found = false;
        String filteredMessage = rawMessage;

        for (String banned : bannedWords) {
            String cleanBanned = banned.toLowerCase().trim();
            if (cleanBanned.isEmpty()) continue;

            // Method A: Word Boundary Matching on normalized inspection (with exception tokens removed)
            String regex = "(?i)\\b" + Pattern.quote(cleanBanned) + "\\b";
            Pattern pattern = Pattern.compile(regex);
            if (pattern.matcher(cleanedNormalized).find()) {
                found = true;
                if ("BLOCK".equals(action)) {
                    return ModerationResult.block(ModerationRule.PROFANITY,
                            "Pesan mengandung kata terlarang atau tidak pantas.");
                }
                filteredMessage = filteredMessage.replaceAll("(?i)" + Pattern.quote(banned), mask);
            }

            // Method B: Dense string matching (handles bypasses like f.u.c.k, f u c k, b_a_b_i, k.o.n.t.o.l)
            if (denseInspection.contains(cleanBanned)) {
                found = true;
                if ("BLOCK".equals(action)) {
                    return ModerationResult.block(ModerationRule.PROFANITY,
                            "Pesan mengandung kata terlarang atau tidak pantas.");
                }
                filteredMessage = filteredMessage.replaceAll("(?i)" + Pattern.quote(banned), mask);
            }
        }

        if (found) {
            if ("WARN".equals(action)) {
                return ModerationResult.warn(rawMessage, ModerationRule.PROFANITY,
                        "Harap jaga kesopanan bahasa di chat.");
            }
            return ModerationResult.replace(filteredMessage, ModerationRule.PROFANITY, "Kata kasar disensor.");
        }

        return ModerationResult.allow(rawMessage);
    }

    private String removeExceptionTokens(String text, Set<String> exceptions) {
        if (text == null || text.isBlank() || exceptions.isEmpty()) return text == null ? "" : text;
        String[] tokens = text.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String token : tokens) {
            if (!exceptions.contains(token)) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(token);
            }
        }
        return sb.toString();
    }
}
