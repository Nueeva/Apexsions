package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.model.RodAugment;
import com.apexsions.fishing.model.ScalesRiskTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class LootGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public final NamespacedKey keyFishId;
    public final NamespacedKey keyFishWeight;
    public final NamespacedKey keyFishRarity;
    public final NamespacedKey keyFishPrice;
    public final NamespacedKey keyCatcherName;
    public final NamespacedKey keyCatchTime;
    public final NamespacedKey keyCatchType;
    public final NamespacedKey keyFishWeighed;

    private final List<FishingLootItem> fishTable = new ArrayList<>();
    private final List<FishingLootItem> waterFishTable = new ArrayList<>();
    private final List<FishingLootItem> lavaFishTable = new ArrayList<>();
    private final List<FishingLootItem> voidFishTable = new ArrayList<>();
    private final List<FishingLootItem> junkTable = new ArrayList<>();
    private final List<FishingLootItem> treasureTable = new ArrayList<>();
    private final Map<String, FishingLootItem> allItemsById = new LinkedHashMap<>();

    private double cfgWeightFish = 55.0;
    private double cfgWeightJunk = 30.0;
    private double cfgWeightTreasure = 15.0;

    public LootGenerator(ApexsionsFishing plugin) {
        this.plugin = plugin;
        this.keyFishId = new NamespacedKey(plugin, "fish_id");
        this.keyFishWeight = new NamespacedKey(plugin, "fish_weight");
        this.keyFishRarity = new NamespacedKey(plugin, "fish_rarity");
        this.keyFishPrice = new NamespacedKey(plugin, "fish_price");
        this.keyCatcherName = new NamespacedKey(plugin, "catcher_name");
        this.keyCatchTime = new NamespacedKey(plugin, "catch_time");
        this.keyCatchType = new NamespacedKey(plugin, "catch_type");
        this.keyFishWeighed = new NamespacedKey(plugin, "fish_weighed");
        reload();
    }

    /**
     * Clean single-multiplier fish sell price formula (no double-multiplication):
     * finalPrice = round(basePrice * (1.0 + 0.5 * clamp(weightRatio, 0, 1) + critBonus))
     * where weightRatio = (weight - minWeight) / max(0.01, maxWeight - minWeight)
     * and critBonus = +0.25 if weight > maxWeight (critical heavyweight catch, max 1.75x).
     */
    public static long calculateFishPrice(double basePrice, double weight, double minWeight, double maxWeight) {
        if (basePrice <= 0.0 || !Double.isFinite(basePrice)) {
            return 0L;
        }
        double safeMin = Double.isFinite(minWeight) ? Math.max(0.0, minWeight) : 0.0;
        double safeMax = Double.isFinite(maxWeight) ? Math.max(safeMin, maxWeight) : safeMin;
        double safeWeight = Double.isFinite(weight) ? Math.max(0.0, weight) : safeMin;

        double span = Math.max(0.01, safeMax - safeMin);
        double weightRatio = Math.max(0.0, Math.min(1.0, (safeWeight - safeMin) / span));
        double multiplier = 1.0 + 0.5 * weightRatio;
        if (safeWeight > safeMax) {
            multiplier += 0.25;
        }
        return Math.max(1L, Math.round(basePrice * multiplier));
    }

    public static int calculateQualityStars(double weight, double minWeight, double maxWeight) {
        double safeMin = Double.isFinite(minWeight) ? minWeight : 0.0;
        double safeMax = Double.isFinite(maxWeight) ? Math.max(safeMin, maxWeight) : safeMin;
        double span = Math.max(0.01, safeMax - safeMin);
        double normalized = Math.max(0.0, Math.min(1.0, (weight - safeMin) / span));
        return 1 + (int) Math.min(4, Math.floor(normalized * 4.0 + 1e-9));
    }

    public void reload() {
        fishTable.clear();
        waterFishTable.clear();
        lavaFishTable.clear();
        voidFishTable.clear();
        junkTable.clear();
        treasureTable.clear();
        allItemsById.clear();

        File lootFile = new File(plugin.getDataFolder(), "loot.yml");
        if (!lootFile.exists()) {
            plugin.saveResource("loot.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(lootFile);

        // 1. Load Fishes
        ConfigurationSection fishSec = cfg.getConfigurationSection("loot.fishes");
        if (fishSec != null) {
            for (String key : fishSec.getKeys(false)) {
                String matStr = fishSec.getString(key + ".material", "COD");
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) mat = Material.COD;

                String name = fishSec.getString(key + ".display-name", "<white>" + key + "</white>");
                FishRarity rarity = FishRarity.fromString(fishSec.getString(key + ".rarity", "COMMON"));
                double weight = fishSec.getDouble(key + ".chance-weight", 10.0);
                double minW = Math.max(0.01, fishSec.getDouble(key + ".min-weight", 1.0));
                double maxW = Math.max(minW, fishSec.getDouble(key + ".max-weight", 5.0));
                double price = Math.max(0.0, fishSec.getDouble(key + ".base-price", 60.0));
                String desc = fishSec.getString(key + ".description", "");
                int cmd = Math.max(0, fishSec.getInt(key + ".custom-model-data", 0));
                String prefTime = fishSec.getString(key + ".preferred-time", "ANY");
                String prefWeather = fishSec.getString(key + ".preferred-weather", "ANY");
                FishingEnvironment env = FishingEnvironment.fromString(fishSec.getString(key + ".environment", "WATER"));

                FishingLootItem item = new FishingLootItem(key, mat, name, rarity, CatchType.FISH, weight, minW, maxW, price, desc, cmd, prefTime, prefWeather, env);
                fishTable.add(item);
                switch (env) {
                    case LAVA -> lavaFishTable.add(item);
                    case VOID -> voidFishTable.add(item);
                    default -> waterFishTable.add(item);
                }
                allItemsById.put(key.toLowerCase(Locale.ROOT), item);
            }
        }

        // 2. Load Junk
        ConfigurationSection junkSec = cfg.getConfigurationSection("loot.junk");
        if (junkSec != null) {
            for (String key : junkSec.getKeys(false)) {
                String matStr = junkSec.getString(key + ".material", "STRING");
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) mat = Material.STRING;

                String name = junkSec.getString(key + ".display-name", "<white>" + key + "</white>");
                FishRarity rarity = FishRarity.fromString(junkSec.getString(key + ".rarity", "COMMON"));
                double weight = junkSec.getDouble(key + ".chance-weight", 10.0);
                int cmd = Math.max(0, junkSec.getInt(key + ".custom-model-data", 0));

                FishingLootItem item = new FishingLootItem(key, mat, name, rarity, CatchType.JUNK, weight, 0, 0, 0, "", cmd);
                junkTable.add(item);
                allItemsById.put(key.toLowerCase(Locale.ROOT), item);
            }
        }

        // 3. Load Treasure
        ConfigurationSection treasureSec = cfg.getConfigurationSection("loot.treasure");
        if (treasureSec != null) {
            for (String key : treasureSec.getKeys(false)) {
                String matStr = treasureSec.getString(key + ".material", "SADDLE");
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) mat = Material.SADDLE;

                String name = treasureSec.getString(key + ".display-name", "<aqua>" + key + "</aqua>");
                FishRarity rarity = FishRarity.fromString(treasureSec.getString(key + ".rarity", "RARE"));
                double weight = treasureSec.getDouble(key + ".chance-weight", 5.0);
                int cmd = Math.max(0, treasureSec.getInt(key + ".custom-model-data", 0));

                FishingLootItem item = new FishingLootItem(key, mat, name, rarity, CatchType.TREASURE, weight, 0, 0, 0, "", cmd);
                treasureTable.add(item);
                allItemsById.put(key.toLowerCase(Locale.ROOT), item);
            }
        }

        // 4. Load Category Weights
        this.cfgWeightFish = cfg.getDouble("loot.category-weights.fish", 55.0);
        this.cfgWeightJunk = cfg.getDouble("loot.category-weights.junk", 30.0);
        this.cfgWeightTreasure = cfg.getDouble("loot.category-weights.treasure", 15.0);

        plugin.getLogger().info("LootGenerator dimuat: " + fishTable.size() + " spesies ikan, "
                + junkTable.size() + " sampah laut, " + treasureTable.size() + " harta karun.");
    }

    public static class CatchResult {
        public final ItemStack item;
        public final FishingLootItem lootItem;
        public final double weightKg;
        public final boolean isSecret;
        public final boolean isFish;

        public CatchResult(ItemStack item, FishingLootItem lootItem, double weightKg, boolean isSecret, boolean isFish) {
            this.item = item;
            this.lootItem = lootItem;
            this.weightKg = weightKg;
            this.isSecret = isSecret;
            this.isFish = isFish;
        }
    }

    @Nullable
    public CatchResult generateCatch(@NotNull Player player, @Nullable ItemStack rod) {
        return generateCatch(player, rod, null);
    }

    public static double calculateLotsTreasureMultiplier(int luckOfTheSeaLevel) {
        return 1.0 + Math.max(0, Math.min(10, luckOfTheSeaLevel)) * 0.35;
    }

    public static double calculateLotsJunkFactor(int luckOfTheSeaLevel) {
        return Math.max(0.25, 1.0 - Math.max(0, Math.min(10, luckOfTheSeaLevel)) * 0.20);
    }

    public static double calculatePityRareMultiplier(int pityCounter) {
        if (pityCounter <= 15) return 1.0;
        return 1.0 + Math.min(1.0, (pityCounter - 15) * 0.04);
    }

    public static double[] computeEffectiveCategoryWeights(double baseFish, double baseJunk, double baseTreasure,
                                                           int lotsLevel, double luckBonus, double surgeTreasureMult) {
        double safeLuck = Math.max(0.0, luckBonus);
        double junkWeight = Math.max(3.0, baseJunk * calculateLotsJunkFactor(lotsLevel) * (1.0 - Math.min(0.70, safeLuck * 0.65)));
        double treasureWeight = baseTreasure * calculateLotsTreasureMultiplier(lotsLevel) * (1.0 + safeLuck * 0.75) * Math.max(1.0, surgeTreasureMult);
        double fishWeight = baseFish * (1.0 + safeLuck * 0.45);
        return new double[]{fishWeight, junkWeight, treasureWeight};
    }

    @Nullable
    public CatchResult generateCatch(@NotNull Player player, @Nullable ItemStack rod, @Nullable FishingZone zone) {
        return generateCatch(player, rod, zone, FishingEnvironment.WATER);
    }

    @Nullable
    public CatchResult generateCatch(@NotNull Player player,
                                     @Nullable ItemStack rod,
                                     @Nullable FishingZone zone,
                                     @Nullable FishingEnvironment environment) {
        FishingEnvironment safeEnv = environment != null ? environment : FishingEnvironment.WATER;
        double luckBonus = plugin.getRodManager().getLuckBonus(rod);
        double weightBonus = plugin.getRodManager().getWeightBonus(rod);

        int lotsLevel = (rod != null && rod.getType() == Material.FISHING_ROD)
                ? rod.getEnchantmentLevel(Enchantment.LUCK_OF_THE_SEA)
                : 0;
        if (lotsLevel > 0) {
            luckBonus += lotsLevel * 0.06;
        }

        double communityAura = plugin.getZoneManager() != null
                ? plugin.getZoneManager().getCommunityAuraBonus(player.getLocation())
                : 0.0;
        luckBonus += communityAura;

        FishingSurgeService surge = plugin.getSurgeService();
        boolean surgeActive = surge != null && surge.isActive();
        double surgeLuckMult = surgeActive ? surge.getLuckMultiplier() : 1.0;
        double surgeWeightMult = surgeActive ? surge.getWeightMultiplier() : 1.0;
        double surgeTreasureMult = surgeActive ? surge.getTreasureMultiplier() : 1.0;
        if (surgeLuckMult > 1.0) {
            luckBonus += (surgeLuckMult - 1.0) * 0.45;
        }

        if (zone != null && zone.getRarityMultiplier() > 1.0) {
            luckBonus += (zone.getRarityMultiplier() - 1.0) * 0.35;
        }

        // Socketed Rod Augments (PyroFishingPro-inspired)
        boolean isDayClear = player.getWorld() != null
                && !(player.getWorld().getTime() >= 13000L && player.getWorld().getTime() <= 23000L)
                && !player.getWorld().hasStorm();
        boolean isWetWeather = player.getWorld() != null
                && (player.getWorld().hasStorm() || player.getWorld().isThundering());
        if (isDayClear && plugin.getRodManager().hasAugment(rod, RodAugment.SOLAR_RAGE)) {
            luckBonus += 0.18;
        }
        if (isWetWeather && plugin.getRodManager().hasAugment(rod, RodAugment.CALL_OF_THE_STORM)) {
            luckBonus += 0.25;
        }
        if (plugin.getRodManager().hasAugment(rod, RodAugment.TROPHY_HUNTER)) {
            luckBonus += 0.15;
        }
        if ((safeEnv == FishingEnvironment.LAVA || safeEnv == FishingEnvironment.VOID)
                && plugin.getRodManager().hasAugment(rod, RodAugment.ABYSSAL_CALL)) {
            luckBonus += 0.18;
        }
        FishingSpotService activeSpotSvc = plugin.getSpotService();
        if (activeSpotSvc != null) {
            FishingSpotService.ActiveSpot spot = activeSpotSvc.getActiveSpotAt(player.getLocation());
            if (spot != null) {
                luckBonus += spot.type.getLuckBonus();
            }
        }
        // V5.9 Entropy Skills, Angler Armor Set & Fishing Totem bonuses
        var playerStats = plugin.getVaultStorage() != null ? plugin.getVaultStorage().getStats(player.getUniqueId()) : null;
        if (playerStats != null) {
            luckBonus += FishingSkill.TREASURE_HUNTER.getTotalBonus(playerStats.getSkillLevel(FishingSkill.TREASURE_HUNTER.getId()));
            weightBonus += FishingSkill.BIG_CATCH.getTotalBonus(playerStats.getSkillLevel(FishingSkill.BIG_CATCH.getId()));
        }
        if (plugin.getGearService() != null) {
            var setBonus = plugin.getGearService().getPlayerSetBonus(player);
            luckBonus += setBonus.luckBonus();
            weightBonus += setBonus.weightBonus();
        }
        if (plugin.getTotemService() != null) {
            var totem = plugin.getTotemService().getTotemBonusAt(player.getLocation());
            luckBonus += totem.luckBonus();
            weightBonus += totem.weightBonus();
        }

        double[] catWeights = computeEffectiveCategoryWeights(cfgWeightFish, cfgWeightJunk, cfgWeightTreasure, lotsLevel, luckBonus, surgeTreasureMult);
        double fishWeight = catWeights[0];
        double junkWeight = catWeights[1];
        double treasureWeight = catWeights[2];

        if (zone != null) {
            junkWeight = Math.max(2.0, junkWeight / Math.max(1.0, zone.getRarityMultiplier()));
            fishWeight *= zone.getRateMultiplier();
            treasureWeight *= zone.getTreasureMultiplier() * (1.0 + (zone.getRarityMultiplier() - 1.0) * 0.35);
        }

        double totalCatWeight = junkWeight + fishWeight + treasureWeight;
        double roll = ThreadLocalRandom.current().nextDouble() * totalCatWeight;

        CatchType selectedType;
        if (roll < junkWeight && !junkTable.isEmpty()) {
            selectedType = CatchType.JUNK;
        } else if (roll < (junkWeight + treasureWeight) && !treasureTable.isEmpty()) {
            selectedType = CatchType.TREASURE;
        } else {
            selectedType = CatchType.FISH;
        }

        List<FishingLootItem> pool;
        if (selectedType == CatchType.JUNK) {
            pool = junkTable;
        } else if (selectedType == CatchType.TREASURE) {
            pool = treasureTable;
        } else {
            pool = getFishTableForEnvironment(safeEnv);
        }

        if (pool.isEmpty()) {
            pool = fishTable;
        }

        if (pool.isEmpty()) {
            plugin.getLogger().warning("Tidak dapat menghasilkan tangkapan: tabel loot memancing kosong. Periksa loot.yml.");
            return null;
        }

        int pityCounter = plugin.getVaultStorage() != null
                ? plugin.getVaultStorage().getStats(player.getUniqueId()).getPityCounter()
                : 0;
        double pityMult = calculatePityRareMultiplier(pityCounter);

        boolean isNight = false;
        boolean isRaining = false;
        boolean isStorming = false;
        if (player.getWorld() != null) {
            long time = player.getWorld().getTime();
            isNight = time >= 13000L && time <= 23000L;
            isRaining = player.getWorld().hasStorm();
            isStorming = player.getWorld().isThundering();
        }

        double poolTotal = 0.0;
        double[] weights = new double[pool.size()];
        for (int i = 0; i < pool.size(); i++) {
            FishingLootItem item = pool.get(i);
            double w = item.getChanceWeight();
            if (luckBonus > 0 && item.getRarity().getTierOrder() >= 3) {
                w *= (1.0 + luckBonus * 2.0);
            }
            if (zone != null && item.getRarity().getTierOrder() >= 3) {
                w *= zone.getRarityMultiplier();
            }
            if (item.isFish() && item.getRarity().getTierOrder() >= 3 && pityMult > 1.0) {
                w *= pityMult;
            }
            if (item.isFish()) {
                if ("NIGHT".equals(item.getPreferredTime()) && isNight) w *= 1.65;
                else if ("DAY".equals(item.getPreferredTime()) && !isNight) w *= 1.35;
                if ("STORM".equals(item.getPreferredWeather()) && isStorming) w *= 2.0;
                else if ("RAIN".equals(item.getPreferredWeather()) && isRaining) w *= 1.75;
            }
            weights[i] = w;
            poolTotal += w;
        }

        double itemRoll = ThreadLocalRandom.current().nextDouble() * poolTotal;
        FishingLootItem chosen = pool.get(0);
        double current = 0.0;
        for (int i = 0; i < pool.size(); i++) {
            current += weights[i];
            if (itemRoll <= current) {
                chosen = pool.get(i);
                break;
            }
        }

        boolean isSecret = chosen.getRarity() == FishRarity.SECRET;
        boolean isFish = chosen.isFish();
        double finalWeight = 0.0;

        if (isFish && plugin.getVaultStorage() != null) {
            plugin.getVaultStorage().getStats(player.getUniqueId()).recordPityOutcome(chosen.getRarity());
        }

        // Treasure ENCHANTED_BOOK has chance to roll a Custom Enchantment Book from ApexsionsCustomEnchants!
        if (chosen.getCatchType() == CatchType.TREASURE && chosen.getMaterial() == Material.ENCHANTED_BOOK) {
            double customBookChance = (lotsLevel >= 3 || zone != null || surgeActive) ? 0.25 : 0.15;
            if (ThreadLocalRandom.current().nextDouble() < customBookChance) {
                ItemStack customBook = tryGenerateCustomEnchantBook();
                if (customBook != null) {
                    return new CatchResult(customBook, chosen, 0.0, false, false);
                }
            }
        }

        ItemStack stack = new ItemStack(chosen.getMaterial());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(chosen.getDisplayName()));
            if (chosen.getCustomModelData() > 0) {
                meta.setCustomModelData(chosen.getCustomModelData());
            }
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(keyCatchType, PersistentDataType.STRING, chosen.getCatchType().name());
            pdc.set(keyFishRarity, PersistentDataType.STRING, chosen.getRarity().name());
            pdc.set(keyCatcherName, PersistentDataType.STRING, player.getName());
            pdc.set(keyCatchTime, PersistentDataType.LONG, System.currentTimeMillis());

            String dateNow = LocalDateTime.now().format(DATE_FORMAT);
            List<Component> lore = new ArrayList<>();

            if (isFish) {
                pdc.set(keyFishId, PersistentDataType.STRING, chosen.getId());

                double minW = Math.max(0.01, chosen.getMinWeight());
                double maxW = Math.max(minW, chosen.getMaxWeight());
                double mean = (minW + maxW) / 2.0;
                double stdDev = Math.max(0.0, (maxW - minW) / 4.0);
                double gaussian = ThreadLocalRandom.current().nextGaussian();
                double generatedWeight = mean + (gaussian * stdDev);
                generatedWeight = Math.max(minW, Math.min(maxW * 1.35, generatedWeight));

                if (weightBonus > 0) {
                    generatedWeight *= (1.0 + weightBonus);
                }
                if (zone != null && zone.getWeightMultiplier() > 1.0) {
                    generatedWeight *= zone.getWeightMultiplier();
                }
                if (surgeWeightMult > 1.0) {
                    generatedWeight *= surgeWeightMult;
                }
                finalWeight = Math.round(generatedWeight * 100.0) / 100.0;
                pdc.set(keyFishWeight, PersistentDataType.DOUBLE, finalWeight);

                long roundedPrice = calculateFishPrice(chosen.getBasePrice(), finalWeight, minW, maxW);
                if (plugin.getRodManager().hasAugment(rod, RodAugment.TIDAL_GREED)) {
                    roundedPrice = Math.max(1L, Math.round(roundedPrice * 1.15));
                }
                if (playerStats != null) {
                    double merchBonus = FishingSkill.MERCHANT_EYE.getTotalBonus(playerStats.getSkillLevel(FishingSkill.MERCHANT_EYE.getId()));
                    if (merchBonus > 0.0) {
                        roundedPrice = Math.max(1L, Math.round(roundedPrice * (1.0 + merchBonus)));
                    }
                }
                pdc.set(keyFishPrice, PersistentDataType.DOUBLE, (double) roundedPrice);

                int stars = calculateQualityStars(finalWeight, minW, maxW);
                char grade = (char) ('A' + (5 - stars));

                if (!chosen.getDescription().isEmpty()) {
                    lore.add(mm.deserialize("<dark_gray>" + chosen.getDescription() + "</dark_gray>"));
                    lore.add(Component.empty());
                }
                lore.add(mm.deserialize("<gray>Kelangkaan:</gray> ").append(chosen.getRarity().getFormattedComponent()));
                if (chosen.getEnvironment() != FishingEnvironment.WATER) {
                    lore.add(mm.deserialize("<gray>Perairan:</gray> <" + chosen.getEnvironment().getAccentHex() + ">"
                            + chosen.getEnvironment().getDisplayName() + "</" + chosen.getEnvironment().getAccentHex() + ">"));
                }
                lore.add(mm.deserialize("<gray>Bobot:</gray> <gold><bold>" + String.format(Locale.US, "%.2f", finalWeight)
                        + " kg</bold></gold> <dark_gray>(Maks normal: " + String.format(Locale.US, "%.1f", maxW) + " kg)</dark_gray>"));
                lore.add(mm.deserialize("<gray>Mutu:</gray> <green>Grade " + grade + "</green> <dark_gray>(" + stars + "/5)</dark_gray>"));
                lore.add(mm.deserialize("<gray>Pemancing:</gray> <white><player></white>", Placeholder.unparsed("player", player.getName())));
                lore.add(mm.deserialize("<gray>Tanggal:</gray> <dark_gray>" + dateNow + "</dark_gray>"));
                lore.add(Component.empty());
                lore.add(mm.deserialize("<gold>Harga Jual:</gold> <yellow><bold>Rp " + String.format("%,d", roundedPrice) + "</bold></yellow> <dark_gray>(/fish sell)</dark_gray>"));
            } else {
                if (chosen.getCatchType() == CatchType.TREASURE) {
                    applyTreasureEnchantments(chosen.getMaterial(), meta);
                }
                lore.add(mm.deserialize("<gray>Kategori:</gray> " + (chosen.getCatchType() == CatchType.TREASURE
                        ? "<aqua>Harta Karun</aqua>"
                        : "<white>Sampah Perairan</white>")));
                lore.add(mm.deserialize("<gray>Kelangkaan:</gray> ").append(chosen.getRarity().getFormattedComponent()));
                lore.add(mm.deserialize("<gray>Pemancing:</gray> <white><player></white>", Placeholder.unparsed("player", player.getName())));
                lore.add(mm.deserialize("<gray>Tanggal:</gray> <dark_gray>" + dateNow + "</dark_gray>"));
            }

            meta.lore(lore);
            stack.setItemMeta(meta);
        }

        if (isFish) {
            String tooltipTier = switch (chosen.getRarity()) {
                case SECRET -> "secret";
                case LEGENDARY -> "legendary";
                case EPIC -> "mythic";
                case RARE -> "arcane";
                default -> null;
            };
            if (tooltipTier != null) {
                try {
                    if (ApexsionsCoreProvider.isAvailable()) {
                        ApexsionsCoreProvider.get().applyTooltipStyle(stack, tooltipTier);
                    }
                } catch (Throwable ignored) {}
            }
        }

        return new CatchResult(stack, chosen, finalWeight, isSecret, isFish);
    }

    private void applyTreasureEnchantments(Material material, ItemMeta meta) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        if (material == Material.ENCHANTED_BOOK && meta instanceof EnchantmentStorageMeta bookMeta) {
            Enchantment[] pool = {
                    Enchantment.LUCK_OF_THE_SEA,
                    Enchantment.LURE,
                    Enchantment.UNBREAKING,
                    Enchantment.MENDING,
                    Enchantment.EFFICIENCY,
                    Enchantment.FORTUNE,
                    Enchantment.PROTECTION,
                    Enchantment.SHARPNESS,
                    Enchantment.POWER,
                    Enchantment.FEATHER_FALLING,
                    Enchantment.DEPTH_STRIDER,
                    Enchantment.RESPIRATION
            };
            int count = rng.nextDouble() < 0.35 ? 2 : 1;
            for (int i = 0; i < count; i++) {
                Enchantment ench = pool[rng.nextInt(pool.length)];
                if (bookMeta.hasStoredEnchant(ench)) continue;
                int maxLvl = Math.max(1, ench.getMaxLevel());
                int minLvl = maxLvl >= 3 ? 2 : 1;
                int lvl = rng.nextInt(minLvl, maxLvl + 1);
                bookMeta.addStoredEnchant(ench, lvl, false);
            }
        } else if (material == Material.FISHING_ROD) {
            meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, rng.nextInt(1, 4), false);
            if (rng.nextDouble() < 0.75) {
                meta.addEnchant(Enchantment.LURE, rng.nextInt(1, 4), false);
            }
            if (rng.nextDouble() < 0.65) {
                meta.addEnchant(Enchantment.UNBREAKING, rng.nextInt(1, 4), false);
            }
            if (rng.nextDouble() < 0.25) {
                meta.addEnchant(Enchantment.MENDING, 1, false);
            }
        } else if (material == Material.BOW) {
            meta.addEnchant(Enchantment.POWER, rng.nextInt(2, 5), false);
            if (rng.nextDouble() < 0.65) {
                meta.addEnchant(Enchantment.UNBREAKING, rng.nextInt(1, 4), false);
            }
            if (rng.nextDouble() < 0.40) {
                meta.addEnchant(Enchantment.PUNCH, rng.nextInt(1, 3), false);
            }
            if (rng.nextDouble() < 0.35) {
                meta.addEnchant(Enchantment.FLAME, 1, false);
            }
            double sustainRoll = rng.nextDouble();
            if (sustainRoll < 0.20) {
                meta.addEnchant(Enchantment.INFINITY, 1, false);
            } else if (sustainRoll < 0.35) {
                meta.addEnchant(Enchantment.MENDING, 1, false);
            }
        }
    }

    public List<FishingLootItem> getAllFishSpecies() {
        return Collections.unmodifiableList(fishTable);
    }

    public @NotNull List<FishingLootItem> getFishTableForEnvironment(@NotNull FishingEnvironment environment) {
        List<FishingLootItem> list = switch (environment) {
            case LAVA -> lavaFishTable;
            case VOID -> voidFishTable;
            default -> waterFishTable;
        };
        if (list.isEmpty()) {
            return Collections.unmodifiableList(fishTable);
        }
        return Collections.unmodifiableList(list);
    }

    public @Nullable FishingLootItem getFishById(String id) {
        if (id == null) return null;
        return allItemsById.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean isFishingItem(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        if (item.getType() == Material.FISHING_ROD || item.getType() == Material.COD
                || item.getType() == Material.SALMON || item.getType() == Material.TROPICAL_FISH
                || item.getType() == Material.PUFFERFISH) {
            return true;
        }
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(keyCatchType, PersistentDataType.STRING) || pdc.has(keyFishId, PersistentDataType.STRING);
    }

    public boolean isFish(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String catchType = pdc.get(keyCatchType, PersistentDataType.STRING);
        if ("FISH".equalsIgnoreCase(catchType)) return true;
        return pdc.has(keyFishId, PersistentDataType.STRING);
    }

    public double getFishPrice(@Nullable ItemStack item) {
        if (!isFish(item)) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.getOrDefault(keyFishPrice, PersistentDataType.DOUBLE, 0.0) * item.getAmount();
    }

    public @Nullable String getFishId(@Nullable ItemStack item) {
        if (!isFish(item)) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(keyFishId, PersistentDataType.STRING);
    }

    /**
     * Effective sell price including active 1.5x Prime Fish rotation multiplier.
     */
    public double getEffectiveSellPrice(@Nullable ItemStack item) {
        double base = getFishPrice(item);
        if (base <= 0.0) return 0.0;
        if (plugin != null && plugin.getPrimeFishDeliveryService() != null) {
            return base * plugin.getPrimeFishDeliveryService().getPrimePriceMultiplier(getFishId(item));
        }
        return base;
    }

    public double getFishWeight(@Nullable ItemStack item) {
        if (!isFish(item)) return 0.0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0.0;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.getOrDefault(keyFishWeight, PersistentDataType.DOUBLE, 0.0);
    }

    public @NotNull FishRarity getFishRarity(@Nullable ItemStack item) {
        if (!isFish(item)) return FishRarity.COMMON;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return FishRarity.COMMON;
        String raw = meta.getPersistentDataContainer().get(keyFishRarity, PersistentDataType.STRING);
        return FishRarity.fromString(raw);
    }

    public boolean isFishWeighed(@Nullable ItemStack item) {
        if (!isFish(item)) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().getOrDefault(keyFishWeighed, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    /**
     * Pure deterministic Entropy yield for passive fishing catches.
     */
    public static long calculateCatchEntropy(@NotNull FishRarity rarity, boolean precisionCutting) {
        long base = switch (rarity) {
            case COMMON -> 15L;
            case UNCOMMON -> 30L;
            case RARE -> 60L;
            case EPIC -> 140L;
            case LEGENDARY -> 350L;
            case SECRET -> 900L;
        };
        return precisionCutting ? Math.round(base * 1.30) : base;
    }

    /**
     * Pure deterministic Entropy yield for dissolving a fish in the Gutting Station (/fish gut).
     */
    public static long calculateGuttingEntropy(@NotNull FishRarity rarity, double weightKg, boolean precisionCutting) {
        long base = switch (rarity) {
            case COMMON -> 35L;
            case UNCOMMON -> 75L;
            case RARE -> 160L;
            case EPIC -> 360L;
            case LEGENDARY -> 900L;
            case SECRET -> 2400L;
        };
        double weightBonus = 1.0 + Math.min(0.50, Math.max(0.0, weightKg) * 0.015);
        double mult = precisionCutting ? 1.30 : 1.0;
        return Math.max(10L, Math.round(base * weightBonus * mult));
    }

    public long calculateGuttingEntropy(@Nullable ItemStack item, boolean precisionCutting) {
        if (!isFish(item)) return 0L;
        return calculateGuttingEntropy(getFishRarity(item), getFishWeight(item), precisionCutting) * item.getAmount();
    }

    /**
     * Applies a one-time Fish Scales risk-reward result directly to the fish's PDC price/weight & lore.
     * Returns the updated price, or -1 if already weighed / invalid.
     */
    public long applyScaleResult(@NotNull ItemStack item, @NotNull ScalesRiskTier tier, boolean won, double multiplier) {
        if (!isFish(item) || isFishWeighed(item)) return -1L;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return -1L;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        double currentPrice = pdc.getOrDefault(keyFishPrice, PersistentDataType.DOUBLE, 0.0);
        if (currentPrice <= 0.0) return -1L;

        long updatedPrice = Math.max(1L, Math.round(currentPrice * multiplier));
        double currentWeight = pdc.getOrDefault(keyFishWeight, PersistentDataType.DOUBLE, 1.0);
        double updatedWeight = Math.max(0.05, Math.round(currentWeight * multiplier * 100.0) / 100.0);

        pdc.set(keyFishPrice, PersistentDataType.DOUBLE, (double) updatedPrice);
        pdc.set(keyFishWeight, PersistentDataType.DOUBLE, updatedWeight);
        pdc.set(keyFishWeighed, PersistentDataType.BYTE, (byte) 1);

        List<Component> lore = meta.hasLore() && meta.lore() != null
                ? new ArrayList<>(meta.lore())
                : new ArrayList<>();
        String color = won ? "<green>" : "<red>";
        String close = won ? "</green>" : "</red>";
        lore.add(mm.deserialize("<gray>Timbangan (" + tier.getShortLabel() + "):</gray> "
                + color + "<bold>" + (won ? "NAIK" : "TURUN") + " x" + String.format(Locale.US, "%.2f", multiplier) + "</bold>" + close));
        lore.add(mm.deserialize("<gold>Harga Final:</gold> <yellow><bold>Rp " + String.format("%,d", updatedPrice) + "</bold></yellow>"
                + " <dark_gray>(" + String.format(Locale.US, "%.2f", updatedWeight) + " kg)</dark_gray>"));
        meta.lore(lore);
        item.setItemMeta(meta);
        return updatedPrice;
    }

    public void applyCatchMutation(@NotNull ItemStack item, @NotNull String label, @NotNull String hex, double priceMultiplier) {
        if (item.getType().isAir() || priceMultiplier <= 1.0) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        double currentPrice = pdc.getOrDefault(keyFishPrice, PersistentDataType.DOUBLE, 0.0);
        if (currentPrice <= 0.0) return;
        long boostedPrice = Math.max(1L, Math.round(currentPrice * priceMultiplier));
        pdc.set(keyFishPrice, PersistentDataType.DOUBLE, (double) boostedPrice);

        List<Component> lore = meta.hasLore() && meta.lore() != null
                ? new ArrayList<>(meta.lore())
                : new ArrayList<>();
        lore.add(mm.deserialize("<gray>Mutasi:</gray> <" + hex + "><bold>" + label + "</bold></" + hex + "> <dark_gray>("
                + String.format(Locale.US, "%.2gx", priceMultiplier) + ")</dark_gray>"));
        lore.add(mm.deserialize("<gold>Harga Baru:</gold> <yellow><bold>Rp " + String.format("%,d", boostedPrice) + "</bold></yellow>"));
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public List<FishingLootItem> getFishTable() {
        return Collections.unmodifiableList(fishTable);
    }

    /**
     * Soft-integration bridge to ApexsionsCustomEnchants for ocean treasure Custom Enchant Books.
     * Uses reflection so ApexsionsFishing compiles & runs cleanly even without CustomEnchants installed.
     */
    private @Nullable ItemStack tryGenerateCustomEnchantBook() {
        try {
            if (org.bukkit.Bukkit.getServer() == null) return null;
            var cePlugin = org.bukkit.Bukkit.getPluginManager().getPlugin("ApexsionsCustomEnchants");
            if (cePlugin == null || !cePlugin.isEnabled()) return null;
            Object registry = cePlugin.getClass().getMethod("getEnchantmentRegistry").invoke(cePlugin);
            Object bookMgr = cePlugin.getClass().getMethod("getEnchantBookManager").invoke(cePlugin);
            if (registry == null || bookMgr == null) return null;

            @SuppressWarnings("unchecked")
            java.util.Collection<?> all = (java.util.Collection<?>) registry.getClass().getMethod("getAllEnchantments").invoke(registry);
            if (all == null || all.isEmpty()) return null;

            List<Object> candidates = new ArrayList<>();
            for (Object ench : all) {
                boolean enchantable = (Boolean) ench.getClass().getMethod("isEnchantable").invoke(ench);
                if (!enchantable) continue;
                Object group = ench.getClass().getMethod("getGroup").invoke(ench);
                String gId = group != null ? String.valueOf(group.getClass().getMethod("getId").invoke(group)).toUpperCase(Locale.ROOT) : "";
                if (gId.equals("SIMPLE") || gId.equals("UNIQUE") || gId.equals("ELITE")) {
                    candidates.add(ench);
                }
            }
            if (candidates.isEmpty()) return null;
            Object chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
            var createMethod = bookMgr.getClass().getMethod("createBook", chosen.getClass(), int.class, int.class, int.class);
            Object bookObj = createMethod.invoke(bookMgr, chosen, 1, 75, 15);
            return (bookObj instanceof ItemStack is) ? is : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
