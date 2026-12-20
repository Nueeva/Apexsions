package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.advancements.Advancement;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementDisplay;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementHolder;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementProgress;
import com.github.retrooper.packetevents.protocol.advancements.AdvancementType;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAdvancements;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * V5.6 Zero-Disk Advancement Toast Manager (`WrapperPlayServerUpdateAdvancements`).
 *
 * Anti-collision safeguards:
 *   - Strict FIFO queue per player: max 2 active toasts with 2.5s (50-tick) spacing so
 *     toast stacks NEVER descend into the right-side TAB Scoreboard!
 *   - 3-second dedup window by category key.
 *   - Holds non-critical toasts automatically while `ScreenChoreographer.isFishingMinigameActive`.
 *   - Removes ephemeral advancement ID 2 ticks later (zero disk files in world/advancements/).
 *   - Automatic clean chat fallback for Bedrock clients or when PacketEvents is absent.
 */
public class NativeToastManager implements Listener {

    public enum ToastFrame {
        TASK(AdvancementType.TASK),
        GOAL(AdvancementType.GOAL),
        CHALLENGE(AdvancementType.CHALLENGE);

        private final AdvancementType peType;

        ToastFrame(AdvancementType peType) {
            this.peType = peType;
        }

        public AdvancementType peType() {
            return peType;
        }

        public static @NotNull ToastFrame parse(@Nullable String raw) {
            if (raw == null || raw.isBlank()) return TASK;
            return switch (raw.toUpperCase(Locale.ROOT).trim()) {
                case "GOAL", "GOLD", "EMAS" -> GOAL;
                case "CHALLENGE", "PURPLE", "BOSS", "SECRET" -> CHALLENGE;
                default -> TASK;
            };
        }
    }

    public record QueuedToast(
            @NotNull ToastFrame frame,
            @NotNull ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @Nullable String dedupKey
    ) {}

    public static final int MAX_SIMULTANEOUS = 2;
    public static final long TOAST_SPACING_MS = 2_500L;
    public static final long DEDUP_WINDOW_MS = 3_000L;

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore prefsStore;
    private final ApexsionsAudioManager audioManager;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final AtomicLong seq = new AtomicLong(1L);
    private final LongSupplier nowMs;

    private final Map<UUID, Deque<QueuedToast>> queues = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<Long>> activeTimestamps = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Long>> dedupCache = new ConcurrentHashMap<>();
    private ScreenChoreographer choreographer;
    private BukkitTask flushTask;

    public NativeToastManager(
            @Nullable ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore prefsStore,
            @Nullable ApexsionsAudioManager audioManager
    ) {
        this(plugin, prefsStore, audioManager, System::currentTimeMillis);
    }

    /** Testing constructor with deterministic clock. */
    public NativeToastManager(
            @Nullable ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore prefsStore,
            @Nullable ApexsionsAudioManager audioManager,
            @NotNull LongSupplier nowMs
    ) {
        this.plugin = plugin;
        this.prefsStore = prefsStore;
        this.audioManager = audioManager;
        this.nowMs = nowMs;
    }

    public void setChoreographer(@Nullable ScreenChoreographer choreographer) {
        this.choreographer = choreographer;
    }

    public void start() {
        stop();
        if (plugin != null && plugin.isEnabled() && Bukkit.getServer() != null) {
            this.flushTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickQueues, 10L, 10L);
        }
    }

    public void stop() {
        if (this.flushTask != null) {
            try {
                this.flushTask.cancel();
            } catch (Throwable ignored) {}
            this.flushTask = null;
        }
        queues.clear();
        activeTimestamps.clear();
        dedupCache.clear();
    }

    public boolean enqueue(
            @NotNull UUID uuid,
            @NotNull ToastFrame frame,
            @Nullable ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @Nullable String dedupKey
    ) {
        if (!prefsStore.get(uuid).isToastsEnabled()) {
            return false;
        }
        long now = nowMs.getAsLong();
        if (dedupKey != null && !dedupKey.isBlank()) {
            Map<String, Long> seen = dedupCache.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>());
            Long prev = seen.get(dedupKey);
            if (prev != null && (now - prev) < DEDUP_WINDOW_MS) {
                return false;
            }
            seen.put(dedupKey, now);
        }
        ItemStack safeIcon = (icon != null && !TooltipStyleManager.isAirMaterial(icon.getType()))
                ? icon.clone() : new ItemStack(Material.NETHER_STAR);
        safeIcon.setAmount(1);

        Deque<QueuedToast> q = queues.computeIfAbsent(uuid, k -> new ArrayDeque<>());
        synchronized (q) {
            if (q.size() >= 12) {
                q.pollFirst(); // bound queue against event storms
            }
            q.addLast(new QueuedToast(frame, safeIcon, titleMm, descMm == null ? "" : descMm, critical, dedupKey));
        }
        return true;
    }

    public void sendToast(
            @Nullable Player player,
            @NotNull ToastFrame frame,
            @Nullable ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm
    ) {
        sendToast(player, frame, icon, titleMm, descMm, false, null);
    }

    public void sendToast(
            @Nullable Player player,
            @NotNull ToastFrame frame,
            @Nullable ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @Nullable String dedupKey
    ) {
        if (player == null) return;
        if (enqueue(player.getUniqueId(), frame, icon, titleMm, descMm, critical, dedupKey)) {
            drainPlayer(player);
        }
    }

    public void broadcastToast(
            @NotNull ToastFrame frame,
            @Nullable ItemStack icon,
            @NotNull String titleMm,
            @NotNull String descMm,
            boolean critical,
            @Nullable String dedupKey
    ) {
        if (Bukkit.getServer() == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            sendToast(player, frame, icon, titleMm, descMm, critical, dedupKey);
        }
    }

    public int getQueuedCount(@NotNull UUID uuid) {
        Deque<QueuedToast> q = queues.get(uuid);
        if (q == null) return 0;
        synchronized (q) {
            return q.size();
        }
    }

    /** Pops eligible toasts for {@code uuid} while strictly obeying MAX_SIMULTANEOUS, spacing, and fishing lock. */
    public @Nullable QueuedToast pollEligible(@NotNull UUID uuid) {
        boolean minigameLocked = choreographer != null && choreographer.isFishingMinigameActive(uuid);
        Deque<QueuedToast> q = queues.get(uuid);
        if (q == null) return null;

        long now = nowMs.getAsLong();
        Deque<Long> active = activeTimestamps.computeIfAbsent(uuid, k -> new ArrayDeque<>());
        synchronized (active) {
            while (!active.isEmpty() && (now - active.peekFirst()) >= TOAST_SPACING_MS) {
                active.pollFirst();
            }
            if (active.size() >= MAX_SIMULTANEOUS) {
                return null;
            }
        }

        QueuedToast picked = null;
        synchronized (q) {
            if (q.isEmpty()) return null;
            QueuedToast head = q.peekFirst();
            if (minigameLocked && !head.critical) {
                return null;
            }
            picked = q.pollFirst();
        }
        if (picked != null) {
            synchronized (active) {
                active.addLast(now);
            }
        }
        return picked;
    }

    public void flushPlayer(@NotNull Player player) {
        drainPlayer(player);
    }

    private void tickQueues() {
        if (Bukkit.getServer() == null) return;
        for (UUID uuid : queues.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                drainPlayer(p);
            }
        }
    }

    private void drainPlayer(@NotNull Player player) {
        while (true) {
            QueuedToast toast = pollEligible(player.getUniqueId());
            if (toast == null) break;
            deliverNow(player, toast);
        }
    }

    private void deliverNow(@NotNull Player player, @NotNull QueuedToast toast) {
        if (!prefsStore.get(player.getUniqueId()).isToastsEnabled()) return;

        Component title = mm.deserialize(toast.titleMm());
        Component desc = toast.descMm().isBlank() ? Component.empty() : mm.deserialize(toast.descMm());

        boolean sentPacket = false;
        if (!isBedrockPlayer(player)) {
            sentPacket = trySendAdvancementToast(player, toast.frame(), toast.icon(), title, desc);
        }

        if (sentPacket) {
            if (audioManager != null && plugin != null && plugin.getApi() != null
                    && plugin.getApi().hasCustomResourcePack(player.getUniqueId())) {
                String sound = toast.frame() == ToastFrame.CHALLENGE ? "sfx.toast_boss" : "sfx.toast_goal";
                audioManager.playCustomSound(player, sound, 0.45f, 1.0f);
            } else {
                Sound fallbackSfx = toast.frame() == ToastFrame.CHALLENGE
                        ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
                player.playSound(player.getLocation(), fallbackSfx, 0.35f, 1.15f);
            }
        } else {
            // Bedrock / PacketEvents-absent crisp 1-line chat fallback
            String badge = switch (toast.frame()) {
                case CHALLENGE -> "<#c084fc><bold>[✦]</bold></#c084fc>";
                case GOAL -> "<#f5c542><bold>[★]</bold></#f5c542>";
                case TASK -> "<#38bdf8><bold>[•]</bold></#38bdf8>";
            };
            Component line = Component.empty()
                    .append(mm.deserialize(badge + " "))
                    .append(title);
            if (!toast.descMm().isBlank()) {
                line = line.append(mm.deserialize(" <dark_gray>·</dark_gray> ")).append(desc);
            }
            player.sendMessage(line);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.30f, 1.2f);
        }
    }

    private boolean trySendAdvancementToast(
            @NotNull Player player,
            @NotNull ToastFrame frame,
            @NotNull ItemStack icon,
            @NotNull Component title,
            @NotNull Component desc
    ) {
        try {
            if (!Bukkit.getPluginManager().isPluginEnabled("packetevents")) {
                return false;
            }
            com.github.retrooper.packetevents.protocol.item.ItemStack peIcon =
                    SpigotConversionUtil.fromBukkitItemStack(icon);
            ResourceLocation id = new ResourceLocation("apexsions", "toast_" + seq.getAndIncrement());
            AdvancementDisplay display = new AdvancementDisplay(
                    title, desc, peIcon, frame.peType(), null, true, false, 0f, 0f
            );
            Advancement adv = new Advancement(null, display, List.of(List.of("done")), false);
            AdvancementHolder holder = new AdvancementHolder(id, adv);
            AdvancementProgress progress = new AdvancementProgress(
                    Map.of("done", new AdvancementProgress.CriterionProgress(System.currentTimeMillis()))
            );
            WrapperPlayServerUpdateAdvancements addPacket = new WrapperPlayServerUpdateAdvancements(
                    false, List.of(holder), Set.of(), Map.of(id, progress), true
            );
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, addPacket);

            // Clean up ephemeral advancement 2 ticks later (zero world/advancements pollution)
            if (plugin != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) {
                        try {
                            WrapperPlayServerUpdateAdvancements removePacket =
                                    new WrapperPlayServerUpdateAdvancements(false, List.of(), Set.of(id), Map.of(), false);
                            PacketEvents.getAPI().getPlayerManager().sendPacket(player, removePacket);
                        } catch (Throwable ignored) {}
                    }
                }, 2L);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean isBedrockPlayer(@NotNull Player player) {
        try {
            if (player.getUniqueId().getMostSignificantBits() == 0L) {
                return true;
            }
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Method getInst = apiClass.getMethod("getInstance");
            Object inst = getInst.invoke(null);
            Method isFg = apiClass.getMethod("isFloodgatePlayer", UUID.class);
            return Boolean.TRUE.equals(isFg.invoke(inst, player.getUniqueId()));
        } catch (Throwable ignored) {
            return false;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        queues.remove(uuid);
        activeTimestamps.remove(uuid);
        dedupCache.remove(uuid);
    }
}
