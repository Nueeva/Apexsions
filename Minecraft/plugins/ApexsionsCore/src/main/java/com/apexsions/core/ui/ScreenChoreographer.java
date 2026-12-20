package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * V5.6 ScreenChoreographer — Central 7-Zone Anti-Collision Coordinator.
 *
 * Keeps V5.5 Custom HUD, 8 Painted Menus, TAB Scoreboard, and all 6 V5.6 native Java RPG
 * systems synchronized with ZERO overlapping banners, toasts, or action bars:
 *   1. Fishing minigame lock suppresses territory banners & defers non-critical toasts,
 *      then flushes queued toasts cleanly as soon as the catch finishes.
 *   2. World Boss choreography staggers Boss Ribbon Banner + War Horn (t=0) ->
 *      CHALLENGE Toast (t=+1.5s) -> event music stinger -> Top HUD `⚔ BOSS AKTIF`.
 */
public class ScreenChoreographer {

    private final ApexsionsCorePlugin plugin;
    private final ApexsionsHudManager hudManager;
    private final NativeToastManager toastManager;
    private final ActionBarArbiter actionBarArbiter;
    private final ApexsionsAudioManager audioManager;
    private final Set<UUID> activeFishingMinigames = ConcurrentHashMap.newKeySet();

    public ScreenChoreographer(
            @Nullable ApexsionsCorePlugin plugin,
            @Nullable ApexsionsHudManager hudManager,
            @Nullable NativeToastManager toastManager,
            @Nullable ActionBarArbiter actionBarArbiter,
            @Nullable ApexsionsAudioManager audioManager
    ) {
        this.plugin = plugin;
        this.hudManager = hudManager;
        this.toastManager = toastManager;
        this.actionBarArbiter = actionBarArbiter;
        this.audioManager = audioManager;
    }

    public boolean isFishingMinigameActive(@NotNull UUID uuid) {
        return activeFishingMinigames.contains(uuid);
    }

    public void setFishingMinigameActive(@NotNull UUID uuid, boolean active) {
        if (active) {
            activeFishingMinigames.add(uuid);
        } else {
            boolean removed = activeFishingMinigames.remove(uuid);
            if (removed && toastManager != null && Bukkit.getServer() != null) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) {
                    toastManager.flushPlayer(p);
                }
            }
        }
    }

    public boolean shouldSuppressRegionBanner(@NotNull UUID uuid) {
        return activeFishingMinigames.contains(uuid);
    }

    public void triggerWorldBossChoreography(
            @NotNull String bossName,
            @NotNull String subtitle,
            @Nullable ItemStack icon
    ) {
        // t = 0.0s: Boss Ribbon Banner + War Horn audio + event music cue
        if (hudManager != null) {
            hudManager.broadcastBossBanner(bossName, subtitle);
        }
        if (audioManager != null) {
            audioManager.triggerEventStinger(20_000L);
            for (Player p : Bukkit.getOnlinePlayers()) {
                audioManager.playCustomSound(p, "sfx.toast_boss", 0.55f, 1.0f);
            }
        }
        // t = +1.5s (30 ticks): Staggered CHALLENGE Toast in upper-right above Scoreboard
        Runnable toastTask = () -> {
            if (toastManager != null) {
                toastManager.broadcastToast(
                        NativeToastManager.ToastFrame.CHALLENGE,
                        icon,
                        "<#ef4444><bold>" + bossName + "</bold></#ef4444>",
                        "<#fde047>" + subtitle + "</#fde047>",
                        true,
                        "boss:" + bossName
                );
            }
        };
        if (plugin != null && plugin.isEnabled() && Bukkit.getServer() != null) {
            Bukkit.getScheduler().runTaskLater(plugin, toastTask, 30L);
        } else {
            toastTask.run();
        }
    }

    public void clearPlayer(@NotNull UUID uuid) {
        activeFishingMinigames.remove(uuid);
        if (actionBarArbiter != null) {
            actionBarArbiter.release(uuid);
        }
    }
}
