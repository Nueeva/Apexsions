package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.PlayerFishingStats;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages animated 3D Fisch-style Cosmetic Bobbers (ItemDisplay entities) floating
 * smoothly atop active FishHooks — including spinning Black Hole Singularities,
 * Sakura Lanterns, Golden Ducks, Royal Crowns, and rod-matched bobbers.
 *
 * Strictly non-persistent (never saved to chunks) and safely cleaned up on cancel/disable.
 */
public class FishingBobberService {

    private static final Particle.DustOptions DUST_BLACKHOLE_PURPLE = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.05f);
    private static final Particle.DustOptions DUST_BLACKHOLE_ORANGE = new Particle.DustOptions(Color.fromRGB(249, 115, 22), 0.95f);
    private static final Particle.DustOptions DUST_GOLD = new Particle.DustOptions(Color.fromRGB(245, 197, 66), 0.9f);
    private static final Particle.DustOptions DUST_AQUA = new Particle.DustOptions(Color.fromRGB(34, 211, 238), 0.9f);

    private final ApexsionsFishing plugin;
    private final Map<UUID, ActiveBobber> activeBobbers = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;
    private long tickCounter = 0L;

    private static final class ActiveBobber {
        final UUID playerUuid;
        final FishHook hook;
        final ItemDisplay display;
        final BobberCosmetic cosmetic;
        float yawDeg;

        ActiveBobber(UUID playerUuid, FishHook hook, ItemDisplay display, BobberCosmetic cosmetic) {
            this.playerUuid = playerUuid;
            this.hook = hook;
            this.display = display;
            this.cosmetic = cosmetic;
            this.yawDeg = 0f;
        }
    }

    public FishingBobberService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public void startTicker() {
        stopTicker();
        if (!plugin.isEnabled()) return;
        this.tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 2L, 2L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
    }

    public @NotNull BobberCosmetic resolveEffectiveBobber(@NotNull Player player, @Nullable ItemStack rod) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        String selected = stats.getSelectedBobber();
        if (selected != null && !selected.equalsIgnoreCase(BobberCosmetic.MODE_AUTO)) {
            BobberCosmetic custom = BobberCosmetic.fromId(selected);
            if (custom != null && custom.isUnlockedFor(player, stats)) {
                return custom;
            }
        }
        String rodId = null;
        if (rod != null && rod.hasItemMeta() && rod.getItemMeta() != null) {
            rodId = rod.getItemMeta().getPersistentDataContainer()
                    .get(plugin.getRodManager().keyRodId, PersistentDataType.STRING);
        }
        return BobberCosmetic.forRodId(rodId);
    }

    public void attachBobber(@NotNull Player player, @Nullable FishHook hook, @Nullable ItemStack rod) {
        removeBobber(player.getUniqueId());
        if (hook == null || !hook.isValid() || hook.getWorld() == null) return;

        BobberCosmetic cosmetic = resolveEffectiveBobber(player, rod);
        Location spawnLoc = hook.getLocation().clone().add(0.0, 0.14, 0.0);

        try {
            ItemDisplay display = hook.getWorld().spawn(spawnLoc, ItemDisplay.class, entity -> {
                entity.setPersistent(false);
                entity.setItemStack(createBobberDisplayItem(cosmetic));
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                entity.setBillboard(Display.Billboard.FIXED);
                entity.setTeleportDuration(1);
                entity.setInterpolationDuration(2);
                entity.setViewRange(1.2f);
                entity.setShadowRadius(0.0f);
                entity.setShadowStrength(0.0f);
                if (cosmetic.isEmissiveGlow()) {
                    entity.setBrightness(new Display.Brightness(15, 15));
                }
                float s = (cosmetic == BobberCosmetic.BLACK_HOLE) ? 0.64f : 0.50f;
                entity.setTransformation(new Transformation(
                        new Vector3f(0f, 0.06f, 0f),
                        new AxisAngle4f(0f, 0f, 1f, 0f),
                        new Vector3f(s, s, s),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
            });
            activeBobbers.put(player.getUniqueId(), new ActiveBobber(player.getUniqueId(), hook, display, cosmetic));
        } catch (Throwable ignored) {
            // Safe fallback on environments where ItemDisplay spawn is restricted
        }
    }

    public void onBiteBurst(@NotNull Player player) {
        ActiveBobber active = activeBobbers.get(player.getUniqueId());
        if (active == null || !active.hook.isValid()) return;
        Location loc = active.hook.getLocation().clone().add(0.0, 0.2, 0.0);
        World w = loc.getWorld();
        if (w == null) return;

        if (active.cosmetic == BobberCosmetic.BLACK_HOLE) {
            w.spawnParticle(Particle.REVERSE_PORTAL, loc, 18, 0.35, 0.25, 0.35, 0.12);
            w.spawnParticle(Particle.DUST, loc, 12, 0.3, 0.2, 0.3, 0.0, DUST_BLACKHOLE_ORANGE);
        } else if (active.cosmetic == BobberCosmetic.GHOST_LANTERN) {
            w.spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 12, 0.25, 0.2, 0.25, 0.04);
        } else if (active.cosmetic == BobberCosmetic.FROST_STAR) {
            w.spawnParticle(Particle.SNOWFLAKE, loc, 14, 0.3, 0.25, 0.3, 0.04);
            w.spawnParticle(Particle.END_ROD, loc, 6, 0.2, 0.2, 0.2, 0.03);
        } else {
            w.spawnParticle(Particle.SPLASH, loc, 14, 0.25, 0.15, 0.25, 0.1);
            w.spawnParticle(Particle.BUBBLE_POP, loc, 8, 0.25, 0.15, 0.25, 0.04);
        }
    }

    public void removeBobber(@NotNull UUID playerUuid) {
        ActiveBobber removed = activeBobbers.remove(playerUuid);
        if (removed != null && removed.display != null && removed.display.isValid()) {
            try {
                removed.display.remove();
            } catch (Throwable ignored) {}
        }
    }

    public void shutdownSync() {
        stopTicker();
        for (ActiveBobber active : activeBobbers.values()) {
            if (active.display != null && active.display.isValid()) {
                try {
                    active.display.remove();
                } catch (Throwable ignored) {}
            }
        }
        activeBobbers.clear();
    }

    private void tickAll() {
        if (activeBobbers.isEmpty()) return;
        tickCounter++;
        boolean emitParticles = (tickCounter % 2 == 0); // Every 4 ticks (200ms)

        Iterator<Map.Entry<UUID, ActiveBobber>> it = activeBobbers.entrySet().iterator();
        while (it.hasNext()) {
            ActiveBobber ab = it.next().getValue();
            Player player = Bukkit.getPlayer(ab.playerUuid);
            if (player == null || !player.isOnline()
                    || !ab.hook.isValid() || ab.hook.isDead()
                    || !ab.display.isValid() || ab.display.isDead()) {
                if (ab.display != null && ab.display.isValid()) {
                    try {
                        ab.display.remove();
                    } catch (Throwable ignored) {}
                }
                it.remove();
                continue;
            }

            float spinStep = (ab.cosmetic == BobberCosmetic.BLACK_HOLE) ? 14.0f
                    : (ab.cosmetic == BobberCosmetic.GOLDEN_DUCK ? 2.5f : 6.0f);
            ab.yawDeg = (ab.yawDeg + spinStep) % 360.0f;
            double bobY = Math.sin(tickCounter * 0.28) * 0.055;

            Location target = ab.hook.getLocation().clone().add(0.0, 0.15 + bobY, 0.0);
            target.setYaw(ab.yawDeg);
            target.setPitch(0.0f);
            ab.display.teleport(target);

            if (emitParticles) {
                emitAmbientParticles(ab, target);
            }
        }
    }

    private void emitAmbientParticles(@NotNull ActiveBobber ab, @NotNull Location center) {
        World w = center.getWorld();
        if (w == null) return;

        switch (ab.cosmetic) {
            case BLACK_HOLE -> {
                double angle = Math.toRadians(ab.yawDeg * 2.0);
                double r = 0.42;
                double ox = Math.cos(angle) * r;
                double oz = Math.sin(angle) * r;
                w.spawnParticle(Particle.REVERSE_PORTAL, center.getX() + ox, center.getY() + 0.05, center.getZ() + oz, 1, 0, 0, 0, 0.02);
                w.spawnParticle(Particle.PORTAL, center.getX() - ox, center.getY() + 0.08, center.getZ() - oz, 2, 0.06, 0.06, 0.06, 0.08);
                w.spawnParticle(Particle.DUST, center.getX() + ox * 0.85, center.getY() + 0.06, center.getZ() + oz * 0.85, 1, 0, 0, 0, 0, DUST_BLACKHOLE_PURPLE);
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.DUST, center.getX() - ox * 0.75, center.getY() + 0.04, center.getZ() - oz * 0.75, 1, 0, 0, 0, 0, DUST_BLACKHOLE_ORANGE);
                }
            }
            case GHOST_LANTERN -> {
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, center.getX(), center.getY() + 0.15, center.getZ(), 1, 0.12, 0.08, 0.12, 0.01);
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.WITCH, center, 1, 0.18, 0.1, 0.18, 0.0);
                }
            }
            case FROST_STAR -> {
                w.spawnParticle(Particle.SNOWFLAKE, center.getX(), center.getY() + 0.15, center.getZ(), 1, 0.18, 0.12, 0.18, 0.01);
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.END_ROD, center, 1, 0.14, 0.1, 0.14, 0.005);
                }
            }
            case HALO_PEARL -> w.spawnParticle(Particle.END_ROD, center.getX(), center.getY() + 0.18, center.getZ(), 1, 0.14, 0.1, 0.14, 0.008);
            case SAKURA_LANTERN -> {
                w.spawnParticle(Particle.CHERRY_LEAVES, center.getX(), center.getY() + 0.25, center.getZ(), 1, 0.2, 0.1, 0.2, 0.01);
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.FLAME, center.getX(), center.getY() + 0.12, center.getZ(), 1, 0.04, 0.04, 0.04, 0.002);
                }
            }
            case ROYAL_CROWN -> w.spawnParticle(Particle.DUST, center.getX(), center.getY() + 0.18, center.getZ(), 2, 0.16, 0.1, 0.16, 0, DUST_GOLD);
            case CLOVER_COIN -> w.spawnParticle(Particle.HAPPY_VILLAGER, center.getX(), center.getY() + 0.12, center.getZ(), 1, 0.18, 0.08, 0.18, 0.0);
            case ATLANTEAN -> w.spawnParticle(Particle.DUST, center.getX(), center.getY() + 0.10, center.getZ(), 1, 0.18, 0.06, 0.18, 0, DUST_AQUA);
            case GOLDEN_DUCK, AQUA_ORB -> {
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.BUBBLE_POP, center.getX(), center.getY(), center.getZ(), 1, 0.18, 0.04, 0.18, 0.01);
                }
            }
        }
    }

    public static @NotNull ItemStack createBobberDisplayItem(@NotNull BobberCosmetic cosmetic) {
        ItemStack item = new ItemStack(BobberCosmetic.ITEM_MATERIAL);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(cosmetic.getCustomModelData());
            item.setItemMeta(meta);
        }
        return item;
    }
}
