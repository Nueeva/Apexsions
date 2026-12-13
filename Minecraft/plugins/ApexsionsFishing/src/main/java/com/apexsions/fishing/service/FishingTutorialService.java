package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Contextual ("Just-in-Time") onboarding tutorial manager for ApexsionsFishing.
 * Teaches one mechanic at a time right when the player performs it — never dumps walls of text
 * and never repeats a prompt once that milestone is completed.
 */
public class FishingTutorialService {

    public static final String STEP_FIRST_CAST = "first_cast";
    public static final String STEP_FIRST_MINIGAME = "first_minigame";
    public static final String STEP_FIRST_CATCH = "first_catch";
    public static final String STEP_FIRST_AREA = "first_area";

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingTutorialService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.contextual-tutorials", true);
    }

    public boolean hasCompleted(@NotNull Player player, @NotNull String stepId) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        return stats.hasCompletedTutorial(stepId);
    }

    public void markCompleted(@NotNull Player player, @NotNull String stepId) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (stats.completeTutorial(stepId)) {
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        }
    }

    public void promptOnFirstCast(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_CAST)) return;
        player.sendMessage(plugin.prefixedMessage(
                "<aqua>Tips:</aqua> <white>Tekan <yellow>Klik Kiri</yellow> atau <yellow>Shift</yellow> saat kail di air untuk <aqua>Shake</aqua> agar ikan lebih cepat menyambar.</white>"));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.45f, 1.5f);
    }

    public void completeFirstShake(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_CAST)) return;
        markCompleted(player, STEP_FIRST_CAST);
    }

    public void promptOnFirstMinigame(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_MINIGAME)) return;
        player.sendMessage(plugin.prefixedMessage(
                "<gold>Tips Reel:</gold> <white>Klik berulang atau tahan <yellow>Shift</yellow> agar ikon <gold>◆</gold> tetap berada di zona <green>hijau</green>!</white>"));
    }

    public void completeFirstMinigame(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_MINIGAME)) return;
        markCompleted(player, STEP_FIRST_MINIGAME);
    }

    public void promptOnFirstCatch(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_CATCH)) return;
        markCompleted(player, STEP_FIRST_CATCH);
        player.sendMessage(plugin.prefixedMessage(
                "<green>Tangkapan pertama!</green> <gray>Jual ikan di <yellow>/fish sell</yellow>, simpan di <yellow>/vault</yellow>, atau cek misi harian di <yellow>/fish bounty</yellow>.</gray>"));
    }

    public void promptOnFirstFishingArea(@NotNull Player player) {
        if (!isEnabled() || hasCompleted(player, STEP_FIRST_AREA)) return;
        markCompleted(player, STEP_FIRST_AREA);
        player.sendMessage(plugin.prefixedMessage(
                "<aqua>Area Berkah:</aqua> <gray>Kolam ini memiliki boost otomatis + <yellow>Aura Komunitas</yellow> saat memancing ramai-ramai!</gray>"));
    }
}
