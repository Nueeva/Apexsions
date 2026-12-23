package com.apexsions.core.api;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.level.LevelManager;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.player.PlayerDataService;
import com.apexsions.core.region.Region;
import com.apexsions.core.region.RegionManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Implementation of the public ApexsionsCoreAPI interface.
 */
public class ApexsionsCoreAPIImpl implements ApexsionsCoreAPI {

    private final ApexsionsCorePlugin plugin;

    public ApexsionsCoreAPIImpl(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @Nullable PlayerData getPlayerData(@NotNull UUID uuid) {
        return plugin.getPlayerDataService().getCached(uuid).orElse(null);
    }

    @Override
    public @NotNull CompletableFuture<Optional<PlayerData>> getPlayerDataAsync(@NotNull UUID uuid) {
        Optional<PlayerData> cached = plugin.getPlayerDataService().getCached(uuid);
        if (cached.isPresent()) {
            return CompletableFuture.completedFuture(cached);
        }
        return plugin.getPlayerRepository().findByUuid(uuid);
    }

    @Override
    public @Nullable Region getRegion(@NotNull UUID uuid) {
        if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(uuid)) {
            String emuKey = plugin.getMortalEmulationManager().getEmulatedKingdom(uuid).orElse(null);
            if (emuKey != null) {
                return plugin.getRegionManager().getRegion(emuKey).orElse(null);
            }
        }
        PlayerData data = getPlayerData(uuid);
        if (data != null && data.getRegionId() != null) {
            return plugin.getRegionManager().getRegion(data.getRegionId()).orElse(null);
        }
        return null;
    }

    @Override
    public @NotNull String getPlayerRegionKey(@NotNull UUID uuid) {
        if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(uuid)) {
            return plugin.getMortalEmulationManager().getEmulatedKingdom(uuid).orElse("NONE");
        }
        Region reg = getRegion(uuid);
        return reg != null ? reg.getKey() : "NONE";
    }

    @Override
    public @NotNull String getLevelTitle(@NotNull UUID uuid) {
        return plugin.getLevelManager().getLevelTitle(uuid);
    }

    @Override
    public int getLevel(@NotNull UUID uuid) {
        return plugin.getLevelManager().getLevel(uuid);
    }

    @Override
    public long getXp(@NotNull UUID uuid) {
        return plugin.getLevelManager().getXp(uuid);
    }

    @Override
    public void addXp(@NotNull UUID uuid, long amount, @NotNull XpSource source) {
        plugin.getLevelManager().addXp(uuid, amount, source);
    }

    @Override
    public void setLevel(@NotNull UUID uuid, int level) {
        plugin.getLevelManager().setLevel(uuid, level);
    }

    @Override
    public void setXp(@NotNull UUID uuid, long xp) {
        plugin.getLevelManager().setXp(uuid, xp);
    }

    @Override
    public void setRegion(@NotNull UUID uuid, @NotNull Region region) {
        plugin.getPlayerDataService().updateRegion(uuid, region.getId());
    }

    @Override
    public @NotNull Optional<Region> getKingdomAt(@NotNull org.bukkit.Location location) {
        return plugin.getRegionManager().getRegionAt(location);
    }

    @Override
    public boolean isInKingdomTerritory(@NotNull org.bukkit.entity.Player player, @NotNull Region region) {
        return region.containsLocation(player.getLocation());
    }

    @Override
    public @NotNull LevelManager getLevelManager() {
        return plugin.getLevelManager();
    }

    @Override
    public @NotNull RegionManager getRegionManager() {
        return plugin.getRegionManager();
    }

    @Override
    public @NotNull PlayerDataService getPlayerDataService() {
        return plugin.getPlayerDataService();
    }

    @Override
    public @NotNull com.apexsions.core.admin.AdminHubManager getAdminHubManager() {
        return plugin.getAdminHubManager();
    }

    @Override
    public void registerAdminModule(@NotNull com.apexsions.core.admin.AdminModule module) {
        plugin.getAdminHubManager().registerModule(module);
    }

    @Override
    public @NotNull String getPlayerRankKey(@NotNull UUID uuid) {
        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(uuid);
        if (player != null && plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isAvailable()) {
            return plugin.getLuckPermsHook().getPlayerRankKey(player);
        }
        return (player != null && player.isOp()) ? "ancestor" : "wanderer";
    }

    @Override
    public boolean hasCustomResourcePack(@NotNull UUID uuid) {
        return plugin.getResourcePackTracker() != null && plugin.getResourcePackTracker().hasLoadedPack(uuid);
    }

    @Override
    public boolean isHudChatEmojiEnabled(@NotNull UUID uuid) {
        return plugin.getHudPreferenceStore() == null || plugin.getHudPreferenceStore().get(uuid).isChatEmojiEnabled();
    }

    @Override
    public boolean isHudCurrencyIconsEnabled(@NotNull UUID uuid) {
        return plugin.getHudPreferenceStore() == null || plugin.getHudPreferenceStore().get(uuid).isCurrencyIconsEnabled();
    }

    @Override
    public void broadcastBossBanner(@NotNull String bossName, @NotNull String subtitle) {
        if (plugin.getHudManager() != null) {
            plugin.getHudManager().broadcastBossBanner(bossName, subtitle);
        }
    }

    @Override
    public void showRegionBanner(@NotNull org.bukkit.entity.Player player, @NotNull String zoneKey, @Nullable String subtitle) {
        if (plugin.getHudManager() != null) {
            plugin.getHudManager().showRegionBanner(player, zoneKey, subtitle);
        }
    }

    @Override
    public @NotNull String getUnifiedTitleOfKingdom(@NotNull UUID uuid) {
        PlayerData data = plugin.getPlayerDataService().getCached(uuid).orElse(null);
        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(uuid);
        String pName = player != null ? player.getName() : (data != null ? data.getUsername() : "Player");
        String rankKey = getPlayerRankKey(uuid);
        String kingdomKey = getPlayerRegionKey(uuid);
        String kingdomDisplay = getRegion(uuid) != null ? getRegion(uuid).getDisplayName() : kingdomKey;
        String activeTitle = (data != null && data.getActiveTitle() != null && !data.getActiveTitle().isBlank()
                && !data.getActiveTitle().equalsIgnoreCase("none") && !data.getActiveTitle().equalsIgnoreCase("wanderer"))
                ? data.getActiveTitle()
                : plugin.getLevelManager().getLevelTitle(uuid);
        String kingName = plugin.getConfigManager().getKingdomKing(kingdomKey);
        boolean isMonarch = kingName != null && pName.equalsIgnoreCase(kingName);
        return IdentityFormatter.formatTitleOfKingdomPlain(activeTitle, kingdomKey, kingdomDisplay, rankKey, isMonarch);
    }

    @Override
    public @NotNull String getUnifiedTitleOfKingdomFormatted(@NotNull UUID uuid) {
        PlayerData data = plugin.getPlayerDataService().getCached(uuid).orElse(null);
        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(uuid);
        String pName = player != null ? player.getName() : (data != null ? data.getUsername() : "Player");
        int level = data != null ? data.getLevel() : 1;
        String rankKey = getPlayerRankKey(uuid);
        String kingdomKey = getPlayerRegionKey(uuid);
        String kingdomDisplay = getRegion(uuid) != null ? getRegion(uuid).getDisplayName() : kingdomKey;
        String activeTitle = (data != null && data.getActiveTitle() != null && !data.getActiveTitle().isBlank()
                && !data.getActiveTitle().equalsIgnoreCase("none") && !data.getActiveTitle().equalsIgnoreCase("wanderer"))
                ? data.getActiveTitle()
                : plugin.getLevelManager().getLevelTitle(uuid);
        String kingName = plugin.getConfigManager().getKingdomKing(kingdomKey);
        boolean isMonarch = kingName != null && pName.equalsIgnoreCase(kingName);
        return IdentityFormatter.formatTieredTitleOfKingdomMiniMessage(activeTitle, kingdomKey, kingdomDisplay, rankKey, level, isMonarch);
    }

    @Override
    public @NotNull PlayerChatProfile getPlayerChatProfile(@NotNull UUID uuid) {
        PlayerData data = plugin.getPlayerDataService().getCached(uuid).orElse(null);
        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(uuid);
        String pName = player != null ? player.getName() : (data != null ? data.getUsername() : "Player");

        int level = data != null ? data.getLevel() : 1;
        long xp = data != null ? data.getXp() : 0;
        long reqXp = plugin.getLevelFormula().getRequiredXpForNextLevel(level);
        String levelTitle = plugin.getLevelManager().getLevelTitle(uuid);
        String activeTitle = data != null ? data.getActiveTitle() : null;

        String rankKey = getPlayerRankKey(uuid);
        String rank = IdentityFormatter.formatRankBadgeMiniMessage(rankKey);

        String kingdomKey = "NONE";
        String kingdomDisplay = "Belum Memilih";
        if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(uuid)) {
            kingdomKey = plugin.getMortalEmulationManager().getEmulatedKingdom(uuid).orElse("ZENITHAR");
            kingdomDisplay = plugin.getRegionManager().getRegion(kingdomKey).map(Region::getDisplayName).orElse(kingdomKey);
        } else if (data != null && data.getRegionId() != null) {
            Region r = plugin.getRegionManager().getRegion(data.getRegionId()).orElse(null);
            if (r != null) {
                kingdomKey = r.getKey();
                kingdomDisplay = r.getDisplayName();
            }
        }

        String kingName = plugin.getConfigManager().getKingdomKing(kingdomKey);
        boolean isMonarch = kingName != null && pName.equalsIgnoreCase(kingName);

        double balance = 0.0;
        try {
            if (org.bukkit.Bukkit.getPluginManager().isPluginEnabled("ApexsionsEconomy")) {
                Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
                Object ecoApi = providerClass.getMethod("get").invoke(null);
                if (ecoApi != null) {
                    balance = (double) ecoApi.getClass().getMethod("getBalance", UUID.class, String.class).invoke(ecoApi, uuid, "rupiah");
                }
            }
        } catch (Throwable ignored) {}

        if (balance <= 0.0 && player != null && plugin.getVaultHook() != null && plugin.getVaultHook().hasEconomy()) {
            try {
                balance = plugin.getVaultHook().getBalance(player);
            } catch (Throwable ignored) {}
        }

        int ping = player != null ? player.getPing() : 0;
        int hp = player != null ? (int) Math.ceil(player.getHealth()) : 20;
        int maxHp = player != null ? (int) Math.ceil(player.getMaxHealth()) : 20;

        return new PlayerChatProfile(
                uuid,
                pName,
                level,
                xp,
                reqXp,
                levelTitle,
                activeTitle,
                rank,
                kingdomKey,
                kingdomDisplay,
                isMonarch,
                balance,
                ping,
                hp,
                maxHp
        );
    }

    @Override
    public double getKingdomTax(@NotNull String kingdomKey) {
        if (kingdomKey == null || kingdomKey.equalsIgnoreCase("NONE")) {
            return 10.0;
        }
        String upper = kingdomKey.toUpperCase(java.util.Locale.ROOT);
        org.bukkit.configuration.ConfigurationSection sec = plugin.getConfigManager().getKingdomsConfig().getConfigurationSection("regions." + upper);
        if (sec != null && sec.contains("tax-percent")) {
            return sec.getDouble("tax-percent", 10.0);
        }
        return switch (upper) {
            case "ZENITHAR" -> 18.0;
            case "SOLTERRA" -> 20.0;
            case "SYLVAMOOR" -> 15.0;
            default -> 10.0;
        };
    }

    @Override
    public boolean isVanished(@NotNull UUID uuid) {
        return plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(uuid);
    }

    @Override
    public void setVanished(@NotNull org.bukkit.entity.Player player, boolean vanished) {
        if (plugin.getVanishManager() != null) {
            plugin.getVanishManager().setVanished(player, vanished, false);
        }
    }

    @Override
    public @NotNull java.util.Set<UUID> getVanishedPlayers() {
        return plugin.getVanishManager() != null ? plugin.getVanishManager().getVanishedPlayers() : java.util.Collections.emptySet();
    }

    @Override
    public @NotNull com.apexsions.core.vanish.VanishManager getVanishManager() {
        return plugin.getVanishManager();
    }

    @Override
    public boolean isLeaderboardExempt(@NotNull UUID uuid) {
        if (uuid == null) return false;

        // 1. Direct OP check
        org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(uuid);
        if (op != null && op.isOp()) return true;

        // 2. Operators list check (covers offline OPs in ops.json)
        try {
            for (org.bukkit.OfflinePlayer operator : org.bukkit.Bukkit.getOperators()) {
                if (uuid.equals(operator.getUniqueId())) return true;
                if (op != null && op.getName() != null && op.getName().equalsIgnoreCase(operator.getName())) return true;
            }
        } catch (Throwable ignored) {}

        // 3. Online player permissions and OP
        org.bukkit.entity.Player onlineP = org.bukkit.Bukkit.getPlayer(uuid);
        if (onlineP != null && (onlineP.isOp() 
                || onlineP.hasPermission(Permissions.ADMIN)
                || onlineP.hasPermission(Permissions.STAFF)
                || onlineP.hasPermission(Permissions.CONCLAVE)
                || onlineP.hasPermission(Permissions.LEADERBOARD_EXEMPT))) {
            return true;
        }

        // 4. LuckPerms hook check (rank weight >= 80, groups, and nodes)
        if (plugin.getLuckPermsHook() != null) {
            if (plugin.getLuckPermsHook().isStaffOrAdmin(uuid)) {
                return true;
            }
        }

        // 6. Name-based match for server founders and staff
        if (op != null && op.getName() != null) {
            String name = op.getName().toLowerCase(java.util.Locale.ROOT).replaceAll("^[.*_]+", "");
            if (name.contains("nueeva") || name.contains("nuevaid") || name.contains("rifqi") 
                    || name.contains("friell") || name.contains("favian") || name.contains("fanerf") 
                    || name.contains("kazrienvall")) {
                return true;
            }
        }

        return false;
    }

    @Override
    public @org.jetbrains.annotations.Nullable org.bukkit.Location getLastDeathLocation(@NotNull UUID uuid) {
        if (plugin.getDeathCoordinateManager() != null) {
            return plugin.getDeathCoordinateManager().getDeathLocation(uuid);
        }
        org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(uuid);
        return op.getLastDeathLocation();
    }

    @Override
    public @org.jetbrains.annotations.Nullable com.apexsions.core.player.DeathRecord getLatestDeathRecord(@NotNull UUID uuid) {
        if (plugin.getDeathCoordinateManager() != null) {
            return plugin.getDeathCoordinateManager().getLatestDeathRecord(uuid);
        }
        return null;
    }

    @Override
    public boolean isCombatTagged(@NotNull UUID uuid) {
        return plugin.getCombatTagService() != null && plugin.getCombatTagService().isCombatTagged(uuid);
    }

    @Override
    public boolean sendDiscordAnnouncement(@NotNull String markdown) {
        return com.apexsions.core.integration.DiscordBridgeUtil.sendGlobalAnnouncement(markdown);
    }

    @Override
    public void playFishingCatchVfx(@NotNull org.bukkit.Location location, boolean secretOrLegendary) {
        if (plugin.getVfxDisplayManager() != null) {
            plugin.getVfxDisplayManager().playFishingCatchVfx(location, secretOrLegendary);
        }
    }

    @Override
    public void playJackpotBurst(@NotNull org.bukkit.Location location) {
        if (plugin.getVfxDisplayManager() != null) {
            plugin.getVfxDisplayManager().playJackpotBurst(location);
        }
    }

    @Override
    public boolean applyTooltipStyle(@org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack item, @org.jetbrains.annotations.Nullable String tierKey) {
        return com.apexsions.core.ui.TooltipStyleManager.applyByKey(item, tierKey);
    }

    @Override
    public boolean clearTooltipStyle(@org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack item) {
        return com.apexsions.core.ui.TooltipStyleManager.clear(item);
    }

    @Override
    public void sendToast(
            @org.jetbrains.annotations.Nullable org.bukkit.entity.Player player,
            @NotNull String frame,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm
    ) {
        if (plugin.getNativeToastManager() != null) {
            plugin.getNativeToastManager().sendToast(
                    player,
                    com.apexsions.core.ui.NativeToastManager.ToastFrame.parse(frame),
                    icon,
                    titleMm,
                    descMm
            );
        }
    }

    @Override
    public void broadcastToast(
            @NotNull String frame,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @org.jetbrains.annotations.Nullable String dedupKey
    ) {
        if (plugin.getNativeToastManager() != null) {
            plugin.getNativeToastManager().broadcastToast(
                    com.apexsions.core.ui.NativeToastManager.ToastFrame.parse(frame),
                    icon,
                    titleMm,
                    descMm,
                    critical,
                    dedupKey
            );
        }
    }

    @Override
    public boolean showConfirmDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String yesLabelMm,
            @NotNull Runnable onYes,
            @NotNull String noLabelMm,
            @org.jetbrains.annotations.Nullable Runnable onNo,
            @org.jetbrains.annotations.Nullable Runnable fallback
    ) {
        if (plugin.getNativeDialogManager() != null) {
            return plugin.getNativeDialogManager().showConfirmation(player, titleMm, bodyLines, icon, yesLabelMm, onYes, noLabelMm, onNo, fallback);
        }
        if (fallback != null) fallback.run();
        return false;
    }

    @Override
    public boolean showNoticeDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String okLabelMm,
            @org.jetbrains.annotations.Nullable Runnable fallback
    ) {
        if (plugin.getNativeDialogManager() != null) {
            return plugin.getNativeDialogManager().showNotice(player, titleMm, bodyLines, icon, okLabelMm, fallback);
        }
        if (fallback != null) fallback.run();
        return false;
    }

    @Override
    public boolean showMultiActionDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull java.util.List<DialogButton> buttons,
            int columns,
            @org.jetbrains.annotations.Nullable Runnable fallback
    ) {
        if (plugin.getNativeDialogManager() != null) {
            java.util.List<com.apexsions.core.ui.NativeDialogManager.DialogButtonSpec> specs = new java.util.ArrayList<>(buttons.size());
            for (DialogButton b : buttons) {
                specs.add(new com.apexsions.core.ui.NativeDialogManager.DialogButtonSpec(b.labelMm(), b.tooltipMm(), b.action(), b.openUrl()));
            }
            return plugin.getNativeDialogManager().showMultiAction(
                    player, titleMm, bodyLines, icon, specs, columns, "<gray>Tutup</gray>", null, fallback
            );
        }
        if (fallback != null) fallback.run();
        return false;
    }

    @Override
    public boolean showServerLinksDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @org.jetbrains.annotations.Nullable Runnable fallback
    ) {
        if (plugin.getNativeDialogManager() != null) {
            return plugin.getNativeDialogManager().showServerLinksDialog(player, titleMm, fallback);
        }
        if (fallback != null) fallback.run();
        return false;
    }

    @Override
    public boolean sendActionBar(
            @org.jetbrains.annotations.Nullable org.bukkit.entity.Player player,
            int priority,
            @org.jetbrains.annotations.Nullable net.kyori.adventure.text.Component message,
            int holdTicks
    ) {
        if (plugin.getActionBarArbiter() != null) {
            return plugin.getActionBarArbiter().send(player, priority, message, holdTicks);
        }
        if (player != null && message != null) {
            player.sendActionBar(message);
            return true;
        }
        return false;
    }

    @Override
    public void setFishingMinigameActive(@NotNull UUID uuid, boolean active) {
        if (plugin.getScreenChoreographer() != null) {
            plugin.getScreenChoreographer().setFishingMinigameActive(uuid, active);
        }
    }

    @Override
    public void spawnFloatingText(
            @NotNull org.bukkit.Location location,
            @NotNull String miniMessage,
            float scale,
            int durationTicks
    ) {
        if (plugin.getFloatingCombatTextManager() != null) {
            plugin.getFloatingCombatTextManager().spawnFloatingText(location, miniMessage, scale, durationTicks);
        }
    }

    @Override
    public void playCustomSound(
            @org.jetbrains.annotations.Nullable org.bukkit.entity.Player player,
            @NotNull String soundKey,
            float volume,
            float pitch
    ) {
        if (plugin.getAudioManager() != null) {
            plugin.getAudioManager().playCustomSound(player, soundKey, volume, pitch);
        }
    }

    @Override
    public void triggerWorldBossChoreography(
            @NotNull String bossName,
            @NotNull String subtitle,
            @org.jetbrains.annotations.Nullable org.bukkit.inventory.ItemStack icon
    ) {
        if (plugin.getScreenChoreographer() != null) {
            plugin.getScreenChoreographer().triggerWorldBossChoreography(bossName, subtitle, icon);
        } else {
            broadcastBossBanner(bossName, subtitle);
        }
    }

    @Override
    public boolean openWorldKiosk(
            @NotNull org.bukkit.entity.Player player,
            @NotNull com.apexsions.core.kiosk.KioskBoardSpec.KioskProvider provider
    ) {
        if (plugin.getWorldKioskManager() != null) {
            return plugin.getWorldKioskManager().openKiosk(player, provider);
        }
        provider.onFallbackChestOpen(player);
        return false;
    }

    @Override
    public void closeWorldKiosk(@NotNull UUID uuid) {
        if (plugin.getWorldKioskManager() != null) {
            plugin.getWorldKioskManager().closeKiosk(uuid);
        }
    }

    @Override
    public boolean hasActiveWorldKiosk(@NotNull UUID uuid) {
        return plugin.getWorldKioskManager() != null && plugin.getWorldKioskManager().hasActiveKiosk(uuid);
    }
}
