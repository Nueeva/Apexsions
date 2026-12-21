package com.apexsions.core.cosmetics;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.apexsions.core.vfx.VfxDisplayManager;
import com.apexsions.core.vfx.VfxModel;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Paper 26.2/26.3 Safe 3D Wearable Cosmetics Renderer (Wings, Capes, Crowns, Horns, Orbiting Planet Halo)
 * + Native 1.21.4+ Equippable Custom Armor Skin Applier (ZERO OptiFine!).
 *
 * CRITICAL INVARIANTS:
 * 1. NEVER calls player.addPassenger(display) — Paper rejects Entity#teleport whenever a player
 *    has server-side passengers (breaking /lobby, /home, /warp, /rtp, /mvtp).
 * 2. When PacketEvents is installed, mounts Java-only ItemDisplays via client-side SET_PASSENGERS
 *    packets (0ms lag, body-yaw locked wings, auto-sneak drop, calibrated per-item scale) while
 *    keeping server-side player.getPassengers() empty.
 * 3. Bedrock Zero-Glitch Isolation: ALL cosmetic ItemDisplays spawn with setVisibleByDefault(false)
 *    and are shown + mounted strictly for Java viewers — Bedrock players NEVER see floating paper.
 */
public class CosmeticDisplayManager implements Listener {

    public static final float PLAYER_PASSENGER_ANCHOR_Y = 1.80f;

    private static final double RESPAWN_JUMP_SQ = 1024.0; // 32 blocks (avoid destroying mounted displays during sprints)
    private static final double CHUNK_SYNC_SQ = 256.0;    // 16 blocks (sync once per chunk, never pop every 4 blocks!)
    private static final long FLAP_COOLDOWN_MS = 1500L;
    private static final int MOUNT_REFRESH_INTERVAL_TICKS = 200; // 10s safety net; PacketEvents listener handles live sync
    private static final float SNEAK_Y_DROP = 0.0f; // Client riding anchor already shifts down on sneak (no double-drop!)
    private static final float HMC_WING_Y_COMPENSATION = 1.82f; // Compensate HMCCosmetics ArmorStand HEAD origin (3.24 -> 1.42)

    public record CosmeticCalibration(float scale, float yAdjust) {}

    private final ApexsionsCorePlugin plugin;
    private final Map<UUID, ItemDisplay> wingDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, ItemDisplay> headDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, String> wingItemIds = new ConcurrentHashMap<>();
    private final Map<UUID, String> headItemIds = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> lastSneakState = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> playerEntityIds = new ConcurrentHashMap<>();
    private final Map<UUID, Long> flapCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> openInventoryPlayers = ConcurrentHashMap.newKeySet();

    private final PacketEventsPassengerBridge passengerBridge;
    private final HMCCosmeticsBridge hmcBridge;
    private int tickCounter = 0;

    public CosmeticDisplayManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        PacketEventsPassengerBridge bridge = null;
        try {
            if (Bukkit.getServer() != null && Bukkit.getPluginManager().isPluginEnabled("packetevents")) {
                PacketEventsPassengerBridge candidate = new PacketEventsPassengerBridge(plugin);
                if (candidate.isActive()) {
                    bridge = candidate;
                }
            }
        } catch (Throwable ignored) {}
        this.passengerBridge = bridge;
        this.hmcBridge = new HMCCosmeticsBridge(plugin);
    }

    public HMCCosmeticsBridge getHmcBridge() {
        return hmcBridge;
    }

    public boolean isHmcActive() {
        return hmcBridge != null && hmcBridge.isActive();
    }

    public boolean isClientSidePassengerActive() {
        return passengerBridge != null && passengerBridge.isActive();
    }

    public static double computeWingYOffset(boolean sneaking) {
        return sneaking ? 1.15 : 1.42;
    }

    public static double computeHeadYOffset(boolean sneaking) {
        return sneaking ? 1.25 : 1.55;
    }

    /**
     * Exact local Y translation from the Minecraft client's player-passenger riding anchor (1.80 blocks)
     * down to the torso/back anchor (1.42) or head anchor (1.55).
     */
    public static float computeMountedYTranslation(boolean isWing, float yAdjust) {
        float targetBase = isWing ? 1.42f : 1.55f;
        return (targetBase - PLAYER_PASSENGER_ANCHOR_Y) + yAdjust;
    }

    public static float computeMountedYTranslation(boolean isWing, float yAdjust, boolean sneaking) {
        // Opsi 3 fallback: compensate HMCCosmetics-calibrated wing origin (+1.82f) without double-dropping on crouch
        float base = computeMountedYTranslation(isWing, yAdjust) + (isWing ? HMC_WING_Y_COMPENSATION : 0.0f);
        return sneaking ? (base - SNEAK_Y_DROP) : base;
    }

    /**
     * Per-cosmetic calibrated scale & height tuning so third-party pack models (Celestial, Lucifer,
     * The Earth, Japanese Legends, Brutal Legends) never look oversized or detached from the player's back.
     */
    public static CosmeticCalibration getCalibration(CosmeticItem item) {
        if (item == null || item.getId() == null) {
            return new CosmeticCalibration(0.80f, 0.0f);
        }
        String id = item.getId().toLowerCase(Locale.ROOT);
        if (item.getType() == CosmeticType.WINGS) {
            return switch (id) {
                case "wings_lucifer_night" -> new CosmeticCalibration(0.68f, -0.04f);
                case "wings_the_earth" -> new CosmeticCalibration(0.68f, -0.02f);
                case "wings_samurai_banner" -> new CosmeticCalibration(0.72f, 0.02f);
                case "wings_crimson_demon" -> new CosmeticCalibration(0.74f, -0.02f);
                case "wings_kitsune_tails" -> new CosmeticCalibration(0.74f, -0.10f);
                case "wings_galaxy_nebula" -> new CosmeticCalibration(0.78f, 0.0f);
                case "cape_sloth_rune", "cape_vel_crimson", "cape_galaxy_quiver" -> new CosmeticCalibration(0.84f, 0.0f);
                case "wings_solar_seraphim", "wings_storm_valkyrie", "wings_sylvamoor_verdant", "wings_abyssal_rift" ->
                        new CosmeticCalibration(0.84f, 0.0f);
                default -> new CosmeticCalibration(0.76f, 0.0f); // All 11 Celestial butterfly/angel/neon wings
            };
        }
        if (item.getType() == CosmeticType.HEAD) {
            return switch (id) {
                case "head_celestial_veil" -> new CosmeticCalibration(0.76f, 0.02f);
                case "head_planet_halo" -> new CosmeticCalibration(0.80f, 0.04f);
                case "head_flower_mask", "head_flower_mask_high" -> new CosmeticCalibration(0.80f, 0.02f);
                case "head_star_fairy_crown", "head_night_goddess_crown", "head_void_antlers",
                     "head_samurai_kabuto", "head_flame_veil", "head_sloth_hat", "head_mystic_eye" ->
                        new CosmeticCalibration(0.82f, 0.0f);
                default -> new CosmeticCalibration(0.86f, 0.0f);
            };
        }
        return new CosmeticCalibration(0.84f, 0.0f);
    }

    /**
     * Merges real Bukkit passenger entity IDs with virtual cosmetic entity IDs without duplicates.
     */
    public static int[] mergePassengerIds(int[] existing, int[] virtualIds) {
        Set<Integer> merged = new LinkedHashSet<>();
        if (existing != null) {
            for (int id : existing) merged.add(id);
        }
        if (virtualIds != null) {
            for (int id : virtualIds) merged.add(id);
        }
        int[] out = new int[merged.size()];
        int idx = 0;
        for (int id : merged) {
            out[idx++] = id;
        }
        return out;
    }

    public void stop() {
        if (passengerBridge != null) {
            passengerBridge.stop();
        }
        removeAll(wingDisplays);
        removeAll(headDisplays);
        wingItemIds.clear();
        headItemIds.clear();
        lastSneakState.clear();
        openInventoryPlayers.clear();
        playerEntityIds.clear();
        flapCooldowns.clear();
    }

    private void removeAll(Map<UUID, ItemDisplay> map) {
        for (ItemDisplay d : map.values()) {
            if (d != null && !d.isDead()) {
                d.remove();
            }
        }
        map.clear();
    }

    public void detachAll(UUID uuid) {
        if (passengerBridge != null) {
            Player online = Bukkit.getServer() != null ? Bukkit.getPlayer(uuid) : null;
            if (online != null) {
                passengerBridge.clearMountedCosmetics(online);
            } else {
                Integer entityId = playerEntityIds.get(uuid);
                if (entityId != null) {
                    passengerBridge.clearVehicleId(entityId);
                }
            }
        }
        removeOne(wingDisplays, wingItemIds, uuid);
        removeOne(headDisplays, headItemIds, uuid);
    }

    private void removeOne(Map<UUID, ItemDisplay> map, Map<UUID, String> idMap, UUID uuid) {
        idMap.remove(uuid);
        ItemDisplay old = map.remove(uuid);
        if (old != null && !old.isDead()) {
            old.remove();
        }
    }

    private void showDisplayToJavaViewers(ItemDisplay display) {
        if (display == null || !display.isValid() || display.isDead() || !plugin.isEnabled()) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId())) {
                viewer.showEntity(plugin, display);
            }
        }
    }

    private void revealAllActiveToJavaPlayer(Player javaViewer) {
        if (javaViewer == null || !javaViewer.isOnline() || !plugin.isEnabled()) return;
        if (ResourcePackTracker.isBedrockPlayer(javaViewer.getUniqueId())) return;
        if (passengerBridge != null) {
            passengerBridge.trackJavaViewer(javaViewer);
        }
        for (ItemDisplay d : wingDisplays.values()) {
            if (d != null && d.isValid() && !d.isDead()) {
                javaViewer.showEntity(plugin, d);
            }
        }
        for (ItemDisplay d : headDisplays.values()) {
            if (d != null && d.isValid() && !d.isDead()) {
                javaViewer.showEntity(plugin, d);
            }
        }
        if (isClientSidePassengerActive()) {
            for (Player owner : Bukkit.getOnlinePlayers()) {
                passengerBridge.sendCurrentMountToViewer(owner, javaViewer);
            }
        }
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm != null) {
            for (Player owner : Bukkit.getOnlinePlayers()) {
                CosmeticItem skin = cm.getActiveCosmeticItem(owner.getUniqueId(), CosmeticType.ARMOR_SKIN);
                if (skin != null && skin.getEquipmentAssetId() != null) {
                    sendVirtualArmorToViewer(owner, javaViewer, skin.getEquipmentAssetId());
                }
            }
        }
    }

    public void refreshPlayer(Player player, CosmeticItem wings, CosmeticItem head) {
        if (player == null || !player.isOnline() || !plugin.isEnabled()) return;
        playerEntityIds.put(player.getUniqueId(), player.getEntityId());
        if (isHmcActive()) {
            detachAll(player.getUniqueId());
            CosmeticsManager cm = plugin.getCosmeticsManager();
            if (cm != null) {
                hmcBridge.syncSlot(player, CosmeticType.WINGS, cm);
                hmcBridge.syncSlot(player, CosmeticType.HEAD, cm);
            }
            return;
        }
        if (shouldHide(player)) {
            detachAll(player.getUniqueId());
            return;
        }
        boolean mounted = isClientSidePassengerActive();
        updateSlotDisplay(player, wingDisplays, wingItemIds, wings, computeWingLocation(player, mounted), true, mounted);
        // Opsi 3 fallback: render HEAD directly in player's HEAD equipment slot (zero lagging ItemDisplay!)
        removeOne(headDisplays, headItemIds, player.getUniqueId());
        refreshFallbackHeadSlot(player, head);
        if (mounted) {
            broadcastMountState(player);
        }
    }

    private void refreshFallbackHeadSlot(Player owner, CosmeticItem head) {
        if (owner == null || !owner.isOnline() || ResourcePackTracker.isBedrockPlayer(owner.getUniqueId())) return;
        ItemStack real = owner.getInventory().getItem(EquipmentSlot.HEAD);
        if (real != null && !real.getType().isAir()) return;
        ItemStack display = (head != null && head.getCustomModelData() > 0) ? createCosmeticDisplayItem(head) : new ItemStack(Material.AIR);
        for (Player viewer : owner.getWorld().getPlayers()) {
            if (!viewer.isOnline() || viewer.getUniqueId().equals(owner.getUniqueId())) continue;
            if (ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId())) continue;
            try {
                viewer.sendEquipmentChange(owner, EquipmentSlot.HEAD, display);
            } catch (Throwable ignored) {}
        }
        if (passengerBridge != null && passengerBridge.isActive() && !openInventoryPlayers.contains(owner.getUniqueId())) {
            passengerBridge.sendSelfVirtualArmorSlot(owner, 5, display);
        }
    }

    private boolean shouldHide(Player player) {
        if (!player.isValid() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
            return true;
        }
        if (player.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
            return true;
        }
        return plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(player);
    }

    private void updateSlotDisplay(Player player,
                                   Map<UUID, ItemDisplay> map,
                                   Map<UUID, String> idMap,
                                   CosmeticItem item,
                                   Location loc,
                                   boolean isWing,
                                   boolean mounted) {
        if (item == null || item.getCustomModelData() <= 0) {
            removeOne(map, idMap, player.getUniqueId());
            return;
        }
        CosmeticCalibration cal = getCalibration(item);
        boolean sneaking = player.isSneaking();
        float yTrans = mounted ? computeMountedYTranslation(isWing, cal.yAdjust(), sneaking) : cal.yAdjust();
        Transformation tx = new Transformation(
                new Vector3f(0f, yTrans, 0f),
                new Quaternionf(),
                new Vector3f(cal.scale(), cal.scale(), cal.scale()),
                new Quaternionf()
        );

        ItemStack stack = createCosmeticDisplayItem(item);
        ItemDisplay existing = map.get(player.getUniqueId());
        if (existing != null && existing.isValid() && !existing.isDead() && existing.getWorld().equals(player.getWorld())) {
            String prevId = idMap.get(player.getUniqueId());
            if (!item.getId().equals(prevId)) {
                existing.setItemStack(stack);
                existing.setTransformation(tx);
                idMap.put(player.getUniqueId(), item.getId());
            }
            showDisplayToJavaViewers(existing);
            return;
        }
        removeOne(map, idMap, player.getUniqueId());
        ItemDisplay spawned = player.getWorld().spawn(loc, ItemDisplay.class, entity -> {
            entity.setVisibleByDefault(false);
            entity.setItemStack(stack);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
            entity.setBillboard(Display.Billboard.FIXED);
            // 2-tick smooth yaw/transform interpolation keeps wings glued cleanly while turning/running
            entity.setTeleportDuration(2);
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(2);
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(0.85f);
            entity.setPersistent(false);
            entity.setTransformation(tx);
        });
        showDisplayToJavaViewers(spawned);
        map.put(player.getUniqueId(), spawned);
        idMap.put(player.getUniqueId(), item.getId());
    }

    private void broadcastMountState(Player owner) {
        if (!isClientSidePassengerActive() || owner == null || !owner.isOnline()) return;
        ItemDisplay w = wingDisplays.get(owner.getUniqueId());
        ItemDisplay h = headDisplays.get(owner.getUniqueId());
        boolean hasW = w != null && w.isValid() && !w.isDead();
        boolean hasH = h != null && h.isValid() && !h.isDead();

        if (!hasW && !hasH) {
            passengerBridge.clearMountedCosmetics(owner);
            return;
        }
        int[] ids;
        if (hasW && hasH) {
            ids = new int[]{w.getEntityId(), h.getEntityId()};
        } else if (hasW) {
            ids = new int[]{w.getEntityId()};
        } else {
            ids = new int[]{h.getEntityId()};
        }
        passengerBridge.setMountedCosmetics(owner, ids);
    }

    public static ItemStack createCosmeticDisplayItem(CosmeticItem item) {
        ItemStack stack = new ItemStack(item.getIcon() != null ? item.getIcon() : Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && item.getCustomModelData() > 0) {
            meta.setCustomModelData(item.getCustomModelData());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private Location computeWingLocation(Player player, boolean mounted) {
        Location loc = player.getLocation().clone();
        float bodyYaw = player.getBodyYaw();
        if (!mounted) {
            loc.add(0.0, computeWingYOffset(player.isSneaking()), 0.0);
        }
        loc.setYaw(bodyYaw);
        loc.setPitch(0f);
        return loc;
    }

    private Location computeHeadLocation(Player player, boolean mounted) {
        Location loc = player.getLocation().clone();
        if (!mounted) {
            loc.add(0.0, computeHeadYOffset(player.isSneaking()), 0.0);
        }
        loc.setYaw(loc.getYaw());
        loc.setPitch(loc.getPitch() * 0.55f);
        return loc;
    }

    @EventHandler
    public void onServerTickEnd(ServerTickEndEvent event) {
        if (!plugin.isEnabled()) return;
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm == null) return;

        tickCounter++;
        if (isHmcActive()) {
            // HMCCosmetics renders all 3D wings, heads & armor skins; Core only drives wing-flap VFX!
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (cm.getActiveCosmeticItem(player.getUniqueId(), CosmeticType.WINGS) != null && !shouldHide(player)) {
                    checkWingFlap(player);
                }
            }
            return;
        }
        boolean periodicMountSync = (tickCounter % MOUNT_REFRESH_INTERVAL_TICKS) == 0;
        boolean mounted = isClientSidePassengerActive();

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            playerEntityIds.put(uuid, player.getEntityId());
            if (shouldHide(player)) {
                detachAll(uuid);
                continue;
            }
            CosmeticItem wings = cm.getActiveCosmeticItem(uuid, CosmeticType.WINGS);
            CosmeticItem head = cm.getActiveCosmeticItem(uuid, CosmeticType.HEAD);
            boolean sneaking = player.isSneaking();
            Boolean prevSneak = lastSneakState.put(uuid, sneaking);
            boolean sneakChanged = prevSneak != null && prevSneak != sneaking;

            boolean needsRemount = false;
            if (wings != null) {
                if (syncDisplay(player, wingDisplays, wingItemIds, wings, computeWingLocation(player, mounted), true, mounted, sneakChanged)) {
                    needsRemount = true;
                }
                checkWingFlap(player);
            } else if (wingDisplays.containsKey(uuid)) {
                removeOne(wingDisplays, wingItemIds, uuid);
                needsRemount = true;
            }

            if (headDisplays.containsKey(uuid)) {
                removeOne(headDisplays, headItemIds, uuid);
                needsRemount = true;
            }

            if (mounted && (needsRemount || (periodicMountSync && (wings != null || head != null)))) {
                broadcastMountState(player);
            }
        }
    }

    /**
     * Synchronizes display position & rotation. Returns true when display was newly spawned or
     * chunk-teleported and requires a client-side SET_PASSENGERS re-attachment packet.
     */
    private boolean syncDisplay(Player player,
                                Map<UUID, ItemDisplay> map,
                                Map<UUID, String> idMap,
                                CosmeticItem item,
                                Location target,
                                boolean isWing,
                                boolean mounted,
                                boolean sneakChanged) {
        ItemDisplay display = map.get(player.getUniqueId());
        if (display == null || !display.isValid() || display.isDead()
                || !display.getWorld().equals(target.getWorld())
                || display.getLocation().distanceSquared(target) > RESPAWN_JUMP_SQ) {
            updateSlotDisplay(player, map, idMap, item, target, isWing, mounted);
            return true;
        }
        if (mounted) {
            // Smoothly lock rotation to body/head yaw and dynamically shift Y on crouch without detaching
            display.setRotation(target.getYaw(), target.getPitch());
            if (sneakChanged) {
                CosmeticCalibration cal = getCalibration(item);
                float yTrans = computeMountedYTranslation(isWing, cal.yAdjust(), player.isSneaking());
                display.setInterpolationDelay(0);
                display.setInterpolationDuration(2);
                display.setTransformation(new Transformation(
                        new Vector3f(0f, yTrans, 0f),
                        new Quaternionf(),
                        new Vector3f(cal.scale(), cal.scale(), cal.scale()),
                        new Quaternionf()
                ));
            }
            if (display.getLocation().distanceSquared(target) > CHUNK_SYNC_SQ) {
                display.teleport(target);
                return true;
            }
            return false;
        }
        display.teleport(target);
        return false;
    }

    private void checkWingFlap(Player player) {
        if (!player.isGliding() && (player.isOnGround() || player.getVelocity().getY() < 0.32)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < flapCooldowns.getOrDefault(player.getUniqueId(), 0L)) {
            return;
        }
        flapCooldowns.put(player.getUniqueId(), now + FLAP_COOLDOWN_MS);
        VfxDisplayManager vfx = plugin.getVfxDisplayManager();
        if (vfx != null) {
            vfx.spawnBillboardVfx(player.getLocation().add(0, 1.1, 0), VfxModel.SPARKLE_BURST, 1.15f, 12, Display.Billboard.CENTER);
            vfx.playLayeredSound(player.getLocation(), "littleroom_oathbreaker:flap", Sound.ENTITY_ENDER_DRAGON_FLAP, 0.35f, 1.1f);
        }
    }

    /**
     * Applies (or clears if assetId == null) a native Minecraft 1.21.4-26.4 custom Armor Skin
     * onto the player's currently equipped armor pieces WITHOUT modifying stats or enchantments!
     */
    @SuppressWarnings("UnstableApiUsage")
    public int applyArmorSkin(Player player, String assetId) {
        if (player == null) return 0;
        if (isHmcActive()) {
            CosmeticsManager cm = plugin.getCosmeticsManager();
            if (cm != null) {
                hmcBridge.syncSlot(player, CosmeticType.ARMOR_SKIN, cm);
                hmcBridge.syncSlot(player, CosmeticType.HEAD, cm);
            }
            return 0;
        }
        int modified = 0;
        EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : armorSlots) {
            ItemStack piece = player.getInventory().getItem(slot);
            if (piece == null || piece.getType().isAir()) continue;
            if (!isArmorMaterial(piece.getType())) continue;

            if (assetId == null || assetId.isBlank()) {
                piece.resetData(DataComponentTypes.EQUIPPABLE);
            } else {
                Equippable eq = Equippable.equippable(slot)
                        .assetId(Key.key("apexsions", assetId.toLowerCase(Locale.ROOT)))
                        .build();
                piece.setData(DataComponentTypes.EQUIPPABLE, eq);
            }
            player.getInventory().setItem(slot, piece);
            modified++;
        }

        // Also broadcast packet-only virtual armor overlay for EMPTY armor slots so Skin Armor is
        // immediately visible in 3rd-person & to nearby Java players even when unarmored in Lobby!
        refreshVirtualArmorOverlay(player, assetId);
        return modified;
    }

    @SuppressWarnings("UnstableApiUsage")
    private ItemStack createVirtualArmorPiece(EquipmentSlot slot, String assetId) {
        Material baseMat = switch (slot) {
            case HEAD -> Material.IRON_HELMET;
            case CHEST -> Material.IRON_CHESTPLATE;
            case LEGS -> Material.IRON_LEGGINGS;
            case FEET -> Material.IRON_BOOTS;
            default -> Material.IRON_CHESTPLATE;
        };
        ItemStack stack = new ItemStack(baseMat);
        Equippable eq = Equippable.equippable(slot)
                .assetId(Key.key("apexsions", assetId.toLowerCase(Locale.ROOT)))
                .build();
        stack.setData(DataComponentTypes.EQUIPPABLE, eq);
        return stack;
    }

    public void refreshVirtualArmorOverlay(Player owner, String assetId) {
        if (owner == null || !owner.isOnline() || !plugin.isEnabled()) return;
        for (Player viewer : owner.getWorld().getPlayers()) {
            if (!viewer.isOnline() || viewer.getUniqueId().equals(owner.getUniqueId())) continue;
            if (ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId())) continue;
            sendVirtualArmorToViewer(owner, viewer, assetId);
        }
        refreshSelfVirtualArmor(owner, assetId);
    }

    private void sendVirtualArmorToViewer(Player owner, Player javaViewer, String assetId) {
        if (owner == null || javaViewer == null || !javaViewer.isOnline()) return;
        if (ResourcePackTracker.isBedrockPlayer(javaViewer.getUniqueId())) return;
        if (owner.getUniqueId().equals(javaViewer.getUniqueId())) return;

        Map<EquipmentSlot, ItemStack> equipMap = new java.util.EnumMap<>(EquipmentSlot.class);
        boolean has3dHead = headDisplays.containsKey(owner.getUniqueId());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack real = owner.getInventory().getItem(slot);
            boolean empty = (real == null || real.getType().isAir());
            if (assetId != null && !assetId.isBlank() && empty) {
                if (slot == EquipmentSlot.HEAD && has3dHead) {
                    equipMap.put(slot, new ItemStack(Material.AIR));
                } else {
                    equipMap.put(slot, createVirtualArmorPiece(slot, assetId));
                }
            } else {
                equipMap.put(slot, real != null ? real : new ItemStack(Material.AIR));
            }
        }
        try {
            javaViewer.sendEquipmentChange(owner, equipMap);
        } catch (Throwable ignored) {}
    }

    private void refreshSelfVirtualArmor(Player owner, String assetId) {
        if (owner == null || !owner.isOnline()) return;
        if (ResourcePackTracker.isBedrockPlayer(owner.getUniqueId())) return;
        if (assetId == null || assetId.isBlank() || openInventoryPlayers.contains(owner.getUniqueId())) {
            owner.updateInventory();
            return;
        }
        if (passengerBridge == null || !passengerBridge.isActive()) return;
        boolean has3dHead = headDisplays.containsKey(owner.getUniqueId());
        // Vanilla player container slot IDs: 5=HEAD, 6=CHEST, 7=LEGS, 8=FEET
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int[] containerSlots = {5, 6, 7, 8};
        for (int i = 0; i < slots.length; i++) {
            ItemStack real = owner.getInventory().getItem(slots[i]);
            if (real == null || real.getType().isAir()) {
                if (slots[i] == EquipmentSlot.HEAD && has3dHead) continue;
                passengerBridge.sendSelfVirtualArmorSlot(owner, containerSlots[i], createVirtualArmorPiece(slots[i], assetId));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(com.destroystokyo.paper.event.player.PlayerArmorChangeEvent event) {
        Player player = event.getPlayer();
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm == null) return;
        CosmeticItem activeSkin = cm.getActiveCosmeticItem(player.getUniqueId(), CosmeticType.ARMOR_SKIN);
        if (activeSkin == null || activeSkin.getEquipmentAssetId() == null) return;
        String assetId = activeSkin.getEquipmentAssetId();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                applyArmorSkin(player, assetId);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryOpen(org.bukkit.event.inventory.InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        openInventoryPlayers.add(player.getUniqueId());
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm != null && cm.getActiveCosmeticItem(player.getUniqueId(), CosmeticType.ARMOR_SKIN) != null) {
            player.updateInventory();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        openInventoryPlayers.remove(player.getUniqueId());
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm == null) return;
        CosmeticItem skin = cm.getActiveCosmeticItem(player.getUniqueId(), CosmeticType.ARMOR_SKIN);
        if (skin != null && skin.getEquipmentAssetId() != null) {
            String assetId = skin.getEquipmentAssetId();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && !openInventoryPlayers.contains(player.getUniqueId())) {
                    refreshVirtualArmorOverlay(player, assetId);
                }
            }, 2L);
        }
    }

    public static boolean isArmorMaterial(Material mat) {
        String name = mat.name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (passengerBridge != null) {
            passengerBridge.trackJavaViewer(event.getPlayer());
        }
        playerEntityIds.put(event.getPlayer().getUniqueId(), event.getPlayer().getEntityId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player p = event.getPlayer();
            if (!p.isOnline() || plugin.getCosmeticsManager() == null) return;
            revealAllActiveToJavaPlayer(p);
            refreshPlayer(p,
                    plugin.getCosmeticsManager().getActiveCosmeticItem(p.getUniqueId(), CosmeticType.WINGS),
                    plugin.getCosmeticsManager().getActiveCosmeticItem(p.getUniqueId(), CosmeticType.HEAD));
            CosmeticItem skin = plugin.getCosmeticsManager().getActiveCosmeticItem(p.getUniqueId(), CosmeticType.ARMOR_SKIN);
            if (skin != null && skin.getEquipmentAssetId() != null) {
                applyArmorSkin(p, skin.getEquipmentAssetId());
            }
            if (isHmcActive()) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (p.isOnline() && plugin.getCosmeticsManager() != null) {
                        hmcBridge.syncPlayerFromCore(p, plugin.getCosmeticsManager());
                    }
                }, 15L);
            }
        }, 15L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        detachAll(uuid);
        if (passengerBridge != null) {
            passengerBridge.untrackViewer(uuid);
        }
        playerEntityIds.remove(uuid);
        lastSneakState.remove(uuid);
        openInventoryPlayers.remove(uuid);
        flapCooldowns.remove(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null || event.getFrom().getWorld() != event.getTo().getWorld()
                || event.getFrom().distanceSquared(event.getTo()) > RESPAWN_JUMP_SQ) {
            detachAll(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        detachAll(event.getPlayer().getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> revealAllActiveToJavaPlayer(event.getPlayer()), 5L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        detachAll(event.getPlayer().getUniqueId());
    }
}
