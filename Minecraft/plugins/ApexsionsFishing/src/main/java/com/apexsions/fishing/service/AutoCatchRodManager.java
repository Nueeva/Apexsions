package com.apexsions.fishing.service;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.AutoCatchMode;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.model.RodAugment;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AutoCatchRodManager {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public final NamespacedKey keyAutoCatch;
    public final NamespacedKey keyLuckBonus;
    public final NamespacedKey keyWeightBonus;
    public final NamespacedKey keyCatchSpeed;
    public final NamespacedKey keyOrigin;
    public final NamespacedKey keyMinLevel;
    public final NamespacedKey keyRodId;
    public final NamespacedKey keyControl;
    public final NamespacedKey keyResilience;
    public final NamespacedKey keyPassive;
    public final NamespacedKey keyAutoMode;
    public final NamespacedKey keyAutofishPerm;
    public final NamespacedKey keyAugments;

    private final Map<String, FishingRodData> rodCatalog = new LinkedHashMap<>();

    public AutoCatchRodManager(ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.keyAutoCatch = new NamespacedKey(plugin, "auto_catch");
        this.keyLuckBonus = new NamespacedKey(plugin, "luck_bonus");
        this.keyWeightBonus = new NamespacedKey(plugin, "weight_bonus");
        this.keyCatchSpeed = new NamespacedKey(plugin, "catch_speed");
        this.keyOrigin = new NamespacedKey(plugin, "origin");
        this.keyRodId = new NamespacedKey(plugin, "rod_id");
        this.keyControl = new NamespacedKey(plugin, "rod_control");
        this.keyResilience = new NamespacedKey(plugin, "rod_resilience");
        this.keyPassive = new NamespacedKey(plugin, "rod_passive");
        this.keyAutoMode = new NamespacedKey(plugin, "auto_mode");
        this.keyAutofishPerm = new NamespacedKey(plugin, "autofish_perm");
        this.keyAugments = new NamespacedKey(plugin, "rod_augments");
        // Global apexsions:min_level key aligned with ApexsionsCore & ApexsionsCustomEnchants
        this.keyMinLevel = new NamespacedKey("apexsions", "min_level");
        reload();
    }

    public void reload() {
        rodCatalog.clear();
        File file = new File(plugin.getDataFolder(), "rods.yml");
        if (!file.exists()) {
            plugin.saveResource("rods.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        mergeMissingDefaultRods(file, cfg);
        ConfigurationSection sec = cfg.getConfigurationSection("rods");
        int defaultSpeed = plugin.getDefaultCatchDelaySeconds();
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String name = sec.getString(key + ".display-name", "<aqua>" + key + "</aqua>");
                boolean auto = sec.getBoolean(key + ".auto-catch", true);
                AutoCatchMode autoMode = AutoCatchMode.fromConfig(sec.getString(key + ".auto-mode", null), auto);
                String autofishPerm = sec.getString(key + ".autofish-permission", "");
                double luck = sec.getDouble(key + ".luck-bonus", 0.0);
                double weight = sec.getDouble(key + ".weight-bonus", 0.0);
                int speed = sec.getInt(key + ".catch-speed-seconds", defaultSpeed);
                int minLvl = sec.getInt(key + ".min-level", 0);
                double priceRupiah = sec.getDouble(key + ".price-rupiah", 0.0);
                double priceDiamond = sec.getDouble(key + ".price-diamond", 0.0);
                boolean unbreak = sec.getBoolean(key + ".unbreakable", false);
                int cmd = sec.getInt(key + ".custom-model-data", 0);
                double control = sec.getDouble(key + ".control", 0.0);
                double resilience = sec.getDouble(key + ".resilience", 0.0);
                String passive = sec.getString(key + ".passive", "NONE");
                List<String> desc = sec.getStringList(key + ".description");

                Map<Enchantment, Integer> enchants = new LinkedHashMap<>();
                ConfigurationSection enchSec = sec.getConfigurationSection(key + ".enchants");
                if (enchSec != null) {
                    for (String enchKey : enchSec.getKeys(false)) {
                        Enchantment ench = resolveEnchantment(enchKey);
                        int lvl = enchSec.getInt(enchKey, 0);
                        if (ench != null && lvl > 0) {
                            enchants.put(ench, lvl);
                        }
                    }
                }

                FishingRodData data = new FishingRodData(
                        key, name, autoMode == AutoCatchMode.NATIVE, luck, weight, speed, minLvl,
                        priceRupiah, priceDiamond, unbreak, cmd, desc, enchants,
                        control, resilience, passive, autoMode, autofishPerm
                );
                rodCatalog.put(key.toLowerCase(Locale.ROOT), data);
            }
        }
    }

    /**
     * Safely merges newly added default rods from bundled rods.yml into an existing disk rods.yml
     * without overwriting any customized existing rod entries on live servers.
     */
    public boolean mergeMissingDefaultRods(@NotNull File diskFile, @NotNull FileConfiguration diskCfg) {
        try (InputStream in = plugin.getResource("rods.yml")) {
            if (in == null) return false;
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            ConfigurationSection defRods = defaults.getConfigurationSection("rods");
            if (defRods == null) return false;

            boolean added = false;
            for (String key : defRods.getKeys(false)) {
                String path = "rods." + key;
                if (!diskCfg.contains(path)) {
                    diskCfg.set(path, defRods.getConfigurationSection(key));
                    added = true;
                }
            }
            if (added && diskFile.getParentFile() != null) {
                diskFile.getParentFile().mkdirs();
                diskCfg.save(diskFile);
            }
            return added;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private @Nullable Enchantment resolveEnchantment(@Nullable String rawKey) {
        if (rawKey == null || rawKey.isBlank() || org.bukkit.Bukkit.getServer() == null) return null;
        String clean = rawKey.trim().toLowerCase(Locale.ROOT);
        NamespacedKey nk = clean.contains(":") ? NamespacedKey.fromString(clean) : NamespacedKey.minecraft(clean);
        if (nk == null) return null;
        return Registry.ENCHANTMENT.get(nk);
    }

    public @Nullable FishingRodData getRodData(@Nullable String id) {
        if (id == null) return null;
        return rodCatalog.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<FishingRodData> getAllRods() {
        return Collections.unmodifiableCollection(rodCatalog.values());
    }

    public @Nullable ItemStack createRodById(@Nullable String id) {
        FishingRodData data = getRodData(id);
        if (data == null) return null;
        return createRod(data);
    }

    public void saveRodData(@NotNull FishingRodData data) {
        rodCatalog.put(data.getId().toLowerCase(Locale.ROOT), data);
        File file = new File(plugin.getDataFolder(), "rods.yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        String path = "rods." + data.getId() + ".";
        cfg.set(path + "display-name", data.getDisplayName());
        cfg.set(path + "auto-catch", data.getAutoMode() == AutoCatchMode.NATIVE);
        cfg.set(path + "auto-mode", data.getAutoMode().name());
        if (!data.getAutofishPermission().isEmpty()) {
            cfg.set(path + "autofish-permission", data.getAutofishPermission());
        }
        cfg.set(path + "luck-bonus", data.getLuckBonus());
        cfg.set(path + "weight-bonus", data.getWeightBonus());
        cfg.set(path + "catch-speed-seconds", data.getCatchSpeedSeconds());
        cfg.set(path + "min-level", data.getMinLevel());
        cfg.set(path + "price-rupiah", data.getPriceRupiah());
        cfg.set(path + "price-diamond", data.getPriceDiamond());
        cfg.set(path + "unbreakable", data.isUnbreakable());
        cfg.set(path + "custom-model-data", data.getCustomModelData());
        cfg.set(path + "control", data.getControl());
        cfg.set(path + "resilience", data.getResilience());
        cfg.set(path + "passive", data.getPassive());
        cfg.set(path + "description", data.getDescription());

        cfg.set(path + "enchants", null);
        for (Map.Entry<Enchantment, Integer> entry : data.getEnchants().entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                cfg.set(path + "enchants." + entry.getKey().getKey().getKey(), entry.getValue());
            }
        }

        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan pancingan ke rods.yml: " + e.getMessage());
        }
    }

    public boolean isCustomRod(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(keyRodId, PersistentDataType.STRING)
                || pdc.has(keyAutoCatch, PersistentDataType.BYTE)
                || pdc.has(keyLuckBonus, PersistentDataType.DOUBLE)
                || pdc.has(keyWeightBonus, PersistentDataType.DOUBLE);
    }

    public boolean isAutoCatchRod(@Nullable ItemStack item) {
        return getAutoMode(item) == AutoCatchMode.NATIVE;
    }

    public @NotNull AutoCatchMode getAutoMode(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) {
            return AutoCatchMode.MANUAL_ONLY;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return AutoCatchMode.MANUAL_ONLY;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String rodId = pdc.get(keyRodId, PersistentDataType.STRING);
        FishingRodData catalog = getRodData(rodId);
        if (catalog != null) {
            return catalog.getAutoMode();
        }
        String storedMode = pdc.get(keyAutoMode, PersistentDataType.STRING);
        boolean legacyAuto = pdc.has(keyAutoCatch, PersistentDataType.BYTE)
                && pdc.getOrDefault(keyAutoCatch, PersistentDataType.BYTE, (byte) 0) == 1;
        return AutoCatchMode.fromConfig(storedMode, legacyAuto);
    }

    public @NotNull String getAutofishPermission(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return "";
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return "";
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String rodId = pdc.get(keyRodId, PersistentDataType.STRING);
        FishingRodData catalog = getRodData(rodId);
        if (catalog != null && !catalog.getAutofishPermission().isEmpty()) {
            return catalog.getAutofishPermission();
        }
        return pdc.getOrDefault(keyAutofishPerm, PersistentDataType.STRING, "");
    }

    /**
     * Evaluates Hybrid Auto-Fish policy for a specific player & rod:
     * - NATIVE: allowed for all players
     * - RANK_HYBRID: allowed when player has the rod's rank permission (or apexsions.fishing.autofish.hybrid)
     * - MANUAL_ONLY: denied for everyone (including OP) unless explicitly granted apexsions.fishing.autofish.bypass
     */
    public boolean canPlayerAutoCatch(@Nullable Player player, @Nullable ItemStack rod) {
        if (player == null || rod == null || rod.getType() != Material.FISHING_ROD) return false;
        AutoCatchMode mode = getAutoMode(rod);
        if (mode == AutoCatchMode.NATIVE) {
            return true;
        }
        if (mode == AutoCatchMode.RANK_HYBRID) {
            String reqPerm = getAutofishPermission(rod);
            if (reqPerm.isEmpty()) {
                return player.hasPermission("apexsions.fishing.autofish.hybrid");
            }
            return player.hasPermission(reqPerm) || player.hasPermission("apexsions.fishing.autofish.hybrid");
        }
        // MANUAL_ONLY (Destiny Rod, Heaven's Rod, Vanilla Rod) — strictly manual unless explicit non-default bypass
        return player.hasPermission("apexsions.fishing.autofish.bypass");
    }

    public static double resolveBaitSaveChance(@Nullable Player player) {
        if (player == null) return 0.0;
        if (player.hasPermission("apexsions.fishing.bait.save.50")) return 0.50;
        if (player.hasPermission("apexsions.fishing.bait.save.40")) return 0.40;
        if (player.hasPermission("apexsions.fishing.bait.save.30")) return 0.30;
        if (player.hasPermission("apexsions.fishing.bait.save.20")) return 0.20;
        if (player.hasPermission("apexsions.fishing.bait.save.10")) return 0.10;
        return 0.0;
    }

    public static double resolveAutofishSpeedBonus(@Nullable Player player) {
        if (player == null) return 0.0;
        if (player.hasPermission("apexsions.fishing.speed.25")) return 0.25;
        if (player.hasPermission("apexsions.fishing.speed.20")) return 0.20;
        if (player.hasPermission("apexsions.fishing.speed.15")) return 0.15;
        if (player.hasPermission("apexsions.fishing.speed.10")) return 0.10;
        return 0.0;
    }

    public static @NotNull String resolveAutofishTierSummary(@Nullable Player player) {
        if (player == null) return "Standar (Joran Umum)";
        if (player.hasPermission("apexsions.fishing.autofish.depths") || player.hasPermission("apexsions.fishing.autofish.hybrid")) {
            return "Hybrid Penuh (Umum + Trident + Depths)";
        }
        if (player.hasPermission("apexsions.fishing.autofish.trident")) {
            return "Hybrid Ascendant (Umum + Trident)";
        }
        return "Standar F2P (Steady & Fortune)";
    }

    public static @NotNull String formatRequiredRankLabel(@Nullable String perm) {
        if (perm == null || perm.isBlank()) return "Ascendant+";
        String low = perm.toLowerCase(Locale.ROOT);
        if (low.contains("galaxy")) return "Emperor+";
        if (low.contains("depths")) return "Archon+";
        if (low.contains("trident")) return "Ascendant+";
        return "Donator";
    }

    /**
     * Reads luck bonus from any custom fishing rod (both auto-catch and manual custom rods).
     */
    public double getLuckBonus(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        return Math.max(0.0, meta.getPersistentDataContainer().getOrDefault(keyLuckBonus, PersistentDataType.DOUBLE, 0.0));
    }

    public @NotNull List<RodAugment> getRodAugments(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return List.of();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return List.of();
        return RodAugment.parseList(meta.getPersistentDataContainer().get(keyAugments, PersistentDataType.STRING));
    }

    public boolean hasAugment(@Nullable ItemStack item, @NotNull RodAugment augment) {
        return getRodAugments(item).contains(augment);
    }

    public boolean applyAugment(@Nullable ItemStack item, @NotNull RodAugment augment) {
        if (item == null || item.getType() != Material.FISHING_ROD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        List<RodAugment> current = new ArrayList<>(RodAugment.parseList(
                meta.getPersistentDataContainer().get(keyAugments, PersistentDataType.STRING)));
        if (current.contains(augment) || current.size() >= RodAugment.MAX_SLOTS_PER_ROD) {
            return false;
        }
        current.add(augment);
        meta.getPersistentDataContainer().set(keyAugments, PersistentDataType.STRING, RodAugment.serializeList(current));
        item.setItemMeta(meta);
        refreshRodLore(item);
        return true;
    }

    public int clearAugments(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        List<RodAugment> current = RodAugment.parseList(
                meta.getPersistentDataContainer().get(keyAugments, PersistentDataType.STRING));
        if (current.isEmpty()) return 0;
        meta.getPersistentDataContainer().remove(keyAugments);
        item.setItemMeta(meta);
        refreshRodLore(item);
        return current.size();
    }

    /**
     * Reads weight bonus from any custom fishing rod (both auto-catch and manual custom rods),
     * including socketed {@link RodAugment#HOT_SPOT}.
     */
    public double getWeightBonus(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        double base = Math.max(0.0, meta.getPersistentDataContainer().getOrDefault(keyWeightBonus, PersistentDataType.DOUBLE, 0.0));
        if (hasAugment(item, RodAugment.HOT_SPOT)) {
            base += 0.20;
        }
        return base;
    }

    public double getControl(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        double val;
        if (pdc.has(keyControl, PersistentDataType.DOUBLE)) {
            val = pdc.getOrDefault(keyControl, PersistentDataType.DOUBLE, 0.0);
        } else {
            FishingRodData data = getRodData(pdc.get(keyRodId, PersistentDataType.STRING));
            val = data != null ? data.getControl() : 0.0;
        }
        if (hasAugment(item, RodAugment.MASTER_ANGLER)) {
            val += 0.06;
        }
        return val;
    }

    public double getResilience(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        double val;
        if (pdc.has(keyResilience, PersistentDataType.DOUBLE)) {
            val = pdc.getOrDefault(keyResilience, PersistentDataType.DOUBLE, 0.0);
        } else {
            FishingRodData data = getRodData(pdc.get(keyRodId, PersistentDataType.STRING));
            val = data != null ? data.getResilience() : 0.0;
        }
        if (hasAugment(item, RodAugment.MASTER_ANGLER)) {
            val += 0.10;
        }
        return val;
    }

    public @NotNull String getPassive(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return "NONE";
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return "NONE";
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (pdc.has(keyPassive, PersistentDataType.STRING)) {
            return pdc.getOrDefault(keyPassive, PersistentDataType.STRING, "NONE");
        }
        FishingRodData data = getRodData(pdc.get(keyRodId, PersistentDataType.STRING));
        return data != null ? data.getPassive() : "NONE";
    }

    public int getCatchSpeed(@Nullable ItemStack item) {
        int defaultDelay = plugin.getDefaultCatchDelaySeconds();
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) return defaultDelay;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return defaultDelay;
        int val = meta.getPersistentDataContainer().getOrDefault(keyCatchSpeed, PersistentDataType.INTEGER, defaultDelay);
        if (hasAugment(item, RodAugment.SWIFT_LINE)) {
            val = (int) Math.round(val * 0.85);
        }
        return Math.max(3, val);
    }

    public int getMinLevel(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        return Math.max(0, meta.getPersistentDataContainer().getOrDefault(keyMinLevel, PersistentDataType.INTEGER, 0));
    }

    public @NotNull ItemStack createRod(@NotNull FishingRodData data) {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(mm.deserialize(data.getDisplayName()));

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (data.getAutoMode() == AutoCatchMode.NATIVE) {
            pdc.set(keyAutoCatch, PersistentDataType.BYTE, (byte) 1);
        }
        pdc.set(keyAutoMode, PersistentDataType.STRING, data.getAutoMode().name());
        if (!data.getAutofishPermission().isEmpty()) {
            pdc.set(keyAutofishPerm, PersistentDataType.STRING, data.getAutofishPermission());
        }
        pdc.set(keyLuckBonus, PersistentDataType.DOUBLE, data.getLuckBonus());
        pdc.set(keyWeightBonus, PersistentDataType.DOUBLE, data.getWeightBonus());
        pdc.set(keyCatchSpeed, PersistentDataType.INTEGER, data.getCatchSpeedSeconds());
        pdc.set(keyOrigin, PersistentDataType.STRING, "official_shop");
        pdc.set(keyRodId, PersistentDataType.STRING, data.getId());
        pdc.set(keyControl, PersistentDataType.DOUBLE, data.getControl());
        pdc.set(keyResilience, PersistentDataType.DOUBLE, data.getResilience());
        pdc.set(keyPassive, PersistentDataType.STRING, data.getPassive());

        if (data.getMinLevel() > 0) {
            pdc.set(keyMinLevel, PersistentDataType.INTEGER, data.getMinLevel());
        }

        if (data.getCustomModelData() > 0) {
            meta.setCustomModelData(data.getCustomModelData());
        }

        meta.setUnbreakable(data.isUnbreakable());

        for (Map.Entry<Enchantment, Integer> entry : data.getEnchants().entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }
        }

        rebuildRodLore(meta, data);

        item.setItemMeta(meta);
        return item;
    }

    public void rebuildRodLore(@NotNull ItemMeta meta, @NotNull FishingRodData data) {
        List<Component> lore = new ArrayList<>();

        if (data.getMinLevel() > 0) {
            lore.add(mm.deserialize("<gold>Syarat Level:</gold> <yellow>Minimal Level " + data.getMinLevel() + "</yellow>"));
            lore.add(Component.empty());
        }

        lore.add(mm.deserialize("<#38bdf8><bold>Spesifikasi Pancingan</bold></#38bdf8>"));
        if (data.getAutoMode() == AutoCatchMode.NATIVE) {
            lore.add(mm.deserialize("<gray>- Mode:</gray> <green>Auto-Catch Umum / Manual Fisch</green>"));
            lore.add(mm.deserialize("<gray>- Jeda Tarikan:</gray> <aqua>" + data.getCatchSpeedSeconds() + " detik</aqua>"));
        } else if (data.getAutoMode() == AutoCatchMode.RANK_HYBRID) {
            String rankTag = formatRequiredRankLabel(data.getAutofishPermission());
            lore.add(mm.deserialize("<gray>- Mode:</gray> <gold>Hybrid</gold> <dark_gray>(Auto mulai Rank <yellow>" + rankTag + "</yellow>)</dark_gray>"));
            lore.add(mm.deserialize("<gray>- Jeda Tarikan:</gray> <aqua>" + data.getCatchSpeedSeconds() + " detik</aqua>"));
        } else {
            lore.add(mm.deserialize("<gray>- Mode:</gray> <light_purple>Eksklusif Manual Fisch Minigame</light_purple>"));
        }

        if (data.getLuckBonus() > 0) {
            int luckPct = (int) Math.round(data.getLuckBonus() * 100);
            lore.add(mm.deserialize("<gray>- Keberuntungan:</gray> <yellow>+" + luckPct + "%</yellow>"));
        }

        if (data.getWeightBonus() > 0) {
            int wPct = (int) Math.round(data.getWeightBonus() * 100);
            lore.add(mm.deserialize("<gray>- Bobot Ikan:</gray> <gold>+" + wPct + "%</gold>"));
        }

        if (data.getControl() != 0.0) {
            int cPct = (int) Math.round(data.getControl() * 100);
            lore.add(mm.deserialize("<gray>- Control Bar:</gray> <aqua>" + (cPct >= 0 ? "+" : "") + cPct + "%</aqua>"));
        }

        if (data.getResilience() != 0.0) {
            int rPct = (int) Math.round(data.getResilience() * 100);
            lore.add(mm.deserialize("<gray>- Resilience:</gray> <green>" + (rPct >= 0 ? "+" : "") + rPct + "%</green>"));
        }

        String passiveLbl = data.getPassiveDisplayLabel();
        if (!passiveLbl.isEmpty()) {
            lore.add(mm.deserialize("<gray>- Pasif:</gray> " + passiveLbl));
        }

        if (data.isUnbreakable()) {
            lore.add(mm.deserialize("<gray>- Ketahanan:</gray> <aqua>Tidak Mudah Rusak</aqua>"));
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        List<RodAugment> augments = pdc != null
                ? RodAugment.parseList(pdc.get(keyAugments, PersistentDataType.STRING))
                : List.of();
        if (!augments.isEmpty()) {
            lore.add(Component.empty());
            lore.add(mm.deserialize("<light_purple><bold>Augment Terpasang</bold></light_purple> <dark_gray>("
                    + augments.size() + "/" + RodAugment.MAX_SLOTS_PER_ROD + ")</dark_gray>"));
            for (RodAugment aug : augments) {
                lore.add(mm.deserialize("<gray>✦</gray> " + aug.getDisplayName()
                        + " <dark_gray>—</dark_gray> <gray>" + aug.getShortEffect() + "</gray>"));
            }
        }

        if (data.getAutoMode() == AutoCatchMode.NATIVE || data.getAutoMode() == AutoCatchMode.RANK_HYBRID) {
            lore.add(Component.empty());
            lore.add(mm.deserialize("<gray>Toggle Auto-Catch:</gray> <yellow>/autofish</yellow> <dark_gray>|</dark_gray> <yellow>/fish toggle</yellow>"));
        }

        meta.lore(lore);
    }

    /**
     * Refreshes lore on an existing custom or vanilla fishing rod so augments & stats stay synced
     * without altering enchants, durability, or PDC metadata.
     */
    public void refreshRodLore(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD || !item.hasItemMeta()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (pdc == null) return;
        String rodId = pdc.get(keyRodId, PersistentDataType.STRING);
        FishingRodData data = (rodId != null && !rodId.isBlank()) ? getRodData(rodId) : null;
        if (data != null) {
            rebuildRodLore(meta, data);
        } else {
            List<RodAugment> augments = RodAugment.parseList(pdc.get(keyAugments, PersistentDataType.STRING));
            if (augments.isEmpty()) {
                meta.lore(null);
            } else {
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<light_purple><bold>Augment Terpasang</bold></light_purple> <dark_gray>("
                        + augments.size() + "/" + RodAugment.MAX_SLOTS_PER_ROD + ")</dark_gray>"));
                for (RodAugment aug : augments) {
                    lore.add(mm.deserialize("<gray>✦</gray> " + aug.getDisplayName()
                            + " <dark_gray>—</dark_gray> <gray>" + aug.getShortEffect() + "</gray>"));
                }
                meta.lore(lore);
            }
        }
        item.setItemMeta(meta);
    }
}
