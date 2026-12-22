package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishRarity;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Timed Fishing Derby Tournament (/fish derby) with 5 rotating competition modes.
 * Scores fish catches per active mode, tracks live standings on a BossBar,
 * and pays out Top-3 Rupiah, Core XP, and Virtual Bait rewards cleanly when finished.
 */
public class FishingDerbyService {

    public enum DerbyMode {
        RARITY_POINTS("Poin Kelangkaan", "Poin rarity + bonus bobot"),
        BIGGEST_FISH("Ikan Terbesar", "Skor dari tangkapan terberat"),
        MOST_CATCHES("Paling Banyak", "1 poin per ekor ikan"),
        SMALLEST_FISH("Ikan Terkecil", "Semakin ringan semakin tinggi"),
        TOTAL_WEIGHT("Total Bobot", "Akumulasi total kg tangkapan");

        private final String displayName;
        private final String shortRule;

        DerbyMode(String displayName, String shortRule) {
            this.displayName = displayName;
            this.shortRule = shortRule;
        }

        public @NotNull String getDisplayName() { return displayName; }
        public @NotNull String getShortRule() { return shortRule; }

        public static @Nullable DerbyMode fromString(@Nullable String raw) {
            if (raw == null || raw.isBlank()) return null;
            String k = raw.trim().toUpperCase(Locale.ROOT);
            for (DerbyMode m : values()) {
                if (m.name().equals(k)) return m;
            }
            return null;
        }
    }

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private volatile boolean active = false;
    private volatile long endEpochMs = 0L;
    private volatile long totalDurationMs = 1L;
    private volatile DerbyMode activeMode = DerbyMode.RARITY_POINTS;
    private int rotationCursor = 0;
    private final Map<UUID, DerbyScore> scores = new ConcurrentHashMap<>();
    private BossBar bossBar;
    private BukkitTask tickTask;

    public FishingDerbyService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isActive() {
        return active && System.currentTimeMillis() < endEpochMs;
    }

    public long getRemainingSeconds() {
        if (!isActive()) return 0L;
        return Math.max(0L, (endEpochMs - System.currentTimeMillis()) / 1000L);
    }

    public static int calculateCatchPoints(@NotNull FishRarity rarity, double weightKg) {
        int base = switch (rarity) {
            case COMMON -> 10;
            case UNCOMMON -> 22;
            case RARE -> 50;
            case EPIC -> 110;
            case LEGENDARY -> 260;
            case SECRET -> 650;
        };
        int weightBonus = (int) Math.min(250L, Math.round(Math.max(0.0, weightKg) * 0.5));
        return base + weightBonus;
    }

    public static int calculateModePoints(@NotNull DerbyMode mode, @NotNull FishRarity rarity, double weightKg) {
        double safeW = Math.max(0.01, Double.isFinite(weightKg) ? weightKg : 0.01);
        return switch (mode) {
            case RARITY_POINTS -> calculateCatchPoints(rarity, safeW);
            case BIGGEST_FISH -> (int) Math.round(safeW * 100.0);
            case MOST_CATCHES -> 1;
            case SMALLEST_FISH -> Math.max(1, (int) Math.round(1000.0 / Math.max(0.10, safeW)));
            case TOTAL_WEIGHT -> Math.max(1, (int) Math.round(safeW * 10.0));
        };
    }

    public @NotNull DerbyMode getActiveMode() {
        return activeMode;
    }

    public synchronized void startDerby(int minutes) {
        DerbyMode[] modes = DerbyMode.values();
        DerbyMode next = modes[Math.floorMod(rotationCursor++, modes.length)];
        startDerby(minutes, next);
    }

    public synchronized void startDerby(int minutes, @Nullable DerbyMode explicitMode) {
        int clamped = Math.max(2, Math.min(60, minutes));
        stopDerby(false);

        scores.clear();
        this.activeMode = explicitMode != null ? explicitMode : DerbyMode.RARITY_POINTS;
        long now = System.currentTimeMillis();
        this.totalDurationMs = clamped * 60_000L;
        this.endEpochMs = now + this.totalDurationMs;
        this.active = true;

        if (bossBar == null) {
            bossBar = BossBar.bossBar(buildBarTitle(), 1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        } else {
            bossBar.name(buildBarTitle());
            bossBar.progress(1.0f);
        }

        if (Bukkit.getServer() != null) {
            Bukkit.broadcast(plugin.prefixedMessage(
                    "<gold><bold>APEXSIONS FISHING DERBY DIMULAI!</bold></gold> <gray>Mode: <aqua><bold>"
                            + activeMode.getDisplayName() + "</bold></aqua> (" + activeMode.getShortRule()
                            + ") · <yellow>" + clamped + " menit</yellow>! Cek: <white>/fish derby</white>.</gray>"));
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showBossBar(bossBar);
                p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, 0.55f, 1.2f);
            }
        }

        if (plugin.isEnabled()) {
            tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        }
    }

    public void recordCatch(@NotNull Player player, @NotNull FishRarity rarity, double weightKg) {
        if (!isActive()) return;
        DerbyMode mode = this.activeMode;
        int catchPts = calculateModePoints(mode, rarity, weightKg);
        scores.compute(player.getUniqueId(), (uuid, existing) -> {
            if (existing == null) {
                return new DerbyScore(uuid, player.getName(), catchPts, 1, weightKg, weightKg, weightKg);
            }
            int nextPts = switch (mode) {
                case BIGGEST_FISH, SMALLEST_FISH -> Math.max(existing.points, catchPts);
                default -> existing.points + catchPts;
            };
            double nextBest = Math.max(existing.bestWeight, weightKg);
            double nextTotal = existing.totalWeight + weightKg;
            double nextSmall = Math.min(existing.smallestWeight, weightKg);
            return new DerbyScore(uuid, player.getName(), nextPts, existing.fishCount + 1, nextBest, nextTotal, nextSmall);
        });
    }

    public @NotNull List<DerbyScore> getTopStandings(int limit) {
        List<DerbyScore> sorted = new ArrayList<>(scores.values());
        sorted.sort(Comparator.comparingInt(DerbyScore::points).reversed()
                .thenComparing(Comparator.comparingDouble(DerbyScore::bestWeight).reversed()));
        return sorted.size() > limit ? sorted.subList(0, limit) : sorted;
    }

    public void showBarToPlayer(@NotNull Player player) {
        if (isActive() && bossBar != null) {
            player.showBossBar(bossBar);
        }
    }

    public synchronized boolean stopDerby(boolean payoutRewards) {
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
        if (payoutRewards) {
            concludeAndPayTopThree();
        }
        return true;
    }

    private void concludeAndPayTopThree() {
        List<DerbyScore> top = getTopStandings(3);
        if (Bukkit.getServer() == null) return;
        if (top.isEmpty()) {
            Bukkit.broadcast(plugin.prefixedMessage("<gray>Fishing Derby selesai tanpa tangkapan peserta.</gray>"));
            return;
        }

        long[] rupiahRewards = {25000L, 15000L, 8000L};
        long[] xpRewards = {500L, 300L, 150L};
        int[] baitRewards = {50, 30, 15};

        Bukkit.broadcast(plugin.prefixedMessage("<gold><bold>HASIL APEXSIONS FISHING DERBY</bold></gold>"));
        for (int i = 0; i < top.size(); i++) {
            DerbyScore s = top.get(i);
            long rp = rupiahRewards[i];
            long xp = xpRewards[i];
            int bait = baitRewards[i];

            try {
                if (ApexsionsEconomyProvider.isAvailable()) {
                    ApexsionsEconomyProvider.get().deposit(s.uuid, "rupiah", rp);
                }
            } catch (Throwable ignored) {}
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    ApexsionsCoreProvider.get().addXp(s.uuid, xp, XpSource.FISHING);
                }
            } catch (Throwable ignored) {}
            plugin.getVaultStorage().getStats(s.uuid).addVirtualBait(bait);
            plugin.getVaultStorage().savePlayerData(s.uuid);

            boolean sentPerViewer = false;
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    var coreApi = ApexsionsCoreProvider.get();
                    String rKey = coreApi.getPlayerRankKey(s.uuid);
                    int place = i + 1;
                    coreApi.broadcastPerViewer(hasPack -> mm.deserialize(
                            "<gold>#" + place + "</gold> "
                                    + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rKey, hasPack)
                                    + " <white><bold><name></bold></white> <dark_gray>·</dark_gray> <yellow>"
                                    + s.points + " pts</yellow> <gray>(" + s.fishCount + " ekor · Hadiah Rp "
                                    + String.format("%,d", rp) + " + " + bait + " Umpan)</gray>",
                            Placeholder.unparsed("name", s.playerName)
                    ));
                    sentPerViewer = true;
                }
            } catch (Throwable ignored) {}
            if (!sentPerViewer) {
                Bukkit.broadcast(mm.deserialize(
                        "<gold>#" + (i + 1) + "</gold> <white><bold><name></bold></white> <dark_gray>·</dark_gray> <yellow>"
                                + s.points + " pts</yellow> <gray>(" + s.fishCount + " ekor · Hadiah Rp "
                                + String.format("%,d", rp) + " + " + bait + " Umpan)</gray>",
                        Placeholder.unparsed("name", s.playerName)
                ));
            }
            Player online = Bukkit.getPlayer(s.uuid);
            if (online != null && online.isOnline()) {
                online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.15f);
                try {
                    if (ApexsionsCoreProvider.isAvailable()) {
                        ApexsionsCoreProvider.get().sendToast(
                                online, "GOAL",
                                new org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLD_BLOCK),
                                "<gold><bold>Juara #" + (i + 1) + " Derby!</bold></gold>",
                                "<yellow>" + s.points + " pts · Rp " + String.format("%,d", rp) + "</yellow>"
                        );
                    }
                } catch (Throwable ignored) {}
            }
        }
    }

    private void tick() {
        if (!active) {
            stopDerby(false);
            return;
        }
        long remain = endEpochMs - System.currentTimeMillis();
        if (remain <= 0L) {
            stopDerby(true);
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
        List<DerbyScore> top = getTopStandings(1);
        if (top.isEmpty()) {
            return mm.deserialize("<gold><bold>DERBY · " + activeMode.getDisplayName() + "</bold></gold> <dark_gray>|</dark_gray> <gray>Belum ada peserta</gray> <dark_gray>|</dark_gray> <yellow>" + timeStr + "</yellow>");
        }
        DerbyScore lead = top.get(0);
        return mm.deserialize(
                "<gold><bold>DERBY · " + activeMode.getDisplayName() + "</bold></gold> <dark_gray>|</dark_gray> <white>#1 <leader></white> <aqua>("
                        + lead.points + " pts)</aqua> <dark_gray>|</dark_gray> <yellow>" + timeStr + "</yellow>",
                Placeholder.unparsed("leader", lead.playerName)
        );
    }

    public void shutdownSync() {
        stopDerby(false);
    }

    public record DerbyScore(UUID uuid, String playerName, int points, int fishCount, double bestWeight,
                             double totalWeight, double smallestWeight) {
        public DerbyScore(UUID uuid, String playerName, int points, int fishCount, double bestWeight) {
            this(uuid, playerName, points, fishCount, bestWeight, bestWeight, bestWeight);
        }
    }
}
