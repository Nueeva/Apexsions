package com.apexsions.chat.integration;

import com.apexsions.chat.ApexsionsChatPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class VaultHook {

    private final ApexsionsChatPlugin plugin;
    private Economy economy;
    private boolean available = false;

    public VaultHook(ApexsionsChatPlugin plugin) {
        this.plugin = plugin;
        if (Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
            if (rsp != null) {
                this.economy = rsp.getProvider();
                this.available = this.economy != null;
                if (this.available) {
                    plugin.getLogger().info("Successfully hooked into Vault Economy.");
                }
            }
        }
    }

    public boolean isAvailable() {
        if (economy == null && Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
            if (rsp != null) {
                this.economy = rsp.getProvider();
                this.available = this.economy != null;
            }
        }
        return economy != null;
    }

    public boolean hasEconomy() {
        return isApexsionsEconomyAvailable() || isAvailable();
    }

    private boolean isApexsionsEconomyAvailable() {
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            return (boolean) provider.getMethod("isAvailable").invoke(null);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public double getBalance(Player player) {
        if (player == null) return 0.0;
        try {
            Class<?> provider = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) provider.getMethod("isAvailable").invoke(null)) {
                Object api = provider.getMethod("get").invoke(null);
                return (double) api.getClass().getMethod("getBalance", java.util.UUID.class, String.class)
                        .invoke(api, player.getUniqueId(), "rupiah");
            }
        } catch (Throwable ignored) {}
        if (isAvailable()) {
            return economy.getBalance(player);
        }
        return 0.0;
    }

    public void deposit(Player player, double amount) {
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
        if (isAvailable()) {
            economy.depositPlayer(player, amount);
        }
    }
}
