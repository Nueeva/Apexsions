package com.apexsions.core.vote;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.integration.DiscordBridgeUtil;
import com.apexsions.core.level.xp.XpSource;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Persistent Vote Party manager for ApexsionsCore.
 * Tracks cumulative votes from NuVotifier, WebBridge, and admin triggers,
 * automatically firing a server-wide Vote Party (Global Fishing Surge + 2x Vote Key + Rp 5.000 + 250 XP)
 * and broadcasting to DiscordSRV when the threshold is reached.
 */
public class VotePartyManager {

    public static final int DEFAULT_THRESHOLD = 20;
    public static final int PARTY_SURGE_MINUTES = 10;
    public static final int PARTY_VOTE_KEYS = 2;
    public static final long PARTY_RUPIAH = 5_000L;
    public static final long PARTY_XP = 250L;

    private final ApexsionsCorePlugin plugin;
    private final File storageFile;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final AtomicBoolean saveScheduled = new AtomicBoolean(false);

    private int threshold = DEFAULT_THRESHOLD;
    private int currentVotes = 0;
    private int totalParties = 0;
    private long lastPartyEpochMs = 0L;

    public VotePartyManager(ApexsionsCorePlugin plugin) {
        this(plugin, new File(plugin.getDataFolder(), "voteparty.yml"));
    }

    public VotePartyManager(ApexsionsCorePlugin plugin, File storageFile) {
        this.plugin = plugin;
        this.storageFile = storageFile;
        load();
    }

    public synchronized void load() {
        if (!storageFile.exists()) {
            this.threshold = DEFAULT_THRESHOLD;
            this.currentVotes = 0;
            this.totalParties = 0;
            this.lastPartyEpochMs = 0L;
            return;
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(storageFile);
        this.threshold = Math.max(1, cfg.getInt("threshold", DEFAULT_THRESHOLD));
        this.currentVotes = Math.max(0, cfg.getInt("current-votes", 0));
        this.totalParties = Math.max(0, cfg.getInt("total-parties", 0));
        this.lastPartyEpochMs = Math.max(0L, cfg.getLong("last-party-epoch", 0L));
    }

    public synchronized int getThreshold() {
        return threshold;
    }

    public synchronized void setThreshold(int threshold) {
        this.threshold = Math.max(1, threshold);
        scheduleSave();
    }

    public synchronized int getCurrentVotes() {
        return currentVotes;
    }

    public synchronized int getRemainingVotes() {
        return Math.max(0, threshold - currentVotes);
    }

    public synchronized int getTotalParties() {
        return totalParties;
    }

    /**
     * Grants individual vote rewards (3x Vote Key + Rp 1.000) and advances Vote Party progress.
     * Must be invoked on the main thread.
     */
    public void processInboundVote(String username, String serviceName, @Nullable String address, @Nullable String timestamp) {
        if (username == null || username.isBlank()) return;
        String targetUser = username.trim();
        String safeService = (serviceName == null || serviceName.isBlank()) ? "Apexsions Vote" : serviceName.trim();

        Player resolvedOnline = com.apexsions.core.util.PlayerResolver.resolveOnline(targetUser);
        String resolvedName = resolvedOnline != null ? resolvedOnline.getName() : targetUser;

        // 1. Grant 3x Vote Crate Keys + Rp 1.000
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crates key give " + resolvedName + " vote 3");
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "ecoadmin give " + resolvedName + " 1000 rupiah");

        // 2. Personal notification if online
        Player player = resolvedOnline != null ? resolvedOnline : Bukkit.getPlayerExact(targetUser);
        if (player != null && player.isOnline()) {
            Component alert = mm.deserialize(
                    "<#f5c542>Vote</#f5c542> <dark_gray>·</dark_gray> <green>Terima kasih telah mendukung Apexsions!</green> " +
                    "<gray>Hadiah diterima:</gray> <gold>3x Vote Key</gold> <dark_gray>+</dark_gray> <green>Rp 1.000</green>."
            );
            player.sendMessage(alert);
            if (player.getLocation() != null) {
                player.playSound(player.getLocation(), "minecraft:ui.toast.challenge_complete", 1.0f, 1.0f);
            }
        }

        // 3. Report to WebBridge asynchronously if active
        if (plugin != null && plugin.getWebBridgeService() != null) {
            plugin.getWebBridgeService().reportInboundVoteAsync(
                    targetUser,
                    safeService,
                    address != null ? address : "in-game",
                    timestamp != null ? timestamp : String.valueOf(System.currentTimeMillis() / 1000L)
            );
        }

        // 4. Advance Vote Party counter
        recordVote(targetUser, safeService);
    }

    /**
     * Increments Vote Party counter by 1 and fires Vote Party automatically upon reaching threshold.
     *
     * @return true if this vote triggered a Vote Party
     */
    public boolean recordVote(String username, @Nullable String serviceName) {
        boolean partyTriggered;
        int snapshotCurrent;
        int snapshotThreshold;
        synchronized (this) {
            currentVotes++;
            snapshotThreshold = threshold;
            if (currentVotes >= threshold) {
                currentVotes = 0;
                totalParties++;
                lastPartyEpochMs = System.currentTimeMillis();
                partyTriggered = true;
                snapshotCurrent = snapshotThreshold;
            } else {
                partyTriggered = false;
                snapshotCurrent = currentVotes;
            }
        }
        scheduleSave();

        String safePlayer = (username == null || username.isBlank()) ? "Warga" : username.trim();
        if (!partyTriggered) {
            if (Bukkit.getServer() != null) {
                Player voter = Bukkit.getPlayerExact(safePlayer);
                if (voter != null && plugin != null && plugin.getApi() != null) {
                    String voterRank = plugin.getApi().getPlayerRankKey(voter.getUniqueId());
                    plugin.getApi().broadcastPerViewer(hasPack -> mm.deserialize(
                            "<#f5c542>Vote Party</#f5c542> <dark_gray>·</dark_gray> "
                                    + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(voterRank, hasPack)
                                    + " <white><player></white> <gray>baru saja vote!</gray> "
                                    + "<gold>" + snapshotCurrent + "/" + snapshotThreshold + "</gold> "
                                    + "<dark_gray>(" + (snapshotThreshold - snapshotCurrent) + " lagi)</dark_gray>",
                            Placeholder.unparsed("player", safePlayer)
                    ));
                } else {
                    Bukkit.broadcast(mm.deserialize(
                            "<#f5c542>Vote Party</#f5c542> <dark_gray>·</dark_gray> <white><player></white> <gray>baru saja vote!</gray> "
                                    + "<gold>" + snapshotCurrent + "/" + snapshotThreshold + "</gold> "
                                    + "<dark_gray>(" + (snapshotThreshold - snapshotCurrent) + " lagi)</dark_gray>",
                            Placeholder.unparsed("player", safePlayer)
                    ));
                }
            }
            if (plugin != null && plugin.getNativeToastManager() != null) {
                Player toastVoter = Bukkit.getServer() != null ? Bukkit.getPlayerExact(safePlayer) : null;
                if (toastVoter != null) {
                    plugin.getNativeToastManager().sendToast(
                            toastVoter,
                            com.apexsions.core.ui.NativeToastManager.ToastFrame.GOAL,
                            new org.bukkit.inventory.ItemStack(org.bukkit.Material.AMETHYST_SHARD),
                            "<#f5c542><bold>Terima Kasih Telah Vote!</bold></#f5c542>",
                            "<gray>Progres Vote Party: <white>" + snapshotCurrent + "/" + snapshotThreshold + "</white></gray>"
                    );
                }
            }
            return false;
        }

        executeVoteParty(safePlayer);
        return true;
    }

    /**
     * Admin manual Vote Party launch (does not reset counter unless desired).
     */
    public void forceStartVoteParty(String triggeredBy) {
        synchronized (this) {
            totalParties++;
            lastPartyEpochMs = System.currentTimeMillis();
        }
        scheduleSave();
        executeVoteParty(triggeredBy);
    }

    private void executeVoteParty(@Nullable String triggerName) {
        if (Bukkit.getServer() == null) return;
        String safeTrigger = (triggerName == null || triggerName.isBlank()) ? "Komunitas" : triggerName.trim();

        // 1. Server-wide announcement + V5.6 Vote Party Toast & music stinger
        if (plugin != null && plugin.getAudioManager() != null) {
            plugin.getAudioManager().triggerEventStinger(25_000L);
        }
        if (plugin != null && plugin.getNativeToastManager() != null) {
            plugin.getNativeToastManager().broadcastToast(
                    com.apexsions.core.ui.NativeToastManager.ToastFrame.CHALLENGE,
                    new org.bukkit.inventory.ItemStack(org.bukkit.Material.FIREWORK_ROCKET),
                    "<#f5c542><bold>✦ VOTE PARTY AKTIF! ✦</bold></#f5c542>",
                    "<aqua>2x Key + Rp 5.000 + Fishing Surge!</aqua>",
                    true, "voteparty"
            );
        }
        Bukkit.broadcast(mm.deserialize(
                "<newline><gradient:#f59e0b:#fde047><bold>✦ VOTE PARTY APEXSIONS AKTIF! ✦</bold></gradient><newline>"
                        + "<gray>Target tercapai bersama <white><trigger></white>! Semua pemain online menerima:</gray><newline>"
                        + "  <gold>• 2x Vote Key</gold> <dark_gray>+</dark_gray> <green>Rp 5.000</green> <dark_gray>+</dark_gray> <aqua>250 Core XP</aqua><newline>"
                        + "  <aqua>• Global Fishing Surge <bold>" + PARTY_SURGE_MINUTES + " Menit</bold> (+50% Rare Fish & Treasure!)</aqua><newline>",
                Placeholder.unparsed("trigger", safeTrigger)
        ));

        // 2. Launch 10-minute Global Fishing Surge if ApexsionsFishing is loaded
        if (Bukkit.getPluginManager() != null && Bukkit.getPluginManager().isPluginEnabled("ApexsionsFishing")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "fish surge start " + PARTY_SURGE_MINUTES + " VoteParty");
        }

        // 3. Distribute rewards to every online player
        int rewardedCount = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.isOnline()) continue;
            rewardedCount++;
            String name = online.getName();
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "crates key give " + name + " vote " + PARTY_VOTE_KEYS);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "ecoadmin give " + name + " " + PARTY_RUPIAH + " rupiah");
            if (plugin != null && plugin.getXpService() != null) {
                try {
                    plugin.getXpService().awardXp(online.getUniqueId(), PARTY_XP, XpSource.CUSTOM);
                } catch (Throwable ignored) {}
            }
            if (online.getLocation() != null) {
                online.playSound(online.getLocation(), "minecraft:ui.toast.challenge_complete", 0.95f, 1.15f);
                if (plugin != null && plugin.getVfxDisplayManager() != null) {
                    plugin.getVfxDisplayManager().playJackpotBurst(online.getLocation());
                }
            }
        }

        // 4. Broadcast to DiscordSRV global channel
        DiscordBridgeUtil.sendGlobalAnnouncement(
                "🎉 **VOTE PARTY APEXSIONS AKTIF!**\n"
                        + "Target vote tercapai (pemicu: **" + safeTrigger + "**)!\n"
                        + "🎁 **" + rewardedCount + " pemain online** menerima **2x Vote Key + Rp 5.000 + 250 XP**\n"
                        + "🎣 **Global Fishing Surge " + PARTY_SURGE_MINUTES + " menit** langsung aktif di `apexsions.com`!"
        );
    }

    public String renderProgressBar() {
        int cur;
        int max;
        synchronized (this) {
            cur = currentVotes;
            max = Math.max(1, threshold);
        }
        int filled = (int) Math.round((Math.min(cur, max) / (double) max) * 10.0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "<#f5c542>■</#f5c542>" : "<dark_gray>■</dark_gray>");
        }
        return sb.toString();
    }

    private void scheduleSave() {
        if (plugin == null || !plugin.isEnabled() || Bukkit.getServer() == null) {
            saveSync();
            return;
        }
        if (saveScheduled.compareAndSet(false, true)) {
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
                saveScheduled.set(false);
                saveSync();
            }, 40L);
        }
    }

    public synchronized void saveSync() {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("threshold", threshold);
        cfg.set("current-votes", currentVotes);
        cfg.set("total-parties", totalParties);
        cfg.set("last-party-epoch", lastPartyEpochMs);
        try {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            cfg.save(storageFile);
        } catch (IOException e) {
            if (plugin != null && plugin.getLogger() != null) {
                plugin.getLogger().log(Level.WARNING, "[VoteParty] Failed to save voteparty.yml: " + e.getMessage());
            }
        }
    }
}
