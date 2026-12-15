package com.apexsions.core.vanish;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * High-performance Vanish System for ApexsionsCore.
 * Features:
 * - Completely hides vanished players from non-staff (world and TAB list)
 * - Keeps player 100% solid/visible to themselves (zero translucent potion effects)
 * - Disables collisions & hitboxes (setCollidable false)
 * - Fake leave/join broadcasts with server rank formatting
 * - Silent toggle flag (-s)
 * - Actionbar persistence reminder
 * - Persistent vanish state across reboots/reconnects
 */
public class VanishManager {

    private final ApexsionsCorePlugin plugin;
    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final File dataFile;
    private BukkitTask reminderTask;

    public VanishManager(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "vanished-players.yml");
        loadData();
        startReminderTask();
    }

    public boolean isVanished(UUID uuid) {
        return vanishedPlayers.contains(uuid);
    }

    public boolean isVanished(Player player) {
        return player != null && isVanished(player.getUniqueId());
    }

    public Set<UUID> getVanishedPlayers() {
        return Collections.unmodifiableSet(vanishedPlayers);
    }

    public int getVanishedCount() {
        return (int) vanishedPlayers.stream()
                .map(Bukkit::getPlayer)
                .filter(p -> p != null && p.isOnline())
                .count();
    }

    /**
     * Toggles vanish mode for a player.
     */
    public boolean toggleVanish(Player player, boolean silent) {
        boolean newState = !isVanished(player);
        setVanished(player, newState, silent);
        return newState;
    }

    /**
     * Sets vanish state for a player.
     */
    public void setVanished(Player player, boolean vanish, boolean silent) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();

        if (vanish) {
            vanishedPlayers.add(uuid);
            player.setCollidable(false);
            player.setSleepingIgnored(true);
            player.setAllowFlight(true);
            player.setMetadata("vanished", new FixedMetadataValue(plugin, true));
            player.setMetadata("vanish", new FixedMetadataValue(plugin, true));
            notifyTabVanish(player, true);
            syncEssentialsVanish(player, true);

            // Hide from normal players, ensure visible to staff
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.getUniqueId().equals(uuid)) {
                    continue; // Self visibility: character remains 100% visible to self!
                }
                if (viewer.hasPermission(Permissions.VANISH_SEE)) {
                    viewer.showPlayer(plugin, player);
                } else {
                    viewer.hidePlayer(plugin, player);
                }
            }

            // Fake quit broadcast
            if (!silent) {
                broadcastFakeQuit(player);
            }

            // Notify staff
            Component staffNotif = mm.deserialize(
                    "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <white>"
                            + mm.escapeTags(player.getName()) + "</white> <gray>sekarang <red>vanish</red>.</gray>"
            );
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission(Permissions.VANISH_SEE) && !staff.getUniqueId().equals(uuid)) {
                    staff.sendMessage(staffNotif);
                }
            }

            // Player confirmation
            player.sendMessage(mm.deserialize(
                    "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <green>Mode vanish aktif.</green> <gray>Kamu tidak terlihat oleh pemain biasa, hitbox & nama TAB disembunyikan"
                            + (silent ? " (senyap)." : " (fake leave disiarkan).") + "</gray>"
            ));
            player.playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.8f, 1.4f);

        } else {
            vanishedPlayers.remove(uuid);
            player.setCollidable(true);
            player.setSleepingIgnored(false);
            player.removeMetadata("vanished", plugin);
            player.removeMetadata("vanish", plugin);
            notifyTabVanish(player, false);
            syncEssentialsVanish(player, false);

            // Re-show to all players
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                viewer.showPlayer(plugin, player);
            }

            // Fake join broadcast
            if (!silent) {
                broadcastFakeJoin(player);
            }

            // Notify staff
            Component staffNotif = mm.deserialize(
                    "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <white>"
                            + mm.escapeTags(player.getName()) + "</white> <gray>sekarang <green>terlihat kembali</green>.</gray>"
            );
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission(Permissions.VANISH_SEE) && !staff.getUniqueId().equals(uuid)) {
                    staff.sendMessage(staffNotif);
                }
            }

            // Player confirmation
            player.sendMessage(mm.deserialize(
                    "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <yellow>Mode vanish nonaktif.</yellow> <gray>Kamu kembali terlihat di dunia & TAB"
                            + (silent ? " (senyap)." : " (fake join disiarkan).") + "</gray>"
            ));
            player.playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.8f, 1.4f);
        }

        saveData();
        if (plugin.getNameplateManager() != null) {
            plugin.getNameplateManager().refreshPlayer(player);
        }
    }

    /**
     * Broadcasts a fake quit message identical to ApexsionsChat per-viewer unified format.
     */
    public void broadcastFakeQuit(Player player) {
        broadcastPerViewerJoinQuit(player, false);
    }

    /**
     * Broadcasts a fake join message identical to ApexsionsChat per-viewer unified format.
     */
    public void broadcastFakeJoin(Player player) {
        broadcastPerViewerJoinQuit(player, true);
    }

    private void broadcastPerViewerJoinQuit(Player player, boolean isJoin) {
        String rankKey = resolveRankKey(player);
        String identity = resolveUnifiedIdentity(player, rankKey);
        String safeName = mm.escapeTags(player.getName());
        String sign = isJoin ? "<#4ade80>+</#4ade80>" : "<#f87171>-</#f87171>";
        String verb = isJoin ? "bergabung ke server" : "meninggalkan server";

        String packRank = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, true, false);
        String fallbackRank = com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(rankKey, false, false);

        Component packMsg = mm.deserialize(sign + " " + packRank + " " + identity + " <#64748b>·</#64748b> <white>" + safeName + "</white> <#94a3b8>" + verb + "</#94a3b8>");
        Component fallbackMsg = mm.deserialize(sign + " " + fallbackRank + " " + identity + " <#64748b>·</#64748b> <white>" + safeName + "</white> <#94a3b8>" + verb + "</#94a3b8>");

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            boolean viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(viewer.getUniqueId());
            viewer.sendMessage(viewerHasPack ? packMsg : fallbackMsg);
        }
        Bukkit.getConsoleSender().sendMessage(fallbackMsg);
    }

    private String resolveRankKey(Player player) {
        if (plugin.getApi() != null) {
            try {
                String k = plugin.getApi().getPlayerRankKey(player.getUniqueId());
                if (k != null && !k.isBlank()) return k;
            } catch (Throwable ignored) {}
        }
        return player.isOp() ? "ancestor" : "wanderer";
    }

    private String resolveUnifiedIdentity(Player player, String rankKey) {
        if (plugin.getApi() != null) {
            try {
                var prof = plugin.getApi().getPlayerChatProfile(player.getUniqueId());
                if (prof != null) {
                    String rawTitle = prof.activeTitle() != null ? prof.activeTitle() : prof.levelTitle();
                    return com.apexsions.core.api.IdentityFormatter.formatChatIdentityMiniMessage(
                            rawTitle, prof.kingdomKey(), prof.kingdomDisplayName(), rankKey, prof.isMonarch()
                    );
                }
                return plugin.getApi().getUnifiedTitleOfKingdomFormatted(player.getUniqueId());
            } catch (Throwable ignored) {}
        }
        return "<#94a3b8>Novice</#94a3b8>";
    }

    /**
     * Handle player join: enforce vanish visibility and hide vanished players from newcomers.
     */
    public void handlePlayerJoin(Player joiner) {
        UUID uuid = joiner.getUniqueId();
        boolean isVanishedJoin = isVanished(uuid);

        if (isVanishedJoin) {
            joiner.setCollidable(false);
            joiner.setSleepingIgnored(true);
            joiner.setAllowFlight(true);
            joiner.setMetadata("vanished", new FixedMetadataValue(plugin, true));
            joiner.setMetadata("vanish", new FixedMetadataValue(plugin, true));
            notifyTabVanish(joiner, true);
            syncEssentialsVanish(joiner, true);

            // Hide the vanished joiner from everyone except staff
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.getUniqueId().equals(uuid)) continue;
                if (!viewer.hasPermission(Permissions.VANISH_SEE)) {
                    viewer.hidePlayer(plugin, joiner);
                } else {
                    viewer.showPlayer(plugin, joiner);
                }
            }

            // Remind the staff member
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (joiner.isOnline()) {
                    joiner.sendMessage(mm.deserialize(
                            "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <gray>Kamu masuk dalam mode <red>vanish</red>. Pesan join tidak disiarkan.</gray>"
                    ));
                    joiner.playSound(joiner.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.7f, 1.2f);
                }
            }, 10L);
        }

        // Hide other vanished players from this new player if they don't have see permission
        boolean canSee = joiner.hasPermission(Permissions.VANISH_SEE);
        for (UUID vUuid : vanishedPlayers) {
            if (vUuid.equals(uuid)) continue;
            Player vPlayer = Bukkit.getPlayer(vUuid);
            if (vPlayer != null && vPlayer.isOnline()) {
                if (!canSee) {
                    joiner.hidePlayer(plugin, vPlayer);
                } else {
                    joiner.showPlayer(plugin, vPlayer);
                }
            }
        }
    }

    public void handleWorldChange(Player player) {
        if (!isVanished(player)) return;
        UUID uuid = player.getUniqueId();

        // Re-enforce hidePlayer across world transfers
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(uuid)) continue;
            if (!viewer.hasPermission(Permissions.VANISH_SEE)) {
                viewer.hidePlayer(plugin, player);
            } else {
                viewer.showPlayer(plugin, player);
            }
        }
        player.setCollidable(false);
    }

    private void startReminderTask() {
        this.reminderTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (vanishedPlayers.isEmpty()) return;
            Component bar = mm.deserialize(
                    "<#f5c542>Vanish</#f5c542> <dark_gray>·</dark_gray> <red>Mode Vanish Aktif</red> <gray>(Tak terlihat oleh pemain biasa)</gray>"
            );
            for (UUID uuid : vanishedPlayers) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) {
                    p.sendActionBar(bar);
                }
            }
        }, 40L, 40L);
    }

    public void shutdown() {
        if (reminderTask != null && !reminderTask.isCancelled()) {
            reminderTask.cancel();
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.removeMetadata("vanished", plugin);
            p.removeMetadata("vanish", plugin);
        }
        saveData();
    }

    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        List<String> list = config.getStringList("vanished-uuids");
        for (String s : list) {
            try {
                vanishedPlayers.add(UUID.fromString(s));
            } catch (Exception ignored) {}
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isVanished(p.getUniqueId())) {
                p.setMetadata("vanished", new FixedMetadataValue(plugin, true));
                p.setMetadata("vanish", new FixedMetadataValue(plugin, true));
                notifyTabVanish(p, true);
            }
        }
    }

    private void notifyTabVanish(Player player, boolean vanished) {
        try {
            Class<?> tabApiClass = Class.forName("me.neznamy.tab.api.TabAPI");
            Object tabApi = tabApiClass.getMethod("getInstance").invoke(null);
            if (tabApi != null) {
                Object tabPlayer = tabApiClass.getMethod("getPlayer", UUID.class).invoke(tabApi, player.getUniqueId());
                if (tabPlayer != null) {
                    tabPlayer.getClass().getMethod("setVanished", boolean.class).invoke(tabPlayer, vanished);
                }
            }
        } catch (Throwable ignored) {
            // TAB plugin not loaded or differing version; Bukkit metadata handles vanish automatically
        }
    }

    private void syncEssentialsVanish(Player player, boolean vanish) {
        if (player == null) return;
        try {
            org.bukkit.plugin.Plugin ess = Bukkit.getPluginManager().getPlugin("Essentials");
            if (ess != null && ess.isEnabled()) {
                Object user = ess.getClass().getMethod("getUser", Player.class).invoke(ess, player);
                if (user != null) {
                    user.getClass().getMethod("setVanished", boolean.class).invoke(user, vanish);
                }
            }
        } catch (Throwable ignored) {
            // Essentials not installed or reflection failed gracefully
        }
    }

    private void saveData() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("vanished-uuids", vanishedPlayers.stream().map(UUID::toString).collect(Collectors.toList()));
        try {
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal menyimpan data vanished players: " + e.getMessage());
        }
    }
}
