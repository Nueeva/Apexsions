package com.apexsions.fishing.model;

import org.bukkit.enchantments.Enchantment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FishingRodData {

    private final String id;
    private String displayName;
    private boolean autoCatch;
    private double luckBonus;
    private double weightBonus;
    private int catchSpeedSeconds;
    private int minLevel;
    private double priceRupiah;
    private double priceDiamond;
    private boolean unbreakable;
    private int customModelData;
    private List<String> description;
    private Map<Enchantment, Integer> enchants;
    private double control;
    private double resilience;
    private String passive;
    private AutoCatchMode autoMode;
    private String autofishPermission;

    public FishingRodData(String id, String displayName, boolean autoCatch, double luckBonus, double weightBonus,
                          int catchSpeedSeconds, int minLevel, double priceRupiah, double priceDiamond,
                          boolean unbreakable, int customModelData, List<String> description) {
        this(id, displayName, autoCatch, luckBonus, weightBonus, catchSpeedSeconds, minLevel,
                priceRupiah, priceDiamond, unbreakable, customModelData, description, Map.of(), 0.0, 0.0, "NONE");
    }

    public FishingRodData(String id, String displayName, boolean autoCatch, double luckBonus, double weightBonus,
                          int catchSpeedSeconds, int minLevel, double priceRupiah, double priceDiamond,
                          boolean unbreakable, int customModelData, List<String> description,
                          Map<Enchantment, Integer> enchants) {
        this(id, displayName, autoCatch, luckBonus, weightBonus, catchSpeedSeconds, minLevel,
                priceRupiah, priceDiamond, unbreakable, customModelData, description, enchants, 0.0, 0.0, "NONE");
    }

    public FishingRodData(String id, String displayName, boolean autoCatch, double luckBonus, double weightBonus,
                          int catchSpeedSeconds, int minLevel, double priceRupiah, double priceDiamond,
                          boolean unbreakable, int customModelData, List<String> description,
                          Map<Enchantment, Integer> enchants, double control, double resilience, String passive) {
        this(id, displayName, autoCatch, luckBonus, weightBonus, catchSpeedSeconds, minLevel,
                priceRupiah, priceDiamond, unbreakable, customModelData, description, enchants,
                control, resilience, passive, autoCatch ? AutoCatchMode.NATIVE : AutoCatchMode.MANUAL_ONLY, "");
    }

    public FishingRodData(String id, String displayName, boolean autoCatch, double luckBonus, double weightBonus,
                          int catchSpeedSeconds, int minLevel, double priceRupiah, double priceDiamond,
                          boolean unbreakable, int customModelData, List<String> description,
                          Map<Enchantment, Integer> enchants, double control, double resilience, String passive,
                          AutoCatchMode autoMode, String autofishPermission) {
        this.id = id;
        this.displayName = displayName;
        this.autoMode = autoMode != null ? autoMode : (autoCatch ? AutoCatchMode.NATIVE : AutoCatchMode.MANUAL_ONLY);
        this.autoCatch = this.autoMode == AutoCatchMode.NATIVE;
        this.autofishPermission = autofishPermission != null ? autofishPermission.trim() : "";
        this.luckBonus = luckBonus;
        this.weightBonus = weightBonus;
        this.catchSpeedSeconds = catchSpeedSeconds > 0 ? catchSpeedSeconds : 20;
        this.minLevel = Math.max(0, minLevel);
        this.priceRupiah = Math.max(0.0, priceRupiah);
        this.priceDiamond = Math.max(0.0, priceDiamond);
        this.unbreakable = unbreakable;
        this.customModelData = Math.max(0, customModelData);
        this.description = description != null ? new ArrayList<>(description) : new ArrayList<>();
        this.enchants = enchants != null ? new LinkedHashMap<>(enchants) : new LinkedHashMap<>();
        this.control = Math.max(-0.15, Math.min(0.45, control));
        this.resilience = Math.max(-0.20, Math.min(0.60, resilience));
        this.passive = passive != null && !passive.isBlank() ? passive.trim().toUpperCase(java.util.Locale.ROOT) : "NONE";
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isAutoCatch() {
        return autoMode == AutoCatchMode.NATIVE || autoCatch;
    }

    public void setAutoCatch(boolean autoCatch) {
        this.autoCatch = autoCatch;
        this.autoMode = autoCatch ? AutoCatchMode.NATIVE : AutoCatchMode.MANUAL_ONLY;
    }

    public AutoCatchMode getAutoMode() {
        return autoMode != null ? autoMode : (autoCatch ? AutoCatchMode.NATIVE : AutoCatchMode.MANUAL_ONLY);
    }

    public void setAutoMode(AutoCatchMode autoMode) {
        this.autoMode = autoMode != null ? autoMode : AutoCatchMode.MANUAL_ONLY;
        this.autoCatch = this.autoMode == AutoCatchMode.NATIVE;
    }

    public String getAutofishPermission() {
        return autofishPermission != null ? autofishPermission : "";
    }

    public void setAutofishPermission(String autofishPermission) {
        this.autofishPermission = autofishPermission != null ? autofishPermission.trim() : "";
    }

    public double getLuckBonus() {
        return luckBonus;
    }

    public void setLuckBonus(double luckBonus) {
        this.luckBonus = luckBonus;
    }

    public double getWeightBonus() {
        return weightBonus;
    }

    public void setWeightBonus(double weightBonus) {
        this.weightBonus = weightBonus;
    }

    public int getCatchSpeedSeconds() {
        return catchSpeedSeconds;
    }

    public void setCatchSpeedSeconds(int catchSpeedSeconds) {
        this.catchSpeedSeconds = catchSpeedSeconds;
    }

    public int getMinLevel() {
        return minLevel;
    }

    public void setMinLevel(int minLevel) {
        this.minLevel = Math.max(0, minLevel);
    }

    public double getPriceRupiah() {
        return priceRupiah;
    }

    public void setPriceRupiah(double priceRupiah) {
        this.priceRupiah = Math.max(0.0, priceRupiah);
    }

    public double getPriceDiamond() {
        return priceDiamond;
    }

    public void setPriceDiamond(double priceDiamond) {
        this.priceDiamond = Math.max(0.0, priceDiamond);
    }

    public boolean isUnbreakable() {
        return unbreakable;
    }

    public void setUnbreakable(boolean unbreakable) {
        this.unbreakable = unbreakable;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public void setCustomModelData(int customModelData) {
        this.customModelData = Math.max(0, customModelData);
    }

    public List<String> getDescription() {
        return description;
    }

    public void setDescription(List<String> description) {
        this.description = description != null ? new ArrayList<>(description) : new ArrayList<>();
    }

    public Map<Enchantment, Integer> getEnchants() {
        return Collections.unmodifiableMap(enchants);
    }

    public void setEnchants(Map<Enchantment, Integer> enchants) {
        this.enchants = enchants != null ? new LinkedHashMap<>(enchants) : new LinkedHashMap<>();
    }

    public double getControl() {
        return control;
    }

    public void setControl(double control) {
        this.control = Math.max(-0.15, Math.min(0.45, control));
    }

    public double getResilience() {
        return resilience;
    }

    public void setResilience(double resilience) {
        this.resilience = Math.max(-0.20, Math.min(0.60, resilience));
    }

    public String getPassive() {
        return passive;
    }

    public void setPassive(String passive) {
        this.passive = passive != null && !passive.isBlank() ? passive.trim().toUpperCase(java.util.Locale.ROOT) : "NONE";
    }

    public String getPassiveDisplayLabel() {
        return switch (passive) {
            case "ATLANTEAN_SLASH" -> "<aqua>Atlantean Slash</aqua> <dark_gray>(Tebas +12% progres)</dark_gray>";
            case "SHADOW_ECHO" -> "<light_purple>Shadow Entity</light_purple> <dark_gray>(Bonus ikan tiap 3 tangkapan)</dark_gray>";
            case "SHINY_PRISM" -> "<#f5c542>Destiny Prism</#f5c542> <dark_gray>(Peluang Berkilau +25% harga)</dark_gray>";
            case "HEAVENLY_BLESSING" -> "<white>Heavenly Blessing</white> <dark_gray>(Progres cepat & mutasi 2x)</dark_gray>";
            case "ASTRAL_VORTEX" -> "<light_purple>Astral Vortex</light_purple> <dark_gray>(Progres puncak & mutasi Astral 2.5x)</dark_gray>";
            case "SOLAR_FLARE" -> "<#f97316>Solar Flare</#f97316> <dark_gray>(Mutasi Surya 1.6x & percikan api)</dark_gray>";
            case "VERDANT_BLOOM" -> "<#22c55e>Verdant Bloom</#22c55e> <dark_gray>(Mutasi Gaia 1.8x & kelopak alam)</dark_gray>";
            case "JADE_SERENITY" -> "<#10b981>Jade Serenity</#10b981> <dark_gray>(Tarikan tenang & mutasi Giok 1.75x)</dark_gray>";
            case "TOXIC_SURGE" -> "<#84cc16>Toxic Surge</#84cc16> <dark_gray>(Sentakan +10% & mutasi Venom 1.9x)</dark_gray>";
            case "STELLAR_TIDE" -> "<#38bdf8>Stellar Tide</#38bdf8> <dark_gray>(Tarikan cepat & mutasi Nebula 2.2x)</dark_gray>";
            case "PETAL_CHARM" -> "<#f472b6>Petal Charm</#f472b6> <dark_gray>(Mutasi Crimson Rose 1.85x)</dark_gray>";
            case "MONKEY_KING_LUCK" -> "<#facc15>Monkey King Luck</#facc15> <dark_gray>(Tarikan cepat & mutasi Imperial 2.4x)</dark_gray>";
            case "DRAGON_FURY" -> "<red>Dragon Fury</red> <dark_gray>(Sentakan +14% & mutasi Dragonborn 2.75x)</dark_gray>";
            default -> "";
        };
    }
}
