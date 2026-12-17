package com.apexsions.core.phase;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Enforces {@link PhaseGateManager} seals on Nether &amp; End portals, portal ignition,
 * and cross-dimension non-portal teleports.
 */
public class PhaseGateListener implements Listener {

    private final PhaseGateManager manager;

    public PhaseGateListener(@NotNull PhaseGateManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerPortal(PlayerPortalEvent event) {
        if (!manager.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        World.Environment targetEnv = resolvePortalTargetEnvironment(event);
        if (!manager.isDimensionLocked(targetEnv)) {
            return;
        }
        if (manager.canBypassPortal(player)) {
            return;
        }

        event.setCancelled(true);
        boolean sent = manager.sendBlockedFeedback(player, targetEnv, false);
        if (sent) {
            nudgeAwayFromPortal(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortalCreate(PortalCreateEvent event) {
        if (!manager.isEnabled() || !manager.isNetherLocked() || !manager.isBlockNetherPortalIgnition()) {
            return;
        }
        if (event.getReason() != PortalCreateEvent.CreateReason.FIRE) {
            return;
        }
        if (event.getEntity() instanceof Player player) {
            if (manager.canBypassPortal(player)) {
                return;
            }
            event.setCancelled(true);
            manager.sendBlockedFeedback(player, World.Environment.NETHER, true);
        } else {
            // Block dispenser / non-player ignition attempts while Nether is sealed
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrossDimensionTeleport(PlayerTeleportEvent event) {
        if (!manager.isEnabled() || !manager.isBlockNonPortalTeleport()) {
            return;
        }
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                || cause == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            return;
        }

        Location to = event.getTo();
        Location from = event.getFrom();
        if (to == null || to.getWorld() == null) {
            return;
        }
        if (from != null && from.getWorld() != null && from.getWorld().equals(to.getWorld())) {
            return;
        }

        World.Environment targetEnv = to.getWorld().getEnvironment();
        if (!manager.isDimensionLocked(targetEnv)) {
            return;
        }

        Player player = event.getPlayer();
        if (manager.canBypassNonPortalTeleport(player)) {
            return;
        }

        event.setCancelled(true);
        manager.sendBlockedFeedback(player, targetEnv, false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        manager.clearCooldown(event.getPlayer().getUniqueId());
    }

    private World.Environment resolvePortalTargetEnvironment(PlayerPortalEvent event) {
        Location to = event.getTo();
        if (to != null && to.getWorld() != null) {
            World.Environment env = to.getWorld().getEnvironment();
            if (env == World.Environment.NETHER || env == World.Environment.THE_END) {
                return env;
            }
        }
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            return World.Environment.NETHER;
        }
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            return World.Environment.THE_END;
        }
        return null;
    }

    private void nudgeAwayFromPortal(Player player) {
        Location loc = player.getLocation();
        if (loc == null) {
            return;
        }
        Vector dir = loc.getDirection();
        if (dir == null) {
            return;
        }
        Vector push = new Vector(-dir.getX(), 0.0, -dir.getZ());
        if (push.lengthSquared() < 1e-4) {
            push = new Vector(0.35, 0.0, 0.0);
        } else {
            push.normalize().multiply(0.40);
        }
        push.setY(0.18);
        player.setVelocity(push);
    }
}
