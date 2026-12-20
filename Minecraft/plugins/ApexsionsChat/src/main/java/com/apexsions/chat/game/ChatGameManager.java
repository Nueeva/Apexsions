package com.apexsions.chat.game;

import com.apexsions.chat.ApexsionsChatPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class ChatGameManager {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final AtomicReference<ChatGame> activeGame = new AtomicReference<>(null);
    private final AtomicBoolean winnerClaimed = new AtomicBoolean(false);
    private long gameStartTime = 0L;
    private BukkitTask timeoutTask;
    private BukkitTask loopTask;
    private final Random random = new Random();

    public ChatGameManager(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    public void startScheduler() {
        stopScheduler();
        scheduleNextGame();
    }

    public void stopScheduler() {
        if (loopTask != null && !loopTask.isCancelled()) {
            loopTask.cancel();
        }
        if (timeoutTask != null && !timeoutTask.isCancelled()) {
            timeoutTask.cancel();
        }
        activeGame.set(null);
    }

    private void scheduleNextGame() {
        FileConfiguration config = plugin.getConfigManager().getGamesConfig();
        if (!config.getBoolean("games.enabled", true)) {
            return;
        }

        int minSec = config.getInt("games.minimum-interval-seconds", 300);
        int maxSec = config.getInt("games.maximum-interval-seconds", 600);
        int delaySec = minSec + random.nextInt(Math.max(1, (maxSec - minSec) + 1));

        loopTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (Bukkit.getOnlinePlayers().isEmpty()) {
                scheduleNextGame();
                return;
            }
            startRandomGame();
        }, delaySec * 20L);
    }

    public void startRandomGame() {
        if (activeGame.get() != null) return;

        FileConfiguration config = plugin.getConfigManager().getGamesConfig();
        int unscrambleWeight = config.getInt("games.unscramble.weight", 50);
        int mathWeight = config.getInt("games.math.weight", 50);
        int totalWeight = unscrambleWeight + mathWeight;

        ChatGame game;
        if (random.nextInt(totalWeight) < unscrambleWeight) {
            List<String> pool = config.getStringList("games.unscramble.words");
            game = new UnscrambleGame(pool);
        } else {
            int minOp = config.getInt("games.math.min-operators", 1);
            int maxOp = config.getInt("games.math.max-operators", 3);
            List<String> ops = config.getStringList("games.math.operators");
            int minNum = config.getInt("games.math.min-number", 1);
            int maxNum = config.getInt("games.math.max-number", 50);
            game = new QuickMathGame(minOp, maxOp, ops, minNum, maxNum);
        }

        winnerClaimed.set(false);
        activeGame.set(game);
        gameStartTime = System.currentTimeMillis();

        // Broadcast prompt to all online players
        Component prompt = game.getPromptComponent();
        Bukkit.broadcast(prompt);

        // Sound alert
        if (plugin.getConfigManager().getMainConfig().getBoolean("sounds.game-start.enabled", true)) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            }
        }

        // Timeout task
        int timeoutSec = config.getInt("games.timeout-seconds", 45);
        timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            ChatGame current = activeGame.getAndSet(null);
            if (current != null && !winnerClaimed.get()) {
                Bukkit.broadcast(miniMessage.deserialize(
                        "<dark_gray>[<gold>Kuis</gold>]</dark_gray> <gray>Waktu habis. Jawaban yang benar:</gray> <yellow>"
                                + current.getAnswer() + "</yellow>"
                ));
            }
            scheduleNextGame();
        }, timeoutSec * 20L);
    }

    public boolean checkAnswer(Player player, String message) {
        ChatGame game = activeGame.get();
        if (game == null) return false;

        if (game.isCorrect(message)) {
            // Atomic check to prevent race conditions
            if (winnerClaimed.compareAndSet(false, true)) {
                activeGame.set(null);
                if (timeoutTask != null) timeoutTask.cancel();

                double elapsedSeconds = (System.currentTimeMillis() - gameStartTime) / 1000.0;
                String timeFormatted = String.format("%.1f", elapsedSeconds);

                // Determine XP amount
                FileConfiguration config = plugin.getConfigManager().getGamesConfig();
                String gameKey = (game instanceof QuickMathGame) ? "math" : "unscramble";
                long defaultXp = config.getLong("games.rewards.xp.amount", 150);
                // Honor the per-game configured reward-xp value as-is.
                final long xp = config.getLong("games." + gameKey + ".reward-xp", defaultXp);
                boolean xpEnabled = config.getBoolean("games.rewards.xp.enabled", true) && xp > 0;

                String rewardText = xpEnabled
                        ? " <dark_gray>·</dark_gray> <yellow>+" + xp + " XP</yellow>"
                        : "";

                String winnerRank = (plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable())
                        ? plugin.getApexsionsCoreHook().getPlayerRankKey(player.getUniqueId())
                        : (plugin.getLuckPermsHook() != null ? plugin.getLuckPermsHook().getPlayerRankKey(player) : "wanderer");
                String safeWinner = miniMessage.escapeTags(player.getName());
                String safeAnswer = miniMessage.escapeTags(game.getAnswer());
                Component packWin = miniMessage.deserialize(
                        "<dark_gray>[<green>Kuis</green>]</dark_gray> "
                                + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(winnerRank, true)
                                + " <white>" + safeWinner + "</white> <gray>menjawab benar dalam</gray> <yellow>"
                                + timeFormatted + "d</yellow> <dark_gray>(</dark_gray><yellow>" + safeAnswer + "</yellow><dark_gray>)</dark_gray>"
                                + rewardText
                );
                Component fallbackWin = miniMessage.deserialize(
                        "<dark_gray>[<green>Kuis</green>]</dark_gray> "
                                + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(winnerRank, false)
                                + " <white>" + safeWinner + "</white> <gray>menjawab benar dalam</gray> <yellow>"
                                + timeFormatted + "d</yellow> <dark_gray>(</dark_gray><yellow>" + safeAnswer + "</yellow><dark_gray>)</dark_gray>"
                                + rewardText
                );
                for (Player viewer : Bukkit.getOnlinePlayers()) {
                    boolean hasPack = plugin.getApexsionsCoreHook() != null
                            && plugin.getApexsionsCoreHook().hasCustomResourcePack(viewer.getUniqueId());
                    viewer.sendMessage(hasPack ? packWin : fallbackWin);
                }
                Bukkit.getConsoleSender().sendMessage(fallbackWin);

                // Dispatch sound and rewards on main server thread
                Bukkit.getScheduler().runTask(plugin, () -> {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                    }
                    grantRewards(player, game, xp, xpEnabled);
                    try {
                        if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                            com.apexsions.core.api.ApexsionsCoreProvider.get().sendToast(
                                    player, "GOAL",
                                    new org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLD_INGOT),
                                    "<#f5c542><bold>Juara Kuis Chat!</bold></#f5c542>",
                                    "<gray>Jawaban benar: <yellow>" + safeAnswer + "</yellow></gray>"
                            );
                        }
                    } catch (Throwable ignored) {}
                });

                // Schedule next game
                scheduleNextGame();
                return true;
            }
        }
        return false;
    }

    private void grantRewards(Player player, ChatGame game, long xp, boolean xpEnabled) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> grantRewards(player, game, xp, xpEnabled));
            return;
        }

        FileConfiguration config = plugin.getConfigManager().getGamesConfig();

        // 1. ApexsionsCore XP Reward (Level EXP)
        if (xpEnabled) {
            plugin.getApexsionsCoreHook().addXp(player.getUniqueId(), xp);
            int currentLvl = plugin.getApexsionsCoreHook().getPlayerLevel(player.getUniqueId());
            if (player.isOnline()) {
                player.sendMessage(miniMessage.deserialize(
                        "<green>Hadiah Kuis:</green> <yellow>+" + xp + " XP</yellow> <dark_gray>·</dark_gray> <gray>Level saat ini: <gold>Lv. " + currentLvl + "</gold></gray>"
                ));
            }
        }

        // 2. Vault Economy Reward (disabled by default, level exp only)
        double money = config.getDouble("games.rewards.vault-money.amount", 0);
        if (config.getBoolean("games.rewards.vault-money.enabled", false) && money > 0) {
            if (plugin.getVaultHook() != null && plugin.getVaultHook().hasEconomy()) {
                plugin.getVaultHook().deposit(player, money);
                if (player.isOnline()) {
                    player.sendMessage(miniMessage.deserialize("<green>✓ <yellow>+Rp " + String.format("%,.0f", money) + "</yellow> berhasil ditambahkan ke saldo Rupiah!</green>"));
                }
            }
        }

        // 3. Command Rewards (filter out gold_nugget)
        List<String> commands = config.getStringList("games.rewards.commands");
        for (String cmd : commands) {
            if (cmd != null && !cmd.isBlank() && !cmd.toLowerCase().contains("gold_nugget")) {
                String executable = cmd.replace("{player}", player.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), executable);
            }
        }
    }

    public boolean isGameActive() {
        return activeGame.get() != null;
    }
}
