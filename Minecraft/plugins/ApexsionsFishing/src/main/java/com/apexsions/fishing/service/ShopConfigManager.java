package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory cache for vault-prices.yml and baits.yml so shop GUIs never hit disk on render/click.
 */
public class ShopConfigManager {

    public record VaultPagePrice(long priceRupiah, int priceDiamond) {}

    public record BaitPackageData(
            String key,
            String displayName,
            int amount,
            long priceRupiah,
            int priceDiamond,
            Material material,
            int customModelData,
            List<String> desc
    ) {}

    private final ApexsionsFishing plugin;
    private final Map<Integer, VaultPagePrice> vaultPrices = new LinkedHashMap<>();
    private final List<BaitPackageData> baitPackages = new ArrayList<>();

    public ShopConfigManager(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
        reload();
    }

    public synchronized void reload() {
        reloadVaultPrices();
        reloadBaitPackages();
    }

    private void reloadVaultPrices() {
        vaultPrices.clear();
        File file = new File(plugin.getDataFolder(), "vault-prices.yml");
        if (!file.exists()) {
            plugin.saveResource("vault-prices.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection pagesSec = cfg.getConfigurationSection("pages");
        if (pagesSec != null) {
            for (String key : pagesSec.getKeys(false)) {
                try {
                    int pageNum = Integer.parseInt(key);
                    long rupiah = Math.max(0L, pagesSec.getLong(key + ".price-rupiah", 0L));
                    int diamond = Math.max(0, pagesSec.getInt(key + ".price-diamond", 0));
                    vaultPrices.put(pageNum, new VaultPagePrice(rupiah, diamond));
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void reloadBaitPackages() {
        baitPackages.clear();
        File file = new File(plugin.getDataFolder(), "baits.yml");
        if (!file.exists()) {
            plugin.saveResource("baits.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("packages");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String name = sec.getString(key + ".display-name", "<yellow>" + key + "</yellow>");
                int amount = Math.max(1, sec.getInt(key + ".amount", 50));
                long priceRupiah = Math.max(0L, sec.getLong(key + ".price-rupiah", 0L));
                int priceDiamond = Math.max(0, sec.getInt(key + ".price-diamond", 0));
                String matStr = sec.getString(key + ".material", "GLOW_BERRIES");
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) {
                    mat = Material.GLOW_BERRIES;
                }
                int cmd = Math.max(0, sec.getInt(key + ".custom-model-data", 0));
                List<String> desc = sec.getStringList(key + ".description");
                baitPackages.add(new BaitPackageData(key, name, amount, priceRupiah, priceDiamond, mat, cmd, desc));
            }
        }
    }

    public @Nullable VaultPagePrice getVaultPagePrice(int page) {
        return vaultPrices.get(page);
    }

    public @NotNull List<BaitPackageData> getBaitPackages() {
        return Collections.unmodifiableList(baitPackages);
    }
}
