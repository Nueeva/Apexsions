package com.apexsions.economy.command;

import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.gui.BaltopSelectMenu;
import com.apexsions.economy.gui.EconomyLeaderboardMenu;
import com.apexsions.economy.leaderboard.EconomyLeaderboardEntry;
import com.apexsions.economy.util.NumberFormatUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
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
 * Handler for /baltop (and /balancetop, /topekonomi).
 * Opens a Bedrock-friendly currency selector (Rupiah vs Diamond 💎) when invoked with no args,
 * or opens/prints the requested currency leaderboard formatted with Rp. and 💎.
 */
public class BaltopCommand implements CommandExecutor, TabCompleter {

    private static final int CONSOLE_PER_PAGE = 10;
    private final ApexsionsEconomy plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public BaltopCommand(ApexsionsEconomy plugin) {
        this.plugin = plugin;
    }

    public static @Nullable String resolveCurrencyId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "rupiah", "rp", "rp." -> "rupiah";
            case "diamond", "dm", "diamonds", "💎" -> "diamond";
            default -> null;
        };
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            if (args.length == 0) {
                sender.sendMessage(mm.deserialize("<yellow>Penggunaan konsol: <white>/baltop <rupiah|diamond> [halaman]</white></yellow>"));
                return true;
            }
            String currencyId = resolveCurrencyId(args[0]);
            if (currencyId == null) {
                sender.sendMessage(mm.deserialize("<red>Mata uang tidak dikenal. Pilih <green>rupiah</green> atau <aqua>diamond</aqua>.</red>"));
                return true;
            }
            int page = parsePage(args.length >= 2 ? args[1] : null, 1);
            sendConsoleLeaderboard(sender, currencyId, page);
            return true;
        }

        if (args.length == 0) {
            new BaltopSelectMenu(plugin, player).open();
            return true;
        }

        String currencyId = resolveCurrencyId(args[0]);
        if (currencyId == null) {
            // If player passed a page number directly (e.g. /baltop 1), still let them pick currency first
            if (isPositiveInt(args[0])) {
                new BaltopSelectMenu(plugin, player).open();
                return true;
            }
            player.sendMessage(mm.deserialize("<red>Penggunaan: <yellow>/baltop</yellow> atau <yellow>/baltop <rupiah|diamond> [halaman]</yellow></red>"));
            return true;
        }

        int page = parsePage(args.length >= 2 ? args[1] : null, 1);
        new EconomyLeaderboardMenu(plugin, player, currencyId, new BaltopSelectMenu(plugin, player), page).open();
        return true;
    }

    private void sendConsoleLeaderboard(CommandSender sender, String currencyId, int requestedPage) {
        Currency curr = plugin.getCurrencyRegistry().get(currencyId);
        List<EconomyLeaderboardEntry> list = plugin.getLeaderboardService().getLeaderboard(currencyId);
        int total = Math.min(100, list.size());
        int maxPages = Math.max(1, (int) Math.ceil((double) total / CONSOLE_PER_PAGE));
        int page = Math.max(1, Math.min(maxPages, requestedPage));

        String title = "diamond".equals(currencyId) ? "Diamond 💎" : "Rupiah (Rp.)";
        sender.sendMessage(mm.deserialize("<gold><bold>=== Top Kekayaan: " + title + " (Hal. " + page + "/" + maxPages + ") ===</bold></gold>"));

        int start = (page - 1) * CONSOLE_PER_PAGE;
        int end = Math.min(total, start + CONSOLE_PER_PAGE);
        if (start >= end) {
            sender.sendMessage(mm.deserialize("<gray>Belum ada data peringkat.</gray>"));
            return;
        }
        for (int i = start; i < end; i++) {
            EconomyLeaderboardEntry entry = list.get(i);
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getUuid());
            String name = op.getName() != null ? op.getName() : "Pemain_" + entry.getRank();
            String bal = NumberFormatUtil.formatFull(entry.getBalance(), curr);
            sender.sendMessage(mm.deserialize(
                    "<yellow>#" + entry.getRank() + "</yellow> <white><name></white> <dark_gray>-</dark_gray> <green><bal></green>",
                    Placeholder.unparsed("name", name),
                    Placeholder.unparsed("bal", bal)
            ));
        }
    }

    private static int parsePage(@Nullable String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean isPositiveInt(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return false;
        try {
            return Integer.parseInt(raw.trim()) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("rupiah", "diamond").stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2) {
            String prefix = args[1].trim();
            return List.of("1", "2", "3").stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
