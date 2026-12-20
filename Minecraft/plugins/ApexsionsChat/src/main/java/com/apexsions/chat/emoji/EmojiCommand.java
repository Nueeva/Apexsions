package com.apexsions.chat.emoji;

import com.apexsions.chat.ApexsionsChatPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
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
 * /emoji [list] — Opens the painted 16-emoji palette GUI or prints clickable emoji shortcuts in chat.
 */
public class EmojiCommand implements CommandExecutor, TabCompleter {

    private final ApexsionsChatPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public EmojiCommand(@NotNull ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize("<red>Perintah ini hanya bisa dijalankan oleh pemain.</red>"));
            return true;
        }

        if (args.length > 0 && "list".equalsIgnoreCase(args[0])) {
            boolean hasPack = plugin.getApexsionsCoreHook() != null
                    && plugin.getApexsionsCoreHook().hasCustomResourcePack(player.getUniqueId());
            Component line = mm.deserialize("<#c084fc><bold>16 Emoji Apexsions:</bold></#c084fc> ");
            for (ChatEmojiRegistry.EmojiEntry entry : ChatEmojiRegistry.getAll()) {
                line = line.append(
                        ChatEmojiRegistry.renderSingleEmoji(entry, hasPack)
                                .clickEvent(ClickEvent.suggestCommand(entry.code() + " "))
                ).append(Component.space());
            }
            player.sendMessage(line);
            return true;
        }

        new EmojiPickerGUI(plugin, player).open();
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("list").stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
