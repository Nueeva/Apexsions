package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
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

        String dots = switch (Math.max(1, Math.min(3, comboStep))) {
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
            skillPart = "<#4ade80><bold>✦ SKILL SIAP</bold></#4ade80> <gray>[Klik Kanan]</gray>";
        }

        Component comp = mm.deserialize("<#f5c542>⚔</#f5c542> <gray>Kombo</gray> [" + dots + "] <dark_gray>·</dark_gray> " + skillPart);
        arbiter.send(player, ActionBarArbiter.Priority.COMBAT, comp, 35);
    }

    public void showWingCooldownBar(@NotNull Player player, @NotNull String abilityName, double remainingSec) {
        if (!prefsStore.get(player.getUniqueId()).isCombatBarEnabled()) return;
        String safeName = mm.escapeTags(abilityName);
        Component comp = remainingSec > 0.05
                ? mm.deserialize("<light_purple>🪽 " + safeName + "</light_purple> <dark_gray>·</dark_gray> <gray>CD <#e2e8f0>" + CD_FMT.format(remainingSec) + "s</#e2e8f0></gray>")
                : mm.deserialize("<light_purple>🪽 " + safeName + "</light_purple> <dark_gray>·</dark_gray> <green><bold>SIAP</bold></green>");
        arbiter.send(player, ActionBarArbiter.Priority.COMBAT, comp, 30);
    }

    public void onWeaponSwing(@NotNull Player player, int comboStep) {
        double cd = queryMythicLibCooldownSec(player);
        showCombatBar(player, comboStep, cd > 0 ? "Skill" : null, cd, Math.max(cd, 6.0));
    }

    /** Soft reflection read of MythicLib player cooldowns (zero compile-time coupling). */
    public double queryMythicLibCooldownSec(@NotNull Player player) {
        try {
            Class<?> dataClass = Class.forName("io.lumine.mythic.lib.api.player.MMOPlayerData");
            Method getM = dataClass.getMethod("get", Player.class);
            Object mmoData = getM.invoke(null, player);
            if (mmoData == null) return 0.0;
            Object cdMap = dataClass.getMethod("getCooldownMap").invoke(mmoData);
            if (cdMap == null) return 0.0;
            // Try common ability keys via reflection if getCooldown(String) exists
            for (Method m : cdMap.getClass().getMethods()) {
                if (m.getName().equals("getCooldown") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class) {
                    Object val = m.invoke(cdMap, "skill");
                    if (val instanceof Number n) return Math.max(0.0, n.doubleValue());
                }
            }
        } catch (Throwable ignored) {}
        return 0.0;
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
            if (cmd < 5001 || cmd > 5084) return;
            String name = meta.hasDisplayName()
                    ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(meta.displayName())
                    : next.getType().name().toLowerCase(Locale.ROOT);
            Component comp = mm.deserialize("<#f5c542>⚔</#f5c542> <white>" + mm.escapeTags(name)
                    + "</white> <dark_gray>·</dark_gray> <#4ade80>SIAP [Klik Kanan]</#4ade80>");
            arbiter.send(player, ActionBarArbiter.Priority.AMBIENT, comp, 20);
        } catch (Throwable ignored) {}
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        combos.remove(event.getPlayer().getUniqueId());
    }
}
