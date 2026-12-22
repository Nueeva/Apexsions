package com.apexsions.fishing.integration;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.service.AutoCatchRodManager;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.FishingSurgeService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * PlaceholderAPI expansion for ApexsionsFishing.
 * Thread-safe and non-blocking: reads only in-memory caches and strips MiniMessage tags to plain text.
 */
public class FishingPlaceholderExpansion extends PlaceholderExpansion {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

    public FishingPlaceholderExpansion(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "apexsionsfishing";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Nueeva / Apexsions";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || player.getUniqueId() == null) {
            return "";
        }

        UUID uuid = player.getUniqueId();
        // Never perform synchronous disk I/O inside onRequest(); read from cache only.
        PlayerFishingStats stats = plugin.getVaultStorageManager().getCachedStats(uuid);
        PlayerVaultData vault = plugin.getVaultStorageManager().getCachedVaultData(uuid);

        String param = params.toLowerCase(Locale.ROOT);
        return switch (param) {
            case "caught_total", "total_caught" ->
                    String.valueOf(stats != null ? stats.getTotalFishCaught() : 0L);

            case "heaviest_weight" ->
                    String.format(Locale.US, "%.1f kg", stats != null ? stats.getHeaviestFishWeight() : 0.0);

            case "heaviest_fish" ->
                    stats != null ? stripMiniMessage(stats.getHeaviestFishName()) : "-";

            case "vault_pages", "vault_unlocked_pages" ->
                    String.valueOf(vault != null
                            ? vault.getUnlockedPages()
                            : plugin.getConfig().getInt("settings.vault.default-unlocked-pages", 1));

            case "vault_max_pages" ->
                    String.valueOf(plugin.getMaxVaultPages());

            case "bait_count", "virtual_bait" ->
                    String.valueOf(stats != null ? stats.getVirtualBait() : 0);

            case "entropy" ->
                    String.valueOf(stats != null ? stats.getEntropy() : 0L);

            case "autofish", "auto_fishing" ->
                    (stats == null || stats.isAutoFishingEnabled()) ? "true" : "false";

            case "journal_discovered" ->
                    String.valueOf(stats != null ? stats.getPersonalBestPerSpecies().size() : 0);

            case "journal_total" ->
                    String.valueOf(plugin.getLootGenerator().getFishTable().size());

            case "top_angler_rank" -> {
                int rank = plugin.getVaultStorageManager().getTopAnglerRank(uuid);
                yield rank > 0 ? ("#" + rank) : "Unranked";
            }

            case "in_zone" -> resolveZoneThreadSafe(player) != null ? "true" : "false";

            case "zone_name" -> {
                FishingZone zone = resolveZoneThreadSafe(player);
                yield zone != null ? stripMiniMessage(zone.getDisplayName()) : "-";
            }

            case "zone_id" -> {
                FishingZone zone = resolveZoneThreadSafe(player);
                yield zone != null ? zone.getName() : "-";
            }

            case "zone_rate" -> {
                FishingZone zone = resolveZoneThreadSafe(player);
                yield zone != null ? String.valueOf(zone.getRateMultiplier()) : "1.0";
            }

            case "zone_rarity" -> {
                FishingZone zone = resolveZoneThreadSafe(player);
                yield zone != null ? String.valueOf(zone.getRarityMultiplier()) : "1.0";
            }

            case "zone_afk" -> {
                FishingZone zone = resolveZoneThreadSafe(player);
                yield (zone != null && zone.isAfkAllowed()) ? "true" : "false";
            }

            case "bait_save" -> {
                Player online = player.isOnline() ? player.getPlayer() : null;
                int pct = (int) Math.round(AutoCatchRodManager.resolveBaitSaveChance(online) * 100);
                yield pct + "%";
            }

            case "autofish_speed" -> {
                Player online = player.isOnline() ? player.getPlayer() : null;
                int pct = (int) Math.round(AutoCatchRodManager.resolveAutofishSpeedBonus(online) * 100);
                yield pct + "%";
            }

            case "autofish_tier" -> {
                Player online = player.isOnline() ? player.getPlayer() : null;
                yield AutoCatchRodManager.resolveAutofishTierSummary(online);
            }

            case "combo" ->
                    String.valueOf(stats != null ? stats.getComboStreak() : 0);

            case "pity" ->
                    String.valueOf(stats != null ? stats.getPityCounter() : 0);

            case "surge_active" -> {
                FishingSurgeService surge = plugin.getSurgeService();
                yield (surge != null && surge.isActive()) ? "true" : "false";
            }

            case "derby_active" -> {
                FishingDerbyService derby = plugin.getDerbyService();
                yield (derby != null && derby.isActive()) ? "true" : "false";
            }

            case "derby_mode" -> {
                FishingDerbyService derby = plugin.getDerbyService();
                yield (derby != null && derby.isActive()) ? derby.getActiveMode().getDisplayName() : "-";
            }

            case "prime_fish" -> {
                if (plugin.getPrimeFishDeliveryService() == null) yield "-";
                java.util.List<String> names = new java.util.ArrayList<>();
                for (String id : plugin.getPrimeFishDeliveryService().getPrimeFishIds()) {
                    var f = plugin.getLootGenerator().getFishById(id);
                    names.add(f != null ? stripMiniMessage(f.getDisplayName()) : id);
                }
                yield names.isEmpty() ? "-" : String.join(", ", names);
            }

            case "active_traps" ->
                    String.valueOf(stats != null ? stats.getTraps().size() : 0);

            case "skill_total" ->
                    String.valueOf(stats != null ? stats.getTotalSkillLevels() : 0);

            case "angler_pieces" -> {
                Player online = player.isOnline() ? player.getPlayer() : null;
                yield String.valueOf(plugin.getGearService() != null && online != null
                        ? plugin.getGearService().countEquippedAnglerPieces(online) : 0);
            }

            default -> null;
        };
    }

    private @Nullable FishingZone resolveZoneThreadSafe(OfflinePlayer offlinePlayer) {
        if (offlinePlayer == null || !offlinePlayer.isOnline()) return null;
        UUID uuid = offlinePlayer.getUniqueId();
        FishingZone cached = plugin.getZoneManager().getCachedPlayerZone(uuid);
        if (cached != null) return cached;
        if (Bukkit.isPrimaryThread()) {
            Player online = offlinePlayer.getPlayer();
            if (online != null) {
                return plugin.getZoneManager().getZoneAt(online.getLocation());
            }
        }
        return null;
    }

    private String stripMiniMessage(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return "-";
        try {
            String stripped = plain.serialize(mm.deserialize(raw)).trim();
            return stripped.isEmpty() ? "-" : stripped;
        } catch (Throwable ignored) {
            return raw;
        }
    }
}
