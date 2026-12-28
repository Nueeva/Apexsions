package com.apexsions.core.daily;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.level.xp.XpSource;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * 7-day progressive Daily Login Streak manager (/daily) using Asia/Jakarta (WIB) calendar days.
 * Uses atomic per-player synchronization to prevent double-claim exploits and synchronous
 * flush on shutdown without scheduling Bukkit tasks during onDisable().
 */
public class DailyRewardManager {

    public static final ZoneId WIB_ZONE = ZoneId.of("Asia/Jakarta");

    public record DailyRewardTier(
            int day,
            long rupiah,
            long coreXp,
            int virtualBait,
            @Nullable String crateKeyId,
            int crateKeyAmount,
            int bonusVoteKeys,
            String highlightLabel
    ) {
        public String describeRewards() {
            StringBuilder sb = new StringBuilder();
            sb.append("Rp ").append(String.format("%,d", rupiah));
            if (coreXp > 0) sb.append(" + ").append(coreXp).append(" XP");
            if (virtualBait > 0) sb.append(" + ").append(virtualBait).append(" Umpan");
            if (crateKeyId != null && crateKeyAmount > 0) {
                String niceKey = Character.toUpperCase(crateKeyId.charAt(0)) + crateKeyId.substring(1);
                sb.append(" + ").append(crateKeyAmount).append("x ").append(niceKey).append(" Key");
            }
            if (bonusVoteKeys > 0) {
                sb.append(" + ").append(bonusVoteKeys).append("x Vote Key");
            }
            return sb.toString();
        }
    }

    public static final class StreakRecord {
        private int streak;
        private @Nullable LocalDate lastClaimDate;
        private int totalClaims;

        public StreakRecord(int streak, @Nullable LocalDate lastClaimDate, int totalClaims) {
            this.streak = streak;
            this.lastClaimDate = lastClaimDate;
            this.totalClaims = totalClaims;
        }

        public int getStreak() { return streak; }
        public @Nullable LocalDate getLastClaimDate() { return lastClaimDate; }
        public int getTotalClaims() { return totalClaims; }
    }

    public record ClaimResult(boolean success, int dayClaimed, @Nullable DailyRewardTier tier, String errorMessage) {}

    public static final List<DailyRewardTier> REWARDS = List.of(
            new DailyRewardTier(1, 2_500L, 50L, 10, null, 0, 0, "Langkah Pertama"),
            new DailyRewardTier(2, 4_000L, 75L, 0, "vote", 1, 0, "Semangat Warga"),
            new DailyRewardTier(3, 6_000L, 120L, 20, "common", 1, 0, "Penjelajah Aktif"),
            new DailyRewardTier(4, 8_500L, 160L, 0, "vote", 2, 0, "Dedikasi Kerajaan"),
            new DailyRewardTier(5, 12_000L, 220L, 30, "rare", 1, 0, "Ksatria Setia"),
            new DailyRewardTier(6, 18_000L, 300L, 0, "rare", 1, 3, "Menuju Puncak"),
            new DailyRewardTier(7, 30_000L, 500L, 50, "epic", 1, 2, "Hadiah Puncak 7 Hari")
    );

    private final ApexsionsCorePlugin plugin;
    private final File storageFile;
    private final File configFile;
    private final Clock clock;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, StreakRecord> records = new ConcurrentHashMap<>();
    private volatile List<DailyRewardTier> tiers = List.copyOf(REWARDS);
    private final AtomicBoolean saveScheduled = new AtomicBoolean(false);

    public DailyRewardManager(ApexsionsCorePlugin plugin) {
        this(plugin, new File(plugin.getDataFolder(), "daily-rewards.yml"),
                new File(plugin.getDataFolder(), "daily-rewards-config.yml"),
                Clock.system(WIB_ZONE));
    }

    public DailyRewardManager(ApexsionsCorePlugin plugin, File storageFile, Clock clock) {
        this(plugin, storageFile,
                new File(storageFile.getParentFile() != null ? storageFile.getParentFile() : new File("."), "daily-rewards-config.yml"),
                clock);
    }

    public DailyRewardManager(ApexsionsCorePlugin plugin, File storageFile, File configFile, Clock clock) {
        this.plugin = plugin;
        this.storageFile = storageFile;
        this.configFile = configFile;
        this.clock = clock;
        loadRewardsConfig();
        load();
    }

    public synchronized void load() {
        records.clear();
        if (!storageFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection players = cfg.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                int streak = Math.max(0, players.getInt(key + ".streak", 0));
                int total = Math.max(0, players.getInt(key + ".total-claims", 0));
                String rawDate = players.getString(key + ".last-claim-date");
                LocalDate parsed = (rawDate != null && !rawDate.isBlank()) ? LocalDate.parse(rawDate.trim()) : null;
                records.put(uuid, new StreakRecord(streak, parsed, total));
            } catch (Exception ignored) {}
        }
    }

    public LocalDate todayWib() {
        return LocalDate.now(clock.withZone(WIB_ZONE));
    }

    public StreakRecord getRecord(UUID uuid) {
        return records.getOrDefault(uuid, new StreakRecord(0, null, 0));
    }

    public boolean canClaimToday(UUID uuid) {
        StreakRecord rec = records.get(uuid);
        if (rec == null || rec.lastClaimDate == null) return true;
        return !rec.lastClaimDate.equals(todayWib());
    }

    /**
     * Returns the effective visible streak day (1..7) that will be claimed next,
     * or the current streak day already claimed today.
     */
    public int resolveTargetDay(UUID uuid) {
        StreakRecord rec = records.get(uuid);
        LocalDate today = todayWib();
        if (rec == null || rec.lastClaimDate == null) {
            return 1;
        }
        if (rec.lastClaimDate.equals(today)) {
            return Math.max(1, Math.min(7, rec.streak));
        }
        if (rec.lastClaimDate.equals(today.minusDays(1))) {
            return (rec.streak % 7) + 1;
        }
        // Streak missed (>= 2 days gap) -> resets to Day 1
        return 1;
    }

    /**
     * Returns how many days are already completed in the active 7-day cycle (0..7).
     */
    public int getCompletedDaysInCycle(UUID uuid) {
        StreakRecord rec = records.get(uuid);
        LocalDate today = todayWib();
        if (rec == null || rec.lastClaimDate == null) return 0;
        if (rec.lastClaimDate.equals(today)) {
            return Math.max(1, Math.min(7, rec.streak));
        }
        if (rec.lastClaimDate.equals(today.minusDays(1))) {
            return rec.streak >= 7 ? 0 : Math.max(0, rec.streak);
        }
        return 0;
    }

    public String formatTimeUntilNextReset() {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(WIB_ZONE));
        ZonedDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(WIB_ZONE);
        Duration diff = Duration.between(now, nextMidnight);
        long hours = Math.max(0, diff.toHours());
        long minutes = Math.max(0, diff.toMinutes() % 60);
        return hours + "j " + minutes + "m";
    }

    public List<DailyRewardTier> getTiers() {
        return tiers;
    }

    public DailyRewardTier getTier(int day) {
        List<DailyRewardTier> current = tiers;
        int clamped = Math.max(1, Math.min(current.size(), day));
        return current.get(clamped - 1);
    }

    public synchronized void updateTier(@NotNull DailyRewardTier updated) {
        int day = Math.max(1, Math.min(REWARDS.size(), updated.day()));
        String keyId = (updated.crateKeyId() == null || updated.crateKeyId().isBlank())
                ? null : updated.crateKeyId().trim().toLowerCase(java.util.Locale.ROOT);
        int keyAmt = keyId == null ? 0 : Math.max(0, updated.crateKeyAmount());
        String label = (updated.highlightLabel() == null || updated.highlightLabel().isBlank())
                ? "Hari ke-" + day : updated.highlightLabel().trim();
        if (label.length() > 40) {
            label = label.substring(0, 40).trim();
        }
        DailyRewardTier sanitized = new DailyRewardTier(
                day,
                Math.max(0L, updated.rupiah()),
                Math.max(0L, updated.coreXp()),
                Math.max(0, updated.virtualBait()),
                keyId,
                keyAmt,
                Math.max(0, updated.bonusVoteKeys()),
                label
        );
        List<DailyRewardTier> next = new ArrayList<>(tiers);
        next.set(day - 1, sanitized);
        this.tiers = List.copyOf(next);
        saveRewardsConfigSync();
    }

    public synchronized void resetTierToDefault(int day) {
        int clamped = Math.max(1, Math.min(REWARDS.size(), day));
        updateTier(REWARDS.get(clamped - 1));
    }

    public synchronized void resetAllTiersToDefault() {
        this.tiers = List.copyOf(REWARDS);
        saveRewardsConfigSync();
    }

    public synchronized void loadRewardsConfig() {
        if (!configFile.exists()) {
            this.tiers = List.copyOf(REWARDS);
            saveRewardsConfigSync();
            return;
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(configFile);
        List<DailyRewardTier> loaded = new ArrayList<>(REWARDS.size());
        for (DailyRewardTier def : REWARDS) {
            String path = "rewards.day-" + def.day();
            ConfigurationSection sec = cfg.getConfigurationSection(path);
            if (sec == null) {
                loaded.add(def);
                continue;
            }
            long rupiah = Math.max(0L, sec.getLong("rupiah", def.rupiah()));
            long coreXp = Math.max(0L, sec.getLong("core-xp", def.coreXp()));
            int bait = Math.max(0, sec.getInt("virtual-bait", def.virtualBait()));
            String rawKey = sec.getString("crate-key-id", def.crateKeyId());
            String keyId = (rawKey == null || rawKey.isBlank() || rawKey.equalsIgnoreCase("none"))
                    ? null : rawKey.trim().toLowerCase(java.util.Locale.ROOT);
            int keyAmt = keyId == null ? 0 : Math.max(0, sec.getInt("crate-key-amount", def.crateKeyAmount()));
            int bonusVote = Math.max(0, sec.getInt("bonus-vote-keys", def.bonusVoteKeys()));
            String label = sec.getString("highlight-label", def.highlightLabel());
            if (label == null || label.isBlank()) label = def.highlightLabel();
            if (label.length() > 40) label = label.substring(0, 40).trim();
            loaded.add(new DailyRewardTier(def.day(), rupiah, coreXp, bait, keyId, keyAmt, bonusVote, label));
        }
        this.tiers = List.copyOf(loaded);
    }

    public synchronized void saveRewardsConfigSync() {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.options().setHeader(List.of(
                "Apexsions Daily Login Streak (7-Hari) Rewards Configuration",
                "Diedit otomatis melalui Admin GUI (/daily admin) atau manual lalu jalankan /daily reload.",
                "Data streak pemain tetap disimpan terpisah di daily-rewards.yml."
        ));
        for (DailyRewardTier tier : tiers) {
            String path = "rewards.day-" + tier.day();
            cfg.set(path + ".rupiah", tier.rupiah());
            cfg.set(path + ".core-xp", tier.coreXp());
            cfg.set(path + ".virtual-bait", tier.virtualBait());
            cfg.set(path + ".crate-key-id", tier.crateKeyId() != null ? tier.crateKeyId() : "");
            cfg.set(path + ".crate-key-amount", tier.crateKeyId() != null ? tier.crateKeyAmount() : 0);
            cfg.set(path + ".bonus-vote-keys", tier.bonusVoteKeys());
            cfg.set(path + ".highlight-label", tier.highlightLabel());
        }
        try {
            File parent = configFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            cfg.save(configFile);
        } catch (IOException e) {
            if (plugin != null && plugin.getLogger() != null) {
                plugin.getLogger().log(Level.WARNING, "[DailyReward] Failed to save daily-rewards-config.yml: " + e.getMessage());
            }
        }
    }

    public File getConfigFile() {
        return configFile;
    }

    /**
     * Atomically claims today's daily login reward for the player and delivers all rewards.
     */
    public synchronized ClaimResult claim(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        LocalDate today = todayWib();
        StreakRecord current = records.get(uuid);

        if (current != null && today.equals(current.lastClaimDate)) {
            return new ClaimResult(false, current.streak, null,
                    "Kamu sudah klaim hadiah hari ini. Reset dalam " + formatTimeUntilNextReset() + " (00:00 WIB).");
        }

        int nextDay;
        if (current != null && current.lastClaimDate != null && current.lastClaimDate.equals(today.minusDays(1))) {
            nextDay = (current.streak % 7) + 1;
        } else {
            nextDay = 1;
        }

        int newTotal = (current != null ? current.totalClaims : 0) + 1;
        records.put(uuid, new StreakRecord(nextDay, today, newTotal));
        scheduleSave();

        DailyRewardTier tier = getTier(nextDay);
        deliverRewards(player, tier);
        return new ClaimResult(true, nextDay, tier, "");
    }

    private void deliverRewards(Player player, DailyRewardTier tier) {
        String name = player.getName();
        if (Bukkit.getServer() != null) {
            if (tier.rupiah() > 0) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "ecoadmin give " + name + " " + tier.rupiah() + " rupiah");
            }
            if (tier.crateKeyId() != null && tier.crateKeyAmount() > 0) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crates key give " + name + " " + tier.crateKeyId() + " " + tier.crateKeyAmount());
            }
            if (tier.bonusVoteKeys() > 0) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crates key give " + name + " vote " + tier.bonusVoteKeys());
            }
            if (tier.virtualBait() > 0 && Bukkit.getPluginManager() != null && Bukkit.getPluginManager().isPluginEnabled("ApexsionsFishing")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "fish bait give " + name + " " + tier.virtualBait());
            }
        }
        if (tier.coreXp() > 0 && plugin != null && plugin.getXpService() != null) {
            try {
                plugin.getXpService().awardXp(player.getUniqueId(), tier.coreXp(), XpSource.CUSTOM);
            } catch (Throwable ignored) {}
        }

        player.sendMessage(mm.deserialize(
                "<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Klaim <gold>Hari ke-" + tier.day()
                        + "</gold> berhasil!</green> <gray>Hadiah:</gray> <white>" + tier.describeRewards() + "</white>"
        ));
        if (player.getLocation() != null) {
            player.playSound(player.getLocation(),
                    tier.day() == 7 ? "minecraft:ui.toast.challenge_complete" : "minecraft:entity.player.levelup",
                    0.95f, tier.day() == 7 ? 1.15f : 1.3f);
        }

        if (tier.day() == 7 && Bukkit.getServer() != null) {
            Bukkit.broadcast(mm.deserialize(
                    "<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <white><player></white> "
                            + "<gray>menuntaskan <gold>Streak 7 Hari Berturut-turut</gold> dan membawa pulang</gray> "
                            + "<white><rewards></white>!",
                    Placeholder.unparsed("player", name),
                    Placeholder.unparsed("rewards", tier.describeRewards())
            ));
            if (plugin != null && plugin.getNativeToastManager() != null) {
                plugin.getNativeToastManager().broadcastToast(
                        com.apexsions.core.ui.NativeToastManager.ToastFrame.CHALLENGE,
                        new org.bukkit.inventory.ItemStack(org.bukkit.Material.CHEST),
                        "<#f5c542><bold>Streak 7 Hari!</bold></#f5c542>",
                        "<white>" + mm.escapeTags(name) + "</white> <gray>raih hadiah puncak!</gray>",
                        false, "daily7:" + name
                );
            }
        } else if (plugin != null && plugin.getNativeToastManager() != null) {
            plugin.getNativeToastManager().sendToast(
                    player,
                    com.apexsions.core.ui.NativeToastManager.ToastFrame.TASK,
                    new org.bukkit.inventory.ItemStack(org.bukkit.Material.SUNFLOWER),
                    "<#4ade80><bold>Daily Hari ke-" + tier.day() + "</bold></#4ade80>",
                    "<gray>Hadiah login harian diklaim!</gray>"
            );
        }
    }

    public synchronized void resetPlayer(UUID uuid) {
        records.remove(uuid);
        scheduleSave();
    }

    private void scheduleSave() {
        if (plugin == null || !plugin.isEnabled() || Bukkit.getServer() == null) {
            saveSync();
            return;
        }
        if (saveScheduled.compareAndSet(false, true)) {
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
                saveScheduled.set(false);
                saveSync();
            }, 40L);
        }
    }

    public synchronized void saveSync() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<UUID, StreakRecord> entry : records.entrySet()) {
            String path = "players." + entry.getKey();
            StreakRecord rec = entry.getValue();
            cfg.set(path + ".streak", rec.streak);
            cfg.set(path + ".total-claims", rec.totalClaims);
            cfg.set(path + ".last-claim-date", rec.lastClaimDate != null ? rec.lastClaimDate.toString() : "");
        }
        try {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            cfg.save(storageFile);
        } catch (IOException e) {
            if (plugin != null && plugin.getLogger() != null) {
                plugin.getLogger().log(Level.WARNING, "[DailyReward] Failed to save daily-rewards.yml: " + e.getMessage());
            }
        }
    }
}
