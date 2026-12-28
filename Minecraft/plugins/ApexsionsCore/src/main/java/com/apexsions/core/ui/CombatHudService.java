package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * V5.6 ActionBar Combat HUD Service (Combo I·II·III + Live Skill Cooldown Bar).
 *
 * Soft-hooks MythicLib cooldowns via reflection (zero hard compile dependency) and merges
 * seamlessly with LegendaryWeaponManager & CosmeticAbilityManager via ActionBarArbiter (P3/P1).
 */
public class CombatHudService implements Listener {

    private static final long COMBO_WINDOW_MS = 3_500L;
    private static final DecimalFormat CD_FMT = new DecimalFormat("0.0");

    public record CooldownSnapshot(@Nullable String key, double remainingSec, double maxSec) {}

    private record ComboState(int step, long lastHitMs) {}

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore prefsStore;
    private final ActionBarArbiter arbiter;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, ComboState> combos = new ConcurrentHashMap<>();

    public CombatHudService(
            @NotNull ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore prefsStore,
            @NotNull ActionBarArbiter arbiter
    ) {
        this.plugin = plugin;
        this.prefsStore = prefsStore;
        this.arbiter = arbiter;
    }

    public int advanceCombo(@NotNull UUID uuid) {
        long now = System.currentTimeMillis();
        ComboState prev = combos.get(uuid);
        int nextStep = (prev != null && (now - prev.lastHitMs) <= COMBO_WINDOW_MS)
                ? (prev.step >= 3 ? 1 : prev.step + 1)
                : 1;
        combos.put(uuid, new ComboState(nextStep, now));
        return nextStep;
    }

    public void showCombatBar(@NotNull Player player, int comboStep, @Nullable String skillName, double remainingSec, double maxSec) {
        if (!prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;

        int safeStep = Math.max(1, Math.min(3, comboStep));
        boolean isBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        if (isBedrock) {
            arbiter.send(player, ActionBarArbiter.Priority.COMBAT,
                    mm.deserialize(formatBedrockCombatBar(safeStep, skillName, remainingSec)), 35);
            return;
        }

        String dots = switch (safeStep) {
            case 1 -> "<#f5c542>●</#f5c542> <dark_gray>○ ○</dark_gray>";
            case 2 -> "<#f5c542>● ●</#f5c542> <dark_gray>○</dark_gray>";
            default -> "<#ef4444>● ● ●</#ef4444>";
        };

        String skillPart;
        if (remainingSec > 0.05) {
            double frac = maxSec > 0.0 ? Math.max(0.0, Math.min(1.0, 1.0 - (remainingSec / maxSec))) : 0.0;
            int filled = (int) Math.round(frac * 6.0);
            StringBuilder bar = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                bar.append(i < filled ? "<#38bdf8>█</#38bdf8>" : "<dark_gray>░</dark_gray>");
            }
            String label = (skillName != null && !skillName.isBlank()) ? mm.escapeTags(skillName) : "Skill";
            skillPart = "<white>" + label + "</white> [" + bar + "] <#cbd5e1>" + CD_FMT.format(remainingSec) + "s</#cbd5e1>";
        } else {
            Material handMat = (player.getInventory() != null && player.getInventory().getItemInMainHand() != null)
                    ? player.getInventory().getItemInMainHand().getType()
                    : null;
            skillPart = "<#4ade80><bold>✦ SKILL SIAP</bold></#4ade80> <gray>" + formatTriggerHint(handMat) + "</gray>";
        }

        Component comp = mm.deserialize("<#f5c542>⚔</#f5c542> <gray>Kombo</gray> [" + dots + "] <dark_gray>·</dark_gray> " + skillPart);
        arbiter.send(player, ActionBarArbiter.Priority.COMBAT, comp, 35);
    }

    public static @NotNull String formatBedrockCombatBar(int comboStep, @Nullable String skillName, double remainingSec) {
        int step = Math.max(1, Math.min(3, comboStep));
        if (remainingSec > 0.05) {
            String label = (skillName != null && !skillName.isBlank())
                    ? MiniMessage.miniMessage().escapeTags(skillName)
                    : "Skill";
            return "<gold>Kombo " + step + "/3</gold> <dark_gray>|</dark_gray> <aqua>" + label + " " + CD_FMT.format(remainingSec) + "s</aqua>";
        }
        return "<gold>Kombo " + step + "/3</gold> <dark_gray>|</dark_gray> <green><bold>Skill SIAP</bold></green>";
    }

    public static @NotNull String formatWingCooldownMiniMessage(@NotNull String abilityName, double remainingSec) {
        String safeName = MiniMessage.miniMessage().escapeTags(abilityName);
        return remainingSec > 0.05
                ? "<light_purple>[Sayap] " + safeName + "</light_purple> <dark_gray>|</dark_gray> <gray>CD <#e2e8f0>" + CD_FMT.format(remainingSec) + "s</#e2e8f0></gray>"
                : "<light_purple>[Sayap] " + safeName + "</light_purple> <dark_gray>|</dark_gray> <green><bold>SIAP</bold></green>";
    }

    public static @NotNull String formatTriggerHint(@Nullable Material material) {
        if (material == null) return "[Kanan · Shift+Kanan · Shift+Kiri]";
        return switch (material) {
            case BOW, CROSSBOW -> "[Panah · Shift+Kiri]";
            case SHIELD -> "[Tangkis · Shift+Kiri]";
            default -> "[Kanan · Shift+Kanan · Shift+Kiri]";
        };
    }

    public void showCombatStatus(@NotNull Player player, @NotNull String badgeMiniMsg) {
        if (!prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;
        arbiter.send(player, ActionBarArbiter.Priority.COMBAT, mm.deserialize(badgeMiniMsg), 25);
    }

    public void showWingCooldownBar(@NotNull Player player, @NotNull String abilityName, double remainingSec) {
        if (!prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;
        arbiter.send(player, ActionBarArbiter.Priority.COMBAT,
                mm.deserialize(formatWingCooldownMiniMessage(abilityName, remainingSec)), 30);
    }

    public void onWeaponSwing(@NotNull Player player, int comboStep) {
        CooldownSnapshot snap = queryMythicLibCooldown(player);
        showCombatBar(player, comboStep, snap.remainingSec() > 0.05 ? "Skill" : null, snap.remainingSec(), Math.max(snap.maxSec(), 1.0));
    }

    public void onSkillCast(@NotNull Player player, @NotNull String skillName) {
        if (!plugin.isEnabled() || !prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!plugin.isEnabled() || !player.isOnline()) return;
            CooldownSnapshot snap = queryMythicLibCooldown(player);
            ComboState state = combos.get(player.getUniqueId());
            int step = state != null ? state.step : 1;
            showCombatBar(player, step, skillName, snap.remainingSec(), Math.max(snap.maxSec(), 1.0));
        }, 2L);
    }

    /** Soft reflection read of active MythicLib player cooldowns (zero compile-time coupling). */
    public @NotNull CooldownSnapshot queryMythicLibCooldown(@NotNull Player player) {
        try {
            Class<?> dataClass = Class.forName("io.lumine.mythic.lib.api.player.MMOPlayerData");
            Method getM = dataClass.getMethod("get", Player.class);
            Object mmoData = getM.invoke(null, player);
            if (mmoData == null) return new CooldownSnapshot(null, 0.0, 0.0);
            Object cdMap = dataClass.getMethod("getCooldownMap").invoke(mmoData);
            if (cdMap == null) return new CooldownSnapshot(null, 0.0, 0.0);

            Object keysObj = cdMap.getClass().getMethod("getCooldownKeys").invoke(cdMap);
            if (!(keysObj instanceof Iterable<?> keys)) return new CooldownSnapshot(null, 0.0, 0.0);
            Method getInfoM = cdMap.getClass().getMethod("getInfo", String.class);

            String bestKey = null;
            long bestRemMs = 0L;
            long bestInitMs = 0L;
            String fallbackKey = null;
            long fallbackRemMs = 0L;
            long fallbackInitMs = 0L;

            for (Object keyObj : keys) {
                if (!(keyObj instanceof String k) || k.isBlank()) continue;
                Object info = getInfoM.invoke(cdMap, k);
                if (info == null) continue;
                Object endedObj = info.getClass().getMethod("hasEnded").invoke(info);
                if (Boolean.TRUE.equals(endedObj)) continue;
                long remMs = ((Number) info.getClass().getMethod("getRemaining").invoke(info)).longValue();
                if (remMs <= 50L) continue;
                long initMs = ((Number) info.getClass().getMethod("getInitialCooldown").invoke(info)).longValue();
                if (Math.max(remMs, initMs) >= 1000L) {
                    if (remMs > bestRemMs) {
                        bestKey = k;
                        bestRemMs = remMs;
                        bestInitMs = initMs;
                    }
                } else if (remMs > fallbackRemMs) {
                    fallbackKey = k;
                    fallbackRemMs = remMs;
                    fallbackInitMs = initMs;
                }
            }
            if (bestKey != null) {
                return new CooldownSnapshot(bestKey, bestRemMs / 1000.0, Math.max(bestRemMs, bestInitMs) / 1000.0);
            }
            if (fallbackKey != null) {
                return new CooldownSnapshot(fallbackKey, fallbackRemMs / 1000.0, Math.max(fallbackRemMs, fallbackInitMs) / 1000.0);
            }
        } catch (Throwable ignored) {}
        return new CooldownSnapshot(null, 0.0, 0.0);
    }

    public double queryMythicLibCooldownSec(@NotNull Player player) {
        return queryMythicLibCooldown(player).remainingSec();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwitchWeapon(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;
        ItemStack next = player.getInventory().getItem(event.getNewSlot());
        if (next == null || next.getType().isAir() || !next.hasItemMeta()) return;
        ItemMeta meta = next.getItemMeta();
        if (meta == null) return;
        try {
            if (!meta.hasCustomModelData()) return;
            int cmd = meta.getCustomModelData();
            if (cmd < 5001 || cmd > 5099) return;
            String name = meta.hasDisplayName()
                    ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(meta.displayName())
                    : next.getType().name().toLowerCase(Locale.ROOT);
            boolean isBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
            Component comp = isBedrock
                    ? mm.deserialize("<gold>" + mm.escapeTags(name) + "</gold> <dark_gray>|</dark_gray> <green>Skill SIAP</green>")
                    : mm.deserialize("<#f5c542>⚔</#f5c542> <white>" + mm.escapeTags(name)
                            + "</white> <dark_gray>·</dark_gray> <#4ade80>SIAP " + formatTriggerHint(next.getType()) + "</#4ade80>");
            arbiter.send(player, ActionBarArbiter.Priority.AMBIENT, comp, 20);
        } catch (Throwable ignored) {}
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        combos.remove(event.getPlayer().getUniqueId());
    }
}
