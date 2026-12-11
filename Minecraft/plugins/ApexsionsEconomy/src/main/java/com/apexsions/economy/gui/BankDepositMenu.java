package com.apexsions.economy.gui;

import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.bank.BankDeposit;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.gui.core.Gui;
import com.apexsions.core.gui.core.GuiButton;
import com.apexsions.economy.gui.navigation.BackButton;
import com.apexsions.economy.gui.navigation.CloseButton;
import com.apexsions.economy.gui.util.ItemBuilder;
import com.apexsions.economy.util.NumberFormatUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BankDepositMenu extends Gui {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final ApexsionsEconomy plugin;

    public BankDepositMenu(ApexsionsEconomy plugin, Player player, Gui parent) {
        super(null, player, MM.deserialize("<gradient:#f39c12:#f1c40f><bold>Bank - Deposito Berjangka</bold></gradient>"), 45, parent);
        this.plugin = plugin;
    }

    public BankDepositMenu(ApexsionsEconomy plugin, Player player) {
        this(plugin, player, null);
    }

    @Override
    public void initialize() {
        fillBorder();

        Currency rupiah = plugin.getCurrencyRegistry().get("rupiah");
        double userBal = plugin.getCurrencyService().getBalance(player.getUniqueId(), "rupiah");

        // 1. Top Header Info (Slot 4)
        setButton(4, new GuiButton(new ItemBuilder(Material.GOLD_BLOCK)
                .miniName("<gold><bold>Brankas Deposito Berjangka</bold></gold>")
                .miniLore(List.of(
                        "<gray>Simpan Rupiah Anda dalam deposito berjangka</gray>",
                        "<gray>untuk mendapatkan bunga tetap secara aman.</gray>",
                        "",
                        "<gray>Saldo Rupiah: <green>" + NumberFormatUtil.format(userBal, rupiah) + "</green></gray>",
                        "<gray>Status: <white>Anti-Inflasi</white> <dark_gray>|</dark_gray> <green>Aset Terlindungi</green></gray>"
                ))
                .build()));

        double mult = plugin.getBankDepositService().getRankReturnMultiplier(player);
        String multBonus1 = mult > 1.0 ? ("<gold>Bonus Rank (" + mult + "x): <green>+" + String.format("%.2f", 1.5 * mult) + "%</green></gold>") : "";
        String multBonus2 = mult > 1.0 ? ("<gold>Bonus Rank (" + mult + "x): <green>+" + String.format("%.2f", 5.0 * mult) + "%</green></gold>") : "";
        String multBonus3 = mult > 1.0 ? ("<gold>Bonus Rank (" + mult + "x): <green>+" + String.format("%.2f", 12.5 * mult) + "%</green></gold>") : "";

        // 2. Package 1: 1 Hari (Slot 10) - 1.5% Base Yield
        List<String> lore1 = new ArrayList<>(List.of(
                "<gray>Jangka Waktu: <white>24 Jam</white></gray>",
                "<gray>Imbal Hasil Dasar: <green>+1.5%</green></gray>",
                "<gray>Cocok untuk simpanan jangka pendek harian.</gray>"
        ));
        if (!multBonus1.isEmpty()) lore1.add(multBonus1);
        lore1.add("");
        lore1.add("<yellow>Klik untuk memilih paket 1 Hari</yellow>");

        setButton(10, new GuiButton(new ItemBuilder(Material.COPPER_INGOT)
                .miniName("<yellow><bold>Paket Harian</bold></yellow> <gray>(1 Hari)</gray>")
                .miniLore(lore1)
                .build(), event -> promptDepositAmount(1, 0.015)));

        // 3. Package 2: 3 Hari (Slot 12) - 5.0% Base Yield
        List<String> lore2 = new ArrayList<>(List.of(
                "<gray>Jangka Waktu: <white>3 Hari (72 Jam)</white></gray>",
                "<gray>Imbal Hasil Dasar: <green>+5.0%</green></gray>",
                "<gray>Pilihan seimbang dengan bunga optimal.</gray>"
        ));
        if (!multBonus2.isEmpty()) lore2.add(multBonus2);
        lore2.add("");
        lore2.add("<yellow>Klik untuk memilih paket 3 Hari</yellow>");

        setButton(12, new GuiButton(new ItemBuilder(Material.GOLD_INGOT)
                .miniName("<gold><bold>Paket Fleksibel</bold></gold> <gray>(3 Hari)</gray>")
                .miniLore(lore2)
                .build(), event -> promptDepositAmount(3, 0.05)));

        // 4. Package 3: 7 Hari (Slot 14) - 12.5% Base Yield
        List<String> lore3 = new ArrayList<>(List.of(
                "<gray>Jangka Waktu: <white>7 Hari (168 Jam)</white></gray>",
                "<gray>Imbal Hasil Dasar: <green>+12.5%</green></gray>",
                "<gray>Imbal hasil tertinggi untuk simpanan mingguan.</gray>"
        ));
        if (!multBonus3.isEmpty()) lore3.add(multBonus3);
        lore3.add("");
        lore3.add("<yellow>Klik untuk memilih paket 7 Hari</yellow>");

        setButton(14, new GuiButton(new ItemBuilder(Material.NETHERITE_INGOT)
                .miniName("<aqua><bold>Paket Maksimal</bold></aqua> <gray>(7 Hari)</gray>")
                .miniLore(lore3)
                .build(), event -> promptDepositAmount(7, 0.125)));

        // 5. Active Deposits List in Bottom Center (Slots 28..34)
        plugin.getBankDepositService().getActiveDeposits(player.getUniqueId()).thenAccept(deposits -> {
            int[] depositSlots = {28, 29, 30, 31, 32, 33, 34};
            int idx = 0;

            for (BankDeposit dep : deposits) {
                if (idx >= depositSlots.length) break;

                boolean ready = dep.isMatured();
                Material mat = ready ? Material.EMERALD : Material.CLOCK;
                String status = ready ? "<green><bold>Siap Dicairkan</bold></green>" : "<yellow>Sisa: " + dep.getTimeRemainingFormatted() + "</yellow>";

                ItemStack item = new ItemBuilder(mat)
                        .miniName("<yellow>Deposito #" + dep.getId() + "</yellow> <dark_gray>-</dark_gray> " + status)
                        .miniLore(List.of(
                                "<gray>Pokok: <yellow>" + NumberFormatUtil.format(dep.getAmount(), rupiah) + "</yellow></gray>",
                                "<gray>Hasil Akhir: <green><bold>" + NumberFormatUtil.format(dep.getExpectedReturn(), rupiah) + "</bold></green> <gray>(+" + String.format("%.1f", dep.getInterestRate() * 100) + "%)</gray></gray>",
                                "<gray>Status: " + status + "</gray>",
                                "",
                                ready ? "<green>Klik untuk mencairkan saldo sekarang</green>" : "<red>Belum jatuh tempo.</red>"
                        ))
                        .build();

                setButton(depositSlots[idx++], new GuiButton(item, ev -> {
                    if (ready) {
                        plugin.getBankDepositService().claimDeposit(player, dep).thenAccept(success -> {
                            if (success) {
                                new BankDepositMenu(plugin, player, parent).open();
                            }
                        });
                    }
                }));
            }

            if (deposits.isEmpty()) {
                setButton(31, new GuiButton(new ItemBuilder(Material.BARRIER)
                        .miniName("<gray>Belum Ada Deposito Aktif</gray>")
                        .miniLore(List.of(
                                "<gray>Pilih salah satu paket di atas untuk</gray>",
                                "<gray>mulai menabung di brankas bank.</gray>"
                        ))
                        .build()));
            }
        });

        // 6. Navigation
        setButton(36, new BackButton(this, parent));
        setButton(44, new CloseButton());
    }

    private void promptDepositAmount(int days, double rate) {
        plugin.getChatInputManager().startInput(player, "Masukkan nominal Rupiah yang ingin didepositokan (contoh: 100k, 500000, max):", input -> {
            double amount;
            double balance = plugin.getCurrencyService().getBalance(player.getUniqueId(), "rupiah");

            if (input.equalsIgnoreCase("max") || input.equalsIgnoreCase("all") || input.equalsIgnoreCase("semua")) {
                amount = balance;
            } else {
                amount = parseAmount(input);
            }

            if (amount <= 0) {
                player.sendMessage(MM.deserialize("<red>Nominal tidak valid.</red>"));
                this.open();
                return;
            }

            plugin.getBankDepositService().createDeposit(player, "rupiah", amount, days, rate);
            this.open();
        }, this::open);
    }

    private double parseAmount(String input) {
        if (input == null) return 0;
        String clean = input.trim().toLowerCase().replace(",", "").replace(".", "");
        double mult = 1.0;
        if (clean.endsWith("k")) {
            mult = 1_000;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("m") || clean.endsWith("jt")) {
            mult = 1_000_000;
            clean = clean.substring(0, clean.length() - (clean.endsWith("jt") ? 2 : 1));
        } else if (clean.endsWith("b") || clean.endsWith("mly")) {
            mult = 1_000_000_000;
            clean = clean.substring(0, clean.length() - (clean.endsWith("mly") ? 3 : 1));
        }
        try {
            return Double.parseDouble(clean) * mult;
        } catch (Exception e) {
            return 0;
        }
    }
}
