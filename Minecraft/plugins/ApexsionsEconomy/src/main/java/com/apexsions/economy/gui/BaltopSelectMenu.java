package com.apexsions.economy.gui;

import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.gui.core.Gui;
import com.apexsions.economy.gui.navigation.BackButton;
import com.apexsions.economy.gui.navigation.CloseButton;
import com.apexsions.economy.gui.util.ItemBuilder;
import com.apexsions.economy.util.NumberFormatUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Currency selector menu for /baltop so Java & Bedrock players choose between
 * Rupiah (Rp.) and Diamond (💎) leaderboards with a single tap.
 */
public class BaltopSelectMenu extends Gui {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    public BaltopSelectMenu(ApexsionsEconomy plugin, Player player) {
        this(plugin, player, null);
    }

    public BaltopSelectMenu(ApexsionsEconomy plugin, Player player, Gui parent) {
        super(
                plugin,
                player,
                MM.deserialize("<gradient:#f39c12:#f1c40f><bold>Pilih Top Kekayaan (/baltop)</bold></gradient>"),
                27,
                parent
        );
    }

    @Override
    public void initialize() {
        fillBorder();

        Currency rupiah = plugin.getCurrencyRegistry().get("rupiah");
        Currency diamond = plugin.getCurrencyRegistry().get("diamond");
        double rupiahBal = plugin.getCurrencyService().getBalance(player.getUniqueId(), "rupiah");
        double diamondBal = plugin.getCurrencyService().getBalance(player.getUniqueId(), "diamond");

        int rupiahRank = plugin.getLeaderboardService().getPlayerRank(player.getUniqueId(), "rupiah");
        int diamondRank = plugin.getLeaderboardService().getPlayerRank(player.getUniqueId(), "diamond");
        boolean isExempt = plugin.getLeaderboardService().isLeaderboardExempt(player.getUniqueId());

        String rupiahRankStr = formatRank(rupiahRank, isExempt);
        String diamondRankStr = formatRank(diamondRank, isExempt);
        String rupiahFormatted = NumberFormatUtil.formatFull(rupiahBal, rupiah);
        String diamondFormatted = NumberFormatUtil.formatFull(diamondBal, diamond);

        // Slot 11: Top Rupiah (Rp.)
        List<Component> rupiahLore = new ArrayList<>();
        rupiahLore.add(MM.deserialize("<gray>Lihat daftar 100 pemain terkaya</gray>"));
        rupiahLore.add(MM.deserialize("<gray>berdasarkan saldo <green>Rupiah (Rp.)</green>.</gray>"));
        rupiahLore.add(Component.empty());
        rupiahLore.add(MM.deserialize("<gray>Saldomu:</gray> <green><bold><bal></bold></green>", Placeholder.unparsed("bal", rupiahFormatted)));
        if (!isExempt) {
            rupiahLore.add(MM.deserialize("<gray>Peringkat:</gray> <yellow><rank></yellow>", Placeholder.unparsed("rank", rupiahRankStr)));
        }
        rupiahLore.add(Component.empty());
        rupiahLore.add(MM.deserialize("<yellow>Tap / Klik untuk buka Top Rupiah</yellow>"));

        setButton(11, new GuiButton(new ItemBuilder(Material.EMERALD)
                .miniName("<green><bold>Top Kekayaan: Rupiah (Rp.)</bold></green>")
                .loreComponents(rupiahLore)
                .build(), event -> new EconomyLeaderboardMenu(plugin, player, "rupiah", this, 1).open()));

        // Slot 13: Player Wallet Summary
        List<Component> profileLore = new ArrayList<>();
        profileLore.add(MM.deserialize("<gray>Pemain:</gray> <white><name></white>", Placeholder.unparsed("name", player.getName())));
        profileLore.add(Component.empty());
        profileLore.add(MM.deserialize("<gray>Rupiah:</gray> <green><bold><bal></bold></green>", Placeholder.unparsed("bal", rupiahFormatted)));
        profileLore.add(MM.deserialize("<gray>Diamond:</gray> <aqua><bold><bal></bold></aqua>", Placeholder.unparsed("bal", diamondFormatted)));
        profileLore.add(Component.empty());
        profileLore.add(MM.deserialize("<dark_gray>Pilih mata uang di kiri atau kanan.</dark_gray>"));

        setButton(13, new GuiButton(new ItemBuilder(Material.PLAYER_HEAD)
                .skullOwner(player)
                .miniName("<gold><bold>Ringkasan Dompetmu</bold></gold>")
                .loreComponents(profileLore)
                .build()));

        // Slot 15: Top Diamond (💎)
        List<Component> diamondLore = new ArrayList<>();
        diamondLore.add(MM.deserialize("<gray>Lihat daftar 100 pemain terkaya</gray>"));
        diamondLore.add(MM.deserialize("<gray>berdasarkan saldo <aqua>Diamond 💎</aqua>.</gray>"));
        diamondLore.add(Component.empty());
        diamondLore.add(MM.deserialize("<gray>Saldomu:</gray> <aqua><bold><bal></bold></aqua>", Placeholder.unparsed("bal", diamondFormatted)));
        if (!isExempt) {
            diamondLore.add(MM.deserialize("<gray>Peringkat:</gray> <yellow><rank></yellow>", Placeholder.unparsed("rank", diamondRankStr)));
        }
        diamondLore.add(Component.empty());
        diamondLore.add(MM.deserialize("<yellow>Tap / Klik untuk buka Top Diamond 💎</yellow>"));

        setButton(15, new GuiButton(new ItemBuilder(Material.DIAMOND)
                .miniName("<aqua><bold>Top Kekayaan: Diamond 💎</bold></aqua>")
                .loreComponents(diamondLore)
                .build(), event -> new EconomyLeaderboardMenu(plugin, player, "diamond", this, 1).open()));

        if (parent != null) {
            setButton(21, new BackButton(this, parent));
        }
        setButton(22, new CloseButton());
    }

    private String formatRank(int rank, boolean isExempt) {
        if (isExempt) return "-";
        return (rank > 0 && rank <= 100) ? ("#" + rank) : "Belum Masuk Top 100";
    }
}
