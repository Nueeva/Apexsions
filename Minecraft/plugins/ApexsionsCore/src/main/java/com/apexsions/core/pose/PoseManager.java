package com.apexsions.core.pose;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing player poses, emotes, and chair sitting on stairs/slabs.
 *
 * Uses zero-hitbox Marker ArmorStands (Minecraft 1.20.5 - 26.3+ passenger attachment = 0.0)
 * so players sit flush on surfaces without underground clipping or suffocation.
 */
public class PoseManager {

    private static final String PREFIX = "<#f5c542>Pose</#f5c542> <dark_gray>·</dark_gray> ";
    public static final double GROUND_SEAT_BASE_OFFSET = 0.02;
    public static final double CHAIR_SEAT_SURFACE_OFFSET = 0.52;

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm;

    private final Map<UUID, ArmorStand> activeSeats = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerPoseType> activePoses = new ConcurrentHashMap<>();
    private final Map<UUID, Location> returnLocations = new ConcurrentHashMap<>();
    private final Map<Location, UUID> occupiedChairs = new ConcurrentHashMap<>();

    public PoseManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        this.mm = MiniMessage.miniMessage();
    }

    /**
     * Exact Marker ArmorStand Y coordinate for ground /sit (Minecraft 1.21.4 - 26.3+).
     */
    public static double computeGroundSeatY(double floorY, double configOffset) {
        return floorY + GROUND_SEAT_BASE_OFFSET + configOffset;
    }

    /**
     * Exact Marker ArmorStand Y coordinate for bottom Stairs/Slab chairs (surface at blockY + 0.50).
     */
    public static double computeChairSeatY(double blockY, double configOffset) {
        return blockY + CHAIR_SEAT_SURFACE_OFFSET + configOffset;
    }

    /**
     * Sits a player on the ground at their current location or on a chair.
     */
    public boolean sit(@NotNull Player player, @Nullable Location targetLoc, boolean isChair) {
        if (!canUsePose(player, true)) {
            return false;
        }
        if (!isChair && !hasSolidGroundBelow(player)) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Kamu harus berdiri di permukaan padat untuk duduk.</red>"));
            return false;
        }

        Location preSitLoc = player.getLocation().clone();
        Location loc = targetLoc != null ? targetLoc.clone() : preSitLoc.clone();
        if (!isChair) {
            double groundOffset = plugin.getConfig().getDouble("pose.ground.y-offset", 0.0);
            loc.setY(computeGroundSeatY(loc.getY(), groundOffset));
        }

        if (loc.getWorld() == null) {
            return false;
        }

        // Cleanly exit any prior pose/seat before mounting the new seat
        standUp(player, false);

        final float seatYaw = loc.getYaw();
        ArmorStand seat = loc.getWorld().spawn(loc, ArmorStand.class, as -> {
            as.setVisible(false);
            as.setMarker(true);
            as.setSmall(false);
            as.setBasePlate(false);
            as.setArms(false);
            as.setGravity(false);
            as.setSilent(true);
            as.setInvulnerable(true);
            as.setPersistent(false);
            as.setRotation(seatYaw, 0.0f);
            as.addScoreboardTag("apexsions:seat");
        });

        UUID uuid = player.getUniqueId();
        activeSeats.put(uuid, seat);
        activePoses.put(uuid, PlayerPoseType.SITTING);

        Location safeReturn = isChair && targetLoc != null
                ? new Location(loc.getWorld(), targetLoc.getBlockX() + 0.5, targetLoc.getBlockY() + 0.55, targetLoc.getBlockZ() + 0.5, seatYaw, preSitLoc.getPitch())
                : preSitLoc;
        returnLocations.put(uuid, safeReturn);

        boolean mounted = seat.addPassenger(player);
        if (!mounted) {
            activeSeats.remove(uuid, seat);
            activePoses.remove(uuid);
            returnLocations.remove(uuid);
            if (seat.isValid()) {
                seat.remove();
            }
            return false;
        }

        if (isChair && targetLoc != null) {
            occupiedChairs.put(targetLoc.getBlock().getLocation(), uuid);
        }

        sendActionBar(player, "<gray>Anda sedang duduk. Tekan <gold><bold>SHIFT</bold></gold> untuk berdiri.</gray>");
        return true;
    }

    /**
     * Sits a player on a clicked chair block (Bottom Stairs or Bottom Slab).
     */
    public boolean sitOnChair(@NotNull Player player, @NotNull Block block) {
        if (!isChairsEnabled()) {
            return false;
        }

        if (!canUsePose(player, true)) {
            return false;
        }

        Location blockLoc = block.getLocation();
        UUID existingId = occupiedChairs.get(blockLoc);
        if (existingId != null) {
            if (existingId.equals(player.getUniqueId()) && isSitting(player)) {
                return true; // Already sitting on this chair
            }
            Player occupant = plugin.getServer().getPlayer(existingId);
            if (occupant != null && occupant.isOnline() && isSitting(occupant)) {
                player.sendMessage(mm.deserialize(
                        PREFIX + "<red>Kursi ini sedang diduduki oleh <yellow><player></yellow>.</red>",
                        Placeholder.unparsed("player", occupant.getName())
                ));
                return false;
            } else {
                occupiedChairs.remove(blockLoc);
            }
        }

        // Validate overhead block clearance (must be non-solid so player never suffocates)
        Block above = block.getRelative(BlockFace.UP);
        if (!above.isPassable()) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Tidak bisa duduk di sini karena ruang atas terhalang.</red>"));
            return false;
        }

        double chairOffset = plugin.getConfig().getDouble("pose.chairs.y-offset", 0.0);
        Location seatLoc = new Location(
                block.getWorld(),
                blockLoc.getBlockX() + 0.5,
                computeChairSeatY(blockLoc.getBlockY(), chairOffset),
                blockLoc.getBlockZ() + 0.5
        );

        if (block.getBlockData() instanceof Stairs stairs) {
            if (stairs.getHalf() != Bisected.Half.BOTTOM) {
                return false; // Upside-down stairs cannot be sat on
            }
            BlockFace facing = stairs.getFacing().getOppositeFace();
            seatLoc.setYaw(faceToYaw(facing));
        } else if (block.getBlockData() instanceof Slab slab) {
            if (slab.getType() != Slab.Type.BOTTOM) {
                return false; // Only bottom half slabs
            }
            seatLoc.setYaw(player.getLocation().getYaw());
        } else {
            return false;
        }

        return sit(player, seatLoc, true);
    }

    /**
     * Puts a player into a laying / sleeping pose.
     */
    public boolean lay(@NotNull Player player) {
        if (!canUsePose(player, true)) {
            return false;
        }

        standUp(player, false);

        player.setPose(Pose.SLEEPING, true);
        activePoses.put(player.getUniqueId(), PlayerPoseType.LAYING);
        sendActionBar(player, "<gray>Anda sedang tiduran. Tekan <gold><bold>SHIFT</bold></gold> untuk bangun.</gray>");
        return true;
    }

    /**
     * Puts a player into a crawling pose (1-block height hitbox).
     */
    public boolean crawl(@NotNull Player player) {
        if (!canUsePose(player, false)) {
            return false;
        }

        if (activePoses.get(player.getUniqueId()) == PlayerPoseType.CRAWLING) {
            standUp(player, true);
            return true;
        }

        standUp(player, false);

        player.setPose(Pose.SWIMMING, true);
        activePoses.put(player.getUniqueId(), PlayerPoseType.CRAWLING);
        sendActionBar(player, "<gray>Anda sedang merangkak. Tekan <gold><bold>SHIFT</bold></gold> untuk berdiri.</gray>");
        return true;
    }

    /**
     * Puts a player into a belly-flop pose.
     */
    public boolean bellyflop(@NotNull Player player) {
        if (!canUsePose(player, true)) {
            return false;
        }

        standUp(player, false);

        player.setPose(Pose.FALL_FLYING, true);
        activePoses.put(player.getUniqueId(), PlayerPoseType.BELLYFLOP);
        sendActionBar(player, "<gray>Anda sedang tengkurap. Tekan <gold><bold>SHIFT</bold></gold> untuk berdiri.</gray>");
        return true;
    }

    /**
     * Puts a player into a spinning riptide pose.
     */
    public boolean spin(@NotNull Player player) {
        if (!canUsePose(player, true)) {
            return false;
        }

        standUp(player, false);

        player.setPose(Pose.SPIN_ATTACK, true);
        activePoses.put(player.getUniqueId(), PlayerPoseType.SPINNING);
        sendActionBar(player, "<gray>Anda sedang berputar! Tekan <gold><bold>SHIFT</bold></gold> untuk berhenti.</gray>");
        return true;
    }

    /**
     * Stands up from any current pose or chair, cleaning up entities safely.
     * Removes seat tracking BEFORE calling removePassenger() so EntityDismountEvent never double-fires.
     */
    public void standUp(@NotNull Player player, boolean safeElevate) {
        UUID uuid = player.getUniqueId();
        PlayerPoseType current = activePoses.remove(uuid);
        Location returnLoc = returnLocations.remove(uuid);
        ArmorStand seat = activeSeats.remove(uuid);
        occupiedChairs.values().removeIf(id -> id.equals(uuid));

        if (seat != null) {
            if (seat.isValid()) {
                seat.removePassenger(player);
                seat.remove();
            }
            if (safeElevate && player.isOnline() && returnLoc != null && returnLoc.getWorld() != null) {
                Location target = returnLoc.clone();
                target.setYaw(player.getLocation().getYaw());
                target.setPitch(player.getLocation().getPitch());
                // Defer 1 tick after dismount completes so Paper never cancels the teleport
                if (plugin.isEnabled()) {
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!player.isOnline() || player.isDead() || player.isInsideVehicle()) {
                            return;
                        }
                        if (player.getWorld().equals(target.getWorld())
                                && player.getLocation().distanceSquared(target) <= 16.0) {
                            player.teleport(target);
                        }
                    });
                }
            }
        }

        if (player.isOnline() && (seat != null || (current != null && current != PlayerPoseType.NONE))) {
            if (player.isSleeping()) {
                player.wakeup(false);
            }
            player.setPose(Pose.STANDING, false);
            if (current != null && current != PlayerPoseType.NONE) {
                sendActionBar(player, "<gray>Anda kembali berdiri.</gray>");
            }
        }
    }

    /**
     * Stands up whichever player is currently sitting on the given broken chair block.
     */
    public void standUpChairOccupant(@NotNull Location blockLoc) {
        UUID occupantId = occupiedChairs.remove(blockLoc);
        if (occupantId == null) {
            return;
        }
        Player occupant = plugin.getServer().getPlayer(occupantId);
        if (occupant != null && occupant.isOnline()) {
            standUp(occupant, true);
        } else {
            ArmorStand seat = activeSeats.remove(occupantId);
            activePoses.remove(occupantId);
            returnLocations.remove(occupantId);
            if (seat != null && seat.isValid()) {
                seat.remove();
            }
        }
    }

    /**
     * Checks if a player can currently perform a pose/sit action.
     */
    public boolean canUsePose(@NotNull Player player, boolean checkGround) {
        if (plugin.getCombatTagService() != null && plugin.getCombatTagService().isCombatTagged(player.getUniqueId())) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Anda tidak dapat mengubah pose saat dalam pertempuran (Combat Tagged).</red>"));
            return false;
        }

        if (player.isInsideVehicle() && !activeSeats.containsKey(player.getUniqueId())) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Anda sedang berada di dalam kendaraan lain.</red>"));
            return false;
        }

        if (player.isDead()) {
            return false;
        }

        if (checkGround && player.getLocation().getBlock().getType() == Material.WATER) {
            player.sendMessage(mm.deserialize(PREFIX + "<red>Tidak dapat melakukan pose ini di dalam air.</red>"));
            return false;
        }

        return true;
    }

    private boolean hasSolidGroundBelow(@NotNull Player player) {
        if (player.isOnGround()) {
            return true;
        }
        Location below = player.getLocation().clone().subtract(0.0, 0.35, 0.0);
        return below.getWorld() != null && !below.getBlock().isPassable();
    }

    public boolean isSitting(@NotNull Player player) {
        if (activePoses.get(player.getUniqueId()) != PlayerPoseType.SITTING) {
            return false;
        }
        ArmorStand seat = activeSeats.get(player.getUniqueId());
        return seat != null && seat.isValid();
    }

    public boolean hasActivePose(@NotNull Player player) {
        PlayerPoseType type = activePoses.get(player.getUniqueId());
        return type != null && type != PlayerPoseType.NONE;
    }

    @NotNull
    public PlayerPoseType getActivePose(@NotNull Player player) {
        return activePoses.getOrDefault(player.getUniqueId(), PlayerPoseType.NONE);
    }

    public boolean isSeatEntity(@NotNull Entity entity) {
        return entity instanceof ArmorStand && entity.getScoreboardTags().contains("apexsions:seat");
    }

    /**
     * Exact identity check used by EntityDismountEvent so programmatic standUp() never double-fires.
     */
    public boolean isActiveSeat(@NotNull UUID playerUuid, @Nullable Entity entity) {
        if (entity == null) return false;
        ArmorStand seat = activeSeats.get(playerUuid);
        return seat != null && seat == entity;
    }

    /**
     * Cleanly removes all active seats and resets all poses synchronously on server stop/reload.
     */
    public void cleanupAll() {
        for (Map.Entry<UUID, ArmorStand> entry : activeSeats.entrySet()) {
            ArmorStand seat = entry.getValue();
            if (seat != null && seat.isValid()) {
                seat.eject();
                seat.remove();
            }
            Player p = plugin.getServer().getPlayer(entry.getKey());
            if (p != null && p.isOnline()) {
                p.setPose(Pose.STANDING, false);
            }
        }
        activeSeats.clear();
        occupiedChairs.clear();
        returnLocations.clear();

        for (UUID uuid : activePoses.keySet()) {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p != null && p.isOnline()) {
                if (p.isSleeping()) {
                    p.wakeup(false);
                }
                p.setPose(Pose.STANDING, false);
            }
        }
        activePoses.clear();
    }

    private void sendActionBar(Player player, String message) {
        if (plugin.getConfig().getBoolean("pose.actionbar-notification", true)) {
            net.kyori.adventure.text.Component comp = mm.deserialize(message);
            if (plugin.getActionBarArbiter() != null) {
                plugin.getActionBarArbiter().send(player, com.apexsions.core.ui.ActionBarArbiter.Priority.FEEDBACK, comp, 30);
            } else {
                player.sendActionBar(comp);
            }
        }
    }

    public boolean isChairsEnabled() {
        return plugin.getConfig().getBoolean("pose.chairs.enabled", true);
    }

    public double getChairDistanceLimit() {
        return plugin.getConfig().getDouble("pose.chairs.distance-limit", 3.5);
    }

    private float faceToYaw(BlockFace face) {
        return switch (face) {
            case NORTH -> 180f;
            case EAST -> 270f;
            case SOUTH -> 0f;
            case WEST -> 90f;
            default -> 0f;
        };
    }
}
