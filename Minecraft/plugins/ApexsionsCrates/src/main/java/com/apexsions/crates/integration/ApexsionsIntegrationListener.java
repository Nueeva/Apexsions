package com.apexsions.crates.integration;

import com.apexsions.battlepass.api.ApexsionsBattlepassAPI;
import com.apexsions.battlepass.api.ApexsionsBattlepassProvider;
import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.crates.ApexsionsCratesPlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import com.apexsions.crates.api.event.CrateObtainRewardEvent;
import com.apexsions.crates.api.event.CrateOpenEvent;

public class ApexsionsIntegrationListener implements Listener {

    private final ApexsionsCratesPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public ApexsionsIntegrationListener(ApexsionsCratesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCratePreOpen(CrateOpenEvent event) {
        Player player = event.getPlayer();
        if (ApexsionsCoreProvider.isAvailable() && ApexsionsCoreProvider.get().isCombatTagged(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(mm.deserialize("<#f5c542>Crates</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak dapat membuka crate saat sedang dalam status Combat Tag.</red>"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCrateOpen(CrateOpenEvent event) {
        Player player = event.getPlayer();

        // 1. ApexsionsCore XP Integration
        if (ApexsionsCoreProvider.isAvailable()) {
            try {
                ApexsionsCoreAPI coreAPI = ApexsionsCoreProvider.get();
                coreAPI.addXp(player.getUniqueId(), 25L, XpSource.CUSTOM);
                player.sendActionBar(mm.deserialize("<#f5c542>+25 Core XP</#f5c542> <dark_gray>·</dark_gray> <gray>Membuka Crate " + event.getCrate().getName() + "</gray>"));
            } catch (Exception ignored) {}
        }

        // 2. ApexsionsBattlepass Integration
        if (ApexsionsBattlepassProvider.isAvailable()) {
            try {
                ApexsionsBattlepassAPI bpAPI = ApexsionsBattlepassProvider.get();
                bpAPI.addPlayerXp(player.getUniqueId(), 15);
                bpAPI.addPlayerPoints(player.getUniqueId(), 1);
                player.sendActionBar(mm.deserialize("<aqua>+15 Battlepass XP</aqua> <dark_gray>·</dark_gray> <#f5c542>+1 BP Point</#f5c542>"));
            } catch (Exception ignored) {}
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRewardObtain(CrateObtainRewardEvent event) {
        Player player = event.getPlayer();

        // Bonus XP on high-tier rewards
        if (event.getReward() != null) {
            double rarityChance = event.getReward().getRarity().getRollChance(event.getCrate());
            if (rarityChance > 0 && rarityChance <= 5.0) { // Rare / Jackpot reward (rarity chance <= 5%)
                if (ApexsionsCoreProvider.isAvailable()) {
                    try {
                        ApexsionsCoreAPI coreApi = ApexsionsCoreProvider.get();
                        coreApi.addXp(player.getUniqueId(), 100L, XpSource.CUSTOM);
                        if (player.getLocation() != null) {
                            coreApi.playJackpotBurst(player.getLocation());
                        }
                        player.sendActionBar(mm.deserialize("<#f5c542><bold>JACKPOT!</bold></#f5c542> <white>+100 Bonus Core XP</white>"));
                        String crateName = event.getCrate() != null ? event.getCrate().getName() : "Crate";
                        String rewardName = event.getReward().getName() != null ? event.getReward().getName().replaceAll("§[0-9a-fk-orxA-FK-ORX]", "") : "Hadiah Langka";
                        coreApi.sendDiscordAnnouncement("🎁 **CRATE JACKPOT!** **" + player.getName() + "** mendapatkan **" + rewardName + "** dari **" + crateName + "**!");
                    } catch (Exception ignored) {}
                }
                if (ApexsionsBattlepassProvider.isAvailable()) {
                    try {
                        ApexsionsBattlepassProvider.get().addPlayerXp(player.getUniqueId(), 50);
                    } catch (Exception ignored) {}
                }
            }
        }
    }
}
