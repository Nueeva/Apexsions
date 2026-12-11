package com.apexsions.core.nameplate;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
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
 * Two-line overhead player nameplate rendered as a floating TextDisplay.
 *
 * Line 1: level + kingdom (data owned by ApexsionsCore itself).
 * Line 2: rank prefix (ranks.yml, same source as RankAnimationManager) + name.
 *
 * IMPORTANT: Never attach the TextDisplay via {@code player.addPassenger(display)}.
 * Paper rejects {@code Entity#teleport} and {@code Entity#teleportAsync} (including
 * /lobby, /mvtp, /home, /tpa, and portals) whenever an entity carries passengers,
 * returning false before {@code PlayerTeleportEvent} is even fired. Instead, the
 * display follows the player smoothly using client-side {@code teleportDuration}
 * interpolation on a lightweight tick task.
 *
 * TAB 6.x removed its multi-line ("unlimited") nametag mode, so the second
 * line cannot come from scoreboard teams. The vanilla nametag must be hidden
 * on the server (TAB scoreboard-teams.invisible-nametags) or the two systems
 * would overlap. Text follows the server-wide small caps style; the player
 * name itself is left untouched.
 */
public class NameplateManager implements Listener {

    static final NamespacedKey NAMEPLATE_KEY = new NamespacedKey("apexsionscore", "nameplate");
    private static final double MIN_MOVE_DIST_SQ = 0.0004; // 0.02 blocks
    private static final double RESPAWN_JUMP_DIST_SQ = 256.0; // 16 blocks

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, TextDisplay> displays = new ConcurrentHashMap<>();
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
        return Math.max(1L, plugin.getConfig().getLong("nameplate.follow-ticks", 2L));
    }

    public double getYOffset() {
        return plugin.getConfig().getDouble("nameplate.y-offset", 0.35);
    }

    // --- Lifecycle ---

    public void start() {
        if (!isEnabled()) {
            return;
        }
        long followTicks = getFollowTicks();
        followTask = Bukkit.getScheduler().runTaskTimer(plugin, this::syncAllPositions, followTicks, followTicks);
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAll, 40L, getRefreshTicks());
        for (Player player : Bukkit.getOnlinePlayers()) {
            attach(player);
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
        Bukkit.getScheduler().runTaskLater(plugin, () -> attach(player), 20L);
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        detach(event.getPlayer().getUniqueId());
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
            Bukkit.getScheduler().runTaskLater(plugin, () -> attach(player), 2L);
        }
    }

    @EventHandler
    public void onRespawn(@NotNull PlayerRespawnEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        detach(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> attach(player), 5L);
    }

    @EventHandler
    public void onChangedWorld(@NotNull PlayerChangedWorldEvent event) {
        if (!isEnabled() || !plugin.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        detach(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> attach(player), 5L);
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
                && td.getBillboard() == Display.Billboard.CENTER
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
            syncPosition(player, existing, false);
            updateText(player, existing, false);
            syncVisibility(player, existing);
            return;
        }
        if (existing != null) {
            existing.remove();
            displays.remove(uuid);
            signatures.remove(uuid);
        }

        int teleportDuration = (int) Math.min(5L, getFollowTicks());
        Location spawnLoc = anchorLocation(player);
        TextDisplay display = player.getWorld().spawn(spawnLoc, TextDisplay.class, td -> {
            td.setBillboard(Display.Billboard.CENTER);
            td.setPersistent(false);
            td.setInvulnerable(true);
            td.setGravity(false);
            td.setShadowed(true);
            td.setSeeThrough(false);
            td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setLineWidth(220);
            td.setTeleportDuration(teleportDuration);
            td.setTransformation(new Transformation(
                    new Vector3f(0f, (float) getYOffset(), 0f),
                    new Quaternionf(),
                    new Vector3f(1f, 1f, 1f),
                    new Quaternionf()));
            td.getPersistentDataContainer().set(NAMEPLATE_KEY, PersistentDataType.BYTE, (byte) 1);
        });
        displays.put(uuid, display);
        // A player never sees their own vanilla nametag; match that.
        player.hideEntity(plugin, display);
        updateText(player, display, true);
        syncVisibility(player, display);
    }

    public void detach(@NotNull UUID uuid) {
        TextDisplay display = displays.remove(uuid);
        signatures.remove(uuid);
        if (display != null && display.isValid()) {
            display.remove();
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
                updateText(player, display, false);
                syncVisibility(player, display);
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
        display.text(buildText(player));
        signatures.put(player.getUniqueId(), signature);
    }

    private void syncVisibility(@NotNull Player player, @NotNull TextDisplay display) {
        boolean show = player.isOnline()
                && !player.isDead()
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isInvisible()
                && (plugin.getVanishManager() == null
                    || !plugin.getVanishManager().isVanished(player.getUniqueId()));
        display.setVisibleByDefault(show);
    }

    // --- Text composition ---

    private String signature(@NotNull Player player) {
        Optional<PlayerData> data = plugin.getPlayerDataService().getCached(player.getUniqueId());
        int level = data.map(PlayerData::getLevel).orElse(1);
        String kingdom = kingdomRaw(player, data);
        String prefix = plugin.getRankAnimationManager() != null
                ? plugin.getRankAnimationManager().getStaticRankPrefix(player)
                : "";
        return level + "|" + kingdom + "|" + prefix + "|" + player.getName();
    }

    private Component buildText(@NotNull Player player) {
        Optional<PlayerData> data = plugin.getPlayerDataService().getCached(player.getUniqueId());
        int level = data.map(PlayerData::getLevel).orElse(1);

        Component line1 = Component.text("ʟᴠ. " + level, NamedTextColor.AQUA)
                .append(Component.text(" • ", NamedTextColor.GRAY))
                .append(kingdomComponent(player, data));

        String prefixMm = plugin.getRankAnimationManager() != null
                ? plugin.getRankAnimationManager().getStaticRankPrefix(player)
                : null;
        if (prefixMm == null) {
            prefixMm = "<gray>[Wanderer]</gray> ";
        }
        Component line2 = mm.deserialize(prefixMm)
                .append(Component.text(player.getName(), NamedTextColor.WHITE));

        return line1.append(Component.newline()).append(line2);
    }

    /**
     * Resolves the kingdom display string with the same precedence as the
     * PlaceholderAPI expansion: mortal emulation, pledged region, conclave
     * staff fallback, then unpledged.
     */
    private String kingdomRaw(@NotNull Player player, @NotNull Optional<PlayerData> data) {
        if (plugin.getMortalEmulationManager() != null
                && plugin.getMortalEmulationManager().isEmulating(player.getUniqueId())) {
            String emu = plugin.getMortalEmulationManager()
                    .getEmulatedKingdom(player.getUniqueId()).orElse("ZENITHAR");
            return plugin.getRegionManager().getRegion(emu)
                    .map(Region::getDisplayName).orElse(emu);
        }
        if (data.isPresent() && data.get().getRegionId() != null) {
            Optional<Region> region = plugin.getRegionManager().getRegion(data.get().getRegionId());
            if (region.isPresent()) {
                return region.get().getDisplayName();
            }
        }
        if (plugin.getLuckPermsHook() != null && plugin.getLuckPermsHook().isConclaveStaff(player)) {
            return "✦ Aetherion ✦";
        }
        return "Belum Memilih";
    }

    private Component kingdomComponent(@NotNull Player player, @NotNull Optional<PlayerData> data) {
        String raw = kingdomRaw(player, data);
        if ("Belum Memilih".equals(raw)) {
            return Component.text(smallCaps(raw), NamedTextColor.GRAY);
        }
        return Component.text(smallCaps(raw), NamedTextColor.YELLOW);
    }

    /** Server-wide small caps style (same glyph map as the TAB/chat rollout). */
    static String smallCaps(@NotNull String input) {
        StringBuilder out = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            out.append(switch (Character.toLowerCase(c)) {
                case 'a' -> 'ᴀ';
                case 'b' -> 'ʙ';
                case 'c' -> 'ᴄ';
                case 'd' -> 'ᴅ';
                case 'e' -> 'ᴇ';
                case 'f' -> 'ꜰ';
                case 'g' -> 'ɢ';
                case 'h' -> 'ʜ';
                case 'i' -> 'ɪ';
                case 'j' -> 'ᴊ';
                case 'k' -> 'ᴋ';
                case 'l' -> 'ʟ';
                case 'm' -> 'ᴍ';
                case 'n' -> 'ɴ';
                case 'o' -> 'ᴏ';
                case 'p' -> 'ᴘ';
                case 'q' -> 'ꞯ';
                case 'r' -> 'ʀ';
                case 's' -> 'ꜱ';
                case 't' -> 'ᴛ';
                case 'u' -> 'ᴜ';
                case 'v' -> 'ᴠ';
                case 'w' -> 'ᴡ';
                case 'y' -> 'ʏ';
                case 'z' -> 'ᴢ';
                default -> c;
            });
        }
        return out.toString();
    }
}
