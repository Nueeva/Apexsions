package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPassengers;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PacketEvents client-side bridge for:
 * 1. Bedrock Zero-Paper Protection: strips Java-only PAPER cosmetics (CMD 7000..7299) from
 *    outbound ENTITY_EQUIPMENT packets sent to Bedrock viewers (protects HMCCosmetics too!).
 * 2. Opsi 3 fallback virtual passenger mounts (0ms lag without calling player.addPassenger).
 */
final class PacketEventsPassengerBridge {

    private static final double BROADCAST_RANGE_SQ = 96.0 * 96.0;
    public static final int COSMETIC_PAPER_CMD_MIN = 7000;
    public static final int COSMETIC_PAPER_CMD_MAX = 7299;

    private final Map<Integer, int[]> virtualPassengersByVehicle = new ConcurrentHashMap<>();
    private final Set<UUID> javaViewerUuids = ConcurrentHashMap.newKeySet();
    private final Set<UUID> bedrockViewerUuids = ConcurrentHashMap.newKeySet();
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
                    User user = event.getUser();
                    if (user == null || user.getUUID() == null) {
                        return;
                    }
                    UUID viewerUuid = user.getUUID();

                    if (event.getPacketType() == PacketType.Play.Server.SET_PASSENGERS) {
                        if (!javaViewerUuids.contains(viewerUuid)) {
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
                        return;
                    }

                    if (event.getPacketType() == PacketType.Play.Server.ENTITY_EQUIPMENT) {
                        if (!bedrockViewerUuids.contains(viewerUuid)) {
                            return;
                        }
                        WrapperPlayServerEntityEquipment wrapper = new WrapperPlayServerEntityEquipment(event);
                        List<Equipment> list = wrapper.getEquipment();
                        if (list == null || list.isEmpty()) {
                            return;
                        }
                        boolean changed = false;
                        List<Equipment> sanitized = new ArrayList<>(list.size());
                        for (Equipment eq : list) {
                            ItemStack peItem = eq.getItem();
                            if (isJavaOnlyCosmeticPaperPacket(peItem)) {
                                sanitized.add(new Equipment(eq.getSlot(), ItemStack.EMPTY));
                                changed = true;
                            } else {
                                sanitized.add(eq);
                            }
                        }
                        if (changed) {
                            wrapper.setEquipment(sanitized);
                            event.markForReEncode(true);
                        }
                        return;
                    }

                    if (event.getPacketType() == PacketType.Play.Server.ENTITY_METADATA) {
                        if (!bedrockViewerUuids.contains(viewerUuid)) {
                            return;
                        }
                        WrapperPlayServerEntityMetadata wrapper = new WrapperPlayServerEntityMetadata(event);
                        List<EntityData<?>> metadata = wrapper.getEntityMetadata();
                        if (metadata == null || metadata.isEmpty()) {
                            return;
                        }
                        boolean changed = false;
                        for (int i = 0; i < metadata.size(); i++) {
                            EntityData<?> entry = metadata.get(i);
                            if (entry != null && entry.getValue() instanceof ItemStack peItem
                                    && isJavaOnlyCosmeticPaperPacket(peItem)) {
                                @SuppressWarnings("unchecked")
                                EntityData<ItemStack> itemEntry = (EntityData<ItemStack>) entry;
                                itemEntry.setValue(ItemStack.EMPTY);
                                changed = true;
                            }
                        }
                        if (changed) {
                            wrapper.setEntityMetadata(metadata);
                            event.markForReEncode(true);
                        }
                    }
                }
            };
            this.listenerHandle = PacketEvents.getAPI().getEventManager().registerListener(listener);
            this.active = true;
            refreshJavaViewerCache();
            plugin.getLogger().info("[Cosmetics] PacketEvents bridge active (Bedrock zero-paper filter + Opsi 3 virtual passengers).");
        } catch (Throwable t) {
            this.active = false;
            plugin.getLogger().warning("[Cosmetics] PacketEvents bridge unavailable (" + t.getMessage() + ").");
        }
    }

    /** Pure testable guard identifying Java-only 3D cosmetic PAPER items (CMD 7000..7299). */
    public static boolean isJavaOnlyCosmeticPaper(Material mat, int cmd) {
        return mat == Material.PAPER && cmd >= COSMETIC_PAPER_CMD_MIN && cmd <= COSMETIC_PAPER_CMD_MAX;
    }

    private static boolean isJavaOnlyCosmeticPaperPacket(ItemStack peItem) {
        if (peItem == null || peItem.isEmpty() || peItem.getType() != ItemTypes.PAPER) {
            return false;
        }
        try {
            org.bukkit.inventory.ItemStack bukkit = SpigotConversionUtil.toBukkitItemStack(peItem);
            if (bukkit == null || !bukkit.hasItemMeta()) {
                return false;
            }
            ItemMeta meta = bukkit.getItemMeta();
            if (meta == null) {
                return false;
            }
            try {
                List<Float> floats = meta.getCustomModelDataComponent().getFloats();
                if (floats != null && !floats.isEmpty()) {
                    if (isJavaOnlyCosmeticPaper(Material.PAPER, Math.round(floats.get(0)))) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {}
            if (meta.hasCustomModelData() && isJavaOnlyCosmeticPaper(Material.PAPER, meta.getCustomModelData())) {
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    boolean isActive() {
        return active;
    }

    void refreshJavaViewerCache() {
        javaViewerUuids.clear();
        bedrockViewerUuids.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            trackJavaViewer(p);
        }
    }

    void trackJavaViewer(Player player) {
        if (player == null) return;
        UUID uuid = player.getUniqueId();
        if (!ResourcePackTracker.isBedrockPlayer(uuid)) {
            javaViewerUuids.add(uuid);
            bedrockViewerUuids.remove(uuid);
        } else {
            javaViewerUuids.remove(uuid);
            bedrockViewerUuids.add(uuid);
        }
    }

    void untrackViewer(UUID uuid) {
        if (uuid != null) {
            javaViewerUuids.remove(uuid);
            bedrockViewerUuids.remove(uuid);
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
        bedrockViewerUuids.clear();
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
                ItemStack peItem = SpigotConversionUtil.fromBukkitItemStack(bukkitItem);
                user.sendPacketSilently(new WrapperPlayServerSetSlot(0, 0, containerSlot, peItem));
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
