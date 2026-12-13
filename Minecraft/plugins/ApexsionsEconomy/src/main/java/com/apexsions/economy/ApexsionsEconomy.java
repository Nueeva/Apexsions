package com.apexsions.economy;

import com.apexsions.core.gui.core.GuiClickListener;
import com.apexsions.economy.command.AdminEconomyCommand;
import com.apexsions.economy.command.AuctionCommand;
import com.apexsions.economy.command.BaltopCommand;
import com.apexsions.economy.command.EconomyCommand;
import com.apexsions.economy.command.PayCommand;
import com.apexsions.economy.currency.CurrencyRegistry;
import com.apexsions.economy.database.EconomyRepository;
import com.apexsions.economy.service.AuctionService;
import com.apexsions.economy.service.BankDepositService;
import com.apexsions.economy.service.CurrencyService;
import com.apexsions.economy.service.EconomyLeaderboardService;
import com.apexsions.economy.service.PayService;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class ApexsionsEconomy extends JavaPlugin {

    private static ApexsionsEconomy instance;

    private CurrencyRegistry currencyRegistry;
    private EconomyRepository repository;
    private CurrencyService currencyService;
    private PayService payService;
    private EconomyLeaderboardService leaderboardService;
    private AuctionService auctionService;
    private BankDepositService bankDepositService;
    private com.apexsions.economy.integration.ApexsionsCoreHook coreHook;
    private com.apexsions.economy.trade.TradeManager tradeManager;
    private com.apexsions.economy.util.ChatInputManager chatInputManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        // 1. Initialize Currency Registry
        this.currencyRegistry = new CurrencyRegistry();

        // 2. Initialize Database
        String dbFile = getConfig().getString("database.file", "economy.db");
        this.repository = new EconomyRepository(this, dbFile);
        this.repository.init();

        // 3. Initialize Services
        this.coreHook = new com.apexsions.economy.integration.ApexsionsCoreHook(this);
        this.chatInputManager = new com.apexsions.economy.util.ChatInputManager(this);
        this.currencyService = new CurrencyService(this);
        this.payService = new PayService(this);
        this.leaderboardService = new EconomyLeaderboardService(this);
        this.auctionService = new AuctionService(this);
        this.bankDepositService = new BankDepositService(this);
        this.tradeManager = new com.apexsions.economy.trade.TradeManager(this);

        // 4. Register Event Listeners
        getServer().getPluginManager().registerEvents(new GuiClickListener(), this);
        getServer().getPluginManager().registerEvents(new com.apexsions.economy.listener.EconomyPlayerListener(this), this);

        // 5. Register Public API & Vault Economy Service
        com.apexsions.economy.api.ApexsionsEconomyProvider.register(new com.apexsions.economy.api.ApexsionsEconomyAPIImpl(this));
        if (getServer().getPluginManager().isPluginEnabled("Vault")) {
            try {
                getServer().getServicesManager().register(
                        net.milkbowl.vault.economy.Economy.class,
                        new com.apexsions.economy.integration.ApexsionsVaultEconomy(this),
                        this,
                        org.bukkit.plugin.ServicePriority.Highest
                );
                getLogger().info("Successfully registered ApexsionsEconomy as Vault Economy Service Provider.");
            } catch (Exception e) {
                getLogger().warning("Failed to register Vault Economy provider: " + e.getMessage());
            }
        }

        // 6. Register PlaceholderAPI Expansion
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new com.apexsions.economy.integration.EconomyPlaceholderExpansion(this).register();
            getLogger().info("Successfully registered ApexsionsEconomy PlaceholderAPI expansion.");
        }

        // 7. Register Commands
        registerCommands();

        getLogger().info("=======================================");
        getLogger().info(" Apexsions Economy v" + getDescription().getVersion() + " initialized!");
        getLogger().info(" Registered Currencies: " + currencyRegistry.getAll().size());
        getLogger().info(" Active Auctions Loaded: " + auctionService.getActiveAuctions().size());
        getLogger().info(" Trading System: ENABLED");
        getLogger().info("=======================================");
    }

    @Override
    public void onDisable() {
        com.apexsions.economy.api.ApexsionsEconomyProvider.unregister();
        getServer().getServicesManager().unregisterAll(this);
        if (tradeManager != null) {
            tradeManager.cancelAllTradesOnDisable();
        }
        if (repository != null) {
            repository.close();
        }
        getLogger().info("Apexsions Economy safely disabled.");
        instance = null;
    }

    public void reload() {
        reloadConfig();
        this.currencyRegistry = new CurrencyRegistry();
        getLogger().info("ApexsionsEconomy configuration and currencies reloaded.");
    }

    private void registerCommands() {
        EconomyCommand ecoCmd = new EconomyCommand(this);
        PluginCommand ecoPlugin = getCommand("economy");
        if (ecoPlugin != null) {
            ecoPlugin.setExecutor(ecoCmd);
            ecoPlugin.setTabCompleter(ecoCmd);
        } else {
            registerDynamicCommand("economy", ecoCmd, java.util.List.of("eco", "uang", "bal"));
        }

        BaltopCommand baltopCmd = new BaltopCommand(this);
        PluginCommand baltopPlugin = getCommand("baltop");
        if (baltopPlugin != null) {
            baltopPlugin.setExecutor(baltopCmd);
            baltopPlugin.setTabCompleter(baltopCmd);
        } else {
            registerDynamicCommand("baltop", baltopCmd, java.util.List.of("balancetop", "topekonomi"));
        }

        PayCommand payCmd = new PayCommand(this);
        PluginCommand payPlugin = getCommand("pay");
        if (payPlugin != null) {
            payPlugin.setExecutor(payCmd);
            payPlugin.setTabCompleter(payCmd);
        } else {
            registerDynamicCommand("pay", payCmd, java.util.List.of("transfer", "kirimuang"));
        }

        AuctionCommand ahCmd = new AuctionCommand(this);
        PluginCommand ahPlugin = getCommand("ah");
        if (ahPlugin != null) {
            ahPlugin.setExecutor(ahCmd);
            ahPlugin.setTabCompleter(ahCmd);
        } else {
            registerDynamicCommand("ah", ahCmd, java.util.List.of("lelang", "auction"));
        }

        com.apexsions.economy.command.TradeCommand tradeCmd = new com.apexsions.economy.command.TradeCommand(this);
        PluginCommand tradePlugin = getCommand("trade");
        if (tradePlugin != null) {
            tradePlugin.setExecutor(tradeCmd);
            tradePlugin.setTabCompleter(tradeCmd);
        } else {
            registerDynamicCommand("trade", tradeCmd, java.util.List.of("barter", "tukar"));
        }

        AdminEconomyCommand adminCmd = new AdminEconomyCommand(this);
        PluginCommand adminPlugin = getCommand("ecoadmin");
        if (adminPlugin != null) {
            adminPlugin.setExecutor(adminCmd);
            adminPlugin.setTabCompleter(adminCmd);
        } else {
            registerDynamicCommand("ecoadmin", adminCmd, java.util.List.of("adminpay", "apexeconomy"));
        }
    }

    private void registerDynamicCommand(String name, org.bukkit.command.CommandExecutor executor, java.util.List<String> aliases) {
        try {
            java.lang.reflect.Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            org.bukkit.command.CommandMap commandMap = (org.bukkit.command.CommandMap) commandMapField.get(Bukkit.getServer());

            org.bukkit.command.defaults.BukkitCommand cmd = new org.bukkit.command.defaults.BukkitCommand(name) {
                @Override
                public boolean execute(org.bukkit.command.CommandSender sender, String commandLabel, String[] args) {
                    return executor.onCommand(sender, this, commandLabel, args);
                }

                @Override
                public java.util.List<String> tabComplete(org.bukkit.command.CommandSender sender, String alias, String[] args) {
                    if (executor instanceof org.bukkit.command.TabCompleter tc) {
                        return tc.onTabComplete(sender, this, alias, args);
                    }
                    return super.tabComplete(sender, alias, args);
                }
            };
            if (aliases != null) cmd.setAliases(aliases);
            commandMap.register(name, cmd);
        } catch (Throwable t) {
            getLogger().warning("Could not register dynamic command /" + name + ": " + t.getMessage());
        }
    }

    public static ApexsionsEconomy getInstance() { return instance; }
    public CurrencyRegistry getCurrencyRegistry() { return currencyRegistry; }
    public EconomyRepository getRepository() { return repository; }
    public CurrencyService getCurrencyService() { return currencyService; }
    public PayService getPayService() { return payService; }
    public EconomyLeaderboardService getLeaderboardService() { return leaderboardService; }
    public AuctionService getAuctionService() { return auctionService; }
    public BankDepositService getBankDepositService() { return bankDepositService; }
    public com.apexsions.economy.integration.ApexsionsCoreHook getCoreHook() { return coreHook; }
    public com.apexsions.economy.trade.TradeManager getTradeManager() { return tradeManager; }
    public com.apexsions.economy.util.ChatInputManager getChatInputManager() { return chatInputManager; }
}

