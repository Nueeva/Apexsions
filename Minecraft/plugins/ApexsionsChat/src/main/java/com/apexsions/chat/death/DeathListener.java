package com.apexsions.chat.death;

import com.apexsions.chat.ApexsionsChatPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class DeathListener implements Listener {

    private final ApexsionsChatPlugin plugin;
    private final DeathMessageFormatter formatter;

    public DeathListener(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
        this.formatter = new DeathMessageFormatter(plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("death-messages.enabled", true)) {
            return;
        }

        Player victim = event.getPlayer();

        // 1. Format per-viewer death message (pixel-art rank card for Java RP, crisp pill for Bedrock/console)
        Component packMessage = formatter.formatForViewer(event, true);
        Component fallbackMessage = formatter.formatForViewer(event, false);

        // 2. Suppress default single broadcast and deliver per-viewer
        event.deathMessage(null);
        for (Player viewer : org.bukkit.Bukkit.getOnlinePlayers()) {
            boolean viewerHasPack = plugin.getApexsionsCoreHook() != null
                    && plugin.getApexsionsCoreHook().hasCustomResourcePack(viewer.getUniqueId());
            viewer.sendMessage(viewerHasPack ? packMessage : fallbackMessage);
        }
        org.bukkit.Bukkit.getConsoleSender().sendMessage(fallbackMessage);

        // 3. Optional subtle death sound for victim / world
        if (plugin.getConfigManager().getMainConfig().getBoolean("sounds.death.enabled", false)) {
            String soundName = plugin.getConfigManager().getMainConfig().getString("sounds.death.sound", "ENTITY_PLAYER_DEATH");
            try {
                Sound sound = Sound.valueOf(soundName);
                victim.playSound(victim.getLocation(), sound, 1.0f, 1.0f);
            } catch (Exception ignored) {}
        }
    }
}
