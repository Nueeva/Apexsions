package com.apexsions.core.kiosk;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.kiosk.KioskGeometry.BoardTransform;
import com.apexsions.core.kiosk.KioskGeometry.Facing;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMapData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Isolated PacketEvents 2.15.0 transport for per-player virtual GlowItemFrames and MapData tiles.
 * Handles the MC 1.21.6+ / Paper 26.3 HangingEntity DATA_DIRECTION metadata shift safely.
 */
final class PacketEventsKioskTransport {

    private static final int ENTITY_ID_BASE = 1_950_000_000;
    private static final int MAP_ID_BASE = 1_900_000_000;
    private static final int MAX_ID_SPAN = 10_000_000;

    private final AtomicInteger nextEntityId = new AtomicInteger(ENTITY_ID_BASE);
    private final AtomicInteger nextMapId = new AtomicInteger(MAP_ID_BASE);
    private final Set<Integer> activeVirtualEntityIds = ConcurrentHashMap.newKeySet();

    private final int modernDirIdx;
    private final int modernItemIdx;
    private final int modernRotIdx;
    private PacketListenerCommon listenerHandle;
    private volatile boolean active;

    PacketEventsKioskTransport(@NotNull ApexsionsCorePlugin plugin, @NotNull BiConsumer<UUID, Integer> onVirtualFrameClick) {
        int[] indices = resolveModernMetadataIndices();
        this.modernDirIdx = indices[0];
        this.modernItemIdx = indices[1];
        this.modernRotIdx = indices[2];

        try {
            if (!PacketEvents.getAPI().isInitialized()) {
                this.active = false;
                plugin.getLogger().warning("[Kiosk] PacketEvents not initialized; kiosk will use classic menu fallback.");
                return;
            }
            PacketListenerAbstract listener = new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
                @Override
                public void onPacketReceive(PacketReceiveEvent event) {
                    if (event.getPacketType() != PacketType.Play.Client.INTERACT_ENTITY) {
                        return;
                    }
                    User user = event.getUser();
                    if (user == null || user.getUUID() == null) {
                        return;
                    }
                    WrapperPlayClientInteractEntity wrapper = new WrapperPlayClientInteractEntity(event);
                    int targetId = wrapper.getEntityId();
                    if (!activeVirtualEntityIds.contains(targetId)) {
                        return;
                    }
                    event.setCancelled(true);
                    onVirtualFrameClick.accept(user.getUUID(), targetId);
                }
            };
            this.listenerHandle = PacketEvents.getAPI().getEventManager().registerListener(listener);
            this.active = true;
            plugin.getLogger().info("[Kiosk] PacketEvents transport active (1.21.6+ meta indices dir="
                    + modernDirIdx + ", item=" + modernItemIdx + ", rot=" + modernRotIdx + ").");
        } catch (Throwable t) {
            this.active = false;
            plugin.getLogger().warning("[Kiosk] PacketEvents transport unavailable (" + t.getMessage() + ").");
        }
    }

    private static int[] resolveModernMetadataIndices() {
        int dirIdx = 8;
        int itemIdx = 9;
        int rotIdx = 10;
        try {
            Class<?> hanging = Class.forName("net.minecraft.world.entity.decoration.HangingEntity");
            Integer d = readAccessorId(hanging, "DATA_DIRECTION");
            if (d != null) dirIdx = d;
            Class<?> frame = Class.forName("net.minecraft.world.entity.decoration.ItemFrame");
            Integer it = readAccessorId(frame, "DATA_ITEM");
            if (it != null) itemIdx = it;
            Integer rt = readAccessorId(frame, "DATA_ROTATION");
            if (rt != null) rotIdx = rt;
        } catch (Throwable ignored) {
            // Keep canonical 1.21.6+ / 26.3 defaults (8, 9, 10)
        }
        return new int[]{dirIdx, itemIdx, rotIdx};
    }

    private static Integer readAccessorId(Class<?> clazz, String fieldName) {
        try {
            Field f = clazz.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object accessor = f.get(null);
            if (accessor == null) return null;
            Method idMethod = accessor.getClass().getMethod("id");
            Object val = idMethod.invoke(accessor);
            if (val instanceof Number n) return n.intValue();
        } catch (Throwable ignored) {}
        return null;
    }

    boolean isActive() {
        return active;
    }

    int allocateEntityId() {
        int id = nextEntityId.getAndIncrement();
        if (id > ENTITY_ID_BASE + MAX_ID_SPAN) {
            nextEntityId.compareAndSet(id + 1, ENTITY_ID_BASE);
            id = ENTITY_ID_BASE;
        }
        return id;
    }

    int allocateMapId() {
        int id = nextMapId.getAndIncrement();
        if (id > MAP_ID_BASE + MAX_ID_SPAN) {
            nextMapId.compareAndSet(id + 1, MAP_ID_BASE);
            id = MAP_ID_BASE;
        }
        return id;
    }

    void spawnBoard(@NotNull Player player, @NotNull BoardTransform transform, int[] entityIds, int[] mapIds) {
        if (!active) return;
        ClientVersion ver = PacketEvents.getAPI().getPlayerManager().getClientVersion(player);
        boolean modernMeta = ver == null || ver.isNewerThanOrEquals(ClientVersion.V_1_21_6);
        BlockFace peFace = toBlockFace(transform.facing);

        for (int row = 0; row < KioskBoardSpec.BOARD_ROWS; row++) {
            for (int col = 0; col < KioskBoardSpec.BOARD_COLS; col++) {
                int idx = row * KioskBoardSpec.BOARD_COLS + col;
                int entityId = entityIds[idx];
                int mapId = mapIds[idx];
                int[] pos = transform.tileBlockPos(col, row);
                activeVirtualEntityIds.add(entityId);

                WrapperPlayServerSpawnEntity spawn = new WrapperPlayServerSpawnEntity(
                        entityId,
                        Optional.of(UUID.randomUUID()),
                        EntityTypes.GLOW_ITEM_FRAME,
                        new Vector3d(pos[0], pos[1], pos[2]),
                        0f,
                        transform.facing.yawDeg,
                        transform.facing.yawDeg,
                        transform.facing.peDirectionData,
                        Optional.empty()
                );
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, spawn);

                ItemStack mapItem = ItemStack.builder()
                        .type(ItemTypes.FILLED_MAP)
                        .amount(1)
                        .component(ComponentTypes.MAP_ID, mapId)
                        .build();

                List<EntityData<?>> metadata = modernMeta
                        ? List.of(
                                new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0x20),
                                new EntityData<>(modernDirIdx, EntityDataTypes.BLOCK_FACE, peFace),
                                new EntityData<>(modernItemIdx, EntityDataTypes.ITEMSTACK, mapItem),
                                new EntityData<>(modernRotIdx, EntityDataTypes.INT, 0)
                        )
                        : List.of(
                                new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0x20),
                                new EntityData<>(8, EntityDataTypes.ITEMSTACK, mapItem),
                                new EntityData<>(9, EntityDataTypes.INT, 0)
                        );

                WrapperPlayServerEntityMetadata metaPacket = new WrapperPlayServerEntityMetadata(entityId, metadata);
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, metaPacket);
            }
        }
    }

    void sendTilePixels(@NotNull Player player, int mapId, byte[] pixels) {
        if (!active || pixels == null || pixels.length != KioskBoardSpec.TILE_PX * KioskBoardSpec.TILE_PX) return;
        WrapperPlayServerMapData mapData = new WrapperPlayServerMapData(
                mapId,
                (byte) 0,
                false,
                true,
                Collections.emptyList(),
                KioskBoardSpec.TILE_PX,
                KioskBoardSpec.TILE_PX,
                0,
                0,
                pixels
        );
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, mapData);
    }

    void destroyBoard(@NotNull Player player, int[] entityIds) {
        for (int id : entityIds) {
            activeVirtualEntityIds.remove(id);
        }
        if (!active || !player.isOnline()) return;
        try {
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, new WrapperPlayServerDestroyEntities(entityIds));
        } catch (Throwable ignored) {}
    }

    void untrackIds(int[] entityIds) {
        for (int id : entityIds) {
            activeVirtualEntityIds.remove(id);
        }
    }

    void shutdown() {
        active = false;
        activeVirtualEntityIds.clear();
        if (listenerHandle != null) {
            try {
                PacketEvents.getAPI().getEventManager().unregisterListener(listenerHandle);
            } catch (Throwable ignored) {}
            listenerHandle = null;
        }
    }

    private static BlockFace toBlockFace(Facing facing) {
        return switch (facing) {
            case NORTH -> BlockFace.NORTH;
            case SOUTH -> BlockFace.SOUTH;
            case EAST -> BlockFace.EAST;
            case WEST -> BlockFace.WEST;
        };
    }
}
