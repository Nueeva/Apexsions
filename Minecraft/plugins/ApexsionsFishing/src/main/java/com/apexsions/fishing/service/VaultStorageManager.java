package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.api.Permissions;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.FishingVaultGUI;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.model.TrapRecord;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Manages player fishing vault & stats persistence with async debounced saves,
 * concurrent open-session protection, and asynchronously cached Top Angler leaderboards.
 */
public class VaultStorageManager {

    private static final long SAVE_DEBOUNCE_TICKS = 10L;
    private static final long LEADERBOARD_REFRESH_TICKS = 1200L; // 60 seconds

    private final @Nullable ApexsionsFishing plugin;
    private final File dataFolder;
    private final Logger logger;
    private final int fallbackDefaultPages;
    private final int fallbackMaxPages;

    private final Map<UUID, PlayerVaultData> vaultCache = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerFishingStats> statsCache = new ConcurrentHashMap<>();
    private final Map<UUID, FishingVaultGUI> activeVaultSessions = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> pendingSaveTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Object> fileLocks = new ConcurrentHashMap<>();

    // Cached leaderboard snapshots (read-only O(1) access on main thread & PAPI)
    private volatile List<PlayerFishingStats> cachedTopHeaviest = List.of();
    private volatile List<PlayerFishingStats> cachedTopWeight = List.of();
    private volatile List<PlayerFishingStats> cachedTopFish = List.of();
    private volatile Map<UUID, Integer> cachedRankByUuid = Map.of();
    private BukkitTask leaderboardRefreshTask;

    private record PlayerSaveSnapshot(
            UUID uuid,
            @Nullable Integer unlockedPages,
            @Nullable Map<Integer, ItemStack[]> pages,
            @Nullable Long totalCaught,
            @Nullable Double totalWeight,
            @Nullable Double heaviestWeight,
            @Nullable String heaviestName,
            @Nullable Integer secretCatches,
            @Nullable Integer virtualBait,
            @Nullable Long entropy,
            @Nullable Boolean autoFishingEnabled,
            @Nullable Boolean autoTrashJunk,
            @Nullable Boolean autoSellOverflow,
            @Nullable Boolean preferDiamondCurrency,
            @Nullable Map<String, Double> personalBests,
            @Nullable Integer pityCounter,
            @Nullable Set<String> completedTutorials,
            @Nullable Set<String> claimedBounties,
            @Nullable String selectedBobber,
            @Nullable Set<String> unlockedBobbers,
            @Nullable Map<String, Integer> skillLevels,
            @Nullable Set<String> claimedDeliveries,
            @Nullable List<TrapRecord> traps,
            @Nullable Integer guideStepMask
    ) {}

    public VaultStorageManager(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "userdata");
        this.logger = plugin.getLogger();
        this.fallbackDefaultPages = plugin.getConfig().getInt("settings.vault.default-unlocked-pages", 1);
        this.fallbackMaxPages = plugin.getMaxVaultPages();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    /**
     * Standalone constructor for unit testing without a live Bukkit server.
     */
    public VaultStorageManager(@NotNull File dataFolder, int defaultUnlockedPages, int maxPages, @NotNull Logger logger) {
        this.plugin = null;
        this.dataFolder = dataFolder;
        this.logger = logger;
        this.fallbackDefaultPages = Math.max(1, defaultUnlockedPages);
        this.fallbackMaxPages = Math.max(1, Math.min(PlayerVaultData.MAX_PAGES, maxPages));
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    public void startBackgroundTasks() {
        if (plugin == null || !plugin.isEnabled()) return;
        if (leaderboardRefreshTask != null) {
            leaderboardRefreshTask.cancel();
        }
        leaderboardRefreshTask = Bukkit.getScheduler().runTaskTimerAsynchronously(
                plugin,
                this::runLeaderboardDiskScanAsync,
                40L,
                LEADERBOARD_REFRESH_TICKS
        );
    }

    public void refreshLeaderboardAsync() {
        if (plugin == null || !plugin.isEnabled()) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::runLeaderboardDiskScanAsync);
    }

    public void preloadPlayerAsync(@NotNull UUID uuid) {
        if (plugin == null || !plugin.isEnabled()) return;
        if (vaultCache.containsKey(uuid) && statsCache.containsKey(uuid)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            if (!vaultCache.containsKey(uuid)) {
                PlayerVaultData loadedVault = loadVaultFromDisk(uuid);
                vaultCache.putIfAbsent(uuid, loadedVault);
            }
            if (!statsCache.containsKey(uuid)) {
                PlayerFishingStats loadedStats = loadStatsFromDisk(uuid);
                statsCache.putIfAbsent(uuid, loadedStats);
            }
        });
    }

    public @Nullable PlayerVaultData getCachedVaultData(@NotNull UUID uuid) {
        return vaultCache.get(uuid);
    }

    public @Nullable PlayerFishingStats getCachedStats(@NotNull UUID uuid) {
        return statsCache.get(uuid);
    }

    public @NotNull PlayerVaultData getVaultData(@NotNull UUID uuid) {
        return vaultCache.computeIfAbsent(uuid, this::loadVaultFromDisk);
    }

    public @NotNull PlayerFishingStats getStats(@NotNull UUID uuid) {
        return statsCache.computeIfAbsent(uuid, this::loadStatsFromDisk);
    }

    // Active Vault Session Registry (anti-dupe concurrency guard)

    public @Nullable FishingVaultGUI getActiveVaultSession(@NotNull UUID targetUuid) {
        return activeVaultSessions.get(targetUuid);
    }

    public void registerVaultSession(@NotNull UUID targetUuid, @NotNull FishingVaultGUI gui) {
        activeVaultSessions.put(targetUuid, gui);
    }

    public void unregisterVaultSession(@NotNull UUID targetUuid, @NotNull FishingVaultGUI gui) {
        activeVaultSessions.remove(targetUuid, gui);
    }

    private int getConfiguredDefaultPages() {
        return plugin != null
                ? Math.max(1, plugin.getConfig().getInt("settings.vault.default-unlocked-pages", 1))
                : fallbackDefaultPages;
    }

    private int getConfiguredMaxPages() {
        return plugin != null ? plugin.getMaxVaultPages() : fallbackMaxPages;
    }

    private PlayerVaultData loadVaultFromDisk(UUID uuid) {
        Object lock = fileLocks.computeIfAbsent(uuid, k -> new Object());
        synchronized (lock) {
            File file = new File(dataFolder, uuid.toString() + ".yml");
            int defaultPages = getConfiguredDefaultPages();
            int maxPages = getConfiguredMaxPages();
            PlayerVaultData data = new PlayerVaultData(uuid, Math.min(defaultPages, maxPages));

            if (!file.exists()) {
                return data;
            }

            FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            int unlocked = cfg.getInt("vault.unlocked-pages", defaultPages);
            data.setUnlockedPages(Math.min(unlocked, maxPages));

            ConfigurationSection pagesSec = cfg.getConfigurationSection("vault.pages");
            if (pagesSec != null) {
                for (String pKey : pagesSec.getKeys(false)) {
                    try {
                        int pNum = Integer.parseInt(pKey);
                        ItemStack[] items = new ItemStack[PlayerVaultData.SLOTS_PER_PAGE];

                        if (pagesSec.isConfigurationSection(pKey)) {
                            ConfigurationSection pageSec = pagesSec.getConfigurationSection(pKey);
                            if (pageSec != null) {
                                for (String sKey : pageSec.getKeys(false)) {
                                    try {
                                        int slot = Integer.parseInt(sKey);
                                        if (slot >= 0 && slot < PlayerVaultData.SLOTS_PER_PAGE) {
                                            items[slot] = pageSec.getItemStack(sKey);
                                        }
                                    } catch (NumberFormatException ignored) {}
                                }
                            }
                        } else if (pagesSec.isList(pKey)) {
                            List<?> list = pagesSec.getList(pKey);
                            if (list != null) {
                                for (int i = 0; i < Math.min(list.size(), PlayerVaultData.SLOTS_PER_PAGE); i++) {
                                    Object obj = list.get(i);
                                    if (obj instanceof ItemStack is) {
                                        items[i] = is;
                                    }
                                }
                            }
                        }
                        data.setPage(pNum, items);
                    } catch (NumberFormatException ignored) {}
                }
            }
            return data;
        }
    }

    private PlayerFishingStats loadStatsFromDisk(UUID uuid) {
        Object lock = fileLocks.computeIfAbsent(uuid, k -> new Object());
        synchronized (lock) {
            File file = new File(dataFolder, uuid.toString() + ".yml");
            return readStatsFile(uuid, file);
        }
    }

    private PlayerFishingStats readStatsFile(UUID uuid, File file) {
        PlayerFishingStats stats = new PlayerFishingStats(uuid);
        if (!file.exists()) {
            return stats;
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        stats.setTotalFishCaught(cfg.getLong("stats.total-caught", 0));
        stats.setTotalWeightCaught(cfg.getDouble("stats.total-weight", 0.0));
        stats.setHeaviestFishWeight(cfg.getDouble("stats.heaviest-weight", 0.0));
        stats.setHeaviestFishName(cfg.getString("stats.heaviest-name", "-"));
        stats.setSecretCatches(cfg.getInt("stats.secret-catches", 0));
        stats.setVirtualBait(cfg.getInt("stats.virtual-bait", 0));
        stats.setEntropy(cfg.getLong("stats.entropy", 0L));
        stats.setAutoFishingEnabled(cfg.getBoolean("stats.auto-fishing-enabled", true));
        stats.setAutoTrashJunk(cfg.getBoolean("stats.auto-trash-junk", false));
        stats.setAutoSellOverflow(cfg.getBoolean("stats.auto-sell-overflow", false));
        stats.setPreferDiamondCurrency(cfg.getBoolean("stats.prefer-diamond-currency", false));
        stats.setPityCounter(cfg.getInt("stats.pity-counter", 0));
        stats.setGuideStepMask(cfg.getInt("stats.guide-step-mask", 0));
        for (String t : cfg.getStringList("stats.completed-tutorials")) {
            stats.completeTutorial(t);
        }
        for (String b : cfg.getStringList("stats.claimed-bounties")) {
            stats.markBountyClaimed(b);
        }
        stats.setSelectedBobber(cfg.getString("stats.selected-bobber", "AUTO"));
        for (String ub : cfg.getStringList("stats.unlocked-bobbers")) {
            stats.unlockBobber(ub);
        }
        ConfigurationSection skSec = cfg.getConfigurationSection("stats.skill-levels");
        if (skSec != null) {
            for (String skKey : skSec.getKeys(false)) {
                stats.setSkillLevel(skKey, skSec.getInt(skKey, 0));
            }
        }
        for (String d : cfg.getStringList("stats.claimed-deliveries")) {
            stats.markDeliveryClaimed(d);
        }
        List<TrapRecord> loadedTraps = new ArrayList<>();
        for (String rawTrap : cfg.getStringList("stats.traps")) {
            TrapRecord rec = TrapRecord.deserialize(rawTrap);
            if (rec != null) loadedTraps.add(rec);
        }
        stats.setTraps(loadedTraps);

        ConfigurationSection pbSec = cfg.getConfigurationSection("stats.personal-bests");
        if (pbSec != null) {
            for (String spKey : pbSec.getKeys(false)) {
                double pb = pbSec.getDouble(spKey, 0.0);
                stats.getPersonalBestPerSpecies().put(spKey.toLowerCase(Locale.ROOT), pb);
            }
        }
        return stats;
    }

    /**
     * Schedules an asynchronous debounced save for the given player (never blocks the main thread).
     * Falls back to synchronous save when running outside an enabled Bukkit plugin (e.g., unit tests).
     */
    public void savePlayerData(@NotNull UUID uuid) {
        if (plugin == null || !plugin.isEnabled()) {
            savePlayerDataSync(uuid);
            return;
        }
        BukkitTask prev = pendingSaveTasks.remove(uuid);
        if (prev != null) {
            prev.cancel();
        }
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            pendingSaveTasks.remove(uuid);
            PlayerSaveSnapshot snapshot = captureSnapshot(uuid);
            if (snapshot == null) return;
            if (!plugin.isEnabled()) {
                writeSnapshotToDisk(snapshot);
                return;
            }
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> writeSnapshotToDisk(snapshot));
        }, SAVE_DEBOUNCE_TICKS);
        pendingSaveTasks.put(uuid, task);
    }

    /**
     * Synchronously snapshots and writes a single player's vault and stats to disk.
     * Safe for shutdown (onDisable) and deterministic unit tests.
     */
    public void savePlayerDataSync(@NotNull UUID uuid) {
        PlayerSaveSnapshot snapshot = captureSnapshot(uuid);
        if (snapshot != null) {
            writeSnapshotToDisk(snapshot);
        }
    }

    private @Nullable PlayerSaveSnapshot captureSnapshot(@NotNull UUID uuid) {
        PlayerVaultData vault = vaultCache.get(uuid);
        PlayerFishingStats stats = statsCache.get(uuid);
        if (vault == null && stats == null) {
            return null;
        }

        Integer unlockedPages = null;
        Map<Integer, ItemStack[]> pagesCopy = null;
        if (vault != null) {
            unlockedPages = vault.getUnlockedPages();
            pagesCopy = new LinkedHashMap<>();
            for (Map.Entry<Integer, ItemStack[]> entry : vault.getAllPages().entrySet()) {
                ItemStack[] src = entry.getValue();
                ItemStack[] clone = new ItemStack[PlayerVaultData.SLOTS_PER_PAGE];
                if (src != null) {
                    for (int i = 0; i < Math.min(src.length, PlayerVaultData.SLOTS_PER_PAGE); i++) {
                        clone[i] = (src[i] != null && !src[i].getType().isAir()) ? src[i].clone() : null;
                    }
                }
                pagesCopy.put(entry.getKey(), clone);
            }
        }

        Long totalCaught = null;
        Double totalWeight = null;
        Double heaviestWeight = null;
        String heaviestName = null;
        Integer secretCatches = null;
        Integer virtualBait = null;
        Long entropy = null;
        Boolean autoFishingEnabled = null;
        Boolean autoTrashJunk = null;
        Boolean autoSellOverflow = null;
        Boolean preferDiamondCurrency = null;
        Map<String, Double> personalBests = null;
        Integer pityCounter = null;
        Set<String> completedTutorials = null;
        Set<String> claimedBounties = null;
        String selectedBobber = null;
        Set<String> unlockedBobbers = null;
        Map<String, Integer> skillLevels = null;
        Set<String> claimedDeliveries = null;
        List<TrapRecord> traps = null;
        Integer guideStepMask = null;
        if (stats != null) {
            totalCaught = stats.getTotalFishCaught();
            totalWeight = stats.getTotalWeightCaught();
            heaviestWeight = stats.getHeaviestFishWeight();
            heaviestName = stats.getHeaviestFishName();
            secretCatches = stats.getSecretCatches();
            virtualBait = stats.getVirtualBait();
            entropy = stats.getEntropy();
            autoFishingEnabled = stats.isAutoFishingEnabled();
            autoTrashJunk = stats.isAutoTrashJunk();
            autoSellOverflow = stats.isAutoSellOverflow();
            preferDiamondCurrency = stats.isPreferDiamondCurrency();
            personalBests = new LinkedHashMap<>(stats.getPersonalBestPerSpecies());
            pityCounter = stats.getPityCounter();
            completedTutorials = new HashSet<>(stats.getCompletedTutorials());
            claimedBounties = new HashSet<>(stats.getClaimedBounties());
            selectedBobber = stats.getSelectedBobber();
            unlockedBobbers = new HashSet<>(stats.getUnlockedBobbers());
            skillLevels = new LinkedHashMap<>(stats.getSkillLevels());
            claimedDeliveries = new HashSet<>(stats.getClaimedDeliveries());
            traps = new ArrayList<>(stats.getTraps());
            guideStepMask = stats.getGuideStepMask();
        }

        return new PlayerSaveSnapshot(
                uuid, unlockedPages, pagesCopy,
                totalCaught, totalWeight, heaviestWeight, heaviestName,
                secretCatches, virtualBait, entropy, autoFishingEnabled, autoTrashJunk, autoSellOverflow, preferDiamondCurrency, personalBests,
                pityCounter, completedTutorials, claimedBounties, selectedBobber, unlockedBobbers,
                skillLevels, claimedDeliveries, traps, guideStepMask
        );
    }

    private void writeSnapshotToDisk(@NotNull PlayerSaveSnapshot snapshot) {
        Object lock = fileLocks.computeIfAbsent(snapshot.uuid(), k -> new Object());
        synchronized (lock) {
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            File file = new File(dataFolder, snapshot.uuid().toString() + ".yml");
            FileConfiguration cfg = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();

            if (snapshot.unlockedPages() != null && snapshot.pages() != null) {
                cfg.set("vault.unlocked-pages", snapshot.unlockedPages());
                for (Map.Entry<Integer, ItemStack[]> entry : snapshot.pages().entrySet()) {
                    int pageNum = entry.getKey();
                    ItemStack[] items = entry.getValue();
                    String pagePath = "vault.pages." + pageNum;
                    cfg.set(pagePath, null);
                    for (int slot = 0; slot < items.length; slot++) {
                        ItemStack is = items[slot];
                        if (is != null && !is.getType().isAir()) {
                            cfg.set(pagePath + "." + slot, is);
                        }
                    }
                }
            }

            if (snapshot.totalCaught() != null) {
                cfg.set("stats.total-caught", snapshot.totalCaught());
                cfg.set("stats.total-weight", snapshot.totalWeight());
                cfg.set("stats.heaviest-weight", snapshot.heaviestWeight());
                cfg.set("stats.heaviest-name", snapshot.heaviestName());
                cfg.set("stats.secret-catches", snapshot.secretCatches());
                cfg.set("stats.virtual-bait", snapshot.virtualBait());
                cfg.set("stats.entropy", snapshot.entropy() != null ? snapshot.entropy() : 0L);
                cfg.set("stats.auto-fishing-enabled", snapshot.autoFishingEnabled());
                cfg.set("stats.auto-trash-junk", snapshot.autoTrashJunk() != null && snapshot.autoTrashJunk());
                cfg.set("stats.auto-sell-overflow", snapshot.autoSellOverflow() != null && snapshot.autoSellOverflow());
                cfg.set("stats.prefer-diamond-currency", snapshot.preferDiamondCurrency());
                cfg.set("stats.pity-counter", snapshot.pityCounter() != null ? snapshot.pityCounter() : 0);
                cfg.set("stats.completed-tutorials", snapshot.completedTutorials() != null ? new ArrayList<>(snapshot.completedTutorials()) : List.of());
                cfg.set("stats.claimed-bounties", snapshot.claimedBounties() != null ? new ArrayList<>(snapshot.claimedBounties()) : List.of());
                cfg.set("stats.selected-bobber", snapshot.selectedBobber() != null ? snapshot.selectedBobber() : "AUTO");
                cfg.set("stats.unlocked-bobbers", snapshot.unlockedBobbers() != null ? new ArrayList<>(snapshot.unlockedBobbers()) : List.of());
                cfg.set("stats.skill-levels", null);
                if (snapshot.skillLevels() != null) {
                    for (Map.Entry<String, Integer> sk : snapshot.skillLevels().entrySet()) {
                        cfg.set("stats.skill-levels." + sk.getKey(), sk.getValue());
                    }
                }
                cfg.set("stats.claimed-deliveries", snapshot.claimedDeliveries() != null ? new ArrayList<>(snapshot.claimedDeliveries()) : List.of());
                List<String> serializedTraps = new ArrayList<>();
                if (snapshot.traps() != null) {
                    for (TrapRecord tr : snapshot.traps()) {
                        serializedTraps.add(tr.serialize());
                    }
                }
                cfg.set("stats.traps", serializedTraps);
                cfg.set("stats.guide-step-mask", snapshot.guideStepMask() != null ? snapshot.guideStepMask() : 0);
                cfg.set("stats.personal-bests", null);
                if (snapshot.personalBests() != null) {
                    for (Map.Entry<String, Double> pb : snapshot.personalBests().entrySet()) {
                        cfg.set("stats.personal-bests." + pb.getKey(), pb.getValue());
                    }
                }
            }

            try {
                cfg.save(file);
            } catch (IOException e) {
                logger.severe("Gagal menyimpan data memancing untuk UUID " + snapshot.uuid() + ": " + e.getMessage());
            }
        }
    }

    /**
     * Flushes all cached players (union of vaultCache AND statsCache) synchronously to disk.
     * Ensures players who fished without ever opening /vault never lose stats, records, or bait.
     */
    public void saveAll() {
        Set<UUID> allUuids = new HashSet<>(vaultCache.keySet());
        allUuids.addAll(statsCache.keySet());
        for (UUID uuid : allUuids) {
            savePlayerDataSync(uuid);
        }
    }

    /**
     * Synchronous shutdown routine called from onDisable(). Never schedules Bukkit tasks.
     */
    public void shutdownSync() {
        if (leaderboardRefreshTask != null) {
            leaderboardRefreshTask.cancel();
            leaderboardRefreshTask = null;
        }
        for (BukkitTask task : pendingSaveTasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        pendingSaveTasks.clear();

        for (FishingVaultGUI gui : new ArrayList<>(activeVaultSessions.values())) {
            try {
                gui.saveCurrentPageToMemory();
            } catch (Throwable ignored) {}
        }
        activeVaultSessions.clear();

        saveAll();
    }

    /**
     * Deposits an auto-caught item into the player's vault.
     * If the player (or an admin) currently has that exact vault page open in FishingVaultGUI,
     * writes directly into the live open Inventory slot as well as PlayerVaultData so closing
     * the GUI never overwrites/deletes auto-deposited catches.
     */
    public boolean depositToVault(@NotNull Player player, @NotNull ItemStack item) {
        UUID uuid = player.getUniqueId();
        PlayerVaultData data = getVaultData(uuid);
        int unlocked = Math.min(data.getUnlockedPages(), getConfiguredMaxPages());
        FishingVaultGUI openGui = activeVaultSessions.get(uuid);

        for (int p = 1; p <= unlocked; p++) {
            if (openGui != null && openGui.getCurrentPage() == p && openGui.isViewerStillViewing()) {
                Inventory openInv = openGui.getInventory();
                for (int slot = 0; slot < PlayerVaultData.SLOTS_PER_PAGE; slot++) {
                    ItemStack cur = openInv.getItem(slot);
                    if (cur == null || cur.getType().isAir()) {
                        ItemStack copy = item.clone();
                        openInv.setItem(slot, copy);
                        openGui.saveCurrentPageToMemory();
                        savePlayerData(uuid);
                        return true;
                    }
                }
            } else {
                ItemStack[] items = data.getPage(p);
                for (int slot = 0; slot < items.length; slot++) {
                    if (items[slot] == null || items[slot].getType().isAir()) {
                        items[slot] = item.clone();
                        data.setPage(p, items);
                        savePlayerData(uuid);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // =========================================================================
    // Cached Leaderboard Queries (Zero main-thread disk I/O)
    // =========================================================================

    private void runLeaderboardDiskScanAsync() {
        Map<UUID, PlayerFishingStats> merged = new HashMap<>();

        // 1. Scan userdata/*.yml off-thread
        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File f : files) {
                String baseName = f.getName().substring(0, f.getName().length() - 4);
                try {
                    UUID uuid = UUID.fromString(baseName);
                    PlayerFishingStats live = statsCache.get(uuid);
                    if (live != null) {
                        merged.put(uuid, copyStatsSnapshot(live));
                    } else {
                        Object lock = fileLocks.computeIfAbsent(uuid, k -> new Object());
                        synchronized (lock) {
                            merged.put(uuid, readStatsFile(uuid, f));
                        }
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }

        // 2. Include any in-memory players not yet written to disk
        for (Map.Entry<UUID, PlayerFishingStats> entry : statsCache.entrySet()) {
            merged.put(entry.getKey(), copyStatsSnapshot(entry.getValue()));
        }

        List<PlayerFishingStats> allSnapshots = new ArrayList<>(merged.values());

        // 3. Hop back to main thread for Bukkit-safe exemption checks & publish immutable snapshots
        if (plugin != null && plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, () -> publishLeaderboardSnapshots(allSnapshots));
        } else {
            publishLeaderboardSnapshots(allSnapshots);
        }
    }

    private PlayerFishingStats copyStatsSnapshot(PlayerFishingStats src) {
        PlayerFishingStats copy = new PlayerFishingStats(src.getPlayerUuid());
        copy.setTotalFishCaught(src.getTotalFishCaught());
        copy.setTotalWeightCaught(src.getTotalWeightCaught());
        copy.setHeaviestFishWeight(src.getHeaviestFishWeight());
        copy.setHeaviestFishName(src.getHeaviestFishName());
        copy.setSecretCatches(src.getSecretCatches());
        copy.setVirtualBait(src.getVirtualBait());
        copy.getPersonalBestPerSpecies().putAll(src.getPersonalBestPerSpecies());
        return copy;
    }

    private void publishLeaderboardSnapshots(List<PlayerFishingStats> allSnapshots) {
        List<PlayerFishingStats> eligible = new ArrayList<>();
        for (PlayerFishingStats s : allSnapshots) {
            if (s.getTotalFishCaught() <= 0 && s.getHeaviestFishWeight() <= 0.0) {
                continue;
            }
            if (!isLeaderboardExempt(s.getPlayerUuid())) {
                eligible.add(s);
            }
        }

        List<PlayerFishingStats> byHeaviest = new ArrayList<>(eligible);
        byHeaviest.sort(Comparator.comparingDouble(PlayerFishingStats::getHeaviestFishWeight).reversed()
                .thenComparing(Comparator.comparingLong(PlayerFishingStats::getTotalFishCaught).reversed()));

        List<PlayerFishingStats> byWeight = new ArrayList<>(eligible);
        byWeight.sort(Comparator.comparingDouble(PlayerFishingStats::getTotalWeightCaught).reversed()
                .thenComparing(Comparator.comparingLong(PlayerFishingStats::getTotalFishCaught).reversed()));

        List<PlayerFishingStats> byCount = new ArrayList<>(eligible);
        byCount.sort(Comparator.comparingLong(PlayerFishingStats::getTotalFishCaught).reversed()
                .thenComparing(Comparator.comparingDouble(PlayerFishingStats::getTotalWeightCaught).reversed()));

        Map<UUID, Integer> rankMap = new HashMap<>(byHeaviest.size());
        for (int i = 0; i < byHeaviest.size(); i++) {
            rankMap.put(byHeaviest.get(i).getPlayerUuid(), i + 1);
        }

        this.cachedTopHeaviest = Collections.unmodifiableList(byHeaviest);
        this.cachedTopWeight = Collections.unmodifiableList(byWeight);
        this.cachedTopFish = Collections.unmodifiableList(byCount);
        this.cachedRankByUuid = Collections.unmodifiableMap(rankMap);
    }

    public List<PlayerFishingStats> getTopHeaviestCatch(int limit) {
        List<PlayerFishingStats> list = cachedTopHeaviest;
        return list.subList(0, Math.min(Math.max(0, limit), list.size()));
    }

    public List<PlayerFishingStats> getTopTotalWeight(int limit) {
        List<PlayerFishingStats> list = cachedTopWeight;
        return list.subList(0, Math.min(Math.max(0, limit), list.size()));
    }

    public List<PlayerFishingStats> getTopTotalFish(int limit) {
        List<PlayerFishingStats> list = cachedTopFish;
        return list.subList(0, Math.min(Math.max(0, limit), list.size()));
    }

    /**
     * Returns 1-based Top Angler rank from cached leaderboard, or -1 if unranked/exempt.
     */
    public int getTopAnglerRank(@NotNull UUID uuid) {
        return cachedRankByUuid.getOrDefault(uuid, -1);
    }

    /**
     * Checks if a player is server staff, admin, OP, or exempt from public leaderboards.
     */
    public boolean isLeaderboardExempt(UUID uuid) {
        if (uuid == null || Bukkit.getServer() == null) return false;

        // 1. Authoritative check via ApexsionsCore API
        if (Bukkit.getPluginManager().isPluginEnabled("ApexsionsCore")) {
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    return ApexsionsCoreProvider.get().isLeaderboardExempt(uuid);
                }
            } catch (Throwable ignored) {}
        }

        // 2. Bukkit OP
        OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
        if (op != null && op.isOp()) {
            return true;
        }

        // 3. Operators list check (covers offline OPs in ops.json)
        try {
            for (OfflinePlayer operator : Bukkit.getOperators()) {
                if (uuid.equals(operator.getUniqueId())) return true;
                if (op != null && op.getName() != null && op.getName().equalsIgnoreCase(operator.getName())) return true;
            }
        } catch (Throwable ignored) {}

        // 4. Online player permissions
        Player onlineP = Bukkit.getPlayer(uuid);
        if (onlineP != null && (onlineP.isOp()
                || onlineP.hasPermission(Permissions.ADMIN)
                || onlineP.hasPermission(Permissions.STAFF)
                || onlineP.hasPermission(Permissions.CONCLAVE)
                || onlineP.hasPermission(Permissions.LEADERBOARD_EXEMPT))) {
            return true;
        }

        // 5. Name-based match for server founders and staff
        if (op != null && op.getName() != null) {
            String name = op.getName().toLowerCase(Locale.ROOT).replaceAll("^[.*_]+", "");
            if (name.contains("nueeva") || name.contains("nuevaid") || name.contains("rifqi")
                    || name.contains("friell") || name.contains("favian") || name.contains("fanerf")
                    || name.contains("kazrienvall")) {
                return true;
            }
        }

        return false;
    }
}
