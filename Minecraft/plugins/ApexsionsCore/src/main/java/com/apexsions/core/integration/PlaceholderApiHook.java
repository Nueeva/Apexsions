package com.apexsions.core.integration;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Relational;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Comprehensive PlaceholderAPI expansion providing Apexsions placeholders
 * to external plugins (e.g. TAB v6.1, Scoreboards, DecentHolograms, ajLeaderboards, Skript).
 */
public class PlaceholderApiHook extends PlaceholderExpansion implements Relational {

    private final ApexsionsCorePlugin plugin;
    private final String identifier;

    public PlaceholderApiHook(ApexsionsCorePlugin plugin) {
        this(plugin, "apexsions");
    }

    public PlaceholderApiHook(ApexsionsCorePlugin plugin, String identifier) {
        this.plugin = plugin;
        this.identifier = identifier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return identifier;
    }

    @Override
    public @NotNull String getAuthor() {
        return "Antigravity";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        String pLower = params.toLowerCase();

        // 1. Server-wide / online count placeholders (can be requested with or without viewer)
        switch (pLower) {
            case "staff_online":
            case "staffonline":
                return String.valueOf(countStaffOnline(offlinePlayer));

            case "online":
            case "online_players":
            case "players_online":
            case "server_online":
                return String.valueOf(countTotalOnline(offlinePlayer));

            case "online_zenithar":
                return String.valueOf(countKingdomOnline("ZENITHAR", offlinePlayer));

            case "online_solterra":
                return String.valueOf(countKingdomOnline("SOLTERRA", offlinePlayer));

            case "online_sylvamoor":
                return String.valueOf(countKingdomOnline("SYLVAMOOR", offlinePlayer));

            case "war_status":
                if (plugin.getWarManager() != null && plugin.getWarManager().isWarActive()) {
                    return "WAR";
                }
                return "PEACE";

            case "war_timer":
                if (plugin.getWarManager() != null) {
                    return String.valueOf(plugin.getWarManager().getRemainingSeconds());
                }
                return "0";
        }

        if (offlinePlayer == null) {
            return "";
        }

        if (pLower.equals("vanished") || pLower.equals("is_vanished")) {
            boolean v = plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(offlinePlayer.getUniqueId());
            return v ? "true" : "false";
        }

        if (pLower.equals("combat_tagged")) {
            if (plugin.getCombatTagService() != null) {
                return String.valueOf(plugin.getCombatTagService().isCombatTagged(offlinePlayer.getUniqueId()));
            }
            return "false";
        }
        if (pLower.equals("combat_timer")) {
            if (plugin.getCombatTagService() != null) {
                return String.valueOf(plugin.getCombatTagService().getRemainingSeconds(offlinePlayer.getUniqueId()));
            }
            return "0";
        }

        Optional<PlayerData> dataOpt = plugin.getPlayerDataService().getCached(offlinePlayer.getUniqueId());
        if (dataOpt.isEmpty()) {
            return "";
        }

        PlayerData data = dataOpt.get();

        switch (pLower) {
            case "level":
                return String.valueOf(data.getLevel());

            case "xp":
                return String.valueOf(data.getXp());

            case "req_xp":
            case "xp_needed":
            case "next_xp":
                long needed = plugin.getLevelFormula().getRequiredXpForNextLevel(data.getLevel());
                return needed == Long.MAX_VALUE ? "MAX" : String.valueOf(needed);

            case "xp_progressbar":
            case "progressbar":
                long nextXp = plugin.getLevelFormula().getRequiredXpForNextLevel(data.getLevel());
                int percent = (int) Math.min(100, Math.max(0, (data.getXp() * 100) / Math.max(1, nextXp)));
                int totalBars = 10;
                int filled = (percent * totalBars) / 100;
                StringBuilder sb = new StringBuilder("&e");
                for (int i = 0; i < filled; i++) sb.append("█");
                sb.append("&8");
                for (int i = filled; i < totalBars; i++) sb.append("░");
                return sb.toString();

            case "region":
            case "kingdom":
                if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(data.getUuid())) {
                    return plugin.getMortalEmulationManager().getEmulatedKingdom(data.getUuid()).orElse("NONE");
                }
                if (data.getRegionId() != null) {
                    Optional<Region> regionOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (regionOpt.isPresent()) {
                        return regionOpt.get().getKey();
                    }
                }
                return "NONE";

            case "title_of_kingdom":
                return plugin.getApi().getUnifiedTitleOfKingdom(data.getUuid());

            case "title_of_kingdom_formatted":
                return plugin.getApi().getUnifiedTitleOfKingdomFormatted(data.getUuid());

            case "region_name":
            case "kingdom_name":
            case "kingdom_formatted":
                if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(data.getUuid())) {
                    String emu = plugin.getMortalEmulationManager().getEmulatedKingdom(data.getUuid()).orElse("ZENITHAR");
                    return plugin.getRegionManager().getRegion(emu).map(Region::getDisplayName).orElse(emu);
                }
                if (data.getRegionId() != null) {
                    Optional<Region> regionOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (regionOpt.isPresent()) {
                        return regionOpt.get().getDisplayName();
                    }
                }
                return "Belum Memilih";

            case "level_title":
                return plugin.getLevelManager().getLevelTitle(data.getUuid());

            case "effective_title": {
                String active = data.getActiveTitle();
                if (active != null && !active.isBlank()
                        && !active.equalsIgnoreCase("none")
                        && !active.equalsIgnoreCase("wanderer")) {
                    return active;
                }
                return plugin.getLevelManager().getLevelTitle(data.getUuid());
            }

            case "rank":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    return plugin.getLuckPermsHook().getPlayerRank(offlinePlayer.getPlayer());
                }
                return "Wanderer";

            case "rank_name":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    return plugin.getLuckPermsHook().getPlayerRankDisplayName(offlinePlayer.getPlayer());
                }
                return "Wanderer";

            case "rank_display":
            case "rank_formatted":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    String mmRank = plugin.getLuckPermsHook().getPlayerRankDisplayName(offlinePlayer.getPlayer());
                    try {
                        return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection()
                                .serialize(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(mmRank));
                    } catch (Exception e) {
                        return mmRank;
                    }
                }
                return "§7Wanderer";

            case "rank_color":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    return plugin.getLuckPermsHook().getPlayerRankColor(offlinePlayer.getPlayer());
                }
                return "#808080";

            case "rank_animated":
            case "animated_rank":
            case "prefix":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null && plugin.getRankAnimationManager() != null) {
                    return plugin.getRankAnimationManager().getAnimatedRankPrefix(offlinePlayer.getPlayer());
                }
                return "<gradient:#dfe6e9:#74b9ff><bold>[Wanderer]</bold></gradient> ";

            case "active_title":
            case "custom_title": {
                String resolvedTitle = null;
                if (data.getRegionId() != null) {
                    Optional<Region> regOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (regOpt.isPresent()) {
                        String kKey = regOpt.get().getKey();
                        String kingName = plugin.getConfigManager().getKingdomKing(kKey);
                        if (kingName != null && offlinePlayer.getName() != null && offlinePlayer.getName().equalsIgnoreCase(kingName)) {
                            resolvedTitle = "👑 Raja " + regOpt.get().getDisplayName();
                        }
                    }
                }
                if (resolvedTitle == null && data.getActiveTitle() != null && !data.getActiveTitle().isEmpty()
                        && !data.getActiveTitle().equalsIgnoreCase("none")
                        && !data.getActiveTitle().equalsIgnoreCase("wanderer")) {
                    resolvedTitle = data.getActiveTitle();
                }
                return resolvedTitle != null ? resolvedTitle : "";
            }

            case "title_display":
            case "active_title_display": {
                String resolvedTitle = null;
                if (data.getRegionId() != null) {
                    Optional<Region> regOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (regOpt.isPresent()) {
                        String kKey = regOpt.get().getKey();
                        String kingName = plugin.getConfigManager().getKingdomKing(kKey);
                        if (kingName != null && offlinePlayer.getName() != null && offlinePlayer.getName().equalsIgnoreCase(kingName)) {
                            resolvedTitle = "👑 Raja " + regOpt.get().getDisplayName();
                        }
                    }
                }
                if (resolvedTitle == null && data.getActiveTitle() != null && !data.getActiveTitle().isEmpty()
                        && !data.getActiveTitle().equalsIgnoreCase("none")
                        && !data.getActiveTitle().equalsIgnoreCase("wanderer")) {
                    resolvedTitle = data.getActiveTitle();
                }
                return resolvedTitle != null ? resolvedTitle : "&7-";
            }

            case "title_suffix":
            case "active_title_suffix": {
                String resolvedTitle = null;
                if (data.getRegionId() != null) {
                    Optional<Region> regOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (regOpt.isPresent()) {
                        String kKey = regOpt.get().getKey();
                        String kingName = plugin.getConfigManager().getKingdomKing(kKey);
                        if (kingName != null && offlinePlayer.getName() != null && offlinePlayer.getName().equalsIgnoreCase(kingName)) {
                            resolvedTitle = "👑 Raja " + regOpt.get().getDisplayName();
                        }
                    }
                }
                if (resolvedTitle == null && data.getActiveTitle() != null && !data.getActiveTitle().isEmpty()
                        && !data.getActiveTitle().equalsIgnoreCase("none")
                        && !data.getActiveTitle().equalsIgnoreCase("wanderer")) {
                    resolvedTitle = data.getActiveTitle();
                }
                return (resolvedTitle != null && !resolvedTitle.isEmpty()) ? (" &8[&f" + resolvedTitle + "&8]") : "";
            }

            case "balance_rupiah":
            case "economy_balance_rupiah":
                return getCurrencyBalance(offlinePlayer, "rupiah", false);

            case "balance_rupiah_formatted":
            case "economy_balance_rupiah_formatted":
                return getCurrencyBalance(offlinePlayer, "rupiah", true);

            case "balance_diamond":
            case "economy_balance_diamond":
                return getCurrencyBalance(offlinePlayer, "diamond", false);

            case "balance_diamond_formatted":
            case "economy_balance_diamond_formatted":
                return getCurrencyBalance(offlinePlayer, "diamond", true);

            case "rank_badge":
            case "badge":
                return com.apexsions.core.api.IdentityFormatter.formatRankBadgeMiniMessage(
                        plugin.getApi().getPlayerRankKey(data.getUuid())
                );

            case "rank_pill":
                return com.apexsions.core.api.IdentityFormatter.formatRankPillFallbackMiniMessage(
                        plugin.getApi().getPlayerRankKey(data.getUuid())
                );

            case "rank_glyph": {
                String rKey = plugin.getApi().getPlayerRankKey(data.getUuid());
                boolean hasPack = plugin.getApi().hasCustomResourcePack(data.getUuid());
                return com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rKey, hasPack, false);
            }

            case "kingdom_glyph": {
                String kKey = plugin.getApi().getPlayerRegionKey(data.getUuid());
                boolean hasPack = plugin.getApi().hasCustomResourcePack(data.getUuid());
                if (hasPack) {
                    String g = com.apexsions.core.api.IdentityFormatter.getKingdomGlyph(kKey);
                    if (!g.isEmpty()) return "<white>" + g + "</white>";
                }
                return "";
            }

            case "icon_rupiah": {
                boolean useIcon = plugin.getApi().hasCustomResourcePack(data.getUuid())
                        && plugin.getApi().isHudCurrencyIconsEnabled(data.getUuid());
                return useIcon ? "<white>" + com.apexsions.core.ui.UiHudGlyphs.CUR_RUPIAH + "</white>" : "<green>Rp</green>";
            }

            case "icon_diamond": {
                boolean useIcon = plugin.getApi().hasCustomResourcePack(data.getUuid())
                        && plugin.getApi().isHudCurrencyIconsEnabled(data.getUuid());
                return useIcon ? "<white>" + com.apexsions.core.ui.UiHudGlyphs.CUR_DIAMOND + "</white>" : "<aqua>♦</aqua>";
            }

            case "icon_entropy": {
                boolean useIcon = plugin.getApi().hasCustomResourcePack(data.getUuid())
                        && plugin.getApi().isHudCurrencyIconsEnabled(data.getUuid());
                return useIcon ? "<white>" + com.apexsions.core.ui.UiHudGlyphs.CUR_ENTROPY + "</white>" : "<light_purple>✦</light_purple>";
            }

            case "hud_zone": {
                org.bukkit.entity.Player online = offlinePlayer.getPlayer();
                if (online != null && plugin.getHudManager() != null) {
                    return plugin.getHudManager().resolveZone(online.getLocation()).displayName();
                }
                return "Alam Liar";
            }

            case "hud_compass": {
                org.bukkit.entity.Player online = offlinePlayer.getPlayer();
                if (online != null) {
                    return com.apexsions.core.ui.UiHudGlyphs.compassLabelForYaw(online.getLocation().getYaw());
                }
                return "N";
            }

            case "level_badge":
                return "<gray>Lv. " + data.getLevel() + "</gray>";

            case "level_kingdom_badge": {
                String kKey = plugin.getApi().getPlayerRegionKey(data.getUuid());
                String kHex = com.apexsions.core.api.IdentityFormatter.getKingdomHex(kKey);
                return "<" + kHex + ">Lv." + data.getLevel() + "</" + kHex + ">";
            }

            case "kingdom_short": {
                String kKey = plugin.getApi().getPlayerRegionKey(data.getUuid());
                if ("NONE".equalsIgnoreCase(kKey)) {
                    return "";
                }
                String kHex = com.apexsions.core.api.IdentityFormatter.getKingdomHex(kKey);
                String code = switch (kKey.toUpperCase(java.util.Locale.ROOT)) {
                    case "ZENITHAR" -> "ZEN";
                    case "SOLTERRA" -> "SOL";
                    case "SYLVAMOOR" -> "SYL";
                    default -> kKey.substring(0, Math.min(3, kKey.length())).toUpperCase(java.util.Locale.ROOT);
                };
                return "<" + kHex + ">[" + code + "]</" + kHex + ">";
            }

            case "kingdom_badge": {
                String kKey = plugin.getApi().getPlayerRegionKey(data.getUuid());
                if ("NONE".equalsIgnoreCase(kKey)) {
                    return "<#94a3b8>Belum Memilih</#94a3b8>";
                }
                String kHex = com.apexsions.core.api.IdentityFormatter.getKingdomHex(kKey);
                String kName = com.apexsions.core.api.IdentityFormatter.getKingdomPlainName(kKey, kKey);
                return "<" + kHex + ">" + kName + "</" + kHex + ">";
            }

            case "current_territory":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    Optional<Region> reg = plugin.getRegionManager().getRegionAt(offlinePlayer.getPlayer().getLocation());
                    return reg.map(Region::getKey).orElse("WILDERNESS");
                }
                return "WILDERNESS";

            case "current_territory_name":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    Optional<Region> reg = plugin.getRegionManager().getRegionAt(offlinePlayer.getPlayer().getLocation());
                    return reg.map(Region::getDisplayName).orElse("Wilderness");
                }
                return "Wilderness";

            case "in_own_territory":
                if (offlinePlayer.isOnline() && offlinePlayer.getPlayer() != null) {
                    org.bukkit.entity.Player p = offlinePlayer.getPlayer();
                    if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(data.getUuid())) {
                        String emu = plugin.getMortalEmulationManager().getEmulatedKingdom(data.getUuid()).orElse("ZENITHAR");
                        Optional<Region> reg = plugin.getRegionManager().getRegion(emu);
                        return reg.isPresent() && reg.get().containsLocation(p.getLocation()) ? "true" : "false";
                    }
                    if (data.getRegionId() != null) {
                        Optional<Region> reg = plugin.getRegionManager().getRegion(data.getRegionId());
                        return reg.isPresent() && reg.get().containsLocation(p.getLocation()) ? "true" : "false";
                    }
                }
                return "false";

            case "online_kingdom_members":
                if (data.getRegionId() != null) {
                    Optional<Region> rOpt = plugin.getRegionManager().getRegion(data.getRegionId());
                    if (rOpt.isPresent()) {
                        return String.valueOf(countKingdomOnline(rOpt.get().getKey(), offlinePlayer));
                    }
                }
                return "0";

            case "cosmetic_aura":
                return data.getActiveAura() != null ? data.getActiveAura() : "None";

            case "cosmetic_trail":
                return data.getActiveTrail() != null ? data.getActiveTrail() : "None";

            case "cosmetic_kill":
                return data.getActiveKillEffect() != null ? data.getActiveKillEffect() : "None";

            default:
                return null;
        }
    }

    private long countTotalOnline(@Nullable OfflinePlayer viewer) {
        boolean canSeeVanish = viewer != null && viewer.isOnline() && viewer.getPlayer() != null && viewer.getPlayer().hasPermission(Permissions.VANISH_SEE);
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> canSeeVanish || plugin.getVanishManager() == null || !plugin.getVanishManager().isVanished(p))
                .count();
    }

    private long countStaffOnline(@Nullable OfflinePlayer viewer) {
        boolean canSeeVanish = viewer != null && viewer.isOnline() && viewer.getPlayer() != null && viewer.getPlayer().hasPermission(Permissions.VANISH_SEE);
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> {
                    if (!canSeeVanish && plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(p)) {
                        return false;
                    }
                    if (p.isOp() || p.hasPermission(Permissions.STAFF)) return true;
                    if (plugin.getLuckPermsHook() != null) {
                        String r = plugin.getLuckPermsHook().getPlayerRankKey(p).toLowerCase();
                        return r.equals("ancestor") || r.equals("architect") || r.equals("overseer") || r.equals("duke") || r.equals("warden") || r.equals("herald") || r.equals("owner") || r.equals("admin") || r.equals("mod");
                    }
                    return false;
                })
                .count();
    }

    private long countKingdomOnline(String kingdomKey, @Nullable OfflinePlayer viewer) {
        boolean canSeeVanish = viewer != null && viewer.isOnline() && viewer.getPlayer() != null && viewer.getPlayer().hasPermission(Permissions.VANISH_SEE);
        return Bukkit.getOnlinePlayers().stream()
                .filter(p -> {
                    if (!canSeeVanish && plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(p)) {
                        return false;
                    }
                    return plugin.getApi().getPlayerRegionKey(p.getUniqueId()).equalsIgnoreCase(kingdomKey);
                })
                .count();
    }

    private String getCurrencyBalance(OfflinePlayer player, String currencyId, boolean formatted) {
        if (player == null || player.getUniqueId() == null) return formatted ? (currencyId.equalsIgnoreCase("rupiah") ? "Rp. 0" : "0 ◆") : "0";
        UUID uuid = player.getUniqueId();

        // 1. Try ApexsionsEconomyProvider
        try {
            Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            java.lang.reflect.Method isAvail = providerClass.getMethod("isAvailable");
            if ((boolean) isAvail.invoke(null)) {
                java.lang.reflect.Method get = providerClass.getMethod("get");
                Object api = get.invoke(null);
                java.lang.reflect.Method getBal = api.getClass().getMethod("getBalance", java.util.UUID.class, String.class);
                double bal = (double) getBal.invoke(api, uuid, currencyId.toLowerCase());
                if (formatted) {
                    if (currencyId.equalsIgnoreCase("rupiah")) {
                        return "Rp. " + String.format("%,.0f", bal);
                    } else {
                        return String.format("%,.0f", bal) + " ◆";
                    }
                } else {
                    return String.format("%.0f", bal);
                }
            }
        } catch (Throwable ignored) {}

        // 2. Fallback to Vault for rupiah if player is online
        if (currencyId.equalsIgnoreCase("rupiah") && plugin.getVaultHook().hasEconomy() && player.isOnline() && player.getPlayer() != null) {
            double bal = plugin.getVaultHook().getBalance(player.getPlayer());
            return formatted ? ("Rp. " + String.format("%,.0f", bal)) : String.format("%.0f", bal);
        }

        return formatted ? (currencyId.equalsIgnoreCase("rupiah") ? "Rp. 0" : "0 ◆") : "0";
    }

    /**
     * Relational placeholder support for TAB (%rel_apexsions_rank_glyph%, %rel_apexsions_kingdom_glyph%).
     * In PlaceholderAPI/TAB: {@code viewer} (one) is the player viewing TAB, {@code target} (two) is the player row.
     */
    @Override
    public @Nullable String onPlaceholderRequest(@Nullable Player viewer, @Nullable Player target, @NotNull String identifier) {
        Player subject = target != null ? target : viewer;
        if (subject == null) return "";
        boolean viewerHasPack = viewer != null && plugin.getApi() != null
                && plugin.getApi().hasCustomResourcePack(viewer.getUniqueId());
        boolean viewerIsBedrock = viewer != null
                && com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId());
        return switch (identifier.toLowerCase()) {
            case "rank_glyph", "rank_card", "rank_badge" -> {
                String rKey = plugin.getApi().getPlayerRankKey(subject.getUniqueId());
                yield com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rKey, viewerHasPack, viewerIsBedrock);
            }
            case "kingdom_glyph" -> {
                if (!viewerHasPack) yield "";
                String kKey = plugin.getApi().getPlayerRegionKey(subject.getUniqueId());
                String g = com.apexsions.core.api.IdentityFormatter.getKingdomGlyph(kKey);
                yield g.isEmpty() ? "" : "<white>" + g + "</white>";
            }
            default -> null;
        };
    }
}
