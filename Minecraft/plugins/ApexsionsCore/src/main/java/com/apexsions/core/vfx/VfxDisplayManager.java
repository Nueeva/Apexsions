package com.apexsions.core.vfx;

import com.apexsions.core.ApexsionsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance Paper 26.2/26.3 4-Layer Pixel-Art VFX Engine using temporary ItemDisplay entities.
 *
 * Guarantees:
 * - Zero entity leaks (strict cap + synchronous cleanup on disable with zero scheduled shutdown tasks).
 * - Never mounts displays as passengers on players (100% /tp, /lobby, /home safe).
 * - Uses fullbright Brightness(15, 15) and smooth client-side interpolation for 60 FPS motion.
 */
public class VfxDisplayManager {

    private static final int MAX_ACTIVE_VFX = 160;
    private static final float VIEW_RANGE = 0.85f;

    private final ApexsionsCorePlugin plugin;
    private final Map<ItemDisplay, Long> activeDisplays = new ConcurrentHashMap<>();
    private BukkitTask sweepTask;

    public VfxDisplayManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        sweepTask = Bukkit.getScheduler().runTaskTimer(plugin, this::sweepExpired, 2L, 2L);
    }

    /**
     * Synchronously cancels the sweep task and removes all active temporary VFX displays.
     * Safe to invoke from onDisable() (never schedules new Bukkit tasks).
     */
    public void stop() {
        if (sweepTask != null && !sweepTask.isCancelled()) {
            sweepTask.cancel();
            sweepTask = null;
        }
        for (ItemDisplay display : activeDisplays.keySet()) {
            if (display != null && !display.isDead()) {
                display.remove();
            }
        }
        activeDisplays.clear();
    }

    public int getActiveDisplayCount() {
        return activeDisplays.size();
    }

    private void sweepExpired() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<ItemDisplay, Long>> it = activeDisplays.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ItemDisplay, Long> entry = it.next();
            ItemDisplay display = entry.getKey();
            if (display == null || !display.isValid() || display.isDead() || now >= entry.getValue()) {
                if (display != null && !display.isDead()) {
                    display.remove();
                }
                it.remove();
            }
        }
    }

    private boolean canSpawn() {
        return plugin.isEnabled() && activeDisplays.size() < MAX_ACTIVE_VFX;
    }

    public ItemDisplay spawnBillboardVfx(Location loc, VfxModel model, float scale, int durationTicks, Display.Billboard billboard) {
        if (loc == null || loc.getWorld() == null || model == null || !canSpawn()) {
            return null;
        }
        World world = loc.getWorld();
        int ticks = Math.max(4, Math.min(200, durationTicks));
        ItemDisplay display = world.spawn(loc, ItemDisplay.class, entity -> {
            entity.setItemStack(model.createDisplayItem());
            entity.setBillboard(billboard != null ? billboard : Display.Billboard.CENTER);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(VIEW_RANGE);
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        });
        activeDisplays.put(display, System.currentTimeMillis() + (ticks * 50L));
        return display;
    }

    /**
     * Spawns a 6-segment 3D curved hard-edged pixel slash diagonally IN FRONT of the caster's look vector.
     */
    public void spawnDiagonalSlash(Player caster, VfxModel slashModel, boolean reversed, float scale) {
        if (caster == null || slashModel == null || !canSpawn()) {
            return;
        }
        Location eye = caster.getEyeLocation();
        Vector forward = eye.getDirection().normalize();
        Location spawnLoc = eye.clone().add(forward.clone().multiply(1.65)).add(0.0, -0.30, 0.0);
        spawnLoc.setYaw(eye.getYaw());
        spawnLoc.setPitch(0f);

        float tiltRad = (float) Math.toRadians(reversed ? -32.0 : 32.0);
        float startYaw = (float) Math.toRadians(reversed ? -34.0 : 34.0);
        float endYaw = (float) Math.toRadians(reversed ? 38.0 : -38.0);

        Quaternionf qStart = new Quaternionf().rotateZ(tiltRad).rotateY(startYaw);
        Quaternionf qEnd = new Quaternionf().rotateZ(tiltRad).rotateY(endYaw);

        ItemDisplay display = spawnLoc.getWorld().spawn(spawnLoc, ItemDisplay.class, entity -> {
            entity.setItemStack(slashModel.createDisplayItem());
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(VIEW_RANGE);
            entity.setPersistent(false);
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(5);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    qStart,
                    new Vector3f(scale * 0.72f, scale * 0.72f, scale * 0.72f),
                    new Quaternionf()
            ));
        });
        activeDisplays.put(display, System.currentTimeMillis() + 380L);

        // Next tick interpolate smoothly through full diagonal arc
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(5);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0.25f),
                    qEnd,
                    new Vector3f(scale * 1.18f, scale * 1.18f, scale * 1.18f),
                    new Quaternionf()
            ));
        }, 1L);
    }

    /**
     * Combo Hit 3 Finisher: twin intersecting diagonal X-Slashes in front of the player!
     */
    public void spawnCrossSlash(Player caster, VfxModel slashModel, float scale) {
        spawnDiagonalSlash(caster, slashModel, false, scale);
        spawnDiagonalSlash(caster, slashModel, true, scale * 0.96f);
    }

    /**
     * LittleRoom CrownSplitter-style rising 3D shattered ground cluster + fissure seal.
     */
    public void spawnGroundShatter(Location groundLoc, VfxModel shatterModel, float scale, int durationTicks) {
        if (groundLoc == null || groundLoc.getWorld() == null || shatterModel == null || !canSpawn()) {
            return;
        }
        Location loc = groundLoc.clone();
        loc.setPitch(0f);
        int ticks = Math.max(12, Math.min(120, durationTicks));

        ItemDisplay display = loc.getWorld().spawn(loc, ItemDisplay.class, entity -> {
            entity.setItemStack(shatterModel.createDisplayItem());
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(VIEW_RANGE);
            entity.setPersistent(false);
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(4);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, -0.25f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale * 0.65f, scale * 0.12f, scale * 0.65f),
                    new Quaternionf()
            ));
        });
        activeDisplays.put(display, System.currentTimeMillis() + (ticks * 50L));

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(4);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0.35f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        }, 1L);

        // Sink smoothly back down before despawn
        long sinkAt = Math.max(6L, ticks - 6L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(5);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, -0.35f, 0f),
                    new Quaternionf(),
                    new Vector3f(scale * 0.8f, 0.05f, scale * 0.8f),
                    new Quaternionf()
            ));
        }, sinkAt);
    }

    public void playCustomSound(Location loc, String soundKey, float volume, float pitch) {
        if (loc == null || loc.getWorld() == null || soundKey == null || soundKey.isBlank()) {
            return;
        }
        loc.getWorld().playSound(loc, soundKey, SoundCategory.PLAYERS, volume, pitch);
    }

    /**
     * Subtle screen-kick recoil (bounded safe so it never triggers anti-cheat or motion sickness).
     */
    public void applyMicroRecoil(Player player, float pitchKick) {
        if (player == null || !player.isOnline() || !plugin.isEnabled()) {
            return;
        }
        float clamped = Math.max(-4.5f, Math.min(4.5f, pitchKick));
        Location loc = player.getLocation();
        float newPitch = Math.max(-88f, Math.min(88f, loc.getPitch() + clamped));
        player.setRotation(loc.getYaw(), newPitch);
    }

    public void playLevelUpCelebration(Player player) {
        if (player == null || !player.isOnline()) return;
        Location loc = player.getLocation().add(0, 1.35, 0);
        spawnBillboardVfx(loc, VfxModel.SPARKLE_BURST, 1.75f, 22, Display.Billboard.CENTER);
        spawnBillboardVfx(player.getLocation().add(0, 0.15, 0), VfxModel.FISSURE_FIRE, 1.45f, 28, Display.Billboard.FIXED);
        playCustomSound(loc, "apexsions:ui.rank_up", 0.9f, 1.05f);
    }

    public void playJackpotBurst(Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        spawnBillboardVfx(loc.clone().add(0, 1.2, 0), VfxModel.COIN_BURST, 1.85f, 24, Display.Billboard.CENTER);
        spawnBillboardVfx(loc.clone().add(0, 1.6, 0), VfxModel.SPARKLE_BURST, 1.65f, 22, Display.Billboard.CENTER);
        loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.clone().add(0, 1.0, 0), 30, 0.6, 0.6, 0.6, 0.12);
    }

    public void playFishingCatchVfx(Location loc, boolean secretOrLegendary) {
        if (loc == null || loc.getWorld() == null) return;
        spawnBillboardVfx(loc.clone().add(0, 0.55, 0), VfxModel.BUBBLE_BURST, secretOrLegendary ? 1.8f : 1.15f, 18, Display.Billboard.CENTER);
        if (secretOrLegendary) {
            spawnBillboardVfx(loc.clone().add(0, 1.5, 0), VfxModel.SPARKLE_BURST, 2.2f, 34, Display.Billboard.CENTER);
            spawnBillboardVfx(loc.clone().add(0, 0.12, 0), VfxModel.FISSURE_STORM, 1.8f, 36, Display.Billboard.FIXED);
            playCustomSound(loc, "apexsions:ui.rare_catch", 1.0f, 1.0f);
        }
    }

    public void playForgeEvolutionCeremony(Player player) {
        if (player == null || !player.isOnline()) return;
        Location base = player.getLocation();
        spawnBillboardVfx(base.clone().add(0, 1.2, 0), VfxModel.SPELL_FORGE, 2.2f, 36, Display.Billboard.CENTER);
        spawnBillboardVfx(base.clone().add(0, 1.6, 0), VfxModel.SPARKLE_BURST, 2.0f, 32, Display.Billboard.CENTER);
        spawnGroundShatter(base, VfxModel.SHATTER_FIRE, 1.4f, 34);
        playCustomSound(base, "littleroom_crownsplitter:aoe_spell", 1.0f, 1.1f);
        applyMicroRecoil(player, -2.5f);
    }

    public static boolean isTrackedDisplay(Entity entity) {
        return entity instanceof ItemDisplay && !entity.isPersistent();
    }
}
