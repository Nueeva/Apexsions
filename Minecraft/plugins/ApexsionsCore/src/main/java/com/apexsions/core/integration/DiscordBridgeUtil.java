package com.apexsions.core.integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/**
 * Zero-dependency reflection bridge for DiscordSRV.
 * Safely forwards server announcements (Vote Party, World Bosses, rare catches)
 * to the configured DiscordSRV "global" channel without requiring a compile-time dependency.
 */
public final class DiscordBridgeUtil {

    private static final int MAX_MESSAGE_LENGTH = 1900;

    private DiscordBridgeUtil() {}

    /**
     * Sanitizes mentions (@everyone / @here) and enforces Discord's message length cap.
     */
    public static String sanitizeMessage(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim()
                .replace("@everyone", "@\u200beveryone")
                .replace("@here", "@\u200bhere");
        if (cleaned.length() > MAX_MESSAGE_LENGTH) {
            cleaned = cleaned.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
        }
        return cleaned;
    }

    /**
     * Sends a Markdown announcement to the DiscordSRV "global" text channel (falling back to main channel).
     *
     * @param markdown Discord-formatted text
     * @return true if DiscordSRV was active and the message was queued cleanly, false otherwise
     */
    public static boolean sendGlobalAnnouncement(String markdown) {
        String safe = sanitizeMessage(markdown);
        if (safe.isEmpty()) return false;

        try {
            if (Bukkit.getServer() == null || Bukkit.getPluginManager() == null) {
                return false;
            }
            Plugin discordPlugin = Bukkit.getPluginManager().getPlugin("DiscordSRV");
            if (discordPlugin == null || !discordPlugin.isEnabled()) {
                return false;
            }

            Class<?> srvClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
            Object srv = srvClass.getMethod("getPlugin").invoke(null);
            if (srv == null) return false;

            Object channel = null;
            try {
                Method byName = srvClass.getMethod("getDestinationTextChannelForGameChannelName", String.class);
                channel = byName.invoke(srv, "global");
            } catch (NoSuchMethodException ignored) {}

            if (channel == null) {
                try {
                    channel = srvClass.getMethod("getMainTextChannel").invoke(srv);
                } catch (NoSuchMethodException ignored) {}
            }
            if (channel == null) return false;

            Method sendMessage = channel.getClass().getMethod("sendMessage", CharSequence.class);
            Object action = sendMessage.invoke(channel, safe);
            if (action != null) {
                action.getClass().getMethod("queue").invoke(action);
                return true;
            }
        } catch (Throwable ignored) {
            // DiscordSRV absent, booting, or incompatible version: stay silent and never disrupt gameplay.
        }
        return false;
    }
}
