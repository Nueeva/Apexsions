package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingZone;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Interactive Roblox Fisch-inspired Shake + Tension & Balance Reel Minigame.
 * Supports both Java Edition (click or sneak hold) and Bedrock/Geyser (sneak hold or tap interact).
 */
public class FishingMinigameService {

    public static final int DEFAULT_TRACK_SLOTS = 24;
    private static final long SHAKE_COOLDOWN_MS = 220L;
    private static final long PULL_WINDOW_MS = 260L;

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, BukkitTask> minigameTasks = new ConcurrentHashMap<>();
    private final Map<UUID, MinigameSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastShakeEpochMs = new ConcurrentHashMap<>();
    private final Map<UUID, FishHook> manualHooks = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> shadowEchoCounter = new ConcurrentHashMap<>();

    public FishingMinigameService(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("settings.active-minigame.enabled", true);
    }

    public boolean allowJunkInstantCatch() {
        return plugin.getConfig().getBoolean("settings.active-minigame.allow-junk-instant-catch", true);
    }

    public int getShakeTickReduction() {
        return Math.max(4, plugin.getConfig().getInt("settings.active-minigame.shake-tick-reduction", 24));
    }

    public boolean hasActiveMinigame(@NotNull UUID uuid) {
        return activeSessions.containsKey(uuid);
    }

    public void registerManualHook(@NotNull Player player, @NotNull FishHook hook, @Nullable ItemStack rod) {
        UUID uuid = player.getUniqueId();
        manualHooks.put(uuid, hook);

        // Scale manual wait window by custom rod speed, vanilla Lure enchant, and Community Pond Aura
        int speedSec = plugin.getRodManager().getCatchSpeed(rod);
        int lureLvl = (rod != null && rod.getType() == Material.FISHING_ROD)
                ? rod.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.LURE)
                : 0;
        double aura = plugin.getZoneManager() != null ? plugin.getZoneManager().getCommunityAuraBonus(player.getLocation()) : 0.0;
        if (plugin.getRodManager().isCustomRod(rod) || lureLvl > 0 || aura > 0.0) {
            double effectiveSec = Math.max(3.5, (speedSec > 0 ? speedSec : 20) - (lureLvl * 1.2));
            effectiveSec = Math.max(3.0, effectiveSec * (1.0 - aura));
            int maxWait = Math.max(40, (int) Math.round(effectiveSec * 20.0));
            int minWait = Math.max(20, Math.min(maxWait - 10, (int) Math.round(maxWait * 0.55)));
            try {
                hook.setMinWaitTime(minWait);
                hook.setMaxWaitTime(maxWait);
                if (hook.getWaitTime() > maxWait) {
                    hook.setWaitTime(ThreadLocalRandom.current().nextInt(minWait, maxWait + 1));
                }
            } catch (Throwable ignored) {
                // Keep vanilla hook timing if runtime API differs
            }
        }
    }

    public void clearManualHook(@NotNull UUID uuid) {
        manualHooks.remove(uuid);
        lastShakeEpochMs.remove(uuid);
    }

    /**
     * Fisch-style "Shake": clicking Left-Click or pressing Sneak accelerates hook wait time.
     */
    public boolean tryShake(@NotNull Player player) {
        if (!isEnabled() || !plugin.isEnabled()) return false;
        UUID uuid = player.getUniqueId();
        if (hasActiveMinigame(uuid)) return false;

        FishHook hook = manualHooks.get(uuid);
        if (hook == null || !hook.isValid() || hook.isDead()) {
            hook = player.getFishHook();
        }
        if (hook == null || !hook.isValid() || hook.isDead()) {
            manualHooks.remove(uuid);
            return false;
        }
        if (plugin.getAfkFishingService().hasActiveSession(uuid)) {
            return false;
        }

        long now = System.currentTimeMillis();
        long prev = lastShakeEpochMs.getOrDefault(uuid, 0L);
        if (now - prev < SHAKE_COOLDOWN_MS) {
            return false;
        }

        int currentWait;
        try {
            currentWait = hook.getWaitTime();
        } catch (Throwable ignored) {
            return false;
        }
        if (currentWait <= 2) {
            return false;
        }

        lastShakeEpochMs.put(uuid, now);
        int reduction = getShakeTickReduction();
        int nextWait = Math.max(2, currentWait - reduction);
        try {
            hook.setWaitTime(nextWait);
        } catch (Throwable ignored) {
            return false;
        }

        Location splash = hook.getLocation();
        if (splash.getWorld() != null) {
            splash.getWorld().spawnParticle(Particle.SPLASH, splash, 8, 0.2, 0.1, 0.2, 0.05);
        }
        player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.45f, 1.35f);
        player.sendActionBar(mm.deserialize(
                "<aqua><bold>SHAKE!</bold></aqua> <gray>Sisa tunggu <yellow>"
                        + String.format(Locale.US, "%.1fs", nextWait / 20.0)
                        + "</yellow> <dark_gray>|</dark_gray> <white>Klik Kiri / Shift</white></gray>"));
        if (plugin.getTutorialService() != null) {
            plugin.getTutorialService().completeFirstShake(player);
        }
        return true;
    }

    public void triggerPull(@NotNull Player player) {
        MinigameSession session = activeSessions.get(player.getUniqueId());
        if (session == null) return;
        session.lastPullEpochMs = System.currentTimeMillis();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 1.45f);
    }

    public void startMinigame(@NotNull Player player,
                              @Nullable ItemStack rod,
                              @Nullable FishingZone zone,
                              @NotNull LootGenerator.CatchResult pendingResult) {
        if (!plugin.isEnabled()) return;
        UUID uuid = player.getUniqueId();
        cancelSession(uuid, null);
        clearManualHook(uuid);

        double control = plugin.getRodManager().getControl(rod);
        double resilience = plugin.getRodManager().getResilience(rod);
        String passive = plugin.getRodManager().getPassive(rod);
        FishRarity rarity = pendingResult.lootItem.getRarity();

        double barHalfWidth = calculateBarHalfWidth(control, rarity);
        int autoReelLvl = getCustomEnchantLevel(rod, "autoreel");
        double startProgress = Math.min(0.48, 0.28 + Math.min(2, autoReelLvl) * 0.10);
        MinigamePhysicsState physics = new MinigamePhysicsState(
                0.50,
                0.0,
                barHalfWidth,
                0.52,
                0.58,
                0.50,
                startProgress,
                resilience,
                rarity
        );

        int startPct = (int) Math.round(startProgress * 100.0);
        BossBar bossBar = BossBar.bossBar(
                mm.deserialize("<aqua><bold>Fisch Reel</bold></aqua> <dark_gray>|</dark_gray> "
                        + pendingResult.lootItem.getDisplayName() + " <dark_gray>|</dark_gray> <yellow>" + startPct + "%</yellow>"),
                (float) startProgress,
                BossBar.Color.YELLOW,
                BossBar.Overlay.NOTCHED_10
        );
        player.showBossBar(bossBar);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.85f, 1.25f);
        if (plugin.getTutorialService() != null) {
            plugin.getTutorialService().promptOnFirstMinigame(player);
        }

        MinigameSession session = new MinigameSession(
                player,
                rod != null ? rod.clone() : null,
                zone,
                pendingResult,
                passive,
                physics,
                bossBar
        );
        activeSessions.put(uuid, session);

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tickSession(uuid), 1L, 2L);
        minigameTasks.put(uuid, task);
    }

    private void tickSession(@NotNull UUID uuid) {
        MinigameSession session = activeSessions.get(uuid);
        if (session == null) return;

        Player player = Bukkit.getPlayer(uuid);
        if (player == null || !player.isOnline() || player.isDead()) {
            cancelSession(uuid, null);
            return;
        }

        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        if (main.getType() != Material.FISHING_ROD && off.getType() != Material.FISHING_ROD) {
            cancelSession(uuid, "<red>Tali terlepas! Joran tidak lagi dipegang.</red>");
            return;
        }

        long now = System.currentTimeMillis();
        boolean pulling = player.isSneaking() || (now - session.lastPullEpochMs) <= PULL_WINDOW_MS;
        double randomSigned = ThreadLocalRandom.current().nextDouble(-1.0, 1.0);

        MinigameStepOutcome outcome = advanceStep(session.physics, 0.10, pulling, randomSigned, session.passive);
        session.elapsedTicks += 2;

        // Periodic Fisch active-rod slash/surge triggers during reel minigame
        if (outcome.status == StepStatus.RUNNING && session.elapsedTicks % 14 == 0) {
            if ("ATLANTEAN_SLASH".equals(session.passive) && ThreadLocalRandom.current().nextDouble() < 0.35) {
                session.physics.progress = Math.min(1.0, session.physics.progress + 0.12);
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.55f, 1.5f);
                if (player.getLocation().getWorld() != null) {
                    player.getLocation().getWorld().spawnParticle(
                            Particle.BUBBLE_POP, player.getLocation().add(0, 1.1, 0), 8, 0.3, 0.2, 0.3, 0.04);
                }
            } else if ("TOXIC_SURGE".equals(session.passive) && ThreadLocalRandom.current().nextDouble() < 0.34) {
                session.physics.progress = Math.min(1.0, session.physics.progress + 0.10);
                player.playSound(player.getLocation(), Sound.ENTITY_PUFFER_FISH_BLOW_UP, 0.45f, 1.35f);
                if (player.getLocation().getWorld() != null) {
                    player.getLocation().getWorld().spawnParticle(
                            Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1.1, 0), 8, 0.3, 0.2, 0.3, 0.04);
                }
            } else if ("DRAGON_FURY".equals(session.passive) && ThreadLocalRandom.current().nextDouble() < 0.38) {
                session.physics.progress = Math.min(1.0, session.physics.progress + 0.14);
                player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.50f, 1.25f);
                if (player.getLocation().getWorld() != null) {
                    player.getLocation().getWorld().spawnParticle(
                            Particle.FLAME, player.getLocation().add(0, 1.1, 0), 10, 0.32, 0.22, 0.32, 0.04);
                }
            }
            if (session.physics.progress >= 1.0 - 1e-6) {
                outcome = new MinigameStepOutcome(StepStatus.CAUGHT, outcome.inside);
            }
        }

        float pctFloat = (float) Math.max(0.0, Math.min(1.0, session.physics.progress));
        int pctInt = Math.round(pctFloat * 100.0f);

        session.bossBar.progress(pctFloat);
        session.bossBar.color(outcome.inside
                ? BossBar.Color.GREEN
                : (session.physics.progress < 0.20 ? BossBar.Color.RED : BossBar.Color.YELLOW));
        session.bossBar.name(mm.deserialize(
                "<aqua><bold>Fisch Reel</bold></aqua> <dark_gray>|</dark_gray> "
                        + session.result.lootItem.getDisplayName()
                        + " <dark_gray>|</dark_gray> <yellow>" + pctInt + "%</yellow>"));

        String track = renderBarTrack(
                session.physics.barPos,
                session.physics.barHalfWidth,
                session.physics.fishPos,
                outcome.inside,
                DEFAULT_TRACK_SLOTS
        );
        player.sendActionBar(mm.deserialize(
                "<dark_gray>[</dark_gray>" + track + "<dark_gray>]</dark_gray> <yellow>" + pctInt
                        + "%</yellow> <dark_gray>|</dark_gray> <white>Klik / Tahan Shift</white>"));

        if (session.elapsedTicks % 6 == 0) {
            player.playSound(
                    player.getLocation(),
                    outcome.inside ? Sound.BLOCK_NOTE_BLOCK_HAT : Sound.BLOCK_NOTE_BLOCK_BASS,
                    0.35f,
                    outcome.inside ? 1.5f : 0.7f
            );
        }

        if (outcome.status == StepStatus.CAUGHT) {
            completeCatch(player, session);
        } else if (outcome.status == StepStatus.LOST) {
            plugin.getVaultStorage().getStats(uuid).resetComboStreak();
            cancelSession(uuid, "<red>Tali Putus!</red> <gray>Ikan berhasil meloloskan diri (Combo direset).</gray>");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 0.9f);
        }
    }

    private void completeCatch(@NotNull Player player, @NotNull MinigameSession session) {
        UUID uuid = player.getUniqueId();
        removeSessionHandles(uuid, player, session.bossBar);

        LootGenerator.CatchResult res = session.result;
        applyPassiveEffect(player, session, res);

        var stats = plugin.getVaultStorage().getStats(uuid);
        int combo = stats.incrementComboStreak();
        if (res.isFish && combo >= 2) {
            double comboMult = 1.0 + Math.min(0.20, combo * 0.02);
            plugin.getLootGenerator().applyCatchMutation(res.item, "Combo x" + combo, "#38bdf8", comboMult);
        }

        deliverCatchItem(player, res.item);

        // Synergy with ApexsionsCustomEnchants 'bait' enchant (double drop on manual reel win!)
        int baitEnchLvl = getCustomEnchantLevel(session.rodSnapshot, "bait");
        if (baitEnchLvl > 0 && ThreadLocalRandom.current().nextInt(100) < Math.min(60, 20 * baitEnchLvl)) {
            deliverCatchItem(player, res.item.clone());
            player.sendMessage(plugin.prefixedMessage("<#f5c542><bold>Enchant Bait!</bold></#f5c542> <gray>Tangkapan manualmu berlipat ganda.</gray>"));
        }

        String comboTag = combo >= 2 ? " <aqua>[Combo x" + combo + "]</aqua>" : "";
        if (res.isFish) {
            stats.recordCatch(
                    res.lootItem.getId(),
                    res.lootItem.getDisplayName(),
                    res.weightKg,
                    res.isSecret
            );
            plugin.getVaultStorage().savePlayerData(uuid);
            if (plugin.getDerbyService() != null) {
                plugin.getDerbyService().recordCatch(player, res.lootItem.getRarity(), res.weightKg);
            }
            player.sendActionBar(mm.deserialize("<green><bold>TERTANGKAP!</bold></green> ")
                    .append(mm.deserialize(res.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <gold>(" + String.format(Locale.US, "%.2f", res.weightKg) + " kg)</gold>" + comboTag)));
        } else {
            player.sendActionBar(mm.deserialize("<aqua><bold>TERTANGKAP!</bold></aqua> ")
                    .append(mm.deserialize(res.lootItem.getDisplayName()))
                    .append(mm.deserialize(comboTag)));
        }

        if (plugin.getTutorialService() != null) {
            plugin.getTutorialService().completeFirstMinigame(player);
            if (res.isFish) {
                plugin.getTutorialService().promptOnFirstCatch(player);
            }
        }

        int hookEnchLvl = getCustomEnchantLevel(session.rodSnapshot, "hook");
        if ((session.zone != null && session.zone.getXpMultiplier() > 1.0) || hookEnchLvl > 0) {
            double xpMult = (session.zone != null ? session.zone.getXpMultiplier() : 1.0) + (hookEnchLvl * 0.40);
            int bonusExp = (int) Math.round(5 * Math.max(0.0, xpMult - 1.0));
            if (bonusExp > 0) {
                player.giveExp(bonusExp);
            }
        }
        awardMinigameCoreXp(player, res, session.zone);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.5f);
        if (player.getLocation().getWorld() != null) {
            player.getLocation().getWorld().spawnParticle(
                    Particle.HAPPY_VILLAGER,
                    player.getLocation().add(0, 1.0, 0),
                    12, 0.4, 0.3, 0.4, 0.05
            );
        }
        plugin.getAfkFishingService().notifyRareCatch(player, res);
    }

    private void applyPassiveEffect(@NotNull Player player,
                                    @NotNull MinigameSession session,
                                    @NotNull LootGenerator.CatchResult res) {
        String passive = session.passive != null ? session.passive : "NONE";
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        switch (passive) {
            case "ATLANTEAN_SLASH" -> {
                if (res.isFish && rng.nextDouble() < 0.25) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Atlantean", "#06b6d4", 1.50);
                    player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 0.55f, 1.6f);
                    player.sendMessage(plugin.prefixedMessage("<aqua><bold>Atlantean Slash!</bold></aqua> <gray>Ikan bermutasi Atlantean bernilai <yellow>1.5x</yellow>.</gray>"));
                }
            }
            case "SHADOW_ECHO" -> {
                int count = shadowEchoCounter.merge(player.getUniqueId(), 1, Integer::sum);
                if (count % 3 == 0) {
                    LootGenerator.CatchResult echo = plugin.getLootGenerator().generateCatch(player, session.rodSnapshot, session.zone);
                    if (echo != null) {
                        deliverCatchItem(player, echo.item);
                        if (echo.isFish) {
                            plugin.getVaultStorage().getStats(player.getUniqueId()).recordCatch(
                                    echo.lootItem.getId(),
                                    echo.lootItem.getDisplayName(),
                                    echo.weightKg,
                                    echo.isSecret
                            );
                        }
                        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.55f, 0.75f);
                        player.sendMessage(plugin.prefixedMessage("<dark_purple><bold>Shadow Entity!</bold></dark_purple> <gray>Roh kedalaman memberi bonus tangkapan ke-3: </gray>")
                                .append(mm.deserialize(echo.lootItem.getDisplayName())));
                    }
                }
            }
            case "SHINY_PRISM" -> {
                if (res.isFish && rng.nextDouble() < 0.25) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Sparkling Shiny", "#fde047", 1.25);
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
                    player.sendMessage(plugin.prefixedMessage("<#f5c542><bold>Destiny Prism!</bold></#f5c542> <gray>Ikan berkilau bernilai <gold>+25%</gold>.</gray>"));
                }
            }
            case "HEAVENLY_BLESSING" -> {
                if (res.isFish && rng.nextDouble() < 0.25) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Heavenly", "#fef08a", 2.00);
                    player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.65f, 1.55f);
                    player.sendMessage(plugin.prefixedMessage("<gold><bold>Heavenly Blessing!</bold></gold> <gray>Tangkapan surgawi bernilai <yellow>2.0x</yellow>.</gray>"));
                }
            }
            case "ASTRAL_VORTEX" -> {
                if (res.isFish && rng.nextDouble() < 0.30) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Astral Cosmic", "#c084fc", 2.50);
                    player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.75f, 1.75f);
                    player.sendMessage(plugin.prefixedMessage("<gradient:#a855f7:#38bdf8><bold>Astral Vortex!</bold></gradient> <gray>Tangkapan kosmik bernilai <light_purple>2.5x</light_purple>.</gray>"));
                }
            }
            case "SOLAR_FLARE" -> {
                if (res.isFish && rng.nextDouble() < 0.26) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Solar Flare", "#f97316", 1.60);
                    player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.6f, 1.35f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1.1, 0), 14, 0.35, 0.3, 0.35, 0.04);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#f97316><bold>Solar Flare!</bold></#f97316> <gray>Ikan bermutasi Surya bernilai <gold>1.6x</gold>.</gray>"));
                }
            }
            case "VERDANT_BLOOM" -> {
                if (res.isFish && rng.nextDouble() < 0.26) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Verdant Gaia", "#22c55e", 1.80);
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.85f, 1.25f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1.1, 0), 16, 0.4, 0.35, 0.4, 0.04);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#22c55e><bold>Verdant Bloom!</bold></#22c55e> <gray>Tangkapan Gaia alam bernilai <green>1.8x</green>.</gray>"));
                }
            }
            case "JADE_SERENITY" -> {
                if (res.isFish && rng.nextDouble() < 0.26) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Jade Mystic", "#10b981", 1.75);
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_HIT, 0.8f, 1.4f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.GLOW, player.getLocation().add(0, 1.1, 0), 14, 0.35, 0.3, 0.35, 0.03);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#10b981><bold>Jade Serenity!</bold></#10b981> <gray>Tangkapan Giok mistik bernilai <aqua>1.75x</aqua>.</gray>"));
                }
            }
            case "TOXIC_SURGE" -> {
                if (res.isFish && rng.nextDouble() < 0.27) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Venom Surge", "#84cc16", 1.90);
                    player.playSound(player.getLocation(), Sound.ENTITY_PUFFER_FISH_BLOW_UP, 0.65f, 1.25f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.WITCH, player.getLocation().add(0, 1.1, 0), 14, 0.35, 0.3, 0.35, 0.03);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#84cc16><bold>Toxic Surge!</bold></#84cc16> <gray>Tangkapan Venom zamrud bernilai <green>1.9x</green>.</gray>"));
                }
            }
            case "STELLAR_TIDE" -> {
                if (res.isFish && rng.nextDouble() < 0.28) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Stellar Nebula", "#38bdf8", 2.20);
                    player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.65f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.1, 0), 16, 0.4, 0.35, 0.4, 0.05);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#38bdf8><bold>Stellar Tide!</bold></#38bdf8> <gray>Tangkapan Nebula bintang bernilai <aqua>2.2x</aqua>.</gray>"));
                }
            }
            case "PETAL_CHARM" -> {
                if (res.isFish && rng.nextDouble() < 0.27) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Crimson Rose", "#f472b6", 1.85);
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.85f, 1.45f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.CHERRY_LEAVES, player.getLocation().add(0, 1.2, 0), 18, 0.4, 0.35, 0.4, 0.03);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#f472b6><bold>Petal Charm!</bold></#f472b6> <gray>Tangkapan Mawar Crimson bernilai <light_purple>1.85x</light_purple>.</gray>"));
                }
            }
            case "MONKEY_KING_LUCK" -> {
                if (res.isFish && rng.nextDouble() < 0.30) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Imperial Sun", "#facc15", 2.40);
                    player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.65f, 1.35f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1.1, 0), 18, 0.4, 0.4, 0.4, 0.10);
                    }
                    player.sendMessage(plugin.prefixedMessage("<#facc15><bold>Monkey King Luck!</bold></#facc15> <gray>Tangkapan Kekaisaran bernilai <gold>2.4x</gold>.</gray>"));
                }
            }
            case "DRAGON_FURY" -> {
                if (res.isFish && rng.nextDouble() < 0.32) {
                    plugin.getLootGenerator().applyCatchMutation(res.item, "Dragonborn", "#ef4444", 2.75);
                    player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.45f, 1.45f);
                    if (player.getLocation().getWorld() != null) {
                        player.getLocation().getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1.1, 0), 20, 0.45, 0.35, 0.45, 0.06);
                        player.getLocation().getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.2, 0), 10, 0.35, 0.3, 0.35, 0.05);
                    }
                    player.sendMessage(plugin.prefixedMessage("<gradient:#dc2626:#f59e0b><bold>Dragon Fury!</bold></gradient> <gray>Tangkapan Dragonborn puncak bernilai <red>2.75x</red>.</gray>"));
                }
            }
            default -> {}
        }
    }

    /**
     * Plays crisp thematic cast particles & subtle sound when casting signature 3D expansion rods
     * (matching Galaxy Astral Rod's signature polish across Java & Bedrock!).
     */
    public void playRodCastVfx(@NotNull Player player, @Nullable ItemStack rod) {
        if (rod == null || player.getLocation().getWorld() == null) return;
        String passive = plugin.getRodManager().getPassive(rod);
        if ("NONE".equals(passive)) return;
        Location loc = player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(0.9));
        var w = loc.getWorld();
        if (w == null) return;
        switch (passive) {
            case "ASTRAL_VORTEX", "STELLAR_TIDE" -> {
                w.spawnParticle(Particle.END_ROD, loc, 8, 0.25, 0.2, 0.25, 0.03);
                w.spawnParticle(Particle.PORTAL, loc, 10, 0.25, 0.2, 0.25, 0.08);
                player.playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.45f, 1.6f);
            }
            case "SOLAR_FLARE", "DRAGON_FURY" -> {
                w.spawnParticle(Particle.FLAME, loc, 10, 0.25, 0.2, 0.25, 0.03);
                player.playSound(loc, Sound.ITEM_FIRECHARGE_USE, 0.35f, 1.45f);
            }
            case "VERDANT_BLOOM", "JADE_SERENITY", "TOXIC_SURGE" -> {
                w.spawnParticle(Particle.HAPPY_VILLAGER, loc, 8, 0.28, 0.2, 0.28, 0.02);
                player.playSound(loc, Sound.BLOCK_AZALEA_LEAVES_BREAK, 0.45f, 1.35f);
            }
            case "PETAL_CHARM" -> {
                w.spawnParticle(Particle.CHERRY_LEAVES, loc, 10, 0.28, 0.2, 0.28, 0.02);
                player.playSound(loc, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.4f, 1.55f);
            }
            case "MONKEY_KING_LUCK", "HEAVENLY_BLESSING" -> {
                w.spawnParticle(Particle.WAX_ON, loc, 10, 0.25, 0.2, 0.25, 0.03);
                player.playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.45f, 1.4f);
            }
            default -> {}
        }
    }

    private void deliverCatchItem(@NotNull Player player, @NotNull ItemStack item) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        if (!overflow.isEmpty() && player.getLocation().getWorld() != null) {
            for (ItemStack leftover : overflow.values()) {
                player.getLocation().getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            player.sendMessage(plugin.prefixedMessage("<yellow>Tas penuh!</yellow> <gray>Ikan dijatuhkan di dekat kakimu.</gray>"));
        }
    }

    private void awardMinigameCoreXp(@NotNull Player player,
                                     @NotNull LootGenerator.CatchResult res,
                                     @Nullable FishingZone zone) {
        try {
            if (!ApexsionsCoreProvider.isAvailable()) return;
            long rarityBonus = 0L;
            if (res.isFish) {
                rarityBonus = switch (res.lootItem.getRarity()) {
                    case COMMON -> 0L;
                    case UNCOMMON -> 6L;
                    case RARE -> 20L;
                    case EPIC -> 40L;
                    case LEGENDARY -> 90L;
                    case SECRET -> 240L;
                };
            }
            long totalTarget = 10L + rarityBonus;
            if (zone != null && zone.getXpMultiplier() > 1.0) {
                totalTarget = Math.round(totalTarget * zone.getXpMultiplier());
            }
            if (totalTarget > 0L) {
                ApexsionsCoreProvider.get().addXp(player.getUniqueId(), totalTarget, XpSource.FISHING);
            }
        } catch (Throwable ignored) {}
    }

    public void cancelSession(@NotNull UUID uuid, @Nullable String reasonMiniMessage) {
        MinigameSession session = activeSessions.get(uuid);
        if (session == null) {
            removeSessionHandles(uuid, null, null);
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        removeSessionHandles(uuid, player, session.bossBar);
        if (reasonMiniMessage != null && player != null && player.isOnline()) {
            player.sendActionBar(mm.deserialize(reasonMiniMessage));
        }
    }

    private void removeSessionHandles(@NotNull UUID uuid, @Nullable Player player, @Nullable BossBar bossBar) {
        activeSessions.remove(uuid);
        BukkitTask task = minigameTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        if (player != null && bossBar != null) {
            try {
                player.hideBossBar(bossBar);
            } catch (Throwable ignored) {}
        }
    }

    public void cancelAllSessions() {
        for (UUID uuid : activeSessions.keySet()) {
            MinigameSession session = activeSessions.remove(uuid);
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && session != null && session.bossBar != null) {
                try {
                    player.hideBossBar(session.bossBar);
                } catch (Throwable ignored) {}
            }
        }
        for (BukkitTask task : minigameTasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        minigameTasks.clear();
        manualHooks.clear();
        lastShakeEpochMs.clear();
    }

    public boolean hasAutoReelEnchant(@Nullable ItemStack rod) {
        return getCustomEnchantLevel(rod, "autoreel") > 0;
    }

    public static int getCustomEnchantLevel(@Nullable ItemStack rod, @NotNull String enchantId) {
        if (rod == null || rod.getType().isAir() || Bukkit.getServer() == null) return 0;
        try {
            var cePlugin = Bukkit.getPluginManager().getPlugin("ApexsionsCustomEnchants");
            if (cePlugin == null || !cePlugin.isEnabled()) return 0;
            Object reg = cePlugin.getClass().getMethod("getEnchantmentRegistry").invoke(cePlugin);
            if (reg == null) return 0;
            Object lvl = reg.getClass().getMethod("getEnchantLevel", ItemStack.class, String.class).invoke(reg, rod, enchantId);
            return (lvl instanceof Integer i) ? Math.max(0, i) : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // ---- Pure deterministic physics helpers (unit tested cleanly) ----

    public static double calculateBarHalfWidth(double controlStat, @NotNull FishRarity rarity) {
        double safeControl = Double.isFinite(controlStat) ? Math.max(-0.15, Math.min(0.45, controlStat)) : 0.0;
        double rarityPenalty = switch (rarity) {
            case COMMON -> 0.0;
            case UNCOMMON -> 0.01;
            case RARE -> 0.02;
            case EPIC -> 0.035;
            case LEGENDARY -> 0.05;
            case SECRET -> 0.065;
        };
        double half = 0.16 + (safeControl * 0.50) - rarityPenalty;
        return Math.max(0.09, Math.min(0.36, half));
    }

    public static @NotNull MinigameStepOutcome advanceStep(@NotNull MinigamePhysicsState state,
                                                           double dtSec,
                                                           boolean pulling,
                                                           double randomSigned) {
        return advanceStep(state, dtSec, pulling, randomSigned, "NONE");
    }

    public static @NotNull MinigameStepOutcome advanceStep(@NotNull MinigamePhysicsState state,
                                                           double dtSec,
                                                           boolean pulling,
                                                           double randomSigned,
                                                           @Nullable String passive) {
        double clampedDt = Math.max(0.01, Math.min(0.25, dtSec));
        double rand = Math.max(-1.0, Math.min(1.0, randomSigned));

        // Player control bar acceleration & edge clamping
        double accel = pulling ? 1.50 : -1.15;
        state.barVel = Math.max(-1.0, Math.min(1.0, state.barVel + accel * clampedDt));
        state.barVel *= Math.pow(0.86, clampedDt * 10.0);
        state.barPos += state.barVel * clampedDt;

        double minPos = state.barHalfWidth;
        double maxPos = 1.0 - state.barHalfWidth;
        if (state.barPos <= minPos) {
            state.barPos = minPos;
            if (state.barVel < 0) state.barVel = 0;
        } else if (state.barPos >= maxPos) {
            state.barPos = maxPos;
            if (state.barVel > 0) state.barVel = 0;
        }

        // Fish target wandering governed by rarity agility reduced by rod resilience
        double baseAgility = switch (state.rarity) {
            case COMMON -> 0.30;
            case UNCOMMON -> 0.42;
            case RARE -> 0.58;
            case EPIC -> 0.76;
            case LEGENDARY -> 0.96;
            case SECRET -> 1.18;
        };
        double resilienceDamping = Math.max(0.35, Math.min(1.35, 1.0 - state.resilience * 0.70));
        double agility = baseAgility * resilienceDamping;

        state.targetTimer -= clampedDt;
        if (state.targetTimer <= 0.0) {
            state.targetTimer = Math.max(0.35, 0.78 - agility * 0.22);
            double jump = rand * (0.26 + 0.32 * agility);
            state.fishTarget = Math.max(0.06, Math.min(0.94, state.fishPos + jump));
        }

        double followSpeed = (0.36 + 0.42 * agility) * clampedDt;
        double delta = state.fishTarget - state.fishPos;
        if (Math.abs(delta) <= followSpeed) {
            state.fishPos = state.fishTarget;
        } else {
            state.fishPos += Math.signum(delta) * followSpeed;
        }
        state.fishPos = Math.max(0.04, Math.min(0.96, state.fishPos + rand * 0.015 * agility));

        boolean inside = Math.abs(state.fishPos - state.barPos) <= (state.barHalfWidth + 0.025);
        state.graceRemainingSec = Math.max(0.0, state.graceRemainingSec - clampedDt);

        double progressGainRate = resolvePassiveProgressGainRate(passive);
        if (inside) {
            state.progress = Math.min(1.0, state.progress + progressGainRate * clampedDt);
        } else if (state.graceRemainingSec <= 0.0) {
            double lossRate = 0.13 + (baseAgility * 0.06 * resilienceDamping);
            state.progress = Math.max(0.0, state.progress - lossRate * clampedDt);
        }

        StepStatus status = StepStatus.RUNNING;
        if (state.progress >= 1.0 - 1e-6) {
            status = StepStatus.CAUGHT;
        } else if (state.progress <= 1e-6 && state.graceRemainingSec <= 0.0) {
            status = StepStatus.LOST;
        }
        return new MinigameStepOutcome(status, inside);
    }

    public static double resolvePassiveProgressGainRate(@Nullable String passive) {
        if (passive == null) return 0.26;
        return switch (passive.toUpperCase(Locale.ROOT)) {
            case "DRAGON_FURY" -> 0.38;
            case "ASTRAL_VORTEX", "MONKEY_KING_LUCK" -> 0.36;
            case "HEAVENLY_BLESSING", "STELLAR_TIDE" -> 0.33;
            case "VERDANT_BLOOM", "JADE_SERENITY", "TOXIC_SURGE", "PETAL_CHARM" -> 0.30;
            case "SOLAR_FLARE" -> 0.28;
            default -> 0.26;
        };
    }

    public static @NotNull String renderBarTrack(double barPos,
                                                 double barHalfWidth,
                                                 double fishPos,
                                                 boolean inside,
                                                 int slots) {
        int safeSlots = Math.max(8, slots);
        int fishCell = Math.max(0, Math.min(safeSlots - 1, (int) Math.floor(fishPos * safeSlots)));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < safeSlots; i++) {
            double center = (i + 0.5) / safeSlots;
            boolean inBar = Math.abs(center - barPos) <= barHalfWidth;
            if (i == fishCell) {
                if (inside) {
                    sb.append("<gold><bold>◆</bold></gold>");
                } else {
                    sb.append("<red><bold>◆</bold></red>");
                }
            } else if (inBar) {
                sb.append(inside ? "<green>█</green>" : "<#38bdf8>█</#38bdf8>");
            } else {
                sb.append("<dark_gray>░</dark_gray>");
            }
        }
        return sb.toString();
    }

    public enum StepStatus {
        RUNNING,
        CAUGHT,
        LOST
    }

    public record MinigameStepOutcome(StepStatus status, boolean inside) {}

    public static final class MinigamePhysicsState {
        public double barPos;
        public double barVel;
        public final double barHalfWidth;
        public double fishPos;
        public double fishTarget;
        public double targetTimer;
        public double progress;
        public final double resilience;
        public final FishRarity rarity;
        public double graceRemainingSec = 0.80;

        public MinigamePhysicsState(double barPos,
                                    double barVel,
                                    double barHalfWidth,
                                    double fishPos,
                                    double fishTarget,
                                    double targetTimer,
                                    double progress,
                                    double resilience,
                                    FishRarity rarity) {
            this.barPos = barPos;
            this.barVel = barVel;
            this.barHalfWidth = barHalfWidth;
            this.fishPos = fishPos;
            this.fishTarget = fishTarget;
            this.targetTimer = targetTimer;
            this.progress = progress;
            this.resilience = resilience;
            this.rarity = rarity;
        }
    }

    private static final class MinigameSession {
        final Player player;
        final @Nullable ItemStack rodSnapshot;
        final @Nullable FishingZone zone;
        final LootGenerator.CatchResult result;
        final String passive;
        final MinigamePhysicsState physics;
        final BossBar bossBar;
        long lastPullEpochMs = 0L;
        int elapsedTicks = 0;

        MinigameSession(Player player,
                        @Nullable ItemStack rodSnapshot,
                        @Nullable FishingZone zone,
                        LootGenerator.CatchResult result,
                        String passive,
                        MinigamePhysicsState physics,
                        BossBar bossBar) {
            this.player = player;
            this.rodSnapshot = rodSnapshot;
            this.zone = zone;
            this.result = result;
            this.passive = passive;
            this.physics = physics;
            this.bossBar = bossBar;
        }
    }
}
