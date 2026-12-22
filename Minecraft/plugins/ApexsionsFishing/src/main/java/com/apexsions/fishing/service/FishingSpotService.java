package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LiteFish-inspired throwable Fishing Spots (Chum Bait).
 * Spawns a floating TextDisplay hologram + particle ring over Water/Lava pools,
 * tracking remaining catch quota & expiry time and cleaning up synchronously on shutdown.
 */
public class FishingSpotService {

    public static final double DEFAULT_SPOT_RADIUS = 4.5;
    public static final int DEFAULT_MAX_PER_PLAYER = 1;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    public final NamespacedKey keyChumType;

    private final Map<UUID, ActiveSpot> activeSpots = new ConcurrentHashMap<>();
    private final Map<UUID, PendingDrop> pendingDrops = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;

    public enum SpotType {
        LUCKY_CHUM(
                "lucky_chum",
                "<#38bdf8><bold>Lucky Chum</bold></#38bdf8>",
                2005,
                40,
                300,
                0.40,
                0,
                0.0,
                "royal",
                "#38bdf8",
                Color.fromRGB(56, 189, 248),
                "+40% Peluang Rare+"
        ),
        FRENZY_CHUM(
                "frenzy_chum",
                "<#f59e0b><bold>Frenzy Chum</bold></#f59e0b>",
                2006,
                50,
                300,
                0.15,
                1,
                0.0,
                "legendary",
                "#f59e0b",
                Color.fromRGB(245, 197, 66),
                "x2 Drop Tangkapan"
        ),
        ABYSSAL_CHUM(
                "abyssal_chum",
                "<#c084fc><bold>Abyssal Chum</bold></#c084fc>",
                2007,
                30,
                300,
                0.30,
                0,
                0.15,
                "mythic",
                "#c084fc",
                Color.fromRGB(168, 85, 247),
                "+15% Sea Creature & +30% Void/Lava Luck"
        );

        private final String id;
        private final String displayName;
        private final int customModelData;
        private final int initialCharges;
        private final int durationSeconds;
        private final double luckBonus;
        private final int extraDropCount;
        private final double seaCreatureBonus;
        private final String tooltipTier;
        private final String accentHex;
        private final Color dustColor;
        private final String shortEffect;

        SpotType(String id, String displayName, int customModelData, int initialCharges, int durationSeconds,
                 double luckBonus, int extraDropCount, double seaCreatureBonus, String tooltipTier,
                 String accentHex, Color dustColor, String shortEffect) {
            this.id = id;
            this.displayName = displayName;
            this.customModelData = customModelData;
            this.initialCharges = initialCharges;
            this.durationSeconds = durationSeconds;
            this.luckBonus = luckBonus;
            this.extraDropCount = extraDropCount;
            this.seaCreatureBonus = seaCreatureBonus;
            this.tooltipTier = tooltipTier;
            this.accentHex = accentHex;
            this.dustColor = dustColor;
            this.shortEffect = shortEffect;
        }

        public @NotNull String getId() { return id; }
        public @NotNull String getDisplayName() { return displayName; }
        public int getCustomModelData() { return customModelData; }
        public int getInitialCharges() { return initialCharges; }
        public int getDurationSeconds() { return durationSeconds; }
        public double getLuckBonus() { return luckBonus; }
        public int getExtraDropCount() { return extraDropCount; }
        public double getSeaCreatureBonus() { return seaCreatureBonus; }
        public @NotNull String getTooltipTier() { return tooltipTier; }
        public @NotNull String getAccentHex() { return accentHex; }
        public @NotNull Color getDustColor() { return dustColor; }
        public @NotNull String getShortEffect() { return shortEffect; }

        public static @Nullable SpotType fromId(@Nullable String raw) {
            if (raw == null || raw.isBlank()) return null;
            String key = raw.trim().toLowerCase(Locale.ROOT);
            for (SpotType t : values()) {
                if (t.id.equals(key)) return t;
            }
            return null;
        }
    }

    public static final class ActiveSpot {
        public final UUID id;
        public final UUID ownerUuid;
        public final String ownerName;
        public final SpotType type;
        public final Location center;
        public final double radius;
        public final long expireEpochMs;
        public int remainingCharges;
        public @Nullable UUID hologramUuid;

        public ActiveSpot(UUID id, UUID ownerUuid, String ownerName, SpotType type, Location center,
                          double radius, long expireEpochMs, int remainingCharges, @Nullable UUID hologramUuid) {
            this.id = id;
            this.ownerUuid = ownerUuid;
            this.ownerName = ownerName;
            this.type = type;
            this.center = center;
            this.radius = radius;
            this.expireEpochMs = expireEpochMs;
            this.remainingCharges = remainingCharges;
            this.hologramUuid = hologramUuid;
        }

        public boolean isExpired(long nowEpochMs) {
            return remainingCharges <= 0 || nowEpochMs >= expireEpochMs;
        }

        public long remainingSeconds(long nowEpochMs) {
            return Math.max(0L, (expireEpochMs - nowEpochMs) / 1000L);
        }

        public boolean decrementCharge() {
            if (remainingCharges > 0) {
                remainingCharges--;
            }
            return remainingCharges <= 0;
        }
    }

    private record PendingDrop(UUID ownerUuid, String ownerName, SpotType type, Item entity, int ticksLeft) {}

    public FishingSpotService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.keyChumType = new NamespacedKey(plugin, "spot_chum_type");
    }

    public void startTicker() {
        if (!plugin.isEnabled()) return;
        stopTicker();
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 4L, 4L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.spots.enabled", true);
    }

    public double getSpotRadius() {
        return Math.max(2.5, Math.min(10.0, plugin.getConfig().getDouble("settings.spots.radius", DEFAULT_SPOT_RADIUS)));
    }

    public int getMaxSpotsPerPlayer() {
        return Math.max(1, plugin.getConfig().getInt("settings.spots.max-per-player", DEFAULT_MAX_PER_PLAYER));
    }

    public static boolean canPlayerSpawnSpot(int currentActiveForPlayer, int maxAllowed) {
        return currentActiveForPlayer < Math.max(1, maxAllowed);
    }

    public @NotNull ItemStack createChumItem(@NotNull SpotType type, int amount) {
        int clamped = Math.max(1, Math.min(64, amount));
        ItemStack stack = new ItemStack(Material.GLOW_BERRIES, clamped);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + type.getDisplayName()));
            meta.setCustomModelData(type.getCustomModelData());
            meta.getPersistentDataContainer().set(keyChumType, PersistentDataType.STRING, type.getId());
            meta.lore(List.of(
                    mm.deserialize("<!i><gray>Lempar (tombol Q) ke permukaan <aqua>Air</aqua> atau <gold>Lava</gold></gray>"),
                    mm.deserialize("<!i><gray>untuk membuka <white>Fishing Spot</white> bersama!</gray>"),
                    mm.deserialize("<!i>"),
                    mm.deserialize("<!i><gray>Efek:</gray> <" + type.getAccentHex() + ">" + type.getShortEffect() + "</" + type.getAccentHex() + ">"),
                    mm.deserialize("<!i><gray>Kuota:</gray> <yellow>" + type.getInitialCharges() + " tangkapan</yellow> <dark_gray>·</dark_gray> <aqua>" + (type.getDurationSeconds() / 60) + " menit</aqua>")
            ));
            stack.setItemMeta(meta);
        }
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().applyTooltipStyle(stack, type.getTooltipTier());
            }
        } catch (Throwable ignored) {}
        return stack;
    }

    public @Nullable SpotType identifyChum(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String id = meta.getPersistentDataContainer().get(keyChumType, PersistentDataType.STRING);
        return SpotType.fromId(id);
    }

    public boolean handleChumDrop(@NotNull Player player, @NotNull Item droppedItem) {
        if (!isEnabled()) return false;
        SpotType type = identifyChum(droppedItem.getItemStack());
        if (type == null) return false;
        pendingDrops.put(droppedItem.getUniqueId(), new PendingDrop(
                player.getUniqueId(), player.getName(), type, droppedItem, 60
        ));
        return true;
    }

    private long tickCounter = 0L;

    private void tick() {
        tickCounter += 4L;
        long now = System.currentTimeMillis();

        // 1. Check thrown Chum Bait drops touching Water or Lava
        Iterator<Map.Entry<UUID, PendingDrop>> dropIt = pendingDrops.entrySet().iterator();
        while (dropIt.hasNext()) {
            Map.Entry<UUID, PendingDrop> e = dropIt.next();
            PendingDrop pd = e.getValue();
            if (pd.entity == null || !pd.entity.isValid() || pd.entity.isDead()) {
                dropIt.remove();
                continue;
            }
            Location loc = pd.entity.getLocation();
            Material mat = loc.getBlock().getType();
            Material below = loc.clone().add(0, -0.35, 0).getBlock().getType();
            boolean hitLiquid = mat == Material.WATER || mat == Material.LAVA
                    || below == Material.WATER || below == Material.LAVA;
            if (hitLiquid) {
                dropIt.remove();
                tryActivateSpotFromDrop(pd, loc);
                continue;
            }
            if (pd.ticksLeft <= 4) {
                dropIt.remove();
            } else {
                e.setValue(new PendingDrop(pd.ownerUuid, pd.ownerName, pd.type, pd.entity, pd.ticksLeft - 4));
            }
        }

        // 2. Maintain active spots (particle ring + hologram update every 20 ticks + expiry)
        boolean updateVisuals = (tickCounter % 20L == 0L);
        Iterator<Map.Entry<UUID, ActiveSpot>> spotIt = activeSpots.entrySet().iterator();
        while (spotIt.hasNext()) {
            ActiveSpot spot = spotIt.next().getValue();
            if (spot.isExpired(now)) {
                removeSpotHologram(spot);
                spotIt.remove();
                continue;
            }
            if (updateVisuals && spot.center.getWorld() != null) {
                renderSpotParticles(spot);
                updateSpotHologram(spot, now);
            }
        }
    }

    private void tryActivateSpotFromDrop(@NotNull PendingDrop pd, @NotNull Location hitLoc) {
        Player owner = Bukkit.getPlayer(pd.ownerUuid);
        int activeForOwner = countActiveSpotsForOwner(pd.ownerUuid);
        if (!canPlayerSpawnSpot(activeForOwner, getMaxSpotsPerPlayer())) {
            if (owner != null && owner.isOnline()) {
                owner.sendMessage(plugin.prefixedMessage("<yellow>Batas Fishing Spot aktifmu sudah penuh (" + getMaxSpotsPerPlayer() + ").</yellow> <gray>Tunggu spot lamamu selesai dulu.</gray>"));
            }
            return;
        }
        ItemStack stack = pd.entity.getItemStack();
        if (stack.getAmount() > 1) {
            stack.setAmount(stack.getAmount() - 1);
            pd.entity.setItemStack(stack);
            if (owner != null && owner.isOnline()) {
                ItemStack leftover = stack.clone();
                pd.entity.remove();
                FishLeapAnimator.deliverSafely(owner, leftover, plugin);
            }
        } else {
            pd.entity.remove();
        }

        Location center = new Location(hitLoc.getWorld(), hitLoc.getBlockX() + 0.5, hitLoc.getBlockY() + 0.9, hitLoc.getBlockZ() + 0.5);
        spawnSpot(pd.ownerUuid, pd.ownerName, pd.type, center);
    }

    public @NotNull ActiveSpot spawnSpot(@NotNull UUID ownerUuid,
                                         @NotNull String ownerName,
                                         @NotNull SpotType type,
                                         @NotNull Location center) {
        long expireAt = System.currentTimeMillis() + (type.getDurationSeconds() * 1000L);
        UUID spotId = UUID.randomUUID();
        UUID holoUuid = null;
        if (center.getWorld() != null) {
            try {
                TextDisplay td = center.getWorld().spawn(center.clone().add(0, 1.35, 0), TextDisplay.class, entity -> {
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setShadowed(true);
                    entity.setSeeThrough(false);
                    entity.setPersistent(false);
                    entity.setViewRange(0.75f);
                });
                holoUuid = td.getUniqueId();
            } catch (Throwable ignored) {}
            center.getWorld().playSound(center, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.9f, 1.15f);
        }

        ActiveSpot spot = new ActiveSpot(
                spotId, ownerUuid, ownerName, type, center.clone(),
                getSpotRadius(), expireAt, type.getInitialCharges(), holoUuid
        );
        activeSpots.put(spotId, spot);
        updateSpotHologram(spot, System.currentTimeMillis());

        Player owner = Bukkit.getPlayer(ownerUuid);
        if (owner != null && owner.isOnline()) {
            owner.sendMessage(plugin.prefixedMessage("<green>Fishing Spot aktif!</green> " + type.getDisplayName()
                    + " <gray>(" + type.getShortEffect() + " · " + type.getInitialCharges() + " tangkapan).</gray>"));
            try {
                if (ApexsionsCoreProvider.isAvailable()) {
                    ApexsionsCoreProvider.get().sendActionBar(owner, 2,
                            mm.deserialize(type.getDisplayName() + " <dark_gray>·</dark_gray> <white>" + type.getShortEffect() + "</white>"), 60);
                }
            } catch (Throwable ignored) {}
        }
        return spot;
    }

    public int countActiveSpotsForOwner(@NotNull UUID ownerUuid) {
        long now = System.currentTimeMillis();
        int count = 0;
        for (ActiveSpot s : activeSpots.values()) {
            if (!s.isExpired(now) && s.ownerUuid.equals(ownerUuid)) count++;
        }
        return count;
    }

    public @Nullable ActiveSpot getActiveSpotAt(@Nullable Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        long now = System.currentTimeMillis();
        for (ActiveSpot spot : activeSpots.values()) {
            if (spot.isExpired(now)) continue;
            if (spot.center.getWorld() != null && spot.center.getWorld().equals(loc.getWorld())) {
                double dx = loc.getX() - spot.center.getX();
                double dz = loc.getZ() - spot.center.getZ();
                double dy = Math.abs(loc.getY() - spot.center.getY());
                if ((dx * dx + dz * dz) <= (spot.radius * spot.radius) && dy <= 5.0) {
                    return spot;
                }
            }
        }
        return null;
    }

    public void consumeCatch(@Nullable ActiveSpot spot) {
        if (spot == null) return;
        boolean exhausted = spot.decrementCharge();
        if (exhausted) {
            removeSpotHologram(spot);
            activeSpots.remove(spot.id);
        } else {
            updateSpotHologram(spot, System.currentTimeMillis());
        }
    }

    private void renderSpotParticles(@NotNull ActiveSpot spot) {
        World w = spot.center.getWorld();
        if (w == null) return;
        Particle.DustOptions dust = new Particle.DustOptions(spot.type.getDustColor(), 1.15f);
        int points = 16;
        double y = spot.center.getY() - 0.55;
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points + (tickCounter * 0.04);
            double x = spot.center.getX() + Math.cos(ang) * spot.radius;
            double z = spot.center.getZ() + Math.sin(ang) * spot.radius;
            w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust);
        }
    }

    private void updateSpotHologram(@NotNull ActiveSpot spot, long nowEpochMs) {
        if (spot.hologramUuid == null) return;
        var entity = Bukkit.getEntity(spot.hologramUuid);
        if (!(entity instanceof TextDisplay td) || !td.isValid()) return;
        long sec = spot.remainingSeconds(nowEpochMs);
        String timeStr = String.format("%02d:%02d", sec / 60L, sec % 60L);
        String text = spot.type.getDisplayName()
                + "\n<white>" + spot.type.getShortEffect() + "</white>"
                + "\n<gray>Sisa: <yellow>" + spot.remainingCharges + "/" + spot.type.getInitialCharges()
                + "</yellow> <dark_gray>·</dark_gray> <aqua>" + timeStr + "</aqua></gray>";
        td.text(mm.deserialize(text));
    }

    private void removeSpotHologram(@NotNull ActiveSpot spot) {
        if (spot.hologramUuid == null) return;
        try {
            var entity = Bukkit.getEntity(spot.hologramUuid);
            if (entity != null) {
                entity.remove();
            }
        } catch (Throwable ignored) {}
    }

    public int getActiveSpotCount() {
        return activeSpots.size();
    }

    public void shutdownSync() {
        stopTicker();
        for (ActiveSpot spot : new ArrayList<>(activeSpots.values())) {
            removeSpotHologram(spot);
        }
        activeSpots.clear();
        pendingDrops.clear();
    }
}
