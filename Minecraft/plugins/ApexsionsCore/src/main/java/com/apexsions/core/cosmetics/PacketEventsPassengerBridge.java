package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPassengers;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PacketEvents client-side virtual passenger bridge for 0ms lag-free 3D cosmetics.
 *
 * Mounts Java-only cosmetic ItemDisplays onto the player's entity strictly at the protocol layer
 * (Clientbound SET_PASSENGERS) WITHOUT ever calling {@code player.addPassenger(...)}, so Paper
 * teleports (/lobby, /home, /warp, /rtp, /mvtp, portals) remain 100% unblocked and Bedrock viewers
 * never receive cosmetic passenger packets.
 */
final class PacketEventsPassengerBridge {

    private static final double BROADCAST_RANGE_SQ = 96.0 * 96.0;

    private final Map<Integer, int[]> virtualPassengersByVehicle = new ConcurrentHashMap<>();
    private final Set<UUID> javaViewerUuids = ConcurrentHashMap.newKeySet();
    private PacketListenerCommon listenerHandle;
    private volatile boolean active;

    PacketEventsPassengerBridge(ApexsionsCorePlugin plugin) {
        try {
            if (!PacketEvents.getAPI().isInitialized()) {
                this.active = false;
                return;
            }
            PacketListenerAbstract listener = new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
                @Override
                public void onPacketSend(PacketSendEvent event) {
                    if (event.getPacketType() != PacketType.Play.Server.SET_PASSENGERS) {
                        return;
                    }
                    User user = event.getUser();
                    if (user == null || user.getUUID() == null || !javaViewerUuids.contains(user.getUUID())) {
                        return;
                    }
                    WrapperPlayServerSetPassengers wrapper = new WrapperPlayServerSetPassengers(event);
                    int[] virtualIds = virtualPassengersByVehicle.get(wrapper.getEntityId());
                    if (virtualIds == null || virtualIds.length == 0) {
                        return;
                    }
                    int[] merged = CosmeticDisplayManager.mergePassengerIds(wrapper.getPassengers(), virtualIds);
                    wrapper.setPassengers(merged);
                    event.markForReEncode(true);
                }
            };
            this.listenerHandle = PacketEvents.getAPI().getEventManager().registerListener(listener);
            this.active = true;
            refreshJavaViewerCache();
            plugin.getLogger().info("[Cosmetics] PacketEvents 0ms virtual passenger bridge active.");
        } catch (Throwable t) {
            this.active = false;
            plugin.getLogger().warning("[Cosmetics] PacketEvents bridge unavailable (" + t.getMessage() + "), using teleport fallback.");
        }
    }

    boolean isActive() {
        return active;
    }

    void refreshJavaViewerCache() {
        javaViewerUuids.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!ResourcePackTracker.isBedrockPlayer(p.getUniqueId())) {
                javaViewerUuids.add(p.getUniqueId());
            }
        }
    }

    void trackJavaViewer(Player player) {
        if (player == null) return;
        if (!ResourcePackTracker.isBedrockPlayer(player.getUniqueId())) {
            javaViewerUuids.add(player.getUniqueId());
        } else {
            javaViewerUuids.remove(player.getUniqueId());
        }
    }

    void untrackViewer(UUID uuid) {
        if (uuid != null) {
            javaViewerUuids.remove(uuid);
        }
    }

    void setMountedCosmetics(Player owner, int[] virtualIds) {
        if (!active || owner == null || !owner.isOnline()) return;
        int vehicleId = owner.getEntityId();
        if (virtualIds == null || virtualIds.length == 0) {
            clearMountedCosmetics(owner);
            return;
        }
        virtualPassengersByVehicle.put(vehicleId, virtualIds);
        int[] merged = CosmeticDisplayManager.mergePassengerIds(extractRealPassengerIds(owner), virtualIds);
        broadcastPassengers(owner, vehicleId, merged);
    }

    void sendCurrentMountToViewer(Player owner, Player javaViewer) {
        if (!active || owner == null || javaViewer == null || !javaViewer.isOnline()) return;
        if (ResourcePackTracker.isBedrockPlayer(javaViewer.getUniqueId())) return;
        int vehicleId = owner.getEntityId();
        int[] virtualIds = virtualPassengersByVehicle.get(vehicleId);
        if (virtualIds == null || virtualIds.length == 0) return;
        if (!owner.getWorld().equals(javaViewer.getWorld())) return;
        if (owner.getLocation().distanceSquared(javaViewer.getLocation()) > BROADCAST_RANGE_SQ) return;

        int[] merged = CosmeticDisplayManager.mergePassengerIds(extractRealPassengerIds(owner), virtualIds);
        sendSilent(javaViewer, vehicleId, merged);
    }

    void clearMountedCosmetics(Player owner) {
        if (!active || owner == null) return;
        int vehicleId = owner.getEntityId();
        int[] removed = virtualPassengersByVehicle.remove(vehicleId);
        if (removed != null && owner.isOnline()) {
            broadcastPassengers(owner, vehicleId, extractRealPassengerIds(owner));
        }
    }

    void clearVehicleId(int entityId) {
        virtualPassengersByVehicle.remove(entityId);
    }

    void stop() {
        active = false;
        virtualPassengersByVehicle.clear();
        javaViewerUuids.clear();
        if (listenerHandle != null) {
            try {
                PacketEvents.getAPI().getEventManager().unregisterListener(listenerHandle);
            } catch (Throwable ignored) {}
            listenerHandle = null;
        }
    }

    private void broadcastPassengers(Player owner, int vehicleId, int[] passengerIds) {
        for (Player viewer : owner.getWorld().getPlayers()) {
            if (!viewer.isOnline() || ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId())) {
                continue;
            }
            if (!viewer.getUniqueId().equals(owner.getUniqueId())
                    && viewer.getLocation().distanceSquared(owner.getLocation()) > BROADCAST_RANGE_SQ) {
                continue;
            }
            sendSilent(viewer, vehicleId, passengerIds);
        }
    }

    private void sendSilent(Player viewer, int vehicleId, int[] passengerIds) {
        try {
            User user = PacketEvents.getAPI().getPlayerManager().getUser(viewer);
            if (user != null) {
                user.sendPacketSilently(new WrapperPlayServerSetPassengers(vehicleId, passengerIds));
            }
        } catch (Throwable ignored) {}
    }

    void sendSelfVirtualArmorSlot(Player owner, int containerSlot, org.bukkit.inventory.ItemStack bukkitItem) {
        if (!active || owner == null || !owner.isOnline() || bukkitItem == null) return;
        try {
            User user = PacketEvents.getAPI().getPlayerManager().getUser(owner);
            if (user != null) {
                com.github.retrooper.packetevents.protocol.item.ItemStack peItem =
                        io.github.retrooper.packetevents.util.SpigotConversionUtil.fromBukkitItemStack(bukkitItem);
                user.sendPacketSilently(new com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot(
                        0, 0, containerSlot, peItem
                ));
            }
        } catch (Throwable ignored) {}
    }

    private static int[] extractRealPassengerIds(Player owner) {
        List<Entity> real = owner.getPassengers();
        if (real.isEmpty()) {
            return new int[0];
        }
        int[] ids = new int[real.size()];
        for (int i = 0; i < real.size(); i++) {
            ids[i] = real.get(i).getEntityId();
        }
        return ids;
    }
}
