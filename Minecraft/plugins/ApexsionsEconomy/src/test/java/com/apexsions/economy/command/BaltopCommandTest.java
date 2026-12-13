package com.apexsions.economy.command;

import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.currency.DiamondCurrency;
import com.apexsions.economy.currency.RupiahCurrency;
import com.apexsions.economy.util.NumberFormatUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class BaltopCommandTest {

    @Test
    void resolvesCurrencyAliasesAndFormatsRpAndDiamond() {
        assertEquals("rupiah", BaltopCommand.resolveCurrencyId("rupiah"));
        assertEquals("rupiah", BaltopCommand.resolveCurrencyId("rp"));
        assertEquals("rupiah", BaltopCommand.resolveCurrencyId("Rp."));
        assertEquals("diamond", BaltopCommand.resolveCurrencyId("diamond"));
        assertEquals("diamond", BaltopCommand.resolveCurrencyId("dm"));
        assertNull(BaltopCommand.resolveCurrencyId("usd"));

        String rpFull = NumberFormatUtil.formatFull(1_500_000, new RupiahCurrency());
        assertEquals("Rp. 1.500.000", rpFull);

        String dmFull = NumberFormatUtil.formatFull(250, new DiamondCurrency());
        assertEquals("250 💎", dmFull);
    }

    @Test
    void tabCompletesCurrenciesAndPages() {
        ApexsionsEconomy plugin = mock(ApexsionsEconomy.class);
        BaltopCommand cmd = new BaltopCommand(plugin);
        CommandSender sender = mock(CommandSender.class);
        Command bukkitCmd = mock(Command.class);

        assertEquals(List.of("rupiah", "diamond"), cmd.onTabComplete(sender, bukkitCmd, "baltop", new String[]{""}));
        assertEquals(List.of("diamond"), cmd.onTabComplete(sender, bukkitCmd, "baltop", new String[]{"d"}));
        assertEquals(List.of("1", "2", "3"), cmd.onTabComplete(sender, bukkitCmd, "baltop", new String[]{"rupiah", ""}));
    }
}
