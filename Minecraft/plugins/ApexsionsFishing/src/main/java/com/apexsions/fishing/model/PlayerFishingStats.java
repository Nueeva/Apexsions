package com.apexsions.fishing.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PlayerFishingStats {

    private final UUID uuid;
    private long totalFishCaught;
    private double totalWeightCaught;
    private double heaviestFishWeight;
    private String heaviestFishName;
    private int secretCatches;
    private final Map<String, Double> personalBestPerSpecies = new HashMap<>();
    private int virtualBait = 0;
    private long entropy = 0L;
    private boolean autoFishingEnabled = true;
    private boolean autoTrashJunk = false;
    private boolean autoSellOverflow = false;
    private boolean preferDiamondCurrency = false;
    private int pityCounter = 0;
    private int comboStreak = 0;
    private int guideStepMask = 0;
    private final Set<String> completedTutorials = new HashSet<>();
    private final Set<String> claimedBounties = new HashSet<>();
    private String selectedBobber = BobberCosmetic.MODE_AUTO;
    private final Set<String> unlockedBobbers = new HashSet<>();
    private final Map<String, Integer> skillLevels = new HashMap<>();
    private final Set<String> claimedDeliveries = new HashSet<>();
    private final List<TrapRecord> traps = new ArrayList<>();

    public PlayerFishingStats(UUID uuid) {
        this.uuid = uuid;
        this.totalFishCaught = 0;
        this.totalWeightCaught = 0.0;
        this.heaviestFishWeight = 0.0;
        this.heaviestFishName = "-";
        this.secretCatches = 0;
        this.virtualBait = 0;
    }

    public UUID getUuid() {
        return uuid;
    }

    public UUID getPlayerUuid() {
        return uuid;
    }

    public long getTotalFishCaught() {
        return totalFishCaught;
    }

    public void setTotalFishCaught(long totalFishCaught) {
        this.totalFishCaught = totalFishCaught;
    }

    public double getTotalWeightCaught() {
        return totalWeightCaught;
    }

    public void setTotalWeightCaught(double totalWeightCaught) {
        this.totalWeightCaught = totalWeightCaught;
    }

    public double getHeaviestFishWeight() {
        return heaviestFishWeight;
    }

    public void setHeaviestFishWeight(double heaviestFishWeight) {
        this.heaviestFishWeight = heaviestFishWeight;
    }

    public String getHeaviestFishName() {
        return heaviestFishName != null ? heaviestFishName : "-";
    }

    public void setHeaviestFishName(String heaviestFishName) {
        this.heaviestFishName = heaviestFishName;
    }

    public int getSecretCatches() {
        return secretCatches;
    }

    public void setSecretCatches(int secretCatches) {
        this.secretCatches = secretCatches;
    }

    public Map<String, Double> getPersonalBestPerSpecies() {
        return personalBestPerSpecies;
    }

    public void recordCatch(String speciesId, String speciesName, double weight, boolean isSecret) {
        totalFishCaught++;
        totalWeightCaught += weight;
        if (isSecret) {
            secretCatches++;
        }

        if (weight > heaviestFishWeight) {
            heaviestFishWeight = weight;
            heaviestFishName = speciesName;
        }

        double curPb = personalBestPerSpecies.getOrDefault(speciesId.toLowerCase(), 0.0);
        if (weight > curPb) {
            personalBestPerSpecies.put(speciesId.toLowerCase(), weight);
        }
    }

    public boolean hasDiscoveredSpecies(String speciesId) {
        return personalBestPerSpecies.containsKey(speciesId.toLowerCase());
    }

    public double getPersonalBest(String speciesId) {
        return personalBestPerSpecies.getOrDefault(speciesId.toLowerCase(), 0.0);
    }

    public int getVirtualBait() {
        return virtualBait;
    }

    public void setVirtualBait(int virtualBait) {
        this.virtualBait = Math.max(0, virtualBait);
    }

    public void addVirtualBait(int amount) {
        this.virtualBait = Math.max(0, this.virtualBait + amount);
    }

    public boolean consumeVirtualBait() {
        if (this.virtualBait > 0) {
            this.virtualBait--;
            return true;
        }
        return false;
    }

    public long getEntropy() {
        return entropy;
    }

    public void setEntropy(long entropy) {
        this.entropy = Math.max(0L, entropy);
    }

    public void addEntropy(long amount) {
        if (amount > 0L) {
            this.entropy = Math.max(0L, this.entropy + amount);
        }
    }

    public boolean spendEntropy(long amount) {
        if (amount <= 0L) return true;
        if (this.entropy >= amount) {
            this.entropy -= amount;
            return true;
        }
        return false;
    }

    public boolean isAutoFishingEnabled() {
        return autoFishingEnabled;
    }

    public void setAutoFishingEnabled(boolean autoFishingEnabled) {
        this.autoFishingEnabled = autoFishingEnabled;
    }

    public boolean isAutoTrashJunk() {
        return autoTrashJunk;
    }

    public void setAutoTrashJunk(boolean autoTrashJunk) {
        this.autoTrashJunk = autoTrashJunk;
    }

    public boolean isAutoSellOverflow() {
        return autoSellOverflow;
    }

    public void setAutoSellOverflow(boolean autoSellOverflow) {
        this.autoSellOverflow = autoSellOverflow;
    }

    public boolean isPreferDiamondCurrency() {
        return preferDiamondCurrency;
    }

    public void setPreferDiamondCurrency(boolean preferDiamondCurrency) {
        this.preferDiamondCurrency = preferDiamondCurrency;
    }

    public int getPityCounter() {
        return pityCounter;
    }

    public void setPityCounter(int pityCounter) {
        this.pityCounter = Math.max(0, pityCounter);
    }

    public void recordPityOutcome(FishRarity rarity) {
        if (rarity == null || rarity.getTierOrder() <= 2) {
            this.pityCounter = Math.min(100, this.pityCounter + 1);
        } else {
            this.pityCounter = 0;
        }
    }

    public int getComboStreak() {
        return comboStreak;
    }

    public int incrementComboStreak() {
        this.comboStreak = Math.min(10, this.comboStreak + 1);
        return this.comboStreak;
    }

    public void resetComboStreak() {
        this.comboStreak = 0;
    }

    public boolean hasCompletedTutorial(String stepId) {
        return stepId != null && completedTutorials.contains(stepId.toLowerCase(Locale.ROOT));
    }

    public boolean completeTutorial(String stepId) {
        if (stepId == null || stepId.isBlank()) return false;
        return completedTutorials.add(stepId.toLowerCase(Locale.ROOT));
    }

    public Set<String> getCompletedTutorials() {
        return completedTutorials;
    }

    public boolean hasClaimedBounty(String claimKey) {
        return claimKey != null && claimedBounties.contains(claimKey);
    }

    public void markBountyClaimed(String claimKey) {
        if (claimKey != null && !claimKey.isBlank()) {
            claimedBounties.add(claimKey);
            if (claimedBounties.size() > 24) {
                // Keep only recent keys to avoid unbounded growth
                var it = claimedBounties.iterator();
                while (claimedBounties.size() > 18 && it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
    }

    public Set<String> getClaimedBounties() {
        return claimedBounties;
    }

    public String getSelectedBobber() {
        return selectedBobber;
    }

    public void setSelectedBobber(String bobberId) {
        this.selectedBobber = (bobberId == null || bobberId.isBlank())
                ? BobberCosmetic.MODE_AUTO
                : bobberId.trim();
    }

    public boolean hasUnlockedBobber(String bobberId) {
        return bobberId != null && unlockedBobbers.contains(bobberId.toLowerCase(Locale.ROOT));
    }

    public void unlockBobber(String bobberId) {
        if (bobberId != null && !bobberId.isBlank()) {
            unlockedBobbers.add(bobberId.toLowerCase(Locale.ROOT));
        }
    }

    public Set<String> getUnlockedBobbers() {
        return unlockedBobbers;
    }

    public int getSkillLevel(String skillId) {
        if (skillId == null || skillId.isBlank()) return 0;
        return Math.max(0, Math.min(FishingSkill.MAX_LEVEL,
                skillLevels.getOrDefault(skillId.toLowerCase(Locale.ROOT), 0)));
    }

    public void setSkillLevel(String skillId, int level) {
        if (skillId == null || skillId.isBlank()) return;
        int clamped = Math.max(0, Math.min(FishingSkill.MAX_LEVEL, level));
        String key = skillId.toLowerCase(Locale.ROOT);
        if (clamped <= 0) {
            skillLevels.remove(key);
        } else {
            skillLevels.put(key, clamped);
        }
    }

    public Map<String, Integer> getSkillLevels() {
        return skillLevels;
    }

    public int getTotalSkillLevels() {
        int sum = 0;
        for (int lvl : skillLevels.values()) {
            sum += Math.max(0, Math.min(FishingSkill.MAX_LEVEL, lvl));
        }
        return sum;
    }

    public boolean hasClaimedDelivery(String claimKey) {
        return claimKey != null && claimedDeliveries.contains(claimKey);
    }

    public void markDeliveryClaimed(String claimKey) {
        if (claimKey != null && !claimKey.isBlank()) {
            claimedDeliveries.add(claimKey);
            if (claimedDeliveries.size() > 24) {
                var it = claimedDeliveries.iterator();
                while (claimedDeliveries.size() > 18 && it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
    }

    public Set<String> getClaimedDeliveries() {
        return claimedDeliveries;
    }

    public List<TrapRecord> getTraps() {
        return traps;
    }

    public void addTrap(TrapRecord record) {
        if (record != null) {
            traps.add(record);
        }
    }

    public void replaceTrap(int index, TrapRecord record) {
        if (record != null && index >= 0 && index < traps.size()) {
            traps.set(index, record);
        }
    }

    public TrapRecord removeTrapAtIndex(int index) {
        if (index >= 0 && index < traps.size()) {
            return traps.remove(index);
        }
        return null;
    }

    public boolean removeTrapAt(String worldName, int x, int y, int z) {
        return traps.removeIf(t -> t.worldName().equals(worldName) && t.x() == x && t.y() == y && t.z() == z);
    }

    public int getGuideStepMask() {
        return guideStepMask;
    }

    public void setGuideStepMask(int guideStepMask) {
        this.guideStepMask = guideStepMask;
    }

    public boolean hasGuideStep(int bit) {
        return bit >= 0 && bit < 31 && (guideStepMask & (1 << bit)) != 0;
    }

    public void markGuideStep(int bit) {
        if (bit >= 0 && bit < 31) {
            guideStepMask |= (1 << bit);
        }
    }

    public void setTraps(List<TrapRecord> list) {
        traps.clear();
        if (list != null) {
            traps.addAll(list);
        }
    }
}
