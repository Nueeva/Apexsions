package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Server-wide Global Fishing Surge (Frenzy Booster) event service.
 * Supports scheduled community surges AND non-P2W Webstore Global Booster activations
 * via `/fish surge start <minutes> [playerName]`.
 */
public class FishingSurgeService {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private volatile boolean active = false;
    private volatile long endEpochMs = 0L;
    private volatile long totalDurationMs = 1L;
    private volatile String activatedBy = "Server";
    private BossBar bossBar;
    private BukkitTask tickTask;
    private BukkitTask autoScheduleTask;

    public FishingSurgeService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public void startScheduler() {
        stopScheduler();
        if (!plugin.isEnabled()) return;
        if (!plugin.getConfig().getBoolean("settings.surge.auto-enabled", true)) return;
        int intervalMin = Math.max(30, plugin.getConfig().getInt("settings.surge.auto-interval-minutes", 180));
        int durationMin = Math.max(5, plugin.getConfig().getInt("settings.surge.default-duration-minutes", 15));
        long periodTicks = intervalMin * 60L * 20L;
        this.autoScheduleTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!active) {
                startSurge(durationMin, null);
            }
        }, periodTicks, periodTicks);
    }

    public void stopScheduler() {
        if (autoScheduleTask != null) {
            autoScheduleTask.cancel();
            autoScheduleTask = null;
        }
    }

    public boolean isActive() {
        if (!active) return false;
        if (System.currentTimeMillis() >= endEpochMs) {
            return false;
        }
        return true;
    }

    public double getLuckMultiplier() {
        return isActive() ? Math.max(1.0, plugin.getConfig().getDouble("settings.surge.luck-multiplier", 2.0)) : 1.0;
    }

    public double getWeightMultiplier() {
        return isActive() ? Math.max(1.0, plugin.getConfig().getDouble("settings.surge.weight-multiplier", 1.5)) : 1.0;
    }

    public double getTreasureMultiplier() {
        return isActive() ? Math.max(1.0, plugin.getConfig().getDouble("settings.surge.treasure-multiplier", 1.5)) : 1.0;
    }

    public long getRemainingSeconds() {
        if (!isActive()) return 0L;
        return Math.max(0L, (endEpochMs - System.currentTimeMillis()) / 1000L);
    }

    public @NotNull String getActivatedBy() {
        return activatedBy;
    }

    public synchronized void startSurge(int minutes, @Nullable String activator) {
        int clampedMin = Math.max(1, Math.min(180, minutes));
        long addMs = clampedMin * 60_000L;
        long now = System.currentTimeMillis();

        if (isActive()) {
            // Extend existing surge cleanly if stacked
            this.endEpochMs += addMs;
            this.totalDurationMs = Math.max(1L, this.endEpochMs - now);
        } else {
            this.endEpochMs = now + addMs;
            this.totalDurationMs = addMs;
        }
        this.activatedBy = (activator != null && !activator.isBlank()) ? activator.trim() : "Event Apexsions";
        this.active = true;

        if (bossBar == null) {
            bossBar = BossBar.bossBar(buildBarTitle(), 1.0f, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_10);
        } else {
            bossBar.name(buildBarTitle());
            bossBar.progress(1.0f);
        }

        if (Bukkit.getServer() != null) {
            Component announce = mm.deserialize(
                    plugin.getMessagePrefix()
                            + "<aqua><bold>FISHING SURGE AKTIF!</bold></aqua> <gray>Diaktifkan oleh <gold><who></gold> selama <yellow>"
                            + clampedMin + " menit</yellow> (<green>2x Luck</green>, <gold>1.5x Bobot</gold>, <light_purple>1.5x Buku/Harta</light_purple>).</gray>",
                    Placeholder.unparsed("who", this.activatedBy)
            );
            Bukkit.broadcast(announce);
            try {
                if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                    com.apexsions.core.api.ApexsionsCoreProvider.get().broadcastToast(
                            "GOAL",
                            new org.bukkit.inventory.ItemStack(org.bukkit.Material.FISHING_ROD),
                            "<aqua><bold>Fishing Surge Aktif!</bold></aqua>",
                            "<yellow>" + clampedMin + " menit · 2x Luck & 1.5x Bobot!</yellow>",
                            false, "fishing_surge"
                    );
                }
            } catch (Throwable ignored) {}
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showBossBar(bossBar);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.35f);
            }
        }

        if (tickTask == null && plugin.isEnabled()) {
            tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        }
    }

    public synchronized boolean stopSurge(boolean broadcastEnd) {
        if (!active && tickTask == null) return false;
        this.active = false;
        this.endEpochMs = 0L;
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (bossBar != null && Bukkit.getServer() != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                try {
                    p.hideBossBar(bossBar);
                } catch (Throwable ignored) {}
            }
        }
        if (broadcastEnd && Bukkit.getServer() != null) {
            Bukkit.broadcast(plugin.prefixedMessage("<gray>Global <aqua>Fishing Surge</aqua> telah berakhir. Terima kasih sudah memancing bersama!</gray>"));
        }
        return true;
    }

    public void showBarToPlayer(@NotNull Player player) {
        if (isActive() && bossBar != null) {
            player.showBossBar(bossBar);
        }
    }

    private void tick() {
        if (!active) {
            stopSurge(false);
            return;
        }
        long remain = endEpochMs - System.currentTimeMillis();
        if (remain <= 0L) {
            stopSurge(true);
            return;
        }
        if (bossBar != null) {
            float progress = (float) Math.max(0.0, Math.min(1.0, (double) remain / (double) Math.max(1L, totalDurationMs)));
            bossBar.progress(progress);
            bossBar.name(buildBarTitle());
            if (Bukkit.getServer() != null) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.showBossBar(bossBar);
                }
            }
        }
    }

    private Component buildBarTitle() {
        long sec = getRemainingSeconds();
        String timeStr = String.format("%02d:%02d", sec / 60, sec % 60);
        return mm.deserialize(
                "<aqua><bold>FISHING SURGE</bold></aqua> <dark_gray>|</dark_gray> <green>2x Luck</green> <dark_gray>·</dark_gray> <gold>1.5x Bobot</gold> <dark_gray>|</dark_gray> <yellow>"
                        + timeStr + "</yellow> <dark_gray>(</dark_gray><white><who></white><dark_gray>)</dark_gray>",
                Placeholder.unparsed("who", activatedBy)
        );
    }

    public void shutdownSync() {
        stopScheduler();
        stopSurge(false);
    }
}
