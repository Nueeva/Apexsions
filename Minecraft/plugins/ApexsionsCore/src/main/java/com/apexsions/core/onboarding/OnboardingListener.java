package com.apexsions.core.onboarding;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.event.PlayerLevelUpEvent;
import com.apexsions.core.event.KingdomRegionChooseEvent;
import com.apexsions.core.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Triggers contextual Just-in-Time onboarding hints and handles right-clicking the Guide Compass.
 */
public class OnboardingListener implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final OnboardingManager manager;
    private final OnboardingHubGUI hubGUI;

    public OnboardingListener(@NotNull ApexsionsCorePlugin plugin,
                              @NotNull OnboardingManager manager,
                              @NotNull OnboardingHubGUI hubGUI) {
        this.plugin = plugin;
        this.manager = manager;
        this.hubGUI = hubGUI;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!manager.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (manager.hasCompleted(player.getUniqueId(), OnboardingManager.STEP_WELCOME)) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                manager.triggerWelcome(player);
            }
        }, 40L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCompassInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!manager.isGuideCompass(item)) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK
                && action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            hubGUI.open(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKingdomChoose(KingdomRegionChooseEvent event) {
        if (!manager.isContextualTipsEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (manager.hasCompleted(player.getUniqueId(), OnboardingManager.STEP_CHOSE_KINGDOM)) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                manager.triggerAfterKingdomChoose(player);
            }
        }, 60L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFirstWildernessBuild(BlockPlaceEvent event) {
        if (!manager.isContextualTipsEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        // Fast O(1) short-circuit once completed so hot block-place path stays negligible
        if (manager.hasCompleted(player.getUniqueId(), OnboardingManager.STEP_FIRST_BUILD)) {
            return;
        }
        boolean hasKingdom = plugin.getPlayerDataService() != null
                && plugin.getPlayerDataService().getCached(player.getUniqueId()).map(PlayerData::hasRegion).orElse(false);
        if (!hasKingdom) {
            return;
        }
        Location lobby = plugin.getConfigManager() != null ? plugin.getConfigManager().getLobbyLocation() : null;
        if (lobby != null && lobby.getWorld() != null && lobby.getWorld().equals(event.getBlock().getWorld())
                && lobby.distanceSquared(event.getBlock().getLocation()) < (128.0 * 128.0)) {
            return;
        }
        if (plugin.getClaimManager() != null && plugin.getClaimManager().getClaimCount(player.getUniqueId()) > 0) {
            manager.markCompleted(player.getUniqueId(), OnboardingManager.STEP_FIRST_BUILD);
            return;
        }
        manager.triggerFirstWildernessBuild(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFirstLevelUp(PlayerLevelUpEvent event) {
        if (!manager.isContextualTipsEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || manager.hasCompleted(player.getUniqueId(), OnboardingManager.STEP_FIRST_LEVELUP)) {
            return;
        }
        manager.triggerFirstLevelUp(player, event.getNewLevel());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFirstDeathRespawn(PlayerRespawnEvent event) {
        if (!manager.isContextualTipsEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (manager.hasCompleted(player.getUniqueId(), OnboardingManager.STEP_FIRST_DEATH)) {
            return;
        }
        if (plugin.getGraveManager() == null || !plugin.getGraveManager().isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                manager.triggerFirstDeathRespawn(player);
            }
        }, 45L);
    }
}
