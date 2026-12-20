package com.apexsions.core.ui;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * V5.6 4-Lane Priority ActionBar Arbiter (eliminates flicker & overwriting across all 9 plugins).
 *
 * Priority lanes:
 *   P4 CRITICAL — Fishing minigame bar, claim/PvP error blocks, admin chat prompt (hold 30t)
 *   P3 COMBAT   — Weapon combo I·II·III & skill/wing cooldown bar (hold 35t)
 *   P2 FEEDBACK — XP gains, pose tips, region transition notes, chat mentions (hold 30t)
 *   P1 AMBIENT  — Brief held-weapon ready indicator (hold 20t)
 */
public class ActionBarArbiter implements Listener {

    public enum Priority {
        AMBIENT(1),
        FEEDBACK(2),
        COMBAT(3),
        CRITICAL(4);

        private final int level;

        Priority(int level) {
            this.level = level;
        }

        public int level() {
            return level;
        }

        public static @NotNull Priority fromLevel(int lvl) {
            return switch (lvl) {
                case 4 -> CRITICAL;
                case 3 -> COMBAT;
                case 2 -> FEEDBACK;
                default -> AMBIENT;
            };
        }
    }

    private record ActiveSlot(int priority, long expiresAtTick) {}

    private final Map<UUID, ActiveSlot> activeSlots = new ConcurrentHashMap<>();
    private final LongSupplier tickClock;

    public ActionBarArbiter() {
        this(() -> System.currentTimeMillis() / 50L);
    }

    /** Testing constructor with deterministic tick clock. */
    public ActionBarArbiter(@NotNull LongSupplier tickClock) {
        this.tickClock = tickClock;
    }

    /**
     * Checks whether a new message at {@code priority} is allowed to take over the player's
     * ActionBar right now, and if so reserves the slot for {@code holdTicks}.
     */
    public boolean tryAcquire(@NotNull UUID uuid, @NotNull Priority priority, int holdTicks) {
        long nowTick = tickClock.getAsLong();
        int safeHold = Math.max(1, holdTicks);
        final boolean[] allowed = {false};
        activeSlots.compute(uuid, (id, current) -> {
            if (current == null || nowTick >= current.expiresAtTick || priority.level() >= current.priority) {
                allowed[0] = true;
                return new ActiveSlot(priority.level(), nowTick + safeHold);
            }
            return current;
        });
        return allowed[0];
    }

    public boolean send(@Nullable Player player, @NotNull Priority priority, @Nullable Component msg, int holdTicks) {
        if (player == null || msg == null) {
            return false;
        }
        if (!tryAcquire(player.getUniqueId(), priority, holdTicks)) {
            return false;
        }
        player.sendActionBar(msg);
        return true;
    }

    public boolean send(@Nullable Player player, int priorityLevel, @Nullable Component msg, int holdTicks) {
        return send(player, Priority.fromLevel(priorityLevel), msg, holdTicks);
    }

    public void release(@NotNull UUID uuid) {
        activeSlots.remove(uuid);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        release(event.getPlayer().getUniqueId());
    }
}
