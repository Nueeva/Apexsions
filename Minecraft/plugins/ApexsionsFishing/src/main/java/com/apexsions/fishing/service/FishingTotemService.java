package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PyroFishingPro/CustomFishing-inspired 3-block vertical Fishing Totem multiblock.
 * Shift + Right-Click top block with a Fishing Rod to spend Entropy and activate a 15-minute aura.
 */
public class FishingTotemService {

    public static final double DEFAULT_RADIUS = 16.0;
    public static final int DEFAULT_DURATION_SECONDS = 900;

    public record TotemAura(double luckBonus, double weightBonus, double entropyBonus) {
        public static final TotemAura NONE = new TotemAura(0.0, 0.0, 0.0);

        public boolean isActive() {
            return luckBonus > 0.0 || weightBonus > 0.0 || entropyBonus > 0.0;
        }
    }

    private static final class ActiveTotem {
        final UUID id;
        final UUID ownerUuid;
        final String ownerName;
        final Location center;
        final int tier;
        final double radius;
        final long expireEpochMs;
        final TotemAura aura;
        @Nullable UUID hologramUuid;

        ActiveTotem(UUID id, UUID ownerUuid, String ownerName, Location center, int tier, double radius,
                    long expireEpochMs, TotemAura aura, @Nullable UUID hologramUuid) {
            this.id = id;
            this.ownerUuid = ownerUuid;
            this.ownerName = ownerName;
            this.center = center;
            this.tier = tier;
            this.radius = radius;
            this.expireEpochMs = expireEpochMs;
            this.aura = aura;
            this.hologramUuid = hologramUuid;
        }

        boolean isExpired(long nowEpochMs) {
            return nowEpochMs >= expireEpochMs;
        }
    }

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, ActiveTotem> activeTotems = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;

    public FishingTotemService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.totem.enabled", true);
    }

    public static boolean isValidTotemMaterials(@NotNull Material base, @NotNull Material mid, @NotNull Material top) {
        boolean baseOk = base == Material.GOLD_BLOCK || base == Material.DIAMOND_BLOCK;
        boolean midOk = mid == Material.PRISMARINE
                || mid == Material.PRISMARINE_BRICKS
                || mid == Material.DARK_PRISMARINE
                || mid == Material.SEA_LANTERN;
        boolean topOk = top == Material.LANTERN || top == Material.SOUL_LANTERN || top == Material.BEACON;
        return baseOk && midOk && topOk;
    }

    public void startTicker() {
        stopTicker();
        if (!plugin.isEnabled()) return;
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
    }

    public boolean tryActivateTotem(@NotNull Player player, @NotNull Block topBlock) {
        if (!isEnabled()) return false;
        Block midBlock = topBlock.getRelative(0, -1, 0);
        Block baseBlock = topBlock.getRelative(0, -2, 0);
        if (!isValidTotemMaterials(baseBlock.getType(), midBlock.getType(), topBlock.getType())) {
            return false;
        }

        long now = System.currentTimeMillis();
        for (ActiveTotem t : activeTotems.values()) {
            if (!t.isExpired(now) && t.ownerUuid.equals(player.getUniqueId())) {
                player.sendMessage(plugin.prefixedMessage("<yellow>Kamu sudah memiliki Totem Memancing yang aktif.</yellow>"));
                return true;
            }
        }

        int tier = baseBlock.getType() == Material.DIAMOND_BLOCK ? 2 : 1;
        long cost = tier == 2 ? 850L : 500L;
        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (!stats.spendEntropy(cost)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Entropy kurang!</red> <gray>Aktivasi Totem Tier " + tier
                    + " butuh <light_purple>" + cost + " Entropy</light_purple> (saldomu: <white>" + stats.getEntropy() + "</white>).</gray>"));
            return true;
        }
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        int durSec = Math.max(60, plugin.getConfig().getInt("settings.totem.duration-seconds", DEFAULT_DURATION_SECONDS));
        double radius = Math.max(6.0, plugin.getConfig().getDouble("settings.totem.radius", DEFAULT_RADIUS));
        TotemAura aura = tier == 2
                ? new TotemAura(0.28, 0.15, 0.20)
                : new TotemAura(0.20, 0.10, 0.10);

        Location center = topBlock.getLocation().add(0.5, 0.5, 0.5);
        UUID holoUuid = null;
        if (center.getWorld() != null) {
            try {
                TextDisplay td = center.getWorld().spawn(center.clone().add(0, 1.25, 0), TextDisplay.class, entity -> {
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setShadowed(true);
                    entity.setSeeThrough(false);
                    entity.setPersistent(false);
                    entity.setViewRange(0.85f);
                });
                holoUuid = td.getUniqueId();
            } catch (Throwable ignored) {}
            center.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, tier == 2 ? 1.35f : 1.1f);
        }

        ActiveTotem totem = new ActiveTotem(
                UUID.randomUUID(), player.getUniqueId(), player.getName(),
                center, tier, radius, now + durSec * 1000L, aura, holoUuid
        );
        activeTotems.put(totem.id, totem);
        updateHologram(totem, now);

        player.sendMessage(plugin.prefixedMessage("<gold><bold>Totem Memancing Tier " + tier + " Aktif!</bold></gold> "
                + "<gray>(Radius " + (int) radius + "m · +" + Math.round(aura.luckBonus * 100) + "% Luck · "
                + (durSec / 60) + " menit)</gray>"));
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().sendActionBar(player, 2,
                        mm.deserialize("<gold><bold>Totem Tier " + tier + " Aktif</bold></gold> <dark_gray>·</dark_gray> <aqua>+"
                                + Math.round(aura.luckBonus * 100) + "% Luck</aqua>"), 60);
            }
        } catch (Throwable ignored) {}
        return true;
    }

    public @NotNull TotemAura getTotemBonusAt(@Nullable Location loc) {
        if (loc == null || loc.getWorld() == null) return TotemAura.NONE;
        long now = System.currentTimeMillis();
        TotemAura best = TotemAura.NONE;
        for (ActiveTotem t : activeTotems.values()) {
            if (t.isExpired(now)) continue;
            if (t.center.getWorld() != null && t.center.getWorld().equals(loc.getWorld())) {
                double distSq = t.center.distanceSquared(loc);
                if (distSq <= t.radius * t.radius && t.aura.luckBonus > best.luckBonus) {
                    best = t.aura;
                }
            }
        }
        return best;
    }

    public void showTotemGuideDialog(@NotNull Player player) {
        List<String> lines = List.of(
                "<gold><bold>Struktur 3 Blok Vertikal:</bold></gold>",
                "<gray>Atas (Top):</gray> <aqua>Lantern / Soul Lantern / Beacon</aqua>",
                "<gray>Tengah (Mid):</gray> <aqua>Prismarine / Sea Lantern</aqua>",
                "<gray>Bawah (Base):</gray> <gold>Gold Block (Tier 1)</gold> <gray>/</gray> <aqua>Diamond Block (Tier 2)</aqua>",
                "",
                "<gray>Cara aktifkan:</gray> <yellow>Shift + Klik Kanan</yellow> <gray>blok paling atas dengan Joran!</gray>",
                "<gray>Tier 1 (500 Entropy):</gray> <green>+20% Luck, +10% Bobot, +10% Entropy</green>",
                "<gray>Tier 2 (850 Entropy):</gray> <aqua>+28% Luck, +15% Bobot, +20% Entropy</aqua>"
        );
        Runnable chatFallback = () -> {
            player.sendMessage(plugin.prefixedMessage("<gold><bold>Panduan Fishing Totem</bold></gold>"));
            for (String l : lines) {
                player.sendMessage(mm.deserialize("  " + l));
            }
        };
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().showNoticeDialog(
                        player,
                        "<gold><bold>Panduan Fishing Totem</bold></gold>",
                        lines,
                        new ItemStack(Material.SEA_LANTERN),
                        "<green>Mengerti</green>",
                        chatFallback
                );
                return;
            }
        } catch (Throwable ignored) {}
        chatFallback.run();
    }

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, ActiveTotem>> it = activeTotems.entrySet().iterator();
        while (it.hasNext()) {
            ActiveTotem t = it.next().getValue();
            if (t.isExpired(now)) {
                removeHologram(t);
                it.remove();
                continue;
            }
            updateHologram(t, now);
            World w = t.center.getWorld();
            if (w != null) {
                Color col = t.tier == 2 ? Color.fromRGB(56, 189, 248) : Color.fromRGB(245, 197, 66);
                Particle.DustOptions dust = new Particle.DustOptions(col, 1.1f);
                for (int i = 0; i < 8; i++) {
                    double ang = (Math.PI * 2.0 * i) / 8.0 + (now * 0.001);
                    double x = t.center.getX() + Math.cos(ang) * 1.4;
                    double z = t.center.getZ() + Math.sin(ang) * 1.4;
                    w.spawnParticle(Particle.DUST, x, t.center.getY() - 0.8, z, 1, 0, 0, 0, 0, dust);
                }
            }
        }
    }

    private void updateHologram(@NotNull ActiveTotem t, long nowEpochMs) {
        if (t.hologramUuid == null) return;
        var entity = Bukkit.getEntity(t.hologramUuid);
        if (!(entity instanceof TextDisplay td) || !td.isValid()) return;
        long sec = Math.max(0L, (t.expireEpochMs - nowEpochMs) / 1000L);
        String timeStr = String.format("%02d:%02d", sec / 60L, sec % 60L);
        String color = t.tier == 2 ? "#38bdf8" : "#f5c542";
        td.text(mm.deserialize("<" + color + "><bold>Fishing Totem T" + t.tier + "</bold></" + color + ">\n"
                + "<white>+" + Math.round(t.aura.luckBonus * 100) + "% Luck · Radius " + (int) t.radius + "m</white>\n"
                + "<gray>Sisa: <yellow>" + timeStr + "</yellow></gray>"));
    }

    private void removeHologram(@NotNull ActiveTotem t) {
        if (t.hologramUuid == null) return;
        try {
            var entity = Bukkit.getEntity(t.hologramUuid);
            if (entity != null) entity.remove();
        } catch (Throwable ignored) {}
    }

    public int getActiveTotemCount() {
        return activeTotems.size();
    }

    public void shutdownSync() {
        stopTicker();
        for (ActiveTotem t : new ArrayList<>(activeTotems.values())) {
            removeHologram(t);
        }
        activeTotems.clear();
    }
}
