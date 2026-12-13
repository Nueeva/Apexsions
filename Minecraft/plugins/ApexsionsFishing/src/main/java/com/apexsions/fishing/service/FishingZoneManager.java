package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingZone;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing all WorldEdit-defined Fishing Zones, zones.yml persistence,
 * and a thread-safe per-player current-zone cache for PlaceholderAPI lookups.
 */
public class FishingZoneManager {

    private final ApexsionsFishing plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, FishingZone> zones = new ConcurrentHashMap<>();
    private final Map<UUID, FishingZone> playerZoneCache = new ConcurrentHashMap<>();
    private BukkitTask zoneTrackerTask;

    public FishingZoneManager(ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "zones.yml");
        reload();
    }

    public void startZoneTracker() {
        stopZoneTracker();
        this.zoneTrackerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                updatePlayerZone(p);
            }
        }, 20L, 20L);
    }

    public void stopZoneTracker() {
        if (zoneTrackerTask != null) {
            zoneTrackerTask.cancel();
            zoneTrackerTask = null;
        }
        playerZoneCache.clear();
    }

    public void updatePlayerZone(@Nullable Player player) {
        if (player == null || !player.isOnline()) return;
        FishingZone zone = getZoneAt(player.getLocation());
        if (zone != null) {
            playerZoneCache.put(player.getUniqueId(), zone);
        } else {
            playerZoneCache.remove(player.getUniqueId());
        }
    }

    public void clearPlayerZone(@NotNull UUID uuid) {
        playerZoneCache.remove(uuid);
    }

    /**
     * Thread-safe zone lookup for PlaceholderAPI and async readers.
     */
    public @Nullable FishingZone getCachedPlayerZone(@NotNull UUID uuid) {
        return playerZoneCache.get(uuid);
    }

    public synchronized void reload() {
        zones.clear();
        if (!file.exists()) {
            plugin.saveResource("zones.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection sec = config.getConfigurationSection("zones");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection zSec = sec.getConfigurationSection(key);
                if (zSec != null) {
                    Map<String, Object> values = zSec.getValues(false);
                    FishingZone zone = FishingZone.deserialize(key, values);
                    if (zone != null) {
                        zones.put(key.toLowerCase(Locale.ROOT), zone);
                    }
                }
            }
        }
        plugin.getLogger().info("FishingZoneManager: " + zones.size() + " area memancing dimuat dari zones.yml.");
    }

    public synchronized void save() {
        if (config == null) {
            config = new YamlConfiguration();
        }
        config.set("zones", null);
        for (FishingZone zone : zones.values()) {
            config.createSection("zones." + zone.getName(), zone.serialize());
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan zones.yml: " + e.getMessage());
        }
    }

    public boolean createZone(
            @NotNull String name,
            @NotNull String displayName,
            @NotNull String worldName,
            int x1, int y1, int z1,
            int x2, int y2, int z2,
            boolean afkAllowed,
            double rateMultiplier,
            double rarityMultiplier,
            double weightMultiplier,
            double xpMultiplier
    ) {
        String cleanName = name.toLowerCase(Locale.ROOT).trim();
        FishingZone zone = new FishingZone(
                cleanName, displayName, worldName,
                x1, y1, z1, x2, y2, z2,
                afkAllowed, rateMultiplier, rarityMultiplier, weightMultiplier, xpMultiplier
        );
        zones.put(cleanName, zone);
        save();
        return true;
    }

    public boolean deleteZone(@NotNull String name) {
        String cleanName = name.toLowerCase(Locale.ROOT).trim();
        FishingZone removed = zones.remove(cleanName);
        if (removed != null) {
            playerZoneCache.values().removeIf(z -> z.getName().equalsIgnoreCase(cleanName));
            save();
            return true;
        }
        return false;
    }

    @Nullable
    public FishingZone getZone(@Nullable String name) {
        if (name == null) return null;
        return zones.get(name.toLowerCase(Locale.ROOT).trim());
    }

    public Collection<FishingZone> getAllZones() {
        return Collections.unmodifiableCollection(zones.values());
    }

    @Nullable
    public FishingZone getZoneAt(@Nullable Location location) {
        if (location == null || location.getWorld() == null) return null;
        for (FishingZone zone : zones.values()) {
            if (zone.contains(location)) {
                return zone;
            }
        }
        return getBuiltInFishingAreaZoneAt(location);
    }

    /**
     * Automatic built-in boost zone centered around /fishingarea (no WorldEdit cuboid needed).
     */
    @Nullable
    public FishingZone getBuiltInFishingAreaZoneAt(@Nullable Location location) {
        if (location == null || location.getWorld() == null) return null;
        if (!plugin.getConfig().getBoolean("fishing-area.boost.enabled", true)) return null;
        Location center = plugin.getFishingAreaLocation();
        if (center == null || center.getWorld() == null) return null;
        if (!center.getWorld().getName().equalsIgnoreCase(location.getWorld().getName())) return null;

        int radius = Math.max(5, plugin.getConfig().getInt("fishing-area.boost.radius", 45));
        double dx = location.getX() - center.getX();
        double dz = location.getZ() - center.getZ();
        if ((dx * dx + dz * dz) > (double) radius * (double) radius) {
            return null;
        }
        double rate = plugin.getConfig().getDouble("fishing-area.boost.rate-multiplier", 1.35);
        double rarity = plugin.getConfig().getDouble("fishing-area.boost.rarity-multiplier", 1.50);
        double weight = plugin.getConfig().getDouble("fishing-area.boost.weight-multiplier", 1.15);
        double xp = plugin.getConfig().getDouble("fishing-area.boost.xp-multiplier", 1.40);
        double treasure = plugin.getConfig().getDouble("fishing-area.boost.treasure-multiplier", 1.35);
        boolean afk = plugin.getConfig().getBoolean("fishing-area.boost.afk-allowed", true);
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();
        return new FishingZone(
                "fishingarea",
                "<aqua><bold>Fishing Area</bold></aqua>",
                center.getWorld().getName(),
                cx - radius, cy - 32, cz - radius,
                cx + radius, cy + 48, cz + radius,
                afk, rate, rarity, weight, xp, treasure
        );
    }

    /**
     * Counts online anglers actively holding a fishing rod inside /fishingarea for Community Pond Aura.
     */
    public int countCommunityAnglersAt(@Nullable Location loc) {
        if (loc == null || loc.getWorld() == null || Bukkit.getServer() == null) return 0;
        FishingZone builtIn = getBuiltInFishingAreaZoneAt(loc);
        if (builtIn == null) return 0;
        int count = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.isDead()) continue;
            if (getBuiltInFishingAreaZoneAt(online.getLocation()) == null) continue;
            var main = online.getInventory().getItemInMainHand();
            var off = online.getInventory().getItemInOffHand();
            if (main.getType() == org.bukkit.Material.FISHING_ROD || off.getType() == org.bukkit.Material.FISHING_ROD) {
                count++;
            }
        }
        return count;
    }

    public double getCommunityAuraBonus(@Nullable Location loc) {
        int anglers = countCommunityAnglersAt(loc);
        if (anglers <= 1) return 0.0;
        double perExtra = Math.max(0.0, plugin.getConfig().getDouble("fishing-area.boost.community-aura-per-player", 0.05));
        double maxAura = Math.max(0.0, plugin.getConfig().getDouble("fishing-area.boost.community-aura-max", 0.25));
        return Math.min(maxAura, (anglers - 1) * perExtra);
    }

    public boolean isInZone(@Nullable Location location) {
        return getZoneAt(location) != null;
    }

    public boolean isAfkAllowedAt(@Nullable Location location) {
        boolean requireZone = plugin.getConfig().getBoolean("settings.afk-fishing.require-zone", false);
        FishingZone zone = getZoneAt(location);
        if (requireZone) {
            return zone != null && zone.isAfkAllowed();
        }
        if (zone != null) {
            return zone.isAfkAllowed();
        }
        return true;
    }
}
