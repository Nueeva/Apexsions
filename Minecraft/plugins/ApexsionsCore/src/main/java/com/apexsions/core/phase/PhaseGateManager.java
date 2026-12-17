package com.apexsions.core.phase;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Controls seasonal dimension progression locks (Phase 1: Nether & The End sealed by the Aetherial Conclave).
 * Configurable via {@code config.yml} ({@code phase-gate.*}) and toggleable live via {@code /ac portal}.
 */
public class PhaseGateManager {

    private static final long FEEDBACK_COOLDOWN_MS = 2500L;

    public static final String DEFAULT_NETHER_LOCKED_MSG =
            "<#f5c542>Segel Conclave</#f5c542> <dark_gray>·</dark_gray> <red>Gerbang <gold>Nether (Cinder Veil)</gold> masih disegel pada <yellow>Fase 1</yellow>. Perkuat kerajaanmu di Overworld terlebih dahulu!</red>";
    public static final String DEFAULT_END_LOCKED_MSG =
            "<#f5c542>Segel Conclave</#f5c542> <dark_gray>·</dark_gray> <dark_purple>Gerbang <light_purple>The End (Fractured Edge)</light_purple> terhalang <red>Void Corrosion</red>. Pelindung khusus baru tersedia di fase berikutnya!</dark_purple>";
    public static final String DEFAULT_IGNITION_BLOCKED_MSG =
            "<#f5c542>Segel Conclave</#f5c542> <dark_gray>·</dark_gray> <yellow>Api portal padam oleh Segel Conclave — gerbang <gold>Nether</gold> belum dibuka pada <white>Fase 1</white>.</yellow>";

    private final @Nullable ApexsionsCorePlugin plugin;
    private final Supplier<FileConfiguration> configSupplier;
    private final Runnable saveAction;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Long> feedbackCooldowns = new ConcurrentHashMap<>();

    private volatile boolean enabled = true;
    private volatile int currentPhase = 1;
    private volatile boolean lockNether = true;
    private volatile boolean lockEnd = true;
    private volatile boolean blockNetherPortalIgnition = true;
    private volatile boolean blockNonPortalTeleport = true;
    private volatile String netherLockedMessage = DEFAULT_NETHER_LOCKED_MSG;
    private volatile String endLockedMessage = DEFAULT_END_LOCKED_MSG;
    private volatile String netherIgnitionBlockedMessage = DEFAULT_IGNITION_BLOCKED_MSG;

    public PhaseGateManager(@NotNull ApexsionsCorePlugin plugin) {
        this(
                plugin,
                () -> plugin.getConfigManager().getMainConfig(),
                () -> {
                    try {
                        FileConfiguration cfg = plugin.getConfigManager().getMainConfig();
                        if (cfg != null) {
                            cfg.save(new File(plugin.getDataFolder(), "config.yml"));
                        }
                    } catch (Exception e) {
                        plugin.getLogger().warning("Failed to save phase-gate state to config.yml: " + e.getMessage());
                    }
                }
        );
    }

    /**
     * Test-friendly constructor that does not require a live Bukkit server or file I/O.
     */
    public PhaseGateManager(@Nullable ApexsionsCorePlugin plugin,
                            @NotNull Supplier<FileConfiguration> configSupplier,
                            @NotNull Runnable saveAction) {
        this.plugin = plugin;
        this.configSupplier = configSupplier;
        this.saveAction = saveAction;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = configSupplier.get();
        if (cfg == null) {
            return;
        }
        this.enabled = cfg.getBoolean("phase-gate.enabled", true);
        this.currentPhase = Math.max(1, cfg.getInt("phase-gate.current-phase", 1));
        this.lockNether = cfg.getBoolean("phase-gate.lock-nether", true);
        this.lockEnd = cfg.getBoolean("phase-gate.lock-end", true);
        this.blockNetherPortalIgnition = cfg.getBoolean("phase-gate.block-nether-portal-ignition", true);
        this.blockNonPortalTeleport = cfg.getBoolean("phase-gate.block-non-portal-teleport", true);
        this.netherLockedMessage = cfg.getString("phase-gate.messages.nether-locked", DEFAULT_NETHER_LOCKED_MSG);
        this.endLockedMessage = cfg.getString("phase-gate.messages.end-locked", DEFAULT_END_LOCKED_MSG);
        this.netherIgnitionBlockedMessage = cfg.getString("phase-gate.messages.nether-ignition-blocked", DEFAULT_IGNITION_BLOCKED_MSG);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public boolean isNetherLocked() {
        return enabled && lockNether;
    }

    public boolean isEndLocked() {
        return enabled && lockEnd;
    }

    public boolean isBlockNetherPortalIgnition() {
        return enabled && blockNetherPortalIgnition;
    }

    public boolean isBlockNonPortalTeleport() {
        return enabled && blockNonPortalTeleport;
    }

    public boolean isDimensionLocked(@Nullable World.Environment environment) {
        if (!enabled || environment == null) {
            return false;
        }
        return switch (environment) {
            case NETHER -> lockNether;
            case THE_END -> lockEnd;
            default -> false;
        };
    }

    /**
     * Physical portal bypass requires explicit {@code apexsions.phase.bypass} ({@code default: false})
     * so OPs can playtest the seal reliably.
     */
    public boolean canBypassPortal(@Nullable Player player) {
        return player != null && player.hasPermission(Permissions.PHASE_BYPASS);
    }

    /**
     * Non-portal command/plugin teleports (e.g. {@code /mvtp} while builders prepare Nether) allow admins.
     */
    public boolean canBypassNonPortalTeleport(@Nullable Player player) {
        return player != null && (player.hasPermission(Permissions.PHASE_BYPASS) || player.hasPermission(Permissions.ADMIN));
    }

    public void setNetherLocked(boolean locked, boolean persist) {
        this.lockNether = locked;
        if (persist) {
            persistState();
        }
    }

    public void setEndLocked(boolean locked, boolean persist) {
        this.lockEnd = locked;
        if (persist) {
            persistState();
        }
    }

    /**
     * Applies a canonical Apexsions seasonal phase preset:
     * <ul>
     *   <li>Phase 1: Nether &amp; The End locked</li>
     *   <li>Phase 2: Nether unlocked, The End locked</li>
     *   <li>Phase 3+: Both unlocked</li>
     * </ul>
     */
    public void applyPhasePreset(int phase, boolean broadcast) {
        int clamped = Math.max(1, Math.min(4, phase));
        boolean prevNetherLocked = this.lockNether;
        boolean prevEndLocked = this.lockEnd;

        this.currentPhase = clamped;
        this.enabled = true;
        if (clamped == 1) {
            this.lockNether = true;
            this.lockEnd = true;
        } else if (clamped == 2) {
            this.lockNether = false;
            this.lockEnd = true;
        } else {
            this.lockNether = false;
            this.lockEnd = false;
        }
        persistState();

        if (!broadcast || plugin == null) {
            return;
        }

        if (prevNetherLocked && !this.lockNether && this.lockEnd) {
            Bukkit.broadcast(mm.deserialize(
                    "<#f5c542><bold>✦ SEGEL CONCLAVE TERBUKA ✦</bold></#f5c542> <dark_gray>·</dark_gray> <gold>Fase 2 dimulai!</gold> <gray>Gerbang menuju <gold>Nether (Cinder Veil)</gold> kini resmi dibuka!</gray>"));
        } else if (prevEndLocked && !this.lockEnd) {
            Bukkit.broadcast(mm.deserialize(
                    "<dark_purple><bold>✦ RETAKAN TEPIAN TERBUKA ✦</bold></dark_purple> <dark_gray>·</dark_gray> <light_purple>Fase " + clamped + " dimulai!</light_purple> <gray>Gerbang <light_purple>The End (Fractured Edge)</light_purple> kini dapat dimasuki!</gray>"));
        } else if (clamped == 1) {
            Bukkit.broadcast(mm.deserialize(
                    "<#f5c542>Segel Conclave</#f5c542> <dark_gray>·</dark_gray> <gray>Dunia berada di <yellow>Fase 1</yellow>: gerbang <gold>Nether</gold> & <light_purple>The End</light_purple> tersegel sementara.</gray>"));
        }
    }

    private void persistState() {
        FileConfiguration cfg = configSupplier.get();
        if (cfg != null) {
            cfg.set("phase-gate.enabled", enabled);
            cfg.set("phase-gate.current-phase", currentPhase);
            cfg.set("phase-gate.lock-nether", lockNether);
            cfg.set("phase-gate.lock-end", lockEnd);
            saveAction.run();
        }
    }

    public boolean sendBlockedFeedback(@NotNull Player player, @NotNull World.Environment targetEnv, boolean ignitionOnly) {
        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        Long last = feedbackCooldowns.get(uuid);
        if (last != null && (now - last) < FEEDBACK_COOLDOWN_MS) {
            return false;
        }
        feedbackCooldowns.put(uuid, now);

        String rawMsg;
        String actionBar;
        if (ignitionOnly && targetEnv == World.Environment.NETHER) {
            rawMsg = netherIgnitionBlockedMessage;
            actionBar = "<gold>Nether</gold> <dark_gray>·</dark_gray> <red>Tersegel pada Fase " + currentPhase + "</red>";
        } else if (targetEnv == World.Environment.THE_END) {
            rawMsg = endLockedMessage;
            actionBar = "<light_purple>The End</light_purple> <dark_gray>·</dark_gray> <red>Terkunci oleh Void Corrosion</red>";
        } else {
            rawMsg = netherLockedMessage;
            actionBar = "<gold>Nether</gold> <dark_gray>·</dark_gray> <red>Tersegel pada Fase " + currentPhase + "</red>";
        }

        Component chatComp = mm.deserialize(rawMsg);
        player.sendMessage(chatComp);
        player.sendActionBar(mm.deserialize(actionBar));
        if (player.getLocation() != null) {
            player.playSound(player.getLocation(), "minecraft:block.respawn_anchor.deplete", 0.7f, 0.85f);
        }
        return true;
    }

    public void clearCooldown(@NotNull UUID playerId) {
        feedbackCooldowns.remove(playerId);
    }

    public String getPhaseDisplayName() {
        return switch (currentPhase) {
            case 1 -> "Fase 1 · Fajar Tiga Kerajaan (Overworld)";
            case 2 -> "Fase 2 · Terbukanya Cinder Veil (Nether)";
            case 3 -> "Fase 3 · Tepian Kehampaan (The End)";
            default -> "Fase 4 · The Second Rift (Umbra)";
        };
    }
}
