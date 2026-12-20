package com.apexsions.core.level;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.event.KingdomLevelUpEvent;
import com.apexsions.core.event.KingdomXpGainEvent;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Core Level and XP Progression Manager.
 */
public class LevelManager {

    private final ApexsionsCorePlugin plugin;
    private final LevelFormula formula;
    private final LevelTitleResolver titleResolver;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public LevelManager(ApexsionsCorePlugin plugin, LevelFormula formula, LevelTitleResolver titleResolver) {
        this.plugin = plugin;
        this.formula = formula;
        this.titleResolver = titleResolver;
    }

    private Optional<PlayerData> resolvePlayerData(UUID uuid) {
        if (uuid == null) return Optional.empty();
        Optional<PlayerData> cached = plugin.getPlayerDataService().getCached(uuid);
        if (cached.isPresent()) return cached;

        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) {
            try {
                PlayerData loaded = plugin.getPlayerDataService().loadOrCreate(uuid, p.getName()).join();
                return Optional.ofNullable(loaded);
            } catch (Exception ignored) {}
        }
        return Optional.empty();
    }

    public int getLevel(UUID uuid) {
        return resolvePlayerData(uuid)
                .map(PlayerData::getLevel)
                .orElse(1);
    }

    public long getXp(UUID uuid) {
        return resolvePlayerData(uuid)
                .map(PlayerData::getXp)
                .orElse(0L);
    }

    public String getLevelTitle(UUID uuid) {
        Optional<PlayerData> dataOpt = resolvePlayerData(uuid);
        if (dataOpt.isEmpty()) {
            return "Citizen";
        }
        PlayerData data = dataOpt.get();
        Region region = null;
        if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(uuid)) {
            String emu = plugin.getMortalEmulationManager().getEmulatedKingdom(uuid).orElse("ZENITHAR");
            region = plugin.getRegionManager().getRegion(emu).orElse(null);
        } else if (data.getRegionId() != null) {
            region = plugin.getRegionManager().getRegion(data.getRegionId()).orElse(null);
        }
        return titleResolver.resolveTitle(region, data.getLevel());
    }

    public long getRequiredXpForNextLevel(int currentLevel) {
        return formula.getRequiredXpForNextLevel(currentLevel);
    }

    public void addXp(UUID uuid, long amount, XpSource source) {
        if (amount <= 0) return;
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> addXp(uuid, amount, source));
            return;
        }

        Optional<PlayerData> dataOpt = plugin.getPlayerDataService().getCached(uuid);
        if (dataOpt.isEmpty()) return;

        PlayerData data = dataOpt.get();
        int maxLevel = plugin.getConfigManager().getLevelMax();

        if (data.getLevel() >= maxLevel && !plugin.getConfigManager().isAllowOverflow()) {
            return; // At max level and overflow is disallowed
        }

        Player player = Bukkit.getPlayer(uuid);
        double multiplier = getRankXpMultiplier(player);
        long effectiveAmount = Math.max(1L, Math.round(amount * multiplier));

        long oldXp = data.getXp();
        long newXp = oldXp + effectiveAmount;

        // Fire XP gain event
        KingdomXpGainEvent xpEvent = new KingdomXpGainEvent(uuid, player, source, effectiveAmount, oldXp, newXp);
        Bukkit.getPluginManager().callEvent(xpEvent);
        if (xpEvent.isCancelled()) {
            return;
        }

        long grantedAmount = xpEvent.getAmount();
        newXp = oldXp + grantedAmount;
        data.setXp(newXp);

        // Reconcile and handle level-ups
        boolean leveledUp = reconcileLevel(data, player);
        if (!leveledUp && player != null && player.isOnline()) {
            long reqXp = formula.getRequiredXpForNextLevel(data.getLevel());
            Component xpBar = miniMessage.deserialize("<gradient:#38ef7d:#11998e><bold>+" + grantedAmount + " XP</bold></gradient> <dark_gray>•</dark_gray> <gray>Lv. " + data.getLevel() + " (" + data.getXp() + "/" + reqXp + " XP)</gray>");
            if (plugin.getActionBarArbiter() != null) {
                plugin.getActionBarArbiter().send(player, com.apexsions.core.ui.ActionBarArbiter.Priority.FEEDBACK, xpBar, 30);
            } else {
                player.sendActionBar(xpBar);
            }
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.6f);
        }
    }

    /**
     * Checks if player has accumulated enough XP to level up, and processes all pending level-ups.
     * Can be invoked on login or data load to reconcile any pending progress.
     */
    public boolean reconcileLevel(PlayerData data, Player player) {
        if (data == null) return false;

        int maxLevel = plugin.getConfigManager().getLevelMax();
        int currentLevel = data.getLevel();
        int startingLevel = currentLevel;

        while (currentLevel < maxLevel) {
            long reqXp = formula.getRequiredXpForNextLevel(currentLevel);
            if (data.getXp() >= reqXp) {
                data.setXp(data.getXp() - reqXp);
                currentLevel++;
                data.setLevel(currentLevel);
            } else {
                break;
            }
        }

        if (currentLevel > startingLevel) {
            handleLevelUp(data, player, startingLevel, currentLevel);
            plugin.getPlayerDataService().save(data);
            return true;
        } else {
            // Save state in case XP was adjusted
            plugin.getPlayerDataService().save(data);
            return false;
        }
    }

    private void handleLevelUp(PlayerData data, Player player, int oldLevel, int newLevel) {
        Region region = null;
        if (plugin.getMortalEmulationManager() != null && plugin.getMortalEmulationManager().isEmulating(data.getUuid())) {
            String emu = plugin.getMortalEmulationManager().getEmulatedKingdom(data.getUuid()).orElse("ZENITHAR");
            region = plugin.getRegionManager().getRegion(emu).orElse(null);
        } else if (data.getRegionId() != null) {
            region = plugin.getRegionManager().getRegion(data.getRegionId()).orElse(null);
        }
        final Region finalRegion = region;
        String oldTitle = titleResolver.resolveTitle(region, oldLevel);
        String newTitle = titleResolver.resolveTitle(region, newLevel);

        // Fire event
        KingdomLevelUpEvent event = new KingdomLevelUpEvent(data.getUuid(), player, oldLevel, newLevel, region, oldTitle, newTitle);
        Bukkit.getPluginManager().callEvent(event);

        if (player != null && player.isOnline()) {
            // Visual / Audio feedback
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.5f);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

            // Particle Halo & Burst + Custom V5 Pixel-Art Level-Up VFX
            org.bukkit.Location pLoc = player.getLocation().clone();
            pLoc.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, pLoc.add(0, 1, 0), 60, 0.6, 0.8, 0.6, 0.15);
            pLoc.getWorld().spawnParticle(org.bukkit.Particle.FIREWORK, pLoc, 35, 0.5, 0.5, 0.5, 0.1);
            if (plugin.getVfxDisplayManager() != null) {
                plugin.getVfxDisplayManager().playLevelUpCelebration(player);
            }

            // Chat Announcement (clean, concise, zero border walls)
            String unified = plugin.getApi() != null
                    ? plugin.getApi().getUnifiedTitleOfKingdomFormatted(player.getUniqueId())
                    : newTitle;
            String selfBadge = plugin.getApi() != null
                    ? plugin.getApi().formatRankBadgeForViewer(player.getUniqueId(), player.getUniqueId()) + " "
                    : "";
            player.sendMessage(miniMessage.deserialize("<#f5c542>Level Up</#f5c542> <dark_gray>›</dark_gray> " + selfBadge + "<gray>Naik ke </gray><white>Level " + newLevel + "</white> <dark_gray>·</dark_gray> " + unified + " <green><click:run_command:'/kingdom rewards'><hover:show_text:'<yellow>Buka menu hadiah level</yellow>'>[Klaim Hadiah]</click></green>"));
            if (plugin.getNameplateManager() != null) {
                plugin.getNameplateManager().refreshPlayer(player);
            }
        }

        // Server milestone broadcast for major tiers (per-viewer rank badge)
        if (newLevel % 10 == 0 || newLevel == 25 || newLevel == 75) {
            String pName = player != null ? player.getName() : data.getUsername();
            String unified = plugin.getApi() != null
                    ? plugin.getApi().getUnifiedTitleOfKingdomFormatted(data.getUuid())
                    : newTitle;
            String rankKey = plugin.getApi() != null ? plugin.getApi().getPlayerRankKey(data.getUuid()) : "wanderer";
            if (plugin.getApi() != null) {
                plugin.getApi().broadcastPerViewer(hasPack -> miniMessage.deserialize(
                        "<#f5c542>Milestone</#f5c542> <dark_gray>›</dark_gray> "
                                + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, hasPack) + " "
                                + unified + " <dark_gray>·</dark_gray> <white>" + miniMessage.escapeTags(pName)
                                + "</white> <gray>mencapai</gray> <gold>Level " + newLevel + "</gold>."
                ));
            } else {
                Component milestoneMsg = miniMessage.deserialize("<#f5c542>Milestone</#f5c542> <dark_gray>›</dark_gray> " + unified + " <dark_gray>·</dark_gray> <white>" + miniMessage.escapeTags(pName) + "</white> <gray>mencapai</gray> <gold>Level " + newLevel + "</gold>.");
                Bukkit.broadcast(milestoneMsg);
            }
            if (plugin.getNativeToastManager() != null) {
                plugin.getNativeToastManager().broadcastToast(
                        com.apexsions.core.ui.NativeToastManager.ToastFrame.CHALLENGE,
                        new org.bukkit.inventory.ItemStack(org.bukkit.Material.NETHER_STAR),
                        "<#f5c542><bold>Milestone Level " + newLevel + "!</bold></#f5c542>",
                        "<white>" + miniMessage.escapeTags(pName) + "</white>",
                        false,
                        "lvl_ms:" + newLevel
                );
            }
        } else if (player != null && player.isOnline() && plugin.getNativeToastManager() != null) {
            plugin.getNativeToastManager().sendToast(
                    player,
                    com.apexsions.core.ui.NativeToastManager.ToastFrame.GOAL,
                    new org.bukkit.inventory.ItemStack(org.bukkit.Material.EXPERIENCE_BOTTLE),
                    "<#f5c542><bold>Level Up! Lv. " + newLevel + "</bold></#f5c542>",
                    "<gray>Cek hadiahmu di <white>/level</white></gray>"
            );
        }

        // Milestone reward check
        if (plugin.getRewardManager() != null) {
            plugin.getRewardManager().getReward(newLevel).ifPresent(reward -> {
                if (reward.isMilestone() && reward.getBroadcast() != null && !reward.getBroadcast().isEmpty() && player != null) {
                    String kName = finalRegion != null ? finalRegion.getDisplayName() : "Apexsions";
                    String msg = reward.getBroadcast()
                            .replace("%player%", player.getName())
                            .replace("%level%", String.valueOf(newLevel))
                            .replace("%kingdom%", kName);
                    Bukkit.broadcast(miniMessage.deserialize(msg));
                }
            });
        }

        // Synchronize updated level and stats with web platform
        if (player != null && player.isOnline() && plugin.getWebBridgeService() != null) {
            plugin.getWebBridgeService().syncPlayerAsync(player);
        }
    }

    public void setLevel(UUID uuid, int level) {
        plugin.getPlayerDataService().getCached(uuid).ifPresent(data -> {
            int maxLevel = plugin.getConfigManager().getLevelMax();
            int minLevel = plugin.getConfigManager().getLevelMin();
            int clamped = Math.clamp(level, minLevel, maxLevel);
            int oldLevel = data.getLevel();
            data.setLevel(clamped);
            data.setXp(0); // Reset progress XP for clean start at new level

            Player player = Bukkit.getPlayer(uuid);
            if (clamped > oldLevel) {
                handleLevelUp(data, player, oldLevel, clamped);
            }
            plugin.getPlayerDataService().save(data);
        });
    }

    public void setXp(UUID uuid, long xp) {
        plugin.getPlayerDataService().getCached(uuid).ifPresent(data -> {
            data.setXp(Math.max(0, xp));
            Player player = Bukkit.getPlayer(uuid);
            reconcileLevel(data, player);
        });
    }

    public double getRankXpMultiplier(Player player) {
        if (player == null) return 1.0;
        if (player.hasPermission(Permissions.EXP_BONUS_SIONS) || player.hasPermission(Permissions.RANK_SIONS)) return 1.20; // +20%
        if (player.hasPermission(Permissions.EXP_BONUS_EMPEROR) || player.hasPermission(Permissions.RANK_EMPEROR)) return 1.14; // +14%
        if (player.hasPermission(Permissions.EXP_BONUS_SOVEREIGN) || player.hasPermission(Permissions.RANK_SOVEREIGN)) return 1.10; // +10%
        if (player.hasPermission(Permissions.EXP_BONUS_ARCHON) || player.hasPermission(Permissions.RANK_ARCHON)) return 1.08; // +8%
        if (player.hasPermission(Permissions.EXP_BONUS_ASCENDANT) || player.hasPermission(Permissions.RANK_ASCENDANT)) return 1.05; // +5%
        return 1.0;
    }
}
