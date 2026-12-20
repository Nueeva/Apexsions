package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.chat.clickevent.OpenUrlClickEvent;
import com.github.retrooper.packetevents.protocol.chat.clickevent.RunCommandClickEvent;
import com.github.retrooper.packetevents.protocol.dialog.CommonDialogData;
import com.github.retrooper.packetevents.protocol.dialog.ConfirmationDialog;
import com.github.retrooper.packetevents.protocol.dialog.Dialog;
import com.github.retrooper.packetevents.protocol.dialog.DialogAction;
import com.github.retrooper.packetevents.protocol.dialog.MultiActionDialog;
import com.github.retrooper.packetevents.protocol.dialog.NoticeDialog;
import com.github.retrooper.packetevents.protocol.dialog.ServerLinksDialog;
import com.github.retrooper.packetevents.protocol.dialog.action.StaticAction;
import com.github.retrooper.packetevents.protocol.dialog.body.DialogBody;
import com.github.retrooper.packetevents.protocol.dialog.body.ItemDialogBody;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessage;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessageDialogBody;
import com.github.retrooper.packetevents.protocol.dialog.button.ActionButton;
import com.github.retrooper.packetevents.protocol.dialog.button.CommonButtonData;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerShowDialog;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * V5.6 Native Modal Dialog Manager (`WrapperPlayServerShowDialog`, Java >= 1.21.6).
 *
 * Uses single-use player-bound callback tokens (`/apexdialogcb <token>`, 120s TTL) so
 * clickable dialog buttons execute server-side actions safely without exposing admin cmds.
 * Performs a clean 1-tick inventory-close handoff when opened from inside a Painted Menu!
 * Falls back gracefully to the caller's existing GUI / chat flow on Bedrock or Java < 1.21.6.
 */
public class NativeDialogManager implements CommandExecutor {

    public record DialogButtonSpec(
            @NotNull String labelMm,
            @Nullable String tooltipMm,
            @Nullable Runnable action,
            @Nullable String openUrl
    ) {}

    private record PendingCallback(@NotNull UUID owner, @NotNull Runnable action, long expiresAtMs) {}

    private static final long TOKEN_TTL_MS = 120_000L;
    private static final SecureRandom RNG = new SecureRandom();

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore prefsStore;
    private final ApexsionsAudioManager audioManager;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final LongSupplier nowMs;
    private final Map<String, PendingCallback> callbacks = new ConcurrentHashMap<>();
    private BukkitTask cleanupTask;

    public NativeDialogManager(
            @Nullable ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore prefsStore,
            @Nullable ApexsionsAudioManager audioManager
    ) {
        this(plugin, prefsStore, audioManager, System::currentTimeMillis);
    }

    /** Testing constructor with deterministic clock. */
    public NativeDialogManager(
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

    public void start() {
        stop();
        if (plugin != null && plugin.isEnabled() && Bukkit.getServer() != null) {
            this.cleanupTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::pruneExpired, 600L, 600L);
        }
    }

    public void stop() {
        if (this.cleanupTask != null) {
            try {
                this.cleanupTask.cancel();
            } catch (Throwable ignored) {}
            this.cleanupTask = null;
        }
        callbacks.clear();
    }

    public boolean supportsNativeDialogs(@Nullable Player player) {
        if (player == null) return false;
        if (!prefsStore.get(player.getUniqueId()).isNativeDialogsEnabled()) return false;
        if (NativeToastManager.isBedrockPlayer(player)) return false;
        try {
            if (!Bukkit.getPluginManager().isPluginEnabled("packetevents")) return false;
            ClientVersion ver = PacketEvents.getAPI().getPlayerManager().getClientVersion(player);
            return ver != null && ver.isNewerThanOrEquals(ClientVersion.V_1_21_6);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public String registerCallback(@NotNull UUID owner, @NotNull Runnable action) {
        byte[] bytes = new byte[12];
        RNG.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        callbacks.put(token, new PendingCallback(owner, action, nowMs.getAsLong() + TOKEN_TTL_MS));
        return token;
    }

    /** Executes & consumes a callback token strictly if owned by {@code caller} and unexpired. */
    public boolean consumeCallback(@NotNull UUID caller, @NotNull String token) {
        PendingCallback cb = callbacks.get(token);
        if (cb == null) return false;
        if (nowMs.getAsLong() > cb.expiresAtMs) {
            callbacks.remove(token);
            return false;
        }
        if (!cb.owner.equals(caller)) {
            return false;
        }
        if (callbacks.remove(token, cb)) {
            cb.action.run();
            return true;
        }
        return false;
    }

    private void pruneExpired() {
        long now = nowMs.getAsLong();
        callbacks.entrySet().removeIf(e -> now > e.getValue().expiresAtMs);
    }

    public boolean showConfirmation(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull String yesLabelMm,
            @NotNull Runnable onYes,
            @NotNull String noLabelMm,
            @Nullable Runnable onNo,
            @Nullable Runnable fallback
    ) {
        if (!supportsNativeDialogs(player)) {
            if (fallback != null) fallback.run();
            return false;
        }
        String yesToken = registerCallback(player.getUniqueId(), onYes);
        String noToken = onNo != null ? registerCallback(player.getUniqueId(), onNo) : null;
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        ActionButton yesBtn = makeCmdButton(yesLabelMm, null, 150, "/apexdialogcb " + yesToken);
        ActionButton noBtn = noToken != null
                ? makeCmdButton(noLabelMm, null, 150, "/apexdialogcb " + noToken)
                : new ActionButton(new CommonButtonData(mm.deserialize(noLabelMm), null, 150), null);
        return dispatchWithHandoff(player, new ConfirmationDialog(common, yesBtn, noBtn), fallback);
    }

    public boolean showNotice(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull String okLabelMm,
            @Nullable Runnable fallback
    ) {
        if (!supportsNativeDialogs(player)) {
            if (fallback != null) fallback.run();
            return false;
        }
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        ActionButton okBtn = new ActionButton(new CommonButtonData(mm.deserialize(okLabelMm), null, 140), null);
        return dispatchWithHandoff(player, new NoticeDialog(common, okBtn), fallback);
    }

    public boolean showMultiAction(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull List<DialogButtonSpec> buttons,
            int columns,
            @NotNull String exitLabelMm,
            @Nullable Runnable onExit,
            @Nullable Runnable fallback
    ) {
        if (!supportsNativeDialogs(player)) {
            if (fallback != null) fallback.run();
            return false;
        }
        List<ActionButton> actions = new ArrayList<>(buttons.size());
        for (DialogButtonSpec spec : buttons) {
            if (spec.openUrl() != null && !spec.openUrl().isBlank()) {
                actions.add(new ActionButton(
                        new CommonButtonData(
                                mm.deserialize(spec.labelMm()),
                                spec.tooltipMm() != null ? mm.deserialize(spec.tooltipMm()) : null,
                                156
                        ),
                        new StaticAction(new OpenUrlClickEvent(spec.openUrl()))
                ));
            } else if (spec.action() != null) {
                String tok = registerCallback(player.getUniqueId(), spec.action());
                actions.add(makeCmdButton(spec.labelMm(), spec.tooltipMm(), 156, "/apexdialogcb " + tok));
            }
        }
        ActionButton exitBtn = onExit != null
                ? makeCmdButton(exitLabelMm, null, 140, "/apexdialogcb " + registerCallback(player.getUniqueId(), onExit))
                : new ActionButton(new CommonButtonData(mm.deserialize(exitLabelMm), null, 140), null);
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        return dispatchWithHandoff(player, new MultiActionDialog(common, actions, exitBtn, Math.max(1, columns)), fallback);
    }

    public boolean showServerLinksDialog(@NotNull Player player, @NotNull String titleMm, @Nullable Runnable fallback) {
        if (!supportsNativeDialogs(player)) {
            if (fallback != null) fallback.run();
            return false;
        }
        CommonDialogData common = buildCommon(
                titleMm,
                List.of("<gray>Pilih tautan resmi Apexsions di bawah untuk membuka di browser.</gray>"),
                new ItemStack(Material.COMPASS)
        );
        ActionButton exitBtn = new ActionButton(new CommonButtonData(mm.deserialize("<red>Tutup</red>"), null, 140), null);
        return dispatchWithHandoff(player, new ServerLinksDialog(common, exitBtn, 2, 160), fallback);
    }

    // --- Built-in Server Presets (/guide, /events, /rules, /links, /ac dialog) ---

    public boolean openPreset(@NotNull Player player, @NotNull String presetId) {
        String id = presetId.toLowerCase(Locale.ROOT).trim();
        return switch (id) {
            case "welcome", "guide", "panduan" -> openWelcomeGuide(player);
            case "events", "event", "jadwal" -> openEventsDialog(player);
            case "rules", "aturan" -> openRulesDialog(player);
            case "links", "web", "discord" -> showServerLinksDialog(player, "<#f5c542><bold>Tautan Resmi Apexsions</bold></#f5c542>",
                    () -> {
                        if (plugin != null && plugin.getServerLinksManager() != null) {
                            plugin.getServerLinksManager().sendChatLinks(player);
                        }
                    });
            default -> false;
        };
    }

    public boolean openWelcomeGuide(@NotNull Player player) {
        return showMultiAction(
                player,
                "<#f5c542><bold>✦ Selamat Datang di Apexsions ✦</bold></#f5c542>",
                List.of(
                        "<white>The Peak Civilizations</white>",
                        "<gray>Pilih langkah pertamamu untuk memulai petualangan:</gray>",
                        "<dark_gray>• </dark_gray><yellow>Kerajaan:</yellow> <gray>Sumpah setia ke Zenithar, Solterra, atau Sylvamoor.</gray>",
                        "<dark_gray>• </dark_gray><aqua>Mancing 3D:</aqua> <gray>Joran Fisch, pelampung kosmik & 36 spesies ikan.</gray>"
                ),
                new ItemStack(Material.NETHER_STAR),
                List.of(
                        new DialogButtonSpec("<gold>⚔ Pilih Kerajaan</gold>", "<gray>Buka /kingdom</gray>", () -> player.performCommand("kingdom"), null),
                        new DialogButtonSpec("<aqua>🎣 Kolam Mancing 3D</aqua>", "<gray>Teleport /fishingarea</gray>", () -> player.performCommand("fishingarea"), null),
                        new DialogButtonSpec("<green>🎁 Hadiah Harian</green>", "<gray>Klaim /daily</gray>", () -> player.performCommand("daily"), null),
                        new DialogButtonSpec("<light_purple>❖ Menu Utama</light_purple>", "<gray>Buka /menu</gray>", () -> player.performCommand("menu"), null)
                ),
                2,
                "<gray>Nanti Saja</gray>",
                null,
                () -> player.performCommand("menu")
        );
    }

    public boolean openEventsDialog(@NotNull Player player) {
        return showMultiAction(
                player,
                "<#38bdf8><bold>✦ Kalender & Event Live Apexsions ✦</bold></#38bdf8>",
                List.of(
                        "<gray>Akses cepat seluruh event aktif dan hadiah harian server:</gray>",
                        "<dark_gray>• </dark_gray><gold>Daily Streak 7 Hari</gold> <gray>(Reset 00:00 WIB)</gray>",
                        "<dark_gray>• </dark_gray><aqua>Vote Party</aqua> <gray>& Kafilah Pasar Gelap</gray>",
                        "<dark_gray>• </dark_gray><light_purple>Fishing Surge / Derby</light_purple> <gray>& World Boss Arena</gray>"
                ),
                new ItemStack(Material.CLOCK),
                List.of(
                        new DialogButtonSpec("<green>🎁 Klaim /daily</green>", null, () -> player.performCommand("daily"), null),
                        new DialogButtonSpec("<light_purple>★ Buka /vote</light_purple>", null, () -> player.performCommand("vote"), null),
                        new DialogButtonSpec("<gold>🐪 Cek /caravan</gold>", null, () -> player.performCommand("caravan"), null),
                        new DialogButtonSpec("<aqua>🎣 /fishingarea</aqua>", null, () -> player.performCommand("fishingarea"), null)
                ),
                2,
                "<gray>Tutup</gray>",
                null,
                () -> player.performCommand("events")
        );
    }

    public boolean openRulesDialog(@NotNull Player player) {
        return showNotice(
                player,
                "<#f5c542><bold>✦ Aturan Inti Apexsions ✦</bold></#f5c542>",
                List.of(
                        "<white>1.</white> <gray>Hormati sesama pemain & hindari ujaran kebencian/SARA.</gray>",
                        "<white>2.</white> <gray>Dilarang cheat, X-Ray, dupe, atau eksploitasi bug (lapor lewat /report).</gray>",
                        "<white>3.</white> <gray>Patuhi batas klaim wilayah kerajaan dan dilarang griefing.</gray>",
                        "<white>4.</white> <gray>Transaksi resmi hanya di sistem server & Webstore web.apexsions.com.</gray>"
                ),
                new ItemStack(Material.WRITABLE_BOOK),
                "<green>Saya Paham</green>",
                () -> {
                    player.sendMessage(mm.deserialize("<#f5c542><bold>Aturan Inti Apexsions</bold></#f5c542> <gray>— web.apexsions.com/rules</gray>"));
                    player.sendMessage(mm.deserialize("<gray>1. Hormati pemain · 2. No cheat/dupe · 3. No grief · 4. Gunakan /report jika ada pelanggaran.</gray>"));
                }
        );
    }

    private CommonDialogData buildCommon(String titleMm, List<String> bodyLines, @Nullable ItemStack icon) {
        List<DialogBody> bodies = new ArrayList<>();
        if (icon != null && !icon.getType().isAir()) {
            try {
                ItemStack copy = icon.clone();
                copy.setAmount(1);
                String firstLine = bodyLines.isEmpty() ? "" : bodyLines.get(0);
                bodies.add(new ItemDialogBody(
                        SpigotConversionUtil.fromBukkitItemStack(copy),
                        new PlainMessage(mm.deserialize(firstLine), 240),
                        true, true, 16, 16
                ));
                for (int i = 1; i < bodyLines.size(); i++) {
                    bodies.add(new PlainMessageDialogBody(new PlainMessage(mm.deserialize(bodyLines.get(i)), 260)));
                }
            } catch (Throwable ignored) {
                for (String ln : bodyLines) {
                    bodies.add(new PlainMessageDialogBody(new PlainMessage(mm.deserialize(ln), 260)));
                }
            }
        } else {
            for (String ln : bodyLines) {
                bodies.add(new PlainMessageDialogBody(new PlainMessage(mm.deserialize(ln), 260)));
            }
        }
        return new CommonDialogData(mm.deserialize(titleMm), null, true, false, DialogAction.CLOSE, bodies, List.of());
    }

    private ActionButton makeCmdButton(String labelMm, @Nullable String tooltipMm, int width, String cmd) {
        return new ActionButton(
                new CommonButtonData(
                        mm.deserialize(labelMm),
                        tooltipMm != null ? mm.deserialize(tooltipMm) : null,
                        width
                ),
                new StaticAction(new RunCommandClickEvent(cmd))
        );
    }

    private boolean dispatchWithHandoff(@NotNull Player player, @NotNull Dialog dialog, @Nullable Runnable fallback) {
        InventoryView openView = player.getOpenInventory();
        boolean hasChestOpen = openView != null && openView.getTopInventory() != null
                && openView.getTopInventory().getSize() >= 9
                && openView.getTopInventory().getHolder() != null;

        Runnable sendTask = () -> {
            if (!player.isOnline()) return;
            try {
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, new WrapperPlayServerShowDialog(dialog));
                if (audioManager != null && plugin != null && plugin.getApi() != null
                        && plugin.getApi().hasCustomResourcePack(player.getUniqueId())) {
                    audioManager.playCustomSound(player, "sfx.dialog_open", 0.45f, 1.0f);
                }
            } catch (Throwable t) {
                if (fallback != null) fallback.run();
            }
        };

        if (hasChestOpen && plugin != null && plugin.isEnabled()) {
            player.closeInventory();
            Bukkit.getScheduler().runTaskLater(plugin, sendTask, 1L); // Clean 1-tick Painted Menu -> Dialog handoff
            return true;
        }
        sendTask.run();
        return true;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (args.length != 1) return true;
        consumeCallback(player.getUniqueId(), args[0]);
        return true;
    }
}
