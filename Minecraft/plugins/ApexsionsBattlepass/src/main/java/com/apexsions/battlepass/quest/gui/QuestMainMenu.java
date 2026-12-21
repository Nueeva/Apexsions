package com.apexsions.battlepass.quest.gui;

import com.apexsions.battlepass.ApexsionsBattlepass;
import com.apexsions.battlepass.gui.core.Gui;
import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.battlepass.gui.navigation.BackButton;
import com.apexsions.battlepass.gui.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

public class QuestMainMenu extends Gui {

    private final boolean viewerHasPack;

    public QuestMainMenu(ApexsionsBattlepass plugin, Player player, Gui parent) {
        super(plugin, player, resolveTitle(player), 36, parent);
        this.viewerHasPack = resolveHasPack(player);
    }

    private static boolean resolveHasPack(Player player) {
        if (player == null) return false;
        try {
            var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static net.kyori.adventure.text.Component resolveTitle(Player player) {
        if (resolveHasPack(player)) {
            try {
                var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
                if (api != null) {
                    return api.buildPaintedMenuTitle("bp_quests", "<#1e293b><bold>Quests BattlePass</bold></#1e293b>", player.getUniqueId());
                }
            } catch (Throwable ignored) {}
        }
        return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().deserialize("&8[ &a&lQUESTS MENU &8]");
    }

    @Override
    public void initialize() {
        if (viewerHasPack) {
            try {
                var api = com.apexsions.core.api.ApexsionsCoreProvider.get();
                if (api != null) {
                    fillBackground(api.createMenuFiller(player.getUniqueId(), Material.BLACK_STAINED_GLASS_PANE));
                } else {
                    fillBackground();
                }
            } catch (Throwable ignored) {
                fillBackground();
            }
        } else {
            fillBackground();
        }

        // 1. Daily Quests Button (Slot 11)
        ItemBuilder dailyIcon = viewerHasPack ? new ItemBuilder(Material.PAPER).customModelData(9910) : new ItemBuilder(Material.CLOCK);
        setButton(11, new GuiButton(dailyIcon
                .name("&a&lDAILY QUESTS")
                .lore(List.of(
                        "&7Misi harian yang diperbarui setiap hari.",
                        "&7Reset dalam: &e" + plugin.getQuestManager().getPeriodService().getDailyResetTimeLeft(),
                        " ",
                        "&eKlik untuk membuka Daily Quests >"
                ))
                .build(), event -> {
            new DailyQuestMenu(plugin, player, this).open();
        }));

        // 2. Weekly Quests Button (Slot 13)
        int currentWeek = plugin.getQuestManager().getPeriodService().getCurrentWeekNumber();
        ItemBuilder weeklyIcon = viewerHasPack ? new ItemBuilder(Material.PAPER).customModelData(9910) : new ItemBuilder(Material.BOOK);
        setButton(13, new GuiButton(weeklyIcon
                .name("&e&lWEEKLY QUESTS")
                .lore(List.of(
                        "&7Misi mingguan berdasarkan periode week season.",
                        "&7Week Aktif: &fWeek " + currentWeek,
                        " ",
                        "&eKlik untuk memilih Periode Week >"
                ))
                .build(), event -> {
            new WeeklyPeriodMenu(plugin, player, this).open();
        }));

        // 3. Monthly Quests Button (Slot 15)
        int currentMonth = plugin.getQuestManager().getPeriodService().getCurrentMonthNumber();
        ItemBuilder monthlyIcon = viewerHasPack ? new ItemBuilder(Material.PAPER).customModelData(9917) : new ItemBuilder(Material.WRITABLE_BOOK);
        setButton(15, new GuiButton(monthlyIcon
                .name("&d&lMONTHLY QUESTS")
                .lore(List.of(
                        "&7Misi bulanan dengan hadiah besar.",
                        "&7Month Aktif: &fMonth " + currentMonth,
                        " ",
                        "&eKlik untuk memilih Periode Month >"
                ))
                .build(), event -> {
            new MonthlyPeriodMenu(plugin, player, this).open();
        }));

        // Back Button (Slot 31)
        setButton(31, new BackButton(this));
    }
}
