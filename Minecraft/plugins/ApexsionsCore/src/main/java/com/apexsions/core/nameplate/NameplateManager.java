package com.apexsions.core.nameplate;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clean two-line overhead player nameplate rendered as a floating TextDisplay.
 *
 * Line 1: Unified "{Title} of {Kingdom} · Lv. {level}" (e.g. "Warrior of Zenithar · Lv. 42")
 * Line 2: "{Rank} · {playerName}" (e.g. "Sions · FrieLLL")
 *
 * IMPORTANT: Never attach the TextDisplay via {@code player.addPassenger(display)}.
 * Paper rejects {@code Entity#teleport} and {@code Entity#teleportAsync} whenever an
 * entity carries passengers. Instead, the display follows the player smoothly using
 * client-side {@code teleportDuration} interpolation on a lightweight tick task.
 *
 * Pairs with TAB {@code scoreboard-teams.invisible-nametags: true} so vanilla
 * nametags stay hidden and never overlap.
 */
public class NameplateManager implements Listener {

    static final NamespacedKey NAMEPLATE_KEY = new NamespacedKey("apexsionscore", "nameplate");
    private static final double MIN_MOVE_DIST_SQ = 0.0004; // 0.02 blocks
    private static final double RESPAWN_JUMP_DIST_SQ = 256.0; // 16 blocks

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, TextDisplay> displays = new ConcurrentHashMap<>();
    private final Map<UUID, TextDisplay> fallbackDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, String> signatures = new ConcurrentHashMap<>();

    private BukkitTask refreshTask;
    private BukkitTask followTask;

    public NameplateManager(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    // --- Configuration ---

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("nameplate.enabled", true);
    }

    public long getRefreshTicks() {
        return Math.max(20L, plugin.getConfig().getLong("nameplate.refresh-ticks", 40L));
    }

    public long getFollowTicks() {
        return Math.max(1L, plugin.getConfig().getLong("nameplate.follow-ticks", 1L));
    }

    public double getYOffset() {
        return plugin.getConfig().getDouble("nameplate.y-offset", 0.18);
    }

    public float getScale() {
        return (float) Math.max(0.5, Math.min(2.0, plugin.getConfig().getDouble("nameplate.scale", 0.78)));
    }

    public int getBackgroundAlpha() {
        return Math.max(0, Math.min(255, plugin.getConfig().getInt("nameplate.background-alpha", 0)));
    }

    public float getViewRange() {
        return (float) Math.max(0.2, Math.min(2.0, plugin.getConfig().getDouble("nameplate.view-range", 0.55)));
    }

    public Display.Billboard getBillboard() {
        String raw = plugin.getConfig().getString("nameplate.billboard", "CENTER");
        if (raw != null) {
            try {
                return Display.Billboard.valueOf(raw.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }
        return Display.Billboard.CENTER;
    }

    // --- Lifecycle ---

    public void start() {
        if (!isEnabled()) {
            return;
        }
        long followTicks = getFollowTicks();
        // When followTicks == 1, ServerTickEndEvent drives syncAllPositions() right after movement
        // physics are applied in the same tick, eliminating the 1-tick scheduler trailing delay.
        if (followTicks > 1L) {
            followTask = Bukkit.getScheduler().runTaskTimer(plugin, this::syncAllPositions, followTicks, followTicks);
        }
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, 40L, getRefreshTicks());
        for (Player player : Bukkit.getOnlinePlayers()) {
            attach(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerTickEnd(@NotNull ServerTickEndEvent event) {
        if (followTask == null && isEnabled()) {
            syncAllPositions();
        }
    }

    public void stop() {
        if (followTask != null) {
            followTask.cancel();
            followTask = null;
        }
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        for (UUID uuid : new ArrayList<>(displays.keySet())) {
            detach(uuid);
        }
        signatures.clear();
    }

    // --- Events ---

    @EventHandler
    public void onJoin(@NotNull PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ejectLegacyNameplatePassengers(player);
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            attach(player);
            syncDisplaysToViewer(player);
        }, 20L);
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        detach(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onToggleSneak(@NotNull PlayerToggleSneakEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        TextDisplay display = displays.get(player.getUniqueId());
        if (display != null && display.isValid()) {
            applySneakStyle(display, event.isSneaking());
            syncPosition(player, display, true);
        }
        TextDisplay fallback = fallbackDisplays.get(player.getUniqueId());
        if (fallback != null && fallback.isValid()) {
            applySneakStyle(fallback, event.isSneaking());
            syncPosition(player, fallback, true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(@NotNull PlayerTeleportEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Location to = event.getTo();
        if (to == null || to.getWorld() == null) {
            return;
        }
        Player player = event.getPlayer();
        Location from = event.getFrom();
        boolean crossWorld = from.getWorld() == null || !from.getWorld().equals(to.getWorld());
        boolean longJump = !crossWorld && from.distanceSquared(to) > RESPAWN_JUMP_DIST_SQ;
        if (crossWorld || longJump) {
            detach(player.getUniqueId());
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                attach(player);
                syncDisplaysToViewer(player);
            }, 2L);
        }
    }

    @EventHandler
    public void onRespawn(@NotNull PlayerRespawnEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        detach(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            attach(player);
            syncDisplaysToViewer(player);
        }, 5L);
    }

    @EventHandler
    public void onChangedWorld(@NotNull PlayerChangedWorldEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        detach(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            attach(player);
            syncDisplaysToViewer(player);
        }, 5L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResourcePackStatus(@NotNull org.bukkit.event.player.PlayerResourcePackStatusEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        if (event.getStatus() == org.bukkit.event.player.PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED
                || event.getStatus() == org.bukkit.event.player.PlayerResourcePackStatusEvent.Status.DECLINED
                || event.getStatus() == org.bukkit.event.player.PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD) {
            Player viewer = event.getPlayer();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (viewer.isOnline()) {
                    syncDisplaysToViewer(viewer);
                }
            }, 2L);
        }
    }

    /**
     * Immediately refreshes text, visibility, and sneak state for a single player
     * (called on vanish toggle, level-up, rank change, or kingdom pledge).
     */
    public void refreshPlayer(@NotNull Player player) {
        if (!isEnabled() || !player.isOnline()) {
            return;
        }
        TextDisplay display = displays.get(player.getUniqueId());
        if (display != null && display.isValid() && display.getWorld().equals(player.getWorld())) {
            updateText(player, display, true);
            syncVisibility(player, display);
            applySneakStyle(display, player.isSneaking());
        }
    }

    // --- Attach / detach ---

    /**
     * Ejects and removes any legacy TextDisplay nameplate passengers left over
     * from earlier plugin builds so Paper never blocks player teleports.
     */
    public int ejectLegacyNameplatePassengers(@NotNull Player player) {
        int removed = 0;
        for (Entity passenger : new ArrayList<>(player.getPassengers())) {
            if (passenger instanceof TextDisplay td && isManagedNameplate(td)) {
                player.removePassenger(td);
                td.remove();
                removed++;
            }
        }
        return removed;
    }

    private boolean isManagedNameplate(@NotNull TextDisplay td) {
        if (td.getPersistentDataContainer().has(NAMEPLATE_KEY, PersistentDataType.BYTE)) {
            return true;
        }
        return !td.isPersistent()
                && (td.getBillboard() == Display.Billboard.CENTER || td.getBillboard() == Display.Billboard.VERTICAL)
                && td.getLineWidth() == 220;
    }

    static @NotNull Location anchorLocation(@NotNull Player player) {
        Location base = player.getLocation();
        return new Location(base.getWorld(), base.getX(), base.getY() + player.getHeight(), base.getZ(), 0f, 0f);
    }

    public void attach(@NotNull Player player) {
        ejectLegacyNameplatePassengers(player);
        if (!isEnabled() || !player.isOnline()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        TextDisplay existing = displays.get(uuid);
        if (existing != null && existing.isValid()
                && existing.getWorld().equals(player.getWorld())) {
            existing.setVisibleByDefault(false);
            player.hideEntity(plugin, existing);
            syncPosition(player, existing, false);
            updateText(player, existing, false);
            syncVisibility(player, existing);
            applySneakStyle(existing, player.isSneaking());
            return;
        }
        if (existing != null) {
            existing.remove();
            displays.remove(uuid);
            signatures.remove(uuid);
        }

        int teleportDuration = (int) Math.min(5L, getFollowTicks());
        float scale = getScale();
        int bgAlpha = getBackgroundAlpha();
        float viewRange = getViewRange();
        Display.Billboard billboard = getBillboard();

        Location spawnLoc = anchorLocation(player);
        TextDisplay display = player.getWorld().spawn(spawnLoc, TextDisplay.class, td -> {
            td.setVisibleByDefault(false);
            td.setBillboard(billboard);
            td.setPersistent(false);
            td.setInvulnerable(true);
            td.setGravity(false);
            td.setShadowed(true);
            td.setSeeThrough(false);
            td.setBackgroundColor(Color.fromARGB(bgAlpha, 12, 15, 22));
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setLineWidth(240);
            td.setViewRange(viewRange);
            td.setTeleportDuration(teleportDuration);
            td.setTransformation(new Transformation(
                    new Vector3f(0f, (float) getYOffset(), 0f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()));
            td.getPersistentDataContainer().set(NAMEPLATE_KEY, PersistentDataType.BYTE, (byte) 1);
        });
        displays.put(uuid, display);
        updateText(player, display, true);
        syncVisibility(player, display);
        applySneakStyle(display, player.isSneaking());
        // Schedule a 1-tick deferred self-hide guard in case entity tracking adds the player
        // after initial spawn on Paper 26.x.
        scheduleDeferredSelfHide(player, display);
    }

    private void scheduleDeferredSelfHide(@NotNull Player player, @NotNull TextDisplay display) {
        if (plugin.isEnabled() && Bukkit.getServer() != null && Bukkit.getScheduler() != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && display.isValid()) {
                    player.hideEntity(plugin, display);
                }
            }, 1L);
        }
    }

    public void detach(@NotNull UUID uuid) {
        TextDisplay display = displays.remove(uuid);
        TextDisplay fallback = fallbackDisplays.remove(uuid);
        signatures.remove(uuid);
        if (display != null && display.isValid()) {
            display.remove();
        }
        if (fallback != null && fallback.isValid()) {
            fallback.remove();
        }
    }

    // --- Position & text refresh ---

    void syncAllPositions() {
        if (!isEnabled()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            TextDisplay display = displays.get(player.getUniqueId());
            if (display == null || !display.isValid()) {
                continue;
            }
            if (!display.getWorld().equals(player.getWorld())) {
                detach(player.getUniqueId());
                attach(player);
                continue;
            }
            syncPosition(player, display, false);
            TextDisplay fallback = fallbackDisplays.get(player.getUniqueId());
            if (fallback != null && fallback.isValid() && fallback.getWorld().equals(player.getWorld())) {
                syncPosition(player, fallback, false);
            }
        }
    }

    private void syncPosition(@NotNull Player player, @NotNull TextDisplay display, boolean force) {
        Location pLoc = player.getLocation();
        double targetX = pLoc.getX();
        double targetY = pLoc.getY() + player.getHeight();
        double targetZ = pLoc.getZ();

        Location dLoc = display.getLocation();
        if (dLoc.getWorld() == null || !dLoc.getWorld().equals(pLoc.getWorld())) {
            detach(player.getUniqueId());
            attach(player);
            return;
        }
        double dx = targetX - dLoc.getX();
        double dy = targetY - dLoc.getY();
        double dz = targetZ - dLoc.getZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        if (!force && distSq <= MIN_MOVE_DIST_SQ) {
            return;
        }
        if (distSq > RESPAWN_JUMP_DIST_SQ) {
            detach(player.getUniqueId());
            attach(player);
            return;
        }
        display.teleport(new Location(pLoc.getWorld(), targetX, targetY, targetZ, 0f, 0f));
    }

    private void refreshAll() {
        if (!isEnabled()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            TextDisplay display = displays.get(player.getUniqueId());
            if (display == null || !display.isValid() || !display.getWorld().equals(player.getWorld())) {
                attach(player);
            } else {
                Display.Billboard desiredBillboard = getBillboard();
                if (display.getBillboard() != desiredBillboard) {
                    display.setBillboard(desiredBillboard);
                }
                updateText(player, display, false);
                syncVisibility(player, display);
                applySneakStyle(display, player.isSneaking());
            }
        }
        for (UUID uuid : new ArrayList<>(displays.keySet())) {
            if (Bukkit.getPlayer(uuid) == null) {
                detach(uuid);
            }
        }
    }

    private void updateText(@NotNull Player player, @NotNull TextDisplay display, boolean force) {
        String signature = signature(player);
        if (!force && signature.equals(signatures.get(player.getUniqueId()))) {
            return;
        }
        display.text(buildText(player, true));
        TextDisplay fallback = fallbackDisplays.get(player.getUniqueId());
        if (fallback != null && fallback.isValid()) {
            fallback.text(buildText(player, false));
        }
        signatures.put(player.getUniqueId(), signature);
    }

    private boolean viewerHasPack(@NotNull Player viewer) {
        if (plugin.getApi() == null) return true;
        return plugin.getApi().hasCustomResourcePack(viewer.getUniqueId());
    }

    private TextDisplay getOrSpawnFallbackDisplay(@NotNull Player owner) {
        UUID uuid = owner.getUniqueId();
        TextDisplay existing = fallbackDisplays.get(uuid);
        if (existing != null && existing.isValid() && existing.getWorld().equals(owner.getWorld())) {
            return existing;
        }
        if (existing != null) {
            existing.remove();
            fallbackDisplays.remove(uuid);
        }
        int teleportDuration = (int) Math.min(5L, getFollowTicks());
        float scale = getScale();
        int bgAlpha = getBackgroundAlpha();
        float viewRange = getViewRange();
        Display.Billboard billboard = getBillboard();
        TextDisplay td = owner.getWorld().spawn(anchorLocation(owner), TextDisplay.class, d -> {
            d.setVisibleByDefault(false);
            d.setBillboard(billboard);
            d.setPersistent(false);
            d.setInvulnerable(true);
            d.setGravity(false);
            d.setShadowed(true);
            d.setSeeThrough(false);
            d.setBackgroundColor(Color.fromARGB(bgAlpha, 12, 15, 22));
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setLineWidth(240);
            d.setViewRange(viewRange);
            d.setTeleportDuration(teleportDuration);
            d.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()));
            d.getPersistentDataContainer().set(NAMEPLATE_KEY, PersistentDataType.BYTE, (byte) 1);
        });
        td.text(buildText(owner, false));
        applySneakStyle(td, owner.isSneaking());
        owner.hideEntity(plugin, td);
        fallbackDisplays.put(uuid, td);
        scheduleDeferredSelfHide(owner, td);
        return td;
    }

    private boolean shouldShowNameplate(@NotNull Player player) {
        return player.isOnline()
                && !player.isDead()
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isInvisible()
                && (plugin.getVanishManager() == null
                    || !plugin.getVanishManager().isVanished(player.getUniqueId()));
    }

    private void syncVisibility(@NotNull Player player, @NotNull TextDisplay display) {
        // Keep visibleByDefault false permanently so the owner client never receives
        // an automatic AddEntity packet (or resets hideEntity on state toggles).
        display.setVisibleByDefault(false);
        player.hideEntity(plugin, display);
        if (Bukkit.getServer() == null) {
            return;
        }
        boolean show = shouldShowNameplate(player);
        TextDisplay fallback = fallbackDisplays.get(player.getUniqueId());
        if (fallback != null && fallback.isValid()) {
            fallback.setVisibleByDefault(false);
            player.hideEntity(plugin, fallback);
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(player.getUniqueId())) {
                if (viewer.canSee(display)) {
                    viewer.hideEntity(plugin, display);
                }
                if (fallback != null && fallback != display && fallback.isValid() && viewer.canSee(fallback)) {
                    viewer.hideEntity(plugin, fallback);
                }
                continue;
            }
            boolean viewerShouldSee = show
                    && viewer.getWorld().equals(player.getWorld())
                    && viewer.canSee(player);
            if (!viewerShouldSee) {
                if (viewer.canSee(display)) {
                    viewer.hideEntity(plugin, display);
                }
                if (fallback != null && fallback != display && fallback.isValid() && viewer.canSee(fallback)) {
                    viewer.hideEntity(plugin, fallback);
                }
                continue;
            }
            if (viewerHasPack(viewer)) {
                if (!viewer.canSee(display)) {
                    viewer.showEntity(plugin, display);
                }
                if (fallback != null && fallback != display && fallback.isValid() && viewer.canSee(fallback)) {
                    viewer.hideEntity(plugin, fallback);
                }
            } else {
                if (viewer.canSee(display)) {
                    viewer.hideEntity(plugin, display);
                }
                TextDisplay fb = fallback != null && fallback.isValid() ? fallback : getOrSpawnFallbackDisplay(player);
                fallback = fb;
                if (!viewer.canSee(fb)) {
                    viewer.showEntity(plugin, fb);
                }
            }
        }
    }

    private void syncDisplaysToViewer(@NotNull Player viewer) {
        if (!isEnabled() || !viewer.isOnline() || Bukkit.getServer() == null) {
            return;
        }
        for (Map.Entry<UUID, TextDisplay> entry : displays.entrySet()) {
            TextDisplay display = entry.getValue();
            if (display == null || !display.isValid()) {
                continue;
            }
            if (entry.getKey().equals(viewer.getUniqueId())) {
                if (viewer.canSee(display)) {
                    viewer.hideEntity(plugin, display);
                }
                TextDisplay fb = fallbackDisplays.get(entry.getKey());
                if (fb != null && fb.isValid() && viewer.canSee(fb)) {
                    viewer.hideEntity(plugin, fb);
                }
                continue;
            }
            Player owner = Bukkit.getPlayer(entry.getKey());
            boolean viewerShouldSee = owner != null
                    && shouldShowNameplate(owner)
                    && viewer.getWorld().equals(owner.getWorld())
                    && viewer.canSee(owner);
            if (viewerShouldSee) {
                if (viewerHasPack(viewer)) {
                    if (!viewer.canSee(display)) {
                        viewer.showEntity(plugin, display);
                    }
                    TextDisplay fb = fallbackDisplays.get(entry.getKey());
                    if (fb != null && fb.isValid() && viewer.canSee(fb)) {
                        viewer.hideEntity(plugin, fb);
                    }
                } else {
                    if (viewer.canSee(display)) {
                        viewer.hideEntity(plugin, display);
                    }
                    TextDisplay fb = getOrSpawnFallbackDisplay(owner);
                    if (!viewer.canSee(fb)) {
                        viewer.showEntity(plugin, fb);
                    }
                }
            } else {
                if (viewer.canSee(display)) {
                    viewer.hideEntity(plugin, display);
                }
                TextDisplay fb = fallbackDisplays.get(entry.getKey());
                if (fb != null && fb.isValid() && viewer.canSee(fb)) {
                    viewer.hideEntity(plugin, fb);
                }
            }
        }
    }

    private void applySneakStyle(@NotNull TextDisplay display, boolean sneaking) {
        int baseAlpha = getBackgroundAlpha();
        if (sneaking) {
            display.setTextOpacity((byte) 110);
            display.setBackgroundColor(Color.fromARGB(Math.max(0, baseAlpha / 2), 12, 15, 22));
        } else {
            display.setTextOpacity((byte) -1);
            display.setBackgroundColor(Color.fromARGB(baseAlpha, 12, 15, 22));
        }
    }

    // --- Text composition ---

    private String resolveRankKey(@NotNull Player player) {
        if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isAvailable()) {
            String key = plugin.getLuckPermsHook().getPlayerRankKey(player);
            if (key != null && !key.isBlank()) {
                return key;
            }
        }
        return player.isOp() ? "ancestor" : "wanderer";
    }

    private String resolveKingdomKey(@NotNull Player player, @NotNull Optional<PlayerData> data) {
        if (plugin.getMortalEmulationManager() != null
                && plugin.getMortalEmulationManager().isEmulating(player.getUniqueId())) {
            return plugin.getMortalEmulationManager()
                    .getEmulatedKingdom(player.getUniqueId()).orElse("ZENITHAR");
        }
        if (data.isPresent() && data.get().getRegionId() != null && plugin.getRegionManager() != null) {
            Optional<Region> region = plugin.getRegionManager().getRegion(data.get().getRegionId());
            if (region.isPresent()) {
                return region.get().getKey();
            }
        }
        return "NONE";
    }

    private String resolveTitleRaw(@NotNull Player player, @NotNull Optional<PlayerData> data) {
        if (data.isPresent()) {
            String active = data.get().getActiveTitle();
            if (active != null && !active.isBlank()
                    && !active.equalsIgnoreCase("none")
                    && !active.equalsIgnoreCase("wanderer")) {
                return active;
            }
        }
        if (plugin.getLevelManager() != null) {
            return plugin.getLevelManager().getLevelTitle(player.getUniqueId());
        }
        return "Novice";
    }

    private boolean resolveIsMonarch(@NotNull Player player, @NotNull String kingdomKey) {
        if (plugin.getConfigManager() == null || "NONE".equalsIgnoreCase(kingdomKey)) {
            return false;
        }
        String kingName = plugin.getConfigManager().getKingdomKing(kingdomKey);
        return kingName != null && player.getName().equalsIgnoreCase(kingName);
    }

    private String signature(@NotNull Player player) {
        Optional<PlayerData> data = plugin.getPlayerDataService().getCached(player.getUniqueId());
        int level = data.map(PlayerData::getLevel).orElse(1);
        String kingdomKey = resolveKingdomKey(player, data);
        String title = resolveTitleRaw(player, data);
        String rankKey = resolveRankKey(player);
        boolean monarch = resolveIsMonarch(player, kingdomKey);
        return level + "|" + kingdomKey + "|" + title + "|" + rankKey + "|" + monarch + "|" + player.getName();
    }

    private Component buildText(@NotNull Player player) {
        return buildText(player, true);
    }

    private Component buildText(@NotNull Player player, boolean useCardGlyph) {
        Optional<PlayerData> data = plugin.getPlayerDataService().getCached(player.getUniqueId());
        int level = data.map(PlayerData::getLevel).orElse(1);
        String kingdomKey = resolveKingdomKey(player, data);
        String kingdomDisplay = (plugin.getRegionManager() != null && !"NONE".equalsIgnoreCase(kingdomKey))
                ? plugin.getRegionManager().getRegion(kingdomKey).map(Region::getDisplayName).orElse(kingdomKey)
                : kingdomKey;
        String titleRaw = resolveTitleRaw(player, data);
        String rankKey = resolveRankKey(player);
        boolean monarch = resolveIsMonarch(player, kingdomKey);

        Component line1 = mm.deserialize(
                useCardGlyph
                        ? IdentityFormatter.formatTieredNameplateLine1MiniMessage(titleRaw, kingdomKey, kingdomDisplay, level, monarch)
                        : IdentityFormatter.formatNameplateLine1MiniMessage(titleRaw, kingdomKey, kingdomDisplay, level, monarch)
        );
        Component line2 = mm.deserialize(
                IdentityFormatter.formatNameplateRankPrefixMiniMessage(rankKey, useCardGlyph)
        ).append(Component.text(player.getName(), NamedTextColor.WHITE));

        return line1.append(Component.newline()).append(line2);
    }
}
