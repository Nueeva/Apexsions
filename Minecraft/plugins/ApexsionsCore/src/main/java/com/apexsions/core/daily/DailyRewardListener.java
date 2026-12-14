package com.apexsions.core.daily;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Reminds joining players once (after 3 seconds) if their Daily Login Streak reward is unclaimed.
 */
public class DailyRewardListener implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final DailyRewardManager manager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public DailyRewardListener(ApexsionsCorePlugin plugin, DailyRewardManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!plugin.isEnabled() || manager == null) return;
        if (!manager.canClaimToday(player.getUniqueId())) return;

        int day = manager.resolveTargetDay(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (!manager.canClaimToday(player.getUniqueId())) return;
            player.sendMessage(mm.deserialize(
                    "<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <gray>Hadiah <gold>Hari ke-" + day
                            + "</gold> siap diklaim!</gray> "
                            + "<click:run_command:'/daily'><hover:show_text:'<green>Klik untuk buka menu /daily</green>'>"
                            + "<green><bold>[Klaim /daily]</bold></green></hover></click>"
            ));
        }, 60L);
    }
}
