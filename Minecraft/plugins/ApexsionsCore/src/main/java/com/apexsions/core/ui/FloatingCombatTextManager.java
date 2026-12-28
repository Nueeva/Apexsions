package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.entity.Projectile;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * V5.6 3D Floating Combat & Rare-Catch Text Manager (`TextDisplay`, 100% Geyser/Bedrock-safe).
 *
 * Replaces plain gray MythicLib damage indicators with elemental, crit-scaled floating text:
 *   - Physical hit: `-14` (#f8fafc, 0.95x)
 *   - Critical hit: `-42 ✦` (#f5c542 bold, 1.35x)
 *   - Elemental 3D weapon colors: Solar / Storm / Abyss / Sylvan / Blood
 *   - Shield Block: `🛡 BLOCK` (#94a3b8)
 *   - Heal / Lifesteal >= 2.0 HP: `+4.5 ❤` (#22c55e)
 *   - Hard global cap of 80 active entities + clean synchronous removal on onDisable().
 */
public class FloatingCombatTextManager implements Listener {

    public static final int MAX_ACTIVE_DISPLAYS = 80;
    private static final DecimalFormat NUM_FMT = new DecimalFormat("0.#");

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore prefsStore;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<UUID> activeDisplays = ConcurrentHashMap.newKeySet();

    public FloatingCombatTextManager(@Nullable ApexsionsCorePlugin plugin, @NotNull HudPreferenceStore prefsStore) {
        this.plugin = plugin;
        this.prefsStore = prefsStore;
    }

    public void shutdownSync() {
        for (UUID id : new ArrayList<>(activeDisplays)) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) {
                try {
                    e.remove();
                } catch (Throwable ignored) {}
            }
        }
        activeDisplays.clear();
    }

    public int getActiveCount() {
        return activeDisplays.size();
    }

    public static @NotNull String formatDamage(double amount, boolean crit, @Nullable String elementKey, boolean blocked) {
        if (blocked) {
            return "<#94a3b8><bold>🛡 BLOCK</bold></#94a3b8>";
        }
        String num = "-" + NUM_FMT.format(Math.max(0.1, amount));
        if (crit) {
            return "<#f5c542><bold>" + num + " ✦</bold></#f5c542>";
        }
        if (elementKey != null) {
            return switch (elementKey) {
                case "SOLAR" -> "<#fb923c>" + num + " 🔥</#fb923c>";
                case "STORM" -> "<#38bdf8>" + num + " ⚡</#38bdf8>";
                case "ABYSS" -> "<#c084fc>" + num + " ✦</#c084fc>";
                case "SYLVAN" -> "<#4ade80>" + num + " ❀</#4ade80>";
                case "BLOOD" -> "<#f43f5e>" + num + " 🩸</#f43f5e>";
                default -> "<#f8fafc>" + num + "</#f8fafc>";
            };
        }
        return "<#f8fafc>" + num + "</#f8fafc>";
    }

    public static @NotNull String formatHeal(double amount) {
        return "<#22c55e>+" + NUM_FMT.format(amount) + " ❤</#22c55e>";
    }

    public static @Nullable String detectElement(@Nullable ItemStack hand) {
        if (hand == null || hand.getType().isAir() || !hand.hasItemMeta()) return null;
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) return null;
        try {
            if (meta.hasDisplayName()) {
                String n = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                        .serialize(meta.displayName()).toLowerCase(Locale.ROOT);
                if (n.contains("solar") || n.contains("magma") || n.contains("inferno") || n.contains("sun") || n.contains("cahaya")) return "SOLAR";
                if (n.contains("storm") || n.contains("tempest") || n.contains("thunder") || n.contains("zenith")) return "STORM";
                if (n.contains("galaxy") || n.contains("abyss") || n.contains("nebula") || n.contains("eclipse") || n.contains("oath")) return "ABYSS";
                if (n.contains("sylvan") || n.contains("gaia") || n.contains("verdant") || n.contains("thorn") || n.contains("earth")) return "SYLVAN";
                if (n.contains("blood") || n.contains("crimson") || n.contains("crown") || n.contains("gluttony") || n.contains("oni")) return "BLOOD";
            }
            if (meta.hasCustomModelData()) {
                int cmd = meta.getCustomModelData();
                if (cmd >= 5001 && cmd <= 5084) {
                    return switch ((cmd - 5001) % 5) {
                        case 0 -> "SOLAR";
                        case 1 -> "STORM";
                        case 2 -> "ABYSS";
                        case 3 -> "SYLVAN";
                        default -> "BLOOD";
                    };
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public boolean canSpawnMore() {
        return activeDisplays.size() < MAX_ACTIVE_DISPLAYS;
    }

    public void spawnFloatingText(@NotNull Location baseLoc, @NotNull String miniMessage, float scale, int durationTicks) {
        if (plugin == null || !plugin.isEnabled() || baseLoc.getWorld() == null || !canSpawnMore()) {
            return;
        }
        World world = baseLoc.getWorld();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        Location spawnLoc = baseLoc.clone().add(
                rng.nextDouble(-0.35, 0.35),
                rng.nextDouble(0.05, 0.30),
                rng.nextDouble(-0.35, 0.35)
        );
        Component text = mm.deserialize(miniMessage);
        int safeTicks = Math.max(8, Math.min(60, durationTicks));

        try {
            TextDisplay td = world.spawn(spawnLoc, TextDisplay.class, entity -> {
                entity.text(text);
                entity.setBillboard(Display.Billboard.CENTER);
                entity.setSeeThrough(false);
                entity.setShadowed(true);
                entity.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                entity.setTeleportDuration(2);
                entity.setInterpolationDuration(safeTicks);
                entity.setTransformation(new Transformation(
                        new Vector3f(0f, 0f, 0f),
                        new AxisAngle4f(0f, 0f, 0f, 1f),
                        new Vector3f(scale, scale, scale),
                        new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
                entity.setPersistent(false);
            });
            UUID tdId = td.getUniqueId();
            activeDisplays.add(tdId);

            // Hide from Bedrock viewers (avoid Geyser ArmorStand black boxes/tofu emojis) and players who disabled Damage Numbers
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                boolean isBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId());
                if (isBedrock || !prefsStore.get(viewer.getUniqueId()).isDamageNumbersEnabled()) {
                    try {
                        viewer.hideEntity(plugin, td);
                    } catch (Throwable ignored) {}
                }
            }

            // Smooth upward parabola drift
            Location midLoc = spawnLoc.clone().add(rng.nextDouble(-0.18, 0.18), 0.55, rng.nextDouble(-0.18, 0.18));
            Location topLoc = midLoc.clone().add(0.0, 0.30, 0.0);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (td.isValid()) td.teleport(midLoc);
            }, 2L);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (td.isValid()) td.teleport(topLoc);
            }, Math.max(4L, safeTicks / 2L));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                activeDisplays.remove(tdId);
                if (td.isValid()) td.remove();
            }, safeTicks);
        } catch (Throwable ignored) {}
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (target instanceof Player victim && plugin != null && plugin.getVanishManager() != null
                && plugin.getVanishManager().isVanished(victim.getUniqueId())) {
            return;
        }
        Player attacker = resolvePlayerAttacker(event.getDamager());
        if (attacker != null && !prefsStore.get(attacker.getUniqueId()).isDamageNumbersEnabled()) {
            return;
        }

        double finalDmg = event.getFinalDamage();
        boolean blocked = finalDmg <= 0.05 && target instanceof Player p && p.isBlocking();
        if (!blocked && finalDmg < 0.25) return;

        boolean crit = isCritical(attacker, finalDmg);
        String element = attacker != null ? detectElement(attacker.getInventory().getItemInMainHand()) : null;
        String formatted = formatDamage(finalDmg, crit, element, blocked);
        float scale = crit ? 1.35f : (blocked ? 1.05f : 0.95f);

        Location loc = target.getLocation().add(0.0, target.getHeight() + 0.25, 0.0);
        spawnFloatingText(loc, formatted, scale, crit ? 20 : 16);

        if (crit && attacker != null && plugin != null && plugin.getAudioManager() != null
                && plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(attacker.getUniqueId())) {
            plugin.getAudioManager().playCustomSound(attacker, "sfx.crit_impact", 0.45f, 1.0f);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeal(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getAmount() < 2.0) return;
        if (plugin != null && plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(player.getUniqueId())) {
            return;
        }
        if (!prefsStore.get(player.getUniqueId()).isDamageNumbersEnabled()) return;
        Location loc = player.getLocation().add(0.0, player.getHeight() + 0.1, 0.0);
        spawnFloatingText(loc, formatHeal(event.getAmount()), 0.90f, 16);
    }

    private @Nullable Player resolvePlayerAttacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj) {
            ProjectileSource src = proj.getShooter();
            if (src instanceof Player p) return p;
        }
        return null;
    }

    private boolean isCritical(@Nullable Player attacker, double finalDmg) {
        if (attacker == null) return false;
        boolean vanillaCrit = attacker.getFallDistance() > 0.0F
                && !attacker.isOnGround()
                && !attacker.isClimbing()
                && !attacker.isInWater();
        return vanillaCrit || finalDmg >= 22.0;
    }
}
