package com.apexsions.core.integration;

import com.apexsions.core.ApexsionsCorePlugin;
import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Integration layer for Vault permissions, chat, and economy services.
 */
public class VaultHook {

    private final ApexsionsCorePlugin plugin;
    private Permission permissions;
    private Chat chat;
    private Economy economy;
    private boolean available = false;

    public VaultHook(ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        if (Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupPermissions();
            setupChat();
            setupEconomy();
            this.available = true;
            plugin.getLogger().info("Vault hook initialized successfully.");
        } else {
            this.available = false;
        }
    }

    private void setupPermissions() {
        RegisteredServiceProvider<Permission> rsp = Bukkit.getServicesManager().getRegistration(Permission.class);
        if (rsp != null) {
            this.permissions = rsp.getProvider();
        }
    }

    private void setupChat() {
        RegisteredServiceProvider<Chat> rsp = Bukkit.getServicesManager().getRegistration(Chat.class);
        if (rsp != null) {
            this.chat = rsp.getProvider();
        }
    }

    private void setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            this.economy = rsp.getProvider();
        }
    }

    public boolean isAvailable() {
        return available;
    }

    private boolean isApexsionsEconomyAvailable() {
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            return (boolean) provider.getMethod("isAvailable").invoke(null);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean hasEconomy() {
        if (isApexsionsEconomyAvailable()) return true;
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupEconomy();
        }
        return economy != null;
    }

    public double getBalance(OfflinePlayer player) {
        if (player == null) return 0.0;
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                return (double) api.getClass().getMethod("getBalance", java.util.UUID.class, String.class)
                        .invoke(api, player.getUniqueId(), "rupiah");
            }
        } catch (Throwable ignored) {}
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupEconomy();
        }
        if (economy != null) {
            return economy.getBalance(player);
        }
        return 0.0;
    }

    public double getBalance(Player player) {
        return getBalance((OfflinePlayer) player);
    }

    public boolean has(OfflinePlayer player, double amount) {
        if (player == null || amount <= 0) return false;
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                return (boolean) api.getClass().getMethod("has", java.util.UUID.class, String.class, double.class)
                        .invoke(api, player.getUniqueId(), "rupiah", amount);
            }
        } catch (Throwable ignored) {}
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupEconomy();
        }
        if (economy != null) {
            return economy.has(player, amount);
        }
        return false;
    }

    public void deposit(OfflinePlayer player, double amount) {
        if (player == null || amount <= 0) return;
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                api.getClass().getMethod("deposit", java.util.UUID.class, String.class, double.class)
                        .invoke(api, player.getUniqueId(), "rupiah", amount);
                return;
            }
        } catch (Throwable ignored) {}
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupEconomy();
        }
        if (economy != null) {
            economy.depositPlayer(player, amount);
        }
    }

    public void deposit(Player player, double amount) {
        deposit((OfflinePlayer) player, amount);
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (player == null || amount <= 0) return false;
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                return (boolean) api.getClass().getMethod("withdraw", java.util.UUID.class, String.class, double.class)
                        .invoke(api, player.getUniqueId(), "rupiah", amount);
            }
        } catch (Throwable ignored) {}
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            setupEconomy();
        }
        if (economy != null) {
            var resp = economy.withdrawPlayer(player, amount);
            return resp != null && resp.transactionSuccess();
        }
        return false;
    }

    public boolean withdraw(Player player, double amount) {
        return withdraw((OfflinePlayer) player, amount);
    }

    public Permission getPermissions() {
        return permissions;
    }

    public Chat getChat() {
        return chat;
    }

    public Economy getEconomy() {
        return economy;
    }
}
