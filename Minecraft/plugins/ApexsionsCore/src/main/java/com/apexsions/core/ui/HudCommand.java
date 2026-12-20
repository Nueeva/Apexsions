package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * /hud [minimal|reset|toggle] — Opens the V5.5 HUD customization menu or applies instant presets.
 */
public class HudCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsCorePlugin plugin;
    private final HudPreferenceStore store;
    private final ApexsionsHudManager hudManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public HudCommand(
            @NotNull ApexsionsCorePlugin plugin,
            @NotNull HudPreferenceStore store,
            @NotNull ApexsionsHudManager hudManager
    ) {
        this.plugin = plugin;
        this.store = store;
        this.hudManager = hudManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
            return true;
        }

        if (args.length == 0) {
            new HudToggleGUI(plugin, store, hudManager, player).open();
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        HudPreferenceStore.Prefs prefs = store.get(player.getUniqueId());
        switch (sub) {
            case "minimal", "off" -> {
                prefs.setMinimalMode(true);
                store.saveAsync();
                hudManager.refreshPlayer(player, true);
                player.sendMessage(mm.deserialize("<gray>Mode <white><bold>HUD Minimalis</bold></white> aktif. Ketik <aqua>/hud</aqua> untuk menyalakan kembali.</gray>"));
            }
            case "on", "reset" -> {
                store.reset(player.getUniqueId());
                hudManager.refreshPlayer(player, true);
                player.sendMessage(mm.deserialize("<green>Seluruh tampilan <white><bold>HUD Apexsions</bold></white> dikembalikan ke pengaturan default.</green>"));
            }
            case "toggle" -> {
                boolean nextMinimal = !prefs.isMinimalMode();
                prefs.setMinimalMode(nextMinimal);
                store.saveAsync();
                hudManager.refreshPlayer(player, true);
                player.sendMessage(mm.deserialize(nextMinimal
                        ? "<gray>HUD atas <red>disembunyikan</red>.</gray>"
                        : "<gray>HUD atas <green>ditampilkan</green>.</gray>"));
            }
            default -> new HudToggleGUI(plugin, store, hudManager, player).open();
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("toggle", "minimal", "reset").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
