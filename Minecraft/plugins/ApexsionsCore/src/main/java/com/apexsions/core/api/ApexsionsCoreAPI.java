package com.apexsions.core.api;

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
 * Public internal API interface for KingdomCore.
 * External plugins (mini-games, quests, GUI plugins) must interact through this interface.
 */
public interface ApexsionsCoreAPI {

    /**
     * Retrieves cached PlayerData for an online or recently active player.
     */
    @Nullable
    PlayerData getPlayerData(@NotNull UUID uuid);

    /**
     * Loads PlayerData asynchronously from database if not already cached.
     */
    @NotNull
    CompletableFuture<Optional<PlayerData>> getPlayerDataAsync(@NotNull UUID uuid);

    /**
     * Gets the assigned Region for a player.
     */
    @Nullable
    Region getRegion(@NotNull UUID uuid);

    /**
     * Gets the assigned Region key for a player, or 'NONE' if not pledged.
     */
    @NotNull
    String getPlayerRegionKey(@NotNull UUID uuid);

    /**
     * Resolves the level title for a player based on their region and current level.
     */
    @NotNull
    String getLevelTitle(@NotNull UUID uuid);

    /**
     * Gets the current level of a player.
     */
    int getLevel(@NotNull UUID uuid);

    /**
     * Gets the current XP of a player.
     */
    long getXp(@NotNull UUID uuid);

    /**
     * Adds XP to a player from a given XP source.
     */
    void addXp(@NotNull UUID uuid, long amount, @NotNull XpSource source);

    /**
     * Sets the level of a player.
     */
    void setLevel(@NotNull UUID uuid, int level);

    /**
     * Sets the XP of a player.
     */
    void setXp(@NotNull UUID uuid, long xp);

    /**
     * Sets the region for a player.
     */
    void setRegion(@NotNull UUID uuid, @NotNull Region region);

    /**
     * Finds the Kingdom territory containing the given spatial location (via BlueMap polygon bounds).
     */
    @NotNull
    Optional<Region> getKingdomAt(@NotNull org.bukkit.Location location);

    /**
     * Checks if a player is currently standing inside the given kingdom's territory polygon.
     */
    boolean isInKingdomTerritory(@NotNull org.bukkit.entity.Player player, @NotNull Region region);

    /**
     * Gets the LevelManager service.
     */
    @NotNull
    LevelManager getLevelManager();

    /**
     * Gets the RegionManager service.
     */
    @NotNull
    RegionManager getRegionManager();

    /**
     * Gets the PlayerDataService.
     */
    @NotNull
    PlayerDataService getPlayerDataService();

    /**
     * Gets the Central Admin Hub Manager.
     */
    @NotNull
    com.apexsions.core.admin.AdminHubManager getAdminHubManager();

    /**
     * Registers a custom module card into the Central Master Admin Hub (/admingui).
     */
    void registerAdminModule(@NotNull com.apexsions.core.admin.AdminModule module);

    /**
     * Resolves the unified plain "{Title} of {Kingdom}" identity (e.g. "Warrior of Zenithar").
     */
    @NotNull
    default String getUnifiedTitleOfKingdom(@NotNull UUID uuid) {
        return getLevelTitle(uuid);
    }

    /**
     * Resolves the MiniMessage-formatted "{Title} of {Kingdom}" identity using the single kingdom palette.
     */
    @NotNull
    default String getUnifiedTitleOfKingdomFormatted(@NotNull UUID uuid) {
        return getUnifiedTitleOfKingdom(uuid);
    }

    /**
     * Resolves the player's canonical lowercase LuckPerms rank key (e.g. "ancestor", "sions", "wanderer").
     */
    @NotNull
    default String getPlayerRankKey(@NotNull UUID uuid) {
        return "wanderer";
    }

    /**
     * Returns true when the given Java player has successfully loaded the custom Apexsions resource pack.
     * Always returns false for Bedrock players or clients without the pack.
     */
    default boolean hasCustomResourcePack(@NotNull UUID uuid) {
        return false;
    }

    /**
     * Formats the target player's rank badge tailored to the viewer (Java pixel-art glyph when
     * viewer loaded the pack; crisp MiniMessage rank pill for Bedrock, console, or non-pack clients).
     */
    @NotNull
    default String formatRankBadgeForViewer(@NotNull UUID targetUuid, @Nullable UUID viewerUuid) {
        String rankKey = getPlayerRankKey(targetUuid);
        boolean viewerHasPack = viewerUuid != null && hasCustomResourcePack(viewerUuid);
        return IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, false);
    }

    /**
     * Broadcasts a viewer-aware component to all online players and console.
     * Evaluates {@code builder.apply(true)} once for Java RP viewers and {@code builder.apply(false)}
     * once for Bedrock, non-pack clients, and console.
     */
    default void broadcastPerViewer(@NotNull java.util.function.Function<Boolean, net.kyori.adventure.text.Component> builder) {
        if (org.bukkit.Bukkit.getServer() == null) return;
        net.kyori.adventure.text.Component packComp = builder.apply(true);
        net.kyori.adventure.text.Component fallbackComp = builder.apply(false);
        for (org.bukkit.entity.Player viewer : org.bukkit.Bukkit.getOnlinePlayers()) {
            viewer.sendMessage(hasCustomResourcePack(viewer.getUniqueId()) ? packComp : fallbackComp);
        }
        org.bukkit.Bukkit.getConsoleSender().sendMessage(fallbackComp);
    }

    /**
     * Retrieves clean decoupled PlayerChatProfile DTO for chat formatting, hover tooltips, and tablists.
     */
    @NotNull
    PlayerChatProfile getPlayerChatProfile(@NotNull UUID uuid);

    /**
     * Gets the configured tax percentage for a kingdom (e.g. Zenithar 25.0, Solterra 20.0, Sylvamoor 15.0).
     */
    double getKingdomTax(@NotNull String kingdomKey);

    /**
     * Checks if a player is currently in vanish mode.
     */
    boolean isVanished(@NotNull UUID uuid);

    /**
     * Builds a V5.5 painted chest title for Java RP viewers or falls back to MiniMessage for Bedrock / non-RP clients.
     */
    @NotNull
    default net.kyori.adventure.text.Component buildPaintedMenuTitle(
            @NotNull String menuKey,
            @NotNull String fallbackMiniMessage,
            @NotNull UUID viewerUuid
    ) {
        return com.apexsions.core.ui.UiHudGlyphs.buildPaintedMenuTitle(
                menuKey,
                fallbackMiniMessage,
                hasCustomResourcePack(viewerUuid)
        );
    }

    /**
     * Creates an invisible hidden-tooltip PAPER filler (CMD 9901) for Java RP painted menus,
     * or a standard unnamed stained glass pane for Bedrock / non-RP clients.
     */
    @NotNull
    default org.bukkit.inventory.ItemStack createMenuFiller(
            @NotNull UUID viewerUuid,
            @NotNull org.bukkit.Material fallbackGlass
    ) {
        return com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(hasCustomResourcePack(viewerUuid), fallbackGlass);
    }

    /**
     * Returns true if the player has pixel-art chat emojis enabled in /hud preferences (default true).
     */
    default boolean isHudChatEmojiEnabled(@NotNull UUID uuid) {
        return true;
    }

    /**
     * Returns true if the player has currency micro-icons enabled in /hud preferences (default true).
     */
    default boolean isHudCurrencyIconsEnabled(@NotNull UUID uuid) {
        return true;
    }

    /**
     * Broadcasts a V5.5 World Boss Ribbon Banner to all online players who have banners enabled in /hud.
     */
    default void broadcastBossBanner(@NotNull String bossName, @NotNull String subtitle) {}

    /**
     * Displays a V5.5 Region Ribbon Banner to a single player (respects /hud toggle & anti-spam cooldown).
     */
    default void showRegionBanner(@NotNull org.bukkit.entity.Player player, @NotNull String zoneKey, @Nullable String subtitle) {}

    /**
     * Sets the vanish state of a player.
     */
    void setVanished(@NotNull org.bukkit.entity.Player player, boolean vanished);

    /**
     * Gets an unmodifiable set of all vanished player UUIDs.
     */
    @NotNull
    java.util.Set<UUID> getVanishedPlayers();

    /**
     * Gets the Vanish Manager.
     */
    @NotNull
    com.apexsions.core.vanish.VanishManager getVanishManager();

    /**
     * Checks if a player is exempted from public leaderboards (e.g. Server Admins, Staff, OPs).
     */
    boolean isLeaderboardExempt(@NotNull UUID uuid);

    /**
     * Gets the last known death location of a player (including retroactive vanilla NBT records).
     */
    @Nullable
    org.bukkit.Location getLastDeathLocation(@NotNull UUID uuid);

    /**
     * Gets the latest death record containing coordinates, cause, and timestamp.
     */
    @Nullable
    com.apexsions.core.player.DeathRecord getLatestDeathRecord(@NotNull UUID uuid);

    /**
     * Checks if a player is currently in PvP combat tag state.
     */
    default boolean isCombatTagged(@NotNull UUID uuid) {
        return false;
    }

    /**
     * Forwards a sanitized Markdown announcement to DiscordSRV's global channel (if active).
     */
    default boolean sendDiscordAnnouncement(@NotNull String markdown) {
        return false;
    }

    /**
     * Plays the custom pixel-art fishing catch VFX burst at the given catch location.
     */
    default void playFishingCatchVfx(@NotNull org.bukkit.Location location, boolean secretOrLegendary) {}

    /**
     * Plays the custom pixel-art jackpot burst VFX (Crate Jackpot, Vote Party, etc.).
     */
    default void playJackpotBurst(@NotNull org.bukkit.Location location) {}

    // --- V5.6 Native Java RPG UX Cross-Plugin SPI (Zero PacketEvents coupling outside Core) ---

    default boolean applyTooltipStyle(@Nullable org.bukkit.inventory.ItemStack item, @Nullable String tierKey) {
        return false;
    }

    default boolean clearTooltipStyle(@Nullable org.bukkit.inventory.ItemStack item) {
        return false;
    }

    default void sendToast(
            @Nullable org.bukkit.entity.Player player,
            @NotNull String frame,
            @Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm
    ) {}

    default void broadcastToast(
            @NotNull String frame,
            @Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @Nullable String dedupKey
    ) {}

    default boolean showConfirmDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String yesLabelMm,
            @NotNull Runnable onYes,
            @NotNull String noLabelMm,
            @Nullable Runnable onNo,
            @Nullable Runnable fallback
    ) {
        if (fallback != null) fallback.run();
        return false;
    }

    default boolean showNoticeDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull String okLabelMm,
            @Nullable Runnable fallback
    ) {
        if (fallback != null) fallback.run();
        return false;
    }

    record DialogButton(
            @NotNull String labelMm,
            @Nullable String tooltipMm,
            @Nullable Runnable action,
            @Nullable String openUrl
    ) {}

    default boolean showMultiActionDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @NotNull java.util.List<String> bodyLines,
            @Nullable org.bukkit.inventory.ItemStack icon,
            @NotNull java.util.List<DialogButton> buttons,
            int columns,
            @Nullable Runnable fallback
    ) {
        if (fallback != null) fallback.run();
        return false;
    }

    default boolean showServerLinksDialog(
            @NotNull org.bukkit.entity.Player player,
            @NotNull String titleMm,
            @Nullable Runnable fallback
    ) {
        if (fallback != null) fallback.run();
        return false;
    }

    default boolean sendActionBar(
            @Nullable org.bukkit.entity.Player player,
            int priority,
            @Nullable net.kyori.adventure.text.Component message,
            int holdTicks
    ) {
        if (player != null && message != null) {
            player.sendActionBar(message);
            return true;
        }
        return false;
    }

    default void setFishingMinigameActive(@NotNull UUID uuid, boolean active) {}

    default void spawnFloatingText(
            @NotNull org.bukkit.Location location,
            @NotNull String miniMessage,
            float scale,
            int durationTicks
    ) {}

    default void playCustomSound(
            @Nullable org.bukkit.entity.Player player,
            @NotNull String soundKey,
            float volume,
            float pitch
    ) {}

    default void triggerWorldBossChoreography(
            @NotNull String bossName,
            @NotNull String subtitle,
            @Nullable org.bukkit.inventory.ItemStack icon
    ) {
        broadcastBossBanner(bossName, subtitle);
    }

    // --- V6.3 WorldKioskEngine SPI (Zero PacketEvents coupling outside Core) ---

    default boolean openWorldKiosk(
            @NotNull org.bukkit.entity.Player player,
            @NotNull com.apexsions.core.kiosk.KioskBoardSpec.KioskProvider provider
    ) {
        provider.onFallbackChestOpen(player);
        return false;
    }

    default void closeWorldKiosk(@NotNull UUID uuid) {}

    default boolean hasActiveWorldKiosk(@NotNull UUID uuid) {
        return false;
    }
}
