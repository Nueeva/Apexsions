package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.region.Region;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live V5.5 Top RPG HUD BossBar (Compass + World Time/Weather + Active Region Pill)
 * and Pixel-Art Region/World-Boss Ribbon Banner service.
 *
 * Uses BossBar.Color.PINK (100% transparent bar texture in RP V5.5) for Java RP players so the
 * HUD floats cleanly with zero vanilla bar clutter, while falling back to a crisp minimal text bar
 * for Bedrock / non-RP clients. Updates only when rendered state changes (~0% tick overhead).
 */
public class ApexsionsHudManager implements Listener {

    private static final long BANNER_COOLDOWN_MS = 4_000L;

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore preferenceStore;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, BossBar> activeBars = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastRenderedState = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastBannerAt = new ConcurrentHashMap<>();
    private ScreenChoreographer choreographer;
    private ApexsionsAudioManager audioManager;
    private BukkitTask updateTask;

    public ApexsionsHudManager(@NotNull ApexsionsCorePlugin plugin, @NotNull HudPreferenceStore preferenceStore) {
        this.plugin = plugin;
        this.preferenceStore = preferenceStore;
    }

    public void setChoreographer(@Nullable ScreenChoreographer choreographer) {
        this.choreographer = choreographer;
    }

    public void setAudioManager(@Nullable ApexsionsAudioManager audioManager) {
        this.audioManager = audioManager;
    }

    public void start() {
        stopTaskOnly();
        this.updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAllOnline, 20L, 5L);
    }

    public void stop() {
        stopTaskOnly();
        for (Map.Entry<UUID, BossBar> entry : activeBars.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null && p.isOnline()) {
                try {
                    p.hideBossBar(entry.getValue());
                } catch (Throwable ignored) {}
            }
        }
        activeBars.clear();
        lastRenderedState.clear();
        lastBannerAt.clear();
        preferenceStore.saveSync();
    }

    private void stopTaskOnly() {
        if (this.updateTask != null) {
            try {
                this.updateTask.cancel();
            } catch (Throwable ignored) {}
            this.updateTask = null;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    refreshPlayer(player, true);
                }
            }, 30L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        BossBar bar = activeBars.remove(uuid);
        if (bar != null) {
            try {
                event.getPlayer().hideBossBar(bar);
            } catch (Throwable ignored) {}
        }
        lastRenderedState.remove(uuid);
        lastBannerAt.remove(uuid);
    }

    public void refreshPlayer(@NotNull Player player, boolean force) {
        UUID uuid = player.getUniqueId();
        HudPreferenceStore.Prefs prefs = preferenceStore.get(uuid);

        boolean isBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(uuid);
        if (!prefs.hasTopBarEnabled() || isBedrock) {
            BossBar existing = activeBars.remove(uuid);
            if (existing != null) {
                player.hideBossBar(existing);
            }
            lastRenderedState.remove(uuid);
            return;
        }

        boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(uuid);
        Location loc = player.getLocation();
        World world = loc.getWorld();
        int compassIdx = UiHudGlyphs.yawToCompassIndex(loc.getYaw());
        long timeTicks = world != null ? world.getTime() : 6000L;
        String timeStr = UiHudGlyphs.formatWorldTime(timeTicks);
        boolean storm = world != null && world.hasStorm();
        boolean thunder = world != null && world.isThundering();
        ZoneInfo zone = (audioManager != null && audioManager.isNearWorldBoss(uuid))
                ? new ZoneInfo("BOSS", "⚔ BOSS AKTIF", "#ef4444")
                : resolveZone(loc);

        String stateKey = (hasPack ? "P" : "F") + "|" + prefs.signature()
                + "|" + (prefs.isCompassEnabled() ? compassIdx : -1)
                + "|" + (prefs.isClockEnabled() ? (timeStr + (storm ? "R" : "C") + (thunder ? "T" : "")) : "")
                + "|" + (prefs.isRegionEnabled() ? zone.key : "");

        if (!force && stateKey.equals(lastRenderedState.get(uuid))) {
            return;
        }
        lastRenderedState.put(uuid, stateKey);

        Component title = buildTopBarComponent(hasPack, prefs, loc.getYaw(), timeTicks, storm, thunder, zone);
        BossBar.Color desiredColor = hasPack ? BossBar.Color.PINK : BossBar.Color.YELLOW;

        BossBar bar = activeBars.get(uuid);
        if (bar == null) {
            bar = BossBar.bossBar(title, 0.0f, desiredColor, BossBar.Overlay.PROGRESS);
            activeBars.put(uuid, bar);
            player.showBossBar(bar);
        } else {
            bar.name(title);
            if (bar.color() != desiredColor) {
                bar.color(desiredColor);
            }
            if (bar.progress() != 0.0f) {
                bar.progress(0.0f);
            }
        }
    }

    private void tickAllOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isOnline()) {
                refreshPlayer(player, false);
            }
        }
    }

    public @NotNull Component buildTopBarComponent(
            boolean hasPack,
            @NotNull HudPreferenceStore.Prefs prefs,
            float yaw,
            long timeTicks,
            boolean storm,
            boolean thunder,
            @NotNull ZoneInfo zone
    ) {
        net.kyori.adventure.key.Key defaultFont = net.kyori.adventure.key.Key.key("minecraft", "default");
        Component sep = mm.deserialize(" <dark_gray>·</dark_gray> ").font(defaultFont);
        Component result = Component.empty();
        boolean hasAny = false;

        if (prefs.isClockEnabled()) {
            String timeStr = UiHudGlyphs.formatWorldTime(timeTicks);
            String weatherLabel = UiHudGlyphs.resolveWeatherLabel(timeTicks, storm, thunder);
            Component clockText = mm.deserialize("<#e2f0ff>" + timeStr + "</#e2f0ff> <gray>" + weatherLabel + "</gray>").font(defaultFont);
            Component clockPart = hasPack
                    ? Component.empty()
                            .append(UiHudGlyphs.uiGlyph(UiHudGlyphs.resolveWeatherIconGlyph(timeTicks, storm, thunder)))
                            .append(Component.space().font(defaultFont))
                            .append(clockText)
                    : clockText;
            result = result.append(clockPart);
            hasAny = true;
        }

        if (prefs.isCompassEnabled()) {
            if (hasAny) result = result.append(sep);
            Component compassPart = hasPack
                    ? UiHudGlyphs.uiGlyph(UiHudGlyphs.compassGlyphForYaw(yaw))
                    : mm.deserialize("<#f5c542><bold>[" + UiHudGlyphs.compassLabelForYaw(yaw) + "]</bold></#f5c542>").font(defaultFont);
            result = result.append(compassPart);
            hasAny = true;
        }

        if (prefs.isRegionEnabled()) {
            if (hasAny) result = result.append(sep);
            Component zoneText = mm.deserialize("<" + zone.hex + "><bold>" + zone.displayName + "</bold></" + zone.hex + ">").font(defaultFont);
            Component regionPart = hasPack
                    ? Component.empty()
                            .append(UiHudGlyphs.uiGlyph(UiHudGlyphs.ICON_CREST))
                            .append(Component.space().font(defaultFont))
                            .append(zoneText)
                    : zoneText;
            result = result.append(regionPart);
        }

        return result;
    }

    /**
     * Displays a sleek pixel-art ribbon Title Banner when a player enters a major zone or kingdom
     * (respects /hud banner preference, 4s anti-spam cooldown, and clean Bedrock fallback).
     */
    public void showRegionBanner(@NotNull Player player, @Nullable String zoneKey, @Nullable String customSubtitle) {
        if (zoneKey == null || zoneKey.isBlank()) return;
        UUID uuid = player.getUniqueId();
        HudPreferenceStore.Prefs prefs = preferenceStore.get(uuid);
        if (!prefs.isBannerEnabled()) return;
        if (choreographer != null && choreographer.shouldSuppressRegionBanner(uuid)) return;

        long now = System.currentTimeMillis();
        Long prev = lastBannerAt.get(uuid);
        if (prev != null && (now - prev) < BANNER_COOLDOWN_MS) {
            return;
        }
        lastBannerAt.put(uuid, now);

        boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(uuid);
        String upper = zoneKey.toUpperCase(Locale.ROOT).trim();
        String bannerGlyph = UiHudGlyphs.resolveRegionBannerGlyph(upper);

        Component titleComp;
        if (hasPack && bannerGlyph != null) {
            titleComp = UiHudGlyphs.uiGlyph(bannerGlyph);
        } else {
            String fallbackHeader = switch (upper) {
                case "ZENITHAR" -> "<#f5c542><bold>KERAJAAN ZENITHAR</bold></#f5c542>";
                case "SOLTERRA" -> "<#ef5350><bold>KERAJAAN SOLTERRA</bold></#ef5350>";
                case "SYLVAMOOR" -> "<#38bdf8><bold>KERAJAAN SYLVAMOOR</bold></#38bdf8>";
                case "SIONS" -> "<light_purple><bold>TERRA INTERDICTA</bold></light_purple>";
                case "LOBBY" -> "<#f5c542><bold>LOBBY APEXSIONS</bold></#f5c542>";
                case "FISHING" -> "<aqua><bold>AREA MEMANCING</bold></aqua>";
                default -> "<#f5c542><bold>" + upper + "</bold></#f5c542>";
            };
            titleComp = mm.deserialize(fallbackHeader);
        }

        String subText = (customSubtitle != null && !customSubtitle.isBlank()) ? customSubtitle : defaultSubtitleForZone(upper);
        Component subComp = mm.deserialize("<#cbd5e1><sub_text></#cbd5e1>", Placeholder.unparsed("sub_text", subText));

        Title.Times times = Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(2000), Duration.ofMillis(500));
        player.showTitle(Title.title(titleComp, subComp, times));
    }

    /**
     * Broadcasts a dramatic World Boss Ribbon Banner to all online players (respecting /hud banner toggle).
     */
    public void broadcastBossBanner(@NotNull String bossName, @NotNull String subtitle) {
        Title.Times times = Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(3000), Duration.ofMillis(600));
        Component subComp = mm.deserialize(
                "<#fde047><bold><boss></bold></#fde047> <dark_gray>·</dark_gray> <#e2e8f0><sub></#e2e8f0>",
                Placeholder.unparsed("boss", bossName),
                Placeholder.unparsed("sub", subtitle)
        );
        Component packTitle = UiHudGlyphs.uiGlyph(UiHudGlyphs.BANNER_BOSS);
        Component fallbackTitle = mm.deserialize("<#ef4444><bold>WORLD BOSS MUNCUL!</bold></#ef4444>");

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!preferenceStore.get(player.getUniqueId()).isBannerEnabled()) continue;
            boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
            player.showTitle(Title.title(hasPack ? packTitle : fallbackTitle, subComp, times));
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.45f, 1.15f);
        }
    }

    public @NotNull ZoneInfo resolveZone(@Nullable Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return new ZoneInfo("WILDERNESS", "Alam Liar", "#94a3b8");
        }
        String worldName = loc.getWorld().getName().toLowerCase(Locale.ROOT);
        if (worldName.contains("lobby") || worldName.contains("spawn")) {
            return new ZoneInfo("LOBBY", "Lobby Apexsions", "#f5c542");
        }
        if (worldName.contains("nether")) {
            return new ZoneInfo("NETHER", "Dunia Nether", "#f87171");
        }
        if (worldName.contains("the_end") || worldName.endsWith("_end")) {
            return new ZoneInfo("END", "The End", "#c084fc");
        }
        if (plugin.getRegionManager() != null) {
            Optional<Region> regionOpt = plugin.getRegionManager().getRegionAt(loc);
            if (regionOpt.isPresent()) {
                Region r = regionOpt.get();
                String key = r.getKey().toUpperCase(Locale.ROOT);
                String name = IdentityFormatter.getKingdomPlainName(key, r.getDisplayName());
                if ("SIONS".equals(key)) {
                    return new ZoneInfo("SIONS", "Terra Interdicta", "#c084fc");
                }
                return new ZoneInfo(key, name.isBlank() ? key : name, IdentityFormatter.getKingdomHex(key));
            }
        }
        return new ZoneInfo("WILDERNESS", "Alam Liar", "#94a3b8");
    }

    private String defaultSubtitleForZone(String upper) {
        return switch (upper) {
            case "ZENITHAR" -> "Solarium Spire Citadel · Wilayah Timur";
            case "SOLTERRA" -> "Ignis Bastion Fortress · Wilayah Selatan";
            case "SYLVAMOOR" -> "Eldergrove Sanctuary · Wilayah Barat";
            case "SIONS" -> "Zona Terlarang · Reruntuhan Sions";
            case "LOBBY" -> "SafeZone Utama · The Peak Civilizations";
            case "FISHING" -> "Aura Komunitas & Boost Memancing";
            default -> "Apexsions · The Peak Civilizations";
        };
    }

    public record ZoneInfo(@NotNull String key, @NotNull String displayName, @NotNull String hex) {}
}
