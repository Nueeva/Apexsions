package com.apexsions.core.integration;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Integration layer for reading LuckPerms rank, prefix, and metadata.
 */
public class LuckPermsHook {

    private final ApexsionsCorePlugin plugin;
    private LuckPerms luckPerms;
    private LuckPermsRankProvisioner rankProvisioner;
    private boolean available = false;
    private final Map<UUID, Boolean> staffCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> rankTestOriginalBackup = new ConcurrentHashMap<>();

    public static final List<String> OFFICIAL_RANKS = List.of(
            "ancestor", "architect", "overseer", "duke", "warden", "herald",
            "sions", "emperor", "sovereign", "archon", "ascendant", "wanderer"
    );

    public LuckPermsHook(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                this.luckPerms = LuckPermsProvider.get();
                this.rankProvisioner = new LuckPermsRankProvisioner(plugin, luckPerms);
                this.available = true;
                plugin.getLogger().info("LuckPerms hook initialized successfully.");
                
                // Automatically and idempotently provision managed rank hierarchy
                rankProvisioner.provisionRanksAsync();

                // Listen for LuckPerms rank / group / node changes to automatically update nametags
                this.luckPerms.getEventBus().subscribe(plugin, net.luckperms.api.event.user.UserDataRecalculateEvent.class, event -> {
                    UUID uId = event.getUser().getUniqueId();
                    invalidateStaffCache(uId);
                    Player p = Bukkit.getPlayer(uId);
                    if (p != null && p.isOnline() && plugin.getRankAnimationManager() != null) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (p.isOnline()) {
                                plugin.getRankAnimationManager().updatePlayerNameplate(p);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                plugin.getLogger().warning("Could not hook into LuckPerms: " + e.getMessage());
                this.available = false;
            }
        } else {
            this.available = false;
            plugin.getLogger().info("LuckPerms not found. Defaulting rank resolution to config values.");
        }
    }

    public LuckPermsRankProvisioner getRankProvisioner() {
        return rankProvisioner;
    }

    public boolean isAvailable() {
        return available && luckPerms != null;
    }

    public String getPlayerRankKey(Player player) {
        if (!isAvailable() || player == null) {
            return player != null && player.isOp() ? "ancestor" : "wanderer";
        }
        try {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) {
                String highestGroup = "wanderer";
                int highestWeight = -1;

                // 1. Check all inherited groups in user's nodes
                for (net.luckperms.api.node.Node node : user.getNodes()) {
                    if (node instanceof net.luckperms.api.node.types.InheritanceNode inh) {
                        String grp = inh.getGroupName().toLowerCase().trim();
                        int weight = getRankWeight(grp);
                        if (weight > highestWeight) {
                            highestWeight = weight;
                            highestGroup = grp;
                        }
                    }
                }

                // 2. Check primary group as fallback
                String primaryGroup = user.getPrimaryGroup();
                if (primaryGroup != null && !primaryGroup.isEmpty()) {
                    String pGrp = primaryGroup.toLowerCase().trim();
                    int weight = getRankWeight(pGrp);
                    if (weight > highestWeight) {
                        highestWeight = weight;
                        highestGroup = pGrp;
                    }
                }

                if (highestGroup.equalsIgnoreCase("default")) {
                    highestGroup = "wanderer";
                }
                return highestGroup;
            }
        } catch (Exception ignored) {}
        return player.isOp() ? "ancestor" : "wanderer";
    }

    public String getPlayerRankDisplayName(UUID uuid) {
        String groupKey = getPlayerRankKey(uuid);
        var ranksConfig = plugin.getConfigManager().getRanksConfig();
        if (ranksConfig != null && ranksConfig.contains("ranks." + groupKey + ".display-name")) {
            return ranksConfig.getString("ranks." + groupKey + ".display-name", capitalize(groupKey));
        }
        return capitalize(groupKey);
    }

    public int getRankWeight(String rankKey) {

        if (rankKey == null) return 0;
        return switch (rankKey.toLowerCase().trim()) {
            case "ancestor", "owner", "founder" -> 100;
            case "architect", "overseer", "duke", "developer", "dev" -> 95;
            case "warden", "admin", "headadmin" -> 90;
            case "herald", "mod", "moderator", "helper", "staff", "conclave" -> 80;
            case "sions" -> 70;
            case "emperor" -> 60;
            case "sovereign" -> 50;
            case "archon" -> 40;
            case "ascendant" -> 30;
            case "wanderer" -> 10;
            default -> 5;
        };
    }

    /**
     * Checks if a player is server admin, staff, or exempt from public leaderboards.
     */
    public boolean isStaffOrAdmin(UUID uuid) {
        if (uuid == null) return false;
        Boolean cached = staffCache.get(uuid);
        if (cached != null) return cached;

        boolean result = computeIsStaffOrAdmin(uuid);
        staffCache.put(uuid, result);
        return result;
    }

    private boolean computeIsStaffOrAdmin(UUID uuid) {
        if (uuid == null) return false;

        // 1. Direct OP check
        OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
        if (op != null && op.isOp()) {
            return true;
        }

        // 2. Operators list check (covers offline OPs in ops.json)
        try {
            for (OfflinePlayer operator : Bukkit.getOperators()) {
                if (uuid.equals(operator.getUniqueId())) {
                    return true;
                }
                if (op != null && op.getName() != null && op.getName().equalsIgnoreCase(operator.getName())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        // 3. Online player permissions and OP
        Player onlineP = Bukkit.getPlayer(uuid);
        if (onlineP != null && (onlineP.isOp() 
                || onlineP.hasPermission(Permissions.ADMIN)
                || onlineP.hasPermission(Permissions.STAFF)
                || onlineP.hasPermission(Permissions.ADMIN)
                || onlineP.hasPermission(Permissions.CONCLAVE)
                || onlineP.hasPermission(Permissions.LEADERBOARD_EXEMPT))) {
            return true;
        }

        // 4. Name-based match for server founders and staff (case-insensitive & handles Bedrock dot prefix)
        if (op != null && op.getName() != null) {
            String name = op.getName().toLowerCase(java.util.Locale.ROOT).replaceAll("^[.*_]+", "");
            if (name.contains("nueeva") || name.contains("nuevaid") || name.contains("rifqi") 
                    || name.contains("friell") || name.contains("favian") || name.contains("fanerf") 
                    || name.contains("kazrienvall")) {
                return true;
            }
        }

        // 5. LuckPerms user permission and node inspection
        if (isAvailable()) {
            try {
                User user = luckPerms.getUserManager().getUser(uuid);
                if (user == null) {
                    user = luckPerms.getUserManager().loadUser(uuid).join();
                }
                if (user != null) {
                    String primary = user.getPrimaryGroup();
                    if (getRankWeight(primary) >= 80) {
                        return true;
                    }
                    for (net.luckperms.api.node.Node node : user.getNodes()) {
                        if (node instanceof net.luckperms.api.node.types.InheritanceNode inh) {
                            if (getRankWeight(inh.getGroupName()) >= 80) {
                                return true;
                            }
                        }
                        String key = node.getKey().toLowerCase(java.util.Locale.ROOT);
                        if (key.startsWith("group.")) {
                            String grp = key.substring(6);
                            if (getRankWeight(grp) >= 80) {
                                return true;
                            }
                        }
                        if (key.equals(Permissions.ADMIN) || key.equals(Permissions.STAFF)
                                || key.equals(Permissions.CONCLAVE)
                                || key.equals(Permissions.LEADERBOARD_EXEMPT)) {
                            return true;
                        }
                    }
                    try {
                        if (user.getCachedData().getPermissionData().checkPermission(Permissions.ADMIN).asBoolean()
                                || user.getCachedData().getPermissionData().checkPermission(Permissions.STAFF).asBoolean()
                                || user.getCachedData().getPermissionData().checkPermission(Permissions.ADMIN).asBoolean()
                                || user.getCachedData().getPermissionData().checkPermission(Permissions.CONCLAVE).asBoolean()
                                || user.getCachedData().getPermissionData().checkPermission(Permissions.LEADERBOARD_EXEMPT).asBoolean()) {
                            return true;
                        }
                    } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    public void invalidateStaffCache(UUID uuid) {
        if (uuid != null) {
            staffCache.remove(uuid);
        }
    }

    public boolean isConclaveStaff(Player player) {
        if (player == null) return false;
        if (player.isOp()) return true;
        if (player.hasPermission(Permissions.ADMIN) || player.hasPermission(Permissions.STAFF) || player.hasPermission(Permissions.CONCLAVE)) {
            return true;
        }
        String rankKey = getPlayerRankKey(player);
        return getRankWeight(rankKey) >= 80;
    }

    public boolean isConclaveStaff(java.util.UUID uuid) {
        if (uuid == null) return false;
        return isStaffOrAdmin(uuid);
    }

    public String getPlayerRankKey(UUID uuid) {
        if (uuid == null) return "wanderer";
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return getPlayerRankKey(online);
        }
        if (!isAvailable()) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
            return (op != null && op.isOp()) ? "ancestor" : "wanderer";
        }
        try {
            User user = luckPerms.getUserManager().getUser(uuid);
            if (user == null) {
                user = luckPerms.getUserManager().loadUser(uuid).join();
            }
            if (user != null) {
                String highestGroup = "wanderer";
                int highestWeight = -1;
                for (net.luckperms.api.node.Node node : user.getNodes()) {
                    if (node instanceof net.luckperms.api.node.types.InheritanceNode inh) {
                        String grp = inh.getGroupName().toLowerCase().trim();
                        int weight = getRankWeight(grp);
                        if (weight > highestWeight) {
                            highestWeight = weight;
                            highestGroup = grp;
                        }
                    } else if (node.getKey().toLowerCase().startsWith("group.")) {
                        String grp = node.getKey().substring(6).toLowerCase().trim();
                        int weight = getRankWeight(grp);
                        if (weight > highestWeight) {
                            highestWeight = weight;
                            highestGroup = grp;
                        }
                    }
                }
                String primary = user.getPrimaryGroup();
                if (primary != null && !primary.isEmpty()) {
                    int weight = getRankWeight(primary);
                    if (weight > highestWeight) {
                        highestGroup = primary.toLowerCase().trim();
                    }
                }
                return highestGroup.equalsIgnoreCase("default") ? "wanderer" : highestGroup;
            }
        } catch (Throwable ignored) {}
        OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
        return (op != null && op.isOp()) ? "ancestor" : "wanderer";
    }
    public String getPlayerRank(Player player) {
        if (!isAvailable() || player == null) {
            return plugin.getConfigManager().getDefaultRank();
        }

        String groupKey = getPlayerRankKey(player);
        var ranksConfig = plugin.getConfigManager().getRanksConfig();
        if (ranksConfig != null && ranksConfig.contains("ranks." + groupKey)) {
            return ranksConfig.getString("ranks." + groupKey + ".formatted-name",
                    ranksConfig.getString("ranks." + groupKey + ".display-name", capitalize(groupKey)));
        }

        try {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) {
                String prefix = user.getCachedData().getMetaData().getPrefix();
                if (prefix != null && !prefix.trim().isEmpty()) {
                    return convertLegacyToMiniMessage(prefix.trim());
                }
                String primaryGroup = user.getPrimaryGroup();
                if (primaryGroup != null && !primaryGroup.isEmpty()) {
                    return capitalize(primaryGroup);
                }
            }
        } catch (Exception ignored) {}

        return plugin.getConfigManager().getDefaultRank();
    }

    public String getPlayerRankDisplayName(Player player) {
        String groupKey = getPlayerRankKey(player);
        var ranksConfig = plugin.getConfigManager().getRanksConfig();
        if (ranksConfig != null && ranksConfig.contains("ranks." + groupKey + ".display-name")) {
            return ranksConfig.getString("ranks." + groupKey + ".display-name", capitalize(groupKey));
        }
        return capitalize(groupKey);
    }

    public String getPlayerRankColor(Player player) {
        String groupKey = getPlayerRankKey(player);
        var ranksConfig = plugin.getConfigManager().getRanksConfig();
        if (ranksConfig != null && ranksConfig.contains("ranks." + groupKey + ".color")) {
            return ranksConfig.getString("ranks." + groupKey + ".color", "#808080");
        }
        return "#808080";
    }

    public String getPlayerPrefix(Player player) {
        if (!isAvailable() || player == null) {
            return "";
        }

        try {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) {
                String prefix = user.getCachedData().getMetaData().getPrefix();
                if (prefix != null && !prefix.trim().isEmpty()) {
                    return convertLegacyToMiniMessage(prefix.trim());
                }
            }
        } catch (Exception ignored) {}

        return "";
    }

    public boolean isOfficialRank(String rankKey) {
        return rankKey != null && OFFICIAL_RANKS.contains(rankKey.toLowerCase(Locale.ROOT).trim());
    }

    public boolean hasActiveRankTest(UUID uuid) {
        return uuid != null && rankTestOriginalBackup.containsKey(uuid);
    }

    public Optional<String> getOriginalTestRank(UUID uuid) {
        if (uuid == null) return Optional.empty();
        return Optional.ofNullable(rankTestOriginalBackup.get(uuid));
    }

    /**
     * Asynchronously switches a player's managed Apexsions rank in LuckPerms.
     * Clears previous official rank inheritance nodes, assigns the target group,
     * updates primary group, and refreshes the player's nameplate on the main thread.
     */
    public CompletableFuture<Boolean> setPlayerRankAsync(UUID uuid, String targetRankKey) {
        if (!isAvailable() || uuid == null || !isOfficialRank(targetRankKey)) {
            return CompletableFuture.completedFuture(false);
        }
        String normalized = targetRankKey.toLowerCase(Locale.ROOT).trim();
        return luckPerms.getUserManager().modifyUser(uuid, user -> {
            user.data().clear(node -> {
                if (node instanceof net.luckperms.api.node.types.InheritanceNode inh) {
                    String grp = inh.getGroupName().toLowerCase(Locale.ROOT).trim();
                    return OFFICIAL_RANKS.contains(grp) || grp.equals("default");
                }
                return false;
            });
            user.data().add(net.luckperms.api.node.types.InheritanceNode.builder(normalized).build());
            user.setPrimaryGroup(normalized);
        }).thenApply(v -> {
            invalidateStaffCache(uuid);
            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p != null && p.isOnline()) {
                        p.recalculatePermissions();
                        if (plugin.getRankAnimationManager() != null) {
                            plugin.getRankAnimationManager().updatePlayerNameplate(p);
                        }
                    }
                });
            }
            return true;
        }).exceptionally(ex -> {
            plugin.getLogger().warning("Failed to switch LuckPerms rank for " + uuid + " -> " + normalized + ": " + ex.getMessage());
            return false;
        });
    }

    /**
     * Switches an admin's own rank for testing while remembering their original rank
     * so they can always restore it with one click or /ac rank restore.
     */
    public CompletableFuture<Boolean> switchSelfRankForTest(Player admin, String targetRankKey) {
        if (admin == null || !isOfficialRank(targetRankKey)) {
            return CompletableFuture.completedFuture(false);
        }
        String normalized = targetRankKey.toLowerCase(Locale.ROOT).trim();
        UUID uuid = admin.getUniqueId();
        String current = getPlayerRankKey(admin);
        String original = rankTestOriginalBackup.computeIfAbsent(uuid, k -> current);
        if (original.equalsIgnoreCase(normalized)) {
            rankTestOriginalBackup.remove(uuid);
        }
        return setPlayerRankAsync(uuid, normalized);
    }

    /**
     * Restores an admin's original rank after a self-testing session.
     */
    public CompletableFuture<Boolean> restoreOriginalRank(UUID uuid) {
        if (uuid == null) return CompletableFuture.completedFuture(false);
        String original = rankTestOriginalBackup.remove(uuid);
        if (original == null || original.isBlank()) {
            return CompletableFuture.completedFuture(false);
        }
        return setPlayerRankAsync(uuid, original);
    }

    /**
     * Restores any active self rank-test session when the player disconnects so staff
     * never remain stuck in a temporary test rank.
     */
    public void handleQuit(UUID uuid) {
        if (uuid == null) return;
        String original = rankTestOriginalBackup.remove(uuid);
        if (original != null && isAvailable()) {
            setPlayerRankAsync(uuid, original);
        }
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    private String convertLegacyToMiniMessage(String text) {
        if (text == null) return "";
        return text
                .replace("&0", "<black>").replace("§0", "<black>")
                .replace("&1", "<dark_blue>").replace("§1", "<dark_blue>")
                .replace("&2", "<dark_green>").replace("§2", "<dark_green>")
                .replace("&3", "<dark_aqua>").replace("§3", "<dark_aqua>")
                .replace("&4", "<dark_red>").replace("§4", "<dark_red>")
                .replace("&5", "<dark_purple>").replace("§5", "<dark_purple>")
                .replace("&6", "<gold>").replace("§6", "<gold>")
                .replace("&7", "<gray>").replace("§7", "<gray>")
                .replace("&8", "<dark_gray>").replace("§8", "<dark_gray>")
                .replace("&9", "<blue>").replace("§9", "<blue>")
                .replace("&a", "<green>").replace("§a", "<green>")
                .replace("&b", "<aqua>").replace("§b", "<aqua>")
                .replace("&c", "<red>").replace("§c", "<red>")
                .replace("&d", "<light_purple>").replace("§d", "<light_purple>")
                .replace("&e", "<yellow>").replace("§e", "<yellow>")
                .replace("&f", "<white>").replace("§f", "<white>")
                .replace("&l", "<bold>").replace("§l", "<bold>")
                .replace("&o", "<italic>").replace("§o", "<italic>")
                .replace("&n", "<underlined>").replace("§n", "<underlined>")
                .replace("&m", "<strikethrough>").replace("§m", "<strikethrough>")
                .replace("&r", "<reset>").replace("§r", "<reset>");
    }
}
