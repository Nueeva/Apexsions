package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cinematic rarity-scaled leaping catch animation (1.4x-3.2x Java-only ItemDisplay arc
 * with Bedrock-friendly particle trail and guaranteed zero-loss inventory delivery).
 */
public final class FishLeapAnimator {

    private static final double JAVA_VIEWER_RANGE_SQ = 40.0 * 40.0;
    private static final double MAX_FOLLOW_DIST_SQ = 48.0 * 48.0;
    private static final Set<ActiveLeap> ACTIVE_LEAPS = ConcurrentHashMap.newKeySet();

    private static final class ActiveLeap {
        final UUID playerUuid;
        final ItemDisplay display;
        final ItemStack item;
        final AtomicBoolean delivered = new AtomicBoolean(false);
        final @Nullable Runnable extraNotice;
        volatile BukkitTask task;

        ActiveLeap(UUID playerUuid, ItemDisplay display, ItemStack item, @Nullable Runnable extraNotice) {
            this.playerUuid = playerUuid;
            this.display = display;
            this.item = item;
            this.extraNotice = extraNotice;
        }
    }

    private FishLeapAnimator() {}

    /**
     * Pure bounded arc vector launching a caught fish from {@code origin} toward {@code target}.
     */
    public static @NotNull Vector computeLeapVelocity(double dx, double dy, double dz) {
        double safeDx = Double.isFinite(dx) ? dx : 0.0;
        double safeDy = Double.isFinite(dy) ? dy : 0.0;
        double safeDz = Double.isFinite(dz) ? dz : 0.0;
        double horizDist = Math.hypot(safeDx, safeDz);
        double vx = Math.max(-0.95, Math.min(0.95, safeDx * 0.14));
        double vz = Math.max(-0.95, Math.min(0.95, safeDz * 0.14));
        double vy = Math.max(0.32, Math.min(0.88, 0.36 + Math.max(0.0, safeDy) * 0.08 + horizDist * 0.025));
        return new Vector(vx, vy, vz);
    }

    /** Pure rarity-to-scale mapping for cinematic leaping catches (1.4x - 3.2x). */
    public static float scaleForRarity(@Nullable FishRarity rarity) {
        if (rarity == null) return 1.4f;
        return switch (rarity) {
            case SECRET -> 3.2f;
            case LEGENDARY -> 2.8f;
            case EPIC -> 2.2f;
            case RARE -> 1.8f;
            case COMMON, UNCOMMON -> 1.4f;
        };
    }

    /** Pure rarity-to-flight duration in ticks (14 - 18 ticks). */
    public static int flightTicksForRarity(@Nullable FishRarity rarity) {
        if (rarity == null) return 14;
        return switch (rarity) {
            case SECRET, LEGENDARY -> 18;
            case EPIC -> 16;
            case RARE -> 15;
            case COMMON, UNCOMMON -> 14;
        };
    }

    /** Pure parabolic arc offset sampled at normalized progress {@code t} in [0, 1]. */
    public static @NotNull Vector sampleArcOffset(double dx, double dy, double dz, double t, double arcHeight) {
        double safeDx = Double.isFinite(dx) ? dx : 0.0;
        double safeDy = Double.isFinite(dy) ? dy : 0.0;
        double safeDz = Double.isFinite(dz) ? dz : 0.0;
        double safeHeight = Double.isFinite(arcHeight) ? Math.max(0.5, arcHeight) : 1.5;
        double clamped = Double.isFinite(t) ? Math.max(0.0, Math.min(1.0, t)) : 0.0;
        double arcY = 4.0 * safeHeight * clamped * (1.0 - clamped);
        return new Vector(safeDx * clamped, safeDy * clamped + arcY, safeDz * clamped);
    }

    /** Pure namespaced sound key helper (safe in standalone JUnit 5 without CraftServer Registry). */
    public static @NotNull String leapSoundKey(@Nullable FishRarity rarity, @NotNull FishingEnvironment env) {
        if (rarity == FishRarity.SECRET || rarity == FishRarity.LEGENDARY) {
            return "minecraft:ui.toast.challenge_complete";
        }
        if (rarity == FishRarity.EPIC) {
            return "minecraft:block.amethyst_block.chime";
        }
        if (rarity == FishRarity.RARE) {
            return "minecraft:entity.player.splash.high_speed";
        }
        return switch (env) {
            case LAVA -> "minecraft:item.bucket.fill_lava";
            case VOID -> "minecraft:entity.enderman.teleport";
            case WATER -> "minecraft:entity.fish.swim";
        };
    }

    /** Backwards-compatible 6-arg overload defaulting to COMMON scale. */
    public static void launchCatch(@NotNull ApexsionsFishing plugin,
                                   @NotNull Player player,
                                   @Nullable Location origin,
                                   @NotNull ItemStack itemStack,
                                   @NotNull FishingEnvironment environment,
                                   @Nullable Runnable extraDeliveryNotice) {
        launchCatch(plugin, player, origin, itemStack, environment, FishRarity.COMMON, extraDeliveryNotice);
    }

    public static void launchCatch(@NotNull ApexsionsFishing plugin,
                                   @NotNull Player player,
                                   @Nullable Location origin,
                                   @NotNull ItemStack itemStack,
                                   @NotNull FishingEnvironment environment,
                                   @Nullable FishRarity rarity,
                                   @Nullable Runnable extraDeliveryNotice) {
        if (!plugin.isEnabled()
                || !plugin.getConfig().getBoolean("settings.fish-leap.enabled", true)
                || origin == null
                || origin.getWorld() == null
                || player.getWorld() == null
                || !origin.getWorld().equals(player.getWorld())) {
            deliverSafely(player, itemStack, plugin);
            if (extraDeliveryNotice != null) extraDeliveryNotice.run();
            return;
        }

        FishRarity safeRarity = rarity != null ? rarity : FishRarity.COMMON;
        float scale = scaleForRarity(safeRarity);
        int flightTicks = flightTicksForRarity(safeRarity);
        double arcHeight = switch (safeRarity) {
            case SECRET -> 3.4;
            case LEGENDARY -> 3.0;
            case EPIC -> 2.4;
            case RARE -> 2.0;
            case COMMON, UNCOMMON -> 1.65;
        };

        World world = origin.getWorld();
        Location spawnLoc = origin.clone().add(0, 0.35, 0);
        Particle baseParticle = switch (environment) {
            case LAVA -> Particle.FLAME;
            case VOID -> Particle.PORTAL;
            case WATER -> Particle.SPLASH;
        };
        boolean highTier = safeRarity == FishRarity.EPIC
                || safeRarity == FishRarity.LEGENDARY
                || safeRarity == FishRarity.SECRET;
        boolean epicPlusGlow = highTier || environment != FishingEnvironment.WATER;

        // Initial splash / cue visible to both Java & Bedrock
        world.spawnParticle(baseParticle, spawnLoc, highTier ? 18 : 10, 0.3, 0.25, 0.3, 0.08);
        if (highTier) {
            world.spawnParticle(Particle.END_ROD, spawnLoc, safeRarity == FishRarity.SECRET ? 16 : 10, 0.35, 0.3, 0.35, 0.05);
        }
        String launchSound = leapSoundKey(safeRarity, environment);
        float vol = highTier ? 0.9f : 0.65f;
        float pitch = safeRarity == FishRarity.SECRET ? 1.2f : (safeRarity == FishRarity.RARE ? 1.15f : 1.0f);
        player.playSound(player.getLocation(), launchSound, vol, pitch);

        // Bedrock viewers see the crisp particle arc + sound without ItemDisplay glitches
        final ItemDisplay display;
        if (!FishingBobberService.isBedrockViewer(player)) {
            ItemDisplay spawned = null;
            try {
                Location targetStart = player.getLocation().add(0, 1.15, 0);
                float yawRad = (float) Math.atan2(targetStart.getX() - spawnLoc.getX(), targetStart.getZ() - spawnLoc.getZ());
                ItemStack visualItem = itemStack.clone();
                spawned = world.spawn(spawnLoc, ItemDisplay.class, d -> {
                    d.setVisibleByDefault(false);
                    d.setPersistent(false);
                    d.setBillboard(Display.Billboard.FIXED);
                    d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    d.setTeleportDuration(1);
                    d.setInterpolationDuration(1);
                    d.setItemStack(visualItem);
                    if (epicPlusGlow) {
                        d.setBrightness(new Display.Brightness(15, 15));
                    }
                    d.setTransformation(new Transformation(
                            new Vector3f(0f, 0f, 0f),
                            new Quaternionf().rotateY(yawRad),
                            new Vector3f(scale, scale, scale),
                            new Quaternionf()
                    ));
                });
                revealToNearbyJavaViewers(plugin, spawned, spawnLoc);
            } catch (Throwable ignored) {
                if (spawned != null) {
                    try { spawned.remove(); } catch (Throwable ignored2) {}
                }
                spawned = null;
            }
            display = spawned;
        } else {
            display = null;
        }

        ItemStack heldItem = itemStack.clone();
        ActiveLeap leap = new ActiveLeap(player.getUniqueId(), display, heldItem, extraDeliveryNotice);
        ACTIVE_LEAPS.add(leap);

        final int[] stepHolder = {0};
        final double startX = spawnLoc.getX();
        final double startY = spawnLoc.getY();
        final double startZ = spawnLoc.getZ();

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            stepHolder[0]++;
            int step = stepHolder[0];
            Player live = Bukkit.getPlayer(leap.playerUuid);
            boolean abort = live == null || !live.isOnline() || live.getWorld() == null || !world.equals(live.getWorld());
            if (!abort && live.getLocation().distanceSquared(spawnLoc) > MAX_FOLLOW_DIST_SQ) {
                abort = true;
            }

            if (abort || step >= flightTicks) {
                completeLeap(plugin, leap, live);
                return;
            }

            Location targetLoc = live.getLocation().add(0, 1.15, 0);
            double dx = targetLoc.getX() - startX;
            double dy = targetLoc.getY() - startY;
            double dz = targetLoc.getZ() - startZ;
            double t = (double) step / (double) flightTicks;
            Vector offset = sampleArcOffset(dx, dy, dz, t, arcHeight);
            Location currLoc = new Location(world, startX + offset.getX(), startY + offset.getY(), startZ + offset.getZ());

            if (display != null && display.isValid() && !display.isDead()) {
                double horizLen = Math.max(0.001, Math.hypot(dx, dz));
                double dydt = dy + 4.0 * arcHeight * (1.0 - 2.0 * t);
                float yawRad = (float) Math.atan2(dx, dz);
                float pitchRad = (float) Math.max(-0.9, Math.min(0.9, -Math.atan2(dydt, horizLen) * 0.65));
                display.setInterpolationDelay(0);
                display.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new Quaternionf().rotateY(yawRad).rotateX(pitchRad),
                        new Vector3f(scale, scale, scale),
                        new Quaternionf()
                ));
                display.teleport(currLoc);
            }

            if (step % 2 == 0) {
                world.spawnParticle(baseParticle, currLoc, highTier ? 4 : 2, 0.14, 0.14, 0.14, 0.02);
                if (highTier) {
                    world.spawnParticle(Particle.END_ROD, currLoc, 1, 0.1, 0.1, 0.1, 0.01);
                }
            }
        }, 1L, 1L);
        leap.task = task;
    }

    private static void completeLeap(@NotNull ApexsionsFishing plugin, @NotNull ActiveLeap leap, @Nullable Player livePlayer) {
        ACTIVE_LEAPS.remove(leap);
        if (leap.task != null) {
            try { leap.task.cancel(); } catch (Throwable ignored) {}
        }
        if (leap.display != null) {
            try {
                if (leap.display.isValid()) leap.display.remove();
            } catch (Throwable ignored) {}
        }
        if (leap.delivered.compareAndSet(false, true) && livePlayer != null && livePlayer.isOnline()) {
            deliverSafely(livePlayer, leap.item, plugin);
            if (leap.extraNotice != null) {
                try { leap.extraNotice.run(); } catch (Throwable ignored) {}
            }
        }
    }

    private static void revealToNearbyJavaViewers(@NotNull ApexsionsFishing plugin,
                                                  @NotNull ItemDisplay display,
                                                  @NotNull Location origin) {
        World world = origin.getWorld();
        if (world == null) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!world.equals(viewer.getWorld())) continue;
            if (viewer.getLocation().distanceSquared(origin) > JAVA_VIEWER_RANGE_SQ) continue;
            if (FishingBobberService.isBedrockViewer(viewer)) continue;
            try {
                viewer.showEntity(plugin, display);
            } catch (Throwable ignored) {}
        }
    }

    /** Synchronously flushes and removes any active leaps for a quitting player (zero lost catches). */
    public static void flushAndCancelFor(@NotNull Player player) {
        ApexsionsFishing plugin = ApexsionsFishing.getInstance();
        UUID uuid = player.getUniqueId();
        for (ActiveLeap leap : ACTIVE_LEAPS) {
            if (!leap.playerUuid.equals(uuid)) continue;
            ACTIVE_LEAPS.remove(leap);
            if (leap.task != null) {
                try { leap.task.cancel(); } catch (Throwable ignored) {}
            }
            if (leap.display != null) {
                try {
                    if (leap.display.isValid()) leap.display.remove();
                } catch (Throwable ignored) {}
            }
            if (leap.delivered.compareAndSet(false, true) && plugin != null) {
                deliverSafely(player, leap.item, plugin);
            }
        }
    }

    /** Synchronous shutdown cleanup (never schedules tasks during onDisable()). */
    public static void shutdownSync() {
        ApexsionsFishing plugin = ApexsionsFishing.getInstance();
        for (ActiveLeap leap : ACTIVE_LEAPS) {
            ACTIVE_LEAPS.remove(leap);
            if (leap.task != null) {
                try { leap.task.cancel(); } catch (Throwable ignored) {}
            }
            if (leap.display != null) {
                try {
                    if (leap.display.isValid()) leap.display.remove();
                } catch (Throwable ignored) {}
            }
            if (leap.delivered.compareAndSet(false, true) && plugin != null) {
                Player online = Bukkit.getPlayer(leap.playerUuid);
                if (online != null && online.isOnline()) {
                    deliverSafely(online, leap.item, plugin);
                }
            }
        }
        ACTIVE_LEAPS.clear();
    }

    public static void deliverSafely(@NotNull Player player, @NotNull ItemStack item, @NotNull ApexsionsFishing plugin) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        if (!overflow.isEmpty() && player.getLocation().getWorld() != null) {
            for (ItemStack leftover : overflow.values()) {
                player.getLocation().getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            player.sendMessage(plugin.prefixedMessage("<yellow>Tas penuh!</yellow> <gray>Ikan dijatuhkan di dekat kakimu.</gray>"));
        }
    }
}
