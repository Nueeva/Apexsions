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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Paper 26.2/26.3 Safe 3D Wearable Cosmetics Renderer (Wings, Capes, Crowns, Horns, Orbiting Planet Halo)
 * + Native 1.21.4+ Equippable Custom Armor Skin Applier (ZERO OptiFine!).
 *
 * CRITICAL INVARIANTS:
 * 1. NEVER calls player.addPassenger(display) — Paper rejects Entity#teleport whenever a player
 *    has passengers (breaking /lobby, /home, /warp, /rtp, /mvtp).
 * 2. Bedrock Zero-Glitch Isolation: ALL cosmetic ItemDisplays spawn with setVisibleByDefault(false)
 *    and call viewer.showEntity(plugin, display) strictly for Java viewers — Bedrock players NEVER
 *    see giant floating sheets of paper stuck to heads or backs!
 */
public class CosmeticDisplayManager implements Listener {

    private static final double RESPAWN_JUMP_SQ = 256.0; // 16 blocks
    private static final long FLAP_COOLDOWN_MS = 1500L;

    private final ApexsionsCorePlugin plugin;
    private final Map<UUID, ItemDisplay> wingDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, ItemDisplay> headDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, Long> flapCooldowns = new ConcurrentHashMap<>();

    public CosmeticDisplayManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public static double computeWingYOffset(boolean sneaking) {
        return sneaking ? 1.15 : 1.42;
    }

    public static double computeHeadYOffset(boolean sneaking) {
        return sneaking ? 1.25 : 1.55;
    }

    public void stop() {
        removeAll(wingDisplays);
        removeAll(headDisplays);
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
        removeOne(wingDisplays, uuid);
        removeOne(headDisplays, uuid);
    }

    private void removeOne(Map<UUID, ItemDisplay> map, UUID uuid) {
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
    }

    public void refreshPlayer(Player player, CosmeticItem wings, CosmeticItem head) {
        if (player == null || !player.isOnline() || !plugin.isEnabled()) return;
        if (shouldHide(player)) {
            detachAll(player.getUniqueId());
            return;
        }
        updateSlotDisplay(player, wingDisplays, wings, computeWingLocation(player), 1.0f, true);
        updateSlotDisplay(player, headDisplays, head, computeHeadLocation(player), 1.0f, false);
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

    private void updateSlotDisplay(Player player, Map<UUID, ItemDisplay> map, CosmeticItem item, Location loc, float scale, boolean isWing) {
        if (item == null || item.getCustomModelData() <= 0) {
            removeOne(map, player.getUniqueId());
            return;
        }
        ItemStack stack = createCosmeticDisplayItem(item);
        ItemDisplay existing = map.get(player.getUniqueId());
        if (existing != null && existing.isValid() && !existing.isDead() && existing.getWorld().equals(player.getWorld())) {
            existing.setItemStack(stack);
            showDisplayToJavaViewers(existing);
            return;
        }
        removeOne(map, player.getUniqueId());
        ItemDisplay spawned = player.getWorld().spawn(loc, ItemDisplay.class, entity -> {
            entity.setVisibleByDefault(false);
            entity.setItemStack(stack);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setTeleportDuration(1);
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(2);
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(0.75f);
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        });
        showDisplayToJavaViewers(spawned);
        map.put(player.getUniqueId(), spawned);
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

    private Location computeWingLocation(Player player) {
        Location loc = player.getLocation().clone();
        float bodyYaw = loc.getYaw();
        loc.add(0.0, computeWingYOffset(player.isSneaking()), 0.0);
        loc.setYaw(bodyYaw);
        loc.setPitch(0f);
        return loc;
    }

    private Location computeHeadLocation(Player player) {
        Location loc = player.getLocation().clone();
        loc.add(0.0, computeHeadYOffset(player.isSneaking()), 0.0);
        loc.setYaw(loc.getYaw());
        loc.setPitch(loc.getPitch() * 0.45f);
        return loc;
    }

    @EventHandler
    public void onServerTickEnd(ServerTickEndEvent event) {
        if (!plugin.isEnabled()) return;
        CosmeticsManager cm = plugin.getCosmeticsManager();
        if (cm == null) return;

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            if (shouldHide(player)) {
                detachAll(uuid);
                continue;
            }
            CosmeticItem wings = cm.getActiveCosmeticItem(uuid, CosmeticType.WINGS);
            CosmeticItem head = cm.getActiveCosmeticItem(uuid, CosmeticType.HEAD);

            if (wings != null) {
                syncDisplay(player, wingDisplays, wings, computeWingLocation(player), true);
                checkWingFlap(player);
            } else {
                removeOne(wingDisplays, uuid);
            }

            if (head != null) {
                syncDisplay(player, headDisplays, head, computeHeadLocation(player), false);
            } else {
                removeOne(headDisplays, uuid);
            }
        }
    }

    private void syncDisplay(Player player, Map<UUID, ItemDisplay> map, CosmeticItem item, Location target, boolean isWing) {
        ItemDisplay display = map.get(player.getUniqueId());
        if (display == null || !display.isValid() || display.isDead()
                || !display.getWorld().equals(target.getWorld())
                || display.getLocation().distanceSquared(target) > RESPAWN_JUMP_SQ) {
            updateSlotDisplay(player, map, item, target, 1.0f, isWing);
            return;
        }
        display.teleport(target);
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
                        .assetId(Key.key("apexsions", assetId.toLowerCase()))
                        .build();
                piece.setData(DataComponentTypes.EQUIPPABLE, eq);
            }
            player.getInventory().setItem(slot, piece);
            modified++;
        }
        return modified;
    }

    public static boolean isArmorMaterial(Material mat) {
        String name = mat.name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player p = event.getPlayer();
            if (!p.isOnline() || plugin.getCosmeticsManager() == null) return;
            revealAllActiveToJavaPlayer(p);
            refreshPlayer(p,
                    plugin.getCosmeticsManager().getActiveCosmeticItem(p.getUniqueId(), CosmeticType.WINGS),
                    plugin.getCosmeticsManager().getActiveCosmeticItem(p.getUniqueId(), CosmeticType.HEAD));
        }, 15L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        detachAll(event.getPlayer().getUniqueId());
        flapCooldowns.remove(event.getPlayer().getUniqueId());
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
