package com.apexsions.core.kiosk;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskCard;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskProvider;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskSessionState;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskView;
import com.apexsions.core.kiosk.KioskGeometry.BoardTransform;
import com.apexsions.core.kiosk.KioskGeometry.Hitbox;
import com.apexsions.core.kiosk.KioskGeometry.Rect;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.apexsions.core.ui.ActionBarArbiter;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages per-player interactive in-world map kiosks (Layer 1 MapCanvas, Layer 2 Java-only ItemDisplays,
 * Layer 3 crosshair raytrace + click/tap + double-sneak exit).
 */
public final class WorldKioskManager implements Listener {

    private static final long CLICK_DEBOUNCE_MS = 150L;
    private static final double OPEN_DISTANCE = 2.8;
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final class ActiveSession {
        final UUID playerUuid;
        final KioskProvider provider;
        final KioskSessionState state;
        final BoardTransform transform;
        final World world;
        final boolean bedrockViewer;
        final int[] entityIds;
        final int[] mapIds;
        final List<ItemDisplay> displays = new ArrayList<>();
        final AtomicLong renderSeq = new AtomicLong(0L);
        volatile List<Hitbox> hitboxes = List.of();
        volatile KioskView latestView;
        volatile byte[][] prevTiles;
        volatile long lastClickMs;
        volatile long lastSneakMs;
        volatile String lastHintText;

        ActiveSession(
                UUID playerUuid,
                KioskProvider provider,
                KioskSessionState state,
                BoardTransform transform,
                World world,
                boolean bedrockViewer,
                int[] entityIds,
                int[] mapIds
        ) {
            this.playerUuid = playerUuid;
            this.provider = provider;
            this.state = state;
            this.transform = transform;
            this.world = world;
            this.bedrockViewer = bedrockViewer;
            this.entityIds = entityIds;
            this.mapIds = mapIds;
        }
    }

    private final ApexsionsCorePlugin plugin;
    private final Map<UUID, ActiveSession> sessions = new ConcurrentHashMap<>();
    private final PacketEventsKioskTransport transport;
    private final ExecutorService renderExecutor;
    private BukkitTask tickerTask;

    public WorldKioskManager(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        this.transport = new PacketEventsKioskTransport(plugin, this::handleVirtualFrameClickAsync);
        this.renderExecutor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "apexsions-kiosk-render");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        if (tickerTask == null) {
            tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAllSessions, 2L, 2L);
        }
    }

    public boolean openKiosk(@NotNull Player player, @NotNull KioskProvider provider) {
        closeKiosk(player.getUniqueId());
        if (!transport.isActive()) {
            provider.onFallbackChestOpen(player);
            return false;
        }

        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        if (world == null) {
            return false;
        }
        BoardTransform transform = BoardTransform.createInFrontOf(eye.getX(), eye.getY(), eye.getZ(), eye.getYaw(), OPEN_DISTANCE);
        boolean bedrock = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());

        KioskSessionState probeState = new KioskSessionState("");
        KioskView initialView = provider.buildView(player, probeState);
        if (!initialView.tabs().isEmpty() && probeState.getActiveTabId().isBlank()) {
            probeState.setActiveTabId(initialView.tabs().get(0).id());
            initialView = provider.buildView(player, probeState);
        }

        int[] entityIds = new int[KioskBoardSpec.TOTAL_TILES];
        int[] mapIds = new int[KioskBoardSpec.TOTAL_TILES];
        for (int i = 0; i < KioskBoardSpec.TOTAL_TILES; i++) {
            entityIds[i] = transport.allocateEntityId();
            mapIds[i] = transport.allocateMapId();
        }

        ActiveSession session = new ActiveSession(
                player.getUniqueId(), provider, probeState, transform, world, bedrock, entityIds, mapIds
        );
        session.latestView = initialView;
        session.hitboxes = KioskGeometry.computeHitboxes(initialView);
        sessions.put(player.getUniqueId(), session);

        transport.spawnBoard(player, transform, entityIds, mapIds);
        rebuildDisplays(player, session, initialView);
        scheduleRender(player, session, initialView, true);

        player.playSound(player.getLocation(), "minecraft:block.ender_chest.open", 0.55f, 1.25f);
        sendHint(player, KioskBoardSpec.DEFAULT_HINT);
        return true;
    }

    public boolean hasActiveKiosk(@NotNull UUID uuid) {
        return sessions.containsKey(uuid);
    }

    public void closeKiosk(@NotNull UUID uuid) {
        ActiveSession session = sessions.remove(uuid);
        if (session == null) {
            return;
        }
        clearDisplays(session);
        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline()) {
            transport.destroyBoard(online, session.entityIds);
        } else {
            transport.untrackIds(session.entityIds);
        }
    }

    public void shutdownSync() {
        if (tickerTask != null) {
            try { tickerTask.cancel(); } catch (Throwable ignored) {}
            tickerTask = null;
        }
        try { renderExecutor.shutdownNow(); } catch (Throwable ignored) {}
        for (UUID uuid : new ArrayList<>(sessions.keySet())) {
            closeKiosk(uuid);
        }
        transport.shutdown();
    }

    private void tickAllSessions() {
        if (sessions.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (ActiveSession session : new ArrayList<>(sessions.values())) {
            Player player = Bukkit.getPlayer(session.playerUuid);
            if (player == null || !player.isOnline() || !session.world.equals(player.getWorld())) {
                closeKiosk(session.playerUuid);
                continue;
            }
            double[] center = session.transform.centerWorld();
            Location loc = player.getEyeLocation();
            double dx = loc.getX() - center[0];
            double dy = loc.getY() - center[1];
            double dz = loc.getZ() - center[2];
            if ((dx * dx + dy * dy + dz * dz) > KioskGeometry.MAX_SESSION_DIST * KioskGeometry.MAX_SESSION_DIST) {
                closeKiosk(session.playerUuid);
                player.sendMessage(MM.deserialize("<gray>Kios ditutup karena Anda menjauh.</gray>"));
                continue;
            }

            Vector dir = loc.getDirection();
            int[] px = session.transform.raycastToPixel(loc.getX(), loc.getY(), loc.getZ(), dir.getX(), dir.getY(), dir.getZ());
            Hitbox hit = px != null ? KioskGeometry.findHitboxAt(session.hitboxes, px[0], px[1]) : null;
            String newHover = hit != null ? hit.id() : null;
            String prevHover = session.state.getHoveredHitboxId();
            if (!java.util.Objects.equals(prevHover, newHover)) {
                session.state.setHoveredHitboxId(newHover);
                if (hit != null) {
                    player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.25f, 1.45f);
                }
                scheduleRender(player, session, session.latestView, false);
            }

            String status = session.state.getActiveStatusMessage(now);
            String prompt = status != null ? status : KioskBoardSpec.DEFAULT_HINT;
            if (!prompt.equals(session.lastHintText)) {
                session.lastHintText = prompt;
                sendHint(player, prompt);
            }
        }
    }

    private void handleVirtualFrameClickAsync(@NotNull UUID uuid, int ignoredEntityId) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                handleClick(player);
            }
        });
    }

    private void handleClick(@NotNull Player player) {
        ActiveSession session = sessions.get(player.getUniqueId());
        if (session == null) return;
        long now = System.currentTimeMillis();
        if (now - session.lastClickMs < CLICK_DEBOUNCE_MS) {
            return;
        }
        session.lastClickMs = now;

        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        int[] px = session.transform.raycastToPixel(eye.getX(), eye.getY(), eye.getZ(), dir.getX(), dir.getY(), dir.getZ());
        if (px == null) {
            return;
        }
        Hitbox hit = KioskGeometry.findHitboxAt(session.hitboxes, px[0], px[1]);
        if (hit == null) {
            return;
        }

        switch (hit.kind()) {
            case TAB -> {
                if (hit.targetId() != null) {
                    session.state.setActiveTabId(hit.targetId());
                    session.state.setPage(0);
                    session.state.setSelectedDetailCardId(null);
                    player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.55f, 1.15f);
                    refreshView(player, session, true);
                }
            }
            case CARD -> {
                if (hit.targetId() != null) {
                    session.state.setSelectedDetailCardId(hit.targetId());
                    player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.6f, 1.25f);
                    refreshView(player, session, true);
                }
            }
            case DETAIL_BACK -> {
                session.state.setSelectedDetailCardId(null);
                player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.5f, 0.95f);
                refreshView(player, session, true);
            }
            case DETAIL_PRIMARY -> {
                if (hit.targetId() != null) {
                    KioskCard detail = session.latestView.focusedDetail();
                    if (detail != null && detail.primaryEnabled()) {
                        session.provider.onCardPrimaryAction(player, session.state, hit.targetId());
                        if (sessions.containsKey(player.getUniqueId())) {
                            refreshView(player, session, true);
                        }
                    } else {
                        player.playSound(player.getLocation(), "minecraft:entity.villager.no", 0.6f, 1.0f);
                    }
                }
            }
            case DETAIL_SECONDARY -> {
                if (hit.targetId() != null) {
                    KioskCard detail = session.latestView.focusedDetail();
                    if (detail != null && detail.secondaryEnabled()) {
                        session.provider.onCardSecondaryAction(player, session.state, hit.targetId());
                        if (sessions.containsKey(player.getUniqueId())) {
                            refreshView(player, session, true);
                        }
                    } else {
                        player.playSound(player.getLocation(), "minecraft:entity.villager.no", 0.6f, 1.0f);
                    }
                }
            }
            case PREV_PAGE -> {
                session.state.setPage(Math.max(0, session.state.getPage() - 1));
                player.playSound(player.getLocation(), "minecraft:item.book.page_turn", 0.65f, 1.0f);
                refreshView(player, session, true);
            }
            case NEXT_PAGE -> {
                int maxPage = Math.max(0, session.latestView.totalPages() - 1);
                session.state.setPage(Math.min(maxPage, session.state.getPage() + 1));
                player.playSound(player.getLocation(), "minecraft:item.book.page_turn", 0.65f, 1.1f);
                refreshView(player, session, true);
            }
            case CLASSIC_MENU -> {
                KioskProvider provider = session.provider;
                closeKiosk(player.getUniqueId());
                player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.65f, 1.0f);
                provider.onFallbackChestOpen(player);
            }
            case CLOSE -> {
                closeKiosk(player.getUniqueId());
                player.playSound(player.getLocation(), "minecraft:block.ender_chest.close", 0.55f, 1.1f);
            }
        }
    }

    private void refreshView(@NotNull Player player, @NotNull ActiveSession session, boolean rebuildDisplays) {
        KioskView view = session.provider.buildView(player, session.state);
        session.latestView = view;
        session.hitboxes = KioskGeometry.computeHitboxes(view);
        if (rebuildDisplays) {
            rebuildDisplays(player, session, view);
        }
        scheduleRender(player, session, view, false);
    }

    private void scheduleRender(@NotNull Player player, @NotNull ActiveSession session, @NotNull KioskView view, boolean forceAll) {
        final long seq = session.renderSeq.incrementAndGet();
        final String hover = session.state.getHoveredHitboxId();
        final String status = session.state.getActiveStatusMessage(System.currentTimeMillis());
        final List<Hitbox> hitboxes = session.hitboxes;

        try {
            renderExecutor.execute(() -> {
                if (!sessions.containsKey(session.playerUuid) || session.renderSeq.get() != seq) {
                    return;
                }
                byte[][] nextTiles = KioskCanvasRenderer.renderTiles(view, hitboxes, hover, session.bedrockViewer, status);
                List<Integer> dirty = forceAll
                        ? List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
                        : KioskCanvasRenderer.diffDirtyTiles(session.prevTiles, nextTiles);
                session.prevTiles = nextTiles;

                if (dirty.isEmpty() || !plugin.isEnabled()) {
                    return;
                }
                Bukkit.getScheduler().runTask(plugin, () -> {
                    ActiveSession live = sessions.get(session.playerUuid);
                    if (live != session || !player.isOnline()) return;
                    for (int tileIdx : dirty) {
                        transport.sendTilePixels(player, session.mapIds[tileIdx], nextTiles[tileIdx]);
                    }
                });
            });
        } catch (Throwable ignored) {}
    }

    private void rebuildDisplays(@NotNull Player player, @NotNull ActiveSession session, @NotNull KioskView view) {
        clearDisplays(session);
        if (session.bedrockViewer) {
            return;
        }
        KioskCard detail = view.focusedDetail();
        if (detail != null) {
            if (detail.previewItem() != null) {
                Rect showcase = KioskGeometry.DETAIL_SHOWCASE_RECT;
                spawnPreviewDisplay(player, session, detail.previewItem(), showcase.centerX(), showcase.centerY(), 0.62f);
            }
            return;
        }
        List<KioskCard> cards = view.pageCards();
        int maxCards = Math.min(6, cards.size());
        for (int i = 0; i < maxCards; i++) {
            KioskCard c = cards.get(i);
            if (c.previewItem() == null) continue;
            Rect iconR = KioskGeometry.iconRectForCard(KioskGeometry.gridCardRect(i));
            spawnPreviewDisplay(player, session, c.previewItem(), iconR.centerX(), iconR.centerY(), 0.34f);
        }
    }

    private void spawnPreviewDisplay(
            @NotNull Player player,
            @NotNull ActiveSession session,
            @NotNull org.bukkit.inventory.ItemStack item,
            double px,
            double py,
            float scale
    ) {
        double[] pos = session.transform.pixelToWorld(px, py, 0.06);
        Location loc = new Location(session.world, pos[0], pos[1], pos[2], session.transform.facing.yawDeg, 0f);
        float yawRad = (float) Math.toRadians(-session.transform.facing.yawDeg);
        try {
            ItemDisplay display = session.world.spawn(loc, ItemDisplay.class, d -> {
                d.setVisibleByDefault(false);
                d.setPersistent(false);
                d.setBillboard(Display.Billboard.FIXED);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setItemStack(item.clone());
                d.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new Quaternionf().rotateY(yawRad),
                        new Vector3f(scale, scale, scale),
                        new Quaternionf()
                ));
            });
            player.showEntity(plugin, display);
            session.displays.add(display);
        } catch (Throwable ignored) {}
    }

    private static void clearDisplays(@NotNull ActiveSession session) {
        for (ItemDisplay d : session.displays) {
            try {
                if (d != null && d.isValid()) d.remove();
            } catch (Throwable ignored) {}
        }
        session.displays.clear();
    }

    private void sendHint(@NotNull Player player, @NotNull String text) {
        if (plugin.getActionBarArbiter() != null) {
            plugin.getActionBarArbiter().send(
                    player,
                    ActionBarArbiter.Priority.CRITICAL.level(),
                    MM.deserialize("<#f5c542>" + text + "</#f5c542>"),
                    25
            );
        } else {
            player.sendActionBar(MM.deserialize("<#f5c542>" + text + "</#f5c542>"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK
                && action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!sessions.containsKey(player.getUniqueId())) return;
        event.setCancelled(true);
        handleClick(player);
    }

    @EventHandler
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        ActiveSession session = sessions.get(player.getUniqueId());
        if (session == null) return;
        long now = System.currentTimeMillis();
        if (KioskGeometry.isDoubleSneakClose(session.lastSneakMs, now)) {
            closeKiosk(player.getUniqueId());
            player.playSound(player.getLocation(), "minecraft:block.ender_chest.close", 0.5f, 1.05f);
        } else {
            session.lastSneakMs = now;
            session.state.setStatusMessage("Tekan Shift sekali lagi untuk menutup kios", 1200L);
            sendHint(player, "Tekan Shift sekali lagi untuk menutup kios");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        closeKiosk(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        closeKiosk(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        closeKiosk(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        closeKiosk(event.getEntity().getUniqueId());
    }
}
