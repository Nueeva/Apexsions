package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.RodAugment;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * LiteFish-inspired custom liquid bobber engine supporting:
 * 1. Lava Fishing (stops hook fire, hovers gently on lava, approaches flame trail)
 * 2. Void Fishing (hovers in mid-air >5 blocks away with no solid block below)
 * 3. Multi-Bobber (`TWIN_CAST` augment launching 1-2 extra fanned FishHooks)
 */
public class CustomLiquidBobberService {

    private static final int BITE_WINDOW_TICKS = 35;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, CustomHookSession> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, List<FishHook>> extraHooks = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;

    private static final class CustomHookSession {
        final UUID playerUuid;
        final FishHook hook;
        final ItemStack rodSnapshot;
        FishingEnvironment env = FishingEnvironment.WATER;
        boolean anchored = false;
        int waitTicks = 0;
        int biteTicksLeft = 0;
        double floatBaseY = 0.0;
        int ageTicks = 0;

        CustomHookSession(UUID playerUuid, FishHook hook, ItemStack rodSnapshot) {
            this.playerUuid = playerUuid;
            this.hook = hook;
            this.rodSnapshot = rodSnapshot;
        }
    }

    public CustomLiquidBobberService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public void startTicker() {
        if (!plugin.isEnabled()) return;
        stopTicker();
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.lava-void-fishing.enabled", true);
    }

    /**
     * Pure distance + empty-column predicate for Void Fishing detection.
     */
    public static boolean isVoidDistanceAndColumn(double horizontalDistFromPlayer, boolean hookIsAir, boolean anySolidBelow) {
        return hookIsAir && horizontalDistFromPlayer > 5.0 && !anySolidBelow;
    }

    public static int resolveExtraHookCount(boolean hasTwinCast, boolean highTierRod) {
        if (!hasTwinCast) return 0;
        return highTierRod ? 2 : 1;
    }

    public void registerHook(@NotNull Player player, @NotNull FishHook hook, @Nullable ItemStack rod) {
        if (rod == null) return;
        UUID uuid = player.getUniqueId();
        clearPlayerHooks(uuid);

        if (isEnabled()) {
            sessions.put(uuid, new CustomHookSession(uuid, hook, rod.clone()));
        }

        // Multi-bobber (TWIN_CAST augment): launch 1-2 extra fanned FishHooks
        if (plugin.getRodManager().hasAugment(rod, RodAugment.TWIN_CAST)) {
            boolean highTier = plugin.getRodManager().getMinLevel(rod) >= 35
                    || plugin.getRodManager().getLuckBonus(rod) >= 0.45;
            int extras = resolveExtraHookCount(true, highTier);
            List<FishHook> spawned = new ArrayList<>(extras);
            double[] anglesDeg = extras == 1 ? new double[]{12.0} : new double[]{-12.0, 12.0};
            for (double deg : anglesDeg) {
                try {
                    FishHook extra = player.launchProjectile(FishHook.class);
                    Vector baseVel = player.getEyeLocation().getDirection().multiply(1.35);
                    rotateY(baseVel, Math.toRadians(deg));
                    extra.setVelocity(baseVel);
                    spawned.add(extra);
                } catch (Throwable ignored) {}
            }
            if (!spawned.isEmpty()) {
                extraHooks.put(uuid, spawned);
            }
        }
    }

    public void clearPlayerHooks(@NotNull UUID uuid) {
        sessions.remove(uuid);
        List<FishHook> extras = extraHooks.remove(uuid);
        if (extras != null) {
            for (FishHook h : extras) {
                try {
                    if (h != null && h.isValid()) h.remove();
                } catch (Throwable ignored) {}
            }
        }
    }

    public boolean hasBitingCustomHook(@NotNull UUID uuid) {
        CustomHookSession s = sessions.get(uuid);
        return s != null && s.anchored && s.biteTicksLeft > 0;
    }

    /**
     * Reels in an active Lava or Void bite when the player right-clicks.
     */
    public boolean tryReelCustomBite(@NotNull Player player, @Nullable ItemStack rod) {
        UUID uuid = player.getUniqueId();
        CustomHookSession s = sessions.get(uuid);
        if (s == null || !s.anchored || s.biteTicksLeft <= 0) {
            return false;
        }
        FishingEnvironment env = s.env;
        Location hookLoc = s.hook.isValid() ? s.hook.getLocation().clone() : player.getLocation();
        ItemStack useRod = rod != null ? rod : s.rodSnapshot;
        try {
            if (s.hook.isValid()) s.hook.remove();
        } catch (Throwable ignored) {}
        clearPlayerHooks(uuid);
        if (plugin.getBobberService() != null) {
            plugin.getBobberService().removeBobber(uuid);
        }

        FishingZone zone = plugin.getZoneManager().getZoneAt(hookLoc);
        if (zone == null) zone = plugin.getZoneManager().getZoneAt(player.getLocation());
        LootGenerator.CatchResult res = plugin.getLootGenerator().generateCatch(player, useRod, zone, env);
        if (res == null) {
            return true;
        }

        if (plugin.getMinigameService().isEnabled()) {
            player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.9f, env == FishingEnvironment.VOID ? 1.5f : 1.15f);
            plugin.getMinigameService().startMinigame(player, useRod, zone, res, env, hookLoc);
        } else {
            com.apexsions.fishing.model.FishRarity leapRarity = res.lootItem != null ? res.lootItem.getRarity() : com.apexsions.fishing.model.FishRarity.COMMON;
            FishLeapAnimator.launchCatch(plugin, player, hookLoc, res.item, env, leapRarity, null);
        }
        return true;
    }

    private void tick() {
        Iterator<Map.Entry<UUID, CustomHookSession>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            CustomHookSession s = it.next().getValue();
            Player player = Bukkit.getPlayer(s.playerUuid);
            if (player == null || !player.isOnline() || !s.hook.isValid() || s.hook.isDead()) {
                clearPlayerHooks(s.playerUuid);
                it.remove();
                continue;
            }
            s.ageTicks += 2;
            Location loc = s.hook.getLocation();
            World world = loc.getWorld();
            if (world == null) continue;

            if (!s.anchored) {
                Material at = loc.getBlock().getType();
                Material below = loc.clone().add(0, -0.25, 0).getBlock().getType();
                if (at == Material.LAVA || below == Material.LAVA) {
                    anchorHook(player, s, FishingEnvironment.LAVA, loc);
                } else if (s.ageTicks >= 16) {
                    double hDist = Math.hypot(loc.getX() - player.getLocation().getX(), loc.getZ() - player.getLocation().getZ());
                    boolean solidBelow = hasSolidBlockBelow(loc);
                    if (isVoidDistanceAndColumn(hDist, at.isAir(), solidBelow)) {
                        anchorHook(player, s, FishingEnvironment.VOID, loc);
                    }
                }
                continue;
            }

            // Keep hook floating cleanly without burning
            s.hook.setFireTicks(0);
            s.hook.setVisualFire(false);
            s.hook.setVelocity(new Vector(0, 0, 0));
            double bobY = s.floatBaseY + Math.sin(s.ageTicks * 0.25) * 0.04;
            Location target = new Location(world, loc.getX(), bobY, loc.getZ(), loc.getYaw(), loc.getPitch());
            s.hook.teleport(target);

            if (s.biteTicksLeft > 0) {
                s.biteTicksLeft -= 2;
                world.spawnParticle(
                        s.env == FishingEnvironment.LAVA ? Particle.LAVA : Particle.END_ROD,
                        target, 3, 0.2, 0.15, 0.2, 0.04
                );
                if (s.biteTicksLeft <= 0) {
                    s.waitTicks = computeWaitTicks(player.getUniqueId(), s.rodSnapshot, target);
                    sendP4Prompt(player, "<gray>Ikan " + s.env.getDisplayName() + " lepas... tunggu sambaran baru.</gray>");
                }
                continue;
            }

            s.waitTicks -= 2;
            // Approaching fish trail during last 30 ticks before bite
            if (s.waitTicks > 0 && s.waitTicks <= 30 && s.waitTicks % 4 == 0) {
                double frac = s.waitTicks / 30.0;
                Location trail = target.clone().add(Math.cos(s.ageTicks * 0.3) * frac * 2.2, 0.1, Math.sin(s.ageTicks * 0.3) * frac * 2.2);
                world.spawnParticle(
                        s.env == FishingEnvironment.LAVA ? Particle.FLAME : Particle.PORTAL,
                        trail, 4, 0.1, 0.05, 0.1, 0.02
                );
            }
            if (s.waitTicks <= 0) {
                s.biteTicksLeft = BITE_WINDOW_TICKS;
                player.playSound(player.getLocation(),
                        s.env == FishingEnvironment.LAVA ? Sound.BLOCK_LAVA_POP : Sound.ENTITY_ENDERMAN_TELEPORT,
                        0.9f, s.env == FishingEnvironment.LAVA ? 0.9f : 1.35f);
                sendP4Prompt(player, "<" + s.env.getAccentHex() + "><bold>! SAMBAR " + s.env.getDisplayName().toUpperCase() + " !</bold></" + s.env.getAccentHex() + "> <white>Klik Kanan sekarang!</white>");
            }
        }
    }

    private void anchorHook(@NotNull Player player, @NotNull CustomHookSession s, @NotNull FishingEnvironment env, @NotNull Location loc) {
        s.env = env;
        s.anchored = true;
        s.hook.setGravity(false);
        s.hook.setFireTicks(0);
        s.hook.setVisualFire(false);
        s.hook.setVelocity(new Vector(0, 0, 0));
        s.floatBaseY = (env == FishingEnvironment.LAVA) ? loc.getBlockY() + 0.85 : loc.getY();
        s.waitTicks = computeWaitTicks(player.getUniqueId(), s.rodSnapshot, loc);
        player.playSound(loc,
                env == FishingEnvironment.LAVA ? Sound.BLOCK_FIRE_EXTINGUISH : Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                0.7f, env == FishingEnvironment.LAVA ? 1.2f : 1.5f);
        sendP4Prompt(player, "<" + env.getAccentHex() + "><bold>Mode " + env.getDisplayName() + " Fishing!</bold></" + env.getAccentHex() + "> <gray>Tunggu partikel mendekat lalu Klik Kanan.</gray>");
    }

    private int computeWaitTicks(@NotNull UUID playerUuid, @Nullable ItemStack rod, @NotNull Location loc) {
        int baseSec = plugin.getRodManager().getCatchSpeed(rod);
        double sec = baseSec > 0 ? baseSec : 16.0;
        if (rod != null && rod.getType() == Material.FISHING_ROD) {
            int lure = rod.getEnchantmentLevel(Enchantment.LURE);
            sec = Math.max(4.0, sec - lure * 1.4);
            if (plugin.getRodManager().hasAugment(rod, RodAugment.SWIFT_LINE)) {
                sec *= 0.85;
            }
        }
        int swiftLvl = plugin.getVaultStorage().getStats(playerUuid).getSkillLevel(FishingSkill.SWIFT_HANDS.getId());
        if (swiftLvl > 0) {
            sec *= (1.0 - FishingSkill.SWIFT_HANDS.getTotalBonus(swiftLvl));
        }
        double aura = plugin.getZoneManager() != null ? plugin.getZoneManager().getCommunityAuraBonus(loc) : 0.0;
        sec = Math.max(3.5, sec * (1.0 - aura));
        int maxTicks = Math.max(70, (int) Math.round(sec * 20.0));
        int minTicks = Math.max(45, (int) Math.round(maxTicks * 0.55));
        return ThreadLocalRandom.current().nextInt(minTicks, maxTicks + 1);
    }

    private static boolean hasSolidBlockBelow(@NotNull Location loc) {
        World w = loc.getWorld();
        if (w == null) return true;
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        int minY = w.getMinHeight();
        for (int y = loc.getBlockY() - 1; y >= minY; y--) {
            Material m = w.getBlockAt(x, y, z).getType();
            if (!m.isAir()) return true;
        }
        return false;
    }

    private static void rotateY(@NotNull Vector v, double rad) {
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double x = v.getX() * cos - v.getZ() * sin;
        double z = v.getX() * sin + v.getZ() * cos;
        v.setX(x).setZ(z);
    }

    private void sendP4Prompt(@NotNull Player player, @NotNull String miniMessage) {
        var comp = mm.deserialize(miniMessage);
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().sendActionBar(player, 4, comp, 40);
                return;
            }
        } catch (Throwable ignored) {}
        player.sendActionBar(comp);
    }

    public void shutdownSync() {
        stopTicker();
        for (UUID uuid : new ArrayList<>(sessions.keySet())) {
            clearPlayerHooks(uuid);
        }
        for (UUID uuid : new ArrayList<>(extraHooks.keySet())) {
            clearPlayerHooks(uuid);
        }
        sessions.clear();
        extraHooks.clear();
    }
}
