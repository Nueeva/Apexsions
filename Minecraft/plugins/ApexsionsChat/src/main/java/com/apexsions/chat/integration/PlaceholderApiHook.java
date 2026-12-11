package com.apexsions.chat.integration;

import com.apexsions.chat.ApexsionsChatPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class PlaceholderApiHook extends PlaceholderExpansion {

    private static final long CACHE_TTL_MS = 15_000L;

    private record CachedInt(int value, long updatedAt) {}

    private final ApexsionsChatPlugin plugin;
    private final Map<UUID, CachedInt> unreadMailCache = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> unreadMailInFlight = new ConcurrentHashMap<>();
    private final AtomicInteger openReportsCount = new AtomicInteger(0);
    private final AtomicLong openReportsUpdatedAt = new AtomicLong(0L);
    private final AtomicBoolean openReportsInFlight = new AtomicBoolean(false);

    public PlaceholderApiHook(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "apexsionschat";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Apexsions";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (offlinePlayer == null) return "";

        switch (params.toLowerCase()) {
            case "channel":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    return plugin.getChannelManager().getPlayerChannel(offlinePlayer.getPlayer()).getName();
                }
                return "Global";

            case "unread_mail":
                return String.valueOf(getCachedUnreadMail(offlinePlayer.getUniqueId()));

            case "open_reports":
                return String.valueOf(getCachedOpenReports());

            default:
                return null;
        }
    }

    private int getCachedUnreadMail(UUID uuid) {
        long now = System.currentTimeMillis();
        CachedInt cached = unreadMailCache.get(uuid);
        if (cached == null || (now - cached.updatedAt()) > CACHE_TTL_MS) {
            if (unreadMailInFlight.putIfAbsent(uuid, Boolean.TRUE) == null && plugin.getMailRepository() != null) {
                plugin.getMailRepository().countUnreadMailAsync(uuid)
                        .whenComplete((count, err) -> {
                            if (err == null && count != null) {
                                unreadMailCache.put(uuid, new CachedInt(count, System.currentTimeMillis()));
                            }
                            unreadMailInFlight.remove(uuid);
                        });
            }
        }
        return cached != null ? cached.value() : 0;
    }

    private int getCachedOpenReports() {
        long now = System.currentTimeMillis();
        if ((now - openReportsUpdatedAt.get()) > CACHE_TTL_MS) {
            if (openReportsInFlight.compareAndSet(false, true) && plugin.getReportRepository() != null) {
                plugin.getReportRepository().countOpenReportsAsync()
                        .whenComplete((count, err) -> {
                            if (err == null && count != null) {
                                openReportsCount.set(count);
                                openReportsUpdatedAt.set(System.currentTimeMillis());
                            }
                            openReportsInFlight.set(false);
                        });
            }
        }
        return openReportsCount.get();
    }
}
