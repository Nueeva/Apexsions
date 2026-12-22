package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.RodAugment;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Drowned;
import org.bukkit.entity.Endermite;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Player;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Strider;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * LiteFish / PyroFishingPro-inspired Sea Creature spawner with soft-reflection MythicMobs
 * integration, clean vanilla fallback (Giant Coral Crab, Magma Cube, Endermite, etc.),
 * and a hard safe-zone guard blocking hostile spawns inside lobby/spawn worlds.
 */
public class SeaCreatureService {

    private static final List<String> DEFAULT_BLOCKED_WORLDS = List.of("lobby", "spawn", "hub");

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public record SeaCreatureSpec(
            String id,
            String displayName,
            @Nullable String mythicMobId,
            boolean isBoss,
            long entropyReward
    ) {}

    public SeaCreatureService(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.sea-creatures.enabled", true);
    }

    public static boolean isSafeZoneWorld(@Nullable String worldName, @Nullable List<String> blockedWorlds) {
        if (worldName == null || worldName.isBlank()) return true;
        String lower = worldName.trim().toLowerCase(Locale.ROOT);
        List<String> list = (blockedWorlds == null || blockedWorlds.isEmpty()) ? DEFAULT_BLOCKED_WORLDS : blockedWorlds;
        for (String blocked : list) {
            if (blocked != null && lower.equals(blocked.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public static double computeSpawnChance(@NotNull FishingEnvironment env, boolean hasAbyssalCall, double spotBonus) {
        double base = switch (env) {
            case WATER -> 0.04;
            case LAVA -> 0.07;
            case VOID -> 0.10;
        };
        if (hasAbyssalCall) {
            base += 0.12;
        }
        return Math.max(0.0, Math.min(0.45, base + Math.max(0.0, spotBonus)));
    }

    public static @NotNull SeaCreatureSpec selectCreature(@NotNull FishingEnvironment env, double roll01) {
        double r = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.0;
        return switch (env) {
            case WATER -> {
                if (r < 0.65) yield new SeaCreatureSpec("giant_coral_crab", "<#ef4444><bold>Kepiting Karang Raksasa</bold></#ef4444>", null, false, 45L);
                if (r < 0.90) yield new SeaCreatureSpec("deep_drowned", "<aqua><bold>Penjaga Laut Dalam</bold></aqua>", null, false, 70L);
                yield new SeaCreatureSpec("corrupted_prowler", "<#a855f7><bold>Corrupted Prowler</bold></#a855f7>", "corrupted_prowler", true, 160L);
            }
            case LAVA -> {
                if (r < 0.60) yield new SeaCreatureSpec("magma_crab", "<#f97316><bold>Kepiting Magma</bold></#f97316>", null, false, 65L);
                if (r < 0.88) yield new SeaCreatureSpec("lava_stalker", "<#dc2626><bold>Penghuni Kawah</bold></#dc2626>", null, false, 95L);
                yield new SeaCreatureSpec("corrupted_brute", "<#ef4444><bold>Corrupted Brute</bold></#ef4444>", "corrupted_brute", true, 220L);
            }
            case VOID -> {
                if (r < 0.55) yield new SeaCreatureSpec("void_mite", "<#c084fc><bold>Parasit Void</bold></#c084fc>", null, false, 80L);
                if (r < 0.85) yield new SeaCreatureSpec("corrupted_puker", "<#a855f7><bold>Corrupted Puker</bold></#a855f7>", "corrupted_puker", false, 130L);
                yield new SeaCreatureSpec("void_brute", "<gradient:#7e22ce:#38bdf8><bold>Abyssal Brute</bold></gradient>", "corrupted_brute", true, 260L);
            }
        };
    }

    public boolean tryTriggerSeaCreature(@NotNull Player player,
                                         @Nullable ItemStack rod,
                                         @NotNull Location hookLoc,
                                         @NotNull FishingEnvironment env,
                                         double spotSeaCreatureBonus) {
        if (!isEnabled() || hookLoc.getWorld() == null) return false;
        boolean hasAbyssal = plugin.getRodManager().hasAugment(rod, RodAugment.ABYSSAL_CALL);
        double chance = computeSpawnChance(env, hasAbyssal, spotSeaCreatureBonus);
        if (ThreadLocalRandom.current().nextDouble() >= chance) return false;

        List<String> blocked = plugin.getConfig().getStringList("settings.sea-creatures.blocked-worlds");
        if (blocked.isEmpty()) blocked = DEFAULT_BLOCKED_WORLDS;

        // Hard lobby / safe-zone guard: never spawn hostile mobs in lobby; award bonus Entropy instead!
        if (isSafeZoneWorld(hookLoc.getWorld().getName(), blocked)) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).addEntropy(120L);
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            player.sendMessage(plugin.prefixedMessage("<aqua>Harta Laut Aman!</aqua> <gray>Sea Creature dialihkan di area aman menjadi <light_purple>+120 Entropy</light_purple>.</gray>"));
            return true;
        }

        SeaCreatureSpec spec = selectCreature(env, ThreadLocalRandom.current().nextDouble());
        Entity spawned = null;
        if (spec.mythicMobId() != null) {
            spawned = trySpawnMythicMob(spec.mythicMobId(), hookLoc);
        }
        if (spawned == null) {
            spawned = spawnVanillaFallback(env, spec, hookLoc);
        }
        if (spawned == null) return false;

        Vector toward = player.getLocation().toVector().subtract(hookLoc.toVector());
        if (toward.lengthSquared() > 0.01) {
            toward.normalize().multiply(0.55).setY(0.45);
            spawned.setVelocity(toward);
        }

        player.playSound(player.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.45f, 1.35f);
        player.sendMessage(plugin.prefixedMessage("<gold><bold>Sea Creature!</bold></gold> <gray>Kamu memancing keluar </gray>"
                + spec.displayName() + "<gray>! (+<light_purple>" + spec.entropyReward() + " Entropy</light_purple>)</gray>"));
        plugin.getVaultStorage().getStats(player.getUniqueId()).addEntropy(spec.entropyReward());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());

        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().spawnFloatingText(hookLoc.clone().add(0, 1.5, 0), spec.displayName(), 1.25f, 50);
                if (spec.isBoss()) {
                    ApexsionsCoreProvider.get().triggerWorldBossChoreography(
                            spec.displayName(),
                            "Dipancing dari " + env.getDisplayName() + " oleh " + player.getName(),
                            null
                    );
                }
            }
        } catch (Throwable ignored) {}
        return true;
    }

    private @Nullable Entity trySpawnMythicMob(@NotNull String mobId, @NotNull Location loc) {
        try {
            if (Bukkit.getPluginManager().getPlugin("MythicMobs") == null) return null;
            Class<?> mbClass = Class.forName("io.lumine.mythic.bukkit.MythicBukkit");
            Object inst = mbClass.getMethod("inst").invoke(null);
            Object apiHelper = inst.getClass().getMethod("getAPIHelper").invoke(inst);
            Method spawnMethod = apiHelper.getClass().getMethod("spawnMythicMob", String.class, Location.class);
            Object result = spawnMethod.invoke(apiHelper, mobId, loc);
            return (result instanceof Entity e) ? e : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private @Nullable Entity spawnVanillaFallback(@NotNull FishingEnvironment env, @NotNull SeaCreatureSpec spec, @NotNull Location loc) {
        if (loc.getWorld() == null) return null;
        LivingEntity entity = switch (env) {
            case WATER -> spec.id().contains("crab")
                    ? loc.getWorld().spawn(loc, Silverfish.class)
                    : (spec.isBoss() ? loc.getWorld().spawn(loc, Guardian.class) : loc.getWorld().spawn(loc, Drowned.class));
            case LAVA -> spec.isBoss()
                    ? loc.getWorld().spawn(loc, MagmaCube.class)
                    : loc.getWorld().spawn(loc, Strider.class);
            case VOID -> loc.getWorld().spawn(loc, Endermite.class);
        };
        entity.customName(mm.deserialize(spec.displayName()));
        entity.setCustomNameVisible(true);
        try {
            var hp = entity.getAttribute(Attribute.MAX_HEALTH);
            if (hp != null) {
                double maxHp = spec.isBoss() ? 60.0 : 28.0;
                hp.setBaseValue(maxHp);
                entity.setHealth(maxHp);
            }
        } catch (Throwable ignored) {}
        return entity;
    }
}
