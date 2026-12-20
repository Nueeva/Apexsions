package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * V5.6 Compact RPG Audio & 4-Level Ducking Music Manager.
 *
 * Ducking priority:
 *   4. World Boss live within 60 blocks (`music.world_boss`)
 *   3. Server Event boost (`music.world_boss` / `sfx.toast_boss` stinger)
 *   2. Kingdom Territory (`music.kingdom_zenithar|solterra|sylvamoor`)
 *   1. Main Lobby (`music.lobby_citadel`)
 *
 * Respects per-player `/hud` music toggle and `/music [on|off|status]`.
 */
public class ApexsionsAudioManager implements Listener, CommandExecutor, TabCompleter {

    public static final double BOSS_RADIUS = 60.0;
    private static final long MUSIC_LOOP_MS = 28_000L;
    private static final long BOSS_LOOP_MS = 21_500L;

    private record TrackState(@NotNull String trackKey, long startedAtMs) {}

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore prefsStore;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, TrackState> activeTracks = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> nearBossMap = new ConcurrentHashMap<>();
    private BukkitTask task;
    private volatile long eventMusicUntilMs = 0L;

    public ApexsionsAudioManager(@NotNull ApexsionsCorePlugin plugin, @NotNull HudPreferenceStore prefsStore) {
        this.plugin = plugin;
        this.prefsStore = prefsStore;
    }

    public void start() {
        stopTask();
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAllPlayers, 60L, 60L); // every 3s
    }

    public void stop() {
        stopTask();
        for (Player player : Bukkit.getOnlinePlayers()) {
            stopCurrentTrack(player);
        }
        activeTracks.clear();
        nearBossMap.clear();
    }

    private void stopTask() {
        if (this.task != null) {
            try {
                this.task.cancel();
            } catch (Throwable ignored) {}
            this.task = null;
        }
    }

    public void triggerEventStinger(long durationMs) {
        this.eventMusicUntilMs = Math.max(this.eventMusicUntilMs, System.currentTimeMillis() + Math.max(0L, durationMs));
    }

    public boolean isNearWorldBoss(@NotNull UUID uuid) {
        return Boolean.TRUE.equals(nearBossMap.get(uuid));
    }

    public void playCustomSound(@Nullable Player player, @NotNull String soundKey, float volume, float pitch) {
        if (player == null || !player.isOnline()) return;
        String key = soundKey.startsWith("apexsions:") ? soundKey : "apexsions:" + soundKey;
        if (key.contains("music.") && !prefsStore.get(player.getUniqueId()).isMusicEnabled()) {
            return;
        }
        try {
            SoundCategory cat = key.contains("music.") ? SoundCategory.MUSIC : SoundCategory.PLAYERS;
            player.playSound(player.getLocation(), key, cat, volume, pitch);
        } catch (Throwable ignored) {}
    }

    public void playSlashSfx(@NotNull Player player, int comboStep) {
        int step = Math.max(1, Math.min(3, comboStep));
        playCustomSound(player, "sfx.slash_" + step, 0.55f, 0.96f + step * 0.04f);
    }

    public void stopCurrentTrack(@NotNull Player player) {
        TrackState prev = activeTracks.remove(player.getUniqueId());
        if (prev != null) {
            try {
                player.stopSound("apexsions:" + prev.trackKey, SoundCategory.MUSIC);
            } catch (Throwable ignored) {}
        }
    }

    private void tickAllPlayers() {
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline()) continue;
            UUID uuid = player.getUniqueId();
            boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(uuid);
            boolean musicEnabled = prefsStore.get(uuid).isMusicEnabled();

            boolean nearBoss = detectNearbyWorldBoss(player);
            nearBossMap.put(uuid, nearBoss);

            if (!hasPack || !musicEnabled) {
                stopCurrentTrack(player);
                continue;
            }

            String desired = resolveDesiredTrack(player, nearBoss, now);
            if (desired == null) {
                stopCurrentTrack(player);
                continue;
            }

            TrackState current = activeTracks.get(uuid);
            long loopMs = "music.world_boss".equals(desired) ? BOSS_LOOP_MS : MUSIC_LOOP_MS;
            if (current == null || !desired.equals(current.trackKey) || (now - current.startedAtMs) >= loopMs) {
                if (current != null && !desired.equals(current.trackKey)) {
                    stopCurrentTrack(player);
                }
                activeTracks.put(uuid, new TrackState(desired, now));
                playCustomSound(player, desired, "music.world_boss".equals(desired) ? 0.55f : 0.35f, 1.0f);
            }
        }
    }

    private @Nullable String resolveDesiredTrack(@NotNull Player player, boolean nearBoss, long now) {
        if (nearBoss) {
            return "music.world_boss";
        }
        if (now < eventMusicUntilMs) {
            return "music.lobby_citadel";
        }
        Location loc = player.getLocation();
        if (loc.getWorld() != null) {
            String wn = loc.getWorld().getName().toLowerCase(Locale.ROOT);
            if (wn.contains("lobby") || wn.contains("spawn")) {
                return "music.lobby_citadel";
            }
        }
        if (plugin.getRegionManager() != null) {
            Optional<Region> regionOpt = plugin.getRegionManager().getRegionAt(loc);
            if (regionOpt.isPresent()) {
                return switch (regionOpt.get().getKey().toUpperCase(Locale.ROOT)) {
                    case "ZENITHAR" -> "music.kingdom_zenithar";
                    case "SOLTERRA" -> "music.kingdom_solterra";
                    case "SYLVAMOOR" -> "music.kingdom_sylvamoor";
                    default -> null;
                };
            }
        }
        return null;
    }

    private boolean detectNearbyWorldBoss(@NotNull Player player) {
        if (player.getWorld() == null) return false;
        try {
            for (Entity entity : player.getNearbyEntities(BOSS_RADIUS, 36.0, BOSS_RADIUS)) {
                if (!(entity instanceof LivingEntity le) || le.isDead() || le instanceof Player) continue;
                String name = entity.getCustomName();
                if (name == null) {
                    var comp = entity.customName();
                    if (comp != null) {
                        name = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(comp);
                    }
                }
                if (name == null) continue;
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.contains("crownsplitter") || lower.contains("oathbreaker")
                        || lower.contains("apex boss") || lower.contains("storm golem")
                        || lower.contains("solar warden") || lower.contains("valerius")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        activeTracks.remove(uuid);
        nearBossMap.remove(uuid);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
            return true;
        }
        HudPreferenceStore.Prefs prefs = prefsStore.get(player.getUniqueId());
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "toggle";
        switch (sub) {
            case "on" -> {
                prefs.setMusicEnabled(true);
                prefsStore.saveAsync();
                player.sendMessage(mm.deserialize("<green>Musik wilayah & World Boss <bold>diaktifkan</bold>.</green>"));
            }
            case "off" -> {
                prefs.setMusicEnabled(false);
                prefsStore.saveAsync();
                stopCurrentTrack(player);
                player.sendMessage(mm.deserialize("<gray>Musik wilayah & World Boss <red><bold>dimatikan</bold></red>.</gray>"));
            }
            case "status" -> {
                TrackState ts = activeTracks.get(player.getUniqueId());
                String track = ts != null ? ts.trackKey : "tidak ada";
                player.sendMessage(mm.deserialize("<#f5c542>Musik RPG</#f5c542> <dark_gray>·</dark_gray> <gray>Status: "
                        + (prefs.isMusicEnabled() ? "<green>AKTIF</green>" : "<red>NONAKTIF</red>")
                        + " <dark_gray>|</dark_gray> Track: <white>" + track + "</white></gray>"));
            }
            default -> {
                boolean next = !prefs.isMusicEnabled();
                prefs.setMusicEnabled(next);
                prefsStore.saveAsync();
                if (!next) {
                    stopCurrentTrack(player);
                }
                player.sendMessage(mm.deserialize(next
                        ? "<green>Musik wilayah & World Boss <bold>diaktifkan</bold>.</green>"
                        : "<gray>Musik wilayah & World Boss <red><bold>dimatikan</bold></red>.</gray>"));
            }
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String pfx = args[0].toLowerCase(Locale.ROOT);
            return List.of("on", "off", "status", "toggle").stream().filter(s -> s.startsWith(pfx)).toList();
        }
        return List.of();
    }
}
