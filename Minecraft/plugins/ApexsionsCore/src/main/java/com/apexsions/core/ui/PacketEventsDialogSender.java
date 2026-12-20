package com.apexsions.core.ui;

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
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Isolated PacketEvents 2.15.0 Dialog packet builder/sender.
 * Kept separate from NativeDialogManager so headless JUnit / Paper 1.21.4 classpaths
 * without Adventure 4.23+ (`DialogLike`) never fail when loading NativeDialogManager.
 */
final class PacketEventsDialogSender {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    record WireButton(
            @NotNull String labelMm,
            @Nullable String tooltipMm,
            @Nullable String command,
            @Nullable String openUrl
    ) {}

    private PacketEventsDialogSender() {}

    static boolean isClientSupported(@NotNull Player player) {
        ClientVersion ver = PacketEvents.getAPI().getPlayerManager().getClientVersion(player);
        return ver != null && ver.isNewerThanOrEquals(ClientVersion.V_1_21_6);
    }

    static void sendConfirmation(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull String yesLabelMm,
            @NotNull String yesCmd,
            @NotNull String noLabelMm,
            @Nullable String noCmd
    ) {
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        ActionButton yesBtn = makeCmdButton(yesLabelMm, null, 150, yesCmd);
        ActionButton noBtn = noCmd != null
                ? makeCmdButton(noLabelMm, null, 150, noCmd)
                : new ActionButton(new CommonButtonData(MM.deserialize(noLabelMm), null, 150), null);
        send(player, new ConfirmationDialog(common, yesBtn, noBtn));
    }

    static void sendNotice(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull String okLabelMm
    ) {
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        ActionButton okBtn = new ActionButton(new CommonButtonData(MM.deserialize(okLabelMm), null, 140), null);
        send(player, new NoticeDialog(common, okBtn));
    }

    static void sendMultiAction(
            @NotNull Player player,
            @NotNull String titleMm,
            @NotNull List<String> bodyLines,
            @Nullable ItemStack icon,
            @NotNull List<WireButton> buttons,
            int columns,
            @NotNull String exitLabelMm,
            @Nullable String exitCmd
    ) {
        List<ActionButton> actions = new ArrayList<>(buttons.size());
        for (WireButton spec : buttons) {
            if (spec.openUrl() != null && !spec.openUrl().isBlank()) {
                actions.add(new ActionButton(
                        new CommonButtonData(
                                MM.deserialize(spec.labelMm()),
                                spec.tooltipMm() != null ? MM.deserialize(spec.tooltipMm()) : null,
                                156
                        ),
                        new StaticAction(new OpenUrlClickEvent(spec.openUrl()))
                ));
            } else if (spec.command() != null) {
                actions.add(makeCmdButton(spec.labelMm(), spec.tooltipMm(), 156, spec.command()));
            }
        }
        ActionButton exitBtn = exitCmd != null
                ? makeCmdButton(exitLabelMm, null, 140, exitCmd)
                : new ActionButton(new CommonButtonData(MM.deserialize(exitLabelMm), null, 140), null);
        CommonDialogData common = buildCommon(titleMm, bodyLines, icon);
        send(player, new MultiActionDialog(common, actions, exitBtn, Math.max(1, columns)));
    }

    static void sendServerLinks(@NotNull Player player, @NotNull String titleMm) {
        CommonDialogData common = buildCommon(
                titleMm,
                List.of("<gray>Pilih tautan resmi Apexsions di bawah untuk membuka di browser.</gray>"),
                new ItemStack(org.bukkit.Material.COMPASS)
        );
        ActionButton exitBtn = new ActionButton(new CommonButtonData(MM.deserialize("<red>Tutup</red>"), null, 140), null);
        send(player, new ServerLinksDialog(common, exitBtn, 2, 160));
    }

    private static void send(@NotNull Player player, @NotNull Dialog dialog) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, new WrapperPlayServerShowDialog(dialog));
    }

    private static CommonDialogData buildCommon(String titleMm, List<String> bodyLines, @Nullable ItemStack icon) {
        List<DialogBody> bodies = new ArrayList<>();
        if (icon != null && !TooltipStyleManager.isAirMaterial(icon.getType())) {
            try {
                ItemStack copy = icon.clone();
                copy.setAmount(1);
                String firstLine = bodyLines.isEmpty() ? "" : bodyLines.get(0);
                bodies.add(new ItemDialogBody(
                        SpigotConversionUtil.fromBukkitItemStack(copy),
                        new PlainMessage(MM.deserialize(firstLine), 240),
                        true, true, 16, 16
                ));
                for (int i = 1; i < bodyLines.size(); i++) {
                    bodies.add(new PlainMessageDialogBody(new PlainMessage(MM.deserialize(bodyLines.get(i)), 260)));
                }
            } catch (Throwable ignored) {
                for (String ln : bodyLines) {
                    bodies.add(new PlainMessageDialogBody(new PlainMessage(MM.deserialize(ln), 260)));
                }
            }
        } else {
            for (String ln : bodyLines) {
                bodies.add(new PlainMessageDialogBody(new PlainMessage(MM.deserialize(ln), 260)));
            }
        }
        return new CommonDialogData(MM.deserialize(titleMm), null, true, false, DialogAction.CLOSE, bodies, List.of());
    }

    private static ActionButton makeCmdButton(String labelMm, @Nullable String tooltipMm, int width, String cmd) {
        return new ActionButton(
                new CommonButtonData(
                        MM.deserialize(labelMm),
                        tooltipMm != null ? MM.deserialize(tooltipMm) : null,
                        width
                ),
                new StaticAction(new RunCommandClickEvent(cmd))
        );
    }
}
