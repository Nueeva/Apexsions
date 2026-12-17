package com.apexsions.core.onboarding;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.phase.PhaseGateManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Handles {@code /menu} (aliases: {@code /hub}, {@code /panduan}, {@code /guide}) for Java &amp; Bedrock players.
 */
public class MenuCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final OnboardingManager onboardingManager;
    private final OnboardingHubGUI hubGUI;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MenuCommand(@NotNull ApexsionsCorePlugin plugin,
                       @NotNull OnboardingManager onboardingManager,
                       @NotNull OnboardingHubGUI hubGUI) {
        this.plugin = plugin;
        this.onboardingManager = onboardingManager;
        this.hubGUI = hubGUI;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Perintah /menu hanya dapat dijalankan oleh pemain.</red>"));
            return true;
        }

        if (args.length >= 1) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("compass") || sub.equals("kompas")) {
                if (onboardingManager.giveGuideCompassIfMissing(player)) {
                    player.sendMessage(mm.deserialize("<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <green>Kompas Panduan Apexsions ditambahkan ke tasmu! Klik kanan untuk membuka menu.</green>"));
                } else if (onboardingManager.hasGuideCompass(player)) {
                    player.sendMessage(mm.deserialize("<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <yellow>Kamu sudah memiliki Kompas Panduan di tasmu.</yellow>"));
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <red>Tasmu penuh! Kosongkan 1 slot terlebih dahulu.</red>"));
                }
                return true;
            }
            if (sub.equals("status") || sub.equals("phase") || sub.equals("fase")) {
                PhaseGateManager phaseMgr = plugin.getPhaseGateManager();
                String phaseTitle = phaseMgr != null ? phaseMgr.getPhaseDisplayName() : "Fase 1 · Overworld";
                String nether = (phaseMgr != null && phaseMgr.isNetherLocked()) ? "<red>Tersegel</red>" : "<green>Terbuka</green>";
                String end = (phaseMgr != null && phaseMgr.isEndLocked()) ? "<red>Tersegel</red>" : "<green>Terbuka</green>";
                int done = onboardingManager.getCompletedCount(player.getUniqueId());
                int total = OnboardingManager.ALL_STEPS.size();
                player.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <white>" + phaseTitle + "</white>"));
                player.sendMessage(mm.deserialize("<gray>Gerbang Nether: " + nether + " <dark_gray>|</dark_gray> The End: " + end + " <dark_gray>|</dark_gray> Panduan: <yellow>" + done + "/" + total + "</yellow></gray>"));
                return true;
            }
        }

        hubGUI.open(player);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return Arrays.asList("compass", "status").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        return Collections.emptyList();
    }
}
