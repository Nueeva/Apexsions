package com.apexsions.core.vfx;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * High-performance Paper 26.2/26.3 Dual-Layer 3D Pixel-Art + Native Particle VFX Engine.
 *
 * Guarantees:
 * - Zero Bedrock glitches: ALL Java-RP ItemDisplays spawn with setVisibleByDefault(false) and
 *   call viewer.showEntity(plugin, display) strictly for Java viewers — Bedrock players NEVER
 *   see giant floating amethyst shards or sheets of paper, while receiving crisp native RGB
 *   particle geometry and layered vanilla fallback audio!
 * - Zero entity or task leaks: strict cap, tracked BukkitTasks, synchronous cleanup in stop().
 * - Never mounts displays as passengers on players (100% /tp, /lobby, /home safe).
 */
public class VfxDisplayManager {

    private static final int MAX_ACTIVE_VFX = 220;
    private static final float VIEW_RANGE = 0.90f;
    private static final double JAVA_SHOW_RADIUS_SQ = 72.0 * 72.0;

    private final ApexsionsCorePlugin plugin;
    private final Map<ItemDisplay, Long> activeDisplays = new ConcurrentHashMap<>();
    private final Set<BukkitTask> activeTasks = ConcurrentHashMap.newKeySet();
    private BukkitTask sweepTask;

    public VfxDisplayManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        sweepTask = Bukkit.getScheduler().runTaskTimer(plugin, this::sweepExpired, 2L, 2L);
    }

    /**
     * Synchronously cancels all sweep & choreography tasks and removes all active VFX displays.
     * Safe to invoke from onDisable() (never schedules new Bukkit tasks).
     */
    public void stop() {
        if (sweepTask != null && !sweepTask.isCancelled()) {
            sweepTask.cancel();
            sweepTask = null;
        }
        for (BukkitTask task : activeTasks) {
            if (task != null && !task.isCancelled()) {
                task.cancel();
            }
        }
        activeTasks.clear();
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

    public BukkitTask trackTask(BukkitTask task) {
        if (task != null) {
            activeTasks.add(task);
        }
        return task;
    }

    public void untrackTask(BukkitTask task) {
        if (task != null) {
            activeTasks.remove(task);
            if (!task.isCancelled()) {
                task.cancel();
            }
        }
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
        activeTasks.removeIf(t -> t == null || t.isCancelled());
    }

    private boolean canSpawn() {
        return plugin.isEnabled() && activeDisplays.size() < MAX_ACTIVE_VFX;
    }

    /**
     * Reveals a Java-RP ItemDisplay exclusively to nearby Java viewers (never to Bedrock/Floodgate players).
     */
    private void showToJavaViewers(Location origin, ItemDisplay display) {
        if (origin == null || origin.getWorld() == null || display == null || !plugin.isEnabled()) {
            return;
        }
        for (Player viewer : origin.getWorld().getPlayers()) {
            if (ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId())) {
                continue;
            }
            if (viewer.getLocation().distanceSquared(origin) <= JAVA_SHOW_RADIUS_SQ) {
                viewer.showEntity(plugin, display);
            }
        }
    }

    private ItemDisplay spawnJavaOnlyDisplay(Location loc, ItemStack stack, Display.Billboard billboard,
                                             Vector3f translation, Quaternionf leftRot, float scale,
                                             int interpDuration, int durationTicks) {
        if (loc == null || loc.getWorld() == null || stack == null || !canSpawn()) {
            return null;
        }
        int ticks = Math.max(4, Math.min(200, durationTicks));
        ItemDisplay display = loc.getWorld().spawn(loc, ItemDisplay.class, entity -> {
            entity.setVisibleByDefault(false);
            entity.setItemStack(stack);
            entity.setBillboard(billboard != null ? billboard : Display.Billboard.CENTER);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setShadowRadius(0f);
            entity.setShadowStrength(0f);
            entity.setViewRange(VIEW_RANGE);
            entity.setPersistent(false);
            entity.setTeleportDuration(1);
            if (interpDuration > 0) {
                entity.setInterpolationDelay(0);
                entity.setInterpolationDuration(interpDuration);
            }
            entity.setTransformation(new Transformation(
                    translation != null ? translation : new Vector3f(0f, 0f, 0f),
                    leftRot != null ? leftRot : new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        });
        showToJavaViewers(loc, display);
        activeDisplays.put(display, System.currentTimeMillis() + (ticks * 50L));
        return display;
    }

    public ItemDisplay spawnBillboardVfx(Location loc, VfxModel model, float scale, int durationTicks, Display.Billboard billboard) {
        if (model == null) return null;
        return spawnJavaOnlyDisplay(loc, model.createDisplayItem(), billboard, null, null, scale, 0, durationTicks);
    }

    public ItemDisplay spawnSkillProp(Location loc, SkillVfxModel model, float scale, int durationTicks, Display.Billboard billboard) {
        if (model == null) return null;
        return spawnJavaOnlyDisplay(loc, model.createDisplayItem(), billboard, null, null, scale, 0, durationTicks);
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

        ItemDisplay display = spawnJavaOnlyDisplay(
                spawnLoc, slashModel.createDisplayItem(), Display.Billboard.FIXED,
                new Vector3f(0f, 0f, 0f), qStart, scale * 0.72f, 5, 8
        );
        if (display == null) return;

        // Subtle vanilla sweep arc visible to Bedrock viewers as well
        spawnLoc.getWorld().spawnParticle(Particle.SWEEP_ATTACK, spawnLoc, 1, 0, 0, 0, 0);

        BukkitTask t = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(5);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0.25f),
                    qEnd,
                    new Vector3f(scale * 1.18f, scale * 1.18f, scale * 1.18f),
                    new Quaternionf()
            ));
        }, 1L);
        trackTask(t);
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

        ItemDisplay display = spawnJavaOnlyDisplay(
                loc, shatterModel.createDisplayItem(), Display.Billboard.FIXED,
                new Vector3f(0f, -0.25f, 0f), new Quaternionf(), scale * 0.65f, 4, ticks
        );
        if (display == null) return;
        display.setTransformation(new Transformation(
                new Vector3f(0f, -0.25f, 0f), new Quaternionf(),
                new Vector3f(scale * 0.65f, scale * 0.12f, scale * 0.65f), new Quaternionf()
        ));

        trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(4);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, 0.35f, 0f), new Quaternionf(),
                    new Vector3f(scale, scale, scale), new Quaternionf()
            ));
        }, 1L));

        long sinkAt = Math.max(6L, ticks - 6L);
        trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !display.isValid() || display.isDead()) return;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(5);
            display.setTransformation(new Transformation(
                    new Vector3f(0f, -0.35f, 0f), new Quaternionf(),
                    new Vector3f(scale * 0.8f, 0.05f, scale * 0.8f), new Quaternionf()
            ));
        }, sinkAt));
    }

    // =========================================================================
    // V5.2 DUAL-LAYER 3D SKILL CHOREOGRAPHY PRIMITIVES (JAVA 3D + BEDROCK RGB)
    // =========================================================================

    public void spawnParticleRing(Location center, Particle.DustOptions dust, double radius, int points) {
        if (center == null || center.getWorld() == null || dust == null) return;
        World w = center.getWorld();
        int n = Math.max(8, Math.min(48, points));
        for (int i = 0; i < n; i++) {
            double ang = (2.0 * Math.PI * i) / n;
            w.spawnParticle(Particle.DUST,
                    center.getX() + Math.cos(ang) * radius,
                    center.getY(),
                    center.getZ() + Math.sin(ang) * radius,
                    1, 0, 0, 0, 0, dust);
        }
    }

    public void spawnParticleSphere(Location center, Particle.DustOptions dust, double radius, int points) {
        if (center == null || center.getWorld() == null || dust == null) return;
        World w = center.getWorld();
        int n = Math.max(12, Math.min(64, points));
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < n; i++) {
            double y = 1.0 - (i / (double) (n - 1)) * 2.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = golden * i;
            w.spawnParticle(Particle.DUST,
                    center.getX() + Math.cos(theta) * r * radius,
                    center.getY() + y * radius,
                    center.getZ() + Math.sin(theta) * r * radius,
                    1, 0, 0, 0, 0, dust);
        }
    }

    /**
     * Launches a gliding 3D elemental crescent wave forward (~14 blocks) with RGB particle arc
     * visible to Bedrock players and per-step collision callback!
     */
    public void spawnFlyingWaveProjectile(Location startLoc, Vector dir, ItemStack waveItem,
                                          Particle.DustOptions dust, Particle accent,
                                          float scale, double stepDist, int totalSteps,
                                          Consumer<Location> onStep) {
        if (startLoc == null || startLoc.getWorld() == null || dir == null || !plugin.isEnabled()) return;
        Vector norm = dir.clone().normalize();
        Location cur = startLoc.clone();
        cur.setDirection(norm);
        cur.setPitch(0f);

        ItemDisplay display = spawnJavaOnlyDisplay(
                cur, waveItem, Display.Billboard.FIXED,
                new Vector3f(0f, 0f, 0f), new Quaternionf().rotateZ((float) Math.toRadians(14.0)),
                scale, 2, totalSteps + 4
        );

        Vector side = new Vector(-norm.getZ(), 0, norm.getX()).normalize();
        final int[] step = {0};
        final BukkitTask[] ref = new BukkitTask[1];
        ref[0] = trackTask(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.isEnabled() || step[0] >= totalSteps) {
                if (display != null && !display.isDead()) {
                    display.remove();
                    activeDisplays.remove(display);
                }
                untrackTask(ref[0]);
                return;
            }
            cur.add(norm.clone().multiply(stepDist));
            if (cur.getBlock().getType().isSolid()) {
                if (onStep != null) onStep.accept(cur.clone());
                if (display != null && !display.isDead()) {
                    display.remove();
                    activeDisplays.remove(display);
                }
                untrackTask(ref[0]);
                return;
            }
            if (display != null && display.isValid() && !display.isDead()) {
                display.teleport(cur);
            }
            // Bedrock + Java crisp crescent particle arc across wave width
            for (int k = -3; k <= 3; k++) {
                double frac = k / 3.0;
                double fwdBulge = (1.0 - frac * frac) * 0.55;
                Location p = cur.clone()
                        .add(side.clone().multiply(frac * 1.45))
                        .add(norm.clone().multiply(fwdBulge));
                cur.getWorld().spawnParticle(Particle.DUST, p, 1, 0.05, 0.12, 0.05, 0, dust);
            }
            if (accent != null && step[0] % 2 == 0) {
                cur.getWorld().spawnParticle(accent, cur, 4, 0.45, 0.2, 0.45, 0.02);
            }
            if (onStep != null) {
                onStep.accept(cur.clone());
            }
            step[0]++;
        }, 0L, 1L));
    }

    /**
     * Spawns a spinning 3D arcane magic circle on the ground + matching RGB particle circle for Bedrock.
     */
    public void spawnSpinningMagicCircle(Location groundLoc, SkillVfxModel circleModel,
                                         Particle.DustOptions ringDust, float scale, double ringRadius, int durationTicks) {
        if (groundLoc == null || groundLoc.getWorld() == null || !plugin.isEnabled()) return;
        Location loc = groundLoc.clone();
        loc.setY(loc.getY() + 0.08);
        loc.setPitch(0f);

        ItemDisplay display = circleModel != null
                ? spawnJavaOnlyDisplay(loc, circleModel.createDisplayItem(), Display.Billboard.FIXED,
                new Vector3f(0f, 0f, 0f), new Quaternionf(), scale, 4, durationTicks)
                : null;

        final int[] tick = {0};
        final BukkitTask[] ref = new BukkitTask[1];
        ref[0] = trackTask(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.isEnabled() || tick[0] >= durationTicks) {
                untrackTask(ref[0]);
                return;
            }
            if (display != null && display.isValid() && !display.isDead()) {
                float angle = (float) Math.toRadians((tick[0] * 18.0) % 360.0);
                display.setInterpolationDelay(0);
                display.setInterpolationDuration(4);
                display.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new Quaternionf().rotateY(angle),
                        new Vector3f(scale, scale, scale),
                        new Quaternionf()
                ));
            }
            if (ringDust != null) {
                spawnParticleRing(loc, ringDust, ringRadius, 22);
            }
            tick[0] += 4;
        }, 0L, 4L));
    }

    /**
     * Drops a 3D Meteor or Giant Spectral Sky Sword from high above onto targetLoc with spiraling RGB trails.
     */
    public void spawnFallingSkyProp(Location targetLoc, SkillVfxModel propModel,
                                    Particle.DustOptions trailDust, Particle accent,
                                    double startHeight, double dxOffset, double dzOffset,
                                    int fallTicks, float scale, boolean spin, Runnable onImpact) {
        if (targetLoc == null || targetLoc.getWorld() == null || !plugin.isEnabled()) return;
        int steps = Math.max(5, Math.min(24, fallTicks));
        Location start = targetLoc.clone().add(dxOffset, startHeight, dzOffset);
        Vector delta = targetLoc.toVector().subtract(start.toVector()).multiply(1.0 / steps);
        Location cur = start.clone();
        cur.setPitch(0f);

        ItemDisplay display = propModel != null
                ? spawnJavaOnlyDisplay(cur, propModel.createDisplayItem(), Display.Billboard.FIXED,
                new Vector3f(0f, 0f, 0f), new Quaternionf(), scale, 1, steps + 10)
                : null;

        final int[] i = {0};
        final BukkitTask[] ref = new BukkitTask[1];
        ref[0] = trackTask(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.isEnabled()) {
                untrackTask(ref[0]);
                return;
            }
            if (i[0] >= steps) {
                if (onImpact != null) onImpact.run();
                if (spin && display != null && !display.isDead()) {
                    display.remove();
                    activeDisplays.remove(display);
                }
                untrackTask(ref[0]);
                return;
            }
            cur.add(delta);
            if (display != null && display.isValid() && !display.isDead()) {
                display.teleport(cur);
                if (spin) {
                    float a = (float) Math.toRadians(i[0] * 32.0);
                    display.setTransformation(new Transformation(
                            new Vector3f(0f, 0f, 0f),
                            new Quaternionf().rotateY(a).rotateX(a * 0.5f),
                            new Vector3f(scale, scale, scale),
                            new Quaternionf()
                    ));
                }
            }
            if (trailDust != null) {
                double ang = i[0] * 0.9;
                cur.getWorld().spawnParticle(Particle.DUST,
                        cur.getX() + Math.cos(ang) * 0.65, cur.getY() + 0.3, cur.getZ() + Math.sin(ang) * 0.65,
                        2, 0.1, 0.1, 0.1, 0, trailDust);
                cur.getWorld().spawnParticle(Particle.DUST,
                        cur.getX() - Math.cos(ang) * 0.65, cur.getY() + 0.3, cur.getZ() - Math.sin(ang) * 0.65,
                        2, 0.1, 0.1, 0.1, 0, trailDust);
            }
            if (accent != null) {
                cur.getWorld().spawnParticle(accent, cur, 3, 0.25, 0.25, 0.25, 0.02);
            }
            i[0]++;
        }, 0L, 1L));
    }

    /**
     * Erupts a ring of 3D Ice Spikes / Emerald Thorn Spires around center with animated rise & sink.
     */
    public void spawnRisingPillarRing(Location center, SkillVfxModel pillarModel,
                                      Particle.DustOptions dust, int count, double radius,
                                      float scale, int durationTicks) {
        if (center == null || center.getWorld() == null || !plugin.isEnabled()) return;
        int n = Math.max(4, Math.min(10, count));
        int dur = Math.max(16, Math.min(80, durationTicks));
        List<ItemDisplay> spawned = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            double ang = (2.0 * Math.PI * i) / n;
            Location pLoc = center.clone().add(Math.cos(ang) * radius, 0.0, Math.sin(ang) * radius);
            pLoc.setYaw((float) Math.toDegrees(ang));
            pLoc.setPitch(0f);
            ItemDisplay d = pillarModel != null
                    ? spawnJavaOnlyDisplay(pLoc, pillarModel.createDisplayItem(), Display.Billboard.FIXED,
                    new Vector3f(0f, -0.6f, 0f), new Quaternionf(), scale, 4, dur)
                    : null;
            if (d != null) {
                d.setTransformation(new Transformation(
                        new Vector3f(0f, -0.6f, 0f), new Quaternionf(),
                        new Vector3f(scale * 0.65f, 0.1f, scale * 0.65f), new Quaternionf()
                ));
                spawned.add(d);
            }
            if (dust != null) {
                for (double y = 0.2; y <= 2.2; y += 0.4) {
                    pLoc.getWorld().spawnParticle(Particle.DUST, pLoc.getX(), pLoc.getY() + y, pLoc.getZ(), 2, 0.12, 0.1, 0.12, 0, dust);
                }
            }
        }

        trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled()) return;
            for (ItemDisplay d : spawned) {
                if (d.isValid() && !d.isDead()) {
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(4);
                    d.setTransformation(new Transformation(
                            new Vector3f(0f, 0.55f, 0f), new Quaternionf(),
                            new Vector3f(scale, scale * 1.15f, scale), new Quaternionf()
                    ));
                }
            }
        }, 1L));

        trackTask(Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled()) return;
            for (ItemDisplay d : spawned) {
                if (d.isValid() && !d.isDead()) {
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(5);
                    d.setTransformation(new Transformation(
                            new Vector3f(0f, -0.7f, 0f), new Quaternionf(),
                            new Vector3f(scale * 0.6f, 0.05f, scale * 0.6f), new Quaternionf()
                    ));
                }
            }
        }, Math.max(8L, dur - 6L)));
    }

    /**
     * Spawns a spinning 3D Black Hole Singularity + contracting RGB particle sphere, invoking pull & detonate callbacks.
     */
    public void spawnBlackHoleVortex(Location center, SkillVfxModel coreProp, SkillVfxModel chargeProp,
                                     Particle.DustOptions dust, double radius, int durationTicks,
                                     Runnable onPullTick, Runnable onDetonate) {
        if (center == null || center.getWorld() == null || !plugin.isEnabled()) return;
        int dur = Math.max(16, Math.min(60, durationTicks));
        Location loc = center.clone().add(0, 1.35, 0);

        ItemDisplay core = coreProp != null
                ? spawnJavaOnlyDisplay(loc, coreProp.createDisplayItem(), Display.Billboard.FIXED,
                new Vector3f(0f, 0f, 0f), new Quaternionf(), 1.85f, 3, dur + 4)
                : null;
        if (chargeProp != null) {
            spawnSkillProp(loc, chargeProp, 2.3f, dur, Display.Billboard.CENTER);
        }

        final int[] tick = {0};
        final BukkitTask[] ref = new BukkitTask[1];
        ref[0] = trackTask(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.isEnabled()) {
                untrackTask(ref[0]);
                return;
            }
            if (tick[0] >= dur) {
                if (core != null && !core.isDead()) {
                    core.remove();
                    activeDisplays.remove(core);
                }
                if (onDetonate != null) onDetonate.run();
                untrackTask(ref[0]);
                return;
            }
            float progress = tick[0] / (float) dur;
            if (core != null && core.isValid() && !core.isDead()) {
                float spinAngle = (float) Math.toRadians((tick[0] * 28.0) % 360.0);
                float pulseScale = 1.4f + (float) Math.sin(progress * Math.PI) * 1.15f;
                core.setInterpolationDelay(0);
                core.setInterpolationDuration(3);
                core.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new Quaternionf().rotateY(spinAngle).rotateX(spinAngle * 0.35f),
                        new Vector3f(pulseScale, pulseScale, pulseScale),
                        new Quaternionf()
                ));
            }
            double contractR = Math.max(0.8, radius * (1.0 - progress * 0.65));
            spawnParticleSphere(loc, dust, contractR, 26);
            loc.getWorld().spawnParticle(Particle.PORTAL, loc, 14, contractR * 0.5, contractR * 0.4, contractR * 0.5, 0.25);
            if (tick[0] % 6 == 0) {
                playLayeredSound(loc, "littleroom_oathbreaker:ghostsword_strike", Sound.BLOCK_NOTE_BLOCK_BELL, 0.65f, 0.7f + progress * 1.1f);
            }
            if (onPullTick != null) onPullTick.run();
            tick[0] += 3;
        }, 0L, 3L));
    }

    // =========================================================================
    // LAYERED AUDIO (JAVA CUSTOM .OGG + BEDROCK VANILLA FALLBACK)
    // =========================================================================

    public void playCustomSound(Location loc, String soundKey, float volume, float pitch) {
        playLayeredSound(loc, soundKey, null, volume, pitch);
    }

    /**
     * Plays custom Java RP sound to nearby Java players and crisp vanilla fallback sound to nearby Bedrock players.
     */
    public void playLayeredSound(Location loc, String javaSoundKey, Sound bedrockVanillaFallback, float volume, float pitch) {
        if (loc == null || loc.getWorld() == null) return;
        double maxDistSq = 48.0 * 48.0;
        for (Player p : loc.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(loc) > maxDistSq) continue;
            if (ResourcePackTracker.isBedrockPlayer(p.getUniqueId())) {
                if (bedrockVanillaFallback != null) {
                    p.playSound(loc, bedrockVanillaFallback, SoundCategory.PLAYERS, volume, pitch);
                }
            } else if (javaSoundKey != null && !javaSoundKey.isBlank()) {
                p.playSound(loc, javaSoundKey, SoundCategory.PLAYERS, volume, pitch);
            } else if (bedrockVanillaFallback != null) {
                p.playSound(loc, bedrockVanillaFallback, SoundCategory.PLAYERS, volume, pitch);
            }
        }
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
        playLayeredSound(loc, "apexsions:ui.rank_up", Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.05f);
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
            playLayeredSound(loc, "apexsions:ui.rare_catch", Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
    }

    public void playForgeEvolutionCeremony(Player player) {
        if (player == null || !player.isOnline()) return;
        Location base = player.getLocation();
        spawnBillboardVfx(base.clone().add(0, 1.2, 0), VfxModel.SPELL_FORGE, 2.2f, 36, Display.Billboard.CENTER);
        spawnBillboardVfx(base.clone().add(0, 1.6, 0), VfxModel.SPARKLE_BURST, 2.0f, 32, Display.Billboard.CENTER);
        spawnGroundShatter(base, VfxModel.SHATTER_FIRE, 1.4f, 34);
        playLayeredSound(base, "littleroom_crownsplitter:aoe_spell", Sound.ENTITY_WITHER_SPAWN, 0.9f, 1.15f);
        applyMicroRecoil(player, -2.5f);
    }

    public static boolean isTrackedDisplay(Entity entity) {
        return entity instanceof ItemDisplay && !entity.isPersistent();
    }
}
