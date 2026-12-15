package com.apexsions.economy.gui;

import com.apexsions.economy.gui.core.Gui;
import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.economy.gui.navigation.BackButton;
import com.apexsions.economy.gui.navigation.CloseButton;
import com.apexsions.economy.gui.util.ItemBuilder;
import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.leaderboard.EconomyLeaderboardEntry;
import com.apexsions.economy.util.NumberFormatUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class EconomyLeaderboardMenu extends Gui {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final int ENTRIES_PER_PAGE = 10;
    // 10-slot symmetrical pyramid: Row 1 (1 slot: 13), Row 2 (2 slots: 21, 23), Row 3 (3 slots: 29, 31, 33), Row 4 (4 slots: 37, 39, 41, 43)
    private static final int[] PYRAMID_SLOTS = { 13, 21, 23, 29, 31, 33, 37, 39, 41, 43 };

    private final ApexsionsEconomy plugin;
    private final String currencyId;
    private final int page;

    public EconomyLeaderboardMenu(ApexsionsEconomy plugin, Player player, String currencyId, Gui parent, int page) {
        super(
                null,
                player,
                MM.deserialize("<gradient:#f39c12:#f1c40f><bold>Top " + (Math.max(1, Math.min(10, page)) * 10) + " Kekayaan: " + currencyLabel(currencyId) + "</bold></gradient>"),
                54,
                parent
        );
        this.plugin = plugin;
        this.currencyId = currencyId.toLowerCase();
        this.page = Math.max(1, Math.min(10, page));
    }

    public EconomyLeaderboardMenu(ApexsionsEconomy plugin, Player player, String currencyId, Gui parent) {
        this(plugin, player, currencyId, parent, 1);
    }

    private static String currencyLabel(String currencyId) {
        if ("diamond".equalsIgnoreCase(currencyId)) return "Diamond ◆";
        if ("rupiah".equalsIgnoreCase(currencyId)) return "Rupiah (Rp.)";
        return currencyId != null ? currencyId.toUpperCase() : "Rupiah (Rp.)";
    }

    @Override
    public void initialize() {
        fillBorder();

        Currency curr = plugin.getCurrencyRegistry().get(currencyId);
        List<EconomyLeaderboardEntry> list = plugin.getLeaderboardService().getLeaderboard(currencyId);

        int total = Math.min(100, list.size());
        int maxPages = Math.min(10, Math.max(1, (int) Math.ceil((double) total / ENTRIES_PER_PAGE)));
        int validPage = Math.max(1, Math.min(maxPages, page));

        int myRank = plugin.getLeaderboardService().getPlayerRank(player.getUniqueId(), currencyId);
        double myBal = plugin.getCurrencyService().getBalance(player.getUniqueId(), currencyId);
        boolean isExempt = plugin.getLeaderboardService().isLeaderboardExempt(player.getUniqueId());
        String rankStr = (myRank > 0 && myRank <= 100) ? ("#" + myRank) : "Belum Masuk Top 100";
        String displayCurr = currencyLabel(currencyId);

        // 1. Leaderboard Info Banner (Slot 0)
        List<String> infoLore = new ArrayList<>();
        infoLore.add("<gray>Daftar pemain terkaya di Apexsions</gray>");
        infoLore.add("<gray>berdasarkan saldo " + displayCurr + ".</gray>");
        infoLore.add("");
        if (!isExempt) {
            infoLore.add("<gray>Peringkat Anda: <yellow>" + rankStr + "</yellow></gray>");
        }
        infoLore.add("<gray>Total Terdata: <aqua>" + total + " pemain</aqua></gray>");
        setButton(0, new GuiButton(new ItemBuilder(Material.NETHER_STAR)
                .miniName("<gold><bold>Peringkat Kekayaan: " + displayCurr + "</bold></gold>")
                .miniLore(infoLore)
                .build()));

        // Currency Tabs (Slots 1, 2)
        setButton(1, new GuiButton(new ItemBuilder(Material.EMERALD)
                .miniName(currencyId.equals("rupiah") ? "<green><bold>Top Rupiah (Rp.) [Aktif]</bold></green>" : "<green><bold>Top Rupiah (Rp.)</bold></green>")
                .miniLore(List.of("<gray>Peringkat kekayaan Rupiah (Top 100).</gray>", "", "<yellow>Tap / Klik untuk beralih</yellow>"))
                .build(), event -> {
            new EconomyLeaderboardMenu(plugin, player, "rupiah", parent, 1).open();
        }));

        setButton(2, new GuiButton(new ItemBuilder(Material.DIAMOND)
                .miniName(currencyId.equals("diamond") ? "<aqua><bold>Top Diamond ◆ [Aktif]</bold></aqua>" : "<aqua><bold>Top Diamond ◆</bold></aqua>")
                .miniLore(List.of("<gray>Peringkat kekayaan Diamond ◆ (Top 100).</gray>", "", "<yellow>Tap / Klik untuk beralih</yellow>"))
                .build(), event -> {
            new EconomyLeaderboardMenu(plugin, player, "diamond", parent, 1).open();
        }));

        // 2. Profil Kamu Card (Slot 4 - Player Head)
        List<Component> profileLore = new ArrayList<>();
        try {
            if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                String selfBadge = com.apexsions.core.api.ApexsionsCoreProvider.get()
                        .formatRankBadgeForViewer(player.getUniqueId(), player.getUniqueId());
                profileLore.add(MM.deserialize("<gray>Rank:</gray> " + selfBadge));
            }
        } catch (Throwable ignored) {}
        profileLore.add(MM.deserialize("<gray>Nama: <white><name></white></gray>", Placeholder.unparsed("name", player.getName())));
        profileLore.add(MM.deserialize("<gray>Saldo: <yellow><bal></yellow></gray>", Placeholder.unparsed("bal", NumberFormatUtil.formatFull(myBal, curr))));
        if (!isExempt) {
            profileLore.add(MM.deserialize("<gray>Peringkat Anda: <yellow><rank></yellow></gray>", Placeholder.unparsed("rank", rankStr)));
        }
        profileLore.add(MM.deserialize("<gray>Mata Uang: <white><curr></white></gray>", Placeholder.unparsed("curr", displayCurr)));

        setButton(4, new GuiButton(new ItemBuilder(Material.PLAYER_HEAD)
                .skullOwner(player)
                .miniName("<gold><bold>Profil Kamu</bold></gold>")
                .loreComponents(profileLore)
                .build()));

        // 3. Render Pyramid Entries
        int startIdx = (validPage - 1) * ENTRIES_PER_PAGE;

        for (int i = 0; i < PYRAMID_SLOTS.length; i++) {
            int entryIdx = startIdx + i;
            if (entryIdx >= total) break;

            EconomyLeaderboardEntry entry = list.get(entryIdx);
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getUuid());
            String name = op.getName() != null ? op.getName() : "Pemain_" + entry.getRank();
            String statusTag = op.isOnline() ? "<green>Online</green>" : "<gray>Offline</gray>";

            String rankTag = switch (entry.getRank()) {
                case 1 -> "<yellow><bold>#1</bold></yellow> ";
                case 2 -> "<white><bold>#2</bold></white> ";
                case 3 -> "<gold><bold>#3</bold></gold> ";
                default -> "<gray>#" + entry.getRank() + "</gray> ";
            };

            Component headTitle = MM.deserialize(
                    rankTag + "<white><name></white> <dark_gray>[</dark_gray>" + statusTag + "<dark_gray>]</dark_gray>",
                    Placeholder.unparsed("name", name)
            );
            List<Component> headLore = new ArrayList<>();
            try {
                if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                    String topBadge = com.apexsions.core.api.ApexsionsCoreProvider.get()
                            .formatRankBadgeForViewer(entry.getUuid(), player.getUniqueId());
                    headLore.add(MM.deserialize("<gray>Rank:</gray> " + topBadge));
                }
            } catch (Throwable ignored) {}
            headLore.add(MM.deserialize("<gray>Saldo: <yellow><bold><bal></bold></yellow></gray>", Placeholder.unparsed("bal", NumberFormatUtil.formatFull(entry.getBalance(), curr))));
            headLore.add(MM.deserialize("<gray>Status: </gray>" + statusTag));

            ItemStack head = new ItemBuilder(Material.PLAYER_HEAD)
                    .skullOwner(op)
                    .name(headTitle)
                    .loreComponents(headLore)
                    .build();

            setButton(PYRAMID_SLOTS[i], new GuiButton(head, null));
        }

        // 4. Navigation Controls
        setButton(45, new BackButton(this, parent != null ? parent : new BaltopSelectMenu(plugin, player)));

        if (validPage > 1) {
            setButton(47, new GuiButton(new ItemBuilder(Material.ARROW).miniName("<yellow>Top " + ((validPage - 1) * 10) + " (Sebelumnya)</yellow>").build(), event -> {
                new EconomyLeaderboardMenu(plugin, player, currencyId, parent, validPage - 1).open();
            }));
        }

        setButton(49, new GuiButton(new ItemBuilder(Material.MAP).miniName("<gray>Halaman <yellow>" + validPage + "</yellow> <dark_gray>/</dark_gray> <white>" + maxPages + "</white></gray>").build()));

        if (validPage < maxPages) {
            setButton(51, new GuiButton(new ItemBuilder(Material.ARROW).miniName("<yellow>Top " + ((validPage + 1) * 10) + " (Berikutnya)</yellow>").build(), event -> {
                new EconomyLeaderboardMenu(plugin, player, currencyId, parent, validPage + 1).open();
            }));
        }

        setButton(53, new CloseButton());
    }
}
