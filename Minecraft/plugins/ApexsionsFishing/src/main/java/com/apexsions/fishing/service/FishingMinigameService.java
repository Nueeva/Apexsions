package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.RodAugment;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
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

import java.time.Duration;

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

    public boolean isDirectionDanceActive(@NotNull UUID uuid) {
        MinigameSession s = activeSessions.get(uuid);
        return s != null && s.mode == MinigameMode.DIRECTION_DANCE;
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
        int swiftLvl = plugin.getVaultStorage().getStats(uuid).getSkillLevel(FishingSkill.SWIFT_HANDS.getId());
        double swiftFactor = 1.0 - FishingSkill.SWIFT_HANDS.getTotalBonus(swiftLvl);
        if (plugin.getRodManager().isCustomRod(rod) || lureLvl > 0 || aura > 0.0 || swiftLvl > 0) {
            double effectiveSec = Math.max(3.5, (speedSec > 0 ? speedSec : 20) - (lureLvl * 1.2));
            effectiveSec = Math.max(3.0, effectiveSec * (1.0 - aura) * swiftFactor);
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

    private static final Title.Times HUD_TITLE_TIMES = Title.Times.times(
            Duration.ZERO,
            Duration.ofMillis(650),
            Duration.ofMillis(120)
    );

    public enum MinigameMode {
        BALANCE_RAFT("Fisch Raft"),
        TIMING_ANCHOR("Timing Anchor"),
        TENSION_PULL("Tension Pull"),
        DIRECTION_DANCE("Direction Dance");

        private final String displayLabel;

        MinigameMode(String displayLabel) {
            this.displayLabel = displayLabel;
        }

        public @NotNull String getDisplayLabel() {
            return displayLabel;
        }
    }

    public record DanceStepOutcome(StepStatus status, int nextIndex, int nextLives, boolean matched) {}

    /**
     * Pure deterministic selector picking among the 3 bar minigame modes by rarity:
     * - COMMON: 70% Balance Raft, 30% Timing Anchor
     * - UNCOMMON / RARE: 45% Balance Raft, 35% Timing Anchor, 20% Tension Pull
     * - EPIC / LEGENDARY / SECRET: 35% Balance Raft, 25% Timing Anchor, 40% Tension Pull
     */
    public static @NotNull MinigameMode selectModeForCatch(@NotNull FishRarity rarity, double roll01) {
        double r = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.0;
        return switch (rarity) {
            case COMMON -> r < 0.70 ? MinigameMode.BALANCE_RAFT : MinigameMode.TIMING_ANCHOR;
            case UNCOMMON, RARE -> {
                if (r < 0.45) yield MinigameMode.BALANCE_RAFT;
                yield r < 0.80 ? MinigameMode.TIMING_ANCHOR : MinigameMode.TENSION_PULL;
            }
            case EPIC, LEGENDARY, SECRET -> {
                if (r < 0.35) yield MinigameMode.BALANCE_RAFT;
                yield r < 0.60 ? MinigameMode.TIMING_ANCHOR : MinigameMode.TENSION_PULL;
            }
        };
    }

    /**
     * V5.9 environment- and platform-aware mode selector.
     * Mode 4 (DIRECTION_DANCE QTE) is reserved exclusively for Java RP clients on Epic+/Void catches;
     * Bedrock & non-RP clients always stay on comfortable bar-based modes.
     */
    public static @NotNull MinigameMode selectModeForCatch(@NotNull FishRarity rarity,
                                                           @NotNull FishingEnvironment environment,
                                                           boolean usePixelHud,
                                                           double roll01) {
        double r = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.0;
        boolean qteEligible = usePixelHud && (
                rarity == FishRarity.EPIC
                        || rarity == FishRarity.LEGENDARY
                        || rarity == FishRarity.SECRET
                        || environment == FishingEnvironment.VOID
        );
        if (qteEligible) {
            if (r >= 0.65) {
                return MinigameMode.DIRECTION_DANCE;
            }
            return selectModeForCatch(rarity, r / 0.65);
        }
        return selectModeForCatch(rarity, r);
    }

    public static @NotNull FishingHudRenderer.DanceDirection[] generateDanceSequence(@NotNull FishRarity rarity,
                                                                                       @NotNull FishingEnvironment environment) {
        int len = switch (rarity) {
            case COMMON, UNCOMMON -> 4;
            case RARE, EPIC -> environment == FishingEnvironment.VOID ? 6 : 5;
            case LEGENDARY, SECRET -> 6;
        };
        FishingHudRenderer.DanceDirection[] values = FishingHudRenderer.DanceDirection.values();
        FishingHudRenderer.DanceDirection[] seq = new FishingHudRenderer.DanceDirection[len];
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < len; i++) {
            seq[i] = values[rng.nextInt(values.length)];
        }
        return seq;
    }

    public static @NotNull DanceStepOutcome evaluateDanceStep(@NotNull FishingHudRenderer.DanceDirection expected,
                                                              @NotNull FishingHudRenderer.DanceDirection actual,
                                                              int currentIndex,
                                                              int sequenceLength,
                                                              int livesLeft) {
        if (actual == expected) {
            int nextIdx = currentIndex + 1;
            StepStatus st = nextIdx >= sequenceLength ? StepStatus.CAUGHT : StepStatus.RUNNING;
            return new DanceStepOutcome(st, nextIdx, livesLeft, true);
        }
        int nextLives = Math.max(0, livesLeft - 1);
        StepStatus st = nextLives <= 0 ? StepStatus.LOST : StepStatus.RUNNING;
        return new DanceStepOutcome(st, currentIndex, nextLives, false);
    }

    public static int selectColorBarForRarity(@NotNull FishRarity rarity, double roll01) {
        double r = Double.isFinite(roll01) ? Math.max(0.0, Math.min(0.999999, roll01)) : 0.0;
        return switch (rarity) {
            case COMMON, UNCOMMON -> (int) Math.floor(r * 3.0);        // bar_color_1..3 (easy wide green)
            case RARE, EPIC -> 3 + (int) Math.floor(r * 3.0);          // bar_color_4..6 (normal multi green)
            case LEGENDARY, SECRET -> 6 + (int) Math.floor(r * 2.0);   // bar_color_7..8 (hard pinpoint green)
        };
    }

    private static boolean hasFishingResourcePack(@NotNull Player player) {
        try {
            return ApexsionsCoreProvider.isAvailable()
                    && ApexsionsCoreProvider.get().hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void triggerPull(@NotNull Player player) {
        MinigameSession session = activeSessions.get(player.getUniqueId());
        if (session == null || session.mode == MinigameMode.DIRECTION_DANCE) return;
        long now = System.currentTimeMillis();
        session.lastPullEpochMs = now;
        if (session.mode == MinigameMode.TIMING_ANCHOR) {
            if (now - session.lastAnchorClickMs < 240L) {
                return;
            }
            session.lastAnchorClickMs = now;
            handleTimingAnchorClick(player, session);
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 1.45f);
    }

    private void handleTimingAnchorClick(@NotNull Player player, @NotNull MinigameSession session) {
        FishingHudRenderer.HitZone hit = FishingHudRenderer.evaluateTimingAnchorHit(
                session.colorBarIndex, session.anchorPos);
        double delta = switch (hit) {
            case GREEN -> 0.38;
            case YELLOW -> 0.22;
            case RED -> -0.14;
        };
        session.physics.progress = Math.max(0.0, Math.min(1.0, session.physics.progress + delta));
        if (hit == FishingHudRenderer.HitZone.GREEN) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.85f, 1.55f);
            session.lastAnchorFeedback = "<green><bold>SEMPURNA! +38%</bold></green>";
            // Rotate bar pattern on each successful hit for dynamic feel!
            session.colorBarIndex = selectColorBarForRarity(
                    session.result.lootItem.getRarity(), ThreadLocalRandom.current().nextDouble());
        } else if (hit == FishingHudRenderer.HitZone.YELLOW) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.2f);
            session.lastAnchorFeedback = "<yellow><bold>BAGUS! +22%</bold></yellow>";
        } else {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.65f);
            session.lastAnchorFeedback = "<red><bold>MELESET! -14%</bold></red>";
            session.anchorMisses++;
        }
        if (session.physics.progress >= 1.0 - 1e-6) {
            completeCatch(player, session);
        } else if (session.anchorMisses >= 5 || (session.physics.progress <= 1e-6 && session.anchorMisses >= 2)) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).resetComboStreak();
            cancelSession(player.getUniqueId(), "<red>Tali Putus!</red> <gray>Terlalu banyak klik meleset di Timing Anchor.</gray>");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 0.9f);
        }
    }

    public boolean handleDirectionalInput(@NotNull Player player, @NotNull FishingHudRenderer.DanceDirection direction) {
        MinigameSession session = activeSessions.get(player.getUniqueId());
        if (session == null || session.mode != MinigameMode.DIRECTION_DANCE || session.danceSequence == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - session.lastDanceInputMs < 180L) {
            return true;
        }
        session.lastDanceInputMs = now;
        if (session.danceIndex >= session.danceSequence.length) {
            return true;
        }
        DanceStepOutcome outcome = evaluateDanceStep(
                session.danceSequence[session.danceIndex],
                direction,
                session.danceIndex,
                session.danceSequence.length,
                session.danceLives
        );
        if (outcome.matched()) {
            session.danceIndex = outcome.nextIndex();
            session.lastWrongIndex = -1;
            session.danceWrongTicks = 0;
            session.physics.progress = (double) session.danceIndex / Math.max(1, session.danceSequence.length);
            float pitch = 1.15f + (0.10f * session.danceIndex);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.85f, Math.min(2.0f, pitch));
            if (outcome.status() == StepStatus.CAUGHT) {
                completeCatch(player, session);
            }
        } else {
            session.danceLives = outcome.nextLives();
            session.lastWrongIndex = session.danceIndex;
            session.danceWrongTicks = 8;
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.9f, 0.65f);
            if (outcome.status() == StepStatus.LOST) {
                plugin.getVaultStorage().getStats(player.getUniqueId()).resetComboStreak();
                cancelSession(player.getUniqueId(), "<red>Ritme Putus!</red> <gray>Terlalu banyak salah arah pada QTE.</gray>");
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.85f, 0.85f);
            }
        }
        return true;
    }

    public void startMinigame(@NotNull Player player,
                              @Nullable ItemStack rod,
                              @Nullable FishingZone zone,
                              @NotNull LootGenerator.CatchResult pendingResult) {
        startMinigame(player, rod, zone, pendingResult, FishingEnvironment.WATER, null);
    }

    public void startMinigame(@NotNull Player player,
                              @Nullable ItemStack rod,
                              @Nullable FishingZone zone,
                              @NotNull LootGenerator.CatchResult pendingResult,
                              @Nullable FishingEnvironment environment,
                              @Nullable Location hookLocation) {
        if (!plugin.isEnabled()) return;
        UUID uuid = player.getUniqueId();
        cancelSession(uuid, null);
        clearManualHook(uuid);

        FishingEnvironment safeEnv = environment != null ? environment : FishingEnvironment.WATER;
        boolean usePixelHud = hasFishingResourcePack(player);
        double control = plugin.getRodManager().getControl(rod);
        double resilience = plugin.getRodManager().getResilience(rod);
        String passive = plugin.getRodManager().getPassive(rod);
        FishRarity rarity = pendingResult.lootItem.getRarity();

        double barHalfWidth = calculateBarHalfWidth(control, rarity);
        int autoReelLvl = getCustomEnchantLevel(rod, "autoreel");
        double startProgress = Math.min(0.48, 0.28 + Math.min(2, autoReelLvl) * 0.10);
        MinigameMode mode = selectModeForCatch(rarity, safeEnv, usePixelHud, ThreadLocalRandom.current().nextDouble());
        int colorBarIdx = selectColorBarForRarity(rarity, ThreadLocalRandom.current().nextDouble());
        if (mode == MinigameMode.TIMING_ANCHOR) {
            startProgress = Math.min(0.35, 0.10 + Math.min(2, autoReelLvl) * 0.10);
        } else if (mode == MinigameMode.TENSION_PULL) {
            startProgress = Math.min(0.30, 0.08 + Math.min(2, autoReelLvl) * 0.10);
        } else if (mode == MinigameMode.DIRECTION_DANCE) {
            startProgress = 0.0;
        }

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
                mm.deserialize("<" + safeEnv.getAccentHex() + "><bold>" + mode.getDisplayLabel() + "</bold></" + safeEnv.getAccentHex() + "> <dark_gray>|</dark_gray> "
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
                mode,
                colorBarIdx,
                usePixelHud,
                physics,
                bossBar,
                safeEnv,
                hookLocation != null ? hookLocation.clone() : null
        );
        if (mode == MinigameMode.DIRECTION_DANCE) {
            session.danceSequence = generateDanceSequence(rarity, safeEnv);
        }
        activeSessions.put(uuid, session);
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                com.apexsions.core.api.ApexsionsCoreProvider.get().setFishingMinigameActive(uuid, true);
            }
        } catch (Throwable ignored) {}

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

        session.elapsedTicks += 2;
        if (session.mode == MinigameMode.TIMING_ANCHOR) {
            tickTimingAnchorSession(player, session);
            return;
        }
        if (session.mode == MinigameMode.TENSION_PULL) {
            tickTensionPullSession(player, session);
            return;
        }
        if (session.mode == MinigameMode.DIRECTION_DANCE) {
            tickDirectionDanceSession(player, session);
            return;
        }
        tickBalanceRaftSession(player, session);
    }

    private void tickDirectionDanceSession(@NotNull Player player, @NotNull MinigameSession session) {
        if (session.danceSequence == null) {
            cancelSession(player.getUniqueId(), null);
            return;
        }
        if (session.danceWrongTicks > 0) {
            session.danceWrongTicks -= 2;
            if (session.danceWrongTicks <= 0) {
                session.lastWrongIndex = -1;
            }
        }
        int remainingSec = Math.max(0, 18 - (session.elapsedTicks / 20));
        if (session.elapsedTicks >= 360) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).resetComboStreak();
            cancelSession(player.getUniqueId(), "<red>Waktu Habis!</red> <gray>Ritme QTE terlalu lambat, ikan lepas.</gray>");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 0.9f);
            return;
        }

        float pctFloat = (float) Math.max(0.0, Math.min(1.0, (double) session.danceIndex / Math.max(1, session.danceSequence.length)));
        int pctInt = Math.round(pctFloat * 100.0f);
        session.bossBar.progress(pctFloat);
        session.bossBar.color(session.danceLives >= 3 ? BossBar.Color.GREEN
                : (session.danceLives == 2 ? BossBar.Color.YELLOW : BossBar.Color.RED));
        session.bossBar.name(mm.deserialize(
                "<gold><bold>Direction Dance QTE</bold></gold> <dark_gray>|</dark_gray> "
                        + session.result.lootItem.getDisplayName()
                        + " <dark_gray>|</dark_gray> <yellow>" + session.danceIndex + "/" + session.danceSequence.length
                        + "</yellow> <dark_gray>(" + remainingSec + "s)</dark_gray>"));

        if (session.usePixelHud) {
            Component titleComp = mm.deserialize(FishingHudRenderer.renderDirectionDanceTitle(session.danceLives, session.danceMaxLives));
            Component subComp = mm.deserialize(FishingHudRenderer.renderDirectionDanceSubtitle(
                    session.danceSequence, session.danceIndex, session.lastWrongIndex));
            player.showTitle(Title.title(titleComp, subComp, HUD_TITLE_TIMES));
            FishingHudRenderer.DanceDirection expected = session.danceIndex < session.danceSequence.length
                    ? session.danceSequence[session.danceIndex]
                    : FishingHudRenderer.DanceDirection.UP;
            String hint = "<gold>Tekan <yellow><bold>" + expected.getKeyLabel() + " (" + expected.getArrowSymbol() + ")</bold></yellow>!</gold>";
            Component abComp = mm.deserialize(FishingHudRenderer.renderJavaControlPrompt("QTE", pctInt, hint));
            sendP4ActionBar(player, abComp, 12);
        } else {
            Component abComp = mm.deserialize(FishingHudRenderer.renderDirectionDanceTextFallback(
                    session.danceSequence, session.danceIndex, session.danceLives, session.danceMaxLives, session.lastWrongIndex));
            sendP4ActionBar(player, abComp, 12);
        }
    }

    private void sendP4ActionBar(@NotNull Player player, @NotNull Component abComp, int holdTicks) {
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().sendActionBar(player, 4, abComp, holdTicks);
                return;
            }
        } catch (Throwable ignored) {}
        player.sendActionBar(abComp);
    }

    private void tickTimingAnchorSession(@NotNull Player player, @NotNull MinigameSession session) {
        double speed = computeAnchorSweepSpeed(session.physics.rarity, session.physics.resilience);
        double[] next = advanceTimingAnchor(session.anchorPos, session.anchorDir, speed, 0.10);
        session.anchorPos = next[0];
        session.anchorDir = next[1];

        // 22-second time limit for Timing Anchor
        int remainingSec = Math.max(0, 22 - (session.elapsedTicks / 20));
        if (session.elapsedTicks >= 440) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).resetComboStreak();
            cancelSession(player.getUniqueId(), "<red>Waktu Habis!</red> <gray>Ikan berhasil meloloskan diri.</gray>");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 0.9f);
            return;
        }

        float pctFloat = (float) Math.max(0.0, Math.min(1.0, session.physics.progress));
        int pctInt = Math.round(pctFloat * 100.0f);
        session.bossBar.progress(pctFloat);
        session.bossBar.color(pctFloat >= 0.65f ? BossBar.Color.GREEN : BossBar.Color.YELLOW);
        session.bossBar.name(mm.deserialize(
                "<gold><bold>Timing Anchor</bold></gold> <dark_gray>|</dark_gray> "
                        + session.result.lootItem.getDisplayName()
                        + " <dark_gray>|</dark_gray> <yellow>" + pctInt + "%</yellow> <dark_gray>(" + remainingSec + "s)</dark_gray>"));

        if (session.usePixelHud) {
            Component titleComp = mm.deserialize(FishingHudRenderer.renderProgressFishermanTitle(session.physics.progress));
            Component subComp = mm.deserialize(FishingHudRenderer.renderTimingAnchorSubtitle(session.colorBarIndex, session.anchorPos));
            player.showTitle(Title.title(titleComp, subComp, HUD_TITLE_TIMES));
            String hint = session.lastAnchorFeedback != null ? session.lastAnchorFeedback : "<green>Klik / Shift pas di Zona Hijau!</green>";
            sendP4ActionBar(player, mm.deserialize(FishingHudRenderer.renderJavaControlPrompt("Timing Anchor", pctInt, hint)), 12);
        } else {
            sendP4ActionBar(player, mm.deserialize(
                    FishingHudRenderer.renderTimingAnchorTextFallback(session.colorBarIndex, session.anchorPos, pctInt)), 12);
        }
    }

    private void tickTensionPullSession(@NotNull Player player, @NotNull MinigameSession session) {
        long now = System.currentTimeMillis();
        boolean pulling = player.isSneaking() || (now - session.lastPullEpochMs) <= PULL_WINDOW_MS;

        // Toggle struggling phases smoothly
        session.strugglePhaseTicks -= 2;
        if (session.strugglePhaseTicks <= 0) {
            session.struggling = !session.struggling;
            session.strugglePhaseTicks = session.struggling
                    ? ThreadLocalRandom.current().nextInt(20, 42)
                    : ThreadLocalRandom.current().nextInt(30, 56);
            if (session.struggling) {
                player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.65f, 0.75f);
            }
        }

        TensionStepOutcome res = advanceTensionPull(
                session.physics.progress,
                session.tensionStrain,
                pulling,
                session.struggling,
                session.physics.resilience,
                session.physics.rarity,
                0.10
        );
        session.physics.progress = res.nextProgress();
        session.tensionStrain = res.nextStrain();

        float pctFloat = (float) Math.max(0.0, Math.min(1.0, session.physics.progress));
        int pctInt = Math.round(pctFloat * 100.0f);
        int strainPct = (int) Math.round(session.tensionStrain * 100.0);

        session.bossBar.progress(pctFloat);
        session.bossBar.color(session.tensionStrain >= 0.72 ? BossBar.Color.RED
                : (session.struggling ? BossBar.Color.YELLOW : BossBar.Color.GREEN));
        session.bossBar.name(mm.deserialize(
                "<#38bdf8><bold>Tension Pull</bold></#38bdf8> <dark_gray>|</dark_gray> "
                        + session.result.lootItem.getDisplayName()
                        + " <dark_gray>|</dark_gray> <yellow>" + pctInt + "%</yellow> <dark_gray>· Tegang " + strainPct + "%</dark_gray>"));

        if (session.usePixelHud) {
            Component titleComp = mm.deserialize(FishingHudRenderer.renderStrainFishermanTitle(session.tensionStrain));
            Component subComp = mm.deserialize(FishingHudRenderer.renderTensionPullSubtitle(
                    session.physics.progress, session.struggling, session.elapsedTicks, session.environment));
            player.showTitle(Title.title(titleComp, subComp, HUD_TITLE_TIMES));
            String tip = session.struggling
                    ? "<red><bold>LEPAS! Ikan Berontak!</bold></red>"
                    : "<green><bold>TARIK! Tahan Shift / Klik</bold></green>";
            sendP4ActionBar(player, mm.deserialize(FishingHudRenderer.renderJavaControlPrompt("Tension Pull", pctInt, tip)), 12);
        } else {
            sendP4ActionBar(player, mm.deserialize(
                    FishingHudRenderer.renderTensionPullTextFallback(session.physics.progress, session.tensionStrain, session.struggling)), 12);
        }

        if (session.elapsedTicks % 6 == 0) {
            player.playSound(
                    player.getLocation(),
                    session.struggling ? Sound.BLOCK_NOTE_BLOCK_BASS : Sound.BLOCK_NOTE_BLOCK_HAT,
                    0.35f,
                    session.struggling ? 0.65f : 1.45f
            );
        }

        if (res.status() == StepStatus.CAUGHT) {
            completeCatch(player, session);
        } else if (res.status() == StepStatus.LOST) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).resetComboStreak();
            cancelSession(player.getUniqueId(), "<red>Senar Putus!</red> <gray>Ketegangan tali mencapai 100% saat ikan berontak.</gray>");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.85f, 0.85f);
        }
    }

    private void tickBalanceRaftSession(@NotNull Player player, @NotNull MinigameSession session) {
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        boolean pulling = player.isSneaking() || (now - session.lastPullEpochMs) <= PULL_WINDOW_MS;
        double randomSigned = ThreadLocalRandom.current().nextDouble(-1.0, 1.0);

        MinigameStepOutcome outcome = advanceStep(session.physics, 0.10, pulling, randomSigned, session.passive);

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
                "<aqua><bold>Fisch Raft</bold></aqua> <dark_gray>|</dark_gray> "
                        + session.result.lootItem.getDisplayName()
                        + " <dark_gray>|</dark_gray> <yellow>" + pctInt + "%</yellow>"));

        if (session.usePixelHud) {
            Component titleComp = mm.deserialize(FishingHudRenderer.renderProgressFishermanTitle(session.physics.progress));
            Component subComp = mm.deserialize(FishingHudRenderer.renderBalanceRaftSubtitle(
                    session.physics.barPos,
                    session.physics.barHalfWidth,
                    session.physics.fishPos,
                    outcome.inside,
                    session.elapsedTicks,
                    session.environment
            ));
            player.showTitle(Title.title(titleComp, subComp, HUD_TITLE_TIMES));
            String hint = outcome.inside
                    ? "<green>Pertahankan ikan di dalam rakit!</green>"
                    : "<yellow>Klik / Tahan Shift untuk kejar ikan!</yellow>";
            sendP4ActionBar(player, mm.deserialize(FishingHudRenderer.renderJavaControlPrompt("Fisch Raft", pctInt, hint)), 12);
        } else {
            String track = renderBarTrack(
                    session.physics.barPos,
                    session.physics.barHalfWidth,
                    session.physics.fishPos,
                    outcome.inside,
                    DEFAULT_TRACK_SLOTS
            );
            sendP4ActionBar(player, mm.deserialize(
                    "<dark_gray>[</dark_gray>" + track + "<dark_gray>]</dark_gray> <yellow>" + pctInt
                            + "%</yellow> <dark_gray>|</dark_gray> <white>Klik / Tahan Shift</white>"), 12);
        }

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
        boolean isFirstDiscovery = res.isFish && !stats.hasDiscoveredSpecies(res.lootItem.getId());
        int combo = stats.incrementComboStreak();
        if (res.isFish && combo >= 2) {
            double comboMult = 1.0 + Math.min(0.20, combo * 0.02);
            plugin.getLootGenerator().applyCatchMutation(res.item, "Combo x" + combo, "#38bdf8", comboMult);
        }

        FishingSpotService spotSvc = plugin.getSpotService();
        Location spotOrigin = session.hookLocation != null ? session.hookLocation : player.getLocation();
        FishingSpotService.ActiveSpot spot = spotSvc != null ? spotSvc.getActiveSpotAt(spotOrigin) : null;
        if (spot == null && spotSvc != null && session.hookLocation != null) {
            spot = spotSvc.getActiveSpotAt(player.getLocation());
        }

        com.apexsions.fishing.model.FishRarity leapRarity = res.lootItem != null ? res.lootItem.getRarity() : com.apexsions.fishing.model.FishRarity.COMMON;
        FishLeapAnimator.launchCatch(plugin, player, session.hookLocation, res.item, session.environment, leapRarity, null);

        if (spot != null) {
            if (spot.type.getExtraDropCount() > 0) {
                for (int i = 0; i < spot.type.getExtraDropCount(); i++) {
                    FishLeapAnimator.launchCatch(plugin, player, session.hookLocation, res.item.clone(), session.environment, leapRarity, null);
                }
            }
            spotSvc.consumeCatch(spot);
        }

        // Synergy with ApexsionsCustomEnchants 'bait' enchant (double drop on manual reel win!)
        int baitEnchLvl = getCustomEnchantLevel(session.rodSnapshot, "bait");
        if (baitEnchLvl > 0 && ThreadLocalRandom.current().nextInt(100) < Math.min(60, 20 * baitEnchLvl)) {
            FishLeapAnimator.launchCatch(plugin, player, session.hookLocation, res.item.clone(), session.environment, leapRarity, null);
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
            boolean precCut = plugin.getRodManager().hasAugment(session.rodSnapshot, RodAugment.PRECISION_CUTTING);
            double entMult = 1.0 + FishingSkill.ENTROPY_HARVESTER.getTotalBonus(stats.getSkillLevel(FishingSkill.ENTROPY_HARVESTER.getId()));
            if (plugin.getGearService() != null) entMult += plugin.getGearService().getPlayerSetBonus(player).entropyBonus();
            if (plugin.getTotemService() != null) entMult += plugin.getTotemService().getTotemBonusAt(spotOrigin).entropyBonus();
            long gainedEntropy = Math.round(LootGenerator.calculateCatchEntropy(res.lootItem.getRarity(), precCut) * entMult);
            stats.addEntropy(gainedEntropy);
            plugin.getVaultStorage().savePlayerData(uuid);
            if (isFirstDiscovery) {
                try {
                    if (ApexsionsCoreProvider.isAvailable()) {
                        ApexsionsCoreProvider.get().sendToast(
                                player, "goal", res.item, "<#f5c542><bold>Spesies Baru!</bold></#f5c542>", res.lootItem.getDisplayName()
                        );
                    }
                } catch (Throwable ignored) {}
            }
            if (plugin.getDerbyService() != null) {
                plugin.getDerbyService().recordCatch(player, res.lootItem.getRarity(), res.weightKg);
            }
            player.sendActionBar(mm.deserialize("<green><bold>TERTANGKAP!</bold></green> ")
                    .append(mm.deserialize(res.lootItem.getDisplayName()))
                    .append(mm.deserialize(" <gold>(" + String.format(Locale.US, "%.2f", res.weightKg)
                            + " kg)</gold> <light_purple>+" + gainedEntropy + " Entropy</light_purple>" + comboTag)));
            if (plugin.getSeaCreatureService() != null) {
                double spotScBonus = spot != null ? spot.type.getSeaCreatureBonus() : 0.0;
                plugin.getSeaCreatureService().tryTriggerSeaCreature(player, session.rodSnapshot, spotOrigin, session.environment, spotScBonus);
            }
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
                    LootGenerator.CatchResult echo = plugin.getLootGenerator().generateCatch(player, session.rodSnapshot, session.zone, session.environment);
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
            double xpMult = 1.0 + FishingSkill.EXPERIENCED_ANGLER.getTotalBonus(
                    plugin.getVaultStorage().getStats(player.getUniqueId()).getSkillLevel(FishingSkill.EXPERIENCED_ANGLER.getId()));
            if (plugin.getGearService() != null) xpMult += plugin.getGearService().getPlayerSetBonus(player).xpBonus();
            totalTarget = Math.round(totalTarget * xpMult);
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
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                com.apexsions.core.api.ApexsionsCoreProvider.get().setFishingMinigameActive(uuid, false);
            }
        } catch (Throwable ignored) {}
        BukkitTask task = minigameTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        if (player != null && bossBar != null) {
            try {
                player.hideBossBar(bossBar);
                player.clearTitle();
            } catch (Throwable ignored) {}
        }
    }

    public void cancelAllSessions() {
        for (UUID uuid : activeSessions.keySet()) {
            MinigameSession session = activeSessions.remove(uuid);
            try {
                if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                    com.apexsions.core.api.ApexsionsCoreProvider.get().setFishingMinigameActive(uuid, false);
                }
            } catch (Throwable ignored) {}
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && session != null && session.bossBar != null) {
                try {
                    player.hideBossBar(session.bossBar);
                    player.clearTitle();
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

    public record TensionStepOutcome(StepStatus status, double nextProgress, double nextStrain) {}

    public static double computeAnchorSweepSpeed(@NotNull FishRarity rarity, double resilience) {
        double base = switch (rarity) {
            case COMMON -> 0.55;
            case UNCOMMON -> 0.68;
            case RARE -> 0.80;
            case EPIC -> 0.92;
            case LEGENDARY -> 1.05;
            case SECRET -> 1.18;
        };
        double damping = Math.max(0.55, Math.min(1.15, 1.0 - resilience * 0.45));
        return base * damping;
    }

    public static double[] advanceTimingAnchor(double pos, double dir, double speedPerSec, double dtSec) {
        double safeDt = Math.max(0.01, Math.min(0.25, dtSec));
        double nextDir = dir >= 0.0 ? 1.0 : -1.0;
        double nextPos = pos + nextDir * speedPerSec * safeDt;
        if (nextPos >= 1.0) {
            nextPos = Math.max(0.0, 2.0 - nextPos);
            nextDir = -1.0;
        } else if (nextPos <= 0.0) {
            nextPos = Math.min(1.0, -nextPos);
            nextDir = 1.0;
        }
        return new double[]{nextPos, nextDir};
    }

    public static @NotNull TensionStepOutcome advanceTensionPull(double progress,
                                                                 double strain,
                                                                 boolean pulling,
                                                                 boolean struggling,
                                                                 double resilience,
                                                                 @NotNull FishRarity rarity,
                                                                 double dtSec) {
        double dt = Math.max(0.01, Math.min(0.25, dtSec));
        double resDamp = Math.max(0.50, Math.min(1.20, 1.0 - resilience * 0.55));
        double rarityScale = switch (rarity) {
            case COMMON -> 0.85;
            case UNCOMMON -> 0.95;
            case RARE -> 1.05;
            case EPIC -> 1.15;
            case LEGENDARY -> 1.28;
            case SECRET -> 1.40;
        };

        double nextProgress = progress;
        double nextStrain = strain;

        if (pulling) {
            if (struggling) {
                nextProgress = Math.min(1.0, nextProgress + 0.05 * dt);
                nextStrain = Math.min(1.0, nextStrain + (0.42 * rarityScale * resDamp) * dt);
            } else {
                nextProgress = Math.min(1.0, nextProgress + (0.24 / Math.sqrt(rarityScale)) * dt);
                nextStrain = Math.min(1.0, nextStrain + (0.09 * resDamp) * dt);
            }
        } else {
            nextProgress = Math.max(0.0, nextProgress - (struggling ? 0.055 : 0.030) * dt);
            nextStrain = Math.max(0.0, nextStrain - 0.34 * dt);
        }

        StepStatus status = StepStatus.RUNNING;
        if (nextProgress >= 1.0 - 1e-6) {
            status = StepStatus.CAUGHT;
        } else if (nextStrain >= 1.0 - 1e-6) {
            status = StepStatus.LOST;
        }
        return new TensionStepOutcome(status, nextProgress, nextStrain);
    }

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
        final MinigameMode mode;
        final boolean usePixelHud;
        final MinigamePhysicsState physics;
        final BossBar bossBar;
        final FishingEnvironment environment;
        final @Nullable Location hookLocation;
        int colorBarIndex;
        double anchorPos = 0.08;
        double anchorDir = 1.0;
        long lastAnchorClickMs = 0L;
        int anchorMisses = 0;
        @Nullable String lastAnchorFeedback = null;
        double tensionStrain = 0.05;
        boolean struggling = false;
        int strugglePhaseTicks = 28;
        long lastPullEpochMs = 0L;
        int elapsedTicks = 0;
        FishingHudRenderer.DanceDirection[] danceSequence = null;
        int danceIndex = 0;
        int danceLives = 3;
        int danceMaxLives = 3;
        int lastWrongIndex = -1;
        int danceWrongTicks = 0;
        long lastDanceInputMs = 0L;

        MinigameSession(Player player,
                        @Nullable ItemStack rodSnapshot,
                        @Nullable FishingZone zone,
                        LootGenerator.CatchResult result,
                        String passive,
                        MinigameMode mode,
                        int colorBarIndex,
                        boolean usePixelHud,
                        MinigamePhysicsState physics,
                        BossBar bossBar,
                        FishingEnvironment environment,
                        @Nullable Location hookLocation) {
            this.player = player;
            this.rodSnapshot = rodSnapshot;
            this.zone = zone;
            this.result = result;
            this.passive = passive;
            this.mode = mode;
            this.colorBarIndex = colorBarIndex;
            this.usePixelHud = usePixelHud;
            this.physics = physics;
            this.bossBar = bossBar;
            this.environment = environment != null ? environment : FishingEnvironment.WATER;
            this.hookLocation = hookLocation;
        }
    }
}
