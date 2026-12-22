package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingEnvironment;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * LiteFish-inspired leaping catch animation with strict pickup ownership
 * protection and guaranteed inventory delivery fallback (zero burned or lost fish).
 */
public final class FishLeapAnimator {

    private static final int PICKUP_DELAY_TICKS = 10;
    private static final int GUARANTEED_DELIVER_TICKS = 22;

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

    public static void launchCatch(@NotNull ApexsionsFishing plugin,
                                   @NotNull Player player,
                                   @Nullable Location origin,
                                   @NotNull ItemStack itemStack,
                                   @NotNull FishingEnvironment environment,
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

        Location spawnLoc = origin.clone().add(0, 0.35, 0);
        Location targetLoc = player.getLocation().add(0, 1.0, 0);
        Vector vel = computeLeapVelocity(
                targetLoc.getX() - spawnLoc.getX(),
                targetLoc.getY() - spawnLoc.getY(),
                targetLoc.getZ() - spawnLoc.getZ()
        );

        Particle particle = switch (environment) {
            case LAVA -> Particle.FLAME;
            case VOID -> Particle.PORTAL;
            case WATER -> Particle.SPLASH;
        };
        spawnLoc.getWorld().spawnParticle(particle, spawnLoc, 10, 0.25, 0.2, 0.25, 0.06);

        Item entity;
        try {
            entity = spawnLoc.getWorld().dropItem(spawnLoc, itemStack.clone());
            entity.setOwner(player.getUniqueId());
            entity.setPickupDelay(PICKUP_DELAY_TICKS);
            entity.setInvulnerable(true);
            entity.setVelocity(vel);
        } catch (Throwable ignored) {
            deliverSafely(player, itemStack, plugin);
            if (extraDeliveryNotice != null) extraDeliveryNotice.run();
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (entity.isValid() && !entity.isDead()) {
                ItemStack remaining = entity.getItemStack();
                entity.remove();
                if (player.isOnline()) {
                    deliverSafely(player, remaining, plugin);
                }
            }
            if (extraDeliveryNotice != null && player.isOnline()) {
                extraDeliveryNotice.run();
            }
        }, GUARANTEED_DELIVER_TICKS);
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
