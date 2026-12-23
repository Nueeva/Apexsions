package com.apexsions.fishing;

import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.command.FishCommand;
import com.apexsions.fishing.command.FishingAreaCommand;
import com.apexsions.fishing.gui.FishingGUIListener;
import com.apexsions.fishing.gui.dialog.FishingInputGUI;
import com.apexsions.fishing.integration.FishingPlaceholderExpansion;
import com.apexsions.fishing.listener.FishingListener;
import com.apexsions.fishing.listener.RodAnvilMergeListener;
import com.apexsions.fishing.listener.RodLevelRestrictionListener;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.service.AFKFishingService;
import com.apexsions.fishing.service.AutoCatchRodManager;
import com.apexsions.fishing.service.CustomLiquidBobberService;
import com.apexsions.fishing.service.FishLeapAnimator;
import com.apexsions.fishing.service.FishTrapService;
import com.apexsions.fishing.service.FishingKioskProvider;
import com.apexsions.fishing.service.FishingBobberService;
import com.apexsions.fishing.service.FishingBountyService;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.FishingGearService;
import com.apexsions.fishing.service.FishingGuideService;
import com.apexsions.fishing.service.FishingMinigameService;
import com.apexsions.fishing.service.FishingSpotService;
import com.apexsions.fishing.service.FishingSurgeService;
import com.apexsions.fishing.service.FishingTotemService;
import com.apexsions.fishing.service.FishingTutorialService;
import com.apexsions.fishing.service.FishingZoneManager;
import com.apexsions.fishing.service.LootGenerator;
import com.apexsions.fishing.service.PrimeFishDeliveryService;
import com.apexsions.fishing.service.SeaCreatureService;
import com.apexsions.fishing.service.ShopConfigManager;
import com.apexsions.fishing.service.VaultStorageManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Objects;
import java.util.logging.Level;

/**
 * ApexsionsFishing - The Peak Civilizations Fishing Ecosystem.
 */
public class ApexsionsFishing extends JavaPlugin {

    private static final String DEFAULT_PREFIX = "<#38bdf8>Apexsions Fishing</#38bdf8> <dark_gray>›</dark_gray> ";
    private static ApexsionsFishing instance;

    private final MiniMessage mm = MiniMessage.miniMessage();

    private AutoCatchRodManager rodManager;
    private LootGenerator lootGenerator;
    private VaultStorageManager vaultStorageManager;
    private AFKFishingService afkFishingService;
    private FishingMinigameService minigameService;
    private FishingZoneManager zoneManager;
    private ShopConfigManager shopConfigManager;
    private FishingTutorialService tutorialService;
    private FishingSurgeService surgeService;
    private FishingBountyService bountyService;
    private FishingDerbyService derbyService;
    private FishingBobberService bobberService;
    private FishingSpotService spotService;
    private SeaCreatureService seaCreatureService;
    private CustomLiquidBobberService customLiquidBobberService;
    private PrimeFishDeliveryService primeFishDeliveryService;
    private FishingGearService gearService;
    private FishTrapService trapService;
    private FishingTotemService totemService;
    private FishingGuideService guideService;
    private FishingKioskProvider kioskProvider;

    public static ApexsionsFishing getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;

        // Save default configs if not present
        saveDefaultConfig();
        saveResourceIfNotExists("loot.yml");
        saveResourceIfNotExists("rods.yml");
        saveResourceIfNotExists("baits.yml");
        saveResourceIfNotExists("vault-prices.yml");
        saveResourceIfNotExists("zones.yml");

        // Initialize Services
        this.zoneManager = new FishingZoneManager(this);
        this.shopConfigManager = new ShopConfigManager(this);
        this.rodManager = new AutoCatchRodManager(this);
        this.lootGenerator = new LootGenerator(this);
        this.vaultStorageManager = new VaultStorageManager(this);
        this.afkFishingService = new AFKFishingService(this);
        this.minigameService = new FishingMinigameService(this);
        this.tutorialService = new FishingTutorialService(this);
        this.surgeService = new FishingSurgeService(this);
        this.bountyService = new FishingBountyService(this);
        this.derbyService = new FishingDerbyService(this);
        this.bobberService = new FishingBobberService(this);
        this.spotService = new FishingSpotService(this);
        this.seaCreatureService = new SeaCreatureService(this);
        this.customLiquidBobberService = new CustomLiquidBobberService(this);
        this.primeFishDeliveryService = new PrimeFishDeliveryService(this);
        this.gearService = new FishingGearService(this);
        this.trapService = new FishTrapService(this);
        this.totemService = new FishingTotemService(this);
        this.guideService = new FishingGuideService(this);
        this.kioskProvider = new FishingKioskProvider(this);

        // Start lightweight main-thread trackers & async leaderboard refresh
        this.zoneManager.startZoneTracker();
        this.vaultStorageManager.startBackgroundTasks();
        this.surgeService.startScheduler();
        this.bobberService.startTicker();
        this.spotService.startTicker();
        this.customLiquidBobberService.startTicker();
        this.primeFishDeliveryService.startScheduler();
        this.totemService.startTicker();

        // Register Listeners
        Bukkit.getPluginManager().registerEvents(new FishingListener(this), this);
        Bukkit.getPluginManager().registerEvents(new RodAnvilMergeListener(this), this);
        Bukkit.getPluginManager().registerEvents(new RodLevelRestrictionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new FishingGUIListener(), this);
        Bukkit.getPluginManager().registerEvents(new FishingInputGUI.ChatInputListener(this), this);

        // Register Commands
        FishCommand fishCmd = new FishCommand(this);
        if (getCommand("fish") != null) {
            Objects.requireNonNull(getCommand("fish")).setExecutor(fishCmd);
            Objects.requireNonNull(getCommand("fish")).setTabCompleter(fishCmd);
        }
        if (getCommand("vault") != null) {
            Objects.requireNonNull(getCommand("vault")).setExecutor(fishCmd);
            Objects.requireNonNull(getCommand("vault")).setTabCompleter(fishCmd);
        }
        FishingAreaCommand fishingAreaCmd = new FishingAreaCommand(this);
        if (getCommand("fishingarea") != null) {
            Objects.requireNonNull(getCommand("fishingarea")).setExecutor(fishingAreaCmd);
            Objects.requireNonNull(getCommand("fishingarea")).setTabCompleter(fishingAreaCmd);
        }
        if (getCommand("autofish") != null) {
            Objects.requireNonNull(getCommand("autofish")).setExecutor(fishCmd);
            Objects.requireNonNull(getCommand("autofish")).setTabCompleter(fishCmd);
        }

        // Register PlaceholderAPI Expansion
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new FishingPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI terdeteksi: %apexsionsfishing_*% berhasil didaftarkan.");
        }

        // Register AdminModule with ApexsionsCore Master Admin Hub
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                com.apexsions.core.api.ApexsionsCoreProvider.get().registerAdminModule(new com.apexsions.core.admin.AdminModule() {
                    @Override public String getId() { return "fishing"; }
                    @Override public net.kyori.adventure.text.Component getDisplayName() { return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<aqua><bold>ApexsionsFishing</bold></aqua>"); }
                    @Override public org.bukkit.Material getIcon() { return org.bukkit.Material.FISHING_ROD; }
                    @Override public java.util.List<net.kyori.adventure.text.Component> getDescription(org.bukkit.entity.Player p) {
                        return java.util.List.of(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize("<gray>Kelola zona, loot, rod creator & global surge memancing.</gray>"));
                    }
                    @Override public String getPermission() { return "apexsions.fishing.admin"; }
                    @Override public int getPriority() { return 85; }
                    @Override public void open(org.bukkit.entity.Player player) { player.performCommand("fish admin"); }
                });
            }
        } catch (Throwable ignored) {}

        getLogger().info("ApexsionsFishing v" + getDescription().getVersion() + " aktif (Apexsions - The Peak Civilizations).");
    }

    @Override
    public void onDisable() {
        // Never schedule Bukkit tasks in onDisable(); flush everything synchronously and isolate failures.
        safeShutdown("AFKFishingService", () -> {
            if (afkFishingService != null) {
                afkFishingService.cancelAllTasks();
            }
        });
        safeShutdown("FishingMinigameService", () -> {
            if (minigameService != null) {
                minigameService.cancelAllSessions();
            }
        });
        safeShutdown("FishLeapAnimator", FishLeapAnimator::shutdownSync);
        safeShutdown("FishingInputGUI", FishingInputGUI::clearAllSessions);
        safeShutdown("FishingSurgeService", () -> {
            if (surgeService != null) {
                surgeService.shutdownSync();
            }
        });
        safeShutdown("FishingDerbyService", () -> {
            if (derbyService != null) {
                derbyService.shutdownSync();
            }
        });
        safeShutdown("FishingBobberService", () -> {
            if (bobberService != null) {
                bobberService.shutdownSync();
            }
        });
        safeShutdown("CustomLiquidBobberService", () -> {
            if (customLiquidBobberService != null) {
                customLiquidBobberService.shutdownSync();
            }
        });
        safeShutdown("FishingSpotService", () -> {
            if (spotService != null) {
                spotService.shutdownSync();
            }
        });
        safeShutdown("PrimeFishDeliveryService", () -> {
            if (primeFishDeliveryService != null) {
                primeFishDeliveryService.shutdownSync();
            }
        });
        safeShutdown("FishingTotemService", () -> {
            if (totemService != null) {
                totemService.shutdownSync();
            }
        });
        safeShutdown("FishingZoneManager", () -> {
            if (zoneManager != null) {
                zoneManager.stopZoneTracker();
                zoneManager.save();
            }
        });
        safeShutdown("VaultStorageManager", () -> {
            if (vaultStorageManager != null) {
                vaultStorageManager.shutdownSync();
            }
        });
        getLogger().info("ApexsionsFishing telah dinonaktifkan dengan aman.");
    }

    private void safeShutdown(String componentName, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "Gagal menutup komponen " + componentName + " saat shutdown", t);
        }
    }

    public AutoCatchRodManager getRodManager() {
        return rodManager;
    }

    public LootGenerator getLootGenerator() {
        return lootGenerator;
    }

    public VaultStorageManager getVaultStorageManager() {
        return vaultStorageManager;
    }

    public VaultStorageManager getVaultStorage() {
        return vaultStorageManager;
    }

    public AFKFishingService getAfkFishingService() {
        return afkFishingService;
    }

    public FishingMinigameService getMinigameService() {
        return minigameService;
    }

    public FishingZoneManager getZoneManager() {
        return zoneManager;
    }

    public ShopConfigManager getShopConfigManager() {
        return shopConfigManager;
    }

    public FishingTutorialService getTutorialService() {
        return tutorialService;
    }

    public FishingSurgeService getSurgeService() {
        return surgeService;
    }

    public FishingBountyService getBountyService() {
        return bountyService;
    }

    public FishingDerbyService getDerbyService() {
        return derbyService;
    }

    public FishingBobberService getBobberService() {
        return bobberService;
    }

    public FishingSpotService getSpotService() {
        return spotService;
    }

    public SeaCreatureService getSeaCreatureService() {
        return seaCreatureService;
    }

    public CustomLiquidBobberService getCustomLiquidBobberService() {
        return customLiquidBobberService;
    }

    public PrimeFishDeliveryService getPrimeFishDeliveryService() {
        return primeFishDeliveryService;
    }

    public FishingGearService getGearService() {
        return gearService;
    }

    public FishTrapService getTrapService() {
        return trapService;
    }

    public FishingTotemService getTotemService() {
        return totemService;
    }

    public FishingGuideService getGuideService() {
        return guideService;
    }

    public FishingKioskProvider getKioskProvider() {
        return kioskProvider;
    }

    public int getMaxVaultPages() {
        int configured = getConfig().getInt("settings.vault.max-pages", PlayerVaultData.MAX_PAGES);
        return Math.max(1, Math.min(PlayerVaultData.MAX_PAGES, configured));
    }

    public int getRupiahPageLimit() {
        int configured = getConfig().getInt("settings.vault.rupiah-page-limit", 5);
        return Math.max(1, Math.min(getMaxVaultPages(), configured));
    }

    public int getDefaultCatchDelaySeconds() {
        return Math.max(3, getConfig().getInt("settings.afk-fishing.default-catch-delay-seconds", 20));
    }

    public @NotNull String getMessagePrefix() {
        return getConfig().getString("messages.prefix", DEFAULT_PREFIX);
    }

    public @NotNull String getRawMessage(@NotNull String key, @NotNull String fallback) {
        return getConfig().getString("messages." + key, fallback);
    }

    public @NotNull Component prefixedMessage(@NotNull String miniMessageBody) {
        return mm.deserialize(getMessagePrefix() + miniMessageBody);
    }

    public @NotNull Component configMessage(@NotNull String key, @NotNull String fallback, Object... args) {
        String template = getRawMessage(key, fallback);
        String body = (args != null && args.length > 0) ? String.format(template, args) : template;
        return mm.deserialize(getMessagePrefix() + body);
    }

    public boolean canBypassRodLevel(Player player) {
        return player != null && (player.isOp() || player.hasPermission("apexsions.fishing.bypasslevel"));
    }

    public @Nullable Location getFishingAreaLocation() {
        if (!getConfig().getBoolean("fishing-area.enabled", false)) {
            return null;
        }
        String worldName = getConfig().getString("fishing-area.world", "");
        if (worldName == null || worldName.isBlank()) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        double x = getConfig().getDouble("fishing-area.x", 0.0);
        double y = getConfig().getDouble("fishing-area.y", 64.0);
        double z = getConfig().getDouble("fishing-area.z", 0.0);
        float yaw = (float) getConfig().getDouble("fishing-area.yaw", 0.0);
        float pitch = (float) getConfig().getDouble("fishing-area.pitch", 0.0);
        return new Location(world, x, y, z, yaw, pitch);
    }

    public void setFishingAreaLocation(@NotNull Location loc) {
        if (loc.getWorld() == null) {
            return;
        }
        getConfig().set("fishing-area.enabled", true);
        getConfig().set("fishing-area.world", loc.getWorld().getName());
        getConfig().set("fishing-area.x", Math.round(loc.getX() * 100.0) / 100.0);
        getConfig().set("fishing-area.y", Math.round(loc.getY() * 100.0) / 100.0);
        getConfig().set("fishing-area.z", Math.round(loc.getZ() * 100.0) / 100.0);
        getConfig().set("fishing-area.yaw", Math.round(loc.getYaw() * 100.0) / 100.0);
        getConfig().set("fishing-area.pitch", Math.round(loc.getPitch() * 100.0) / 100.0);
        saveConfig();
    }

    public void clearFishingAreaLocation() {
        getConfig().set("fishing-area.enabled", false);
        saveConfig();
    }

    public boolean teleportToFishingArea(@NotNull Player player) {
        Location target = getFishingAreaLocation();
        if (target == null || target.getWorld() == null) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(prefixedMessage("<yellow>Lokasi Fishing Area belum diatur oleh Admin.</yellow>"));
            if (player.hasPermission("apexsions.fishing.admin")) {
                player.sendMessage(prefixedMessage("<gray>Gunakan <white>/fishingarea set</white> di lokasi yang diinginkan atau <white>/fishingarea set <x> <y> <z> [world]</white>.</gray>"));
            }
            return false;
        }
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        try {
            var future = player.teleportAsync(target);
            if (future != null) {
                future.thenAccept(success -> {
                    if (Boolean.TRUE.equals(success) && player.isOnline()) {
                        player.playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 1.15f);
                        player.sendMessage(prefixedMessage("<green>Selamat datang di <aqua><bold>Fishing Area</bold></aqua>!</green>"));
                        if (tutorialService != null) {
                            tutorialService.promptOnFirstFishingArea(player);
                        }
                    }
                });
                return true;
            }
        } catch (Throwable ignored) {}
        boolean ok = player.teleport(target);
        if (ok) {
            player.playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 0.9f, 1.15f);
            player.sendMessage(prefixedMessage("<green>Selamat datang di <aqua><bold>Fishing Area</bold></aqua>!</green>"));
            if (tutorialService != null) {
                tutorialService.promptOnFirstFishingArea(player);
            }
        }
        return ok;
    }

    public int getPlayerCoreLevel(Player player) {
        if (player == null) return 1;
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreAPI coreAPI = ApexsionsCoreProvider.get();
                if (coreAPI != null) {
                    return coreAPI.getLevel(player.getUniqueId());
                }
            }
        } catch (Throwable ignored) {}
        return player.getLevel();
    }

    private void saveResourceIfNotExists(String resourcePath) {
        File file = new File(getDataFolder(), resourcePath);
        if (!file.exists()) {
            saveResource(resourcePath, false);
        }
    }
}
