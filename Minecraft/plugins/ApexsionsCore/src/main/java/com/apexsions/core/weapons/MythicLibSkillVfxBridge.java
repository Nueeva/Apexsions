package com.apexsions.core.weapons;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.security.MovementSecurityListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.EventExecutor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;

/**
 * Reflection-based bridge hooking MythicLib {@code SkillCastEvent} so every successful
 * MMOItems weapon skill grants anti-cheat mobility grace, plays real custom visual
 * choreography (zero duplicate damage/velocity), and refreshes the real cooldown ActionBar.
 */
public class MythicLibSkillVfxBridge implements Listener {

    private static final String EVENT_CLASS = "io.lumine.mythic.lib.api.event.skill.SkillCastEvent";
    private static final Set<String> ACTIVE_VISUAL_TRIGGERS = Set.of(
            "RIGHT_CLICK", "SHIFT_RIGHT_CLICK", "SHIFT_LEFT_CLICK", "ARROW_HIT", "CAST", "SNEAK"
    );
    private static final Set<String> ULTIMATE_TRIGGERS = Set.of(
            "SHIFT_RIGHT_CLICK", "SHIFT_LEFT_CLICK"
    );

    private final ApexsionsCorePlugin plugin;
    private final LegendaryWeaponManager weaponManager;
    private boolean registered = false;

    public MythicLibSkillVfxBridge(
            @NotNull ApexsionsCorePlugin plugin,
            @NotNull LegendaryWeaponManager weaponManager
    ) {
        this.plugin = plugin;
        this.weaponManager = weaponManager;
    }

    public static boolean isActiveVisualTrigger(@Nullable String triggerName) {
        if (triggerName == null || triggerName.isBlank()) return false;
        return ACTIVE_VISUAL_TRIGGERS.contains(triggerName.trim().toUpperCase(Locale.ROOT));
    }

    public static boolean isUltimateTrigger(@Nullable String triggerName) {
        if (triggerName == null || triggerName.isBlank()) return false;
        return ULTIMATE_TRIGGERS.contains(triggerName.trim().toUpperCase(Locale.ROOT));
    }

    public static @Nullable WeaponSkillEngine.SkillTier resolveSkillTier(@Nullable String triggerName, @Nullable org.bukkit.Material mat) {
        if (triggerName == null || triggerName.isBlank()) return null;
        String trig = triggerName.trim().toUpperCase(Locale.ROOT);
        return switch (trig) {
            case "RIGHT_CLICK", "ARROW_HIT", "CAST" -> WeaponSkillEngine.SkillTier.PRIMARY;
            case "SHIFT_RIGHT_CLICK" -> WeaponSkillEngine.SkillTier.SECONDARY;
            case "SHIFT_LEFT_CLICK" -> (mat == org.bukkit.Material.BOW
                    || mat == org.bukkit.Material.CROSSBOW
                    || mat == org.bukkit.Material.SHIELD)
                    ? WeaponSkillEngine.SkillTier.SECONDARY
                    : WeaponSkillEngine.SkillTier.FORBIDDEN_ART;
            default -> null;
        };
    }

    public void register() {
        if (registered) return;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (Bukkit.getPluginManager().isPluginEnabled("MythicLib")) {
            attachBridge();
        }
    }

    @org.bukkit.event.EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (!registered && "MythicLib".equalsIgnoreCase(event.getPlugin().getName())) {
            attachBridge();
        }
    }

    @SuppressWarnings("unchecked")
    private void attachBridge() {
        if (registered) return;
        try {
            Class<? extends Event> eventClass = (Class<? extends Event>) Class.forName(EVENT_CLASS);
            final Method getPlayerM = eventClass.getMethod("getPlayer");
            final Method getResultM = eventClass.getMethod("getResult");
            final Method getCastM = eventClass.getMethod("getCast");

            EventExecutor executor = (listener, event) -> {
                if (!plugin.isEnabled() || !eventClass.isInstance(event)) return;
                try {
                    Object playerObj = getPlayerM.invoke(event);
                    if (!(playerObj instanceof Player player)) return;

                    Object resultObj = getResultM.invoke(event);
                    if (resultObj == null) return;
                    Object ok = resultObj.getClass().getMethod("isSuccessful").invoke(resultObj);
                    if (!Boolean.TRUE.equals(ok)) return;

                    MovementSecurityListener msl = plugin.getMovementSecurityListener();
                    Object castObj = getCastM.invoke(event);
                    if (castObj == null) return;
                    Object triggerObj = castObj.getClass().getMethod("getTrigger").invoke(castObj);
                    String triggerName = null;
                    if (triggerObj != null) {
                        try {
                            Object nameVal = triggerObj.getClass().getMethod("name").invoke(triggerObj);
                            triggerName = nameVal != null ? nameVal.toString() : triggerObj.toString();
                        } catch (Throwable ignored) {
                            triggerName = triggerObj.toString();
                        }
                    }
                    if (!isActiveVisualTrigger(triggerName)) return;

                    ItemStack mainHand = player.getInventory().getItemInMainHand();
                    LegendaryWeaponDef def = weaponManager.identifyWeaponForVisualCombat(mainHand).orElse(null);
                    if (def == null) {
                        def = weaponManager.identifyWeaponForVisualCombat(player.getInventory().getItemInOffHand())
                                .filter(d -> d.material() == org.bukkit.Material.SHIELD)
                                .orElse(null);
                    }
                    if (def == null) return;

                    if ("SNEAK".equalsIgnoreCase(triggerName)) {
                        if (plugin.getVfxDisplayManager() != null) {
                            plugin.getVfxDisplayManager().playAnimatedShieldBarrier(
                                    player.getLocation().add(0, 1.1, 0), player.getLocation().getYaw(), 1.2f, 18);
                        }
                        return;
                    }

                    WeaponSkillEngine.SkillTier tier = resolveSkillTier(triggerName, def.material());
                    if (tier == null) return;
                    if (msl != null) {
                        msl.grantSkillMobilityGrace(player.getUniqueId(),
                                tier == WeaponSkillEngine.SkillTier.FORBIDDEN_ART ? 4500L : 3500L);
                    }
                    weaponManager.getSkillEngine().playMmoSkillVisual(player, def, tier);

                    if (plugin.getCombatHudService() != null) {
                        String label = switch (tier) {
                            case PRIMARY -> def.skill1Name();
                            case SECONDARY -> def.skill2Name();
                            case FORBIDDEN_ART -> "✦ FORBIDDEN ART";
                        };
                        plugin.getCombatHudService().onSkillCast(player, label);
                    }
                } catch (Throwable ignored) {}
            };

            Bukkit.getPluginManager().registerEvent(
                    eventClass, new Listener() {}, EventPriority.MONITOR, executor, plugin, true
            );
            registered = true;
            plugin.getLogger().info("[ApexsionsCore] MythicLib Skill VFX Bridge ACTIVE");
        } catch (Throwable t) {
            plugin.getLogger().warning("[ApexsionsCore] MythicLib Skill VFX Bridge unavailable: " + t.getMessage());
        }
    }
}
