package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.PlayerFishingStats;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages animated 3D Fisch-style Cosmetic Bobbers (ItemDisplay entities) floating
 * smoothly atop active FishHooks — including spinning Black Hole Singularities,
 * Sakura Lanterns, Golden Ducks, Royal Crowns, and rod-matched bobbers.
 *
 * Strictly non-persistent (never saved to chunks) and safely cleaned up on cancel/disable.
 */
public class FishingBobberService {

    private static final Particle.DustOptions DUST_BLACKHOLE_PURPLE = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 0.72f);
    private static final Particle.DustOptions DUST_BLACKHOLE_ORANGE = new Particle.DustOptions(Color.fromRGB(249, 115, 22), 0.68f);
    private static final Particle.DustOptions DUST_GOLD = new Particle.DustOptions(Color.fromRGB(245, 197, 66), 0.85f);
    private static final Particle.DustOptions DUST_AQUA = new Particle.DustOptions(Color.fromRGB(34, 211, 238), 0.85f);
    private static final Particle.DustOptions DUST_SAKURA = new Particle.DustOptions(Color.fromRGB(244, 114, 182), 0.85f);
    private static final Particle.DustOptions DUST_GHOST = new Particle.DustOptions(Color.fromRGB(217, 70, 239), 0.85f);
    private static final Particle.DustOptions DUST_FROST = new Particle.DustOptions(Color.fromRGB(125, 211, 252), 0.85f);
    private static final double BASE_FLOAT_Y_OFFSET = 0.14;

    private final ApexsionsFishing plugin;
    private final Map<UUID, ActiveBobber> activeBobbers = new ConcurrentHashMap<>();
    private final Map<UUID, Long> spawnGenerations = new ConcurrentHashMap<>();
    private final AtomicLong generationSeq = new AtomicLong(0L);
    private BukkitTask tickerTask;
    private long tickCounter = 0L;

    private static final class ActiveBobber {
        final UUID playerUuid;
        final FishHook hook;
        final ItemDisplay display;
        final BobberCosmetic cosmetic;
        float yawDeg;

        ActiveBobber(UUID playerUuid, FishHook hook, ItemDisplay display, BobberCosmetic cosmetic) {
            this.playerUuid = playerUuid;
            this.hook = hook;
            this.display = display;
            this.cosmetic = cosmetic;
            this.yawDeg = 0f;
        }
    }

    public FishingBobberService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public void startTicker() {
        stopTicker();
        if (!plugin.isEnabled()) return;
        this.tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 2L, 2L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
    }

    public @NotNull BobberCosmetic resolveEffectiveBobber(@NotNull Player player, @Nullable ItemStack rod) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        String selected = stats.getSelectedBobber();
        if (selected != null && !selected.equalsIgnoreCase(BobberCosmetic.MODE_AUTO)) {
            BobberCosmetic custom = BobberCosmetic.fromId(selected);
            if (custom != null && custom.isUnlockedFor(player, stats)) {
                return custom;
            }
        }
        String rodId = null;
        if (rod != null && rod.hasItemMeta() && rod.getItemMeta() != null) {
            rodId = rod.getItemMeta().getPersistentDataContainer()
                    .get(plugin.getRodManager().keyRodId, PersistentDataType.STRING);
        }
        return BobberCosmetic.forRodId(rodId);
    }

    public void attachBobber(@NotNull Player player, @Nullable FishHook hook, @Nullable ItemStack rod) {
        UUID uuid = player.getUniqueId();
        long gen = generationSeq.incrementAndGet();
        spawnGenerations.put(uuid, gen);
        removeActiveDisplayOnly(uuid);

        if (hook == null || hook.isDead() || hook.getWorld() == null) return;

        BobberCosmetic cosmetic = resolveEffectiveBobber(player, rod);

        // During Paper PlayerFishEvent (State.FISHING), the FishHook has not yet been added
        // to the world (addFreshEntity runs after the event returns), so hook.isValid() is false.
        // Defer 1 tick when !hook.isValid() so cancelled casts never spawn orphaned displays and
        // valid casts always mount the 3D cosmetic bobber cleanly.
        if (hook.isValid()) {
            spawnBobberNow(player, hook, cosmetic, gen);
        } else if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, () -> spawnBobberNow(player, hook, cosmetic, gen));
        }
    }

    public void refreshActiveBobber(@NotNull Player player) {
        ActiveBobber active = activeBobbers.get(player.getUniqueId());
        if (active == null || !active.hook.isValid() || active.hook.isDead()) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType() != org.bukkit.Material.FISHING_ROD) {
            held = player.getInventory().getItemInOffHand();
        }
        attachBobber(player, active.hook, held);
    }

    public boolean hasActiveBobber(@NotNull UUID playerUuid) {
        ActiveBobber active = activeBobbers.get(playerUuid);
        return active != null && active.display != null && active.display.isValid();
    }

    public static boolean isBedrockViewer(@Nullable Player player) {
        if (player == null) return false;
        String name = player.getName();
        if (name != null && name.startsWith(".")) {
            return true;
        }
        UUID uuid = player.getUniqueId();
        if (uuid != null && uuid.getMostSignificantBits() == 0L) {
            return true;
        }
        if (uuid != null) {
            try {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Object api = apiClass.getMethod("getInstance").invoke(null);
                if (api != null) {
                    Boolean res = (Boolean) apiClass.getMethod("isFloodgatePlayer", UUID.class).invoke(api, uuid);
                    if (Boolean.TRUE.equals(res)) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    private void showDisplayToJavaViewers(@Nullable ItemDisplay display) {
        if (display == null || !display.isValid() || display.isDead() || !plugin.isEnabled() || Bukkit.getServer() == null) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer != null && viewer.isOnline() && !isBedrockViewer(viewer)) {
                try {
                    viewer.showEntity(plugin, display);
                } catch (Throwable ignored) {}
            }
        }
    }

    public void revealAllActiveToJavaPlayer(@Nullable Player javaViewer) {
        if (javaViewer == null || !javaViewer.isOnline() || !plugin.isEnabled() || isBedrockViewer(javaViewer)) {
            return;
        }
        for (ActiveBobber ab : activeBobbers.values()) {
            if (ab.display != null && ab.display.isValid() && !ab.display.isDead()) {
                try {
                    javaViewer.showEntity(plugin, ab.display);
                } catch (Throwable ignored) {}
            }
        }
    }

    public static void applyBaseBobberDisplaySettings(@NotNull ItemDisplay entity, @NotNull BobberCosmetic cosmetic) {
        // Bedrock Zero-Glitch Isolation: hide 3D clay_ball ItemDisplay by default and reveal strictly to Java RP viewers.
        // Bedrock/Geyser players keep clean native fishing hook + full RGB bobber particles & sounds!
        entity.setVisibleByDefault(false);
        entity.setPersistent(false);
        entity.setInvulnerable(true);
        entity.setGravity(false);
        entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        entity.setBillboard(Display.Billboard.FIXED);
        entity.setTeleportDuration(2);
        entity.setInterpolationDuration(2);
        entity.setViewRange(2.4f);
        entity.setShadowRadius(0.0f);
        entity.setShadowStrength(0.0f);
        if (cosmetic.isEmissiveGlow()) {
            entity.setBrightness(new Display.Brightness(15, 15));
        }
        float s = resolveDisplayScale(cosmetic);
        entity.setTransformation(new Transformation(
                new Vector3f(0f, 0f, 0f),
                new Quaternionf(),
                new Vector3f(s, s, s),
                new Quaternionf()
        ));
    }

    private void spawnBobberNow(@NotNull Player player, @NotNull FishHook hook,
                                @NotNull BobberCosmetic cosmetic, long expectedGen) {
        UUID uuid = player.getUniqueId();
        Long currentGen = spawnGenerations.get(uuid);
        if (currentGen == null || currentGen != expectedGen) {
            return;
        }
        if (!player.isOnline()) {
            return;
        }
        FishHook liveHook = hook;
        if (!liveHook.isValid() || liveHook.isDead()) {
            FishHook fallback = player.getFishHook();
            if (fallback != null && fallback.isValid() && !fallback.isDead()) {
                liveHook = fallback;
            } else {
                return;
            }
        }
        if (liveHook.getWorld() == null) {
            return;
        }

        removeActiveDisplayOnly(uuid);
        Location spawnLoc = liveHook.getLocation().clone().add(0.0, BASE_FLOAT_Y_OFFSET, 0.0);

        try {
            ItemDisplay display = liveHook.getWorld().spawn(spawnLoc, ItemDisplay.class, entity -> {
                applyBaseBobberDisplaySettings(entity, cosmetic);
                entity.setItemStack(createBobberDisplayItem(cosmetic));
            });
            showDisplayToJavaViewers(display);
            ActiveBobber ab = new ActiveBobber(uuid, liveHook, display, cosmetic);
            activeBobbers.put(uuid, ab);
            emitAmbientParticles(ab, spawnLoc);
        } catch (Throwable ex) {
            if (plugin.getLogger() != null) {
                plugin.getLogger().warning("Gagal spawn 3D Bobber (" + cosmetic.getId() + ") untuk "
                        + player.getName() + ": " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }
        }
    }

    public static float resolveDisplayScale(@NotNull BobberCosmetic cosmetic) {
        return switch (cosmetic) {
            case BLACK_HOLE -> 0.66f;
            case ROYAL_CROWN, SAKURA_LANTERN, GHOST_LANTERN, FROST_STAR, HALO_PEARL -> 0.68f;
            default -> 0.65f;
        };
    }

    public void onBiteBurst(@NotNull Player player) {
        ActiveBobber active = activeBobbers.get(player.getUniqueId());
        if (active == null || !active.hook.isValid()) return;
        Location loc = active.hook.getLocation().clone().add(0.0, BASE_FLOAT_Y_OFFSET, 0.0);
        World w = loc.getWorld();
        if (w == null) return;

        switch (active.cosmetic) {
            case BLACK_HOLE -> {
                w.spawnParticle(Particle.REVERSE_PORTAL, loc, 28, 0.40, 0.25, 0.40, 0.14);
                w.spawnParticle(Particle.PORTAL, loc, 18, 0.35, 0.20, 0.35, 0.12);
                w.spawnParticle(Particle.DUST, loc, 14, 0.32, 0.18, 0.32, 0.0, DUST_BLACKHOLE_ORANGE);
                w.spawnParticle(Particle.DUST, loc, 14, 0.36, 0.18, 0.36, 0.0, DUST_BLACKHOLE_PURPLE);
                w.spawnParticle(Particle.END_ROD, loc, 8, 0.22, 0.28, 0.22, 0.05);
                player.playSound(loc, "minecraft:entity.enderman.teleport", 0.50f, 1.45f);
            }
            case ROYAL_CROWN -> {
                w.spawnParticle(Particle.DUST, loc, 16, 0.28, 0.18, 0.28, 0.0, DUST_GOLD);
                w.spawnParticle(Particle.WAX_ON, loc, 12, 0.28, 0.20, 0.28, 0.04);
                w.spawnParticle(Particle.END_ROD, loc, 6, 0.20, 0.22, 0.20, 0.04);
            }
            case SAKURA_LANTERN -> {
                w.spawnParticle(Particle.CHERRY_LEAVES, loc, 18, 0.35, 0.22, 0.35, 0.04);
                w.spawnParticle(Particle.DUST, loc, 12, 0.26, 0.18, 0.26, 0.0, DUST_SAKURA);
                w.spawnParticle(Particle.FLAME, loc, 8, 0.14, 0.14, 0.14, 0.03);
            }
            case GHOST_LANTERN -> {
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 18, 0.28, 0.22, 0.28, 0.05);
                w.spawnParticle(Particle.WITCH, loc, 14, 0.26, 0.20, 0.26, 0.02);
                w.spawnParticle(Particle.DUST, loc, 10, 0.24, 0.16, 0.24, 0.0, DUST_GHOST);
            }
            case FROST_STAR -> {
                w.spawnParticle(Particle.SNOWFLAKE, loc, 20, 0.32, 0.25, 0.32, 0.05);
                w.spawnParticle(Particle.DUST, loc, 12, 0.26, 0.18, 0.26, 0.0, DUST_FROST);
                w.spawnParticle(Particle.END_ROD, loc, 8, 0.22, 0.22, 0.22, 0.04);
            }
            case HALO_PEARL -> {
                w.spawnParticle(Particle.END_ROD, loc, 16, 0.26, 0.24, 0.26, 0.05);
                w.spawnParticle(Particle.DUST, loc, 12, 0.26, 0.16, 0.26, 0.0, DUST_GOLD);
            }
            default -> {
                w.spawnParticle(Particle.SPLASH, loc, 18, 0.28, 0.16, 0.28, 0.12);
                w.spawnParticle(Particle.BUBBLE_POP, loc, 12, 0.25, 0.16, 0.25, 0.05);
                w.spawnParticle(Particle.DUST, loc, 8, 0.22, 0.14, 0.22, 0.0, DUST_AQUA);
            }
        }
    }

    public void removeBobber(@NotNull UUID playerUuid) {
        spawnGenerations.put(playerUuid, generationSeq.incrementAndGet());
        removeActiveDisplayOnly(playerUuid);
    }

    private void removeActiveDisplayOnly(@NotNull UUID playerUuid) {
        ActiveBobber removed = activeBobbers.remove(playerUuid);
        if (removed != null && removed.display != null && removed.display.isValid()) {
            try {
                removed.display.remove();
            } catch (Throwable ignored) {}
        }
    }

    public void shutdownSync() {
        stopTicker();
        spawnGenerations.clear();
        for (ActiveBobber active : activeBobbers.values()) {
            if (active.display != null && active.display.isValid()) {
                try {
                    active.display.remove();
                } catch (Throwable ignored) {}
            }
        }
        activeBobbers.clear();
    }

    public void tickAll() {
        tickCounter++;

        Iterator<Map.Entry<UUID, ActiveBobber>> it = activeBobbers.entrySet().iterator();
        while (it.hasNext()) {
            ActiveBobber ab = it.next().getValue();
            Player player = Bukkit.getPlayer(ab.playerUuid);
            if (player == null || !player.isOnline()
                    || !ab.hook.isValid() || ab.hook.isDead()
                    || !ab.display.isValid() || ab.display.isDead()) {
                if (ab.display != null && ab.display.isValid()) {
                    try {
                        ab.display.remove();
                    } catch (Throwable ignored) {}
                }
                it.remove();
                continue;
            }

            float spinStep = (ab.cosmetic == BobberCosmetic.BLACK_HOLE) ? 18.0f
                    : (ab.cosmetic == BobberCosmetic.GOLDEN_DUCK ? 2.5f : 7.0f);
            ab.yawDeg = (ab.yawDeg + spinStep) % 360.0f;
            double bobY = Math.sin(tickCounter * 0.28) * 0.035;

            Location target = ab.hook.getLocation().clone().add(0.0, BASE_FLOAT_Y_OFFSET + bobY, 0.0);
            target.setYaw(ab.yawDeg);
            target.setPitch(0.0f);
            ab.display.teleport(target);

            // Emit lush cinematic ambient effects every 2 ticks (10Hz)
            emitAmbientParticles(ab, target);
        }

        // Self-healing sweep every 4 ticks (200ms): guarantees no live FishHook is ever left without its 3D bobber
        if (tickCounter % 2 == 0) {
            reconcileOnlineHooks();
        }
    }

    public void reconcileOnlineHooks() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline() || player.isDead()) continue;
            FishHook liveHook = player.getFishHook();
            if (liveHook == null || !liveHook.isValid() || liveHook.isDead()) continue;
            UUID uuid = player.getUniqueId();
            if (plugin.getMinigameService() != null && plugin.getMinigameService().hasActiveMinigame(uuid)) {
                continue;
            }
            ActiveBobber existing = activeBobbers.get(uuid);
            if (existing != null && existing.display != null && existing.display.isValid() && existing.hook == liveHook) {
                continue;
            }
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held == null || held.getType() != Material.FISHING_ROD) {
                held = player.getInventory().getItemInOffHand();
            }
            attachBobber(player, liveHook, held);
        }
    }

    private void emitAmbientParticles(@NotNull ActiveBobber ab, @NotNull Location center) {
        World w = center.getWorld();
        if (w == null) return;
        double cx = center.getX();
        double cy = center.getY();
        double cz = center.getZ();

        switch (ab.cosmetic) {
            case BLACK_HOLE -> {
                // Refined, non-cluttered orbital violet/amber dust + subtle portal suction every 4 ticks (200ms)
                // Keeps the pitch-black Event Horizon & tilted 3D rings cleanly visible without white center glare
                if (tickCounter % 2 == 0) {
                    double baseAngle = Math.toRadians(ab.yawDeg * 1.8);
                    double r = 0.35;
                    double ox = Math.cos(baseAngle) * r;
                    double oz = Math.sin(baseAngle) * r;
                    double oy = Math.sin(baseAngle) * 0.06;
                    w.spawnParticle(Particle.DUST, cx + ox, cy + oy, cz + oz, 1, 0, 0, 0, 0, DUST_BLACKHOLE_PURPLE);
                    w.spawnParticle(Particle.DUST, cx - ox, cy - oy, cz - oz, 1, 0, 0, 0, 0, DUST_BLACKHOLE_ORANGE);
                    w.spawnParticle(Particle.REVERSE_PORTAL, cx + ox * 1.15, cy + 0.02, cz + oz * 1.15, 1, 0, 0, 0, 0.02);
                    if (tickCounter % 4 == 0) {
                        w.spawnParticle(Particle.PORTAL, cx, cy + 0.04, cz, 1, 0.22, 0.08, 0.22, 0.08);
                    }
                }
            }
            case ROYAL_CROWN -> {
                double a = Math.toRadians(ab.yawDeg * 2.0);
                double ox = Math.cos(a) * 0.26;
                double oz = Math.sin(a) * 0.26;
                w.spawnParticle(Particle.DUST, cx + ox, cy + 0.06, cz + oz, 1, 0, 0, 0, 0, DUST_GOLD);
                w.spawnParticle(Particle.DUST, cx - ox, cy + 0.06, cz - oz, 1, 0, 0, 0, 0, DUST_AQUA);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.WAX_ON, cx, cy + 0.12, cz, 1, 0.14, 0.08, 0.14, 0.01);
                }
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.END_ROD, cx, cy + 0.16, cz, 1, 0.08, 0.06, 0.08, 0.01);
                }
            }
            case SAKURA_LANTERN -> {
                double a = Math.toRadians(ab.yawDeg * 1.6);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.24, cy + 0.08, cz + Math.sin(a) * 0.24, 1, 0, 0, 0, 0, DUST_SAKURA);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.CHERRY_LEAVES, cx, cy + 0.18, cz, 2, 0.22, 0.10, 0.22, 0.01);
                }
                if (tickCounter % 3 == 0) {
                    w.spawnParticle(Particle.FLAME, cx, cy + 0.08, cz, 1, 0.04, 0.04, 0.04, 0.004);
                }
            }
            case GHOST_LANTERN -> {
                double a = Math.toRadians(ab.yawDeg * 2.0);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.24, cy + 0.06, cz + Math.sin(a) * 0.24, 1, 0, 0, 0, 0, DUST_GHOST);
                w.spawnParticle(Particle.SOUL_FIRE_FLAME, cx, cy + 0.10, cz, 1, 0.10, 0.06, 0.10, 0.012);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.WITCH, cx, cy + 0.08, cz, 2, 0.18, 0.10, 0.18, 0.0);
                }
            }
            case FROST_STAR -> {
                double a = Math.toRadians(ab.yawDeg * 2.2);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.26, cy + 0.06, cz + Math.sin(a) * 0.26, 1, 0, 0, 0, 0, DUST_FROST);
                w.spawnParticle(Particle.SNOWFLAKE, cx, cy + 0.10, cz, 2, 0.20, 0.10, 0.20, 0.012);
                if (tickCounter % 3 == 0) {
                    w.spawnParticle(Particle.END_ROD, cx, cy + 0.12, cz, 1, 0.12, 0.08, 0.12, 0.01);
                }
            }
            case HALO_PEARL -> {
                double a = Math.toRadians(ab.yawDeg * 2.0);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.22, cy + 0.18, cz + Math.sin(a) * 0.22, 1, 0, 0, 0, 0, DUST_GOLD);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.END_ROD, cx, cy + 0.10, cz, 1, 0.14, 0.08, 0.14, 0.01);
                    w.spawnParticle(Particle.WAX_ON, cx, cy + 0.12, cz, 1, 0.12, 0.06, 0.12, 0.01);
                }
            }
            case ATLANTEAN -> {
                double a = Math.toRadians(ab.yawDeg * 2.0);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.25, cy + 0.04, cz + Math.sin(a) * 0.25, 1, 0, 0, 0, 0, DUST_AQUA);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.ENCHANT, cx, cy + 0.14, cz, 2, 0.18, 0.08, 0.18, 0.08);
                    w.spawnParticle(Particle.BUBBLE_POP, cx, cy - 0.02, cz, 1, 0.18, 0.04, 0.18, 0.01);
                }
            }
            case CLOVER_COIN -> {
                w.spawnParticle(Particle.HAPPY_VILLAGER, cx, cy + 0.08, cz, 2, 0.20, 0.08, 0.20, 0.0);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.DUST, cx, cy + 0.06, cz, 1, 0.16, 0.06, 0.16, 0, DUST_GOLD);
                }
            }
            case GOLDEN_DUCK -> {
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.SPLASH, cx, cy - 0.04, cz, 2, 0.18, 0.02, 0.18, 0.02);
                    w.spawnParticle(Particle.BUBBLE_POP, cx, cy - 0.04, cz, 1, 0.18, 0.04, 0.18, 0.01);
                }
                if (tickCounter % 4 == 0) {
                    w.spawnParticle(Particle.DUST, cx, cy + 0.10, cz, 1, 0.12, 0.06, 0.12, 0, DUST_GOLD);
                }
            }
            case AQUA_ORB -> {
                double a = Math.toRadians(ab.yawDeg * 1.8);
                w.spawnParticle(Particle.DUST, cx + Math.cos(a) * 0.20, cy + 0.04, cz + Math.sin(a) * 0.20, 1, 0, 0, 0, 0, DUST_AQUA);
                if (tickCounter % 2 == 0) {
                    w.spawnParticle(Particle.BUBBLE_POP, cx, cy - 0.02, cz, 1, 0.16, 0.04, 0.16, 0.01);
                    w.spawnParticle(Particle.GLOW, cx, cy + 0.08, cz, 1, 0.12, 0.06, 0.12, 0.01);
                }
            }
        }
    }

    public static @NotNull ItemStack createBobberDisplayItem(@NotNull BobberCosmetic cosmetic) {
        ItemStack item = new ItemStack(BobberCosmetic.ITEM_MATERIAL);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(cosmetic.getCustomModelData());
            item.setItemMeta(meta);
        }
        return item;
    }
}
